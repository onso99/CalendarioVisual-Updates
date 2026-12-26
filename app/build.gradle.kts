import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.devtools.ksp)
}

fun signingValue(name: String): String? =
    providers.gradleProperty(name).orElse(providers.environmentVariable(name)).orNull

val userHome: String = System.getProperty("user.home") ?: ""
val defaultReleaseSigningStoreFile: String =
    File(userHome, ".android/keystores/calendario-release-v2.p12").absolutePath
val releaseSigningStoreFile: String = signingValue("CALENDARIO_SIGNING_STORE_FILE")
    ?: defaultReleaseSigningStoreFile
val releaseSigningStorePassword: String? = signingValue("CALENDARIO_SIGNING_STORE_PASSWORD")
val releaseSigningKeyAlias: String = signingValue("CALENDARIO_SIGNING_KEY_ALIAS")
    ?: "calendario-release-v2"
val releaseSigningKeyPassword: String? = signingValue("CALENDARIO_SIGNING_KEY_PASSWORD")
    ?: releaseSigningStorePassword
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
        val process: Process = ProcessBuilder("git", "rev-list", "--count", "HEAD").start()
        val countStr: String = process.inputStream.bufferedReader().use { it.readText() }.trim()
        countStr.toIntOrNull() ?: 100
    } catch (_: Exception) {
        100
    }
}

