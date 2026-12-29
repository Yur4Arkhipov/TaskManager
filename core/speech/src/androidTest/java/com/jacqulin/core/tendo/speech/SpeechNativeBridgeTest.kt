package com.jacqulin.core.tendo.speech

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.zip.GZIPOutputStream

@RunWith(AndroidJUnit4::class)
class SpeechNativeBridgeTest {
    @Test
    fun loadsTinyAsr() {
        assertEquals(10, SpeechNativeBridge.version())
    }

    @Test
    fun rejectsInvalidWeightsWithoutCrashing() {
        val dir = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        val file = File.createTempFile("invalid", ".gz", dir)
        try {
            GZIPOutputStream(file.outputStream()).use { it.write(byteArrayOf(1, 2)) }
            assertThrows(IllegalStateException::class.java) {
                SpeechNativeBridge.openSession(file.path, file.path, "ru")
            }
        } finally {
            file.delete()
        }
    }
}
