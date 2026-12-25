package de.entencenter.core.player

import android.graphics.Matrix
import android.view.View

/**
 * Hilfsklasse zur Verwaltung der Videoausgabe-Drehung im internen Media3-Player.
 *
 * Unterstützt Drehungen um 0, 90, 180 und 270 Grad im Uhrzeigersinn.
 * Instanzen dieser Klasse sind zustandsbehaftet und können pro Player-Instanz
 * verwendet werden. Die Klasse berechnet Transformationsmatrixen, die auf
 * Android-Views oder Compose-AndroidView-Container angewendet werden können.
 */
class VideoRotationHelper(private var rotation: Rotation = Rotation.ROTATION_0) {

    enum class Rotation(val degrees: Float) {
        ROTATION_0(0f),
        ROTATION_90(90f),
        ROTATION_180(180f),
        ROTATION_270(270f)
    }

    /**
     * Gibt die aktuell eingestellte Rotation zurück.
     */
    fun getRotation(): Rotation = rotation

    /**
     * Setzt die Rotation auf den angegebenen Wert.
     */
    fun setRotation(rotation: Rotation) {
        this.rotation = rotation
    }

    /**
     * Dreht das Video um 90 Grad im Uhrzeigersinn.
     */
    fun rotateClockwise() {
        rotation = when (rotation) {
            Rotation.ROTATION_0 -> Rotation.ROTATION_90
            Rotation.ROTATION_90 -> Rotation.ROTATION_180
            Rotation.ROTATION_180 -> Rotation.ROTATION_270
            Rotation.ROTATION_270 -> Rotation.ROTATION_0
        }
    }

    /**
     * Dreht das Video um 90 Grad gegen den Uhrzeigersinn.
     */
    fun rotateCounterClockwise() {
        rotation = when (rotation) {
            Rotation.ROTATION_0 -> Rotation.ROTATION_270
            Rotation.ROTATION_90 -> Rotation.ROTATION_0
            Rotation.ROTATION_180 -> Rotation.ROTATION_90
            Rotation.ROTATION_270 -> Rotation.ROTATION_180
        }
    }

    /**
     * Setzt die Rotation auf den Normalzustand (0 Grad).
     */
    fun resetRotation() {
        rotation = Rotation.ROTATION_0
    }

    /**
     * Gibt an, ob die aktuelle Rotation die Video-Dimensionen tauscht
     * (90 oder 270 Grad).
     */
    fun swapsDimensions(): Boolean {
        return rotation == Rotation.ROTATION_90 || rotation == Rotation.ROTATION_270
    }

    /**
     * Berechnet eine [Matrix], die das Video innerhalb der angegebenen
     * Viewport-Dimensionen skaliert, zentriert und rotiert.
     *
     * @param viewWidth  Breite der Zieloberfläche in Pixeln
     * @param viewHeight Höhe der Zieloberfläche in Pixeln
     * @param videoWidth Breite des Videomaterials in Pixeln
     * @param videoHeight Höhe des Videomaterials in Pixeln
     * @return Eine [Matrix], die auf die Videooberfläche (z. B. über
     *         [View.setMatrix]) angewendet werden kann.
     */
    fun getTransformationMatrix(
        viewWidth: Int,
        viewHeight: Int,
        videoWidth: Int,
        videoHeight: Int
    ): Matrix {
        val matrix = Matrix().apply { reset() }

        if (viewWidth <= 0 || viewHeight <= 0 || videoWidth <= 0 || videoHeight <= 0) {
            return matrix
        }

        val rotationDegrees = rotation.degrees

        // Effektive Video-Dimensionen nach Rotation
        val effectiveVideoWidth = if (rotationDegrees == 90f || rotationDegrees == 270f) {
            videoHeight.toFloat()
        } else {
            videoWidth.toFloat()
        }
        val effectiveVideoHeight = if (rotationDegrees == 90f || rotationDegrees == 270f) {
            videoWidth.toFloat()
        } else {
            videoHeight.toFloat()
        }

        // Skalierung, sodass das Video vollständig in die View passt (centerInside)
        val scale = minOf(viewWidth.toFloat() / effectiveVideoWidth, viewHeight.toFloat() / effectiveVideoHeight)

        // Zentrierte Position des (gedrehten) Videos innerhalb der View
        val dx = (viewWidth - effectiveVideoWidth * scale) / 2f
        val dy = (viewHeight - effectiveVideoHeight * scale) / 2f

        // Transformation aufbauen: Skalieren -> Zentrieren -> Rotieren um View-Zentrum
        matrix.postScale(scale, scale)
        matrix.postTranslate(dx, dy)
        matrix.postRotate(rotationDegrees, viewWidth / 2f, viewHeight / 2f)

        return matrix
    }

    /**
     * Berechnet eine normalisierte [Matrix] für Koordinaten im Bereich 0.0 bis 1.0,
     * nützlich für Compose-Shader oder benutzerdefinierte Zeichnung.
     */
    fun getNormalizedTransformationMatrix(): Matrix {
        return Matrix().apply {
            postRotate(rotation.degrees, 0.5f, 0.5f)
        }
    }

    /**
     * Wendet die aktuelle Transformationsmatrix auf die angegebene [View] an.
     * Die View muss die passenden Dimensionen (width/height) bereits besitzen.
     *
     * @param view      Die Ziel-View (z. B. PlayerView oder VideoSurface-Container)
     * @param videoWidth  Breite des Videomaterials in Pixeln
     * @param videoHeight Höhe des Videomaterials in Pixeln
     */
    fun applyToView(view: View, videoWidth: Int, videoHeight: Int) {
        val matrix = getTransformationMatrix(view.width, view.height, videoWidth, videoHeight)
        view.setMatrix(matrix)
        view.invalidate()
    }
}
