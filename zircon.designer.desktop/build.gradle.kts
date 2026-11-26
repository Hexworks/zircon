import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.compose.hot.reload)
}

// The desktop launcher of the UI designer: a Compose window around the grid that
// zircon.designer builds, the Nerd Fonts, and file access for opening and saving mockups.
kotlin {
    jvm {
        compilerOptions {
            jvmTarget = JvmTarget.JVM_17
        }
        mainRun {
            mainClass = "org.hexworks.zircon.designer.desktop.MainKt"
        }
    }
    sourceSets {
        jvmMain.dependencies {
            implementation(project(":zircon.designer"))
            implementation(project(":zircon.compose"))
            implementation(project(":zircon.fonts"))
            implementation(compose.desktop.currentOs)
            implementation(compose.components.resources)
            implementation(libs.kotlinx.coroutines.swing)
            implementation(libs.compose.hot.reload.runtime.api)
        }
        jvmTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotest.assertions.core)
        }
    }
}

compose.resources {
    publicResClass = false
    packageOfResClass = "org.hexworks.zircon.designer.desktop.resources"
    generateResClass = always
    // The glyph tables belong to the app, which is not a Compose module.
    customDirectory(
        sourceSetName = "commonMain",
        directoryProvider = provider { layout.projectDirectory.dir("../zircon.designer/resources") },
    )
}

compose.desktop {
    application {
        mainClass = "org.hexworks.zircon.designer.desktop.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "zircon-designer"
            packageVersion = "2.0.0"
        }
    }
}
