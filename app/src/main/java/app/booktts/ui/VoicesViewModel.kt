package app.booktts.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import app.booktts.data.LibraryRepository
import app.booktts.data.Settings
import app.booktts.playback.PlaybackController
import app.booktts.tts.VoicePreview
import app.booktts.voice.EspeakDataPatch
import app.booktts.voice.Voice
import app.booktts.voice.VoiceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject

@HiltViewModel
class VoicesViewModel @Inject constructor(
    private val voices: VoiceRepository,
    private val playback: PlaybackController,
    private val espeakPatch: EspeakDataPatch,
    library: LibraryRepository,
    val settings: Settings,
    val preview: VoicePreview,
) : ViewModel() {
    val books = library.books
    val installedVoices = voices.installed
    val catalog get() = voices.catalog
    val stressDictAvailable get() = espeakPatch.available

    fun defaultVoiceFor(lang: String): Voice? = voices.defaultFor(lang)

    fun setDefaultVoice(lang: String, voice: Voice) {
        settings.setDefaultVoice(lang, voice.ref.encode())
        playback.refreshVoice()
    }

    suspend fun importArchive(uri: Uri) {
        voices.importArchive(uri)
    }

    /** Picks up models installed by the download worker. */
    fun refresh() {
        voices.refresh()
        playback.refreshVoice()
    }

    fun delete(id: String) {
        voices.delete(id)
        playback.refreshVoice()
    }
}
