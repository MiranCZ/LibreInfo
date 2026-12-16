import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.variant.BuiltArtifactsLoader
import com.android.build.api.variant.FilterConfiguration
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.io.File
import java.security.MessageDigest
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.parcelize)
    alias(libs.plugins.kotlin.serizalization)
    alias(libs.plugins.secrets.gradle.plugin)
}

val appVersionCode = providers.gradleProperty("APP_VERSION_CODE")
val appVersionName = providers.gradleProperty("APP_VERSION_NAME")

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}

android {
    namespace = "io.github.mirancz.libreinfo"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.mirancz.libreinfo"
        minSdk = 26
        targetSdk = 36
        versionCode = appVersionCode.get().toInt()
        versionName = appVersionName.get()

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Three editions selected at build time:
    //  - direct: distributed outside a store (e.g. GitHub) — in-app auto-updater ON, bundles
    //            Google Play Services (src/direct provides the GMS-backed location provider).
    //  - foss:   GMS-free edition (e.g. for F-Droid) — updater OFF (src/foss/AndroidManifest.xml
    //            strips REQUEST_INSTALL_PACKAGES + the install receiver) and no play-services
    //            dependency; src/foss provides the AOSP-only location provider.
    //  - play:   store edition — updater OFF because stores ship their own update channel and
    //            forbid self-installing APKs, but Google Play Services ON; reuses src/direct's
    //            location provider and strips the install permission like foss does.
    flavorDimensions += "distribution"

    productFlavors {
        create("direct") {
            dimension = "distribution"
            buildConfigField("boolean", "AUTO_UPDATE_ENABLED", "true")
        }
        create("foss") {
            dimension = "distribution"
            buildConfigField("boolean", "AUTO_UPDATE_ENABLED", "false")
        }
        create("play") {
            dimension = "distribution"
            buildConfigField("boolean", "AUTO_UPDATE_ENABLED", "false")
        }
    }

    sourceSets {
        // the GMS-backed location provider is identical to direct's, so share it instead of copying.
        // Registered twice because the dir holds both Java and Kotlin sources and each compilation
        // only sees its own source set.
        getByName("play") {
            java.srcDir("src/direct/java")
            kotlin.srcDir("src/direct/java")
        }
    }

    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a")
            isUniversalApk = true
        }
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    signingConfigs {
        create("release") {
            if (keystorePropertiesFile.exists()) {
                storeFile = file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        create("staging") {
            initWith(getByName("release"))
            applicationIdSuffix = ".debug"
            signingConfig = signingConfigs.getByName("debug")
        }

        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = if (keystorePropertiesFile.exists())
                signingConfigs.getByName("release") else null
        }
    }

    sourceSets {
        // dev-only activities (dev settings, perf tests) should be reachable in staging too.
        // Must come after buildTypes, since the staging source set is created with its build type.
        getByName("staging") {
            manifest.srcFile("src/debug/AndroidManifest.xml")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

/**
 * Computes the lowercase hex SHA-256 of [file]
 */
fun sha256Hex(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
        val buffer = ByteArray(8 * 1024)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            digest.update(buffer, 0, read)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}

// AGP 9 removed the legacy `applicationVariants`/`outputFileName` rename API. The
// supported approach is to listen to the APK artifact and copy each output to a
// cleanly named file. Copies land in build/outputs/apk-renamed/<variant>/.
androidComponents {
    onVariants(selector().withBuildType("release")) { variant ->
        val copyTask = tasks.register<CopyRenamedApks>(
            "copyRenamedApksFor${variant.name.replaceFirstChar { it.uppercase() }}"
        ) {
            output.set(layout.buildDirectory.dir("outputs/apk-renamed/${variant.name}"))
            builtArtifactsLoader.set(variant.artifacts.getBuiltArtifactsLoader())
        }
        variant.artifacts.use(copyTask).wiredWith { it.input }.toListenTo(SingleArtifact.APK)

        val versionJsonTask = tasks.register(
            "generateVersionJsonFor${variant.name.replaceFirstChar { it.uppercase() }}"
        ) {
            val code = appVersionCode
            val name = appVersionName
            val outFile = layout.buildDirectory
                .file("outputs/apk-renamed/${variant.name}/version.json")

            val abiCfg = android.splits.abi
            val abis = buildList {
                addAll(android.splits.abiFilters)
                if (abiCfg.isUniversalApk) add("universal")
                if (isEmpty()) add("universal")
            }

            doLast {
                val v = name.get()
                val json = com.google.gson.JsonObject().apply {
                    addProperty("versionCode", code.get().toInt())
                    addProperty("versionName", v)

                    val apkDir = outFile.get().asFile.parentFile
                    val apksList = com.google.gson.JsonObject().apply {
                        abis.forEach { abi ->
                            val fileName = "LibreInfo-v$v-$abi.apk"
                            val apkFile = File(apkDir, fileName)
                            if (!apkFile.exists()) {
                                throw RuntimeException("Cannot hash $fileName - not found in $apkDir")
                            }
                            val entry = com.google.gson.JsonObject().apply {
                                addProperty("name", fileName)
                                addProperty("hash", sha256Hex(apkFile))
                            }
                            add(abi, entry)
                        }
                    }

                    add("apks", apksList)
                }
                outFile.get().asFile.apply {
                    parentFile.mkdirs()
                    writeText(json.toString())
                }
                println("Wrote ${outFile.get().asFile}")
            }
        }

        copyTask.configure { finalizedBy(versionJsonTask) }
    }
}

secrets {
    // This checked-in file provides fallback values so builds (e.g. CI) don't
    // fail when a secret is missing locally.
    defaultPropertiesFileName = "secrets.defaults.properties"
}

dependencies {
    implementation(project(":model"))

    implementation("io.github.mirancz.libreinfo:shared:0.1")

    implementation(platform(libs.compose.bom))
    androidTestImplementation(platform(libs.compose.bom))

    implementation(libs.material3)
    implementation(libs.activity.compose)
    implementation(libs.material.icons.extended)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.paging.compose)
    implementation(libs.navigation3.runtime)
    implementation(libs.navigation3.ui)
    implementation(libs.lifecycle.viewmodel.navigation3)

    implementation(libs.work.runtime)

    implementation(libs.ui.tooling.preview)
    debugImplementation(libs.ui.tooling)

    // Google Play Services
    "directImplementation"(libs.play.services.location)
    "directImplementation"(libs.kotlinx.coroutines.play.services)
    "playImplementation"(libs.play.services.location)
    "playImplementation"(libs.kotlinx.coroutines.play.services)

    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.flexbox)
    implementation(libs.okhttp)
    implementation(libs.gson)
    implementation(libs.maplibre.sdk)
    implementation(libs.maplibre.annotation)
    implementation(libs.maplibre.compose)
    implementation(libs.xz)
    implementation(libs.compose.shimmer)
    implementation(libs.core.ktx)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.reorderable)

    testImplementation(libs.junit)

    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}

/**
 * Copies each built APK to a cleanly named file - `LibreInfo-v<version>-<abi>.apk`.
 * The ABI is read from the APK's split metadata (the universal APK has no ABI filter).
 */
abstract class CopyRenamedApks : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val input: DirectoryProperty

    @get:OutputDirectory
    abstract val output: DirectoryProperty

    @get:Internal
    abstract val builtArtifactsLoader: Property<BuiltArtifactsLoader>

    @TaskAction
    fun taskAction() {
        val outDir = output.get()

        val builtArtifacts = builtArtifactsLoader.get().load(input.get())
            ?: throw RuntimeException("Cannot load APKs")

        builtArtifacts.elements.forEach { artifact ->
            val abi = artifact.filters
                .firstOrNull { it.filterType == FilterConfiguration.FilterType.ABI }
                ?.identifier ?: "universal"
            val version = artifact.versionName?.takeIf { it.isNotBlank() }
                ?: builtArtifacts.variantName
            val name = "LibreInfo-v$version-$abi.apk"
            File(artifact.outputFile).copyTo(outDir.file(name).asFile, overwrite = true)
        }
    }
}