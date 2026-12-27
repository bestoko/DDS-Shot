plugins { id("com.android.application") }
android {
    namespace = "io.github.bestoko.ddsshot"
    compileSdk = 36
    buildToolsVersion = "35.0.0"
    defaultConfig {
        applicationId = "io.github.bestoko.ddsshot.enhanced"
        minSdk = 30
        targetSdk = 34
        versionCode = 25
        versionName = "2.1.0-dev"
    }
    buildFeatures { aidl = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}
dependencies {
    implementation("com.google.android.material:material:1.12.0")
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
    implementation("androidx.core:core:1.16.0")
}
