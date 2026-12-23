package fr.debitreseau.indicateur

import org.junit.Assert.assertEquals
import org.junit.Test

class SpeedCalculatorTest {

    private val delta = 1e-6

    @Test
    fun `le premier echantillon sert de ligne de base et donne zero`() {
        val c = SpeedCalculator()
        c.sample(rxBytes = 10_000, txBytes = 2_000, nowMs = 1_000)
        assertEquals(0.0, c.downBytesPerSecond, delta)
        assertEquals(0.0, c.upBytesPerSecond, delta)
    }

    @Test
    fun `le premier intervalle donne le debit instantane sans lissage`() {
        val c = SpeedCalculator()
        c.sample(10_000, 2_000, 1_000)
        c.sample(11_000, 2_500, 2_000)
        assertEquals(1_000.0, c.downBytesPerSecond, delta)
        assertEquals(500.0, c.upBytesPerSecond, delta)
    }

    @Test
    fun `les intervalles suivants sont lisses par EMA`() {
        val c = SpeedCalculator(smoothing = 0.5)
        c.sample(0, 0, 0)
        c.sample(1_000, 200, 1_000) // instantane : 1 000 o/s descendant, 200 o/s montant
        c.sample(4_000, 1_200, 2_000) // instantane : 3 000 et 1 000
        assertEquals(2_000.0, c.downBytesPerSecond, delta)
        assertEquals(600.0, c.upBytesPerSecond, delta)
        c.sample(4_000, 1_200, 3_000) // instantane : 0 et 0
        assertEquals(1_000.0, c.downBytesPerSecond, delta)
        assertEquals(300.0, c.upBytesPerSecond, delta)
    }

    @Test
    fun `le debit tient compte de l intervalle reel entre deux mesures`() {
        val c = SpeedCalculator()
        c.sample(0, 0, 0)
        // 3 000 octets en 2 s = 1 500 o/s
        c.sample(3_000, 0, 2_000)
        assertEquals(1_500.0, c.downBytesPerSecond, delta)
    }

    @Test
    fun `un compteur qui recule ne produit pas de debit negatif`() {
        val c = SpeedCalculator(smoothing = 0.5)
        c.sample(10_000, 5_000, 0)
        c.sample(11_000, 5_500, 1_000) // 1 000 o/s et 500 o/s
        c.sample(500, 100, 2_000) // compteurs réinitialisés → instantané 0
        assertEquals(500.0, c.downBytesPerSecond, delta)
        assertEquals(250.0, c.upBytesPerSecond, delta)
        c.sample(1_500, 100, 3_000) // reprise : 1 000 o/s descendant, 0 montant
        assertEquals(750.0, c.downBytesPerSecond, delta)
        assertEquals(125.0, c.upBytesPerSecond, delta)
    }

    @Test
    fun `un compteur non pris en charge est traite comme zero`() {
        val c = SpeedCalculator()
        c.sample(-1, -1, 0)
        c.sample(-1, -1, 1_000)
        assertEquals(0.0, c.downBytesPerSecond, delta)
        assertEquals(0.0, c.upBytesPerSecond, delta)
    }

    @Test
    fun `un echantillon avec un temps identique ou anterieur est ignore`() {
        val c = SpeedCalculator()
        c.sample(1_000, 1_000, 5_000)
        c.sample(9_000, 9_000, 5_000) // même instant : ignoré
        assertEquals(0.0, c.downBytesPerSecond, delta)
        c.sample(2_000, 2_000, 6_000)
        assertEquals(1_000.0, c.downBytesPerSecond, delta)
    }

    @Test
    fun `apres un long trou le lissage repart de l instantane`() {
        val c = SpeedCalculator(smoothing = 0.5)
        c.sample(0, 19_000, 0)
        c.sample(1_000, 20_000, 1_000) // 1 000 o/s descendant, 1 000 o/s montant
        // 20 s plus tard : 100 000 octets reçus → 5 000 o/s ; pas de lissage.
        c.sample(101_000, 20_000, 21_000)
        assertEquals(5_000.0, c.downBytesPerSecond, delta)
        assertEquals(0.0, c.upBytesPerSecond, delta)
    }

    @Test
    fun `reset oublie la ligne de base et les debits`() {
        val c = SpeedCalculator()
        c.sample(0, 0, 0)
        c.sample(2_000, 1_000, 1_000)
        assertEquals(2_000.0, c.downBytesPerSecond, delta)
        c.reset()
        assertEquals(0.0, c.downBytesPerSecond, delta)
        assertEquals(0.0, c.upBytesPerSecond, delta)
        // Le prochain échantillon est une ligne de base : pas de faux pic.
        c.sample(50_000, 9_000, 2_000)
        assertEquals(0.0, c.downBytesPerSecond, delta)
        assertEquals(0.0, c.upBytesPerSecond, delta)
        c.sample(51_000, 9_000, 3_000)
        assertEquals(1_000.0, c.downBytesPerSecond, delta)
        assertEquals(0.0, c.upBytesPerSecond, delta)
    }

    @Test
    fun `un trou de 10 secondes pile reste lisse`() {
        val c = SpeedCalculator(smoothing = 0.5)
        c.sample(0, 0, 0)
        c.sample(1_000, 0, 1_000) // 1 000 o/s instantané
        c.sample(2_000, 0, 11_000) // 1 000 o en 10 s = 100 o/s → EMA : 550 o/s
        assertEquals(550.0, c.downBytesPerSecond, delta)
    }

    @Test
    fun `apres une remise a zero le compteur repart de zero sans faux pic`() {
        val c = SpeedCalculator(smoothing = 0.5)
        c.sample(10_000, 5_000, 0)
        c.sample(11_000, 5_500, 1_000) // 1 000 o/s et 500 o/s
        c.sample(0, 0, 2_000) // compteurs remis à zéro : deltas nuls → EMA 500 et 250
        assertEquals(500.0, c.downBytesPerSecond, delta)
        assertEquals(250.0, c.upBytesPerSecond, delta)
        // Reprise depuis zéro : 1 000 o et 100 o en 1 s → instantanés 1 000 et 100, EMA 750 et 175.
        c.sample(1_000, 100, 3_000)
        assertEquals(750.0, c.downBytesPerSecond, delta)
        assertEquals(175.0, c.upBytesPerSecond, delta)
    }

    @Test
    fun `un premier compteur negatif sert de ligne de base zero`() {
        val c = SpeedCalculator()
        c.sample(-1, -1, 0)
        c.sample(2_000, 1_000, 1_000)
        assertEquals(2_000.0, c.downBytesPerSecond, delta)
        assertEquals(1_000.0, c.upBytesPerSecond, delta)
    }
}
