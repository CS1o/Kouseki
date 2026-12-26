package io.github.cs1o.kouseki.ui

import android.graphics.ImageDecoder
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import io.github.cs1o.kouseki.settings.AppSettings
import io.github.cs1o.kouseki.settings.BackgroundMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** OLED-Schwarz oder das vom Nutzer gewählte Bild (optional abgedunkelt). */
@Composable
fun AppBackground(settings: AppSettings, imageFile: File) {
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (settings.backgroundMode == BackgroundMode.IMAGE) {
            val context = LocalContext.current
            val bitmap by produceState<ImageBitmap?>(null, settings.imageVersion) {
                val dm = context.resources.displayMetrics
                value = loadScaledBitmap(imageFile, maxOf(dm.widthPixels, dm.heightPixels))
            }
            bitmap?.let {
                Image(
                    bitmap = it,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = settings.dim)))
            }
        }
    }
}

/**
 * Lädt das Bild herunterskaliert (spart Speicher). ImageDecoder berücksichtigt
 * automatisch die EXIF-Drehung von Handyfotos.
 */
private suspend fun loadScaledBitmap(file: File, maxScreenDim: Int): ImageBitmap? =
    withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext null
        runCatching {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
                val shortSide = minOf(info.size.width, info.size.height)
                var sample = 1
                while (shortSide / (sample * 2) >= maxScreenDim) sample *= 2
                decoder.setTargetSampleSize(sample)
            }.asImageBitmap()
        }.getOrNull()
    }
