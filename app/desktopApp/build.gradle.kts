import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    implementation(project(":app:shared"))

    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation(libs.compose.uiToolingPreview)
}

compose.desktop {
    application {
        mainClass = "com.autospace.app.MainKt"
        jvmArgs += "-Dautospace.versionCode=${providers.gradleProperty("autospaceVersionCode").get()}"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "AutoSpace"
            packageVersion = providers.gradleProperty("autospaceVersion").get()

            windows {
                upgradeUuid = "ED1F4CDC-38E9-3F62-A58F-7882FA2B6528"
                iconFile.set(project.file("app_icon.ico"))
                menuGroup = "AutoSpace"
                shortcut = true
                menu = true
            }
        }
    }
}
