package io.github.cs1o.kouseki.ui

import android.graphics.BitmapFactory
import android.graphics.Rect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.cs1o.kouseki.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

private const val MAX_ZOOM = 6f

/**
 * Manuelles Zuschneiden: Der Bildschirm selbst ist der Rahmen (was man sieht, wird der Hintergrund).
 * Ein Finger verschiebt, zwei Finger zoomen. Das Bild deckt den Rahmen immer vollständig ab.
 *
 * [onConfirm] liefert den sichtbaren Ausschnitt in Pixeln des Quellbilds.
 */
@Composable
fun CropScreen(
    sourceFile: File,
    dim: Float,
    onConfirm: (Rect) -> Unit,
    onCancel: () -> Unit,
) {
    val bitmap by produceState<ImageBitmap?>(null, sourceFile) {
        value = withContext(Dispatchers.IO) {
            runCatching { BitmapFactory.decodeFile(sourceFile.path)?.asImageBitmap() }.getOrNull()
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        val bmp = bitmap
        if (bmp == null) {
            CircularProgressIndicator(Modifier.align(Alignment.Center))
            CropButtons(onCancel = onCancel, onConfirm = null)
            return@Box
        }

        BoxWithConstraints(Modifier.fillMaxSize()) {
            val w = constraints.maxWidth.toFloat()
            val h = constraints.maxHeight.toFloat()
            // Mindest-Skalierung: Bild füllt den Bildschirm gerade vollständig aus
            val base = max(w / bmp.width, h / bmp.height)

            var zoom by remember(bmp, w, h) { mutableFloatStateOf(1f) }
            var offset by remember(bmp, w, h) {
                mutableStateOf(Offset((w - bmp.width * base) / 2f, (h - bmp.height * base) / 2f))
            }

            fun clamp(o: Offset, scale: Float) = Offset(
                o.x.coerceIn(minOf(w - bmp.width * scale, 0f), 0f),
                o.y.coerceIn(minOf(h - bmp.height * scale, 0f), 0f),
            )

            Canvas(
                Modifier
                    .fillMaxSize()
                    .pointerInput(bmp, w, h) {
                        detectTransformGestures { centroid, pan, gestureZoom, _ ->
                            val oldScale = base * zoom
                            val newZoom = (zoom * gestureZoom).coerceIn(1f, MAX_ZOOM)
                            val newScale = base * newZoom
                            // um den Mittelpunkt der Finger zoomen, dann verschieben
                            val moved = centroid - (centroid - offset) * (newScale / oldScale) + pan
                            zoom = newZoom
                            offset = clamp(moved, newScale)
                        }
                    },
            ) {
                val scale = base * zoom
                drawImage(
                    image = bmp,
                    dstOffset = IntOffset(offset.x.roundToInt(), offset.y.roundToInt()),
                    dstSize = IntSize((bmp.width * scale).roundToInt(), (bmp.height * scale).roundToInt()),
                    filterQuality = FilterQuality.Medium,
                )
                // Vorschau der eingestellten Abdunklung
                drawRect(Color.Black.copy(alpha = dim))
            }

            Text(
                stringResource(R.string.crop_hint),
                color = Color.White,
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(16.dp)
                    .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )

            CropButtons(
                onCancel = onCancel,
                onConfirm = {
                    val scale = base * zoom
                    val left = (-offset.x / scale).roundToInt().coerceIn(0, bmp.width - 1)
                    val top = (-offset.y / scale).roundToInt().coerceIn(0, bmp.height - 1)
                    val right = (left + (w / scale).roundToInt()).coerceIn(left + 1, bmp.width)
                    val bottom = (top + (h / scale).roundToInt()).coerceIn(top + 1, bmp.height)
                    onConfirm(Rect(left, top, right, bottom))
                },
            )
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.CropButtons(
    onCancel: () -> Unit,
    onConfirm: (() -> Unit)?,
) {
    Row(
        Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
    ) {
        OutlinedButton(
            onClick = onCancel,
            colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.Black.copy(alpha = 0.55f)),
        ) { Text(stringResource(R.string.cancel), color = Color.White) }
        if (onConfirm != null) {
            Button(onClick = onConfirm) { Text(stringResource(R.string.apply)) }
        }
    }
}
