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
    // Fester Signatur-Schlüssel aus GitHub-Secrets, damit Updates sich über die alte Version installieren.
    // Ohne Secret wird mit dem Test-Schlüssel signiert (dann muss man vor Updates deinstallieren).
    val ks = System.getenv("FF_KEYSTORE")
    signingConfigs {
        create("ff") {
            if (ks != null) {
                storeFile = file(ks)
                storePassword = System.getenv("FF_KEY_PASS")
                keyAlias = "fokusfreund"
                keyPassword = System.getenv("FF_KEY_PASS")
            }
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = if (ks != null) signingConfigs.getByName("ff") else signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    lint { abortOnError = false }
}
