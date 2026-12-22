// Top-level build file where you can add configuration options common to all sub-projects/modules.
// Mendaftarkan plugin yang tersedia untuk modul tanpa langsung menerapkannya di proyek akar.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.ksp) apply false
}