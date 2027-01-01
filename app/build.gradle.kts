import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
}

android {
  namespace = "com.promptforge.android"
  compileSdk {
    version = release(37) {
      minorApiLevel = 2
    }
  }
  defaultConfig {
    applicationId = "com.promptforge.android"
    minSdk = 26
    targetSdk = 36
    versionCode = 1
    versionName = "1.0.0"
    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  signingConfigs {
    val keystorePath = System.getenv("KEYSTORE_FILE")
    val storePasswordValue = System.getenv("KEYSTORE_PASSWORD")
    val keyAliasValue = System.getenv("KEY_ALIAS")
    val keyPasswordValue = System.getenv("KEY_PASSWORD")
    if (
      !keystorePath.isNullOrBlank() &&
      !storePasswordValue.isNullOrBlank() &&
      !keyAliasValue.isNullOrBlank() &&
      !keyPasswordValue.isNullOrBlank() &&
      file(keystorePath).exists()
    ) {
      create("release") {
        storeFile = file(keystorePath)
        storePassword = storePasswordValue
        keyAlias = keyAliasValue
        keyPassword = keyPasswordValue
      }
    }
  }

  buildTypes {
    release {
      isMinifyEnabled = false
      signingConfigs.findByName("release")?.let { signingConfig = it }
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures {
    compose = true
    aidl = false
    buildConfig = false
    shaders = false
  }

  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
  }
}

kotlin {
  compilerOptions {
    jvmTarget.set(JvmTarget.JVM_17)
  }
}

// Patch vulnerable transitive dependencies pulled in by AGP's tooling configurations (e.g. lintClassPath).
// None of these are runtime APK dependencies.
configurations.configureEach {
  resolutionStrategy.eachDependency {
    when ("${requested.group}:${requested.name}") {
      "com.google.guava:guava" -> {
        if (requested.version == "33.4.0-jre") {
          useVersion("33.7.2-jre")
          because("Fixes GHSA-xxph-c9ww-hj94 (high)")
        }
      }
      "org.apache.commons:commons-lang3" -> {
        if (requested.version == "3.16.0") {
          useVersion("3.18.0")
          because("Fixes GHSA-j288-q9x7-2f5v (moderate)")
        }
      }
      "org.apache.httpcomponents:httpclient" -> {
        if (requested.version == "4.5.6") {
          useVersion("4.5.14")
          because("Fixes GHSA-7r82-7xv7-xcpj (moderate)")
        }
      }
      "org.apache.httpcomponents:httpmime" -> {
        if (requested.version == "4.5.6") {
          useVersion("4.5.14")
          because("Aligns with httpclient 4.5.14")
        }
      }
      "org.bouncycastle:bcprov-jdk18on" -> {
        if (requested.version == "1.80.2") {
          useVersion("1.85")
          because("Fixes GHSA-9pwp-9qqc-pr26 (critical), GHSA-cggx-vw4r-j93f (high), GHSA-qp49-qgx5-5m26 (high)")
        }
      }
      "org.bouncycastle:bcpkix-jdk18on" -> {
        if (requested.version == "1.80.2") {
          useVersion("1.85")
          because("Fixes GHSA-wg6q-6289-32hp (moderate)")
        }
      }
      "org.bouncycastle:bcutil-jdk18on" -> {
        if (requested.version == "1.80.2") {
          useVersion("1.85")
          because("Aligns with bcprov-jdk18on / bcpkix-jdk18on 1.85")
        }
      }
    }
  }
}

dependencies {
  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)

  // Core Android & Storage Access Framework
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.documentfile)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.navigationevent.compose)

  // Coroutines
  implementation(libs.kotlinx.coroutines.android)

  // Arch Components
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)

  // Compose
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  debugImplementation(libs.androidx.compose.ui.tooling)

  // Local unit tests
  testImplementation(libs.junit)
  testImplementation(libs.org.json)

  // Instrumented & Compose UI tests
  androidTestImplementation(composeBom)
  androidTestImplementation(libs.androidx.test.ext.junit)
  androidTestImplementation(libs.androidx.test.runner)
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
}
