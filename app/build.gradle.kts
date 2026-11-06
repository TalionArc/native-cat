plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.nativecat"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.nativecat"
        // 시험 날짜 계산에 java.time(LocalDate)을 쓰려면 26 이상이어야 한다.
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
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
    implementation(libs.work.runtime) // 1시간마다 배고픔 확인(HungerWorker)
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}
