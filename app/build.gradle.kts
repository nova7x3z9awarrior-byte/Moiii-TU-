import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.ksp)
  alias(libs.plugins.hilt.android)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.room)
}

fun secretValue(environment: String): String = System.getenv(environment) ?: ""

// Every values folder that carries a strings.xml, as its resource qualifier (pt-rBR, b+yue+Hant).
fun translatedLocaleQualifiers(): List<String> =
  file("src/main/res")
    .listFiles()
    .orEmpty()
    .filter { it.isDirectory && it.resolve("strings.xml").exists() && it.name.startsWith("values-") }
    .map { it.name.removePrefix("values-") }
    .filter { it.startsWith("b+") || Regex("[a-z]{2,3}(-r[A-Z]{2})?").matches(it) }
    .sorted()

fun translatedLocaleTags(): List<String> =
  translatedLocaleQualifiers()
    .map { qualifier ->
      if (qualifier.startsWith("b+")) {
        qualifier.removePrefix("b+").replace('+', '-')
      } else {
        qualifier.replace("-r", "-")
      }
    }
    .map { if (it == "in" || it.startsWith("in-")) "id" + it.removePrefix("in") else it }
    .sorted()

android {
  namespace = "io.github.aedev.flow"
  compileSdk { version = release(37) { minorApiLevel = 0 } }

  defaultConfig {
    applicationId = "io.github.aedev.cesvny"
    minSdk = 26
    targetSdk = 36
    versionCode = 20
    versionName = "3.0.5"
    buildConfigField("int", "NIGHTLY_RUN", "0")
    buildConfigField("String", "FLAVOR", "\"github\"")
    buildConfigField("Boolean", "UPDATER_ENABLED", "true")
    buildConfigField("String", "UPDATE_APK_PREFIX", "\"flow\"")
    buildConfigField("String", "DISCORD_APPLICATION_ID", "\"1526515771021328514\"")
    buildConfigField("String", "UPDATE_CHANNEL", "\"stable\"")
    buildConfigField(
      "String",
      "APP_LANGUAGE_TAGS",
      "\"${(listOf("en") + translatedLocaleTags()).joinToString(",")}\"",
    )
    buildConfigField("String", "LASTFM_API_KEY", "\"${secretValue("LASTFM_API_KEY")}\"")
    buildConfigField("String", "LASTFM_API_SECRET", "\"${secretValue("LASTFM_API_SECRET")}\"")
    testInstrumentationRunner = "io.github.aedev.flow.HiltTestRunner"
    vectorDrawables { useSupportLibrary = true }
    ndk { abiFilters.addAll(listOf("armeabi-v7a", "arm64-v8a", "x86", "x86_64")) }
  }

  dependenciesInfo {
    includeInApk = false
    includeInBundle = false
  }

  buildFeatures {
    buildConfig = true
    compose = true
  }

  androidResources {
    generateLocaleConfig = true
    localeFilters += listOf("en") + translatedLocaleQualifiers()
  }

  // AI Studio signing configurations (required for building, installing, and updating).
  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    debug {
      isDebuggable = true
      isMinifyEnabled = false
      isShrinkResources = false
      signingConfig = signingConfigs.getByName("debugConfig")
    }
    release {
      isCrunchPngs = false
      isDebuggable = false
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfig = signingConfigs.getByName("release")
    }
  }

  sourceSets {
    getByName("main") {
      kotlin.directories.add("$projectDir/src/github/java")
    }
    getByName("androidTest").assets.directories.add("$projectDir/schemas")
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
    isCoreLibraryDesugaringEnabled = true
  }

  packaging {
    resources {
      excludes +=
        listOf(
          "/META-INF/{AL2.0,LGPL2.1}",
          "/META-INF/INDEX.LIST",
          "/META-INF/DEPENDENCIES",
          "/META-INF/*.version",
          "org/bouncycastle/**/*.properties",
          "DebugProbesKt.bin",
        )
    }
  }

  lint {
    checkReleaseBuilds = false
    abortOnError = false
  }

  testOptions {
    unitTests {
      isReturnDefaultValues = true
      isIncludeAndroidResources = true
    }
  }
}

room { schemaDirectory("$projectDir/schemas") }

kotlin {
  compilerOptions {
    jvmTarget = JvmTarget.JVM_17
  }
}

