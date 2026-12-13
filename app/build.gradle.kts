import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
}

val localProperties = Properties().apply {
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.isFile) {
        localPropertiesFile.inputStream().use(::load)
    }
}

val mapTilerApiKey = providers.gradleProperty("MAPTILER_API_KEY")
    .orNull
    ?.takeIf { it.isNotBlank() }
    ?: localProperties.getProperty("MAPTILER_API_KEY", "")
val escapedMapTilerApiKey = mapTilerApiKey
    .replace("\\", "\\\\")
    .replace("\"", "\\\"")

// Release signing. Values come from keystore.properties (untracked, local) or the
// matching env vars. When absent, release builds are simply left unsigned so that
// CI and fresh clones still build without the keystore.
val keystoreProperties = Properties().apply {
    val keystoreFile = rootProject.file("keystore.properties")
    if (keystoreFile.isFile) {
        keystoreFile.inputStream().use(::load)
    }
}

fun signingSetting(key: String, env: String): String? =
    (System.getenv(env) ?: keystoreProperties.getProperty(key))?.takeIf { it.isNotBlank() }

val releaseStoreFile = signingSetting("storeFile", "VESTIGIA_KEYSTORE_FILE")
val releaseStorePassword = signingSetting("storePassword", "VESTIGIA_KEYSTORE_PASSWORD")
val releaseKeyAlias = signingSetting("keyAlias", "VESTIGIA_KEY_ALIAS") ?: "vestigia"
val releaseKeyPassword = signingSetting("keyPassword", "VESTIGIA_KEY_PASSWORD")

android {
    namespace = "be.wolf.metalfinds"
    compileSdk = 36

    defaultConfig {
        applicationId = "be.wolf.metalfinds"
        minSdk = 28
        targetSdk = 36
        // Release reminder: bump versionCode + versionName on each release commit before Play upload.
        versionCode = 39
        versionName = "0.5.8"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField(
            "String",
            "MAPTILER_API_KEY",
            "\"$escapedMapTilerApiKey\""
        )
    }

    signingConfigs {
        // All four must be present; a half-filled config would fail mid-build.
        if (releaseStoreFile != null && releaseStorePassword != null && releaseKeyPassword != null) {
            create("release") {
                storeFile = file(releaseStoreFile)
                storeType = "PKCS12"
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            // null when keystore.properties / env vars are absent -> unsigned build
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            ndk {
                // Bundle full native debug symbols so Play can symbolicate native crashes.
                debugSymbolLevel = "FULL"
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.14" }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(project(":shared"))
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.documentfile:documentfile:1.0.1")
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.4")
    implementation("androidx.activity:activity-compose:1.9.1")
    implementation("androidx.compose.ui:ui:1.6.8")
    implementation("androidx.compose.ui:ui-tooling-preview:1.6.8")
    implementation("androidx.compose.material3:material3:1.2.1")
    implementation("androidx.compose.material:material-icons-extended:1.6.8")
    implementation("androidx.navigation:navigation-compose:2.7.7")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("io.coil-kt:coil-compose:2.6.0")

    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.3")
    implementation("com.google.android.gms:play-services-location:21.3.0")
    implementation("org.osmdroid:osmdroid-android:6.1.20")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.8.1")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4:1.6.8")
    debugImplementation("androidx.compose.ui:ui-tooling:1.6.8")
    debugImplementation("androidx.compose.ui:ui-test-manifest:1.6.8")
}
