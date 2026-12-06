package com.jesjobom.ararai.ui

import android.net.Uri
import com.jesjobom.ararai.chat.FileChatMediaRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import java.io.File

@RunWith(RobolectricTestRunner::class)
class ChatSharedAudioImportTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun `copies a supported WAV into app owned storage`() {
        val resolver = RuntimeEnvironment.getApplication().contentResolver
        val uri = Uri.parse("content://media.example/clip")
        val bytes = createWavHeader(320L) + ByteArray(320)
        shadowOf(resolver).registerInputStream(uri, bytes.inputStream())

        val audio = importSharedAudio(resolver, FileChatMediaRepository(temporaryFolder.root), uri)

        assertEquals(temporaryFolder.root, File(audio.uri).parentFile)
        assertEquals(bytes.toList(), File(audio.uri).readBytes().toList())
        assertEquals(10L, audio.durationMillis)
    }

    @Test
    fun `rejects truncated WAV and cleans up the incomplete copy`() {
        val resolver = RuntimeEnvironment.getApplication().contentResolver
        val uri = Uri.parse("content://media.example/clip")
        shadowOf(resolver).registerInputStream(uri, (createWavHeader(320L) + ByteArray(4)).inputStream())

        assertThrows(IllegalArgumentException::class.java) {
            importSharedAudio(resolver, FileChatMediaRepository(temporaryFolder.root), uri)
        }
        assertTrue(temporaryFolder.root.listFiles().orEmpty().isEmpty())
    }
}
