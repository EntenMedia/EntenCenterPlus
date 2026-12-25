package de.entencenter.core.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import androidx.work.WorkManager

/**
 * Zentrale Konfiguration und Einrichtung von WorkManager für Hintergrund-Synchronisation.
 */
object WorkManagerConfig {

    /**
     * Initialisiert WorkManager mit einer anwenderspezifischen Konfiguration.
     * Sollte einmal in der [android.app.Application] aufgerufen werden.
     * Die [HiltWorkerFactory] wird per Hilt injiziert und hier übergeben,
     * damit @HiltWorker-Worker korrekt instanziiert werden.
     */
    fun initialize(context: Context, workerFactory: HiltWorkerFactory) {
        val configuration = Configuration.Builder()
            .setMinimumLoggingLevel(android.util.Log.INFO)
            .setWorkerFactory(workerFactory)
            .build()

        try {
            WorkManager.initialize(context, configuration)
        } catch (e: IllegalStateException) {
            // WorkManager ist bereits initialisiert.
        }
    }

    fun workManager(context: Context): WorkManager = WorkManager.getInstance(context)
}
