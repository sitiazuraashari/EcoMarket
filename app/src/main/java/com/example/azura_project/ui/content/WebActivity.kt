package com.example.azura_project.ui.content

// Menampilkan artikel melalui WebView, indikator pemuatan, dan navigasi kembali.



import android.os.Bundle
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.azura_project.databinding.ActivityWebBinding

class WebActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWebBinding

    // Menyediakan konstanta atau fungsi bersama yang dapat diakses tanpa membuat objek kelas.
    companion object {
        const val EXTRA_URL = "extra_url"
        const val EXTRA_TITLE = "extra_title"
    }

    // Menyiapkan keadaan awal layar, tampilan, dan tindakan pengguna ketika komponen dibuat.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityWebBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Menyesuaikan jarak isi layar terhadap bilah sistem agar komponen tidak tertutup.
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )
            insets
        }

        val url = intent.getStringExtra(EXTRA_URL)
            ?: "https://bpd.telkomuniversity.ac.id/17-ide-kerajinan-barang-bekas-ubah-sampah-jadi-karya/"
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Artikel EcoMarket"

        binding.txtWebTitle.text = title

        // Menghubungkan tombol kembali dengan navigasi ke tampilan sebelumnya.
        binding.btnBackWeb.setOnClickListener {
            if (binding.webView.canGoBack()) {
                binding.webView.goBack()
            } else {
                finish()
            }
        }

        // OnBackPressedDispatcher untuk tombol back Android
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            // Kembali ke riwayat halaman web jika tersedia; jika tidak, menutup layar artikel.
            override fun handleOnBackPressed() {
                if (binding.webView.canGoBack()) {
                    binding.webView.goBack()
                } else {
                    finish()
                }
            }
        })

        // Configure WebView
        // Mengatur dukungan JavaScript, penyimpanan halaman, dan skala konten artikel di WebView.
        binding.webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            loadWithOverviewMode = true
            useWideViewPort = true
        }

        binding.webView.webViewClient = object : WebViewClient() {
            // Menyembunyikan indikator pemuatan setelah halaman web selesai dimuat.
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                binding.progressBarWeb.visibility = View.GONE
            }
        }

        binding.webView.webChromeClient = object : WebChromeClient() {
            // Menampilkan atau menyembunyikan indikator sesuai kemajuan pemuatan WebView.
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                if (newProgress == 100) {
                    binding.progressBarWeb.visibility = View.GONE
                } else {
                    binding.progressBarWeb.visibility = View.VISIBLE
                }
            }
        }

        binding.webView.loadUrl(url)
    }
}
