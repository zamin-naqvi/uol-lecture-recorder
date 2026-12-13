plugins {
    alias(libs.plugins.android.application)
}
android {
    namespace = "com.zaman.lecturerecorder"
    compileSdk {
        version = release(37)
    }
    defaultConfig {
        applicationId = "com.zaman.lecturerecorder"
        minSdk = 28
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }
    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}
dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.recyclerview)
    implementation(libs.work.runtime)
    implementation(libs.lifecycle.livedata)
}
