package com.example.azura_project

// Menguji alur layar transaksi menggunakan respons API tiruan agar tidak membuat pesanan sungguhan.

import android.content.Intent
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.azura_project.data.api.OrderApiService
import com.example.azura_project.data.model.*
import com.example.azura_project.data.repository.*
import com.example.azura_project.ui.shopping.*
import org.hamcrest.Matchers.not
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import retrofit2.Response
import java.io.IOException
import java.lang.reflect.Proxy
import java.math.BigDecimal
import java.util.UUID
import kotlin.coroutines.Continuation
import kotlin.coroutines.intrinsics.COROUTINE_SUSPENDED

@RunWith(AndroidJUnit4::class)
class OrdersUiTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val buyer = "ui-test-${UUID.randomUUID()}"
    private var actor = buyer
    private var failCreate = false
    private val created = mutableListOf<CreateOrderRequest>()
    private var state = "menunggu_konfirmasi"
    private var review: BuyerReview? = null
    private var read = false
    private val order get() = Order("order-ui", 424242, buyer, "seller", "Tas uji", BigDecimal("150000"),
        "Pembeli Uji", "08123", "Alamat uji", state, null, "2026-12-22T01:00:00Z", "request-ui")

    // Memasang repository dan respons API tiruan sebagai sumber data layar selama pengujian.
    @Before fun installFakeApi() {
        val api = Proxy.newProxyInstance(OrderApiService::class.java.classLoader, arrayOf(OrderApiService::class.java)) { _, method, arguments ->
            val args = arguments ?: emptyArray()
            when (method.name) {
                "product" -> Response.success(listOf(OrderProduct(424242, "Tas uji", BigDecimal("150000"), "seller", "Tersedia")))
                "create" -> {
                    created.add(args[1] as CreateOrderRequest)
                    if (failCreate) {
                        @Suppress("UNCHECKED_CAST")
                        val continuation = args.last() as Continuation<Any?>
                        continuation.resumeWith(Result.failure(IOException("Simulated lost response")))
                        COROUTINE_SUSPENDED
                    } else Response.success("order-ui")
                }
                "orders" -> Response.success(if (args[7] == null || args[7] == "eq.$state") listOf(order) else emptyList())
                "events" -> Response.success(listOf(OrderEvent("event", state, "2026-12-22T01:00:00Z")))
                "reviews" -> Response.success(listOfNotNull(review))
                "reputation" -> Response.success(if (review == null) emptyList() else listOf(SellerReputation("seller", BigDecimal("5.00"), 1)))
                "notifications" -> Response.success(listOf(OrderNotification("notification-ui", "order-ui", "Pesanan baru", "Pesanan menunggu konfirmasi.",
                    if (read) "2026-12-22T02:00:00Z" else null, "2026-12-22T01:00:00Z")))
                "changeStatus" -> { state = (args[1] as ChangeOrderStatus).status; Response.success(Unit) }
                "review" -> {
                    val request = args[1] as SubmitReview
                    review = BuyerReview("review-ui", request.orderId, request.rating, request.comment, "2026-12-22T02:00:00Z")
                    Response.success("review-ui")
                }
                "markRead" -> { read = true; Response.success(Unit) }
                else -> error("Unexpected API method: ${method.name}")
            }
        } as OrderApiService
        OrderRepository.testOverride = OrderRepository(api, { OrderSession(actor, "local-test-token") }, { actor })
    }
    // Mengembalikan pengganti repository dan membersihkan keadaan setelah pengujian.
    @After fun cleanup() {
        OrderRepository.testOverride = null
        PendingOrderStore(context).clear(buyer, 424242)
    }

    // Menyimpan tangkapan layar sebagai bukti hasil pengujian tampilan.
    private fun capture(name: String) {
        InstrumentationRegistry.getInstrumentation().uiAutomation.waitForIdle(500, 5000)
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        java.io.File(context.getExternalFilesDir(null), name).outputStream().use {
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
        bitmap.recycle()
    }

    // Memastikan checkout yang kehilangan respons tetap memulihkan isian terkunci dan ID permintaan yang sama.
    @Test fun lostCheckoutResponseRestoresLockedPayloadAndSameRequestAfterRecreation() {
        failCreate = true
        ActivityScenario.launch<CheckoutActivity>(Intent(context, CheckoutActivity::class.java).apply {
            putExtra(CheckoutActivity.EXTRA_PRODUCT_ID, 424242L)
            putExtra(CheckoutActivity.EXTRA_PRODUCT_NAME, "Tas uji")
        }).use { scenario ->
            onView(withId(R.id.editFullName)).perform(scrollTo(), replaceText("Pembeli Uji"))
            onView(withId(R.id.editPhone)).perform(scrollTo(), replaceText("08123"))
            onView(withId(R.id.editAddress)).perform(scrollTo(), replaceText("Alamat uji"), closeSoftKeyboard())
            onView(withId(R.id.btnSubmitOrder)).perform(scrollTo(), click())
            onView(withId(R.id.txtCheckoutStatus)).check(matches(withSubstring("Koneksi terputus")))
            onView(withId(R.id.editFullName)).check(matches(not(isEnabled())))
            scenario.recreate()
            onView(withId(R.id.editFullName)).check(matches(withText("Pembeli Uji")))
            onView(withId(R.id.btnSubmitOrder)).perform(scrollTo(), click())
            assertEquals(2, created.size)
            assertEquals(created[0], created[1])
            assertEquals(created[0], PendingOrderStore(context).load(buyer, 424242))
        }
    }

    // Memastikan penjual dapat menerima dan mengirim pesanan melalui tindakan yang tersedia.
    @Test fun sellerCanProcessAndShipOrderUsingServerActions() {
        actor = "seller"
        ActivityScenario.launch<OrderDetailActivity>(OrderDetailActivity.intent(context, "order-ui")).use {
            onView(withText("Tas uji")).check(matches(isDisplayed()))
            capture("order-detail.png")
            onView(withText("Terima pesanan")).perform(click())
            onView(withText("Konfirmasi")).perform(click())
            onView(withText("Kirim pesanan")).perform(click())
            onView(withText("Konfirmasi")).perform(click())
            assertEquals("dikirim", state)
        }
    }

    // Memastikan pembelian selesai bisa diberi ulasan dan reputasi menampilkan rating dari data API.
    @Test fun completedPurchaseCanBeReviewedAndReputationShowsRealRating() {
        state = "selesai"
        ActivityScenario.launch<OrderDetailActivity>(OrderDetailActivity.intent(context, "order-ui")).use {
            onView(withText("Beri ulasan")).perform(click())
            capture("review-dialog.png")
            onView(withHint("Ceritakan pengalamanmu (opsional)")).perform(replaceText("Barang sesuai deskripsi"), closeSoftKeyboard())
            onView(withText("Kirim ulasan")).perform(click())
            onView(withText("Ulasan pembeli")).perform(scrollTo()).check(matches(isDisplayed()))
            assertEquals("Barang sesuai deskripsi", review?.comment)
        }
        ActivityScenario.launch<SellerReviewsActivity>(SellerReviewsActivity.intent(context, "seller")).use {
            onView(withText("5.0")).check(matches(isDisplayed()))
            onView(withText("Barang sesuai deskripsi")).check(matches(isDisplayed()))
            capture("seller-reputation.png")
        }
    }

    // Memastikan menekan notifikasi menandainya dibaca dan membuka pesanan terkait.
    @Test fun unreadNotificationOpensItsOrderAndMarksItRead() {
        ActivityScenario.launch(NotificationsActivity::class.java).use {
            onView(withText("Pesanan baru")).check(matches(isDisplayed()))
            capture("order-notifications.png")
            onView(withText("Pesanan baru")).perform(click())
            onView(withId(R.id.screenTitle)).check(matches(withText("Detail pesanan")))
            assertTrue(read)
            androidx.test.espresso.Espresso.pressBack()
            onView(withText("Pesanan baru")).check(matches(isDisplayed()))
        }
    }

    // Memastikan pilihan status tetap ada setelah layar dibuat ulang dan hasil kosong dijelaskan.
    @Test fun orderStatusFilterSurvivesRecreationAndShowsEmptyState() {
        ActivityScenario.launch(OrderListActivity::class.java).use { scenario ->
            onView(withText("Tas uji")).check(matches(isDisplayed()))
            capture("order-list.png")
            onView(withText("Dikirim")).perform(scrollTo(), click())
            onView(withText("Belum ada pesanan di sini")).check(matches(isDisplayed()))
            scenario.recreate()
            onView(withText("Dikirim")).check(matches(isSelected()))
            onView(withText("Belum ada pesanan di sini")).check(matches(isDisplayed()))
            onView(withText("Semua")).perform(scrollTo(), click())
            onView(withText("Tas uji")).check(matches(isDisplayed()))
            onView(withText("Lihat detail")).perform(scrollTo(), click())
            onView(withId(R.id.screenTitle)).check(matches(withText("Detail pesanan")))
        }
    }
}
