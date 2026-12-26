package io.github.cs1o.kouseki.settings

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Rect
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

enum class BackgroundMode { BLACK, IMAGE }

data class AppSettings(
    val backgroundMode: BackgroundMode = BackgroundMode.BLACK,
    /** Abdunklung des Hintergrundbilds, 0 = keine, 0.9 = fast schwarz */
    val dim: Float = 0.4f,
    val showHints: Boolean = true,
    val showTrail: Boolean = true,
    val showTrackInfo: Boolean = true,
    /** Balken mit Abspielposition und Liedlänge */
    val showProgress: Boolean = true,
    val keepScreenOn: Boolean = true,
    /** null = Sprache des Systems */
    val language: Language? = null,
    /** Farbe für Schweif, Balken und Bedienelemente */
    val accent: AccentColor = AccentColor.BLUE,
    /** Farbe des Handys statt [accent] (ab Android 12) */
    val dynamicColor: Boolean = false,
    /** App schließen, wenn das Handy gesperrt wird */
    val closeOnLock: Boolean = true,
    /** App schließen, wenn die Bluetooth-Audioverbindung abbricht */
    val closeOnBluetoothLost: Boolean = true,
    /** Ändert sich bei jedem neuen Bild, damit es neu geladen wird. */
    val imageVersion: Long = 0L,
)

class SettingsStore(private val context: Context) {

    private val prefs = preferences(context)
    private val _state = MutableStateFlow(load())
    val state: StateFlow<AppSettings> = _state.asStateFlow()

    val imageFile: File get() = File(context.filesDir, "background_image")

    fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_state.value)
        save(next)
        _state.value = next
    }

    /** Bereinigtes, verkleinertes Original – Grundlage, um den Ausschnitt später neu zu wählen. */
    val sourceFile: File get() = File(context.filesDir, "background_source")

    /** Frisch gewähltes Bild, das noch nicht zugeschnitten/bestätigt wurde. */
    val pendingSourceFile: File get() = File(context.filesDir, "background_source_pending")

    private val maxScreenDim: Int
        get() = context.resources.displayMetrics.let { maxOf(it.widthPixels, it.heightPixels) }

    /**
     * Übernimmt das gewählte Bild als "wartendes" Original.
     *
     * Das Bild wird NICHT byte-genau kopiert, sondern dekodiert und als JPEG neu gespeichert:
     *  - EXIF-Daten (GPS, Aufnahmezeit, Gerät) fallen weg; die Drehung wendet ImageDecoder vorher an
     *  - die kurze Seite wird auf die lange Bildschirmseite begrenzt (genug Reserve zum Zoomen)
     */
    suspend fun importPendingSource(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        guarded {
            val limit = maxScreenDim
            val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width
                val h = info.size.height
                val scale = minOf(1f, limit.toFloat() / minOf(w, h))
                if (scale < 1f) decoder.setTargetSize(maxOf(1, (w * scale).toInt()), maxOf(1, (h * scale).toInt()))
            }
            writeJpeg(bitmap, pendingSourceFile)
        }
    }

    /**
     * Speichert den gewählten Ausschnitt von [source] als Hintergrund.
     * War [source] das wartende Original, wird es danach zum festen Original.
     */
    suspend fun saveCrop(source: File, crop: Rect): Boolean = withContext(Dispatchers.IO) {
        guarded {
            val full = BitmapFactory.decodeFile(source.path) ?: error("Bild nicht lesbar")
            val cropped = Bitmap.createBitmap(full, crop.left, crop.top, crop.width(), crop.height())
            if (cropped !== full) full.recycle()
            val scale = minOf(1f, maxScreenDim.toFloat() / maxOf(cropped.width, cropped.height))
            val out = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    cropped, maxOf(1, (cropped.width * scale).toInt()), maxOf(1, (cropped.height * scale).toInt()), true,
                ).also { if (it !== cropped) cropped.recycle() }
            } else {
                cropped
            }
            writeJpeg(out, imageFile)
            if (source == pendingSourceFile) moveFile(pendingSourceFile, sourceFile)
        }
    }

    fun discardPendingSource() {
        pendingSourceFile.delete()
    }

    /** Schreibt atomar über eine Temp-Datei, die in jedem Fall wieder entfernt wird. */
    private fun writeJpeg(bitmap: Bitmap, target: File) {
        val tmp = File(target.parentFile, target.name + ".tmp")
        try {
            tmp.outputStream().use { out ->
                check(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)) { "JPEG-Kodierung fehlgeschlagen" }
            }
            moveFile(tmp, target)
        } finally {
            bitmap.recycle()
            tmp.delete()
        }
    }

    private fun moveFile(from: File, to: File) {
        if (!from.renameTo(to)) {
            from.copyTo(to, overwrite = true)
            from.delete()
        }
    }

    private inline fun guarded(block: () -> Unit): Boolean = try {
        block()
        true
    } catch (_: Exception) {
        false
    } catch (_: OutOfMemoryError) {
        false
    }

    private fun load() = AppSettings(
        backgroundMode = runCatching {
            BackgroundMode.valueOf(prefs.getString("bg_mode", null) ?: "BLACK")
        }.getOrDefault(BackgroundMode.BLACK),
        dim = prefs.getFloat("dim", 0.4f),
        showHints = prefs.getBoolean("hints", true),
        showTrail = prefs.getBoolean("trail", true),
        showTrackInfo = prefs.getBoolean("track", true),
        showProgress = prefs.getBoolean("progress", true),
        keepScreenOn = prefs.getBoolean("screen_on", true),
        language = languageIn(prefs),
        accent = AccentColor.entries.firstOrNull { it.name == prefs.getString("accent", null) } ?: AccentColor.BLUE,
        dynamicColor = prefs.getBoolean("dynamic_color", false),
        closeOnLock = prefs.getBoolean("close_on_lock", true),
        closeOnBluetoothLost = prefs.getBoolean("close_on_bt_lost", true),
        imageVersion = prefs.getLong("img_version", 0L),
    )

    private fun save(s: AppSettings) {
        prefs.edit()
            .putString("bg_mode", s.backgroundMode.name)
            .putFloat("dim", s.dim)
            .putBoolean("hints", s.showHints)
            .putBoolean("trail", s.showTrail)
            .putBoolean("track", s.showTrackInfo)
            .putBoolean("progress", s.showProgress)
            .putBoolean("screen_on", s.keepScreenOn)
            .putString("language", s.language?.tag)
            .putString("accent", s.accent.name)
            .putBoolean("dynamic_color", s.dynamicColor)
            .putBoolean("close_on_lock", s.closeOnLock)
            .putBoolean("close_on_bt_lost", s.closeOnBluetoothLost)
            .putLong("img_version", s.imageVersion)
            .apply()
    }

    companion object {
        private fun preferences(context: Context) = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

        private fun languageIn(prefs: SharedPreferences): Language? {
            val tag = prefs.getString("language", null)
            return Language.entries.firstOrNull { it.tag == tag }
        }

        /** Wird schon beim Aufbau der Activity gebraucht, bevor es einen Store gibt. */
        fun savedLanguage(context: Context): Language? = languageIn(preferences(context))
    }
}
