import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    //alias(libs.plugins.kotlin.android)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
    alias(libs.plugins.kotlin.parcelize)
}

android {
    namespace = "com.sonpxp.appmedia3"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.appmedia3"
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
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        buildConfig = true
        viewBinding = true
    }

    lint {
        abortOnError = false
        disable += listOf(
            "ExperimentalCoroutinesApi",
            "UnsafeOptInUsageError",
            "PrivateResource",
            "UnstableApi",
            "NotifyDataSetChanged",
            "ContentDescription",
            "ClickableViewAccessibility",
            "SetTextI18n"
        )
    }

    /*sourceSets {
        getByName("debug") {
            kotlin.srcDir("build/generated/ksp/debug/kotlin")
        }
        getByName("release") {
            kotlin.srcDir("build/generated/ksp/release/kotlin")
        }
    }*/

    // Recommended way cho AGP 8.5+ / 9.x với Built-in Kotlin
    /*androidComponents {
        onVariants { variant ->
            variant.sources.kotlin?.addStaticSourceDirectory(
                layout.buildDirectory.dir("generated/ksp/${variant.name}/kotlin").get().asFile.path
            )
        }
    }*/
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
        // annotation này chỉ trên parameter, chưa áp dụng được trực tiếp lên property.
        freeCompilerArgs = listOf("-XXLanguage:+PropertyParamAnnotationDefaultTargetMode")
    }
}

dependencies {
// ========== 1. Core Android Components ==========
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.preference.ktx)
    implementation(libs.androidx.startup.runtime)
    implementation(libs.androidx.webkit)
    implementation(libs.material)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.paging.runtime.ktx)

    // ========== 2. Architecture Components ==========
    implementation(libs.androidx.lifecycle.livedata.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.service)
    implementation(libs.androidx.datastore.preferences)

    // ========== 5. Dependency Injection & Async Programming ==========
    implementation(libs.hilt.android)
    implementation(libs.androidx.navigation.fragment.ktx)
    implementation(libs.androidx.navigation.ui.ktx)
    ksp(libs.hilt.compiler)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.hilt.work)

    // ========== 6. Networking ==========
    implementation(libs.retrofit)
    implementation(libs.converter.gson)
    implementation(libs.gson)
    implementation(platform(libs.okhttp.bom))
    implementation(libs.okhttp)
    implementation(libs.logging.interceptor)
    implementation(libs.moshi.kotlin)
    ksp(libs.moshi.kotlin.codegen)
    implementation(libs.converter.moshi)

    // ========== 3. Media & Player ==========
    implementation(libs.media3.exoplayer)
    implementation(libs.androidx.media3.ui)
    implementation(libs.androidx.media3.exoplayer.hls)
    implementation(libs.androidx.media3.common)
    implementation(libs.androidx.media3.session)
    implementation(libs.androidx.media3.datasource.cronet)
    implementation(libs.androidx.media) // NotificationCompat.MediaStyle()

    // Youtube Player
    implementation(libs.youtube.player)
    implementation(libs.youtube.player.ui)

    // IMA SDK cho quảng cáo
    implementation (libs.androidx.media3.exoplayer.ima)
    implementation (libs.interactivemedia)

    // Image Loading & Viewing
    implementation(libs.glide)
    implementation(libs.timber)
    implementation(libs.logger)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
