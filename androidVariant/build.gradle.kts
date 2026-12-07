plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.android)
  alias(libs.plugins.compose.compiler)
}

android {
  namespace = "org.comixedproject.variant.android"
  compileSdk = 36
  defaultConfig {
    applicationId = "org.comixedproject.variant.android"
    minSdk = 26
    targetSdk = 36
    versionCode = 1
    versionName = project.version.toString()
    multiDexEnabled = true
  }
  buildFeatures { compose = true }
  packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
  buildTypes {
    getByName("release") {
      isMinifyEnabled = true
      isShrinkResources = true
    }
  }
  compileOptions {
    isCoreLibraryDesugaringEnabled = true
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  kotlin { jvmToolchain(17) }
}

dependencies {
  implementation(projects.shared)
  implementation(libs.koin.android)
  implementation(libs.bundles.android.compose)
  implementation(libs.compose.ui)
  implementation(libs.compose.ui.tooling.preview)
  implementation(libs.androidx.activity.compose)
  debugImplementation(libs.compose.ui.tooling)

  coreLibraryDesugaring(libs.desugar.jdk.libs)
}
