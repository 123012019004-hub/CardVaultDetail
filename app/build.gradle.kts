plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
namespace = "com.cardvault.scanner"
compileSdk = 35
defaultConfig { applicationId = "com.cardvault.scanner"; minSdk = 23; targetSdk = 35; versionCode = 3; versionName = "1.2"; testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner" }
compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
kotlinOptions { jvmTarget = "17" }
}
dependencies {
implementation("androidx.activity:activity-ktx:1.9.3")
implementation("androidx.core:core-ktx:1.13.1")
implementation("androidx.exifinterface:exifinterface:1.3.7")
implementation("com.google.mlkit:text-recognition:16.0.1")
androidTestImplementation("androidx.test:runner:1.6.2")
androidTestImplementation("androidx.test.ext:junit:1.2.1")
androidTestImplementation("androidx.test:core:1.6.1")
}