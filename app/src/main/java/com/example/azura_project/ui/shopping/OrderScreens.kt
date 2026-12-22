package com.example.azura_project.ui.shopping

// Mengatur layar daftar/detail pesanan, notifikasi dalam aplikasi, serta ulasan dan reputasi penjual.

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.RatingBar
import android.widget.Toast
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.azura_project.R
import com.example.azura_project.data.model.*
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

// Menampilkan pesanan pembelian atau penjualan dengan filter status dan pemuatan bertahap.
class OrderListActivity : CommerceActivity() {
    override val heading = "Pesanan saya"
    private var selling = false
    private var selectedStatus = 0
    private val statuses = listOf(null, "menunggu_konfirmasi", "diproses", "dikirim", "selesai", "dibatalkan")
    private val labels = listOf("Semua", "Menunggu", "Diproses", "Dikirim", "Selesai", "Dibatalkan")
    private val orders = mutableListOf<Order>()
    private var more = false

    // Menyiapkan keadaan awal layar, tampilan, dan tindakan pengguna ketika komponen dibuat.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        selling = savedInstanceState?.getBoolean("selling") ?: false
        selectedStatus = (savedInstanceState?.getInt("status") ?: 0).coerceIn(statuses.indices)
        controls()
    }
    // Menyimpan pilihan layar ke Bundle agar dapat dipulihkan saat activity atau fragment dibuat ulang.
    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("selling", selling); outState.putInt("status", selectedStatus)
        super.onSaveInstanceState(outState)
    }
    // Menyusun pilihan tab atau filter dan memuat ulang data saat pilihan berubah.
    private fun controls() {
        subtitle(if (selling) "Kelola pesanan masuk dan pengiriman barangmu." else "Pantau pembelianmu sampai barang diterima.")
        tabs(listOf("Pembelian", "Penjualan"), if (selling) 1 else 0) {
            selling = it == 1
            orders.clear(); screen.content.removeAllViews(); controls(); fetch(false)
        }
        screen.filterScroll.visibility = View.VISIBLE
        screen.statusFilters.removeAllViews()
        labels.forEachIndexed { index, label ->
            val chip = screen.statusFilters.button(label, secondary = index != selectedStatus, compact = true) {
                selectedStatus = index
                orders.clear(); screen.content.removeAllViews(); controls(); fetch(false)
            }
            chip.isSelected = index == selectedStatus
            chip.strokeColor = android.content.res.ColorStateList.valueOf(color(R.color.commerce_line))
            chip.layoutParams = LinearLayout.LayoutParams(-2, -2).apply { marginEnd = dp(8) }
            if (index == selectedStatus) chip.post { screen.filterScroll.scrollTo(chip.left - dp(16), 0) }
        }
    }
    // Memuat ulang data layar yang sedang ditampilkan.
    override fun reload() { if (!busy) fetch(false) }
    // Mengambil 30 pesanan sesuai tab/status, menggabungkan halaman tanpa duplikasi, lalu memperbarui kartu.
    private fun fetch(append: Boolean): Unit = task {
        val page = repo.orders(selling, if (append) orders.size else 0, statuses[selectedStatus])
        if (!append) orders.clear()
        orders.addAll(page.filter { item -> orders.none { it.id == item.id } })
        more = page.size == 30
        render()
    }
    // Menyusun kartu daftar pesanan, keterangan kosong, dan tombol muat data berikutnya.
    private fun render() {
        screen.content.removeAllViews()
        if (orders.isEmpty()) emptyState(
            if (selectedStatus == 0) { if (selling) "Belum ada pesanan masuk" else "Belum ada pembelian" }
            else "Belum ada pesanan di sini",
            if (selectedStatus != 0) "Pesanan dengan status ini akan muncul di sini. Cek tab Semua untuk melihat pesanan lainnya."
            else if (selling) "Saat barangmu dipesan, kamu bisa menerima dan mengatur pengirimannya di sini."
            else "Pesanan dari barang yang kamu beli akan muncul di sini.",
            R.drawable.ic_order_package
        )
        orders.forEach { order ->
            card {
                row {
                    addView(text(if (selling) "Pesanan masuk" else "Pembelian", 12f, true), LinearLayout.LayoutParams(0, -2, 1f))
                    badge(order.status)
                }
                gap(16)
                productSummary(order)
                gap(12)
                line(statusHint(order.status, selling), size = 12f, tint = R.color.commerce_muted)
                row {
                    addView(text(orderTime(order.createdAt), 10f, tint = R.color.commerce_muted),
                        LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(8) })
                    button("Lihat detail", secondary = true, compact = true) {
                        startActivity(OrderDetailActivity.intent(this@OrderListActivity, order.id))
                    }
                }
            }
        }
        if (more) screen.content.button("Muat pesanan lainnya", true) { fetch(true) }
        screen.content.link("Lihat riwayat pembelian lama  ›") { startActivity(Intent(this, HistoryActivity::class.java)) }
    }
}

