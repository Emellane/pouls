package fr.debitreseau.indicateur

import android.content.Intent
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Validation pure de la politique de relance après redémarrage ou mise à jour. */
class BootStartPolicyTest {

    @Test
    fun `au demarrage la relance exige indicateur demande et relance auto`() {
        assertTrue(
            BootStartPolicy.shouldStart(
                Intent.ACTION_BOOT_COMPLETED,
                indicatorRequested = true,
                autostart = true,
            ),
        )
        assertFalse(
            BootStartPolicy.shouldStart(
                Intent.ACTION_BOOT_COMPLETED,
                indicatorRequested = true,
                autostart = false,
            ),
        )
        assertFalse(
            BootStartPolicy.shouldStart(
                Intent.ACTION_BOOT_COMPLETED,
                indicatorRequested = false,
                autostart = true,
            ),
        )
    }

    @Test
    fun `apres une mise a jour l indicateur demande repart meme sans relance auto`() {
        assertTrue(
            BootStartPolicy.shouldStart(
                Intent.ACTION_MY_PACKAGE_REPLACED,
                indicatorRequested = true,
                autostart = false,
            ),
        )
        assertFalse(
            BootStartPolicy.shouldStart(
                Intent.ACTION_MY_PACKAGE_REPLACED,
                indicatorRequested = false,
                autostart = true,
            ),
        )
    }

    @Test
    fun `les autres actions ou une action absente ne declenchent rien`() {
        assertFalse(BootStartPolicy.shouldStart(null, indicatorRequested = true, autostart = true))
        assertFalse(BootStartPolicy.shouldStart(Intent.ACTION_SCREEN_ON, indicatorRequested = true, autostart = true))
        assertFalse(BootStartPolicy.shouldStart("action.inconnue", indicatorRequested = true, autostart = true))
    }
}
