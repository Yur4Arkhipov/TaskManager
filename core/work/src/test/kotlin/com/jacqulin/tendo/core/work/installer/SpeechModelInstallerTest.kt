package com.jacqulin.tendo.core.work.installer

import com.jacqulin.taskmanager.core.network.speechmodel.SpeechModelNetworkException
import com.jacqulin.taskmanager.core.network.speechmodel.SpeechModelRemoteDataSource
import com.jacqulin.taskmanager.core.storage.speechmodel.SpeechModelStorage
import com.jacqulin.tendo.core.work.catalog.SpeechModelCatalog
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import kotlin.coroutines.cancellation.CancellationException

class SpeechModelInstallerTest {
    private val model = SpeechModelCatalog().getAll().single()
    private val storage = FakeStorage()
    private val urls = mutableListOf<String>()
    private val progress = mutableListOf<Int>()
    private var onRequest: (String) -> Unit = {}

    private val network = object : SpeechModelRemoteDataSource {
        override suspend fun download(
            url: String,
            outputStream: OutputStream,
            onProgress: suspend (Long, Long?) -> Unit,
        ) {
            urls.add(url)
            onRequest(url)
            val asset = model.assets.single { it.url == url || it.mirrorUrl == url }
            onProgress(asset.sizeBytes / 2, null)
            onProgress(asset.sizeBytes, null)
        }
    }

    private fun install() = runBlocking {
        SpeechModelInstaller(network, storage).install(model) { progress.add(it) }
    }

    @Test
    fun downloadsBothFilesOnceAndPublishesProgressAfterVerification() {
        install()
        assertEquals(listOf(model.recognizer.url, model.vad.url), urls)
        assertTrue(progress.zipWithNext().all { (a, b) -> a < b })
        assertEquals(100, progress.last())
        urls.clear()
        install()
        assertTrue(urls.isEmpty())
    }

    @Test
    fun upgradesAnExistingInstallationWithOnlyTheMissingDetector() {
        storage.files[model.id] = model.recognizer.sizeBytes
        storage.free = model.vad.sizeBytes
        install()
        assertEquals(listOf(model.vad.url), urls)
    }

    @Test
    fun corruptDetectorIsRemovedAndValidWeightsAreReusedOnRetry() {
        storage.corrupted = model.vad.id
        assertThrows(SpeechModelInstallException.CorruptedFile::class.java) { install() }
        assertFalse(100 in progress)
        assertFalse(model.vad.id in storage.files)
        storage.corrupted = null
        urls.clear()
        install()
        assertEquals(listOf(model.vad.url), urls)
    }

    @Test
    fun mirrorIsUsedOnlyOnNetworkFailure() {
        onRequest = { if (it == model.recognizer.url) throw SpeechModelNetworkException.Http(503) }
        install()
        assertEquals(listOf(model.recognizer.url, model.recognizer.mirrorUrl, model.vad.url), urls)
    }

    @Test
    fun cancellationDoesNotStartAnotherDownload() {
        onRequest = { throw CancellationException() }
        assertThrows(CancellationException::class.java) { install() }
        assertEquals(listOf(model.recognizer.url), urls)
        assertTrue(storage.files.isEmpty())
    }

    @Test
    fun checksTotalSpaceBeforeAnyRequest() {
        storage.free = model.downloadBytes - 1
        assertThrows(SpeechModelInstallException.NotEnoughStorage::class.java) { install() }
        assertTrue(urls.isEmpty())
    }

    private class FakeStorage : SpeechModelStorage {
        val files = mutableMapOf<String, Long>()
        var corrupted: String? = null
        var free = Long.MAX_VALUE

        override suspend fun isInstalled(modelId: String, expectedSize: Long) = files[modelId] == expectedSize

        override suspend fun verifyChecksum(modelId: String, expectedSha256: String) =
            modelId in files && modelId != corrupted

        override suspend fun getAvailableSpace() = free

        override suspend fun writeModel(modelId: String, expectedSize: Long, write: suspend (OutputStream) -> Unit) {
            write(ByteArrayOutputStream())
            files[modelId] = expectedSize
        }

        override suspend fun delete(modelId: String) {
            files.remove(modelId)
        }

        override suspend fun getModelFile(modelId: String): File = error("No real files needed")
    }
}
