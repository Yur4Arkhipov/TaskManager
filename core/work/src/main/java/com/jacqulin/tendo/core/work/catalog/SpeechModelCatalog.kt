package com.jacqulin.tendo.core.work.catalog

import com.jacqulin.taskmanager.core.model.voice.SpeechAsset
import com.jacqulin.taskmanager.core.model.voice.SpeechLanguage
import com.jacqulin.taskmanager.core.model.voice.SpeechModel
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SpeechModelCatalog @Inject constructor() {

    private val models = listOf(
        SpeechModel(
            languages = setOf(SpeechLanguage.RUSSIAN, SpeechLanguage.ENGLISH),
            recognizer = SpeechAsset(
                id = "en-ru-uk",
                url = "$BASE_URL/en-ru-uk.tzf.gz",
                mirrorUrl = "$MIRROR/en-ru-uk.tzf.gz",
                sizeBytes = 33_400_935L,
                sha256 = "5215d4e6c90b9c119f1267862d83833ba5b6ea9c28c5df4ebefe4265e26f2f53",
            ),
            version = 1,
            vad = SpeechAsset(
                id = "silero_vad",
                url = "$BASE_URL/silero_vad.onnx.gz",
                mirrorUrl = "$MIRROR/silero_vad.onnx.gz",
                sizeBytes = 1_936_861L,
                sha256 = "4f4fd094f7d05a852d037c5c190c91fd2c0b87047f4f788da63ad7322e7fbc13",
            ),
        ),
    )

    fun getAll(): List<SpeechModel> = models

    fun getById(modelId: String): SpeechModel? =
        models.find { it.id == modelId }

    fun getByLanguage(
        language: SpeechLanguage,
    ): SpeechModel? =
        models.find { language in it.languages }

    private companion object {
        const val REVISION =
            "0b8ad96c026b90e3d47e20fa2b3d7b0c87a68239"

        const val MIRROR =
            "https://raw.githubusercontent.com/dkaraush/tinyasr/ded454fb883c967cbb970a866170ada4b7f85fc9/models"

        const val BASE_URL =
            "https://huggingface.co/TelegramMessenger/TinyASR/resolve/$REVISION/models"
    }
}
