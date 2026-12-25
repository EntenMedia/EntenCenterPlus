package de.entencenter.mobile.ui.player.component

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Icons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

@Composable
fun ScreenshotButton(
    onCapture: () -> Unit,
    isAvailable: Boolean = true,
    modifier: Modifier = Modifier,
    contentDescription: String = "Screenshot erstellen"
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var successTrigger by remember { mutableStateOf(0L) }
    var errorTrigger by remember { mutableStateOf(0L) }
    var errorMessage by remember { mutableStateOf("") }

    LaunchedEffect(successTrigger) {
        snackbarHostState.showSnackbar("Screenshot gespeichert")
    }

    LaunchedEffect(errorTrigger) {
        snackbarHostState.showSnackbar("Screenshot fehlgeschlagen: $errorMessage")
    }

    IconButton(
        onClick = {
            try {
                onCapture()
                successTrigger += 1
            } catch (e: Exception) {
                errorMessage = e.message ?: "Unbekannter Fehler"
                errorTrigger += 1
            }
        },
        enabled = isAvailable,
        modifier = modifier
    ) {
        Icon(
            imageVector = Icons.Default.CameraAlt,
            contentDescription = contentDescription,
            tint = Color.Unspecified
        )
    }

    SnackbarHost(hostState = snackbarHostState)
}
