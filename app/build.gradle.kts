import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

val localProperties = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

// 代理服务器地址：从 local.properties 注入（aura.apiBaseUrl），缺省用服务器 IP 直连
val auraApiBaseUrl: String = localProperties.getProperty("aura.apiBaseUrl") ?: "http://101.34.159.58:8080"
// 高德定位 Key：从 local.properties 注入（amap.key），绑定包名与签名 SHA1
val amapKey: String = localProperties.getProperty("amap.key") ?: ""
// release 专用高德 Key（amap.key.release，可选）：Key 绑定签名指纹。若 amap.key 已同时绑定 debug 与 release 两个 SHA1，
// 就不用填；缺省沿用 amap.key
val amapKeyRelease: String = localProperties.getProperty("amap.key.release")?.takeIf { it.isNotBlank() } ?: amapKey

// 发布签名：全部从 local.properties 读取，密钥库文件放在仓库之外，永远不入 git。
// 没配置（或文件不存在）时 release 仍可构建，但产物是未签名包，装不上手机。
val releaseStoreFile: File? = localProperties.getProperty("aura.keystore.path")?.takeIf { it.isNotBlank() }?.let { file(it) }
val releaseStorePassword: String? = localProperties.getProperty("aura.keystore.password")
val releaseKeyAlias: String? = localProperties.getProperty("aura.key.alias")
val releaseKeyPassword: String? = localProperties.getProperty("aura.key.password")?.takeIf { it.isNotBlank() } ?: releaseStorePassword
val hasReleaseSigning: Boolean =
    releaseStoreFile?.exists() == true && !releaseStorePassword.isNullOrBlank() && !releaseKeyAlias.isNullOrBlank()
if (releaseStoreFile != null && !hasReleaseSigning) {
    logger.warn("local.properties 的 aura.keystore.* 配置不完整或密钥库文件不存在，release 将产出未签名包")
}

android {
    namespace = "si.jacen.aura"
    compileSdk = 37

    defaultConfig {
        applicationId = "si.jacen.aura"
        minSdk = 29
        targetSdk = 36
        // versionCode = 主版本 × 10000 + 次版本 × 100 + 修订号，1.0 即 10000，保证高于早期的 0.1.0（code 1）
        versionCode = 10000
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "AURA_API_BASE_URL", "\"$auraApiBaseUrl\"")
        manifestPlaceholders["AMAP_KEY"] = amapKey
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = releaseStoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            if (hasReleaseSigning) signingConfig = signingConfigs.getByName("release")
            manifestPlaceholders["AMAP_KEY"] = amapKeyRelease
            isMinifyEnabled = true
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
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.navigation.compose)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.amap.location)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockwebserver)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
