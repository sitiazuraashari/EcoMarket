// Mengaktifkan plugin yang dibutuhkan oleh konfigurasi Gradle ini.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.ksp)
}

// Mengatur identitas aplikasi, SDK Android, varian build, dan fitur pembangkitan kode.
android {
    namespace = "com.example.azura_project"
    // Menetapkan versi API Android yang tersedia saat kode dikompilasi.
    compileSdk {
        version = release(37)
    }

    // Menentukan ID aplikasi, batas versi Android, versi rilis, dan runner pengujian perangkat.
    defaultConfig {
        applicationId = "com.example.azura_project"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Mengatur perilaku varian build, termasuk penyusutan kode dan aturan ProGuard untuk rilis.
    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    // Mengaktifkan View Binding agar view XML dapat diakses melalui kelas binding bertipe.
    buildFeatures{
        viewBinding = true
    }
    // Menetapkan tingkat kompatibilitas bahasa dan bytecode Java.
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

// Mendaftarkan library yang dipakai kode aplikasi dan pengujian.
dependencies {
    // Menyediakan komponen activity dan ekstensi Kotlin untuk pengembangan layar Android.
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    implementation("androidx.gridlayout:gridlayout:1.0.0")
    implementation("androidx.viewpager2:viewpager2:1.0.0")
    implementation("com.tbuonomo:dotsindicator:5.0")
    // Memuat gambar produk dari URL atau URI beserta placeholder dan penanganan gagal.
    implementation("com.github.bumptech.glide:glide:4.16.0")

    // Menyediakan klien API HTTP dan konversi JSON untuk berkomunikasi dengan Supabase.
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")


    // Room Database
    val roomVersion = "2.8.5"
    // Menyediakan database lokal Room untuk keranjang, favorit, dan riwayat lama.
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    // Menghasilkan implementasi entity dan DAO Room pada saat build.
    ksp("androidx.room:room-compiler:$roomVersion")

    // Menyediakan framework uji unit yang dijalankan tanpa perangkat Android.
    testImplementation(libs.junit)
    // Menyediakan framework pengujian yang dijalankan di perangkat atau emulator Android.
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}