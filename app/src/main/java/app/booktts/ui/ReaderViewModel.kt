package app.booktts.ui

import androidx.lifecycle.ViewModel
import app.booktts.data.Settings
import app.booktts.playback.PlaybackController
import app.booktts.voice.Voice
import app.booktts.voice.VoiceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject

@HiltViewModel
class ReaderViewModel @Inject constructor(
    val playback: PlaybackController,
    private val voices: VoiceRepository,
    settings: Settings,
) : ViewModel() {
    val speed = settings.speedFlow
    val installedVoices = voices.installed

    fun defaultVoiceFor(lang: String): Voice? = voices.defaultFor(lang)
}
