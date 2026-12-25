package de.entencenter.tv.ui.player.component

import androidx.compose.animation.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focus.FocusRequester
import androidx.compose.foundation.focus.focusProperties
import androidx.compose.foundation.focus.focusRequester
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.role.Role
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun FocusablePlayerControl(
    icon: ImageVector? = null,
    painter: Painter? = null,
    contentDescription: String?,
    text: String? = null,
    onClick: () -> Unit,
    onFocusChange: ((Boolean) -> Unit)? = null,
    isSelected: Boolean = false,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    iconSize: Dp = 40.dp,
    textStyle: androidx.compose.material3.TextStyle = MaterialTheme.typography.labelLarge,
    focusedBorderColor: Color = MaterialTheme.colorScheme.primary,
    focusedBackgroundColor: Color = MaterialTheme.colorScheme.primaryContainer,
    unfocusedBackgroundColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    disabledAlpha: Float = 0.5f,
    cornerShape: androidx.compose.foundation.shape.Shape = RoundedCornerShape(16.dp)
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focusRequester = remember { FocusRequester() }
    var isFocused by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isFocused || isSelected) 1.08f else 1f,
        animationSpec = FastOutSlowInEasing,
        label = "FocusablePlayerControlScale"
    )

    val borderWidth = if (isFocused || isSelected) 4.dp else 0.dp
    val borderColor: Color = if (enabled && (isFocused || isSelected)) focusedBorderColor else Color.Transparent
    val backgroundColor: Color = if (!enabled) unfocusedBackgroundColor else if (isFocused || isSelected) focusedBackgroundColor else unfocusedBackgroundColor
    val contentAlpha = if (enabled) 1f else disabledAlpha

    Column(
        modifier = modifier
            .size(size)
            .focusRequester(focusRequester)
            .focusProperties {
                onFocusChanged = { focused ->
                    isFocused = focused
                    onFocusChange?.invoke(focused)
                }
            }
            .clip(cornerShape)
            .background(backgroundColor, cornerShape)
            .border(borderWidth, borderColor, cornerShape)
            .scale(scale)
            .clickable(
                enabled = enabled,
                onClickLabel = contentDescription ?: "",
                role = Role.Button,
                interactionSource = interactionSource,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (icon != null || painter != null) {
            Icon(
                imageVector = icon,
                painter = painter,
                contentDescription = contentDescription,
                modifier = Modifier.size(iconSize).alpha(contentAlpha),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
        if (text != null) {
            Text(
                text = text,
                style = textStyle,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp).alpha(contentAlpha)
            )
        }
    }
}
