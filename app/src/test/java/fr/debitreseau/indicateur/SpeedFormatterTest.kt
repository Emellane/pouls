package fr.debitreseau.indicateur

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class SpeedFormatterTest {

    private val nbsp = '\u00A0'

    private fun bytes(v: Double): String = SpeedFormatter.format(v, useBits = false, locale = Locale.FRENCH)
    private fun bitsFromBytes(v: Double): String = SpeedFormatter.format(v, useBits = true, locale = Locale.FRENCH)

    @Test
    fun `zero et valeurs negatives affichent zero o par seconde`() {
        assertEquals("0${nbsp}o/s", bytes(0.0))
        assertEquals("0${nbsp}o/s", bytes(-42.0))
        assertEquals("0${nbsp}o/s", bytes(Double.NaN))
        assertEquals("0${nbsp}o/s", bytes(Double.POSITIVE_INFINITY))
    }

    @Test
    fun `en dessous de 1 Ko par seconde la valeur est un entier en o par seconde`() {
        assertEquals("512${nbsp}o/s", bytes(512.4))
        assertEquals("1${nbsp}o/s", bytes(0.6))
    }

    @Test
    fun `arrondi de 1023 virgule 6 o par seconde passe a 1 Ko par seconde`() {
        assertEquals("1000${nbsp}o/s", bytes(999.6))
        assertEquals("1,0${nbsp}Ko/s", bytes(1023.6))
    }

    @Test
    fun `unites en base 1024 avec virgule francaise`() {
        assertEquals("1,0${nbsp}Ko/s", bytes(1024.0))
        assertEquals("1,5${nbsp}Ko/s", bytes(1536.0))
        assertEquals("850${nbsp}Ko/s", bytes(850.0 * 1024))
        assertEquals("12,3${nbsp}Mo/s", bytes(12.34 * 1024 * 1024))
        assertEquals("150${nbsp}Mo/s", bytes(150.0 * 1024 * 1024))
        assertEquals("2,5${nbsp}Go/s", bytes(2.5 * 1024 * 1024 * 1024))
    }

    @Test
    fun `arrondi de 1023 virgule 7 Ko par seconde passe a 1 Mo par seconde`() {
        assertEquals("1,0${nbsp}Mo/s", bytes(1023.7 * 1024))
    }

    @Test
    fun `unites en base 1000 pour les bits`() {
        // 50 o/s = 400 bit/s
        assertEquals("400${nbsp}bit/s", bitsFromBytes(50.0))
        // 125 000 o/s = 1 000 000 bit/s = 1,0 Mb/s
        assertEquals("1,0${nbsp}Mb/s", bitsFromBytes(125_000.0))
        // 1 000 000 o/s = 8 000 000 bit/s = 8,0 Mb/s
        assertEquals("8,0${nbsp}Mb/s", bitsFromBytes(1_000_000.0))
        // 12,5 Mo/s = 104,8 Mb/s (arrondi a l'entier au-dela de 100)
        assertEquals("105${nbsp}Mb/s", bitsFromBytes(12.5 * 1024 * 1024))
        // 1 000 000 000 bit/s = 1,0 Gb/s
        assertEquals("1,0${nbsp}Gb/s", bitsFromBytes(125_000_000.0))
    }

    @Test
    fun `arrondi de 999 virgule 6 Mb par seconde passe a 1 Gb par seconde`() {
        // 999,6 Mb/s = 124 950 000 o/s
        assertEquals("1,0${nbsp}Gb/s", bitsFromBytes(124_950_000.0))
    }

    @Test
    fun `bits non finis ou negatifs affichent zero bit par seconde`() {
        assertEquals("0${nbsp}bit/s", bitsFromBytes(-1.0))
        assertEquals("0${nbsp}bit/s", bitsFromBytes(Double.NaN))
        assertEquals("0${nbsp}bit/s", bitsFromBytes(Double.NEGATIVE_INFINITY))
    }

    @Test
    fun `les unites s arretent a To et Tb par seconde`() {
        // 2 To/s en octets (base 1024) : l'unité maximale reste To/s.
        assertEquals("2048${nbsp}To/s", bytes(2.0 * 1024 * 1024 * 1024 * 1024 * 1024))
        // 250 000 000 000 000 o/s = 2 000 Tb/s (base 1000).
        assertEquals("2000${nbsp}Tb/s", bitsFromBytes(250_000_000_000_000.0))
    }
}
