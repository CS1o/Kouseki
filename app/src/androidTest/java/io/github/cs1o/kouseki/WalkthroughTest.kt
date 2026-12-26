package io.github.cs1o.kouseki

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.cs1o.kouseki.settings.Language
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.Collections

/**
 * Geht einmal durch die ganze App und legt von jedem Schritt ein Bild ab.
 * Nur im Emulator, denn am Ende wird die Testversion wieder deinstalliert.
 *
 * Bilder: app/build/outputs/connected_android_test_additional_output
 */
@RunWith(AndroidJUnit4::class)
class WalkthroughTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val automation = instrumentation.uiAutomation
    private val context: Context = instrumentation.targetContext
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val received = Collections.synchronizedList(mutableListOf<String>())
    private val report = StringBuilder()
    private lateinit var folder: File
    private lateinit var activity: Activity
    private var session: MediaSession? = null
    private var silence: AudioTrack? = null

    private val width get() = context.resources.displayMetrics.widthPixels.toFloat()
    private val height get() = context.resources.displayMetrics.heightPixels.toFloat()

    @Before fun prepare() {
        assumeTrue("Nur im Emulator", Build.HARDWARE in setOf("ranchu", "goldfish"))
        folder = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")?.let(::File)
            ?: File(context.filesDir, "walkthrough")
        folder.mkdirs()
        prefs.edit().clear().commit()
        shell("cmd notification allow_listener ${context.packageName}/io.github.cs1o.kouseki.media.MediaAccessService")
        shell("input keyevent KEYCODE_WAKEUP")
        shell("wm dismiss-keyguard")
        instrumentation.runOnMainSync(::startFakePlayer)
        start()
    }

    @After fun finish() {
        silence?.release()
        instrumentation.runOnMainSync { session?.release() }
        if (::folder.isInitialized) File(folder, "report.txt").writeText(report.toString())
    }

    @Test fun walkthrough() {
        SystemClock.sleep(1500)
        picture("01-start")
        assertTrue("Titel fehlt", visible("Night Drive"))

        // Gesten: Bild während des Zeichnens und kurz nach dem Loslassen
        val left = width * 0.33f
        val right = width * 0.67f
        val top = height * 0.30f
        val middle = height * 0.45f
        val bottom = height * 0.60f
        draw("02-next", listOf(listOf(left to top, right to middle, left to bottom)))
        draw("03-previous", listOf(listOf(right to bottom, left to middle, right to top)))
        draw("04-playpause", listOf(listOf(left to top, left to bottom), listOf(right to top, right to bottom)))
        report.appendLine("Beim Player angekommen: $received")
        assertEquals(listOf("next", "previous", "pause"), received.toList())

        // Einstellungen
        longPress()
        SystemClock.sleep(900)
        picture("05-settings")
        click("System language")
        SystemClock.sleep(700)
        picture("06-languages")
        click("Deutsch")
        SystemClock.sleep(1800)
        activity = current()
        picture("07-german")
        assertTrue("Sprache nicht gewechselt", visible("Einstellungen"))
        assertEquals("de", prefs.getString("language", null))

        click("Grün")
        SystemClock.sleep(400)
        picture("08-green")
        click("Farben des Handys verwenden")
        SystemClock.sleep(400)
        picture("09-dynamic")
        click("Zurück")
        SystemClock.sleep(700)
        draw("10-dynamic-trail", listOf(listOf(left to top, right to middle, left to bottom)))

        for (language in Language.entries) {
            prefs.edit().putString("language", language.tag).putBoolean("dynamic_color", false)
                .putString("accent", "BLUE").commit()
            restart()
            picture("20-${language.tag}-control")
            longPress()
            SystemClock.sleep(900)
            picture("21-${language.tag}-settings")
            repeat(3) { page ->
                swipeUp()
                SystemClock.sleep(900)
                picture("21-${language.tag}-settings-${page + 2}")
            }
            restart()
        }

        // Beim Sperren schließt sich die App
        shell("input keyevent KEYCODE_SLEEP")
        SystemClock.sleep(2500)
        assertTrue("App ist nach dem Sperren noch offen", activity.isFinishing || activity.isDestroyed)
        report.appendLine("Beim Sperren geschlossen")
        shell("input keyevent KEYCODE_WAKEUP")
    }

    // --- Hilfen ---

    private fun start() {
        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        activity = instrumentation.startActivitySync(intent)
    }

    private fun restart() {
        instrumentation.runOnMainSync { activity.finishAndRemoveTask() }
        SystemClock.sleep(500)
        start()
        SystemClock.sleep(1200)
    }

    /** Nach einem Sprachwechsel gibt es eine neue Activity. */
    private fun current(): Activity {
        var found: Activity? = null
        instrumentation.runOnMainSync {
            found = androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry.getInstance()
                .getActivitiesInStage(androidx.test.runner.lifecycle.Stage.RESUMED).firstOrNull()
        }
        return checkNotNull(found) { "Keine Activity sichtbar" }
    }

    /** Player mit Titel und Länge, der die Medientasten mitschreibt. Stille, damit er als aktiv gilt. */
    private fun startFakePlayer() {
        val rate = 8000
        silence = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
            .setAudioFormat(
                AudioFormat.Builder().setSampleRate(rate).setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(rate * 2)
            .build().apply {
                write(ShortArray(rate), 0, rate)
                setLoopPoints(0, rate, -1)
                play()
            }
        session = MediaSession(context, "walkthrough").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onSkipToNext() { received += "next" }
                override fun onSkipToPrevious() { received += "previous" }
                override fun onPlay() { received += "play" }
                override fun onPause() { received += "pause" }
            })
            setMetadata(
                MediaMetadata.Builder()
                    .putString(MediaMetadata.METADATA_KEY_TITLE, "Night Drive")
                    .putString(MediaMetadata.METADATA_KEY_ARTIST, "Kouseki")
                    .putLong(MediaMetadata.METADATA_KEY_DURATION, 215_000)
                    .build(),
            )
            setPlaybackState(
                PlaybackState.Builder()
                    .setActions(
                        PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE or
                            PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SKIP_TO_PREVIOUS,
                    )
                    .setState(PlaybackState.STATE_PLAYING, 83_000, 1f)
                    .build(),
            )
            isActive = true
        }
    }

    /** Zieht mit einem Finger je Linie durch die Eckpunkte. */
    private fun draw(name: String, fingers: List<List<Pair<Float, Float>>>) {
        val steps = 24
        val paths = fingers.map { corners ->
            val legs = corners.size - 1
            List(steps + 1) { k ->
                val position = k.toFloat() / steps * legs
                val leg = position.toInt().coerceAtMost(legs - 1)
                val f = position - leg
                val (x0, y0) = corners[leg]
                val (x1, y1) = corners[leg + 1]
                (x0 + (x1 - x0) * f) to (y0 + (y1 - y0) * f)
            }
        }
        val down = SystemClock.uptimeMillis()
        fun send(action: Int, step: Int, count: Int) {
            val properties = Array(count) { i ->
                MotionEvent.PointerProperties().apply { id = i; toolType = MotionEvent.TOOL_TYPE_FINGER }
            }
            val coordinates = Array(count) { i ->
                MotionEvent.PointerCoords().apply {
                    x = paths[i][step].first; y = paths[i][step].second; pressure = 1f; size = 1f
                }
            }
            val event = MotionEvent.obtain(
                down, SystemClock.uptimeMillis(), action, count, properties, coordinates,
                0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0,
            )
            automation.injectInputEvent(event, true)
            event.recycle()
        }
        val pointer = 1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT
        send(MotionEvent.ACTION_DOWN, 0, 1)
        if (paths.size == 2) send(MotionEvent.ACTION_POINTER_DOWN or pointer, 0, 2)
        for (k in 1..steps) {
            send(MotionEvent.ACTION_MOVE, k, paths.size)
            SystemClock.sleep(12)
        }
        picture("$name-trail")
        if (paths.size == 2) send(MotionEvent.ACTION_POINTER_UP or pointer, steps, 2)
        send(MotionEvent.ACTION_UP, steps, 1)
        SystemClock.sleep(120)
        picture("$name-symbol")
        SystemClock.sleep(1500)
    }

    private fun longPress() {
        shell("input swipe ${(width / 2).toInt()} ${(height / 2).toInt()} ${(width / 2).toInt()} ${(height / 2).toInt()} 1300")
    }

    private fun swipeUp() {
        shell("input swipe ${(width / 2).toInt()} ${(height * 0.8f).toInt()} ${(width / 2).toInt()} ${(height * 0.25f).toInt()} 500")
    }

    private fun shell(command: String) {
        android.os.ParcelFileDescriptor.AutoCloseInputStream(automation.executeShellCommand(command)).use { it.readBytes() }
    }

    private fun find(text: String): AccessibilityNodeInfo? {
        fun search(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
            if (node == null) return null
            if (node.text?.toString() == text || node.contentDescription?.toString() == text) return node
            for (i in 0 until node.childCount) search(node.getChild(i))?.let { return it }
            return null
        }
        return search(automation.rootInActiveWindow)
    }

    private fun visible(text: String): Boolean {
        repeat(20) {
            if (find(text) != null) return true
            SystemClock.sleep(150)
        }
        return false
    }

    private fun click(text: String) {
        assertTrue("Nicht gefunden: $text", visible(text))
        var node = find(text)
        while (node != null && !node.isClickable) node = node.parent
        assertTrue("Nicht antippbar: $text", node?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true)
    }

    private fun picture(name: String) {
        val bitmap = automation.takeScreenshot() ?: return
        File(folder, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}
