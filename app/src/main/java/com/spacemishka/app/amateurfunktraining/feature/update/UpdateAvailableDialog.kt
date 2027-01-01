package com.spacemishka.app.amateurfunktraining.feature.update

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.spacemishka.app.amateurfunktraining.core.update.GitHubRelease
import com.spacemishka.app.amateurfunktraining.ui.theme.RadioBlue

@Composable
fun UpdateAvailableDialog(
    release: GitHubRelease,
    currentVersion: String,
    onDownload: () -> Unit,
    onDismiss: () -> Unit
) {
    // Direkt-Download nur anbieten, wenn zum Flavor passendes APK-Asset gelöst wurde;
    // sonst auf die Release-Seite verweisen.
    val hasDirectApk = release.apkUrl != null

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.SystemUpdate,
                contentDescription = null,
                tint = RadioBlue
            )
        },
        title = { Text("Neue Version verfügbar") },
        text = {
            Text(
                "Version ${release.tagName} ist auf GitHub erschienen.\n" +
                "Installiert ist Version $currentVersion.\n\n" +
                "Die Änderungen zeigt die App nach dem Update unter \"Was ist neu\"."
            )
        },
        confirmButton = {
            TextButton(onClick = onDownload) {
                Text(if (hasDirectApk) "APK herunterladen" else "Zum Release")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Später")
            }
        }
    )
}