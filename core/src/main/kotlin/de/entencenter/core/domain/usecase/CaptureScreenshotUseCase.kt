package de.entencenter.core.domain.usecase

import android.graphics.Bitmap
import de.entencenter.core.player.ScreenshotHelper
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

/**
 * Use-Case zum Erstellen eines Screenshots des aktuell im Player angezeigten Frames.
 *
 * Die Erfassung erfolgt über den [ScreenshotHelper], der direkt auf den aktiven
 * Media3-Player zugreift. Der Aufruf läuft im Dispatcher-Default-Thread, damit die
 * UI nicht blockiert wird.
 */
class CaptureScreenshotUseCase(
    private val screenshotHelper: ScreenshotHelper
) {

    /**
     * Erstellt einen Screenshot des aktuellen Player-Frames.
     *
     * @return Das erfasste [Bitmap] oder `null`, wenn kein Frame verfügbar ist
     *         (z. B. weil kein Medium geladen oder der Player nicht bereit ist).
     */
    suspend fun execute(): Bitmap? {
        return withContext(Dispatchers.Default) {
            screenshotHelper.captureCurrentFrame()
        }
    }
}
