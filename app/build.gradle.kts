plugins {
    alias(libs.plugins.android.application)
    id("com.google.gms.google-services")
}

android {
    namespace = "com.example.clandestinely"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.clandestinely"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Shared debug key, so every teammate's debug build has the same SHA-1.
    // Google sign-in only works for SHA-1s registered in Firebase, and each Android Studio
    // makes its own key by default. Debug only: not used for release builds.
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore") // standard debug passwords and alias
        }
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    implementation(libs.osmdroid.android)
    implementation(libs.viewpager2) // onboarding slides
    implementation(libs.androidx.work) // M2 background alert check
    testImplementation(libs.junit)
    testImplementation("org.json:json:20240303") // lets the unit tests read rule_tips_v1.json
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)

    // Firebase
    implementation(platform("com.google.firebase:firebase-bom:35.1.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.firebase:firebase-storage")
    implementation("com.google.firebase:firebase-messaging")

    // M3 smart tips: Gemini through Firebase AI Logic, protected by App Check
    implementation("com.google.firebase:firebase-ai")
    debugImplementation("com.google.firebase:firebase-appcheck-debug") // debug builds only (src/debug)
    implementation("com.google.firebase:firebase-appcheck-playintegrity")
    implementation("com.google.guava:guava:31.0.1-android")      // ListenableFuture for Java
    implementation("org.reactivestreams:reactive-streams:1.0.4") // needed by the Java API

    // Google sign-in
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")

    // Location
    implementation("com.google.android.gms:play-services-location:21.3.0")

    // Retrofit
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
}