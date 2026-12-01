import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.compose.compiler)
}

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
            baseName = "loginKit"
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(compose.components.uiToolingPreview)
            api(libs.androidx.lifecycle.runtimeCompose)

            api(projects.core.resource)
            api(projects.core.domen)
            api(projects.core.network)
            api(projects.core.commonUi)
            api(projects.core.dataStore)
        }
        androidMain.dependencies {
            api(compose.preview)
            api(libs.androidx.activity.compose)
            api(libs.androidx.ui.tooling)
            api(libs.androidx.ui.tooling.preview)
            implementation(libs.androidx.credentials)
            implementation(libs.androidx.credentials.play.services.auth)
            implementation(libs.googleid)
        }
    }
}

android {
    namespace = "com.gmail.vanyadubik.homeassistant.featurelogin"
    compileSdk = libs.versions.android.compileSdk.get().toInt()
    defaultConfig {
        minSdk = libs.versions.android.minSdk.get().toInt()
        // Web client ID of the Firebase project's Google provider; set `googleWebClientId` in gradle.properties
        val googleWebClientId = providers.gradleProperty("googleWebClientId").getOrElse("")
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$googleWebClientId\"")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = libs.versions.composeMultiplatform.get()
    }
}
