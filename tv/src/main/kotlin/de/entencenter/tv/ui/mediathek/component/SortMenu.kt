package de.entencenter.tv.ui.mediathek.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * Sortieroptionen für die Mediathek auf Android TV.
 */
enum class SortOption(val label: String) {
    TITLE_ASC("Titel (A–Z)"),
    TITLE_DESC("Titel (Z–A)"),
    DATE_NEWEST("Neueste zuerst"),
    DATE_OLDEST("Älteste zuerst"),
    RATING("Bewertung"),
    DURATION("Länge")
}

/**
 * Sortiermenü für Android TV mit D-Pad-Bedienung.
 *
 * @param isOpen steuert die Sichtbarkeit des Menüs
 * @param currentSort aktuell ausgewählte Sortieroption
 * @param onSortSelected Callback bei Auswahl einer Sortieroption
 * @param onDismiss Callback zum Schließen des Menüs
 * @param modifier optionaler Modifier für das Wurzelelement
 */
@Composable
fun SortMenu(
    isOpen: Boolean,
    currentSort: SortOption,
    onSortSelected: (SortOption) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()

    AnimatedVisibility(
        visible = isOpen,
        enter = expandVertically(),
        exit = shrinkVertically(),
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier
                .width(340.dp)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .clickable(onClick = onDismiss),
            shape = MaterialTheme.shapes.large,
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .focusable()
            ) {
                Text(
                    text = "Sortierung",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                Divider()

                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 8.dp)
                ) {
                    items(
                        items = SortOption.values(),
                        key = { it.name }
                    ) { option ->
                        val isSelected = currentSort == option

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp)
                                .clickable(enabled = !isSelected, onClick = {
                                    onSortSelected(option)
                                    scope.launch { onDismiss() }
                                })
                                .focusable()
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    onSortSelected(option)
                                    scope.launch { onDismiss() }
                                },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = MaterialTheme.colorScheme.primary,
                                    unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )

                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .padding(start = 16.dp)
                                    .weight(1f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                    ) {
                        Text(text = "Schließen")
                    }
                }
            }
        }
    }
}
