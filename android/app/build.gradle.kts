plugins { id("com.android.application") }

android {
    namespace = "de.fokusfreund.app"
    compileSdk = 34
    defaultConfig {
        applicationId = "de.fokusfreund.app"
        minSdk = 24
        targetSdk = 34
        versionCode = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionName = "1.0." + (System.getenv("GITHUB_RUN_NUMBER") ?: "0")
    }
    // Die Web-App aus ../web wird als Asset in die APK gepackt
    sourceSets["main"].assets.srcDirs("../../web")
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
