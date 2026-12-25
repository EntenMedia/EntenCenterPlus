package de.entencenter.mobile.ui.mediathek

import androidx.compose.foundation.clickable
import androidx.compose.foundation.clickable.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.hilt.lifecycle.HiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import de.entencenter.core.data.model.ContinueWatchingEntry
import de.entencenter.core.data.model.MediaItem
import de.entencenter.mobile.R
import de.entencenter.mobile.theme.MobileTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContinueWatchingScreen(
    navController: NavHostController = rememberNavController(),
    viewModel: ContinueWatchingViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val windowSizeClass = calculateWindowSizeClass(context)
    val scope = rememberCoroutineScope()

    val entries by viewModel.continueWatching.collectAsStateWithLifecycle(lifecycleOwner = lifecycleOwner)

    val columnCount = when (windowSizeClass.widthSizeClass) {
        WindowWidthSizeClass.Expanded -> 6
        WindowWidthSizeClass.Large -> 4
        WindowWidthSizeClass.Medium -> 3
        WindowWidthSizeClass.Compact -> 2
    }

    val gridState = rememberLazyGridState()

    MobileTheme {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.continue_watching_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = stringResource(R.string.navigate_up)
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
                if (entries.isEmpty()) {
                    ContinueWatchingEmptyState(
                        modifier = Modifier.fillMaxSize(),
                        onAddContent = {
                            navController.navigate(MediaLibraryRoutes.mediaLibraryRoute)
                        }
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columnCount),
                        state = gridState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = paddingValues
                    ) {
                        items(
                            items = entries,
                            key = { it.mediaItem.id }
                        ) { entry ->
                            ContinueWatchingItem(
                                entry = entry,
                                onResume = {
                                    viewModel.resume(entry)
                                    scope.launch {
                                        navController.navigate(MediaLibraryRoutes.playerRoute(entry.mediaItem.id))
                                    }
                                },
                                onRemove = {
                                    viewModel.remove(entry)
                                },
                                onDetails = {
                                    navController.navigate(MediaLibraryRoutes.detailRoute(entry.mediaItem.id))
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ContinueWatchingItem(
    entry: ContinueWatchingEntry,
    onResume: () -> Unit,
    onRemove: () -> Unit,
    onDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mediaItem = entry.mediaItem
    val progress = if (entry.durationMs > 0) entry.positionMs.toFloat() / entry.durationMs else 0f
    val focusRequester = remember { FocusRequester() }
    val focusState = remember { FocusState() }
    val isFocused by focusState.isFocused

    Box(
        modifier = modifier
            .focusRequester(focusRequester)
            .focusState(focusState)
            .focusable()
            .border(
                if (isFocused) 2.dp else 0.dp,
                MaterialTheme.colorScheme.primary,
                RoundedCornerShape(12.dp)
            )
            .clickable(
                role = Role.Button,
                onClick = onDetails
            )
            .width(180.dp)
            .height(260.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Icon(
                    imageVector = Icons.Default.Movie,
                    contentDescription = null,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Text(
                text = mediaItem.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatTime(entry.positionMs),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
                Text(
                    text = formatTime(entry.durationMs),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
            }

            LinearProgressIndicator(
                progress = progress,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = onResume) {
                    Text(text = "Weiter")
                }
                TextButton(onClick = onRemove) {
                    Text(text = "Entfernen")
                }
            }
        }
    }
}

@Composable
fun ContinueWatchingEmptyState(
    modifier: Modifier = Modifier,
    onAddContent: () -> Unit
) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.History,
            contentDescription = null,
            modifier = Modifier.size(64.dp)
        )
        Text(
            text = "Noch keine Fortsetzung",
            style = MaterialTheme.typography.titleMedium
        )
        TextButton(onClick = onAddContent) {
            Text(text = "Zur Mediathek")
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format("%02d:%02d", minutes, seconds)
}

object MediaLibraryRoutes {
    const val mediaLibraryRoute = "medialibrary"

    fun playerRoute(mediaItemId: String): String = "player/$mediaItemId"

    fun detailRoute(mediaItemId: String): String = "detail/$mediaItemId"
}

@HiltViewModel
class ContinueWatchingViewModel @Inject constructor() : ViewModel() {

    private val _continueWatching = MutableStateFlow(emptyList<ContinueWatchingEntry>())
    val continueWatching: StateFlow<List<ContinueWatchingEntry>> = _continueWatching.asStateFlow()

    fun resume(entry: ContinueWatchingEntry) {
        // Wiedergabeposition wird durch den Player übernommen;
        // der Eintrag bleibt in der Liste, bis er explizit entfernt wird.
    }

    fun remove(entry: ContinueWatchingEntry) {
        val current = _continueWatching.value
        _continueWatching.value = current.filter { it.mediaItem.id != entry.mediaItem.id }
    }

    fun setEntries(entries: List<ContinueWatchingEntry>) {
        _continueWatching.value = entries
    }
}
