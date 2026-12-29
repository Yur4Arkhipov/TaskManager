package com.jacqulin.taskmanager.core.domain.settings

import com.jacqulin.taskmanager.core.data.repository.UserDataRepository
import com.jacqulin.taskmanager.core.model.voice.SpeechLanguage
import javax.inject.Inject

class SetSpeechLanguageUseCase @Inject constructor(
    private val userDataRepository: UserDataRepository,
) {
    suspend operator fun invoke(language: SpeechLanguage) =
        userDataRepository.setSpeechLanguage(language)
}
