package com.spacemishka.app.amateurfunktraining.feature.practice.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Vollbild-Ansicht einer Fragengrafik mit Zoom und Verschieben.
 *
 * Hintergrund: dichte Diagramme (z. B. das Kabeldämpfungsdiagramm der Fragen EG312–EG316)
 * sind in der Fragenkarte auf ~200 dp Breite gestaucht und dort nicht zu entziffern — die
 * eingebettete Auflösung (958x1258 px) reicht für Zoom problemlos aus.
 */
@Composable
fun QuestionImageZoomDialog(
    bitmap: ImageBitmap,
    questionId: String,
    onClose: () -> Unit
) {
    var scale by remember { mutableStateOf(ImageZoom.MIN_SCALE) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var viewport by remember { mutableStateOf(Size.Zero) }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .onSizeChanged { viewport = Size(it.width.toFloat(), it.height.toFloat()) }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            val neu = ImageZoom.nextScale(scale)
                            scale = neu
                            offset = if (neu <= ImageZoom.MIN_SCALE) {
                                Offset.Zero
                            } else {
                                ImageZoom.clampOffset(offset, neu, viewport.width, viewport.height)
                            }
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val neu = ImageZoom.clampScale(scale * zoom)
                        scale = neu
                        val roh = if (neu <= ImageZoom.MIN_SCALE) Offset.Zero else offset + pan
                        offset = ImageZoom.clampOffset(roh, neu, viewport.width, viewport.height)
                    }
                }
        ) {
            Image(
                bitmap = bitmap,
                contentDescription = "Vergrößerte Abbildung zur Prüfungsfrage $questionId",
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    },
                contentScale = ContentScale.Fit
            )

            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp),
                shape = RoundedCornerShape(10.dp),
                color = Color.Black.copy(alpha = 0.55f)
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Vergrößerung schließen",
                        tint = Color.White
                    )
                }
            }

            Text(
                text = "${(scale * 100).toInt()} %  ·  zwei Finger: zoomen  ·  Doppeltipp: 1×/2,5×  ·  zurück: schließen",
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 24.dp),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )
        }
    }
}
