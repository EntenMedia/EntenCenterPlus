package de.entencenter.core.data.model

/**
 * Modell für eine einzelne Seite eines Dokuments (PDF, Office etc.) während der Vorschau.
 *
 * Eine [DocumentPage] repräsentiert eine logische Seite, die entweder bereits gerendert wurde,
 * noch gerendert werden muss oder bei der das Rendering fehlgeschlagen ist.
 */
data class DocumentPage(
    /** Eindeutige ID des Dokuments, zu dem diese Seite gehört. */
    val documentId: String,
    /** Seitennummer, beginnend bei 1. */
    val pageNumber: Int,
    /** Optionaler URI zur Originalseite oder zum Quelldokument im NAS-Cache. */
    val sourceUri: String?,
    /** Lokaler Pfad zur bereits gerenderten Seitenbild-Datei im App-Cache, falls vorhanden. */
    val localCachePath: String?,
    /** Breite der gerenderten Seite in Pixeln. */
    val width: Int,
    /** Höhe der gerenderten Seite in Pixeln. */
    val height: Int,
    /** Dateigröße der gecachten Seite in Bytes. */
    val fileSizeBytes: Long = 0,
    /** Aktueller Rendering-Zustand der Seite. */
    val renderState: PageRenderState = PageRenderState.PENDING,
    /** Extrahierter Textinhalt der Seite für Suche und Barrierefreiheit, falls verfügbar. */
    val textContent: String? = null,
    /** Drehwinkel der Seite in Grad (0, 90, 180, 270). */
    val rotationDegrees: Int = 0,
    /** Zeitstempel des Erstellens in Millisekunden seit der Unix-Epoche. */
    val createdAt: Long = System.currentTimeMillis(),
    /** Zeitstempel des letzten Zugriffs in Millisekunden seit der Unix-Epoche. */
    val lastAccessedAt: Long = System.currentTimeMillis()
) {
    /** Gibt zurück, ob die Seite bereit zur Anzeige ist. */
    val isReady: Boolean
        get() = renderState == PageRenderState.READY && localCachePath != null

    /** Gibt zurück, ob die Seite noch gerendert werden muss. */
    val isPending: Boolean
        get() = renderState == PageRenderState.PENDING

    /** Gibt zurück, ob das Rendering fehlgeschlagen ist. */
    val isFailed: Boolean
        get() = renderState == PageRenderState.FAILED

    /** Gibt das Seitenverhältnis (Breite / Höhe) zurück. */
    val aspectRatio: Float
        get() = if (height > 0) width.toFloat() / height else 1f
}

/**
 * Zustände des Renderings einer Dokumentseite.
 */
enum class PageRenderState {
    /** Die Seite wurde noch nicht gerendert. */
    PENDING,
    /** Das Rendering läuft gerade. */
    RENDERING,
    /** Die Seite ist gerendert und kann angezeigt werden. */
    READY,
    /** Beim Rendering ist ein Fehler aufgetreten. */
    FAILED
}
