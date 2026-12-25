package de.entencenter.mobile.ui.player.component

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RotateLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Button zum Drehen der Videoausgabe auf mobilen Geräten.
 *
 * Der Button schaltet bei jedem Klick durch die unterstützten Rotationen
 * (0°, 90°, 180°, 270°) und übermittelt die gewählte Rotation an [onRotationChange].
 * Die Anwendung der Rotation im Player (z. B. über
 * de.entencenter.core.domain.usecase.RotateVideoUseCase oder den
 * de.entencenter.mobile.ui.player.PlayerViewModel) obliegt dem Aufrufer.
 *
 * @param currentRotation Aktuelle Rotation in Grad (0, 90, 180 oder 270).
 * @param onRotationChange Wird aufgerufen, wenn der Nutzer eine neue Rotation wählt.
 * @param modifier Compose-Modifikator für Layout und Erscheinungsbild.
 */
@Composable
fun VideoRotationButton(
    currentRotation: Int = 0,
    onRotationChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val rotations = remember { listOf(0, 90, 180, 270) }
    val currentIndex = remember(currentRotation) {
        rotations.indexOf(currentRotation).coerceAtLeast(0)
    }
    val nextRotation = rotations[(currentIndex + 1) % rotations.size]

    IconButton(
        onClick = { onRotationChange(nextRotation) },
        modifier = modifier.size(48.dp)
    ) {
        Icon(
            imageVector = Icons.Default.RotateLeft,
            contentDescription = "Video drehen (${nextRotation}°)",
            tint = Color.Unspecified
        )
    }
}
