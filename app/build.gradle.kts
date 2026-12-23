
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Version components live in local.properties (git-ignored) as:
//   konamiku.ver.major = 0
//   konamiku.ver.minor = 0
// Each value must be a single digit 0-9; invalid or missing values fall
// back to 0. Priority: Gradle properties (-P / ORG_GRADLE_PROJECT_*) >
// local.properties, so CI can pass -Pkonamiku.ver.major=... without
// touching the workspace.
val localProps = Properties().apply {
    val f = project.rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

fun readBuildProperty(name: String): String? {
    (project.findProperty(name) as? String)?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
    return localProps.getProperty(name)?.trim()?.takeIf { it.isNotEmpty() }
}

fun normalizeVerDigit(raw: String?): String {
    val value = raw?.trim().orEmpty()
    return if (value.length == 1 && value[0] in '0'..'9') value else "0"
}

val vMajor = normalizeVerDigit(readBuildProperty("konamiku.ver.major"))
val vMinor = normalizeVerDigit(readBuildProperty("konamiku.ver.minor"))

val dateTag = SimpleDateFormat("yyMM").format(Date())
val dateDotTag = SimpleDateFormat("yy.MM").format(Date())

val finalCode = "${dateTag}${vMajor}${vMinor}"
val finalName = "${dateDotTag}.${vMajor}.${vMinor}"

// LSPosed only refreshes a module when the version code changes. Release keeps
// the stable date-based code; every debug build gets a monotonically increasing
// epoch-seconds code so installing the same branch twice still reloads the hook.
val releaseVersionCode = finalCode.toInt()
val releaseVersionName = finalName
val debugVersionCode = (System.currentTimeMillis() / 1000).toInt()
val debugVersionName = "${finalName}-debug"

println("[Konamiku Version] release=$releaseVersionName($releaseVersionCode) | " +
        "debug=$debugVersionName($debugVersionCode)")

val releaseKeystorePath = System.getenv("KEYSTORE_FILE")?.trim()?.takeIf { it.isNotEmpty() }
val releaseKeystoreFile = releaseKeystorePath?.let { file(it) }
val releaseKeystorePassword = System.getenv("KEYSTORE_PASSWORD")
val releaseKeyAlias = System.getenv("KEY_ALIAS")
val releaseKeyPassword = System.getenv("KEY_PASSWORD")
val hasReleaseSigning = releaseKeystoreFile?.isFile == true &&
        !releaseKeystorePassword.isNullOrBlank() &&
        !releaseKeyAlias.isNullOrBlank() &&
        !releaseKeyPassword.isNullOrBlank()
if (hasReleaseSigning) {
    println("[Konamiku Signing] release signing enabled")
}

android {
    namespace  = "org.cf0x.konamiku"

    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "org.cf0x.konamiku"
        minSdk        = 31
        targetSdk     = 37
        versionCode = releaseVersionCode
        versionName = releaseVersionName

        // Debug builds override the APK versionCode with epoch seconds so
        // LSPosed reloads the module on every install. The update checker must
        // still compare against the real release version, otherwise every
        // published update (~26xxxx) looks older than the debug build.
        buildConfigField("long", "LOGICAL_VERSION_CODE", "${releaseVersionCode}L")

        ndk {
            abiFilters.add("arm64-v8a")
        }
    }

    signingConfigs {
        if (hasReleaseSigning) {
            val keystoreFile = requireNotNull(releaseKeystoreFile)
            val keystorePassword = requireNotNull(releaseKeystorePassword)
            val keystoreAlias = requireNotNull(releaseKeyAlias)
            val keystoreKeyPassword = requireNotNull(releaseKeyPassword)
            create("release") {
                storeFile = keystoreFile
                storePassword = keystorePassword
                keyAlias = keystoreAlias
                keyPassword = keystoreKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "**/kotlin/**"
            excludes += "**/kotlinx/**"
            excludes += "**/META-INF/*.kotlin_module"
        }
    }

    buildFeatures {
        compose = true
        buildConfig  = true
        prefab = true
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
    externalNativeBuild {
        cmake {
            path = file("src/main/jni/CMakeLists.txt")
        }
    }
    ndkVersion = "30.0.16248370"
    buildToolsVersion = "37.0.0"
}

// AGP 9 removed versionCode/versionName from BuildType, so set them per output.
// Debug uses epoch seconds; release keeps the stable date-based numbers above.
androidComponents {
    onVariants { variant ->
        val isRelease = variant.buildType == "release"
        variant.outputs.forEach { output ->
            output.versionCode.set(if (isRelease) releaseVersionCode else debugVersionCode)
            output.versionName.set(if (isRelease) releaseVersionName else debugVersionName)
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.material.icons)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.material3)
    implementation(libs.coui)
    implementation(libs.coui.material3)
    implementation(libs.coui.icons)
    implementation(libs.lucide.icons)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.datastore)
    implementation(libs.androidx.work.runtime.ktx)

    implementation(libs.kotlinx.serialization.json)

    implementation(libs.material.kolor)
    implementation(libs.androidx.appcompat)

    compileOnly(libs.libxposed.api)
    implementation(libs.libxposed.service)

    implementation(libs.hiddenapibypass)
    implementation(libs.shadowhook)
    implementation(libs.dexkit)

    testImplementation(kotlin("test"))
    testImplementation(kotlin("test-junit"))
}