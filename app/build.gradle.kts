plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.mango.pubserve"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.mango.pubserve"
        minSdk = 29
        targetSdk = 37
        versionCode = 15
        versionName = "2.0.0"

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
}

// README의 최신 버전 다운로드 링크가 이 파일명을 사용한다
androidComponents {
    onVariants(selector().withBuildType("release")) { variant ->
        variant.outputs.forEach { it.outputFileName.set("pubserve.apk") }
    }
}

dependencies {
    implementation("io.noties.markwon:core:4.6.2")
    implementation("com.atlassian.commonmark:commonmark:0.13.0") // Markwon이 쓰는 버전과 동일
    implementation("com.github.Dimezis:BlurView:version-3.2.0")
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}