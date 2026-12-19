plugins {
 id("com.android.application")
 id("org.jetbrains.kotlin.android")
 id("org.jetbrains.kotlin.kapt")
}
android {
 namespace = "kz.mealbook.app"
 compileSdk = 34
 defaultConfig { applicationId = "kz.mealbook.app"; minSdk = 24; targetSdk = 34; versionCode = 1; versionName = "1.0"; testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner" }
 buildFeatures { compose = true }
 composeOptions { kotlinCompilerExtensionVersion = "1.5.14" }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
 buildTypes { release { isMinifyEnabled = false } }
}
dependencies {
 implementation(platform("androidx.compose:compose-bom:2024.06.00"))
 implementation("androidx.compose.ui:ui")
 implementation("androidx.compose.ui:ui-tooling-preview")
 implementation("androidx.compose.foundation:foundation")
 implementation("androidx.compose.material3:material3")
 implementation("androidx.activity:activity-compose:1.9.0")
 implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.3")
 implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.3")
 implementation("androidx.room:room-runtime:2.6.1")
 implementation("androidx.room:room-ktx:2.6.1")
 kapt("androidx.room:room-compiler:2.6.1")
 implementation("com.squareup.retrofit2:retrofit:2.11.0")
 implementation("com.squareup.retrofit2:converter-gson:2.11.0")
 implementation("com.squareup.okhttp3:okhttp:4.12.0")
 implementation("io.coil-kt:coil-compose:2.6.0")
 debugImplementation("androidx.compose.ui:ui-tooling")
 debugImplementation("com.squareup.leakcanary:leakcanary-android:2.14")
 testImplementation("junit:junit:4.13.2")
}
