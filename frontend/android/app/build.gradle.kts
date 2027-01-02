import java.util.Properties
import com.android.build.api.dsl.ApplicationExtension

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.jetbrainsCompose)
    id("net.matsudamper.money.buildlogic.compose")
}

val localProperties = Properties().also { properties ->
    val propertiesFile = File("$rootDir/local.properties")
    if (propertiesFile.exists()) {
        properties.load(propertiesFile.inputStream())
    }
}

val ciDebugKeystoreFile = System.getenv("DEBUG_KEYSTORE_PATH")
    ?.let { file(it) }
    ?.takeIf { it.exists() }

configure<ApplicationExtension> {
    compileSdk {
        version = release(libs.versions.androidCompileSdk.get().toInt()) {
            minorApiLevel = libs.versions.androidCompileSdkMinor.get().toInt()
        }
    }
    namespace = "net.matsudamper.money"

    buildFeatures {
        resValues = true
        compose = true
    }

    signingConfigs {
        if (ciDebugKeystoreFile != null) {
            create("debugCi") {
                storeFile = ciDebugKeystoreFile
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
        val keystorePath = localProperties["KEYSTORE_PATH"] as? String
        if (keystorePath != null) {
            create("release") {
                storeFile = (localProperties["KEYSTORE_PATH"] as? String)?.let { file(it) } ?: return@create
                storePassword = localProperties["KEYSTORE_PASSWORD"] as? String ?: return@create
                keyAlias = localProperties["KEY_ALIAS"] as? String ?: return@create
                keyPassword = localProperties["KEY_PASSWORD"] as? String ?: return@create
            }
        }
    }

    val appName = "家計簿"
    buildTypes {
        debug {
            val isCI = System.getenv("CI")?.toBoolean() ?: false
            if (isCI) {
                applicationIdSuffix = ".ci"
                resValue("string", "app_name", "$appName$applicationIdSuffix")
                if (ciDebugKeystoreFile != null) {
                    signingConfig = signingConfigs.getByName("debugCi")
                }
            } else {
                signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
            }
        }
        release {
            signingConfig = signingConfigs.findByName("release")
        }
    }

    defaultConfig {
        applicationId = "net.matsudamper.money"
        resValue("string", "app_name", appName)
        minSdk = 34
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        manifestPlaceholders["SERVER_HOST"] = System.getenv("ANDROID_SERVER_HOST")
            ?: localProperties["net.matsudamper.money.android.serverHost"] as? String
            ?: ""
    }

    compileOptions {
        sourceCompatibility = JavaVersion.toVersion(libs.versions.java.get().toInt())
        targetCompatibility = JavaVersion.toVersion(libs.versions.java.get().toInt())
    }
}

dependencies {
    implementation(projects.shared)
    implementation(projects.frontend.common.root)
    implementation(projects.frontend.common.base)
    implementation(projects.frontend.common.di)
    implementation(projects.frontend.common.ui)
    implementation(projects.frontend.common.viewmodel)
    implementation(projects.frontend.common.graphql)
    implementation(projects.frontend.common.feature.localstore)

    implementation(libs.composeFoundation)
    implementation(libs.composeMaterial3)
    implementation(libs.composeRuntime)
    debugImplementation(libs.composeUiTooling)
    implementation(libs.composeComponentsResources)

    implementation(libs.koinCore)
    implementation(libs.coilRuntime)

    implementation(projects.frontend.android.featureNotificationUsage)
    implementation(projects.frontend.common.navigation)
    implementation(projects.frontend.common.feature.uploader)
    implementation(projects.frontend.common.feature.logging)
    implementation(libs.workRuntimeKtx)

    implementation(kotlin("stdlib"))
    implementation(libs.kotlin.serialization.json)

    implementation(libs.androidActivityActivityCompose)
    implementation(libs.androidAppCompatAppCompat)
    implementation(libs.kotlin.datetime)
    implementation(libs.coilNetworkOkhttp)
}
