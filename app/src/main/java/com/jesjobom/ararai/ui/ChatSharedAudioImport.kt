package com.jesjobom.ararai.ui

import android.content.ContentResolver
import android.net.Uri
import com.jesjobom.ararai.chat.AudioPrompt
import com.jesjobom.ararai.chat.ChatMediaRepository
import com.jesjobom.ararai.chat.inspectWav
import java.io.File
import java.io.IOException

private const val MAX_SHARED_AUDIO_MILLIS = 300_000L
private const val MAX_SHARED_AUDIO_BYTES = 10 * 1024 * 1024L

internal fun importSharedAudio(
    resolver: ContentResolver,
    mediaRepository: ChatMediaRepository,
    uri: Uri,
): AudioPrompt {
    require(uri.scheme == ContentResolver.SCHEME_CONTENT)
    val staged = mediaRepository.createDraftFile(".audio-import-", ".tmp")
    val audio = mediaRepository.createDraftFile("shared-audio-", ".wav")
    var imported = false
    try {
        val source = resolver.openInputStream(uri) ?: throw IOException("Cannot open shared audio")
        source.copyChatAttachmentTo(staged, MAX_SHARED_AUDIO_BYTES, "Shared audio is too large")
        prepareSharedAudio(staged, audio)
        val wav = inspectWav(audio, strict = true)
        require(wav.sampleRate == 16_000 && wav.channelCount == 1 && wav.dataBytes % 2 == 0L)
        require(wav.durationMillis <= MAX_SHARED_AUDIO_MILLIS)
        return AudioPrompt(
            uri = audio.absolutePath,
            mimeType = "audio/wav",
            byteSize = audio.length(),
            durationMillis = wav.durationMillis,
        ).also { imported = true }
    } finally {
        mediaRepository.deleteDraft(staged.absolutePath, emptySet())
        if (!imported) mediaRepository.deleteDraft(audio.absolutePath, emptySet())
    }
}

private fun prepareSharedAudio(source: File, target: File) {
    val signature = java.io.RandomAccessFile(source, "r").use { input ->
        ByteArray(4).also(input::readFully).toString(Charsets.US_ASCII)
    }
    when (signature) {
        "RIFF" -> check(source.renameTo(target)) { "Cannot move WAV into the draft" }
        "OggS" -> decodeChatOgg(source, target, MAX_SHARED_AUDIO_MILLIS)
        else -> throw IllegalArgumentException("Unsupported shared audio format")
    }
}
