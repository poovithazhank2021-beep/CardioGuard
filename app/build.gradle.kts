plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    // ADD THIS LINE FOR FIREBASE
    id("com.google.gms.google-services")
}

android {
    namespace = "com.poovithazhan.cardioguard"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.poovithazhan.cardioguard"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }

    // ADD THIS BLOCK TO ENABLE VIEW BINDING
    buildFeatures {
        viewBinding = true
    }
}

dependencies {

    // ADD THESE LINES FOR FIREBASE
    // Import the BoM for the Firebase platform
    implementation(platform("com.google.firebase:firebase-bom:33.1.1"))
    // Add the dependency for the Cloud Firestore library
    implementation("com.google.firebase:firebase-firestore-ktx")


    // Your existing dependencies
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
