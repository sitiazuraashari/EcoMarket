package com.example.azura_project

// Contoh uji unit sederhana untuk memastikan lingkungan JUnit dapat menjalankan pengujian.

import org.junit.Test

import org.junit.Assert.*

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
    @Test
    // Memastikan penjumlahan sederhana menghasilkan nilai yang diharapkan sebagai contoh JUnit.
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }
}