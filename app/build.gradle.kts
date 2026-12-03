plugins {
  id("com.android.application")
  id("org.jetbrains.kotlin.android")
}
android {
  namespace = "com.nimeshff.lia"
  compileSdk = 34
  defaultConfig {
    applicationId = "com.nimeshff.lia"
    minSdk = 26
    targetSdk = 33
    versionCode = 4
    versionName = "0.3.1"
  }
  signingConfigs {
    getByName("debug") {
      val ks = rootProject.file("lia.keystore")
      if (ks.exists()) {
        storeFile = ks
        storePassword = "android"
        keyAlias = "androiddebugkey"
        keyPassword = "android"
      }
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  kotlinOptions { jvmTarget = "17" }
}
