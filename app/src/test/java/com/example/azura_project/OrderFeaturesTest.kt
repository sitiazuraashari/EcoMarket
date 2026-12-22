package com.example.azura_project

// Menguji aturan transaksi, isi permintaan API, pergantian sesi, penanganan error, dan pemetaan JSON.

import com.example.azura_project.data.api.OrderApiService
import com.example.azura_project.data.model.*
import com.example.azura_project.data.repository.*
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.math.BigDecimal
import java.net.InetSocketAddress

class OrderFeaturesTest {
    private val order = Order("order", 1, "buyer", "seller", "Tas", BigDecimal("10000"),
        "Nama", "08", "Alamat", "menunggu_konfirmasi", null, "2026-12-22T01:00:00Z", "request")

    // Memastikan pilihan perubahan status sesuai peran pembeli dan penjual.
    @Test fun actionsMatchBuyerAndSellerTransitions() {
        assertEquals(listOf("dibatalkan"), order.actions("buyer"))
        assertEquals(listOf("diproses", "dibatalkan"), order.actions("seller"))
        assertTrue(order.actions("stranger").isEmpty())
        assertEquals(listOf("dikirim", "dibatalkan"), order.copy(status = "diproses").actions("seller"))
        assertTrue(order.copy(status = "diproses").actions("buyer").isEmpty())
        assertEquals(listOf("selesai"), order.copy(status = "dikirim").actions("buyer"))
        assertTrue(order.copy(status = "dikirim").actions("seller").isEmpty())
        for (status in listOf("selesai", "dibatalkan", "unknown")) {
            assertTrue(order.copy(status = status).actions("buyer").isEmpty())
            assertTrue(order.copy(status = status).actions("seller").isEmpty())
        }
        assertFalse(order.canReview("buyer"))
        assertTrue(order.copy(status = "selesai").canReview("buyer"))
        assertFalse(order.copy(status = "selesai").canReview("seller"))
    }

    // Memastikan checkout mensyaratkan barang tersedia, harga sah, dan penjual berbeda.
    @Test fun productRequiresAvailableStatusValidPriceAndDifferentSeller() {
        val product = OrderProduct(1, "Tas", BigDecimal("100"), "seller", " Tersedia ")
        assertTrue(product.canBuy("buyer"))
        assertFalse(product.canBuy("seller"))
        assertFalse(product.copy(price = BigDecimal.ZERO).canBuy("buyer"))
        assertFalse(product.copy(sellerId = null).canBuy("buyer"))
        assertFalse(product.copy(status = "Terjual").canBuy("buyer"))
    }

