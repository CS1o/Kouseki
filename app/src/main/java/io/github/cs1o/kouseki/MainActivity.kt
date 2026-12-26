package io.github.cs1o.kouseki

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.cs1o.kouseki.media.MediaControl
import io.github.cs1o.kouseki.settings.AppSettings
import io.github.cs1o.kouseki.settings.BackgroundMode
import io.github.cs1o.kouseki.settings.Languages
import io.github.cs1o.kouseki.settings.SettingsStore
import io.github.cs1o.kouseki.system.AutoCloser
import io.github.cs1o.kouseki.ui.ControlScreen
import io.github.cs1o.kouseki.ui.CropScreen
import io.github.cs1o.kouseki.ui.LicensesScreen
import io.github.cs1o.kouseki.ui.SettingsScreen
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        applyOverrideConfiguration(Languages.overrideFor(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideSystemBars()

        val store = SettingsStore(applicationContext)
        val media = MediaControl(applicationContext)
        lifecycle.addObserver(AutoCloser(this) { store.state.value })

        setContent {
            val settings by store.state.collectAsStateWithLifecycle()
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Color.Black,
                    surface = Color.Black,
                    primary = accentColor(settings),
                    onPrimary = Color.Black,
                ),
            ) {
                App(settings, store, media, onDoubleTap = ::showSystemBarsTemporarily)
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private val hideBarsRunnable = Runnable { hideSystemBars() }

    /** Status- und Navigationsleiste für ein paar Sekunden zeigen, dann automatisch wieder ausblenden. */
    private fun showSystemBarsTemporarily() {
        val decor = window.decorView
        decor.removeCallbacks(hideBarsRunnable)
        WindowCompat.getInsetsController(window, decor).show(WindowInsetsCompat.Type.systemBars())
        decor.postDelayed(hideBarsRunnable, SYSTEM_BARS_VISIBLE_MS)
    }

    override fun onDestroy() {
        window.decorView.removeCallbacks(hideBarsRunnable)
        super.onDestroy()
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}

private const val SYSTEM_BARS_VISIBLE_MS = 3500L

@Composable
private fun accentColor(settings: AppSettings): Color =
    if (settings.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        dynamicDarkColorScheme(LocalContext.current).primary
    } else {
        settings.accent.color
    }

@Composable
private fun App(settings: AppSettings, store: SettingsStore, media: MediaControl, onDoubleTap: () -> Unit) {
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showLicenses by rememberSaveable { mutableStateOf(false) }
    /** Pfad des Bildes, das gerade zugeschnitten wird (null = kein Zuschneiden). */
    var cropSourcePath by rememberSaveable { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val view = LocalView.current
    DisposableEffect(settings.keepScreenOn) {
        view.keepScreenOn = settings.keepScreenOn
        onDispose { view.keepScreenOn = false }
    }

    val cropPath = cropSourcePath
    if (cropPath != null) {
        val source = File(cropPath)
        fun cancelCrop() {
            if (source == store.pendingSourceFile) store.discardPendingSource()
            cropSourcePath = null
        }
        BackHandler { cancelCrop() }
        CropScreen(
            sourceFile = source,
            dim = settings.dim,
            onCancel = { cancelCrop() },
            onConfirm = { rect ->
                if (saving) return@CropScreen
                saving = true
                scope.launch {
                    if (store.saveCrop(source, rect)) {
                        store.update {
                            it.copy(backgroundMode = BackgroundMode.IMAGE, imageVersion = System.currentTimeMillis())
                        }
                    } else {
                        Toast.makeText(context, R.string.error_image_save, Toast.LENGTH_SHORT).show()
                    }
                    cropSourcePath = null
                    saving = false
                }
            },
        )
    } else if (showLicenses) {
        BackHandler { showLicenses = false }
        LicensesScreen(onClose = { showLicenses = false })
    } else if (showSettings) {
        BackHandler { showSettings = false }
        SettingsScreen(
            settings = settings,
            store = store,
            onClose = { showSettings = false },
            onCrop = { file -> cropSourcePath = file.path },
            onLicenses = { showLicenses = true },
        )
    } else {
        ControlScreen(
            settings = settings,
            store = store,
            media = media,
            onOpenSettings = { showSettings = true },
            onDoubleTap = onDoubleTap,
        )
    }
}
