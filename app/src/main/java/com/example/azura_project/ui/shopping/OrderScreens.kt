package com.example.azura_project.ui.shopping

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputFilter
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.azura_project.R
import com.example.azura_project.data.api.RetrofitClient
import com.example.azura_project.data.model.*
import com.example.azura_project.data.repository.OrderLoginRequired
import com.example.azura_project.data.repository.OrderRepository
import com.example.azura_project.databinding.ActivityCommerceBinding
import com.example.azura_project.ui.user.LoginActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.IOException

abstract class CommerceActivity : AppCompatActivity() {
    protected lateinit var screen: ActivityCommerceBinding
    protected val repo get() = OrderRepository.instance
    protected var busy = false
    private var displayedUser: String? = null
    protected abstract val heading: String
    protected abstract fun reload()
    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_EcoMarket_Commerce)
        super.onCreate(savedInstanceState)
        RetrofitClient.init(this)
        enableEdgeToEdge()
        screen = ActivityCommerceBinding.inflate(layoutInflater)
        setContentView(screen.root)
        screen.screenTitle.text = heading
        screen.btnBack.setOnClickListener { finish() }
        screen.btnRefresh.setOnClickListener { reload() }
        screen.btnLogin.setOnClickListener { startActivity(Intent(this, LoginActivity::class.java)); finish() }
        ViewCompat.setOnApplyWindowInsetsListener(screen.main) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
    }
    override fun onResume() {
        super.onResume()
        if (displayedUser != RetrofitClient.getSession()?.user?.id) screen.content.removeAllViews()
        displayedUser = RetrofitClient.getSession()?.user?.id
        reload()
    }
    protected fun task(work: suspend () -> Unit) {
        if (busy) return
        busy = true
        screen.progress.visibility = View.VISIBLE
        screen.btnRefresh.isEnabled = false
        screen.statusMessage.visibility = View.GONE
        screen.btnLogin.visibility = View.GONE
        lifecycleScope.launch {
            try { work() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                val error = if (e is IOException) "Koneksi terputus. Tekan Muat ulang untuk mencoba lagi." else e.message ?: "Data belum dapat dimuat."
                message(error)
                Toast.makeText(this@CommerceActivity, error, Toast.LENGTH_LONG).show()
                if (e is OrderLoginRequired) {
                    screen.content.removeAllViews()
                    screen.btnLogin.visibility = View.VISIBLE
                }
            } finally {
                busy = false
                screen.progress.visibility = View.GONE
                screen.btnRefresh.isEnabled = true
            }
        }
    }
    protected fun message(value: String) { screen.statusMessage.text = value; screen.statusMessage.visibility = View.VISIBLE }
    protected fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    protected fun LinearLayout.line(value: String, bold: Boolean = false): TextView = TextView(this@CommerceActivity).also {
        it.text = value
        it.textSize = if (bold) 17f else 14f
        it.setTextColor(ContextCompat.getColor(this@CommerceActivity, if (bold) R.color.forest_leaf else R.color.rich_soil))
        it.typeface = ResourcesCompat.getFont(this@CommerceActivity, if (bold) R.font.poppins_semibold else R.font.poppins_regular)
        it.setPadding(0, dp(4), 0, dp(6))
        addView(it, LinearLayout.LayoutParams(-1, -2))
    }
    protected fun LinearLayout.button(label: String, secondary: Boolean = false, action: () -> Unit): MaterialButton =
        MaterialButton(this@CommerceActivity).also {
            it.text = label; it.isAllCaps = false; it.cornerRadius = dp(20)
            it.typeface = ResourcesCompat.getFont(this@CommerceActivity, R.font.poppins_semibold)
            it.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this@CommerceActivity,
                if (secondary) R.color.category_unselected else R.color.forest_leaf))
            it.setTextColor(ContextCompat.getColor(this@CommerceActivity, if (secondary) R.color.forest_leaf else R.color.white))
            it.setOnClickListener { action() }
            addView(it, LinearLayout.LayoutParams(-1, -2))
        }
    protected fun card(build: LinearLayout.() -> Unit) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(12), dp(16), dp(12))
            background = GradientDrawable().apply {
                setColor(Color.WHITE); cornerRadius = dp(16).toFloat(); setStroke(dp(1), Color.parseColor("#E0E8DF"))
            }
        }
        screen.content.addView(container, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })
        container.build()
    }
    protected fun tabs(labels: List<String>, selected: Int, choose: (Int) -> Unit) {
        screen.screenActions.removeAllViews()
        labels.forEachIndexed { index, title ->
            val button = screen.screenActions.button(title, secondary = index != selected) { if (!busy) choose(index) }
            button.layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(4) }
        }
    }
    protected fun input(hint: String, max: Int, multiline: Boolean = false): EditText = EditText(this).apply {
        this.hint = hint; filters = arrayOf(InputFilter.LengthFilter(max))
        inputType = InputType.TYPE_CLASS_TEXT or if (multiline) InputType.TYPE_TEXT_FLAG_MULTI_LINE else 0
        minLines = if (multiline) 3 else 1
        setPadding(dp(16), dp(12), dp(16), dp(12))
    }
}