// Memberikan petunjuk tindakan berdasarkan status pesanan dan peran pembeli atau penjual.
private fun statusHint(status: String, selling: Boolean) = when (status) {
    "menunggu_konfirmasi" -> if (selling) "Terima pesanan untuk mulai menyiapkan barang." else "Menunggu penjual menerima pesananmu."
    "diproses" -> if (selling) "Siapkan barang, lalu konfirmasi pengiriman." else "Penjual sedang menyiapkan barangmu."
    "dikirim" -> if (selling) "Menunggu pembeli mengonfirmasi barang diterima." else "Barang sudah dikirim. Konfirmasi setelah kamu menerimanya."
    "selesai" -> if (selling) "Pembeli sudah menerima barang. Terima kasih!" else "Barang sudah diterima. Bagikan pengalamanmu lewat ulasan."
    "dibatalkan" -> "Pesanan ini telah dibatalkan."
    else -> "Muat ulang untuk melihat perkembangan pesanan."
}

// Menampilkan informasi pesanan, riwayat status, dan aksi yang sesuai untuk akun aktif.
class OrderDetailActivity : CommerceActivity() {
    override val heading = "Detail pesanan"
    private val orderId get() = intent.getStringExtra("order_id").orEmpty()
    // Menyediakan konstanta atau fungsi bersama yang dapat diakses tanpa membuat objek kelas.
    companion object {
        // Membuka detail pesanan dengan membawa ID pesanan.
        fun intent(context: Context, id: String) = Intent(context, OrderDetailActivity::class.java).putExtra("order_id", id)
    }
    // Memuat ulang data layar yang sedang ditampilkan.
    override fun reload() = task { loadOrder() }
    // Mengambil pesanan, riwayat, dan ulasan lalu menampilkan rincian serta tindakan yang tersedia bagi akun aktif.
    private suspend fun loadOrder() {
        val user = repo.userId()
        val order = repo.order(orderId)
        val events = repo.events(orderId)
        val review = repo.orderReview(orderId)
        val selling = order.sellerId == user
        screen.content.removeAllViews()
        screen.bottomActions.removeAllViews()
        screen.bottomActions.visibility = View.GONE
        card(R.color.commerce_soft) {
            row {
                icon(R.drawable.ic_order_package)
                column {
                    line(statusLabel(order.status), true, 18f, R.color.forest_leaf)
                    line(statusHint(order.status, selling), size = 12f, tint = R.color.commerce_muted)
                }
            }
        }
        card {
            line(if (selling) "Barang yang dipesan" else "Barang pesananmu", true, 14f)
            gap(8)
            productSummary(order)
        }
        card {
            line("Alamat pengiriman", true, 15f)
            gap(4)
            line(order.recipient, true)
            line(order.phone, size = 13f, tint = R.color.commerce_muted)
            line(order.address, size = 13f, tint = R.color.commerce_muted)
            if (!order.resi.isNullOrBlank()) {
                divider()
                line("Nomor resi", size = 12f, tint = R.color.commerce_muted)
                line(order.resi, true).setTextIsSelectable(true)
            } else if (order.status == "dikirim") {
                gap(8); line("Penjual belum menambahkan nomor resi.", size = 12f, tint = R.color.commerce_muted)
            }
        }
        card {
            line("Perjalanan pesanan", true, 15f)
            gap(8)
            if (events.isEmpty()) line("Riwayat status belum tersedia.", tint = R.color.commerce_muted)
            events.asReversed().forEachIndexed { index, event ->
                row {
                    val marker = text(if (index == 0) "●" else "○", 18f, tint = if (index == 0) R.color.forest_leaf else R.color.commerce_muted)
                    addView(marker, LinearLayout.LayoutParams(dp(28), -2))
                    column {
                        line(statusLabel(event.status), index == 0, 13f)
                        line(orderTime(event.createdAt), size = 11f, tint = R.color.commerce_muted)
                    }
                }
                if (index != events.lastIndex) gap(8)
            }
        }
        if (review != null) card {
            line("Ulasan pembeli", true, 15f)
            stars(review.rating.toFloat())
            line(review.comment.ifBlank { "Pembeli memberikan penilaian tanpa komentar." }, size = 13f)
        }
        card {
            line("Informasi pesanan", true, 15f)
            line(orderTime(order.createdAt), size = 12f, tint = R.color.commerce_muted)
            link("Salin nomor pesanan  #${order.id.take(8).uppercase()}") {
                (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                    .setPrimaryClip(ClipData.newPlainText("Nomor pesanan", order.id))
                Toast.makeText(this@OrderDetailActivity, "Nomor pesanan disalin", Toast.LENGTH_SHORT).show()
            }
            divider()
            link("Lihat ulasan penjual  ›") { startActivity(SellerReviewsActivity.intent(this@OrderDetailActivity, order.sellerId)) }
        }
        // Menampilkan tindakan sesuai peran dan status; server tetap memvalidasi perubahan saat tombol dijalankan.
        val actions = order.actions(user)
        if (actions.isNotEmpty() || (review == null && order.canReview(user))) {
            screen.bottomActions.visibility = View.VISIBLE
            if (review == null && order.canReview(user)) screen.bottomActions.button("Beri ulasan") { reviewDialog() }
            actions.filter { it != "dibatalkan" }.forEach { target ->
                screen.bottomActions.button(actionLabel(target)) { statusDialog(target) }
            }
            if ("dibatalkan" in actions) {
                if (actions.size == 1) screen.bottomActions.button("Batalkan pesanan", true) { statusDialog("dibatalkan") }
                else screen.bottomActions.link("Batalkan pesanan") { statusDialog("dibatalkan") }.gravity = Gravity.CENTER
            }
        }
    }
    // Meminta konfirmasi perubahan status, menerima resi opsional, lalu mengirim perubahan ke server.
    private fun statusDialog(target: String) {
        if (busy) return
        val resi = if (target == "dikirim") input("Nomor resi (opsional)", 120) else null
        val builder = MaterialAlertDialogBuilder(this).setTitle(actionLabel(target))
            .setMessage(when (target) {
                "selesai" -> "Barang sudah kamu terima dan sesuai pesanan? Setelah dikonfirmasi, kamu bisa memberi ulasan."
                "dibatalkan" -> "Pesanan yang dibatalkan tidak bisa dilanjutkan. Yakin ingin membatalkan?"
                "dikirim" -> "Pastikan barang sudah diserahkan ke kurir. Tambahkan nomor resi agar pembeli bisa mengecek pengiriman."
                else -> "Pesanan akan masuk ke status Diproses. Siapkan barang sebelum mengonfirmasi pengiriman."
            }).setNegativeButton("Kembali", null)
        if (resi != null) {
            val form = LinearLayout(this).apply { setPadding(dp(24), dp(8), dp(24), dp(8)); addView(resi, LinearLayout.LayoutParams(-1, -2)) }
            builder.setView(form)
        }
        builder.setPositiveButton("Konfirmasi") { _, _ -> task {
            repo.changeStatus(orderId, target, resi?.text?.toString()?.trim())
            loadOrder()
        } }.show()
    }
    // Menampilkan isian bintang dan komentar, memvalidasi rating, lalu mengirim ulasan ke server.
    private fun reviewDialog() {
        if (busy) return
        var rating = 5
        val form = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(24), dp(8), dp(24), dp(8)) }
        form.line("Bagaimana pengalaman belanjamu?", tint = R.color.commerce_muted)
        val label = form.line("Sangat puas", true)
        val stars = RatingBar(this).apply {
            numStars = 5; stepSize = 1f; this.rating = 5f
            progressTintList = android.content.res.ColorStateList.valueOf(color(R.color.golden_sunflower))
            contentDescription = "Pilih penilaian dari 1 sampai 5 bintang"
            setOnRatingBarChangeListener { _, value, _ ->
                rating = value.toInt()
                label.text = listOf("Pilih penilaian", "Sangat kecewa", "Kurang puas", "Cukup puas", "Puas", "Sangat puas")[rating.coerceIn(0, 5)]
            }
        }
        form.addView(stars, LinearLayout.LayoutParams(-2, -2))
        form.gap(16)
        val comment = input("Ceritakan pengalamanmu (opsional)", 2000, true)
        form.addView(comment, LinearLayout.LayoutParams(-1, -2))
        val dialog = MaterialAlertDialogBuilder(this).setTitle("Beri ulasan")
            .setView(form).setNegativeButton("Kembali", null).setPositiveButton("Kirim ulasan", null).create()
        dialog.setOnShowListener {
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (rating !in 1..5) { label.text = "Pilih minimal 1 bintang"; return@setOnClickListener }
                val submit = dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE)
                task {
                    submit.isEnabled = false
                    try { repo.review(orderId, rating, comment.text.toString().trim()); dialog.dismiss(); loadOrder() }
                    catch (e: kotlinx.coroutines.CancellationException) { throw e }
                    catch (e: Exception) { label.text = "Ulasan belum terkirim. Coba lagi."; throw e }
                    finally { submit.isEnabled = true }
                }
            }
        }
        dialog.show()
    }
}

