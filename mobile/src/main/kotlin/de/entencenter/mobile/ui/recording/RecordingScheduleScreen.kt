package de.entencenter.mobile.ui.recording

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.foundation.LocalContext
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.SelectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import de.entencenter.core.data.livetv.model.Channel
import de.entencenter.mobile.ui.recording.viewmodel.RecordingViewModel
import java.time.LocalDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordingScheduleScreen(
    onNavigateUp: () -> Unit,
    viewModel: RecordingViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    var showStartDatePicker by remember { mutableStateOf(false) }
    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.error) {
        uiState.error?.let { snackbarHostState.showSnackbar(it) }
    }

    LaunchedEffect(Unit) {
        viewModel.loadChannels()
    }

    LaunchedEffect(showStartDatePicker) {
        if (showStartDatePicker) {
            DatePickerDialog(
                context,
                { _, year, month, dayOfMonth ->
                    val newDateTime = uiState.startDateTime
                        .withYear(year)
                        .withMonth(month)
                        .withDayOfMonth(dayOfMonth)
                    viewModel.setStartDateTime(newDateTime)
                    showStartDatePicker = false
                },
                uiState.startDateTime.year,
                uiState.startDateTime.monthValue - 1,
                uiState.startDateTime.dayOfMonth
            ).show()
        }
    }

    LaunchedEffect(showStartTimePicker) {
        if (showStartTimePicker) {
            TimePickerDialog(
                context,
                { _, hourOfDay, minute ->
                    val newDateTime = uiState.startDateTime
                        .withHour(hourOfDay)
                        .withMinute(minute)
                    viewModel.setStartDateTime(newDateTime)
                    showStartTimePicker = false
                },
                uiState.startDateTime.hour,
                uiState.startDateTime.minute,
                true
            ).show()
        }
    }

    LaunchedEffect(showEndDatePicker) {
        if (showEndDatePicker) {
            DatePickerDialog(
                context,
                { _, year, month, dayOfMonth ->
                    val newDateTime = uiState.endDateTime
                        .withYear(year)
                        .withMonth(month)
                        .withDayOfMonth(dayOfMonth)
                    viewModel.setEndDateTime(newDateTime)
                    showEndDatePicker = false
                },
                uiState.endDateTime.year,
                uiState.endDateTime.monthValue - 1,
                uiState.endDateTime.dayOfMonth
            ).show()
        }
    }

    LaunchedEffect(showEndTimePicker) {
        if (showEndTimePicker) {
            TimePickerDialog(
                context,
                { _, hourOfDay, minute ->
                    val newDateTime = uiState.endDateTime
                        .withHour(hourOfDay)
                        .withMinute(minute)
                    viewModel.setEndDateTime(newDateTime)
                    showEndTimePicker = false
                },
                uiState.endDateTime.hour,
                uiState.endDateTime.minute,
                true
            ).show()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = "Aufnahme planen") },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Zurück"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
        ) {
            Text(
                text = "Wähle einen Sender, die Aufnahmezeit und die gewünschte Qualität aus.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(16.dp)
            )

            Divider()

            Text(
                text = "Sender",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(16.dp, 16.dp, 16.dp, 8.dp)
            )

            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                items(
                    items = uiState.channels,
                    key = { channel -> channel.id }
                ) { channel ->
                    val isSelected = uiState.selectedChannel?.id == channel.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.selectChannel(channel) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = channel.name.firstOrDefault()?.uppercase() ?: "?",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = channel.name,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                            channel.group?.let { group ->
                                Text(
                                    text = group,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        RadioButton(
                            selected = isSelected,
                            onClick = { viewModel.selectChannel(channel) },
                            colors = RadioButtonDefaults.colors(
                                unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                    Divider()
                }
            }

            uiState.selectedChannel?.let { selectedChannel ->
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Qualität",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    if (uiState.availableQualities.isEmpty()) {
                        Text(
                            text = "Keine aufnehmbaren Qualitäten für diesen Sender verfügbar.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        SelectableGroup(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            uiState.availableQualities.forEach { quality ->
                                val isSelected = uiState.selectedQuality?.id == quality.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .selectable(
                                            group = SelectableGroup,
                                            value = quality.id,
                                            onClick = { viewModel.selectQuality(quality) }
                                        )
                                        .padding(vertical = 8.dp, horizontal = 4.dp)
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                            shape = MaterialTheme.shapes.medium
                                        )
                                        .background(
                                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                            shape = MaterialTheme.shapes.medium
                                        ),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = quality.label,
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${quality.codec} • ${quality.bitrate / 1000} kbit/s",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { viewModel.selectQuality(quality) },
                                        colors = RadioButtonDefaults.colors(
                                            unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                }
                            }
                        }
                    }

                    Divider()

                    Text(
                        text = "Zeitspanne",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Start",
                                style = MaterialTheme.typography.labelLarge
                            )
                            TextButton(
                                onClick = {
                                    showStartDatePicker = true
                                    showStartTimePicker = true
                                }
                            ) {
                                Text(
                                    text = uiState.startDateTime.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"))
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ende",
                                style = MaterialTheme.typography.labelLarge
                            )
                            TextButton(
                                onClick = {
                                    showEndDatePicker = true
                                    showEndTimePicker = true
                                }
                            ) {
                                Text(
                                    text = uiState.endDateTime.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm"))
                                )
                            }
                        }
                    }

                    if (uiState.startDateTime.isAfter(uiState.endDateTime)) {
                        Text(
                            text = "Die Endzeit muss nach der Startzeit liegen.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    if (!uiState.canSchedule) {
                        Text(
                            text = "Aufnahme kann nicht geplant werden. Bitte prüfe Auswahl und Kontingent.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        enabled = uiState.canSchedule && !uiState.isScheduling,
                        onClick = { viewModel.scheduleRecording() }
                    ) {
                        if (uiState.isScheduling) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp))
                        } else {
                            Text(text = "Aufnahme planen")
                        }
                    }
                }
            } ?: run {
                Text(
                    text = "Bitte wähle einen Sender aus.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}
