package de.swipedrive.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.swipedrive.media.MediaAccess
import de.swipedrive.media.rememberMediaAccess
import de.swipedrive.settings.AppSettings
import de.swipedrive.settings.BackgroundMode
import de.swipedrive.settings.SettingsStore
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: AppSettings,
    store: SettingsStore,
    onClose: () -> Unit,
    onCrop: (source: File) -> Unit,
) {
    val context = LocalContext.current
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
            else Toast.makeText(context, "Bild konnte nicht geladen werden", Toast.LENGTH_SHORT).show()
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
            "Einstellungen",
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        Button(onClick = onClose) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Zurück")
        }
    }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {

        Section("Hintergrund")
        RadioRow("OLED-Schwarz", settings.backgroundMode == BackgroundMode.BLACK) {
            store.update { it.copy(backgroundMode = BackgroundMode.BLACK) }
        }
        RadioRow("Eigenes Bild", settings.backgroundMode == BackgroundMode.IMAGE) {
            if (store.imageFile.exists()) store.update { it.copy(backgroundMode = BackgroundMode.IMAGE) }
            else launchPicker()
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { launchPicker() }, enabled = !importing) {
                Text(if (store.imageFile.exists()) "Anderes Bild wählen" else "Bild auswählen")
            }
            if (store.sourceFile.exists()) {
                OutlinedButton(onClick = { onCrop(store.sourceFile) }, enabled = !importing) {
                    Text("Ausschnitt anpassen")
                }
            }
            if (importing) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
        }
        if (settings.backgroundMode == BackgroundMode.IMAGE) {
            Text("Bild abdunkeln: ${(settings.dim * 100).roundToInt()} %", color = Color.White)
            Slider(
                value = settings.dim,
                onValueChange = { v -> store.update { it.copy(dim = v) } },
                valueRange = 0f..0.9f,
            )
        }

        Section("Anzeige")
        SwitchRow("Gesten-Hinweise anzeigen", settings.showHints) { v -> store.update { it.copy(showHints = v) } }
        SwitchRow("Wischspur anzeigen", settings.showTrail) { v -> store.update { it.copy(showTrail = v) } }
        SwitchRow("Aktuellen Titel anzeigen", settings.showTrackInfo) { v -> store.update { it.copy(showTrackInfo = v) } }
        SwitchRow("Balken mit Liedlänge anzeigen", settings.showProgress) { v -> store.update { it.copy(showProgress = v) } }
        SwitchRow("Bildschirm eingeschaltet lassen", settings.keepScreenOn) { v -> store.update { it.copy(keepScreenOn = v) } }

        Section("Automatisch schließen")
        SwitchRow("Beim Sperren des Handys", settings.closeOnLock) { v -> store.update { it.copy(closeOnLock = v) } }
        SwitchRow("Wenn Bluetooth getrennt wird", settings.closeOnBluetoothLost) { v ->
            store.update { it.copy(closeOnBluetoothLost = v) }
        }
        Text(
            "Bluetooth: Gemeint ist die Musikverbindung zu Autoradio, Lautsprecher oder Kopfhörer. Die App " +
                "schließt sich etwa 5 Sekunden nach dem Abbruch. Ohne Bluetooth lässt sie sich normal öffnen.",
            color = Color.White.copy(alpha = 0.75f),
        )

        Section("Medienzugriff")
        Text(
            if (hasMediaAccess) "✓ Erlaubt – Titel und Liedlänge werden direkt beim Öffnen abgefragt."
            else "Nicht erlaubt – der Titel erscheint erst beim nächsten Titelwechsel, der Balken gar nicht.",
            color = if (hasMediaAccess) Color(0xFF81C784) else Color(0xFFFFB74D),
        )
        OutlinedButton(
            onClick = {
                if (!MediaAccess.openSystemSettings(context)) {
                    Toast.makeText(context, "Systemeinstellung nicht gefunden", Toast.LENGTH_SHORT).show()
                }
            },
        ) { Text(if (hasMediaAccess) "Zugriff verwalten" else "Zugriff erlauben") }
        Text(
            "Android nennt das „Benachrichtigungszugriff“, weil es den laufenden Titel nur darüber herausgibt. " +
                "SwipeDrive liest keine Benachrichtigungen aus.\n\n" +
                "Schalter ausgegraut? In den Android-Einstellungen unter Apps → SwipeDrive oben rechts auf ⋮ tippen " +
                "und „Eingeschränkte Einstellungen zulassen“ wählen.\n\n" +
                "Ohne Zugriff hört SwipeDrive nur mit, was Player von sich aus melden. In Spotify muss dafür " +
                "„Device Broadcast Status“ eingeschaltet sein, YouTube Music meldet nichts.",
            color = Color.White.copy(alpha = 0.75f),
        )

        Section("Gesten")
        Text(
            "‹  mit einem Finger zeichnen → vorheriger Titel\n" +
                "›  mit einem Finger zeichnen → nächster Titel\n" +
                "Mit zwei Fingern nach unten wischen → Play / Pause\n" +
                "Lange auf den Bildschirm drücken → diese Einstellungen\n" +
                "Doppelt tippen → Status- und Navigationsleiste kurz einblenden\n\n" +
                "Tipp: Gesten eher in der Bildschirmmitte ausführen, damit sie nicht mit der " +
                "Android-Zurück-Geste am Rand kollidieren.\n\n" +
                "Sicherheit: Während der Fahrt nur bedienen, wenn das Handy in einer Halterung steckt " +
                "(§ 23 Abs. 1a StVO) – nie in die Hand nehmen. Die Gesten sind für die Bedienung ohne " +
                "Hinsehen gedacht; Titelanzeige nicht während der Fahrt mitlesen.",
            color = Color.White.copy(alpha = 0.75f),
        )
    }
    }
}

@Composable
private fun Section(title: String) {
    Spacer(Modifier.height(12.dp))
    HorizontalDivider(color = Color.White.copy(alpha = 0.15f))
    Text(title, color = Color(0xFF4FC3F7), fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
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
