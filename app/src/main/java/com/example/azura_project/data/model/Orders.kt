package com.example.azura_project.data.model

// Mendefinisikan data transaksi, aturan tombol berdasarkan peran, dan format informasi pesanan.

import com.google.gson.annotations.SerializedName
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// Menyimpan salinan transaksi dari server, termasuk pihak transaksi, harga, alamat, status, dan ID permintaan.
data class Order(
    val id: String,
    @SerializedName("barang_id") val productId: Long?,
    @SerializedName("pembeli_id") val buyerId: String,
    @SerializedName("penjual_id") val sellerId: String,
    @SerializedName("nama_barang") val productName: String,
    @SerializedName("harga") val price: BigDecimal,
    @SerializedName("nama_penerima") val recipient: String,
    @SerializedName("telepon") val phone: String,
    @SerializedName("alamat") val address: String,
    val status: String,
    val resi: String?,
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("request_id") val requestId: String
) {
    // Menentukan pilihan perubahan status berdasarkan posisi pengguna sebagai pembeli atau penjual dan status saat ini.
    fun actions(userId: String): List<String> = when (userId) {
        sellerId -> when (status) {
            "menunggu_konfirmasi" -> listOf("diproses", "dibatalkan")
            "diproses" -> listOf("dikirim", "dibatalkan")
            else -> emptyList()
        }
        buyerId -> when (status) {
            "menunggu_konfirmasi" -> listOf("dibatalkan")
            "dikirim" -> listOf("selesai")
            else -> emptyList()
        }
        else -> emptyList()
    }
    // Memeriksa apakah akun ini pembeli dari pesanan yang sudah selesai.
    fun canReview(userId: String) = buyerId == userId && status == "selesai"
}

// Menyimpan satu peristiwa perubahan status beserta waktu terjadinya.
data class OrderEvent(
    val id: String,
    @SerializedName("status_baru") val status: String,
    @SerializedName("created_at") val createdAt: String
)
// Menyimpan rating dan komentar pembeli untuk satu pesanan.
data class BuyerReview(
    val id: String,
    @SerializedName("pesanan_id") val orderId: String,
    val rating: Int,
    @SerializedName("komentar") val comment: String,
    @SerializedName("created_at") val createdAt: String
)
// Menyimpan hasil perhitungan rata-rata rating dan jumlah ulasan penjual.
data class SellerReputation(
    @SerializedName("penjual_id") val sellerId: String,
    @SerializedName("rating_rata_rata") val average: BigDecimal,
    @SerializedName("jumlah_ulasan") val count: Long
)
// Menyimpan isi notifikasi, pesanan terkait, dan waktu dibaca.
data class OrderNotification(
    val id: String,
    @SerializedName("pesanan_id") val orderId: String,
    @SerializedName("judul") val title: String,
    @SerializedName("isi") val message: String,
    @SerializedName("dibaca_at") val readAt: String?,
    @SerializedName("created_at") val createdAt: String
)
// Menyimpan informasi minimum barang yang diperlukan untuk memeriksa kelayakan checkout.
data class OrderProduct(
    val id: Long,
    @SerializedName("nama_barang") val name: String?,
    @SerializedName("harga") val price: BigDecimal?,
    @SerializedName("penjual_id") val sellerId: String?,
    val status: String?
) {
    // Memeriksa barang tersedia, harga positif, dan penjual berbeda dari pembeli sebelum checkout.
    fun canBuy(userId: String) = sellerId != null && sellerId != userId &&
        status?.trim()?.equals("Tersedia", true) == true && price != null && price > BigDecimal.ZERO
}

// Menyusun parameter RPC checkout; harga dan identitas pembeli ditentukan server.
data class CreateOrderRequest(
    @SerializedName("p_barang_id") val productId: Long,
    @SerializedName("p_request_id") val requestId: String,
    @SerializedName("p_nama_penerima") val recipient: String,
    @SerializedName("p_telepon") val phone: String,
    @SerializedName("p_alamat") val address: String
)
// Menyusun parameter RPC perubahan status dan resi opsional.
data class ChangeOrderStatus(
    @SerializedName("p_pesanan_id") val orderId: String,
    @SerializedName("p_status") val status: String,
    @SerializedName("p_resi") val resi: String? = null
)
// Menyusun parameter RPC untuk rating dan komentar pembeli.
data class SubmitReview(
    @SerializedName("p_pesanan_id") val orderId: String,
    @SerializedName("p_rating") val rating: Int,
    @SerializedName("p_komentar") val comment: String
)
// Menyusun parameter ID notifikasi yang akan ditandai dibaca.
data class ReadNotification(@SerializedName("p_notifikasi_id") val notificationId: String)

// Mengubah kode status database menjadi tulisan status yang mudah dibaca.
fun statusLabel(status: String) = when (status) {
    "menunggu_konfirmasi" -> "Menunggu konfirmasi"
    "diproses" -> "Diproses"
    "dikirim" -> "Dikirim"
    "selesai" -> "Selesai"
    "dibatalkan" -> "Dibatalkan"
    else -> "Status belum dikenal"
}
// Mengubah tujuan status menjadi label tindakan pada tombol.
fun actionLabel(status: String) = when (status) {
    "diproses" -> "Terima pesanan"
    "dikirim" -> "Kirim pesanan"
    "selesai" -> "Pesanan diterima"
    "dibatalkan" -> "Batalkan pesanan"
    else -> statusLabel(status)
}
// Memformat angka harga menjadi mata uang rupiah sesuai format Indonesia.
fun BigDecimal.rupiah(): String = NumberFormat.getCurrencyInstance(Locale("id", "ID")).format(this)
// Mengubah waktu server menjadi tanggal dan jam zona perangkat; memakai nilai asli jika format tidak dikenali.
fun orderTime(value: String): String = runCatching {
    OffsetDateTime.parse(value).atZoneSameInstant(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale("id", "ID")))
}.getOrDefault(value)
