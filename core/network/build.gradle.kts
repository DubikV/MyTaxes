import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.serialization)
}

// App ID / App Secret of the Deye developer application (developer.deyecloud.com).
// Put `deye.appId` and `deye.appSecret` into local.properties (not committed).
val localProperties = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}

fun localProperty(name: String): String = localProperties.getProperty(name, "").trim()

kotlin {

    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "networkKit"
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.ktor.core)
            api(libs.ktor.json)
            api(libs.ktor.serialization)
            api(libs.ktor.negotiation)
            api(libs.ktor.serialization)
            api(libs.ktor.kotlinx.json)
            api(libs.ktor.logging)
            api(libs.ktor.network)
            api(libs.ktor.auth)
            api(projects.core.domen)
        }
        androidMain.dependencies {
            api(libs.ktor.okhttp)
            api(libs.ktor.android)
            api(libs.ktor.utils.jvm)
        }
        iosMain.dependencies {
            api(libs.ktor.ios)
        }
    }
}

android {
    namespace = "com.gmail.vanyadubik.homeassistant.network"
    compileSdk = libs.versions.android.compileSdk.get().toInt()
    defaultConfig {
        minSdk = libs.versions.android.minSdk.get().toInt()
        buildConfigField("String", "DEYE_APP_ID", "\"${localProperty("deye.appId")}\"")
        buildConfigField("String", "DEYE_APP_SECRET", "\"${localProperty("deye.appSecret")}\"")
        buildConfigField("String", "TUYA_CLIENT_ID", "\"${localProperty("tuya.clientId")}\"")
        buildConfigField("String", "TUYA_CLIENT_SECRET", "\"${localProperty("tuya.clientSecret")}\"")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        buildConfig = true
    }
}
