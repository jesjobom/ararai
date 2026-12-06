package com.jesjobom.ararai.ui

import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.os.SystemClock
import java.io.File
import java.io.OutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

internal fun decodeChatOgg(source: File, target: File, maxDurationMillis: Long) {
    val extractor = MediaExtractor()
    try {
        extractor.setDataSource(source.absolutePath)
        val track = (0 until extractor.trackCount).firstOrNull {
            extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME) in supportedOggCodecs
        } ?: throw IllegalArgumentException("Expected an Ogg Opus or Vorbis track")
        val format = extractor.getTrackFormat(track)
        extractor.selectTrack(track)

        val decoder = MediaCodec.createDecoderByType(requireNotNull(format.getString(MediaFormat.KEY_MIME)))
        try {
            decoder.configure(format, null, null, 0)
            decoder.start()
            val pcm = target.outputStream().buffered().use { output ->
                output.write(createWavHeader(0))
                decodeOggPcm(extractor, decoder, output, maxDurationMillis * OUTPUT_RATE / 1_000L)
            }
            require(pcm > 0L) { "Empty audio" }
            RandomAccessFile(target, "rw").use { it.write(createWavHeader(pcm)) }
        } finally {
            decoder.release()
        }
    } finally {
        extractor.release()
    }
}

private fun decodeOggPcm(
    extractor: MediaExtractor,
    decoder: MediaCodec,
    output: OutputStream,
    maxSamples: Long,
): Long {
    val info = MediaCodec.BufferInfo()
    val pcm = ChatOggPcmWriter(output, maxSamples)
    val deadline = SystemClock.elapsedRealtime() + DECODE_TIMEOUT_MILLIS
    var inputFinished = false
    while (SystemClock.elapsedRealtime() < deadline) {
        if (!inputFinished) inputFinished = queueOggSample(extractor, decoder)
        when (val index = decoder.dequeueOutputBuffer(info, CODEC_WAIT_MICROS)) {
            MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> pcm.configure(decoder.outputFormat)
            MediaCodec.INFO_TRY_AGAIN_LATER, MediaCodec.INFO_OUTPUT_BUFFERS_CHANGED -> Unit
            else -> {
                if (info.size > 0) {
                    val buffer = requireNotNull(decoder.getOutputBuffer(index))
                    buffer.position(info.offset)
                    buffer.limit(info.offset + info.size)
                    pcm.write(buffer)
                }
                decoder.releaseOutputBuffer(index, false)
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return pcm.bytesWritten
            }
        }
    }
    throw IllegalArgumentException("Timed out decoding shared audio")
}

private fun queueOggSample(extractor: MediaExtractor, decoder: MediaCodec): Boolean {
    val index = decoder.dequeueInputBuffer(CODEC_WAIT_MICROS)
    if (index < 0) return false
    val size = extractor.readSampleData(requireNotNull(decoder.getInputBuffer(index)), 0)
    if (size < 0) {
        decoder.queueInputBuffer(index, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
    } else {
        decoder.queueInputBuffer(index, 0, size, extractor.sampleTime, 0)
        extractor.advance()
    }
    return size < 0
}

private class ChatOggPcmWriter(private val output: OutputStream, private val maxSamples: Long) {
    private var sampleRate = 0
    private var channels = 0
    private var phase = 0
    private var weightedSum = 0L
    var bytesWritten = 0L
        private set

    fun configure(format: MediaFormat) {
        val rate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        val channelCount = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        require(channelCount in 1..2 && rate in 8_000..192_000)
        if (format.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
            require(format.getInteger(MediaFormat.KEY_PCM_ENCODING) == AudioFormat.ENCODING_PCM_16BIT)
        }
        require(sampleRate == 0 || (sampleRate == rate && channels == channelCount))
        sampleRate = rate
        channels = channelCount
    }

    fun write(buffer: ByteBuffer) {
        require(channels > 0 && buffer.remaining() % (channels * 2) == 0)
        buffer.order(ByteOrder.LITTLE_ENDIAN)
        while (buffer.hasRemaining()) {
            val left = buffer.short.toInt()
            val mono = if (channels == 2) (left + buffer.short.toInt()) / 2 else left
            writeFrame(mono)
        }
    }

    // Integrate each source frame over the output interval, including fractional boundaries.
    private fun writeFrame(sample: Int) {
        var remaining = OUTPUT_RATE
        while (remaining > 0) {
            val weight = minOf(remaining, sampleRate - phase)
            weightedSum += sample.toLong() * weight
            phase += weight
            remaining -= weight
            if (phase == sampleRate) {
                require(bytesWritten / 2 < maxSamples) { "Shared audio is too long" }
                val mono = (weightedSum / sampleRate).toInt()
                output.write(mono and 0xff)
                output.write((mono shr 8) and 0xff)
                bytesWritten += 2
                phase = 0
                weightedSum = 0L
            }
        }
    }
}

private const val OUTPUT_RATE = 16_000
private val supportedOggCodecs = setOf(MediaFormat.MIMETYPE_AUDIO_OPUS, MediaFormat.MIMETYPE_AUDIO_VORBIS)
private const val CODEC_WAIT_MICROS = 10_000L
private const val DECODE_TIMEOUT_MILLIS = 60_000L
