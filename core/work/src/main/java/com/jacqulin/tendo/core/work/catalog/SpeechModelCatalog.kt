package com.jacqulin.tendo.core.work.catalog

import com.jacqulin.taskmanager.core.model.voice.SpeechLanguage
import com.jacqulin.taskmanager.core.model.voice.SpeechModel
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SpeechModelCatalog @Inject constructor() {

    private val models = listOf(
        SpeechModel(
            id = "en-ru-uk",
            languages = setOf(
                SpeechLanguage.ENGLISH,
                SpeechLanguage.RUSSIAN,
                SpeechLanguage.UKRAINIAN,
            ),
            url = "$BASE_URL/en-ru-uk.tzf.gz",
            sizeBytes = 33_400_935L,
            sha256 = "5215d4e6c90b9c119f1267862d83833ba5b6ea9c28c5df4ebefe4265e26f2f53",
            version = 1,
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
            "444b8ff30da9237f4b0e9532bf483d158dde40cb"

        const val BASE_URL =
            "https://huggingface.co/TelegramMessenger/TinyASR/resolve/$REVISION/models"
    }
}