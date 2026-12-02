plugins { id("com.android.application") }

android {
    namespace = "de.fokusfreund.app"
    compileSdk = 36
    defaultConfig {
        applicationId = "de.fokusfreund.app"
        minSdk = 26
        targetSdk = 36
        versionCode = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionName = "2.0." + (System.getenv("GITHUB_RUN_NUMBER") ?: "0")
    }
    // Die Web-App aus /web wird als Asset in die APK gepackt
    sourceSets["main"].assets.srcDirs("../../web")
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    lint { abortOnError = false }
}
