package com.jacqulin.tendo.core.work.installer

import android.util.Log
import kotlinx.coroutines.delay
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

class SpeechModelInstaller @Inject constructor() {

    suspend fun install(
        modelId: String,
        onProgress: suspend (Int) -> Unit,
    ) {
        Log.d(TAG, "Installing model: $modelId")

        for (progress in 0..100 step 10) {
            onProgress(progress)

            delay(1.seconds)
        }
    }

    private companion object {
        const val TAG = "SpeechModelInstaller"
    }
}
