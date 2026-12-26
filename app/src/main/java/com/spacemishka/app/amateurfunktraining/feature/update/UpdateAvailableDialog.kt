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
    onOpenRelease: () -> Unit,
    onDismiss: () -> Unit
) {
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
                "Das Release-APK lädst du dir auf der GitHub-Seite herunter."
            )
        },
        confirmButton = {
            TextButton(onClick = onOpenRelease) {
                Text("Zum Release")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Später")
            }
        }
    )
}