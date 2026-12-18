plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.smaki.liquidappops"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.smaki.liquidappops"
        minSdk = 31
        targetSdk = 34
        versionCode = 42
        versionName = "1.9.2-LiquidGlass"
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }
        release {
            // 开启 R8：压缩 + 混淆 + 摇树，包体大幅减小，运行也更快
            isMinifyEnabled = true
            isShrinkResources = true
            // 侧载自用：直接用调试密钥签名，保证能覆盖安装并保持升级连续性
            signingConfig = signingConfigs.getByName("debug")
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

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    lint {
        // 侧载自用构建，跳过 release 的 lint 分析（离线环境也拿不到 lint 依赖）
        checkReleaseBuilds = false
        abortOnError = false
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.03")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("dev.chrisbanes.haze:haze:0.7.3")
}































