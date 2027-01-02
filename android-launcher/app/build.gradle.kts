plugins {
    id("com.android.application")
}

android {
    namespace = "org.luminara.launcher"
    // SDK 35 (AGP 8.7.3 / Gradle 8.9 de la CI) : toutes les API utilisees
    // (blur RenderEffect, BLUR_BEHIND, retour predictif, insets...) existent
    // sur Android 16 / Evolution X (API 36) — l'APK est optimise pour A16.
    compileSdk = 35

    defaultConfig {
        applicationId = "org.luminara.launcher"
        // 31 = premier niveau avec le flou d'arriere-plan natif (RenderEffect)
        minSdk = 31
        targetSdk = 35
        versionCode = 5
        versionName = "1.2.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// Les libelles sont en francais (accents) : forcer l'encodage de compilation.
tasks.withType<org.gradle.api.tasks.compile.JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

// Aucune dependance externe : vues Android natives uniquement.
// (evite AndroidX/Compose : build CI reproductible et leger)
dependencies {
}
