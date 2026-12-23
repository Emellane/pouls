package fr.debitreseau.indicateur

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Validation pure de la machine à états d'activation de la pastille. */
class OverlayEnableFlowTest {

    @Test
    fun `au repos aucune reponse n est interpretee comme une activation de pastille`() {
        val flow = OverlayEnableFlow()
        assertEquals(OverlayEnableState.IDLE, flow.state)
        assertFalse(flow.onOverlayPermissionResult(granted = true))
        assertFalse(flow.onNotificationPermissionResult())
    }

    @Test
    fun `retour de l ecran de superposition accorde poursuit l activation`() {
        val flow = OverlayEnableFlow()
        flow.awaitOverlayPermission()
        assertEquals(OverlayEnableState.AWAITING_OVERLAY_PERMISSION, flow.state)

        assertTrue(flow.onOverlayPermissionResult(granted = true))
        assertEquals(OverlayEnableState.IDLE, flow.state)
        // La réponse n'est consommée qu'une seule fois.
        assertFalse(flow.onOverlayPermissionResult(granted = true))
    }

    @Test
    fun `retour de l ecran de superposition refuse annule l activation`() {
        val flow = OverlayEnableFlow()
        flow.awaitOverlayPermission()

        assertFalse(flow.onOverlayPermissionResult(granted = false))
        assertEquals(OverlayEnableState.IDLE, flow.state)
    }

    @Test
    fun `la reponse a la permission de notification identifie le flux pastille`() {
        val flow = OverlayEnableFlow()
        flow.awaitNotificationPermission()
        assertEquals(OverlayEnableState.AWAITING_NOTIFICATION_PERMISSION, flow.state)

        assertTrue(flow.onNotificationPermissionResult())
        assertEquals(OverlayEnableState.IDLE, flow.state)
        // Sans nouvelle demande, une réponse ultérieure ne concerne plus la pastille.
        assertFalse(flow.onNotificationPermissionResult())
    }

    @Test
    fun `le flux se reinitialise apres abandon`() {
        val flow = OverlayEnableFlow()
        flow.awaitNotificationPermission()
        flow.cancel()

        assertEquals(OverlayEnableState.IDLE, flow.state)
        assertFalse(flow.onOverlayPermissionResult(granted = true))
        assertFalse(flow.onNotificationPermissionResult())
    }
}
