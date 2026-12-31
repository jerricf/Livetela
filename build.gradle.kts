plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
  namespace = "br.live"; compileSdk = 35
  defaultConfig { applicationId = "br.live"; minSdk = 29; targetSdk = 35; versionCode = 1; versionName = "0.1" }
  compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
  kotlinOptions { jvmTarget = "17" }
}
dependencies {
  implementation("com.github.pedroSG94.RootEncoder:library:2.6.7")
  implementation("androidx.activity:activity-ktx:1.9.3")
  implementation("androidx.lifecycle:lifecycle-service:2.8.7")
  listOf("camera2","lifecycle","view").forEach { implementation("androidx.camera:camera-$it:1.4.1") }
}
