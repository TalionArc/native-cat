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
        buildConfigField("int", "START_COINS", "20") // 처음 코인(GameState.START_COINS)
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
        // 애니메이션 시안 실험용(a-animation 브랜치). ./gradlew assembleLab 으로 만들면 com.nativecat.lab
        // ("냥이 시안")으로 따로 설치돼서 시연용 앱을 덮어쓰지 않는다. 시안 코드와 그림은 app/src/lab 에만 있다.
        create("lab") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".lab"
            matchingFallbacks += listOf("debug")
        }
        // 개발자 시험용. ./gradlew assembleDev 로 만들면 com.nativecat.dev("냥이 시험용", app/src/dev)로 따로 설치되고
        // 코인 10000개로 시작해서 상점 물건을 모두 사 보며 시험할 수 있다. 시연용 앱의 기록은 건드리지 않는다.
        create("dev") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
            matchingFallbacks += listOf("debug")
            buildConfigField("int", "START_COINS", "10000")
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
