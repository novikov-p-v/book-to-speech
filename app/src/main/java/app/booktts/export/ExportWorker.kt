package app.booktts.export

import android.content.Context
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.documentfile.provider.DocumentFile
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import app.booktts.BookTtsApp
import app.booktts.R
import app.booktts.data.LibraryRepository
import app.booktts.data.Settings
import app.booktts.text.SpeechTextPreparer
import app.booktts.tts.TtsEngine
import app.booktts.voice.EspeakDataPatch
import app.booktts.voice.VoiceRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Converts a book (or selected chapters) into one .m4a file per chapter inside a user-chosen folder.
 * Already exported chapters are skipped, so a cancelled export can be resumed.
 */
@HiltWorker
class ExportWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val library: LibraryRepository,
    private val voices: VoiceRepository,
    private val settings: Settings,
    private val speechText: SpeechTextPreparer,
    private val espeakPatch: EspeakDataPatch,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.Default) {
        val bookId = inputData.getString(KEY_BOOK) ?: return@withContext Result.failure()
        val tree = inputData.getString(KEY_TREE)?.let(Uri::parse) ?: return@withContext Result.failure()
        val book = library.get(bookId) ?: return@withContext Result.failure(workDataOf(KEY_ERROR to "Book not found"))
        val voice = voices.voiceFor(book)
            ?: return@withContext Result.failure(workDataOf(KEY_ERROR to "No voice installed for ${book.lang}"))
        val content = library.loadContent(bookId)

        val root = DocumentFile.fromTreeUri(applicationContext, tree)
            ?: return@withContext Result.failure(workDataOf(KEY_ERROR to "Folder not accessible"))
        val folderName = sanitize(book.title)
        // The picker reopens in the last used folder, often this book's own: use it instead of nesting another one.
        val folder = root.takeIf { it.name == folderName }
            ?: root.findFile(folderName)?.takeIf { it.isDirectory }
            ?: root.createDirectory(folderName)
            ?: return@withContext Result.failure(workDataOf(KEY_ERROR to "Cannot create folder"))

        val selected = inputData.getIntArray(KEY_CHAPTERS)
            ?.filter { it in content.chapters.indices }?.distinct()?.sorted()
            ?: content.chapters.indices.toList()
        val engine = TtsEngine()
        val total = selected.size
        try {
            setForeground(foregroundInfo(book.title, 0, total, 0f))
            engine.load(voice, settings.threadsFor(voice.model.type), espeakPatch.dataDirFor(voice.model))
            val speed = settings.speed
            val sr = engine.sampleRate
            val pauseFrames = sr * settings.paragraphPauseMs / 1000
            val gapFrames = sr * 120 / 1000

            val totalChunks = selected.sumOf { content.chapterRange(it).count() }.coerceAtLeast(1)
            var chunksDone = 0
            var lastReport = 0L

            /** [n] = index of the current chapter in [selected]; shown to the user counting from 1. */
            suspend fun report(n: Int) {
                val fraction = chunksDone.toFloat() / totalChunks
                setProgress(workDataOf(KEY_CHAPTER to n + 1, KEY_TOTAL to total, KEY_FRACTION to fraction))
                setForeground(foregroundInfo(book.title, n + 1, total, fraction))
                lastReport = SystemClock.elapsedRealtime()
            }

            for ((n, i) in selected.withIndex()) {
                val chapter = content.chapters[i]
                coroutineContext.ensureActive()
                report(n)
                val name = "%03d - %s.m4a".format(i + 1, sanitize(chapter.title)).take(120)
                val existing = folder.findFile(name)
                if (existing != null && existing.length() > 0) {
                    chunksDone += content.chapterRange(i).count()
                    continue
                }

                // Not cacheDir: Android purges it when storage is low, even while the file is being written.
                val tmp = File(applicationContext.noBackupFilesDir, "export_$bookId.m4a")
                try {
                    val encoder = AacEncoder(tmp, sr)
                    try {
                        for (ci in content.chapterRange(i)) {
                            coroutineContext.ensureActive()
                            val chunk = content.chunks[ci]
                            val text = speechText.prepare(chunk.text, book.lang)
                            val pcm = engine.generate(text, voice.sid, speed, book.lang, settings.qualitySteps)
                            val gap = if (chunk.paragraphEnd || chunk.heading) pauseFrames else gapFrames
                            encoder.write(pcm.copyOf(pcm.size + gap))
                            chunksDone++
                            if (SystemClock.elapsedRealtime() - lastReport >= REPORT_INTERVAL_MS) report(n)
                        }
                        encoder.finish()
                    } catch (e: Throwable) {
                        encoder.release()
                        throw e
                    }
                    existing?.delete()
                    val out = folder.createFile("audio/mp4", name)
                        ?: error("Cannot create $name")
                    applicationContext.contentResolver.openOutputStream(out.uri)!!.use { os ->
                        tmp.inputStream().use { it.copyTo(os) }
                    }
                } finally {
                    tmp.delete()
                }
            }
            Result.success()
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Result.failure(workDataOf(KEY_ERROR to (e.message ?: e.javaClass.simpleName)))
        } finally {
            engine.release()
        }
    }

    private fun sanitize(s: String) = s.replace(Regex("""[\\/:*?"<>|\n\r\t]"""), "_").trim().ifEmpty { "book" }

    private fun foregroundInfo(title: String, chapter: Int, total: Int, fraction: Float): ForegroundInfo {
        val n = NotificationCompat.Builder(applicationContext, BookTtsApp.CHANNEL_WORK)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(applicationContext.getString(R.string.exporting, title))
            .setContentText("$chapter / $total")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, (fraction * 100).toInt(), chapter == 0)
            .addAction(0, applicationContext.getString(R.string.cancel), WorkManager.getInstance(applicationContext).createCancelPendingIntent(id))
            .build()
        return if (Build.VERSION.SDK_INT >= 29) {
            ForegroundInfo(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(NOTIF_ID, n)
        }
    }

    companion object {
        private const val NOTIF_ID = 2001
        private const val REPORT_INTERVAL_MS = 1000L
        const val KEY_BOOK = "book"
        const val KEY_TREE = "tree"
        const val KEY_CHAPTERS = "chapters"
        /** Number of the chapter being exported, counting from 1. */
        const val KEY_CHAPTER = "chapter"
        const val KEY_TOTAL = "total"
        /** Share of the selected text already exported, 0..1. */
        const val KEY_FRACTION = "fraction"
        const val KEY_ERROR = "error"

        fun uniqueName(bookId: String) = "export-$bookId"

        /** [chapters] = chapter indices to export; null exports the whole book. */
        fun enqueue(context: Context, bookId: String, tree: Uri, chapters: IntArray? = null) {
            val data = workDataOf(KEY_BOOK to bookId, KEY_TREE to tree.toString())
                .let { d -> if (chapters == null) d else androidx.work.Data.Builder().putAll(d).putIntArray(KEY_CHAPTERS, chapters).build() }
            val req = OneTimeWorkRequestBuilder<ExportWorker>()
                .setInputData(data)
                .addTag("export")
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(uniqueName(bookId), ExistingWorkPolicy.KEEP, req)
        }

        fun cancel(context: Context, bookId: String) {
            WorkManager.getInstance(context).cancelUniqueWork(uniqueName(bookId))
        }
    }
}
