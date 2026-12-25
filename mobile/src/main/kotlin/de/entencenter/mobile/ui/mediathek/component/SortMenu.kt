package de.entencenter.mobile.ui.mediathek.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDropUp
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties

/**
 * Verfügbare Sortieroptionen für die Mediathek.
 */
enum class SortOption(
    val label: String,
    val icon: ImageVector = SortByAlpha
) {
    TITLE_ASC("Titel (A – Z)", SortByAlpha),
    TITLE_DESC("Titel (Z – A)", SortByAlpha),
    DATE_NEWEST("Erscheinungsdatum (neu zuerst)", CalendarToday),
    DATE_OLDEST("Erscheinungsdatum (alt zuerst)", CalendarToday),
    RATING_HIGH("Bewertung (hoch zu niedrig)", Star),
    RATING_LOW("Bewertung (niedrig zu hoch)", Star),
    DURATION_LONG("Laufzeit (lang zu kurz)", Schedule),
    DURATION_SHORT("Laufzeit (kurz zu lang)", Schedule),
    ADDED_NEWEST("Hinzugefügt (neu zuerst)", Add),
    ADDED_OLDEST("Hinzugefügt (alt zuerst)", Add)
}

/**
 * Sortiermenü für die Mediathek auf Handy und Tablet.
 *
 * Zeigt die aktuell ausgewählte Option als ausklappbaren Button an.
 * Beim Öffnen werden alle [SortOption] in einem Material-3 [DropdownMenu] angezeigt.
 *
 * @param currentOption Die aktuell aktive Sortieroption.
 * @param onOptionSelected Wird aufgerufen, wenn der Nutzer eine neue Option wählt.
 * @param modifier Modifikator für das Wurzelelement.
 */
@Composable
fun SortMenu(
    currentOption: SortOption,
    onOptionSelected: (SortOption) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        SortMenuTrigger(
            label = currentOption.label,
            expanded = expanded,
            onToggle = { expanded = !expanded }
        )

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.align(Alignment.TopStart),
            properties = PopupProperties(
                focusable = true,
                dismissOnBackPress = true,
                dismissOnClickOutside = true
            )
        ) {
            SortOption.values().forEach { option ->
                val isSelected = option == currentOption
                DropdownMenuItem(
                    text = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = null,
                                tint = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            if (isSelected) {
                                Icon(
                                    imageVector = Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    },
                    onClick = {
                        onOptionSelected(option)
                        expanded = false
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun SortMenuTrigger(
    label: String,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    OutlinedButton(
        onClick = onToggle,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.weight(1f))
            Icon(
                imageVector = if (expanded) ArrowDropUp else ArrowDropDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
