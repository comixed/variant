import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.targets.native.tasks.KotlinNativeSimulatorTest

plugins {
  alias(libs.plugins.kotlin.multiplatform)
  alias(libs.plugins.android.kmp.library)
  alias(libs.plugins.sqldelight)
  alias(libs.plugins.ksp)
  alias(libs.plugins.native.coroutines)
  alias(libs.plugins.plugin.serialization)
}

kotlin {
  android {
    namespace = "org.comixedproject.variant"
    compileSdk = 37
    minSdk = 26
    enableCoreLibraryDesugaring = true

    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }

    withHostTest { isIncludeAndroidResources = false }
  }

  iosArm64().binaries.framework { baseName = "shared" }

  iosSimulatorArm64 { binaries.framework { baseName = "shared" } }

  sourceSets {
    all { languageSettings.optIn("kotlin.experimental.ExperimentalObjCName") }
    androidMain.dependencies {
      implementation(libs.sqldelight.driver.android)
      implementation(libs.ktor.client.android)
      implementation(libs.multiplatform.settings)
      implementation(libs.bundles.readium)
    }
    iosMain.dependencies {
      implementation(libs.sqldelight.driver.native)
      implementation(libs.ktor.client.ios)
      implementation(libs.multiplatform.settings)
    }
    commonMain.dependencies {
      implementation(libs.koin.core)
      implementation(libs.kermit.logging)
      implementation(libs.kotlinx.serialization.json)
      implementation(libs.bundles.ktor.common)
      implementation(libs.kmp.io)
      implementation(libs.kfs.watch)
      implementation(libs.kotlinx.datetime)
      implementation(libs.multiplatform.settings)
      implementation(libs.bundles.metadata)
      implementation(libs.stately.concurrent.collections)

      api(libs.kmp.viewmodel.core)
    }
    commonTest.dependencies {
      implementation(libs.kotlin.test)
      implementation(libs.koin.test)
      implementation(libs.ktor.client.mock)
      implementation(libs.kotlinx.coroutines.test)
    }
    getByName("androidHostTest").dependencies {
      implementation(libs.kotlin.test)
      implementation(libs.roboelectric)
      implementation(libs.sqldelight.driver.sqlite)
    }
  }
}

tasks.withType<KotlinNativeSimulatorTest>().configureEach { standalone.set(false) }

project.tasks.register("testClasses")

dependencies { coreLibraryDesugaring(libs.desugar.jdk.libs) }

sqldelight {
  databases {
    create("VariantDb") {
      packageName.set("org.comixedproject.variant.database")
      schemaOutputDirectory.set(file("src/commonMain/sqldelight/org/comixedproject/variant/db"))
    }
  }
}
