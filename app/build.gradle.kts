plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("io.gitlab.arturbosch.detekt")
    id("org.jlleitschuh.gradle.ktlint")
}

android {
    namespace = "fr.korbier.autowebradio"
    compileSdk = 34

    defaultConfig {
        applicationId = "fr.korbier.autowebradio"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    lint {
        abortOnError = true
        checkDependencies = true
        // Affiche le rapport texte complet dans le log CI.
        textReport = true
        textOutput = file("stdout")
        // TODO(AA-05) : la commande vocale (MEDIA_PLAY_FROM_SEARCH) est prévue en V1
        // mais pas encore implémentée ; retirer cette exclusion à ce moment-là.
        disable += "MissingIntentFilterForMediaSearch"
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.media3:media3-exoplayer:1.4.1")
    implementation("androidx.media3:media3-session:1.4.1")
    implementation("com.google.guava:guava:33.4.8-android")

    testImplementation("junit:junit:4.13.2")
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    source.setFrom("src/main/kotlin", "src/test/kotlin")
}

ktlint {
    version.set("1.3.1")
    android.set(true)
}

// Verrouillage des dépendances d'exécution (celles embarquées dans l'APK) :
// `./gradlew :app:dependencies --write-locks` produit app/gradle.lockfile,
// analysé par Trivy en CI. Les outils de build (lint, AGP...) sont exclus.
configurations.matching {
    it.name == "debugRuntimeClasspath" || it.name == "releaseRuntimeClasspath"
}.configureEach {
    resolutionStrategy.activateDependencyLocking()
}