dependencies {
  // --- Core Android ---
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.core.splashscreen)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.navigationevent)
  // --- Compose ---
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.ui)
  implementation(libs.androidx.ui.graphics)
  implementation(libs.androidx.ui.tooling.preview)
  implementation(libs.androidx.material3)
  implementation(libs.androidx.material.icons.extended)
  // --- Navigation ---
  implementation(libs.androidx.navigation.compose)
  // --- Lifecycle & Architecture ---
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.window)
  implementation(libs.androidx.window.core)
  implementation(libs.androidx.material3.adaptive.layout)
  implementation(libs.androidx.material3.adaptive.navigation)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.process)
  implementation(libs.androidx.biometric)
  implementation(libs.androidx.biometric.compose)
  // --- Image Loading ---
  implementation(libs.coil.compose)
  implementation(libs.compose.reorderable)
  implementation(libs.coil.video)
  implementation(libs.coil.gif)
  implementation(libs.coil.network.okhttp)
  implementation("androidx.palette:palette-ktx:1.0.0")
  // --- Dependency Injection ---
  implementation(libs.hilt.android)
  ksp(libs.hilt.android.compiler)
  implementation(libs.hilt.navigation.compose)
  // --- Data & Network ---
  implementation(libs.okhttp)
  implementation(libs.quackjs)
  implementation(libs.ktor.client.core)
  implementation(libs.ktor.client.okhttp)
  implementation(libs.ktor.client.content.negotiation)
  implementation(libs.ktor.serialization.kotlinx.json)
  implementation(libs.ktor.client.encoding)
  // --- Device Sync (FLOW-SYNC/1) ---
  implementation(libs.ktor.server.core) {
    exclude(group = "org.fusesource.jansi", module = "jansi")
  }
  implementation(libs.ktor.server.cio)
  implementation(libs.ktor.server.websockets)
  implementation(libs.zxing.core)
  implementation(libs.androidx.camera.core)
  implementation(libs.androidx.camera.camera2)
  implementation(libs.androidx.camera.lifecycle)
  implementation(libs.androidx.camera.view)
  // Serialization & JSON
  implementation(libs.kotlinx.serialization.json)
  implementation(libs.gson)
  // Linked devices: Ed25519, X25519 and HPKE, recovery words
  implementation(libs.bouncycastle.bcprov)
  implementation(libs.kotlin.bip39)
  // --- Media Playback ---
  implementation(libs.androidx.media3.exoplayer)
  implementation(libs.androidx.media3.ui)
  implementation(libs.androidx.media3.common)
  implementation(libs.androidx.media3.session)
  implementation(libs.androidx.media3.exoplayer.hls)
  implementation(libs.androidx.media3.exoplayer.dash)
  implementation(libs.androidx.media3.datasource)
  implementation(libs.androidx.media3.datasource.okhttp)
  implementation(libs.androidx.media3.muxer)
  implementation(libs.androidx.media3.inspector)
  implementation(libs.androidx.media)
  // --- Database & Storage ---
  implementation(libs.androidx.room.runtime)
  implementation(libs.androidx.room.ktx)
  ksp(libs.androidx.room.compiler)
  implementation(libs.androidx.datastore.preferences)
  // --- Home-screen widgets (Jetpack Glance) ---
  implementation(libs.androidx.glance.appwidget)
  implementation(libs.androidx.glance.material3)
  implementation(libs.androidx.graphics.shapes)
  // --- Async & Utils ---
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.androidx.paging.runtime.ktx)
  implementation(libs.androidx.paging.compose)
  implementation(libs.androidx.work.runtime.ktx)
  implementation(libs.brotli)
  // --- Baseline profiles & Tracing ---
  implementation(libs.androidx.profileinstaller)
  implementation(libs.androidx.tracing)
  // Desugaring
  coreLibraryDesugaring(libs.desugar.jdk.libs.nio)
  // --- Testing ---
  testImplementation(libs.junit)
  testImplementation(libs.conscrypt.openjdk.uber)
  testImplementation(libs.kxml2)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.ktor.client.mock)
  testImplementation(libs.mockk)
  testImplementation(libs.truth)
  testImplementation(libs.icu4j)
  testImplementation(libs.turbine)
  testImplementation(libs.androidx.glance.appwidget.testing)
  testImplementation(libs.hilt.android.testing)
  kspTest(libs.hilt.android.compiler)
  testImplementation(libs.robolectric)
  testImplementation(libs.androidx.test.core)
  testImplementation(libs.androidx.test.ext.junit)
  testImplementation(platform(libs.androidx.compose.bom))
  testImplementation(libs.androidx.ui.test.junit4)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.ui.test.junit4)
  debugImplementation(libs.androidx.ui.tooling)
  debugImplementation(libs.androidx.ui.test.manifest)
}

configurations.configureEach {
  resolutionStrategy.force("org.jetbrains.kotlin:kotlin-metadata-jvm:2.4.21")
}

ksp { arg("dagger.fastInit", "enabled") }

hilt { enableAggregatingTask = true }