fun getGitCommitDate(): String {
    return try {
        val process: Process = ProcessBuilder("git", "log", "-1", "--format=%cd", "--date=format:%Y-%m-%d").start()
        val dateStr: String = process.inputStream.bufferedReader().use { it.readText() }.trim()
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
        versionName = "3.10.46.3"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "GIT_COMMIT_DATE", "\"${getGitCommitDate()}\"")

        ndk {
            abiFilters.addAll(setOf("arm64-v8a", "armeabi-v7a"))
        }
    }

    signingConfigs {
        if (releaseSigningConfigured) {
            create("releaseKey") {
                storeFile = file(releaseSigningStoreFile)
                storePassword = requireNotNull(releaseSigningStorePassword)
                keyAlias = releaseSigningKeyAlias
                keyPassword = requireNotNull(releaseSigningKeyPassword)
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

fun resolveAndroidSdkDirectory(): File? {
    val localProperties: File = rootProject.file("local.properties")
    val localSdkPath: String? = if (localProperties.isFile) {
        localProperties.inputStream().use { stream ->
            val props = Properties()
            props.load(stream)
            val sdkDir: String? = props.getProperty("sdk.dir")
            sdkDir
        }
    } else {
        null
    }

    val androidSdkRoot: String? = System.getenv("ANDROID_SDK_ROOT")
    val androidHome: String? = System.getenv("ANDROID_HOME")

    val paths: List<String?> = listOf(
        androidSdkRoot,
        androidHome,
        localSdkPath
    )

    return paths
        .filterNotNull()
        .firstOrNull { it.isNotBlank() && file(it).isDirectory }
        ?.let(::file)
}

fun compareNumericVersionNames(left: String, right: String): Int {
    val leftParts: List<Int> = left.split('.').map { it.toInt() }
    val rightParts: List<Int> = right.split('.').map { it.toInt() }
    val partCount: Int = maxOf(leftParts.size, rightParts.size)

    for (index in 0 until partCount) {
        val comparison: Int = leftParts.getOrElse(index) { 0 }
            .compareTo(rightParts.getOrElse(index) { 0 })
        if (comparison != 0) return comparison
    }
    return 0
}

tasks.register("assembleLineagedRelease") {
    group = "other"
    description = "Builds a release APK, applies certificate lineage, and verifies its signature."
    dependsOn("assembleRelease")

    doLast {
        val signingStoreFile = file(releaseSigningStoreFile)
        if (!signingStoreFile.isFile) {
            throw GradleException("Release keystore not found: ${signingStoreFile.absolutePath}")
        }

        val lineageFile = rootProject.file("app/signing/certificate-lineage.bin")
        if (!lineageFile.isFile) {
            throw GradleException("Certificate lineage not found: ${lineageFile.absolutePath}")
        }

        val inputApk = layout.buildDirectory.file("outputs/apk/release/app-release.apk").get().asFile
        if (!inputApk.isFile) {
            throw GradleException("Release APK not found: ${inputApk.absolutePath}")
        }

        val androidSdkDirectory = resolveAndroidSdkDirectory()
            ?: throw GradleException("Android SDK not found. Set ANDROID_SDK_ROOT or sdk.dir in local.properties.")
        val buildToolsDir: File = androidSdkDirectory.resolve("build-tools")
        val buildToolsFiles: Array<File>? = buildToolsDir.listFiles()
        val buildToolsDirectory: File = buildToolsFiles
            ?.asSequence()
            ?.filter { it.isDirectory && it.name.matches(Regex("""\d+(\.\d+)*""")) }
            ?.maxWithOrNull { left, right ->
                compareNumericVersionNames(left.name, right.name)
            }
            ?: throw GradleException("No stable Android Build Tools installation was found.")

        val apksignerJar = buildToolsDirectory.resolve("lib/apksigner.jar")
        if (!apksignerJar.isFile) {
            throw GradleException("apksigner.jar not found: ${apksignerJar.absolutePath}")
        }

        val osName: String = System.getProperty("os.name") ?: ""
        val isWindows: Boolean = osName.startsWith("Windows", ignoreCase = true)
        val javaHome: String = System.getProperty("java.home") ?: ""
        val javaExecutable = File(
            javaHome,
            if (isWindows) "bin/java.exe" else "bin/java"
        )
        if (!javaExecutable.isFile) {
            throw GradleException("Java executable not found: ${javaExecutable.absolutePath}")
        }

        val outputApk = rootProject.file("app/release/app-release.apk")
        outputApk.parentFile.mkdirs()
        if (outputApk.exists() && !outputApk.delete()) {
            throw GradleException("Could not replace the previous lineaged APK.")
        }

        fun runApksigner(arguments: List<String>, includeSigningPasswords: Boolean) {
            val processBuilder = ProcessBuilder(
                listOf(javaExecutable.absolutePath, "-jar", apksignerJar.absolutePath) + arguments
            ).inheritIO()
            if (includeSigningPasswords) {
                processBuilder.environment()["CALENDARIO_SIGNING_STORE_PASSWORD"] =
                    requireNotNull(releaseSigningStorePassword)
                processBuilder.environment()["CALENDARIO_SIGNING_KEY_PASSWORD"] =
                    requireNotNull(releaseSigningKeyPassword)
            }

            val exitCode = processBuilder.start().waitFor()
            if (exitCode != 0) {
                throw GradleException("apksigner failed with exit code $exitCode.")
            }
        }

        runApksigner(
            listOf(
                "sign",
                "--ks", signingStoreFile.absolutePath,
                "--ks-pass", "env:CALENDARIO_SIGNING_STORE_PASSWORD",
                "--ks-key-alias", releaseSigningKeyAlias,
                "--key-pass", "env:CALENDARIO_SIGNING_KEY_PASSWORD",
                "--lineage", lineageFile.absolutePath,
                "--rotation-min-sdk-version", "28",
                "--v1-signing-enabled", "false",
                "--v2-signing-enabled", "false",
                "--v3-signing-enabled", "true",
                "--out", outputApk.absolutePath,
                inputApk.absolutePath
            ),
            includeSigningPasswords = true
        )
        runApksigner(
            listOf("verify", "--verbose", "--min-sdk-version", "29", outputApk.absolutePath),
            includeSigningPasswords = false
        )

        println("Lineage-signed APK ready to commit and publish: ${outputApk.absolutePath}")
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
            val dateRegex = Regex("^(\\d{4})-(\\d{2})-(\\d{2})\\s*-\\s*(.*)$")
            val formattedLines = output.lineSequence().mapNotNull { line ->
                val trimmed = line.trim()
                if (trimmed.isEmpty()) return@mapNotNull null
                val match = dateRegex.matchEntire(trimmed)
                if (match != null) {
                    val year = match.groupValues[1]
                    val month = match.groupValues[2]
                    val day = match.groupValues[3]
                    val rest = match.groupValues[4].trim()
                    val shortYear = if (year.length == 4) year.substring(2) else year
                    val formattedDate = "$day/$month/$shortYear"

                    if (rest.startsWith("v", ignoreCase = true)) {
                        val spaceIdx = rest.indexOf(' ')
                        if (spaceIdx != -1) {
                            val version = rest.substring(0, spaceIdx)
                            val desc = rest.substring(spaceIdx + 1).trim()
                            "$version - $formattedDate $desc"
                        } else {
                            "$rest - $formattedDate"
                        }
                    } else {
                        "$rest - $formattedDate"
                    }
                } else {
                    trimmed
                }
            }.joinToString("\n")

            historyFile.writeText(formattedLines + "\n")
            println("Historial actualizado correctamente en assets/history.txt con formato vX.X.XX - DD/MM/YY")
        }
    }
}

// Opcional: Hacer que se ejecute automáticamente antes de cada compilación
tasks.named("preBuild") {
    dependsOn("updateGitHistory")
}