    // Mencatat isi permintaan HTTP agar pengujian dapat memeriksa method, header, dan payload.
    private data class Request(val path: String, val query: String?, val method: String,
        val auth: String?, val readSchema: String?, val writeSchema: String?, val body: String)
    // Menjalankan skenario memakai server HTTP lokal tiruan dan menutupnya setelah selesai.
    private fun withApi(code: Int = 200, response: String = "[]", work: (OrderApiService, MutableList<Request>) -> Unit) {
        val requests = java.util.Collections.synchronizedList(mutableListOf<Request>())
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            requests.add(Request(exchange.requestURI.path, exchange.requestURI.rawQuery, exchange.requestMethod,
                exchange.requestHeaders.getFirst("Authorization"), exchange.requestHeaders.getFirst("Accept-Profile"),
                exchange.requestHeaders.getFirst("Content-Profile"), exchange.requestBody.bufferedReader().readText()))
            val bytes = response.toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(code, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        try {
            val api = Retrofit.Builder().baseUrl("http://127.0.0.1:${server.address.port}/rest/v1/")
                .addConverterFactory(GsonConverterFactory.create()).build().create(OrderApiService::class.java)
            work(api, requests)
        } finally { server.stop(0) }
    }
    // Membuat repository pengujian dengan API dan sumber sesi yang dapat dikendalikan.
    private fun repository(api: OrderApiService, current: () -> String? = { "buyer" }) =
        OrderRepository(api, { OrderSession("buyer", "test-token") }, current)

    // Memastikan checkout memakai RPC, schema, token, dan ID tetap tanpa menetapkan harga atau identitas dari klien.
    @Test fun checkoutUsesRpcSchemaTokenAndStableRequestWithoutClientPriceOrIdentity() {
        withApi(response = "\"returned-order\"") { api, requests -> runBlocking {
            val request = CreateOrderRequest(42, "stable-request", "Nama", "08", "Alamat")
            val repo = repository(api)
            assertEquals("returned-order", repo.create(request))
            assertEquals("returned-order", repo.create(request))
            assertEquals(requests[0].body, requests[1].body)
            val sent = requests[0]
            assertEquals("/rest/v1/rpc/buat_pesanan", sent.path)
            assertEquals("POST", sent.method)
            assertEquals("mobile", sent.writeSchema)
            assertEquals("Bearer test-token", sent.auth)
            val body = JsonParser.parseString(sent.body).asJsonObject
            assertEquals(setOf("p_barang_id", "p_request_id", "p_nama_penerima", "p_telepon", "p_alamat"), body.keySet())
            assertEquals(42, body["p_barang_id"].asInt)
        } }
    }

    // Memastikan parameter daftar mengikuti akun, peran, status belum dibaca, dan halaman data.
    @Test fun listQueriesScopeUserRoleUnreadAndPagination() {
        withApi { api, requests -> runBlocking {
            val repo = repository(api)
            repo.orders(false, 30, "dikirim"); repo.orders(true); repo.notifications(true)
            assertTrue(requests[0].query!!.contains("pembeli_id=eq.buyer"))
            assertTrue(requests[0].query!!.contains("offset=30"))
            assertTrue(requests[0].query!!.contains("status=eq.dikirim"))
            assertFalse(requests[1].query!!.contains("status="))
            assertFalse(requests[0].query!!.contains("penjual_id"))
            assertTrue(requests[1].query!!.contains("penjual_id=eq.buyer"))
            assertTrue(requests[2].query!!.contains("penerima_id=eq.buyer"))
            assertTrue(requests[2].query!!.contains("dibaca_at=is.null"))
            requests.forEach { assertEquals("mobile", it.readSchema) }
        } }
    }

    // Memastikan respons akun lama ditolak setelah sesi pengguna berganti.
    @Test fun sessionChangeDiscardsPreviousAccountsResponse() {
        withApi { api, _ -> runBlocking {
            try { repository(api) { "different-account" }.orders(false); fail("Expected session failure") }
            catch (_: OrderLoginRequired) { }
        } }
    }

    // Memastikan penolakan server dibedakan dari kegagalan yang hasil akhirnya belum pasti.
    @Test fun errorsDistinguishRejectedRequestsAndUnknownServerResults() {
        withApi(400, """{"code":"P0001","message":"Barang sudah dipesan atau terjual"}""") { api, _ -> runBlocking {
            try { repository(api).create(CreateOrderRequest(1, "id", "Nama", "08", "Alamat")); fail("Expected rejection") }
            catch (e: OrderApiException) { assertTrue(e.definitelyRejected); assertEquals("Barang sudah dipesan atau terjual", e.message) }
        } }
        assertFalse(OrderApiException(500, "error").definitelyRejected)
        assertFalse(OrderApiException(408, "timeout").definitelyRejected)
        assertFalse(OrderApiException(429, "rate limit").definitelyRejected)
    }

    // Memastikan JSON nama kolom database dipetakan dengan harga presisi dan keadaan belum dibaca.
    @Test fun snakeCaseDataKeepsExactMoneyAndUnreadState() {
        val parsed = Gson().fromJson("""{"id":"n","pesanan_id":"o","judul":"Pesanan","isi":"Baru","dibaca_at":null,"created_at":"2026-12-22T01:00:00+00:00"}""", OrderNotification::class.java)
        assertEquals("o", parsed.orderId); assertNull(parsed.readAt)
        val rep = Gson().fromJson("""{"penjual_id":"s","rating_rata_rata":4.50,"jumlah_ulasan":2}""", SellerReputation::class.java)
        assertEquals(BigDecimal("4.50"), rep.average); assertEquals(2L, rep.count)
    }
}
