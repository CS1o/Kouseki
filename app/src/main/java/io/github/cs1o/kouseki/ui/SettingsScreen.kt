package io.github.cs1o.kouseki.ui

import android.widget.Toast
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.cs1o.kouseki.R
import io.github.cs1o.kouseki.media.MediaAccess
import io.github.cs1o.kouseki.media.rememberMediaAccess
import io.github.cs1o.kouseki.settings.AppSettings
import io.github.cs1o.kouseki.settings.BackgroundMode
import io.github.cs1o.kouseki.settings.SettingsStore
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: AppSettings,
    store: SettingsStore,
    onClose: () -> Unit,
    onCrop: (source: File) -> Unit,
    onLicenses: () -> Unit,
) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()
    var importing by remember { mutableStateOf(false) }
    val hasMediaAccess = rememberMediaAccess()

    // Nach der Auswahl wird das Bild NICHT sofort übernommen, sondern zuerst zugeschnitten.
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            importing = true
            val ok = store.importPendingSource(uri)
            importing = false
            if (ok) onCrop(store.pendingSourceFile)
            else Toast.makeText(context, R.string.error_image_load, Toast.LENGTH_SHORT).show()
        }
    }
    fun launchPicker() = pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
    // Kopfzeile bleibt beim Scrollen stehen -> Zurück ist immer oben rechts erreichbar
    Row(
        Modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.settings),
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        Button(onClick = onClose) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.back))
        }
    }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {

        Section(stringResource(R.string.section_language))
        LanguagePicker(settings.language) { language ->
            store.update { it.copy(language = language) }
            // Die Sprache wird beim Aufbau der Activity gesetzt, siehe MainActivity.attachBaseContext
            activity?.recreate()
        }

        Section(stringResource(R.string.section_color))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            SwitchRow(stringResource(R.string.color_dynamic), settings.dynamicColor) { v ->
                store.update { it.copy(dynamicColor = v) }
            }
        }
        if (!settings.dynamicColor || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            ColorPicker(settings.accent) { accent -> store.update { it.copy(accent = accent) } }
        }

        Section(stringResource(R.string.section_background))
        RadioRow(stringResource(R.string.background_black), settings.backgroundMode == BackgroundMode.BLACK) {
            store.update { it.copy(backgroundMode = BackgroundMode.BLACK) }
        }
        RadioRow(stringResource(R.string.background_image), settings.backgroundMode == BackgroundMode.IMAGE) {
            if (store.imageFile.exists()) store.update { it.copy(backgroundMode = BackgroundMode.IMAGE) }
            else launchPicker()
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { launchPicker() }, enabled = !importing) {
                Text(if (store.imageFile.exists()) stringResource(R.string.image_change) else stringResource(R.string.image_choose))
            }
            if (store.sourceFile.exists()) {
                OutlinedButton(onClick = { onCrop(store.sourceFile) }, enabled = !importing) {
                    Text(stringResource(R.string.image_crop))
                }
            }
            if (importing) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
        }
        if (settings.backgroundMode == BackgroundMode.IMAGE) {
            Text(stringResource(R.string.image_dim, (settings.dim * 100).roundToInt()), color = Color.White)
            Slider(
                value = settings.dim,
                onValueChange = { v -> store.update { it.copy(dim = v) } },
                valueRange = 0f..0.9f,
            )
        }

        Section(stringResource(R.string.section_display))
        SwitchRow(stringResource(R.string.show_hints), settings.showHints) { v -> store.update { it.copy(showHints = v) } }
        SwitchRow(stringResource(R.string.show_trail), settings.showTrail) { v -> store.update { it.copy(showTrail = v) } }
        SwitchRow(stringResource(R.string.show_track), settings.showTrackInfo) { v -> store.update { it.copy(showTrackInfo = v) } }
        SwitchRow(stringResource(R.string.show_progress), settings.showProgress) { v -> store.update { it.copy(showProgress = v) } }
        SwitchRow(stringResource(R.string.keep_screen_on), settings.keepScreenOn) { v -> store.update { it.copy(keepScreenOn = v) } }

        Section(stringResource(R.string.section_close))
        SwitchRow(stringResource(R.string.close_on_lock), settings.closeOnLock) { v -> store.update { it.copy(closeOnLock = v) } }
        SwitchRow(stringResource(R.string.close_on_bluetooth), settings.closeOnBluetoothLost) { v ->
            store.update { it.copy(closeOnBluetoothLost = v) }
        }
        Text(
            stringResource(R.string.close_info),
            color = Color.White.copy(alpha = 0.75f),
        )

        Section(stringResource(R.string.section_access))
        Text(
            if (hasMediaAccess) stringResource(R.string.access_granted)
            else stringResource(R.string.access_missing),
            color = if (hasMediaAccess) Color(0xFF81C784) else Color(0xFFFFB74D),
        )
        OutlinedButton(
            onClick = {
                if (!MediaAccess.openSystemSettings(context)) {
                    Toast.makeText(context, R.string.error_no_system_page, Toast.LENGTH_SHORT).show()
                }
            },
        ) { Text(if (hasMediaAccess) stringResource(R.string.access_manage) else stringResource(R.string.access_allow)) }
        Text(
            stringResource(R.string.access_info),
            color = Color.White.copy(alpha = 0.75f),
        )

        Section(stringResource(R.string.section_gestures))
        Text(
            stringResource(R.string.gestures_info),
            color = Color.White.copy(alpha = 0.75f),
        )

        Section(stringResource(R.string.section_about))
        Text(stringResource(R.string.about_info), color = Color.White.copy(alpha = 0.75f))
        OutlinedButton(onClick = onLicenses) { Text(stringResource(R.string.licenses)) }
    }
    }
}

@Composable
private fun Section(title: String) {
    Spacer(Modifier.height(12.dp))
    HorizontalDivider(color = Color.White.copy(alpha = 0.15f))
    Text(title, color = MaterialTheme.colorScheme.primary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 8.dp))
}

@Composable
private fun RadioRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(label, color = Color.White)
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = Color.White, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
