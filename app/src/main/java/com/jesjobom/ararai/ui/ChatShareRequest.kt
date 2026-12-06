package com.jesjobom.ararai.ui

import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat

internal sealed interface ChatShareRequest {
    class Text(val value: String) : ChatShareRequest

    class Image(val uri: Uri) : ChatShareRequest

    class Audio(val uri: Uri) : ChatShareRequest
}

internal fun Intent.toChatShareRequest(): ChatShareRequest? {
    val mimeType = type
    if (action != Intent.ACTION_SEND || mimeType == null) return null
    return when {
        mimeType == "text/plain" -> getCharSequenceExtra(Intent.EXTRA_TEXT)
            ?.toString()?.takeIf(String::isNotBlank)?.let(ChatShareRequest::Text)
        mimeType.startsWith("image/") -> sharedContentUri()?.let(ChatShareRequest::Image)
        mimeType.startsWith("audio/") || mimeType == "application/ogg" -> {
            sharedContentUri()?.let(ChatShareRequest::Audio)
        }
        else -> null
    }
}

private fun Intent.sharedContentUri(): Uri? {
    val uri = IntentCompat.getParcelableExtra(this, Intent.EXTRA_STREAM, Uri::class.java)
    return uri?.takeIf { it.scheme == "content" }
}
