package com.jesjobom.ararai.tools

import android.content.Context
import android.graphics.Rect
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import kotlin.coroutines.resume

fun interface ImageOcr {
    suspend fun read(uri: String): ImageOcrResult
}

sealed interface ImageOcrResult {
    data class Recognized(val text: String, val blocks: List<OcrBlock>) : ImageOcrResult

    enum class Failure : ImageOcrResult {
        ImageOpenFailed,
        RecognitionFailed,
        NoReadableText,
    }
}

internal class MlKitImageOcr(private val context: Context) : ImageOcr {
    override suspend fun read(uri: String): ImageOcrResult = withContext(Dispatchers.IO) {
        val source = Uri.parse(uri)
        val image = try {
            InputImage.fromFilePath(context, if (source.scheme == null) Uri.fromFile(File(uri)) else source)
        } catch (_: IOException) {
            return@withContext ImageOcrResult.Failure.ImageOpenFailed
        } catch (_: SecurityException) {
            return@withContext ImageOcrResult.Failure.ImageOpenFailed
        }
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).use { recognizer ->
            suspendCancellableCoroutine<ImageOcrResult> { continuation ->
                recognizer.process(image).addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        val result = task.result
                        continuation.resume(
                            if (result.text.isBlank()) {
                                ImageOcrResult.Failure.NoReadableText
                            } else {
                                ImageOcrResult.Recognized(
                                    text = result.text,
                                    blocks = result.textBlocks.map { block ->
                                        OcrBlock(
                                            bounds = block.boundingBox?.toOcrBounds(),
                                            lines = block.lines.map { line ->
                                                OcrLine(line.text, line.boundingBox?.toOcrBounds())
                                            },
                                        )
                                    },
                                )
                            },
                        )
                    } else {
                        continuation.resume(ImageOcrResult.Failure.RecognitionFailed)
                    }
                }
            }
        }
    }
}

private fun Rect.toOcrBounds() = OcrBounds(left, top, right, bottom)
