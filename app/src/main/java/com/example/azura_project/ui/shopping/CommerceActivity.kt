package com.example.azura_project.ui.shopping

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputFilter
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.azura_project.R
import com.example.azura_project.data.api.RetrofitClient
import com.example.azura_project.data.model.Order
import com.example.azura_project.data.model.rupiah
import com.example.azura_project.data.model.statusLabel
import com.example.azura_project.data.repository.OrderLoginRequired
import com.example.azura_project.data.repository.OrderRepository
import com.example.azura_project.databinding.ActivityCommerceBinding
import com.example.azura_project.ui.user.LoginActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.io.IOException

/** Shared spacing, type and controls for the EcoMarket purchase flow. */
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
        if (displayedUser != RetrofitClient.getSession()?.user?.id) {
            screen.content.removeAllViews()
            screen.bottomActions.removeAllViews()
            screen.bottomActions.visibility = View.GONE
        }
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
                screen.statusMessage.text = if (e is IOException)
                    "Koneksi terputus. Ketuk ikon muat ulang di kanan atas untuk mencoba lagi."
                    else e.message ?: "Data belum dapat dimuat. Coba lagi."
                screen.statusMessage.visibility = View.VISIBLE
                if (e is OrderLoginRequired) {
                    screen.content.removeAllViews()
                    screen.bottomActions.removeAllViews()
                    screen.bottomActions.visibility = View.GONE
                    screen.btnLogin.visibility = View.VISIBLE
                }
            } finally {
                busy = false
                screen.progress.visibility = View.INVISIBLE
                screen.btnRefresh.isEnabled = true
            }
        }
    }

    protected fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    protected fun color(id: Int) = ContextCompat.getColor(this, id)
    protected fun rounded(fill: Int, radius: Int = 16, stroke: Int? = null) = GradientDrawable().apply {
        setColor(color(fill)); cornerRadius = dp(radius).toFloat()
        stroke?.let { setStroke(dp(1), color(it)) }
    }
    protected fun subtitle(value: String) {
        screen.screenSubtitle.text = value
        screen.screenSubtitle.visibility = View.VISIBLE
    }
    protected fun text(value: String, size: Float = 14f, bold: Boolean = false, tint: Int = R.color.commerce_ink) =
        TextView(this).apply {
            text = value; textSize = size; setTextColor(color(tint))
            typeface = ResourcesCompat.getFont(this@CommerceActivity,
                if (bold) R.font.poppins_semibold else R.font.poppins_regular)
            includeFontPadding = false
            setLineSpacing(dp(3).toFloat(), 1f)
        }
    protected fun LinearLayout.line(value: String, bold: Boolean = false, size: Float = 14f,
                                    tint: Int = R.color.commerce_ink): TextView =
        text(value, size, bold, tint).also {
            addView(it, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(6) })
            if (bold) ViewCompat.setAccessibilityHeading(it, true)
        }
    protected fun LinearLayout.gap(height: Int = 8) {
        addView(View(this@CommerceActivity), LinearLayout.LayoutParams(1, dp(height)))
    }
    protected fun LinearLayout.divider() {
        addView(View(this@CommerceActivity).apply { setBackgroundColor(color(R.color.commerce_line)) },
            LinearLayout.LayoutParams(-1, dp(1)).apply { topMargin = dp(12); bottomMargin = dp(12) })
    }
    protected fun LinearLayout.row(build: LinearLayout.() -> Unit): LinearLayout =
        LinearLayout(this@CommerceActivity).also {
            it.orientation = LinearLayout.HORIZONTAL; it.gravity = Gravity.CENTER_VERTICAL; it.isBaselineAligned = false
            addView(it, LinearLayout.LayoutParams(-1, -2)); it.build()
        }
    protected fun LinearLayout.column(build: LinearLayout.() -> Unit): LinearLayout =
        LinearLayout(this@CommerceActivity).also {
            it.orientation = LinearLayout.VERTICAL
            addView(it, LinearLayout.LayoutParams(0, -2, 1f)); it.build()
        }
    protected fun LinearLayout.icon(resource: Int, size: Int = 48, tint: Int = R.color.forest_leaf) {
        addView(ImageView(this@CommerceActivity).apply {
            setImageResource(resource); imageTintList = ColorStateList.valueOf(color(tint))
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = rounded(R.color.commerce_soft)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }, LinearLayout.LayoutParams(dp(size), dp(size)).apply { marginEnd = dp(12) })
    }
    protected fun LinearLayout.button(label: String, secondary: Boolean = false, compact: Boolean = false,
                                       action: () -> Unit): MaterialButton =
        MaterialButton(this@CommerceActivity, null, com.google.android.material.R.attr.materialButtonStyle).also {
            it.text = label; it.isAllCaps = false
            it.shapeAppearanceModel = it.shapeAppearanceModel.toBuilder()
                .setAllCornerSizes(com.google.android.material.shape.RelativeCornerSize(0.5f)).build()
            it.textSize = 13f; it.letterSpacing = 0f; it.minimumHeight = dp(48)
            it.insetTop = 0; it.insetBottom = 0
            it.setPadding(dp(20), dp(10), dp(20), dp(10))
            it.typeface = ResourcesCompat.getFont(this@CommerceActivity, R.font.poppins_semibold)
            it.backgroundTintList = ColorStateList.valueOf(color(if (secondary) R.color.white else R.color.forest_leaf))
            it.setTextColor(color(if (secondary) R.color.forest_leaf else R.color.white))
            it.strokeColor = ColorStateList.valueOf(color(R.color.forest_leaf))
            it.strokeWidth = if (secondary) dp(1) else 0
            it.stateListAnimator = null
            it.setOnClickListener { if (!busy) action() }
            addView(it, LinearLayout.LayoutParams(if (compact) -2 else -1, -2).apply {
                topMargin = dp(4); bottomMargin = dp(4)
            })
        }
    protected fun LinearLayout.link(label: String, action: () -> Unit): TextView =
        text(label, 13f, true, R.color.forest_leaf).also {
            it.minHeight = dp(48); it.gravity = Gravity.CENTER_VERTICAL
            it.isClickable = true; it.isFocusable = true
            val attrs = obtainStyledAttributes(intArrayOf(android.R.attr.selectableItemBackground))
            it.background = attrs.getDrawable(0); attrs.recycle()
            it.setOnClickListener { if (!busy) action() }
            addView(it, LinearLayout.LayoutParams(-1, -2))
        }
    protected fun card(fill: Int = R.color.white, build: LinearLayout.() -> Unit): MaterialCardView {
        val card = MaterialCardView(this).apply {
            radius = dp(20).toFloat(); cardElevation = 0f
            setCardBackgroundColor(color(fill))
            strokeColor = color(R.color.commerce_line); strokeWidth = dp(1)
        }
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(16))
        }
        card.addView(body, LinearLayout.LayoutParams(-1, -2))
        screen.content.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })
        body.build()
        return card
    }
    protected fun tabs(labels: List<String>, selected: Int, choose: (Int) -> Unit) {
        screen.screenActions.removeAllViews()
        labels.forEachIndexed { index, title ->
            val tab = text(title, 14f, true, if (index == selected) R.color.forest_leaf else R.color.commerce_muted).apply {
                gravity = Gravity.CENTER; minHeight = dp(48); setPadding(dp(8), dp(10), dp(8), dp(10))
                background = rounded(if (index == selected) R.color.commerce_soft else R.color.white, 24)
                isSelected = index == selected; isClickable = true; isFocusable = true
                setOnClickListener { if (!busy && index != selected) choose(index) }
            }
            screen.screenActions.addView(tab, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(4) })
        }
    }
    protected fun LinearLayout.badge(status: String) {
        val pending = status == "menunggu_konfirmasi"
        addView(text(statusLabel(status), 11f, true,
            if (pending) R.color.commerce_pending else R.color.forest_leaf).apply {
            background = rounded(if (pending) R.color.commerce_pending_background else R.color.commerce_soft, 16)
            setPadding(dp(10), dp(6), dp(10), dp(6))
        }, LinearLayout.LayoutParams(-2, -2))
    }
    protected fun LinearLayout.productSummary(order: Order) {
        row {
            icon(R.drawable.ic_order_package, 60)
            column {
                line(order.productName, true, 15f)
                line("1 barang", size = 12f, tint = R.color.commerce_muted)
            }
        }
        divider()
        row {
            addView(text("Total harga barang", 12f, tint = R.color.commerce_muted), LinearLayout.LayoutParams(0, -2, 1f))
            addView(text(order.price.rupiah(), 16f, true, R.color.forest_leaf))
        }
    }
    protected fun emptyState(title: String, description: String, icon: Int) {
        card {
            gap(12)
            row { icon(icon, 56); column { line(title, true, 16f) } }
            gap(12)
            line(description, tint = R.color.commerce_muted)
            gap(8)
        }
    }
    protected fun LinearLayout.stars(rating: Float) {
        addView(RatingBar(this@CommerceActivity, null, android.R.attr.ratingBarStyleSmall).apply {
            numStars = 5; stepSize = 0.1f; this.rating = rating; setIsIndicator(true)
            progressTintList = ColorStateList.valueOf(color(R.color.golden_sunflower))
            progressBackgroundTintList = ColorStateList.valueOf(color(R.color.commerce_line))
            contentDescription = "$rating dari 5 bintang"
        }, LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(4); bottomMargin = dp(8) })
    }
    protected fun input(hint: String, max: Int, multiline: Boolean = false): EditText = EditText(this).apply {
        this.hint = hint; filters = arrayOf(InputFilter.LengthFilter(max))
        inputType = InputType.TYPE_CLASS_TEXT or if (multiline) InputType.TYPE_TEXT_FLAG_MULTI_LINE else 0
        minLines = if (multiline) 3 else 1
        textSize = 14f; typeface = ResourcesCompat.getFont(this@CommerceActivity, R.font.poppins_regular)
        gravity = Gravity.TOP or Gravity.START
        setTextColor(color(R.color.commerce_ink)); setHintTextColor(color(R.color.commerce_muted))
        background = rounded(R.color.white, 16, R.color.commerce_line)
        setPadding(dp(16), dp(14), dp(16), dp(14))
    }
}
