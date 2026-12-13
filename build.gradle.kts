plugins {
    id("com.android.application") version "8.6.1" apply false
    id("org.jetbrains.kotlin.android") version "1.9.24" apply false
    id("org.jetbrains.kotlin.multiplatform") version "1.9.24" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "1.9.24" apply false
    id("com.google.devtools.ksp") version "1.9.24-1.0.20" apply false
}

tasks.register("verifyAndroid") {
    group = "verification"
    description = "Builds the Android debug app and runs app tests, shared tests, and Android lint."
    dependsOn(":app:assembleDebug", ":app:testDebugUnitTest", ":app:lintDebug", ":shared:jvmTest")
}
