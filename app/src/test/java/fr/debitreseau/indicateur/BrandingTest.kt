package fr.debitreseau.indicateur

import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/**
 * Garde de non-régression sur la marque : libellés affichés, pied de page versionné
 * et titre de la fenêtre flottante issus des ressources plutôt que codés en dur.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BrandingTest {

    private val context: Application = RuntimeEnvironment.getApplication()

    private fun projectFile(relative: String): File {
        val candidates = listOf(File(relative), File("app/$relative"), File("../app/$relative"))
        return candidates.firstOrNull { it.isFile } ?: error("Fichier introuvable : $relative")
    }

    @Test
    fun `la marque et le pied de page restent coherents avec la version`() {
        assertEquals("Pouls", context.getString(R.string.app_name))
        assertEquals("Pouls", context.getString(R.string.notif_title))
        assertEquals("Le pouls de votre réseau", context.getString(R.string.subtitle))

        val footerTemplate = context.getString(R.string.footer)
        assertTrue(footerTemplate.contains("%1\$s"))
        assertFalse(footerTemplate.contains("1.9.0"))

        val gradle = projectFile("build.gradle.kts").readText()
        val versionName = Regex("""versionName\s*=\s*"([^"]+)"""").find(gradle)?.groupValues?.get(1)
            ?: error("versionName introuvable dans app/build.gradle.kts")
        assertEquals(
            "Sans publicité · Sans accès Internet · Version $versionName",
            context.getString(R.string.footer, versionName),
        )

        val manifest = projectFile("src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("android:label=\"@string/app_name\""))

        val speedService = projectFile("src/main/java/fr/debitreseau/indicateur/SpeedService.kt").readText()
        assertTrue(speedService.contains("title = getString(R.string.app_name)"))
        assertFalse(speedService.contains("title = \"Pouls\""))
    }
}
