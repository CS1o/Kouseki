package io.github.cs1o.kouseki.media

import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.service.notification.NotificationListenerService
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect

/**
 * Bewusst leer: Android gibt den laufenden Titel anderer Apps nur an Apps heraus, denen der
 * Nutzer den "Benachrichtigungszugriff" erlaubt hat. Dafür muss dieser Dienst existieren.
 * Kouseki wertet KEINE Benachrichtigungen aus; ab Android 12 sind im Manifest zusätzlich
 * alle Benachrichtigungsarten abgewählt, sodass das System gar keine zustellt.
 */
class MediaAccessService : NotificationListenerService()

object MediaAccess {

    fun component(context: Context) = ComponentName(context, MediaAccessService::class.java)

    fun isGranted(context: Context): Boolean =
        context.getSystemService(NotificationManager::class.java)
            .isNotificationListenerAccessGranted(component(context))

    /** Öffnet die passende Systemseite. @return false, wenn das Gerät keine solche Seite anbietet */
    fun openSystemSettings(context: Context): Boolean {
        val intents = mutableListOf<Intent>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Direkt auf die Seite von Kouseki
            intents += Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(
                Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                component(context).flattenToString(),
            )
        }
        intents += Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        return intents.any { runCatching { context.startActivity(it) }.isSuccess }
    }
}

/** Ob der Zugriff erlaubt ist; wird bei jeder Rückkehr in die App neu geprüft. */
@Composable
fun rememberMediaAccess(): Boolean {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(MediaAccess.isGranted(context)) }
    LifecycleResumeEffect(context) {
        granted = MediaAccess.isGranted(context)
        onPauseOrDispose { }
    }
    return granted
}
