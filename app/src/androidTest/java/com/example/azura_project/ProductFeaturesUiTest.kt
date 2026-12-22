package com.example.azura_project

// Menguji tampilan kondisi dan kekurangan produk serta pengosongan filter melalui tombol reset.

import android.content.Intent
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.azura_project.data.model.ProductFilters
import com.example.azura_project.ui.product.DetailActivity
import com.example.azura_project.ui.product.showProductFilters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProductFeaturesUiTest {
    @Test
    // Memastikan detail memakai kondisi/kekurangan barang dan tombol reset menghapus batas filter.
    fun detailDisplaysActualConditionAndDefectsAndFilterResetClearsConstraints() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val intent = Intent(context, DetailActivity::class.java).apply {
            putExtra(DetailActivity.EXTRA_TITLE, "Barang uji tampilan")
            putExtra(DetailActivity.EXTRA_DESC, "Deskripsi uji")
            putExtra(DetailActivity.EXTRA_CONDITION, "Bekas Baik")
            putExtra(DetailActivity.EXTRA_DEFECTS, "Goresan sisi kanan")
        }
        ActivityScenario.launch<DetailActivity>(intent).use { scenario ->
            onView(withId(R.id.txtDetailDesc)).check(matches(withText("Deskripsi uji")))
            onView(withId(R.id.txtCondition)).check(matches(withText("Kondisi: Bekas Baik")))
            onView(withId(R.id.txtDefects)).check(matches(withText("Catatan cacat: Goresan sisi kanan")))
            var result: ProductFilters? = null
            scenario.onActivity { activity ->
                showProductFilters(activity.layoutInflater, ProductFilters(100.0, 50.0), listOf("Bekas Baik")) { result = it }
            }
            onView(withText("Terapkan")).perform(click())
            onView(withId(R.id.editMaxPrice)).check(matches(hasErrorText("Harga maksimum harus ≥ minimum")))
            assertNull(result)
            onView(withText("Reset")).perform(click())
            assertEquals(ProductFilters(), result)
        }
    }
}
