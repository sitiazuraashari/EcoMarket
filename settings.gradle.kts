// Menentukan repositori tempat Gradle mencari plugin pembangunan proyek.
pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
// Mengaktifkan plugin yang dibutuhkan oleh konfigurasi Gradle ini.
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
// Menetapkan repositori library bersama dan aturan agar modul memakai sumber dependensi yang konsisten.
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}

// Menentukan nama proyek yang tampil di Gradle dan Android Studio.
rootProject.name = "Azura_Project"
// Mendaftarkan modul app sebagai bagian proyek yang ikut dibangun.
include(":app")
