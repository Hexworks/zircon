import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

// The UI designer as plain Zircon code, like the examples: the whole app lives here and
// depends on zircon.core only, a launcher per renderer puts it into a window. The glyph
// name tables live in `resources/` next to this build file. Only the JVM target is built
// for now; the code is common code so the other targets can be added with their launchers.
kotlin {
    jvm {
        compilerOptions {
            jvmTarget = JvmTarget.JVM_17
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":zircon.core"))
            implementation(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotest.assertions.core)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
