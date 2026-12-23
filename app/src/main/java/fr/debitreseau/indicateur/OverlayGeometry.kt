package fr.debitreseau.indicateur

import kotlin.math.abs

/** Position entière de la pastille flottante (coordonnées écran de la fenêtre overlay). */
internal data class OverlayPoint(val x: Int, val y: Int)

/**
 * Calculs purs de placement de la pastille flottante : la pastille reste toujours
 * dans les limites visibles de l'écran, sans jamais recouvrir les barres système.
 */
internal object OverlayGeometry {

    /** Abscisse maximale : bord droit de l'écran moins la largeur de la pastille. */
    fun maxX(screenWidth: Int, viewWidth: Int): Int = (screenWidth - viewWidth).coerceAtLeast(0)

    /** Abscisse par défaut : collée au bord droit avec une petite marge. */
    fun defaultX(screenWidth: Int, viewWidth: Int, edgeMarginPx: Int): Int =
        (screenWidth - viewWidth - edgeMarginPx).coerceAtLeast(0)

    /**
     * Bornes verticales autorisées : du bas de la barre d'état / encoche + petit espace,
     * au haut de la barre de navigation moins la hauteur de la pastille et le petit espace.
     * [IntRange.last] n'est jamais inférieur à [IntRange.first] (écran très petit).
     */
    fun verticalBounds(
        screenHeight: Int,
        viewHeight: Int,
        topInset: Int,
        bottomInset: Int,
        gapPx: Int,
    ): IntRange {
        val minY = (topInset + gapPx).coerceAtLeast(0)
        val maxY = (screenHeight - bottomInset - viewHeight - gapPx).coerceAtLeast(minY)
        return minY..maxY
    }

    /** Position horizontale initiale : mémorisée si valide, sinon position par défaut. */
    fun initialX(savedX: Int, defaultX: Int, maxX: Int): Int {
        val safeMax = maxX.coerceAtLeast(0)
        return if (savedX >= 0) savedX.coerceIn(0, safeMax) else defaultX.coerceIn(0, safeMax)
    }

    /** Position verticale initiale : mémorisée si valide, sinon haut de la zone autorisée. */
    fun initialY(savedY: Int, bounds: IntRange): Int =
        if (savedY >= 0) savedY.coerceIn(bounds.first, bounds.last) else bounds.first

    fun clampX(x: Int, maxX: Int): Int = x.coerceIn(0, maxX.coerceAtLeast(0))

    fun clampY(y: Int, bounds: IntRange): Int = y.coerceIn(bounds.first, bounds.last)
}

/**
 * État pur d'un glisser de pastille : seuil tactile, déplacement borné à l'écran.
 * Aucune dépendance Android : testable directement.
 */
internal class OverlayDragState(private val touchSlop: Int) {

    private var startX = 0
    private var startY = 0
    private var downRawX = 0f
    private var downRawY = 0f
    private var maxX = 0
    private var minY = 0
    private var maxY = 0

    /** Vrai dès que le doigt a dépassé le seuil tactile : le geste déplace la pastille. */
    var dragging = false
        private set

    /** Début du geste : mémorise la position de départ et les bornes courantes. */
    fun down(x: Int, y: Int, rawX: Float, rawY: Float, maxX: Int, verticalBounds: IntRange) {
        startX = x
        startY = y
        downRawX = rawX
        downRawY = rawY
        dragging = false
        this.maxX = maxX.coerceAtLeast(0)
        minY = verticalBounds.first
        maxY = verticalBounds.last
    }

    /**
     * Déplacement du doigt : retourne la nouvelle position bornée dès que le seuil tactile
     * est franchi, ou null tant que le geste reste dans la zone d'un simple appui.
     */
    fun move(rawX: Float, rawY: Float): OverlayPoint? {
        val dx = rawX - downRawX
        val dy = rawY - downRawY
        if (!dragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) dragging = true
        if (!dragging) return null
        // Arithmétique flottante puis conversion saturée : pas de débordement entier
        // même avec un mouvement très ample.
        return OverlayPoint(
            x = (startX + dx).toInt().coerceIn(0, maxX),
            y = (startY + dy).toInt().coerceIn(minY, maxY),
        )
    }

    /** Fin du geste : vrai s'il s'agissait d'un glisser (position à enregistrer), faux pour un appui. */
    fun up(): Boolean = dragging
}
