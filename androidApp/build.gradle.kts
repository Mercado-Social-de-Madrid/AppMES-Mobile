import java.io.StringReader
import java.net.URI
import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.googleServices)      // google-services.json: git-ignored, per instance; debug builds use src/debug/ (README, U17)
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}
dependencies {
    implementation(project(":shared"))

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)              // MainActivity: per-app language below Android 13
    implementation(project.dependencies.platform(libs.koin.bom))
    implementation(libs.koin.android)
    implementation(libs.kermit)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)
}

// The App Link host (`/socia` member links) is the public site's host from instance.properties (doc 05); an empty
// value here only happens when the file is missing, and then :shared:generateInstanceConfig fails with the reason.
val publicHost: String = providers.fileContents(rootProject.layout.projectDirectory.file("instance.properties")).asText
    .map { text ->
        val publicUrl = Properties().apply { load(StringReader(text)) }.getProperty("publicUrl")?.trim().orEmpty()
        runCatching { URI(publicUrl).host }.getOrNull().orEmpty()
    }
    .getOrElse("")

android {
    namespace = "net.mercadosocial.moneda"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "net.mercadosocial.moneda"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 3000
        versionName = "3.0"
        manifestPlaceholders["publicHost"] = publicHost
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        // Debug builds are a separate app on the dev Firebase project (androidApp/src/debug/google-services.json,
        // README), so test pushes can never reach store installs. App Links do not verify for it.
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
    androidResources {
        localeFilters += listOf("es", "eu")
    }
}