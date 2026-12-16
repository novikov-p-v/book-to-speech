package app.booktts.ui

import androidx.lifecycle.ViewModel
import app.booktts.playback.PlaybackController
import app.booktts.tts.VoicePreview
import app.booktts.voice.Voice
import app.booktts.voice.VoiceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject

@HiltViewModel
class VoicePickerViewModel @Inject constructor(
    private val voices: VoiceRepository,
    private val playback: PlaybackController,
    val preview: VoicePreview,
) : ViewModel() {
    val installedVoices = voices.installed

    fun voicesFor(lang: String): List<Voice> = voices.voicesFor(lang)

    fun pausePlayback() = playback.pause()
}
