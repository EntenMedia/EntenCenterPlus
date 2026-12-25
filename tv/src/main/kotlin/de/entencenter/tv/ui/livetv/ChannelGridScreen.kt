package de.entencenter.tv.ui.livetv

import androidx.compose.foundation.clickable
import androidx.compose.foundation.focus.focusable
import androidx.compose.foundation.focus.focusObserver
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.GridCells
import androidx.compose.foundation.lazy.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextAlign
import androidx.compose.material3.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.HiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import de.entencenter.core.data.livetv.model.Channel
import de.entencenter.core.data.livetv.repository.LiveTvRepository
import de.entencenter.tv.ui.livetv.component.ChannelLogo
import de.entencenter.tv.ui.livetv.component.ProviderBadge
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChannelGridViewModel @Inject constructor(
    private val repository: LiveTvRepository
) : ViewModel() {
    private val _channels = MutableStateFlow<List<Channel>>(emptyList())
    val channels: StateFlow<List<Channel>> = _channels.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun loadChannels() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                _channels.value = repository.getChannels()
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }
}

@Composable
fun ChannelGridScreen(
    viewModel: ChannelGridViewModel,
    onChannelSelected: (Channel) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val channels by viewModel.channels.collectAsStateWithLifecycle(emptyList())
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle(false)
    val error by viewModel.error.collectAsStateWithLifecycle(null as String?)

    LaunchedEffect(Unit) {
        viewModel.loadChannels()
    }

    Column(modifier = modifier.fillMaxSize()) {
        Text(
            text = context.getString(R.string.livetv_channels),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(start = 24.dp, top = 24.dp, end = 24.dp)
        )

        if (isLoading) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(Modifier.size(48.dp))
            }
        } else if (error != null) {
            Column(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = error,
                    color = Color.Red,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(24.dp)
                )
                Button(
                    onClick = { viewModel.loadChannels() },
                    modifier = Modifier.padding(top = 16.dp)
                ) {
                    Text(text = context.getString(R.string.livetv_retry))
                }
            }
        } else if (channels.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = context.getString(R.string.livetv_no_channels),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(24.dp)
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(24.dp)
            ) {
                items(
                    items = channels,
                    key = { it.id }
                ) { channel ->
                    ChannelGridItem(
                        channel = channel,
                        onClick = { onChannelSelected(channel) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ChannelGridItem(
    channel: Channel,
    onClick: () -> Unit,
) {
    var isFocused by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .focusable()
            .focusObserver { focused -> isFocused = focused }
            .size(200.dp, 260.dp)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (isFocused) Color(0xFF3B82F6) else MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        elevation = if (isFocused) 12.dp else 4.dp,
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ChannelLogo(
                channel = channel,
                modifier = Modifier.size(110.dp)
            )
            Spacer(Modifier.size(12.dp))
            Text(
                text = channel.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            Spacer(Modifier.size(8.dp))
            ProviderBadge(providerId = channel.providerId)
        }
    }
}
