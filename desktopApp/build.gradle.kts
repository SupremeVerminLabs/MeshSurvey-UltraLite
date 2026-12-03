import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.compose.mp)
}

kotlin { jvmToolchain(17) }

// Bundled data shared with Android (offline place names for the History tab).
sourceSets { main { resources.srcDir(rootProject.file("data/resources")) } }

// From the git tag in CI (v0.1.3 -> 0.1.3); MSI versions must be numeric MAJOR.MINOR.BUILD.
val appVersion = (System.getenv("APP_VERSION") ?: "0.1.0").removePrefix("v")

dependencies {
    implementation(project(":ui"))
    implementation(compose.desktop.currentOs)
    implementation(libs.coroutines.swing)
    implementation(libs.sqlite.jdbc)
    implementation(libs.jserialcomm)
}

compose.desktop {
    application {
        mainClass = "meshsurvey.desktop.MainKt"
        jvmArgs += listOf("-Dmeshsurvey.version=$appVersion")
        nativeDistributions {
            targetFormats(TargetFormat.Msi)
            // resources/windows/meshsurvey-ble.exe (Windows Bluetooth helper) is built by CI from native/windows-ble
            // before packaging. Without it the app still works; Bluetooth is then reported as unavailable.
            appResourcesRootDir.set(project.layout.projectDirectory.dir("resources"))
            packageName = "MeshSurveyUltraLite"
            packageVersion = appVersion
            description = "Meshtastic wardriving and coverage maps (Ultra Lite)"
            vendor = "SupremeVerminLabs"
            // Bundle the whole Java runtime: end users install nothing else, and no module can be missing.
            includeAllModules = true
            windows {
                perUserInstall = true      // no administrator rights needed
                menu = true
                menuGroup = "MeshSurvey Ultra Lite"
                iconFile.set(project.file("icons/meshsurvey.ico"))
                shortcut = true
                dirChooser = false
                // Fixed upgrade code: a newer Ultra Lite MSI replaces the older one. It differs from MeshSurvey's, so the two install side by side.
                upgradeUuid = "62a18b01-5435-4aeb-b9ce-3fac35a590f8"
            }
        }
    }
}
