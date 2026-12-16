plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.devtools.ksp)
}

fun signingValue(name: String): String? =
    providers.gradleProperty(name).orElse(providers.environmentVariable(name)).orNull

val releaseSigningStoreFile = signingValue("CALENDARIO_SIGNING_STORE_FILE")
val releaseSigningStorePassword = signingValue("CALENDARIO_SIGNING_STORE_PASSWORD")
val releaseSigningKeyAlias = signingValue("CALENDARIO_SIGNING_KEY_ALIAS")
val releaseSigningKeyPassword = signingValue("CALENDARIO_SIGNING_KEY_PASSWORD")
val releaseSigningConfigured = listOf(
    releaseSigningStoreFile,
    releaseSigningStorePassword,
    releaseSigningKeyAlias,
    releaseSigningKeyPassword
).all { !it.isNullOrBlank() }

// Configuración de Kotlin
kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
    }
}

fun getGitCommitCount(): Int {
    return try {
        val process = ProcessBuilder("git", "rev-list", "--count", "HEAD").start()
        val countStr = process.inputStream.bufferedReader().readText().trim()
        countStr.toIntOrNull() ?: 100
    } catch (_: Exception) {
        100
    }
}

fun getGitCommitDate(): String {
    return try {
        val process = ProcessBuilder("git", "log", "-1", "--format=%cd", "--date=format:%Y-%m-%d").start()
        val dateStr = process.inputStream.bufferedReader().readText().trim()
        dateStr.ifEmpty { "2026-09-01" }
    } catch (_: Exception) {
        "2026-09-01"
    }
}

// Configuración de Android usando la API moderna recomendada (ApplicationExtension)
extensions.configure<com.android.build.api.dsl.ApplicationExtension> {
    namespace = "com.example.calendario"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.calendario"
        minSdk = 29
        targetSdk = 35
        versionCode = getGitCommitCount()
        versionName = "3.10.17"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "GIT_COMMIT_DATE", "\"${getGitCommitDate()}\"")

        ndk {
            abiFilters.addAll(setOf("arm64-v8a", "armeabi-v7a"))
        }
    }

    signingConfigs {
        if (releaseSigningConfigured) {
            create("releaseKey") {
                storeFile = file(requireNotNull(releaseSigningStoreFile))
                storePassword = providers.gradleProperty("CALENDARIO_SIGNING_STORE_PASSWORD").orElse(providers.environmentVariable("CALENDARIO_SIGNING_STORE_PASSWORD")).orNull ?: ""
                keyAlias = requireNotNull(releaseSigningKeyAlias)
                keyPassword = providers.gradleProperty("CALENDARIO_SIGNING_KEY_PASSWORD").orElse(providers.environmentVariable("CALENDARIO_SIGNING_KEY_PASSWORD")).orNull ?: ""
            }
        }
    }

    buildTypes {
        getByName("release") {
            if (releaseSigningConfigured) {
                signingConfig = signingConfigs.getByName("releaseKey")
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        getByName("debug") {
            // Debug builds use the standard debug signing key.
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1,DEPENDENCIES,INDEX.LIST}"
        }
    }

    @Suppress("UnstableApiUsage")
    androidResources {
        localeFilters.addAll(listOf("es", "gl", "eu", "ca", "en", "fr", "de", "it", "pt", "zh", "ru", "ja"))
    }
}

if (!releaseSigningConfigured) {
    tasks.configureEach {
        if (name == "preReleaseBuild") {
            doFirst {
                throw GradleException(
                    "Release signing is not configured. Set CALENDARIO_SIGNING_STORE_FILE, " +
                        "CALENDARIO_SIGNING_STORE_PASSWORD, CALENDARIO_SIGNING_KEY_ALIAS, and " +
                        "CALENDARIO_SIGNING_KEY_PASSWORD as Gradle properties or environment variables."
                )
            }
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)

    // ViewModel dependencies
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Actividad de configuración del widget
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.preference.ktx)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)

    implementation(libs.androidx.foundation)
    implementation(libs.androidx.activity.ktx)
    implementation(libs.google.gson)
    implementation(libs.androidx.work.runtime.ktx) 
    implementation(libs.androidx.material.icons.core)
    implementation(libs.androidx.material.icons.extended)

    // Google Drive & Auth
    implementation(libs.playServicesAuth)
    implementation(libs.googleApiClient)
    implementation(libs.googleDriveApi)
    implementation(libs.googleHttpClient)
    implementation(libs.kotlinx.coroutines.play.services)

    // Glance (Modern Widgets)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    implementation(libs.androidx.datastore.preferences)

    // Carga de imágenes (Avatar Google)
    implementation(libs.coil.compose)

    // Room (Base de Datos)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // ZXing (Generación de códigos QR y Aztec para pases y billetes)
    implementation(libs.zxing.core)

    // Google Play Services Code Scanner
    implementation(libs.play.services.code.scanner)
}

// Tarea para automatizar la generación del historial de commits
tasks.register("updateGitHistory") {
    group = "documentation"
    description = "Genera el archivo history.txt desde los commits de Git"
    
    doLast {
        val historyFile = file("src/main/assets/history.txt")
        val process = ProcessBuilder(
            "git", "log", "--pretty=format:%ad - %s", "--date=short"
        ).start()
        
        val output = process.inputStream.bufferedReader().readText()
        if (output.isNotEmpty()) {
            historyFile.writeText(output)
            println("Historial actualizado correctamente en assets/history.txt")
        }
    }
}

// Opcional: Hacer que se ejecute automáticamente antes de cada compilación
tasks.named("preBuild") {
    dependsOn("updateGitHistory")
}