// Menampilkan kabar pesanan/ulasan dan memperbaruinya berkala ketika layar aktif.
class NotificationsActivity : CommerceActivity() {
    override val heading = "Notifikasi"
    private var unread = false
    private val notes = mutableListOf<OrderNotification>()
    // Menyiapkan keadaan awal layar, tampilan, dan tindakan pengguna ketika komponen dibuat.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        unread = savedInstanceState?.getBoolean("unread") ?: false
        subtitle("Kabar terbaru tentang pesanan dan ulasanmu.")
        controls()
        // Menjalankan pekerjaan asinkron sesuai umur layar agar pemuatan tidak memblokir interaksi pengguna.
        lifecycleScope.launch {
            // Menjalankan pembaruan hanya selama layar berada pada keadaan lifecycle yang ditentukan.
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // Memeriksa notifikasi setiap 15 detik ketika layar aktif dan daftar masih pada halaman awal.
                while (isActive) { delay(15000); if (!busy && notes.size <= 30) reload() }
            }
        }
    }
    // Menyimpan pilihan layar ke Bundle agar dapat dipulihkan saat activity atau fragment dibuat ulang.
    override fun onSaveInstanceState(outState: Bundle) { outState.putBoolean("unread", unread); super.onSaveInstanceState(outState) }
    // Menyusun pilihan tab atau filter dan memuat ulang data saat pilihan berubah.
    private fun controls() {
        tabs(listOf("Semua", "Belum dibaca"), if (unread) 1 else 0) {
            unread = it == 1; notes.clear(); screen.content.removeAllViews(); controls(); reload()
        }
    }
    // Memuat ulang data layar yang sedang ditampilkan.
    override fun reload() = fetch(false)
    // Mengambil notifikasi sesuai filter baca, menggabungkan hasil, dan membuat baris yang membuka pesanan terkait.
    private fun fetch(append: Boolean): Unit = task {
        val page = repo.notifications(unread, if (append) notes.size else 0)
        if (!append && notes == page && screen.content.childCount > 0) return@task
        if (!append) notes.clear()
        notes.addAll(page.filter { item -> notes.none { it.id == item.id } })
        screen.content.removeAllViews()
        if (notes.isEmpty()) emptyState(
            if (unread) "Semua sudah dibaca" else "Belum ada kabar terbaru",
            if (unread) "Kamu sudah mengikuti semua kabar terbaru. Notifikasi sebelumnya ada di tab Semua."
            else "Perubahan status pesanan dan ulasan pembeli akan muncul di sini.",
            R.drawable.ic_notifications
        )
        notes.forEach { note ->
            val item = card(if (note.readAt == null) R.color.commerce_soft else R.color.white) {
                row {
                    icon(R.drawable.ic_notifications, 44)
                    column {
                        row {
                            addView(text(note.title, 14f, true), LinearLayout.LayoutParams(0, -2, 1f))
                            if (note.readAt == null) addView(text("●", 12f, tint = R.color.forest_leaf).apply { contentDescription = "Belum dibaca" })
                        }
                        gap(6)
                        line(note.message, size = 12f, tint = R.color.commerce_muted)
                        gap(6)
                        line(orderTime(note.createdAt), size = 10f, tint = R.color.commerce_muted)
                        line("Lihat pesanan  ›", true, 12f, R.color.forest_leaf)
                    }
                }
            }
            item.isClickable = true; item.isFocusable = true
            item.setOnClickListener {
                task {
                    // Menandai notifikasi dibaca sebelum membuka detail pesanan yang dirujuk.
                    repo.markRead(note.id)
                    startActivity(OrderDetailActivity.intent(this@NotificationsActivity, note.orderId))
                }
            }
        }
        if (page.size == 30) screen.content.button("Muat notifikasi lainnya", true) { fetch(true) }
    }
}

