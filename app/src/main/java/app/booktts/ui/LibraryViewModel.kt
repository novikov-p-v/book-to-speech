package app.booktts.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import app.booktts.data.Book
import app.booktts.data.LibraryRepository
import app.booktts.playback.PlaybackController
import app.booktts.voice.VoiceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import jakarta.inject.Inject

@HiltViewModel
class LibraryViewModel @Inject constructor(
    val library: LibraryRepository,
    private val voices: VoiceRepository,
    val playback: PlaybackController,
) : ViewModel() {
    val books = library.books
    val installedVoices = voices.installed
    val catalog get() = voices.catalog

    suspend fun import(uri: Uri): Book = library.import(uri)

    fun delete(id: String) {
        playback.close(id)
        library.delete(id)
    }
}