import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// The shared module holds the pet's rules in pure Kotlin.
// It must never depend on Android, so the same code runs on iOS.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    // The Android app uses the JVM build of this module.
    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11) // same as the app module
        }
    }

    // No iOS app exists yet. These targets are here so that every build proves
    // the shared code still compiles for iOS.
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            // "api" because the rules take and return dates and times,
            // so whoever uses this module needs these types too.
            api(libs.kotlinx.datetime)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