// Menampilkan ringkasan reputasi dan ulasan pembeli untuk penjual terpilih.
class SellerReviewsActivity : CommerceActivity() {
    override val heading = "Ulasan penjual"
    private val seller get() = intent.getStringExtra("seller_id").orEmpty()
    private val reviews = mutableListOf<BuyerReview>()
    // Menyediakan konstanta atau fungsi bersama yang dapat diakses tanpa membuat objek kelas.
    companion object {
        // Membuka layar ulasan dengan membawa ID penjual.
        fun intent(context: Context, id: String) = Intent(context, SellerReviewsActivity::class.java).putExtra("seller_id", id)
    }
    // Menyiapkan keadaan awal layar, tampilan, dan tindakan pengguna ketika komponen dibuat.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        subtitle("Penilaian dari pembeli yang sudah menerima barang.")
    }
    // Memuat ulang data layar yang sedang ditampilkan.
    override fun reload() = fetch(false)
    // Mengambil reputasi serta ulasan penjual, menampilkan rating rata-rata, dan menyediakan halaman ulasan berikutnya.
    private fun fetch(append: Boolean): Unit = task {
        // Mengambil agregat rating dari server, terpisah dari halaman daftar komentar pembeli.
        val reputation = repo.reputation(seller)
        val page = repo.reviews(seller, if (append) reviews.size else 0)
        if (!append) reviews.clear()
        reviews.addAll(page.filter { item -> reviews.none { it.id == item.id } })
        screen.content.removeAllViews()
        if (reputation == null || reputation.count == 0L) {
            emptyState("Belum ada ulasan", "Penilaian penjual akan muncul setelah pembeli menyelesaikan pesanan dan memberikan ulasan.", R.drawable.ic_commerce_star)
        } else {
            card(R.color.commerce_soft) {
                line("Penilaian pembeli", true, 14f)
                gap(8)
                row {
                    addView(text(reputation.average.setScale(1, java.math.RoundingMode.HALF_UP).toPlainString(), 40f, true, R.color.forest_leaf),
                        LinearLayout.LayoutParams(-2, -2).apply { marginEnd = dp(16) })
                    column {
                        line("dari 5 bintang", size = 12f, tint = R.color.commerce_muted)
                        stars(reputation.average.toFloat())
                        line("${reputation.count} ulasan pembeli", true, 12f)
                    }
                }
            }
            screen.content.line("Ulasan terbaru", true, 16f)
            screen.content.gap(4)
            reviews.forEach { review -> card {
                row {
                    icon(R.drawable.ic_person, 44)
                    column {
                        line("Pembeli terverifikasi", true, 13f)
                        line(orderTime(review.createdAt), size = 11f, tint = R.color.commerce_muted)
                    }
                }
                gap(8); stars(review.rating.toFloat())
                line(review.comment.ifBlank { "Pembeli memberikan penilaian tanpa komentar." }, size = 13f)
            } }
        }
        if (page.size == 30) screen.content.button("Muat ulasan lainnya", true) { fetch(true) }
    }
}
