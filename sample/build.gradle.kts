plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    // Writes res/raw/aboutlibraries.json from this module's dependencies at build time
    alias(libs.plugins.aboutlibraries.android)
}

android {
    namespace = "inc.trilokia.publishly.kit.sample"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "inc.trilokia.publishly.kit.sample"
        minSdk = 24
        targetSdk = 36
        // 1.1 so the bundled release notes have a current entry; assets/update.json offers 1.2
        versionCode = 2
        versionName = "1.1"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":kit-compose"))
    implementation(project(":kit-oss-compose"))
    // "More apps": brings kit-promo, the one module that adds package visibility (<queries> for launcher apps)
    implementation(project(":kit-promo-compose"))
    // Code drops: brings kit-drops, with the notification and boot permissions of its reminder
    implementation(project(":kit-drops-compose"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
}
