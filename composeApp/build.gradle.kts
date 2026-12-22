import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }
    jvm("desktop")
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        binaries.executable()
    }
    // iOS targets removed for now (not needed yet); re-add with:
    // iosArm64(); iosSimulatorArm64(); iosX64()

    sourceSets {
        commonMain.dependencies {
            implementation(project(":core"))
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.materialIconsExtended)
            implementation(compose.components.resources)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation("com.google.zxing:core:3.5.3")
        }
        val desktopMain by getting {
            dependencies {
                implementation(compose.desktop.currentOs)
                implementation(libs.kotlinx.coroutines.swing)
                implementation("com.google.zxing:core:3.5.3")
            }
        }
    }
}

android {
    namespace = "com.bvmdebu.nodexa.app"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.bvmdebu.nodexa"
        minSdk = 31
        targetSdk = 35
        versionCode = 1
        versionName = "0.2.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

compose.desktop {
    application {
        mainClass = "com.bvmdebu.nodexa.app.MainKt"
        nativeDistributions {
            val hostOs = System.getProperty("os.name").lowercase()
            if (hostOs.contains("win")) targetFormats(TargetFormat.Exe)
            if (hostOs.contains("mac")) targetFormats(TargetFormat.Dmg)
            packageName = "Nodexa"
            packageVersion = "0.2.0"
            description = "Private, serverless peer-to-peer messaging on Tox"
            vendor = "Nodexa"
            copyright = "© 2026 Nodexa contributors · GPL-2.0"
            linux {
                iconFile.set(rootProject.file("packaging/linux/nodexa.png"))
                appCategory = "Network"
                menuGroup = "Network"
                shortcut = true
            }
            windows {
                menuGroup = "Nodexa"
                shortcut = true
                perUserInstall = true
            }
            macOS {
                bundleID = "com.bvmdebu.nodexa"
                dockName = "Nodexa"
            }
        }
    }
}

tasks.register<Exec>("buildFlatpak") {
    group = "distribution"
    description = "Builds the Linux Flatpak bundle (com.bvmdebu.nodexa) from the desktop uber jar"
    dependsOn("packageUberJarForCurrentOS")
    workingDir = rootProject.projectDir
    commandLine("bash", rootProject.file("packaging/flatpak/build-flatpak.sh").absolutePath)
}

compose.resources {
    publicResClass = true
    packageOfResClass = "com.bvmdebu.nodexa.app.generated.resources"
    generateResClass = always
}
