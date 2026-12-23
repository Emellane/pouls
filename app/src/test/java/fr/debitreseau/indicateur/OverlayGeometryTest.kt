package fr.debitreseau.indicateur

import org.junit.Assert.assertEquals
import org.junit.Test

/** Validation pure du placement de la pastille flottante (sans dépendance Android). */
class OverlayGeometryTest {

    @Test
    fun `largeur maximale et position par defaut avec marge`() {
        assertEquals(980, OverlayGeometry.maxX(screenWidth = 1080, viewWidth = 100))
        assertEquals(964, OverlayGeometry.defaultX(screenWidth = 1080, viewWidth = 100, edgeMarginPx = 16))
        // Pastille plus large que l'écran : jamais de coordonnée négative.
        assertEquals(0, OverlayGeometry.maxX(screenWidth = 100, viewWidth = 140))
        assertEquals(0, OverlayGeometry.defaultX(screenWidth = 100, viewWidth = 140, edgeMarginPx = 16))
    }

    @Test
    fun `les bornes verticales restent entre barre d etat et barre de navigation`() {
        val bounds = OverlayGeometry.verticalBounds(
            screenHeight = 2400,
            viewHeight = 100,
            topInset = 120,
            bottomInset = 500,
            gapPx = 20,
        )
        assertEquals(140..1780, bounds)
    }

    @Test
    fun `un ecran tres petit garde une borne unique`() {
        val bounds = OverlayGeometry.verticalBounds(
            screenHeight = 200,
            viewHeight = 100,
            topInset = 120,
            bottomInset = 0,
            gapPx = 20,
        )
        assertEquals(140..140, bounds)
    }

    @Test
    fun `la position initiale reutilise la memoire si elle est valide`() {
        assertEquals(964, OverlayGeometry.initialX(savedX = -1, defaultX = 964, maxX = 980))
        assertEquals(200, OverlayGeometry.initialX(savedX = 200, defaultX = 964, maxX = 980))
        // Position mémorisée devenue hors écran (rotation) : ramenée dans les bornes.
        assertEquals(980, OverlayGeometry.initialX(savedX = 5000, defaultX = 964, maxX = 980))
        assertEquals(0, OverlayGeometry.initialX(savedX = -1, defaultX = -20, maxX = 980))

        assertEquals(140, OverlayGeometry.initialY(savedY = -1, bounds = 140..1780))
        assertEquals(500, OverlayGeometry.initialY(savedY = 500, bounds = 140..1780))
        assertEquals(1780, OverlayGeometry.initialY(savedY = 9999, bounds = 140..1780))
        assertEquals(140, OverlayGeometry.initialY(savedY = 2, bounds = 140..1780))
    }

    @Test
    fun `le recalage apres rotation borne horizontalement et verticalement`() {
        assertEquals(0, OverlayGeometry.clampX(-30, maxX = 980))
        assertEquals(980, OverlayGeometry.clampX(2000, maxX = 980))
        assertEquals(500, OverlayGeometry.clampX(500, maxX = 980))
        assertEquals(140, OverlayGeometry.clampY(10, bounds = 140..1780))
        assertEquals(1780, OverlayGeometry.clampY(3000, bounds = 140..1780))
        assertEquals(700, OverlayGeometry.clampY(700, bounds = 140..1780))
    }
}
