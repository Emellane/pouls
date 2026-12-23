package fr.debitreseau.indicateur

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Persistance réelle (SharedPreferences sous Robolectric) : valeurs par défaut, clés
 * historiques conservées et assainissement de la fréquence.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AppPrefsRobolectricTest {

    private val context: Context = RuntimeEnvironment.getApplication()
    private val raw by lazy {
        context.getSharedPreferences("debit_reseau_prefs", Context.MODE_PRIVATE)
    }

    @Test
    fun `les valeurs par defaut sont sures`() {
        val prefs = AppPrefs(context)
        assertFalse(prefs.indicatorRequested)
        assertEquals(AppPrefs.INTERVAL_1S, prefs.intervalMs)
        assertFalse(prefs.useBits)
        assertTrue(prefs.autostart)
        assertFalse(prefs.overlayEnabled)
        assertEquals(-1, prefs.overlayX)
        assertEquals(-1, prefs.overlayY)
    }

    @Test
    fun `indicatorRequested reste stocke sous la cle historique enabled`() {
        val prefs = AppPrefs(context)

        prefs.indicatorRequested = true
        assertTrue(raw.getBoolean("enabled", false))
        assertTrue(prefs.indicatorRequested)

        prefs.indicatorRequested = false
        assertFalse(raw.getBoolean("enabled", true))
        assertFalse(prefs.indicatorRequested)
    }

    @Test
    fun `toutes les cles historiques sont conservees`() {
        val prefs = AppPrefs(context)
        prefs.intervalMs = AppPrefs.INTERVAL_5S
        prefs.useBits = true
        prefs.autostart = false
        prefs.overlayEnabled = true
        prefs.overlayX = 120
        prefs.overlayY = 340

        assertEquals(AppPrefs.INTERVAL_5S, raw.getLong("interval_ms", -1))
        assertTrue(raw.getBoolean("use_bits", false))
        assertFalse(raw.getBoolean("autostart", true))
        assertTrue(raw.getBoolean("overlay_enabled", false))
        assertEquals(120, raw.getInt("overlay_x", -1))
        assertEquals(340, raw.getInt("overlay_y", -1))

        // Relecture par une nouvelle instance : tout est bien persisté.
        val reread = AppPrefs(context)
        assertEquals(AppPrefs.INTERVAL_5S, reread.intervalMs)
        assertTrue(reread.useBits)
        assertFalse(reread.autostart)
        assertTrue(reread.overlayEnabled)
        assertEquals(120, reread.overlayX)
        assertEquals(340, reread.overlayY)
    }

    @Test
    fun `une frequence invalide est nettoyee a la lecture et a l ecriture`() {
        raw.edit().putLong("interval_ms", 1_500L).commit()
        val prefs = AppPrefs(context)
        assertEquals(AppPrefs.DEFAULT_INTERVAL, prefs.intervalMs)

        prefs.intervalMs = 3_000L
        assertEquals(AppPrefs.DEFAULT_INTERVAL, prefs.intervalMs)
        assertEquals(AppPrefs.DEFAULT_INTERVAL, raw.getLong("interval_ms", -1))

        prefs.intervalMs = AppPrefs.INTERVAL_2S
        assertEquals(AppPrefs.INTERVAL_2S, prefs.intervalMs)
        assertEquals(AppPrefs.INTERVAL_2S, raw.getLong("interval_ms", -1))
    }
}
