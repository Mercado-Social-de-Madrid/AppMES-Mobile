import java.io.StringReader
import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room3)
}

/*
 * Instance configuration (doc 05): the git-ignored `instance.properties` at the repository root (template
 * `instance.properties.template`) holds this instance's URLs. They are generated into `InstanceConfig` for Kotlin,
 * and `androidApp` reads the same file for the App Link host, so a fork configures its servers in one place.
 * Messages name the key, never the value.
 */
val instancePropertiesFile = rootProject.layout.projectDirectory.file("instance.properties")
val instancePropertiesText = providers.fileContents(instancePropertiesFile).asText.orElse("")
val instanceConfigDir = layout.buildDirectory.dir("generated/instanceConfig/kotlin")
val generateInstanceConfig = tasks.register("generateInstanceConfig") {
    val text = instancePropertiesText
    val outputDir = instanceConfigDir
    inputs.property("instanceProperties", text)
    outputs.dir(outputDir)
    doLast {
        val raw = text.get()
        if (raw.isBlank()) {
            throw GradleException(
                "instance.properties is missing or empty at the repository root: copy instance.properties.template " +
                    "and fill in baseUrl, publicUrl and mapStyleUrl"
            )
        }
        val props = Properties().apply { load(StringReader(raw)) }
        fun value(key: String, httpsOnly: Boolean, rootOnly: Boolean = false): String {
            val v = props.getProperty(key)?.trim().orEmpty()
            val schemeOk = v.startsWith("https://") || (!httpsOnly && v.startsWith("http://"))
            val rootOk = !rootOnly || v.substringAfter("://").removeSuffix("/").none { it == '/' }
            if (!schemeOk || !v.endsWith("/") || v.substringAfter("://").length < 2 || !rootOk) {
                val what = if (httpsOnly) "an https" else "an http(s)"
                val root = if (rootOnly) " site root (no path)" else " URL"
                throw GradleException("instance.properties: $key must be $what$root ending with \"/\" (see instance.properties.template)")
            }
            return v
        }
        /** An https URL of a MapLibre style JSON (no trailing-"/" rule: it names a file). */
        fun styleUrl(key: String): String {
            val v = props.getProperty(key)?.trim().orEmpty()
            val host = v.removePrefix("https://").substringBefore('/')
            if (!v.startsWith("https://") || host.isEmpty() || v.any { it.isWhitespace() }) {
                throw GradleException("instance.properties: $key must be an https URL of a MapLibre style JSON (see instance.properties.template)")
            }
            return v
        }
        fun literal(v: String) = "\"" + v.replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$") + "\""
        val baseUrl = value("baseUrl", httpsOnly = false)
        val publicUrl = value("publicUrl", httpsOnly = true, rootOnly = true)    // member links are <site>/socia/…
        val mapStyleUrl = styleUrl("mapStyleUrl")                                 // the entities map's tiles (U5)
        val file = outputDir.get().file("net/mercadosocial/moneda/InstanceConfig.kt").asFile
        file.parentFile.mkdirs()
        file.writeText(
            """
            |// Generated from instance.properties by :shared:generateInstanceConfig. Do not edit; never commit.
            |package net.mercadosocial.moneda
            |
            |object InstanceConfig {
            |    /** The server the app talks to, ending with "/". The API lives under "api/v2/" and media under "media/". */
            |    const val BASE_URL = ${literal(baseUrl)}
            |    /** The instance's public website, ending with "/" (member card QR codes, App Links). */
            |    const val PUBLIC_URL = ${literal(publicUrl)}
            |    /** The MapLibre style (JSON) of the entities map: its vector tiles, fonts and attribution. */
            |    const val MAP_STYLE_URL = ${literal(mapStyleUrl)}
            |}
            |""".trimMargin()
        )
    }
}

kotlin {
    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")    // Room's expect object AppDatabaseConstructor
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "Shared"
            isStatic = true
            // KMPNotifier's API must be visible to Swift (KMPNotifier README; the AppDelegate forwards APNs, U17).
            export(libs.kmpnotifier.core)
            export(libs.kmpnotifier.local)
            export(libs.kmpnotifier.pushFirebase)
        }
    }

    android {
        namespace = "net.mercadosocial.moneda.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()

        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        androidResources {
            enable = true
        }
        withHostTest {
            isIncludeAndroidResources = true
        }
        withDeviceTestBuilder {
            sourceSetTreeName = "test"
        }.configure {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }

    sourceSets {
        all {
            languageSettings.optIn("kotlin.time.ExperimentalTime")
        }
        commonMain {
            kotlin.srcDir(generateInstanceConfig)              // InstanceConfig, generated from instance.properties
        }
        androidMain.dependencies {
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.compose.uiTooling)
            implementation(libs.androidx.appcompat)
            implementation(libs.androidx.browser)              // Custom Tabs (in-app browser)
            implementation(libs.androidx.activity.compose)
            implementation(libs.koin.android)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.play.appUpdate.ktx)            // Play in-app updates (U18)
            runtimeOnly(libs.maplibre.compose.runtimeOpenglAndroid)   // MapLibre Native's OpenGL ES renderer (U5)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.materialIconsCore)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.androidx.lifecycle.viewmodelNavigation3)
            implementation(libs.navigation3.ui)

            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)

            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.contentNegotiation)
            implementation(libs.ktor.client.logging)
            implementation(libs.ktor.serialization.kotlinxJson)

            implementation(libs.room3.runtime)
            implementation(libs.sqlite.bundled)

            implementation(libs.multiplatformSettings)
            implementation(libs.multiplatformSettings.coroutines)

            implementation(libs.kermit)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.serialization.json)

            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor3)
            implementation(libs.htmlconverter)
            implementation(libs.qrose)
            implementation(libs.easyqrscan)                    // camera QR scanner, only in shared/ui/QrScanner (inventory 7.5)
            implementation(libs.filekit.core)                  // profile image: camera and gallery pickers (U9)
            implementation(libs.filekit.dialogs)
            implementation(libs.filekit.dialogs.compose)
            implementation(libs.moko.permissions)              // the profile's camera permission (U9)
            implementation(libs.moko.permissions.compose)
            implementation(libs.moko.permissions.camera)
            implementation(libs.maplibre.compose)              // the entities map (U5, inventory 7.3)
            implementation(libs.moko.permissions.notifications)   // the notification permission (U17)
            api(libs.kmpnotifier.pushFirebase)                 // push notifications (U17); api: exported to iOS
            api(libs.kmpnotifier.core)
            api(libs.kmpnotifier.local)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.turbine)
            implementation(libs.ktor.client.mock)
            implementation(libs.multiplatformSettings.test)
        }
        getByName("androidHostTest").dependencies {
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.test)
            implementation(libs.konsist)
        }
        getByName("androidDeviceTest") {
            kotlin.srcDir("src/composeUiTest/kotlin")          // Compose UI tests: device and iOS, never the JVM host
            dependencies {
                implementation(libs.kotlin.test)
                implementation(libs.androidx.testRunner)
                implementation(libs.androidx.testExt.junit)
                implementation(libs.compose.uiTest)
                implementation(libs.compose.uiTestManifest)
                implementation(libs.room3.testing)                 // MigrationTestHelper
            }
        }
        iosTest {
            kotlin.srcDir("src/composeUiTest/kotlin")
            dependencies {
                implementation(libs.compose.uiTest)
            }
        }
    }
}

room3 {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)
    add("kspAndroid", libs.room3.compiler)
    add("kspIosArm64", libs.room3.compiler)
    add("kspIosSimulatorArm64", libs.room3.compiler)
}
