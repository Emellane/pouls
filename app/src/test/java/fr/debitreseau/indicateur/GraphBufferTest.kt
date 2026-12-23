package fr.debitreseau.indicateur

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** Validation pure du tampon circulaire du mini-graphe (sans dépendance Android). */
class GraphBufferTest {

    @Test
    fun `un tampon vide puis alimente conserve l ordre chronologique`() {
        val buffer = GraphBuffer(capacity = 3)
        assertEquals(0, buffer.size)
        assertEquals(1f, buffer.scaleMax, 0f)

        buffer.add(100.0, 50.0)
        buffer.add(200.0, 100.0)

        assertEquals(2, buffer.size)
        assertEquals(100f, buffer.downAt(0), 0f)
        assertEquals(200f, buffer.downAt(1), 0f)
        assertEquals(50f, buffer.upAt(0), 0f)
        assertEquals(100f, buffer.upAt(1), 0f)
    }

    @Test
    fun `le tampon circulaire oublie les plus anciens quand il est plein`() {
        val buffer = GraphBuffer(capacity = 3)
        buffer.add(100.0, 0.0)
        buffer.add(200.0, 0.0)
        buffer.add(300.0, 0.0)
        buffer.add(400.0, 0.0)

        assertEquals(3, buffer.size)
        assertEquals(200f, buffer.downAt(0), 0f)
        assertEquals(300f, buffer.downAt(1), 0f)
        assertEquals(400f, buffer.downAt(2), 0f)
    }

    @Test
    fun `les valeurs negatives ou non finies deviennent nulles`() {
        val buffer = GraphBuffer(capacity = 4)
        buffer.add(-10.0, Double.NaN)
        buffer.add(Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY)
        buffer.add(42.0, 0.5)

        assertEquals(0f, buffer.downAt(0), 0f)
        assertEquals(0f, buffer.upAt(0), 0f)
        assertEquals(0f, buffer.downAt(1), 0f)
        assertEquals(0f, buffer.upAt(1), 0f)
        assertEquals(42f, buffer.downAt(2), 0f)
        assertEquals(0.5f, buffer.upAt(2), 0f)
    }

    @Test
    fun `l echelle monte immediatement avec une marge de 12 pour cent`() {
        val buffer = GraphBuffer(capacity = 4)
        buffer.add(1000.0, 2000.0)
        // max = max(1 ; 1000 ; 2000) = 2000 → 2000 × 1,12 = 2240.
        assertEquals(2240f, buffer.scaleMax, 0.01f)
    }

    @Test
    fun `l echelle redescend progressivement de 8 pour cent par echantillon`() {
        val buffer = GraphBuffer(capacity = 2)
        buffer.add(1000.0, 0.0) // 1000 × 1,12 = 1120
        assertEquals(1120f, buffer.scaleMax, 0.01f)
        buffer.add(1.0, 0.0) // le pic est encore dans la fenêtre : l'échelle ne bouge pas
        assertEquals(1120f, buffer.scaleMax, 0.01f)
        buffer.add(1.0, 0.0) // le pic sort : cible 1,12 mais freinée à 1120 × 0,92 = 1030,4
        assertEquals(1030.4f, buffer.scaleMax, 0.05f)
        buffer.add(1.0, 0.0) // 1030,4 × 0,92 = 948,0 (toujours au-dessus de la cible)
        assertEquals(948.0f, buffer.scaleMax, 0.1f)

        // Un nouveau pic plus haut fait remonter immédiatement l'échelle.
        buffer.add(5000.0, 0.0)
        assertEquals(5600f, buffer.scaleMax, 0.05f)
    }

    @Test
    fun `clear efface l historique et l echelle`() {
        val buffer = GraphBuffer(capacity = 3)
        buffer.add(1000.0, 500.0)
        buffer.add(2000.0, 1000.0)
        buffer.clear()

        assertEquals(0, buffer.size)
        assertEquals(1f, buffer.scaleMax, 0f)

        buffer.add(10.0, 20.0)
        assertEquals(1, buffer.size)
        assertEquals(10f, buffer.downAt(0), 0f)
        assertEquals(20f, buffer.upAt(0), 0f)
    }

    @Test
    fun `un index hors du tampon est refuse et une capacite trop petite aussi`() {
        assertThrows(IllegalArgumentException::class.java) { GraphBuffer(capacity = 1) }
        val buffer = GraphBuffer(capacity = 3)
        assertThrows(IllegalArgumentException::class.java) { buffer.downAt(0) }
        buffer.add(1.0, 1.0)
        assertThrows(IllegalArgumentException::class.java) { buffer.upAt(1) }
    }
}
