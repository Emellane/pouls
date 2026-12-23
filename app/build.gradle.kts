import java.io.FileInputStream
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Clé de signature release dédiée (hors clé de debug). Les secrets sont dans
// keystore.properties (non versionné) et le keystore dans keystore/release.jks.
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        FileInputStream(keystorePropertiesFile).use { load(it) }
    }
}

android {
    namespace = "fr.debitreseau.indicateur"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "fr.debitreseau.indicateur"
        minSdk = 26
        targetSdk = 36
        versionCode = 10
        versionName = "1.8.1"
    }

    signingConfigs {
        create("release") {
            if (keystorePropertiesFile.exists()) {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
            // Schémas de signature APK v2 (Android 7+) et v3 (Android 9+, preuve de possession
            // de clé / rotation) : durcissement de l'intégrité de la mise à jour.
            enableV2Signing = true
            enableV3Signing = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            // Signé avec la clé de release dédiée (et non plus la clé de debug).
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    testOptions {
        unitTests {
            // Nécessaire à Robolectric pour lire les ressources (couleurs, layouts, chaînes).
            isIncludeAndroidResources = true
        }
    }
}

// Message clair si l'on tente de construire une release sans les secrets de signature.
gradle.taskGraph.whenReady {
    val needsReleaseSigning = allTasks.any {
        it.project == project && (
            it.name.startsWith("assembleRelease") ||
                it.name.startsWith("bundleRelease") ||
                it.name.startsWith("packageRelease") ||
                it.name.startsWith("signRelease")
            )
    }
    if (needsReleaseSigning && !keystorePropertiesFile.exists()) {
        throw GradleException(
            "keystore.properties introuvable à la racine du projet : " +
                "voir la section « Signature release » du README.",
        )
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    // Dépendances limitées aux tests unitaires : absentes de l'APK livré.
    // Robolectric tire AndroidX Test (monitor) uniquement côté tests (d'où useAndroidX).
    testImplementation("org.robolectric:robolectric:4.15.1")
}
