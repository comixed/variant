import groovy.json.JsonSlurper
import org.gradle.api.tasks.Exec
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.targets.native.tasks.KotlinNativeSimulatorTest

plugins {
  alias(libs.plugins.kotlin.multiplatform)
  alias(libs.plugins.android.kmp.library)
  alias(libs.plugins.sqldelight)
  alias(libs.plugins.ksp)
  alias(libs.plugins.native.coroutines)
  alias(libs.plugins.plugin.serialization)

  alias(libs.plugins.moko.resources)
}

multiplatformResources {
  resourcesPackage.set("org.comixedproject.variant.resources")
  resourcesClassName.set("MR")
  iosBaseLocalizationRegion.set("en")
}

kotlin {
  android {
    namespace = "org.comixedproject.variant"
    compileSdk = 37
    minSdk = 26
    enableCoreLibraryDesugaring = true

    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }

    withHostTest { isIncludeAndroidResources = true }
  }

  androidLibrary { androidResources { enable = true } }

  iosArm64().binaries.framework {
    baseName = "shared"

    export(libs.moko.resources)
  }

  iosSimulatorArm64 {
    binaries.framework {
      baseName = "shared"

      export(libs.moko.resources)
    }
  }

  sourceSets {
    all { languageSettings.optIn("kotlin.experimental.ExperimentalObjCName") }

    androidMain.dependencies {
      implementation(libs.sqldelight.driver.android)
      implementation(libs.ktor.client.android)
      implementation(libs.multiplatform.settings)
      implementation(libs.bundles.readium)
      implementation(libs.androidx.documentfile)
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

      api(libs.moko.resources)
      api(libs.moko.resources.compose)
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

val discoveredIosSimulatorId =
  providers
    .exec { commandLine("xcrun", "simctl", "list", "devices", "available", "--json") }
    .standardOutput
    .asText
    .map { output ->
      val root = JsonSlurper().parseText(output) as Map<*, *>
      val devices =
        root["devices"] as? Map<*, *>
          ?: throw GradleException("Unable to read available iOS simulators.")

      val ipads =
        devices.values.filterIsInstance<List<*>>().flatten().filterIsInstance<Map<*, *>>().filter {
          it["name"]?.toString()?.startsWith("iPad") == true
        }

      val selected =
        ipads.firstOrNull { it["state"] == "Booted" }
          ?: ipads.firstOrNull { it["name"] == "iPad mini (A17 Pro)" }
          ?: ipads.firstOrNull()

      selected?.get("udid")?.toString()
        ?: throw GradleException(
          "No available iPad simulator found. Install an iPad simulator in Xcode."
        )
    }

val iosSimulatorId = providers.gradleProperty("iosSimulatorId").orElse(discoveredIosSimulatorId)

val bootIosSimulator =
  tasks.register<Exec>("bootIosSimulator") {
    val simulatorId = iosSimulatorId.get()
    val state =
      providers
        .exec { commandLine("xcrun", "simctl", "list", "devices", "--json") }
        .standardOutput
        .asText
        .get()
        .let { output ->
          val root = JsonSlurper().parseText(output) as Map<*, *>
          val devices = root["devices"] as Map<*, *>
          devices.values
            .filterIsInstance<List<*>>()
            .flatten()
            .filterIsInstance<Map<*, *>>()
            .firstOrNull { it["udid"] == simulatorId }
            ?.get("state")
        }

    if (state != "Booted") {
      commandLine("xcrun", "simctl", "boot", simulatorId)
    } else {
      commandLine("true")
    }
  }

val waitForIosSimulator =
  tasks.register<Exec>("waitForIosSimulator") {
    dependsOn(bootIosSimulator)
    commandLine("xcrun", "simctl", "bootstatus", iosSimulatorId.get(), "-b")
  }

tasks.withType<KotlinNativeSimulatorTest>().configureEach {
  standalone.set(false)
  device.convention(iosSimulatorId)
  dependsOn(waitForIosSimulator)
}

project.tasks.register("testClasses")

dependencies { coreLibraryDesugaring(libs.desugar.jdk.libs) }

sqldelight {
  databases {
    create("VariantDb") {
      packageName = "org.comixedproject.variant.database"
      schemaOutputDirectory = file("src/commonMain/sqldelight/org/comixedproject/variant/db")
    }
  }
}
