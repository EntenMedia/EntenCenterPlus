package de.entencenter.core.domain.usecase

import de.entencenter.core.data.model.ImageItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentLinkedQueue

data class SlideshowSettings(
    val intervalSeconds: Int = 5,
    val shuffle: Boolean = false,
    val repeat: Boolean = true
)

sealed class SlideshowState {
    object Idle : SlideshowState()
    data class Playing(
        val currentIndex: Int,
        val currentItem: ImageItem,
        val isPaused: Boolean,
        val totalItems: Int
    ) : SlideshowState()
    object Stopped : SlideshowState()
}

sealed class SlideshowCommand {
    object Play : SlideshowCommand()
    object Pause : SlideshowCommand()
    object Resume : SlideshowCommand()
    object Stop : SlideshowCommand()
    object Next : SlideshowCommand()
    object Previous : SlideshowCommand()
    data class SeekToIndex(val index: Int) : SlideshowCommand()
    data class UpdateSettings(val settings: SlideshowSettings) : SlideshowCommand()
}

class StartSlideshowUseCase(
    private val coroutineScope: CoroutineScope
) {

    private val _state = MutableStateFlow(SlideshowState.Idle)
    val state: StateFlow<SlideshowState> = _state.asStateFlow()

    private var slideshowJob: Job? = null
    private var currentItems: List<ImageItem> = emptyList()
    private lateinit var currentSettings: SlideshowSettings
    private var effectiveOrder: List<Int> = emptyList()
    private var currentPosition = 0
    private val commandQueue = ConcurrentLinkedQueue<SlideshowCommand>()

    suspend fun start(items: List<ImageItem>, settings: SlideshowSettings) = withContext(Dispatchers.Main) {
        stopInternal()
        currentItems = items
        currentSettings = settings
        effectiveOrder = buildOrder(items, settings)
        currentPosition = 0
        if (items.isEmpty()) {
            _state.value = SlideshowState.Idle
        } else {
            _state.value = SlideshowState.Playing(0, items[effectiveOrder.first()], false, items.size)
            slideshowJob = coroutineScope.launch {
                runLoop()
            }
        }
    }

    private suspend fun runLoop() {
        while (isActive) {
            drainCommands()
            val playing = _state.value as? SlideshowState.Playing
            if (playing == null || playing.isPaused) {
                delay(200)
                continue
            }

            val itemIndex = effectiveOrder[playing.currentIndex]
            val item = currentItems[itemIndex]
            _state.value = SlideshowState.Playing(playing.currentIndex, item, false, currentItems.size)

            val intervalMs = currentSettings.intervalSeconds * 1000L
            delay(intervalMs)

            drainCommands()
            if (!isActive) break
            val stillPlaying = _state.value as? SlideshowState.Playing
            if (stillPlaying == null || stillPlaying.isPaused) continue

            nextInternal()
        }
    }

    private fun drainCommands() {
        while (true) {
            val cmd = commandQueue.poll()
            if (cmd == null) break
            when (cmd) {
                SlideshowCommand.Play -> resumeInternal()
                SlideshowCommand.Pause -> pauseInternal()
                SlideshowCommand.Resume -> resumeInternal()
                SlideshowCommand.Stop -> stopInternal()
                SlideshowCommand.Next -> nextInternal()
                SlideshowCommand.Previous -> previousInternal()
                is SlideshowCommand.SeekToIndex -> seekToInternal(cmd.index)
                is SlideshowCommand.UpdateSettings -> currentSettings = cmd.settings
            }
        }
    }

    suspend fun pause() = withContext(Dispatchers.Main) {
        commandQueue.offer(SlideshowCommand.Pause)
        pauseInternal()
    }

    private fun pauseInternal() {
        val current = _state.value
        if (current is SlideshowState.Playing && !current.isPaused) {
            _state.value = current.copy(isPaused = true)
        }
    }

    suspend fun resume() = withContext(Dispatchers.Main) {
        commandQueue.offer(SlideshowCommand.Resume)
        resumeInternal()
    }

    private fun resumeInternal() {
        val current = _state.value
        if (current is SlideshowState.Playing && current.isPaused) {
            _state.value = current.copy(isPaused = false)
        }
    }

    suspend fun stop() = withContext(Dispatchers.Main) {
        commandQueue.offer(SlideshowCommand.Stop)
        stopInternal()
    }

    private fun stopInternal() {
        slideshowJob?.cancel()
        slideshowJob = null
        currentItems = emptyList()
        effectiveOrder = emptyList()
        currentPosition = 0
        _state.value = SlideshowState.Stopped
    }

    suspend fun next() = withContext(Dispatchers.Main) {
        commandQueue.offer(SlideshowCommand.Next)
        nextInternal()
    }

    private fun nextInternal() {
        if (effectiveOrder.isEmpty()) {
            stopInternal()
            return
        }
        currentPosition = (currentPosition + 1) % effectiveOrder.size
        if (currentPosition == 0 && !currentSettings.repeat) {
            stopInternal()
            return
        }
        applyCurrentPosition()
    }

    suspend fun previous() = withContext(Dispatchers.Main) {
        commandQueue.offer(SlideshowCommand.Previous)
        previousInternal()
    }

    private fun previousInternal() {
        if (effectiveOrder.isEmpty()) return
        currentPosition = (currentPosition - 1 + effectiveOrder.size) % effectiveOrder.size
        applyCurrentPosition()
    }

    suspend fun seekTo(index: Int) = withContext(Dispatchers.Main) {
        commandQueue.offer(SlideshowCommand.SeekToIndex(index))
        seekToInternal(index)
    }

    private fun seekToInternal(index: Int) {
        if (index < 0 || index >= effectiveOrder.size) return
        currentPosition = index
        applyCurrentPosition()
    }

    suspend fun updateSettings(settings: SlideshowSettings) = withContext(Dispatchers.Main) {
        commandQueue.offer(SlideshowCommand.UpdateSettings(settings))
        currentSettings = settings
        effectiveOrder = buildOrder(currentItems, settings)
        if (currentPosition >= effectiveOrder.size) {
            currentPosition = effectiveOrder.size - 1
        }
        if (currentPosition < 0) currentPosition = 0
        val current = _state.value
        if (current is SlideshowState.Playing) {
            val item = currentItems[effectiveOrder[currentPosition]]
            _state.value = current.copy(currentIndex = currentPosition, currentItem = item)
        }
    }

    private fun applyCurrentPosition() {
        if (effectiveOrder.isEmpty()) return
        val itemIndex = effectiveOrder[currentPosition]
        val item = currentItems[itemIndex]
        _state.value = SlideshowState.Playing(currentPosition, item, false, currentItems.size)
    }

    private fun buildOrder(items: List<ImageItem>, settings: SlideshowSettings): List<Int> {
        val indices = items.indices.toMutableList()
        if (settings.shuffle) {
            indices.shuffle()
        }
        return indices
    }

    fun shutdown() {
        stopInternal()
    }
}
