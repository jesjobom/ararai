package com.jesjobom.ararai.ui

import androidx.annotation.StringRes
import com.jesjobom.ararai.R

enum class UserMessageKey(@get:StringRes val resId: Int) {
    ModelAvailable(R.string.chat_model_available),
    ModelUnavailable(R.string.error_model_unavailable),
    GenerationFailed(R.string.error_generation_failed),
    SharedImageUnavailable(R.string.chat_shared_image_unavailable),
    SharedImageImportFailed(R.string.chat_share_invalid),
    SharedAudioUnavailable(R.string.chat_shared_audio_unavailable),
    SharedAudioImportFailed(R.string.chat_shared_audio_invalid),
    ModelLoadingFailed(R.string.error_model_loading_failed),
    NoFinalAnswer(R.string.chat_no_final_answer),
    TextToSpeechUnavailable(R.string.error_tts_unavailable),
    TextToSpeechInitializationFailed(R.string.error_tts_initialization_failed),
    TextToSpeechVoiceUnavailable(R.string.error_tts_voice_unavailable),
    TextToSpeechPlaybackFailed(R.string.error_tts_playback_failed),
    TextToSpeechRateFailed(R.string.error_tts_rate_failed),
    TextToSpeechStartFailed(R.string.error_tts_start_failed),
}
