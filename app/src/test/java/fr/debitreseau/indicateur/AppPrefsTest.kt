package fr.debitreseau.indicateur

import org.junit.Assert.assertEquals
import org.junit.Test

/** Validation pure des fréquences autorisées (sans dépendance Android). */
class AppPrefsTest {

    @Test
    fun `les seules frequences acceptees sont 1 2 et 5 secondes`() {
        assertEquals(1_000L, AppPrefs.INTERVAL_1S)
        assertEquals(2_000L, AppPrefs.INTERVAL_2S)
        assertEquals(5_000L, AppPrefs.INTERVAL_5S)
        assertEquals(setOf(1_000L, 2_000L, 5_000L), AppPrefs.ALLOWED_INTERVALS)
    }

    @Test
    fun `une frequence prise en charge est conservee telle quelle`() {
        assertEquals(1_000L, AppPrefs.sanitizeIntervalMs(1_000L))
        assertEquals(2_000L, AppPrefs.sanitizeIntervalMs(2_000L))
        assertEquals(5_000L, AppPrefs.sanitizeIntervalMs(5_000L))
    }

    @Test
    fun `une frequence absente ou invalide retombe sur la valeur par defaut`() {
        assertEquals(AppPrefs.DEFAULT_INTERVAL, AppPrefs.sanitizeIntervalMs(0L))
        assertEquals(AppPrefs.DEFAULT_INTERVAL, AppPrefs.sanitizeIntervalMs(-1_000L))
        assertEquals(AppPrefs.DEFAULT_INTERVAL, AppPrefs.sanitizeIntervalMs(1_500L))
        assertEquals(AppPrefs.DEFAULT_INTERVAL, AppPrefs.sanitizeIntervalMs(Long.MAX_VALUE))
    }
}
