plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("io.gitlab.arturbosch.detekt")
    id("org.jlleitschuh.gradle.ktlint")
}

android {
    namespace = "fr.korbier.autowebradio"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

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
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation("androidx.media3:media3-exoplayer:1.11.1")
    implementation("androidx.media3:media3-session:1.11.1")
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.core:core-splashscreen:1.2.0")
    implementation("io.coil-kt.coil3:coil-compose:3.7.0")
    implementation("io.coil-kt.coil3:coil-network-okhttp:3.7.0")
    implementation("com.google.guava:guava:33.8.0-android")

    testImplementation("junit:junit:4.13.2")
    // org.json de l'API Android n'est qu'une coquille vide dans les tests JVM : on la remplace par la vraie.
    testImplementation("org.json:json:20261213")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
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
