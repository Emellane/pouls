package fr.debitreseau.indicateur

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Validation pure du glisser de la pastille flottante (sans dépendance Android). */
class OverlayDragStateTest {

    private val bounds = 140..1780

    @Test
    fun `un appui sous le seuil tactile ne declenche pas de glisser`() {
        val state = OverlayDragState(touchSlop = 24)
        state.down(x = 300, y = 500, rawX = 100f, rawY = 100f, maxX = 980, verticalBounds = bounds)

        assertNull(state.move(110f, 110f))
        assertFalse(state.dragging)
        assertFalse(state.up())
    }

    @Test
    fun `le seuil tactile est strictement depasse et vaut pour les deux axes`() {
        val state = OverlayDragState(touchSlop = 24)
        state.down(x = 300, y = 500, rawX = 100f, rawY = 100f, maxX = 980, verticalBounds = bounds)

        // Exactement égal au seuil : toujours considéré comme un simple appui.
        assertNull(state.move(124f, 124f))
        assertFalse(state.dragging)

        // Dépassement vertical seul : le glisser démarre.
        assertEquals(OverlayPoint(x = 300, y = 525), state.move(100f, 125f))
        assertTrue(state.dragging)
    }

    @Test
    fun `au dela du seuil la pastille suit le doigt et reste dans l ecran`() {
        val state = OverlayDragState(touchSlop = 24)
        state.down(x = 300, y = 500, rawX = 100f, rawY = 100f, maxX = 980, verticalBounds = bounds)

        assertEquals(OverlayPoint(x = 330, y = 510), state.move(130f, 110f))
        assertTrue(state.dragging)

        // Mouvement très ample vers le bas-droite puis haut-gauche : borné à l'écran.
        assertEquals(OverlayPoint(x = 980, y = 1780), state.move(5000f, 5000f))
        assertEquals(OverlayPoint(x = 0, y = 140), state.move(-5000f, -5000f))
        assertTrue(state.up())
    }

    @Test
    fun `un mouvement extreme ne deborde pas de l entier`() {
        val state = OverlayDragState(touchSlop = 24)
        state.down(x = 100, y = 200, rawX = 0f, rawY = 0f, maxX = 980, verticalBounds = bounds)

        assertEquals(OverlayPoint(x = 980, y = 1780), state.move(Float.MAX_VALUE, Float.MAX_VALUE))
        assertEquals(OverlayPoint(x = 0, y = 140), state.move(Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY))
    }

    @Test
    fun `un nouveau geste reinitialise l etat de glisser`() {
        val state = OverlayDragState(touchSlop = 24)
        state.down(x = 300, y = 500, rawX = 0f, rawY = 0f, maxX = 980, verticalBounds = bounds)
        state.move(100f, 0f)
        assertTrue(state.dragging)

        state.down(x = 400, y = 600, rawX = 0f, rawY = 0f, maxX = 980, verticalBounds = bounds)
        assertFalse(state.dragging)
        assertNull(state.move(5f, 5f))
        assertFalse(state.up())
    }
}
