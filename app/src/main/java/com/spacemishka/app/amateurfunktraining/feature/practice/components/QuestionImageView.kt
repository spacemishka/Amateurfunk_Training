package com.spacemishka.app.amateurfunktraining.feature.practice.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * Renders an official circuit schematic, chart, or diagram from app assets.
 * Circuit schematics are rendered with high contrast on a clean light container
 * ensuring optimal visibility in both light and dark themes.
 *
 * Tippen auf die Grafik oeffnet sie im Vollbild mit Zoom (QuestionImageZoomDialog) — dichte
 * Diagramme wie das Kabeldaempfungsdiagramm sind in der Kartenbreite nicht zu entziffern.
 */
@Composable
fun QuestionImageView(
    imagePath: String,
    questionId: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bitmap = remember(imagePath) {
        try {
            context.assets.open(imagePath).use { inputStream ->
                BitmapFactory.decodeStream(inputStream)?.asImageBitmap()
            }
        } catch (e: Exception) {
            null
        }
    }
    var showZoom by remember(imagePath) { mutableStateOf(false) }

    if (bitmap != null) {
        // Hohe Grafiken (z. B. NI103: vier Schaltungen untereinander) duerfen nicht
        // auf 260 dp gestaucht werden - sonst ist die Skizze unlesbar. Solche Grafiken
        // laufen ueber die volle Breite und behalten ihr Seitenverhaeltnis; der
        // Fragentext-Bereich ist scrollbar, man scrollt also durch die Grafik.
        val aspect = if (bitmap.width > 0) {
            bitmap.height.toFloat() / bitmap.width.toFloat()
        } else {
            1f
        }
        val isTallImage = QuestionImageLayout.isTallImage(bitmap.width, bitmap.height)

        Surface(
            modifier = modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 4.dp)
                .clickable(onClickLabel = "Grafik vergrößern") { showZoom = true }
                .semantics {
                    contentDescription =
                        "Schaltskizze oder Abbildung zur Prüfungsfrage $questionId, tippen zum Vergrößern"
                },
            shape = RoundedCornerShape(12.dp),
            color = Color.White,
            shadowElevation = 1.dp,
            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = bitmap,
                    contentDescription = "Schaltskizze oder Abbildung zur Prüfungsfrage $questionId",
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (isTallImage) {
                                Modifier.aspectRatio(1f / aspect)
                            } else {
                                Modifier.heightIn(min = 90.dp, max = 260.dp)
                            }
                        ),
                    contentScale = ContentScale.Fit
                )

                // Hinweis, dass die Grafik vergroessert werden kann — als kleine Plakette
                // in der Ecke, damit keine Beschriftung der Grafik verdeckt wird.
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF0F172A).copy(alpha = 0.55f)
                ) {
                    Icon(
                        imageVector = Icons.Default.ZoomIn,
                        contentDescription = "Grafik vergrößern",
                        tint = Color.White,
                        modifier = Modifier
                            .padding(4.dp)
                            .size(18.dp)
                    )
                }
            }
        }

        if (showZoom) {
            QuestionImageZoomDialog(
                bitmap = bitmap,
                questionId = questionId,
                onClose = { showZoom = false }
            )
        }
    }
}

