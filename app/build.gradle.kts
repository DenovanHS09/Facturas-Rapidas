import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.kapt")
}

val releaseVersionName = providers.gradleProperty("releaseVersion").orElse("0.3.0").get()
val releaseVersionParts = releaseVersionName.substringBefore("-").split(".").map { it.toIntOrNull() ?: 0 }
require(releaseVersionParts.size == 3) { "releaseVersion debe usar MAJOR.MINOR.PATCH" }
val releaseVersionCode = releaseVersionParts[0] * 1_000_000 + releaseVersionParts[1] * 1_000 + releaseVersionParts[2]



val generatedIbmPlexRes = layout.buildDirectory.dir("generated/res/ibmPlex")
val generatedIbmPlexAssets = layout.buildDirectory.dir("generated/assets/ibmPlex")
val ibmPlexFontFiles = mapOf(
    "IBMPlexSans-Regular.ttf.b64" to "ibm_plex_sans_regular.ttf",
    "IBMPlexSans-Medium.ttf.b64" to "ibm_plex_sans_medium.ttf",
    "IBMPlexSans-SemiBold.ttf.b64" to "ibm_plex_sans_semibold.ttf",
    "IBMPlexMono-Regular.ttf.b64" to "ibm_plex_mono_regular.ttf"
)
val decodeIbmPlexFonts = tasks.register("decodeIbmPlexFonts") {
    val fontSourceDir = rootProject.file("fonts")
    inputs.files(ibmPlexFontFiles.keys.map { fontSourceDir.resolve(it) } + fontSourceDir.resolve("OFL.txt"))
    outputs.dir(generatedIbmPlexRes)
    outputs.dir(generatedIbmPlexAssets)
    doLast {
        val fontDir = generatedIbmPlexRes.get().dir("font").asFile
        fontDir.mkdirs()
        ibmPlexFontFiles.forEach { (encodedName, outputName) ->
            val encodedFile = fontSourceDir.resolve(encodedName)
            check(encodedFile.isFile) { "No se encontró la fuente requerida: ${encodedFile.absolutePath}" }
            val decoded = Base64.getMimeDecoder().decode(encodedFile.readText())
            fontDir.resolve(outputName).writeBytes(decoded)
        }
        val assetsDir = generatedIbmPlexAssets.get().dir("licenses").asFile
        assetsDir.mkdirs()
        fontSourceDir.resolve("OFL.txt").copyTo(assetsDir.resolve("IBM-Plex-OFL.txt"), overwrite = true)
    }
}

android {
    buildFeatures {
        buildConfig = true
    }

    sourceSets.getByName("main").res.srcDir(generatedIbmPlexRes)
    sourceSets.getByName("main").assets.srcDir(generatedIbmPlexAssets)

    namespace = "com.empa.facturasrapidas"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.empa.facturasrapidas"
        minSdk = 23
        targetSdk = 35
        versionCode = releaseVersionCode
        versionName = releaseVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    val releaseStorePath = System.getenv("ANDROID_KEYSTORE_PATH")
    val releaseStorePassword = System.getenv("ANDROID_STORE_PASSWORD")
    val releaseKeyAlias = System.getenv("ANDROID_KEY_ALIAS")
    val releaseKeyPassword = System.getenv("ANDROID_KEY_PASSWORD")
    val hasStableReleaseKey = !releaseStorePath.isNullOrBlank() &&
        !releaseStorePassword.isNullOrBlank() &&
        !releaseKeyAlias.isNullOrBlank() &&
        !releaseKeyPassword.isNullOrBlank()

    signingConfigs {
        create("release") {
            if (hasStableReleaseKey) {
                storeFile = file(releaseStorePath!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            // Las versiones distribuibles usan siempre la clave privada estable guardada en Actions.
            // Sin ella, la compilación local conserva la firma debug y no debe publicarse como actualización.
            signingConfig = if (hasStableReleaseKey) signingConfigs.getByName("release")
                else signingConfigs.getByName("debug")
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

    kotlinOptions {
        jvmTarget = "17"
    }

    kapt {
        correctErrorTypes = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

tasks.named("preBuild").configure { dependsOn(decodeIbmPlexFonts) }

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    kapt("androidx.room:room-compiler:2.6.1")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
