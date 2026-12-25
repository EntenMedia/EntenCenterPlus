package de.entencenter.tv.ui.player.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp

/**
 * Ein Container, der einen Sicherheitsrand für Overscan auf älteren Fernsehgeräten
 * bereitstellt. Wichtige UI-Elemente werden so vor dem Abschnitten am Bildschirmrand
 * geschützt.
 *
 * @param modifier Der an den Container angehängte [Modifier].
 * @param overscanPadding Der Sicherheitsrand rund um den Inhalt (Standard: 48.dp).
 * @param content Der anzuzeigende Inhalt.
 */
@Composable
fun OverscanSafeContainer(
    modifier: Modifier = Modifier,
    overscanPadding: Dp = 48.dp,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(overscanPadding)
    ) {
        content()
    }
}
