package de.entencenter.tv.ui.recording

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.material3.icons.default
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.hilt.lifecycle.HiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject
import java.util.Calendar

data class Channel(
    val id: String,
    val name: String,
    val group: String? = null
)

data class RecordingQuality(
    val id: String,
    val label: String,
    val width: Int,
    val height: Int,
    val bitrate: Long
)

@Composable
fun OverscanSafeContainer(content: @Composable () -> Unit) {
    content()
}

data class RecordingUiState(
    val channels: List<Channel> = emptyList(),
    val selectedChannel: Channel? = null,
    val startTimeMillis: Long = System.currentTimeMillis(),
    val endTimeMillis: Long = System.currentTimeMillis() + 3_600_000,
    val qualities: List<RecordingQuality> = emptyList(),
    val selectedQuality: RecordingQuality? = null,
    val isSaving: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class RecordingScheduleViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(RecordingUiState())
    val uiState: StateFlow<RecordingUiState> = _uiState.asStateFlow()

    fun onChannelSelected(channel: Channel) {
        _uiState.update { it.copy(selectedChannel = channel) }
    }

    fun onStartTimeChanged(timeMillis: Long) {
        _uiState.update { it.copy(startTimeMillis = timeMillis) }
    }

    fun onEndTimeChanged(timeMillis: Long) {
        _uiState.update { it.copy(endTimeMillis = timeMillis) }
    }

    fun onQualitySelected(quality: RecordingQuality) {
        _uiState.update { it.copy(selectedQuality = quality) }
    }

    fun onSaveClicked() {
        _uiState.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            delay(1_000)
            _uiState.update { it.copy(isSaving = false) }
        }
    }
}

@Composable
fun RecordingScheduleScreen(
    onNavigateUp: () -> Unit = {},
    viewModel: RecordingScheduleViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    val scope = rememberCoroutineScope()
    val firstChannelFocus = remember { FocusRequester() }

    LaunchedEffect(uiState.channels) {
        if (uiState.channels.isNotEmpty() && uiState.selectedChannel == null) {
            scope.launch {
                firstChannelFocus.requestFocus()
            }
        }
    }

    OverscanSafeContainer {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(text = "Aufnahme planen") },
                    navigationIcon = {
                        IconButton(onClick = onNavigateUp) {
                            Icon(
                                imageVector = default.ArrowBack,
                                contentDescription = "Zurück"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.mediumTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                )
            }
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp)
            ) {
                item {
                    SectionHeader(text = "Sender")
                }
                item {
                    ChannelList(
                        channels = uiState.channels,
                        selectedChannel = uiState.selectedChannel,
                        onChannelSelected = { channel ->
                            viewModel.onChannelSelected(channel)
                        },
                        initialFocus = firstChannelFocus
                    )
                }

                item {
                    SectionHeader(text = "Startzeit")
                }
                item {
                    TimeSelector(
                        label = "Aufnahmebeginn",
                        timeMillis = uiState.startTimeMillis,
                        onChange = { viewModel.onStartTimeChanged(it) }
                    )
                }

                item {
                    SectionHeader(text = "Endzeit")
                }
                item {
                    TimeSelector(
                        label = "Aufnahmeende",
                        timeMillis = uiState.endTimeMillis,
                        onChange = { viewModel.onEndTimeChanged(it) }
                    )
                }

                item {
                    SectionHeader(text = "Qualität")
                }
                item {
                    QualityList(
                        qualities = uiState.qualities,
                        selectedQuality = uiState.selectedQuality,
                        onQualitySelected = { quality ->
                            viewModel.onQualitySelected(quality)
                        }
                    )
                }

                item {
                    uiState.error?.let { error ->
                        ErrorText(text = error)
                    }
                }

                item {
                    if (uiState.isSaving) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(text = "Wird gespeichert...")
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }

                item {
                    Button(
                        onClick = { viewModel.onSaveClicked() },
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        enabled = uiState.selectedChannel != null &&
                            uiState.selectedQuality != null &&
                            !uiState.isSaving
                    ) {
                        Text(text = "Aufnahme speichern")
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .padding(horizontal = 4.dp)
    )
}

@Composable
private fun ChannelList(
    channels: List<Channel>,
    selectedChannel: Channel?,
    onChannelSelected: (Channel) -> Unit,
    initialFocus: FocusRequester
) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth()
    ) {
        items(
            items = channels,
            key = { it.id }
        ) { channel ->
            val isSelected = selectedChannel?.id == channel.id
            ChannelItem(
                channel = channel,
                selected = isSelected,
                onClick = { onChannelSelected(channel) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .focusRequester(if (isSelected && channel.id == channels.firstOrNull()?.id) initialFocus else FocusRequester())
            )
        }
    }
}

@Composable
private fun ChannelItem(
    channel: Channel,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clickable(onClick = onClick)
            .border(
                if (selected) 3.dp else 0.dp,
                MaterialTheme.colorScheme.primary,
                RoundedCornerShape(12.dp)
            ),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp)
        ) {
            Box(
                modifier = Modifier.size(48.dp).background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = channel.name.take(1).uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                channel.group?.let { group ->
                    Text(
                        text = group,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeSelector(
    label: String,
    timeMillis: Long,
    onChange: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val calendar = Calendar.getInstance().apply { timeInMillis = timeMillis }
    var hour by remember { mutableIntStateOf(calendar.get(Calendar.HOUR_OF_DAY)) }
    var minute by remember { mutableIntStateOf(calendar.get(Calendar.MINUTE)) }

    LaunchedEffect(timeMillis) {
        val c = Calendar.getInstance().apply { timeInMillis = timeMillis }
        hour = c.get(Calendar.HOUR_OF_DAY)
        minute = c.get(Calendar.MINUTE)
    }

    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            text = "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}",
            style = MaterialTheme.typography.displayMedium,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .textAlign(TextAlign.Center)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = { onChange(timeMillis - 3_600_000) },
                modifier = Modifier.weight(1f)
            ) {
                Text(text = "-1 Std")
            }
            Button(
                onClick = { onChange(timeMillis + 3_600_000) },
                modifier = Modifier.weight(1f)
            ) {
                Text(text = "+1 Std")
            }
            Button(
                onClick = { onChange(timeMillis - 900_000) },
                modifier = Modifier.weight(1f)
            ) {
                Text(text = "-15 Min")
            }
            Button(
                onClick = { onChange(timeMillis + 900_000) },
                modifier = Modifier.weight(1f)
            ) {
                Text(text = "+15 Min")
            }
        }
    }
}

@Composable
private fun QualityList(
    qualities: List<RecordingQuality>,
    selectedQuality: RecordingQuality?,
    onQualitySelected: (RecordingQuality) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth()
    ) {
        items(
            items = qualities,
            key = { it.id }
        ) { quality ->
            val isSelected = selectedQuality?.id == quality.id
            ListItem(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = { onQualitySelected(quality) }),
                selected = isSelected,
                leadingContent = {
                    RadioButton(
                        selected = isSelected,
                        onClick = { onQualitySelected(quality) },
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                },
                colors = ListItemDefaults.listItemColors(
                    containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                )
            ) {
                Text(
                    text = quality.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${quality.width} × ${quality.height} • ${quality.bitrate / 1000} kbit/s",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ErrorText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
    )
}