class OrderListActivity : CommerceActivity() {
    override val heading = "Pesanan saya"
    private var selling = false
    private val orders = mutableListOf<Order>()
    private var more = false
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        selling = savedInstanceState?.getBoolean("selling") ?: false
    }
    override fun onSaveInstanceState(outState: Bundle) { outState.putBoolean("selling", selling); super.onSaveInstanceState(outState) }
    override fun reload() {
        if (busy) return
        tabs(listOf("Pembelian", "Penjualan"), if (selling) 1 else 0) {
            selling = it == 1; orders.clear(); reload()
        }
        if (orders.isEmpty()) {
            screen.content.removeAllViews()
            screen.content.button("Riwayat lama di perangkat", true) { startActivity(Intent(this, HistoryActivity::class.java)) }
        }
        fetch(false)
    }
    private fun fetch(append: Boolean): Unit = task {
        val page = repo.orders(selling, if (append) orders.size else 0)
        if (!append) orders.clear()
        orders.addAll(page.filter { item -> orders.none { it.id == item.id } })
        more = page.size == 30
        render()
    }
    private fun render() {
        tabs(listOf("Pembelian", "Penjualan"), if (selling) 1 else 0) {
            selling = it == 1; orders.clear(); reload()
        }
        screen.content.removeAllViews()
        if (orders.isEmpty()) screen.content.line(if (selling) "Belum ada pesanan masuk." else "Belum ada pesanan. Pilih barang dari katalog untuk mulai belanja.")
        orders.forEach { order -> card {
            line(statusLabel(order.status)); line(order.productName, true)
            line(order.price.rupiah()); line(orderTime(order.createdAt))
            button("Lihat pesanan") { startActivity(OrderDetailActivity.intent(this@OrderListActivity, order.id)) }
        } }
        if (more) screen.content.button("Muat pesanan lainnya", true) { fetch(true) }
        screen.content.button("Riwayat lama di perangkat", true) { startActivity(Intent(this, HistoryActivity::class.java)) }
    }
}

class OrderDetailActivity : CommerceActivity() {
    override val heading = "Detail pesanan"
    private val orderId get() = intent.getStringExtra("order_id").orEmpty()
    companion object {
        fun intent(context: Context, id: String) = Intent(context, OrderDetailActivity::class.java).putExtra("order_id", id)
    }
    override fun reload() = task { loadOrder() }
    private suspend fun loadOrder() {
        val user = repo.userId()
        val order = repo.order(orderId)
        val events = repo.events(orderId)
        val review = repo.orderReview(orderId)
        screen.content.removeAllViews()
        card {
            line(statusLabel(order.status), true); line(order.productName, true)
            line(order.price.rupiah()); line("1 barang • ${if (order.buyerId == user) "Pembelian" else "Penjualan"}")
            line("Dibuat ${orderTime(order.createdAt)}")
            line("Nomor pesanan: ${order.id}").setTextIsSelectable(true)
            order.resi?.takeIf { it.isNotBlank() }?.let { line("Resi: $it").setTextIsSelectable(true) }
        }
        card { line("Penerima", true); line(order.recipient); line(order.phone); line(order.address) }
        card {
            line("Perjalanan pesanan", true)
            events.forEach { line("${statusLabel(it.status)}\n${orderTime(it.createdAt)}") }
        }
        if (review != null) card {
            line("Ulasan pembeli • ${review.rating}/5", true)
            line(review.comment.ifBlank { "Tanpa komentar" })
        } else if (order.canReview(user)) screen.content.button("Beri ulasan") { reviewDialog() }
        order.actions(user).forEach { target ->
            screen.content.button(actionLabel(target), target == "dibatalkan") { statusDialog(target) }
        }
        screen.content.button("Lihat reputasi penjual", true) { startActivity(SellerReviewsActivity.intent(this, order.sellerId)) }
    }
    private fun statusDialog(target: String) {
        if (busy) return
        val resi = if (target == "dikirim") input("Nomor resi (opsional)", 120) else null
        val builder = MaterialAlertDialogBuilder(this).setTitle(actionLabel(target))
            .setMessage(when (target) {
                "selesai" -> "Pastikan barang sudah kamu terima. Setelah selesai, kamu bisa memberi ulasan."
                "dibatalkan" -> "Batalkan pesanan ini? Pembatalan tidak bisa dibatalkan kembali."
                "dikirim" -> "Konfirmasi barang sudah diserahkan untuk dikirim."
                else -> "Terima pesanan ini dan mulai menyiapkan barang?"
            }).setNegativeButton("Kembali", null)
        if (resi != null) builder.setView(resi)
        builder.setPositiveButton("Konfirmasi") { _, _ -> task {
            repo.changeStatus(orderId, target, resi?.text?.toString()?.trim())
            loadOrder()
        } }.show()
    }
    private fun reviewDialog() {
        if (busy) return
        var rating = 5
        val form = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), 0, dp(16), 0) }
        val label = form.line("Rating: 5 dari 5", true)
        val stars = android.widget.RatingBar(this).apply {
            numStars = 5; stepSize = 1f; this.rating = 5f
            setOnRatingBarChangeListener { _, value, _ ->
                rating = value.toInt(); label.text = "Rating: $rating dari 5"
            }
        }
        form.addView(stars, LinearLayout.LayoutParams(-2, -2))
        val comment = input("Ceritakan pengalamanmu (opsional)", 2000, true)
        form.addView(comment)
        val dialog = MaterialAlertDialogBuilder(this).setTitle("Ulasan pembelian")
            .setView(form).setNegativeButton("Kembali", null).setPositiveButton("Kirim ulasan", null).create()
        dialog.setOnShowListener {
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (rating !in 1..5) { label.text = "Pilih minimal 1 bintang"; return@setOnClickListener }
                task {
                    repo.review(orderId, rating, comment.text.toString().trim())
                    dialog.dismiss(); loadOrder()
                }
            }
        }
        dialog.show()
    }
}

