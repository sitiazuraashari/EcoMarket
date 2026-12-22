package com.example.azura_project

// Menguji pemulihan checkout tertunda, penolakan produk tanpa ID, dan tampilan sesi kedaluwarsa.

import android.content.Intent
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.azura_project.data.api.RetrofitClient
import com.example.azura_project.data.model.CreateOrderRequest
import com.example.azura_project.data.repository.PendingOrderStore
import com.example.azura_project.ui.shopping.CheckoutActivity
import com.example.azura_project.ui.shopping.OrderListActivity
import org.hamcrest.Matchers.not
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class OrderRecoveryTest {
    // Memastikan permintaan tertunda bertahan saat penyimpanan dibuka ulang dan terpisah menurut akun serta produk.
    @Test fun pendingRequestSurvivesNewStoreAndIsIsolatedByAccountAndProduct() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val buyer = "test-${UUID.randomUUID()}"
        val request = CreateOrderRequest(4242L, UUID.randomUUID().toString(), "Uji", "08123", "Alamat uji")
        val store = PendingOrderStore(context)
        try {
            store.save(buyer, request)
            assertEquals(request, PendingOrderStore(context).load(buyer, 4242L))
            assertNull(store.load("another-$buyer", 4242L))
            assertNull(store.load(buyer, 4243L))
            store.clear(buyer, 4242L)
            assertNull(PendingOrderStore(context).load(buyer, 4242L))
        } finally { store.clear(buyer, 4242L) }
    }

    // Memastikan produk lama tanpa ID server tidak dapat dipesan hanya berdasarkan nama.
    @Test fun legacyProductCannotBeCheckedOutByGuessingItsName() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        ActivityScenario.launch<CheckoutActivity>(Intent(context, CheckoutActivity::class.java).apply {
            putExtra(CheckoutActivity.EXTRA_PRODUCT_NAME, "Barang lama tanpa ID")
        }).use {
            onView(withId(R.id.btnSubmitOrder)).check(matches(not(isEnabled())))
            onView(withId(R.id.txtCheckoutStatus)).check(matches(withSubstring("Buka ulang barang dari katalog")))
        }
    }

    // Memastikan sesi kedaluwarsa menampilkan kebutuhan login, bukan daftar kosong seolah permintaan berhasil.
    @Test fun ordersWithExpiredSessionShowLoginInsteadOfEmptySuccess() {
        RetrofitClient.clearSession()
        ActivityScenario.launch(OrderListActivity::class.java).use {
            onView(withId(R.id.btnLogin)).check(matches(isDisplayed()))
            onView(withId(R.id.statusMessage)).check(matches(withSubstring("Silakan login kembali")))
        }
    }
}
