package com.jesjobom.ararai.ui

import java.io.File
import java.io.InputStream

internal fun InputStream.copyChatAttachmentTo(target: File, maxBytes: Long, limitError: String) {
    use { input ->
        target.outputStream().buffered().use { output ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            var copied = 0L
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                copied += count
                require(copied <= maxBytes) { limitError }
                output.write(buffer, 0, count)
            }
        }
    }
}
