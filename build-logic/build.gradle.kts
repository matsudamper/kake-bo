import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    `kotlin-dsl`
}

group = "net.matsudamper.money.buildlogic"

repositories {
    google {
        content {
            includeGroupAndSubgroups("androidx")
            includeGroupAndSubgroups("com.android")
            includeGroupAndSubgroups("com.google.android")
            includeGroupAndSubgroups("com.google.testing.platform")
        }
    }
    gradlePluginPortal {
        content {
            includeGroup("org.gradle.kotlin")
            includeGroup("org.gradle.kotlin.kotlin-dsl")
        }
    }
    mavenCentral()
}

tasks.withType<KotlinCompile>().configureEach {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_25)
    }
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

dependencies {
    compileOnly("org.jetbrains.kotlin:kotlin-gradle-plugin")
    compileOnly("org.jetbrains.compose:compose-gradle-plugin:${libs.versions.compose.get()}")
    compileOnly("org.gradle.kotlin:gradle-kotlin-dsl-plugins:6.8.2")
    implementation(libs.androidGradlePlugin)
    implementation(libs.androidLibraryGradlePlugin)
    implementation(libs.androidKotlinMultiplatformLibraryGradlePlugin)
    implementation(libs.paparazziGradlePlugin)
}

gradlePlugin {
    plugins {
        register("compose") {
            id = "net.matsudamper.money.buildlogic.compose"
            implementationClass = "net.matsudamper.money.buildlogic.ComposePlugin"
        }
        register("androidLibrary") {
            id = "net.matsudamper.money.buildlogic.androidLibrary"
            implementationClass = "net.matsudamper.money.buildlogic.AndroidLibraryPlugin"
        }
        register("multiplatformLibrary") {
            id = "net.matsudamper.money.buildlogic.multiplatform.library"
            implementationClass = "net.matsudamper.money.buildlogic.MultiplatformLibraryPlugin"
        }
        register("paparazzi") {
            id = "net.matsudamper.money.buildlogic.paparazzi"
            implementationClass = "net.matsudamper.money.buildlogic.PaparazziPlugin"
        }
        register("webpackBundleHash") {
            id = "net.matsudamper.money.buildlogic.webpackBundleHash"
            implementationClass = "net.matsudamper.money.buildlogic.WebpackBundleHashPlugin"
        }
    }
}
