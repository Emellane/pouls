package fr.debitreseau.indicateur

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Comportement réel du récepteur de démarrage sous Robolectric. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BootReceiverTest {

    private val context: Application = RuntimeEnvironment.getApplication()

    private fun allowNotifications() {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        shadowOf(context.getSystemService(NotificationManager::class.java)).setNotificationsEnabled(true)
    }

    private fun receive(action: String) {
        BootReceiver().onReceive(context, Intent(action))
    }

    private fun nextStartedService(): Intent? = shadowOf(context).nextStartedService

    @Test
    fun `au demarrage l indicateur demande avec relance auto demarre le service`() {
        allowNotifications()
        val prefs = AppPrefs(context)
        prefs.indicatorRequested = true
        prefs.autostart = true

        receive(Intent.ACTION_BOOT_COMPLETED)

        val started = nextStartedService()
        assertNotNull(started)
        assertEquals(SpeedService::class.java.name, started!!.component?.className)
        assertEquals(SpeedService.ACTION_START, started.action)
    }

    @Test
    fun `au demarrage la relance auto desactivee ne demarre rien`() {
        allowNotifications()
        val prefs = AppPrefs(context)
        prefs.indicatorRequested = true
        prefs.autostart = false

        receive(Intent.ACTION_BOOT_COMPLETED)

        assertNull(nextStartedService())
    }

    @Test
    fun `apres une mise a jour l indicateur demande repart meme sans relance auto`() {
        allowNotifications()
        val prefs = AppPrefs(context)
        prefs.indicatorRequested = true
        prefs.autostart = false

        receive(Intent.ACTION_MY_PACKAGE_REPLACED)

        val started = nextStartedService()
        assertNotNull(started)
        assertEquals(SpeedService.ACTION_START, started!!.action)
    }

    @Test
    fun `sans demande d indicateur ou sans permission de notification rien ne demarre`() {
        allowNotifications()
        receive(Intent.ACTION_MY_PACKAGE_REPLACED)
        assertNull(nextStartedService())

        val prefs = AppPrefs(context)
        prefs.indicatorRequested = true
        shadowOf(context).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        receive(Intent.ACTION_MY_PACKAGE_REPLACED)
        assertNull(nextStartedService())
    }

    @Test
    fun `une action etrangere est ignoree`() {
        allowNotifications()
        val prefs = AppPrefs(context)
        prefs.indicatorRequested = true
        prefs.autostart = true

        receive(Intent.ACTION_SCREEN_ON)

        assertNull(nextStartedService())
    }
}
