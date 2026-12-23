package fr.debitreseau.indicateur

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Garde de non-régression sur les propriétés de sécurité statiques de l'écran et du manifeste
 * (anti-tapjacking, absence de permission réseau, sauvegarde désactivée, composants non exportés).
 */
class SecurityHygieneTest {

    private fun projectFile(relative: String): File {
        val candidates = listOf(File(relative), File("app/$relative"), File("../app/$relative"))
        return candidates.firstOrNull { it.isFile } ?: error("Fichier introuvable : $relative")
    }

    private val mainLayout by lazy { projectFile("src/main/res/layout/activity_main.xml").readText() }
    private val manifest by lazy { projectFile("src/main/AndroidManifest.xml").readText() }

    @Test
    fun `les 12 controles interactifs de l ecran restent proteges contre le tapjacking`() {
        val count = Regex("android:filterTouchesWhenObscured=\"true\"").findAll(mainLayout).count()
        assertEquals(12, count)
    }

    @Test
    fun `le manifeste reste sans permission reseau ni sauvegarde`() {
        assertFalse(manifest.contains("android.permission.INTERNET"))
        assertFalse(manifest.contains("android.permission.ACCESS_NETWORK_STATE"))
        assertTrue(manifest.contains("android:allowBackup=\"false\""))
        assertTrue(manifest.contains("android:fullBackupContent=\"false\""))
    }

    @Test
    fun `service et recepteur restent non exportes avec le type special use`() {
        assertEquals(2, Regex("android:exported=\"false\"").findAll(manifest).count())
        assertTrue(manifest.contains("android:foregroundServiceType=\"specialUse\""))
        assertTrue(manifest.contains("android:exported=\"true\""))
    }
}