class NotificationsActivity : CommerceActivity() {
    override val heading = "Notifikasi"
    private var unread = false
    private val notes = mutableListOf<OrderNotification>()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        unread = savedInstanceState?.getBoolean("unread") ?: false
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (isActive) { delay(15000); if (!busy && notes.size <= 30) reload() }
            }
        }
    }
    override fun onSaveInstanceState(outState: Bundle) { outState.putBoolean("unread", unread); super.onSaveInstanceState(outState) }
    override fun reload() = fetch(false)
    private fun fetch(append: Boolean): Unit = task {
        val page = repo.notifications(unread, if (append) notes.size else 0)
        tabs(listOf("Semua", "Belum dibaca"), if (unread) 1 else 0) { unread = it == 1; reload() }
        if (!append && notes == page && screen.content.childCount > 0) return@task
        if (!append) notes.clear()
        notes.addAll(page.filter { item -> notes.none { it.id == item.id } })
        screen.content.removeAllViews()
        if (notes.isEmpty()) screen.content.line(if (unread) "Semua notifikasi sudah dibaca." else "Belum ada notifikasi pesanan atau ulasan.")
        notes.forEach { note -> card {
            line(if (note.readAt == null) "Baru • ${note.title}" else note.title, true)
            line(note.message); line(orderTime(note.createdAt))
            button("Buka pesanan", note.readAt != null) { task {
                repo.markRead(note.id)
                startActivity(OrderDetailActivity.intent(this@NotificationsActivity, note.orderId))
            } }
        } }
        if (page.size == 30) screen.content.button("Muat notifikasi lainnya", true) { fetch(true) }
    }
}

class SellerReviewsActivity : CommerceActivity() {
    override val heading = "Reputasi penjual"
    private val seller get() = intent.getStringExtra("seller_id").orEmpty()
    private val reviews = mutableListOf<BuyerReview>()
    companion object {
        fun intent(context: Context, id: String) = Intent(context, SellerReviewsActivity::class.java).putExtra("seller_id", id)
    }
    override fun reload() = fetch(false)
    private fun fetch(append: Boolean): Unit = task {
        val reputation = repo.reputation(seller)
        val page = repo.reviews(seller, if (append) reviews.size else 0)
        if (!append) reviews.clear()
        reviews.addAll(page.filter { item -> reviews.none { it.id == item.id } })
        screen.content.removeAllViews()
        card {
            line(reputation?.let { "${it.average.toPlainString()} / 5" } ?: "Belum ada ulasan", true)
            line("${reputation?.count ?: 0} ulasan dari pembelian selesai")
        }
        reviews.forEach { review -> card {
            line("${review.rating}/5 • Pembeli terverifikasi", true)
            line(review.comment.ifBlank { "Tanpa komentar" }); line(orderTime(review.createdAt))
        } }
        if (page.size == 30) screen.content.button("Muat ulasan lainnya", true) { fetch(true) }
    }
}
