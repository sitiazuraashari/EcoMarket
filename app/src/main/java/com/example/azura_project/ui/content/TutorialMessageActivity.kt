package com.example.azura_project.ui.content

// Mengatur perpindahan halaman tutorial, indikator, dan tombol menuju login.



import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.viewpager2.widget.ViewPager2
import com.example.azura_project.ui.user.LoginActivity
import com.example.azura_project.databinding.ActivityTutorialMessageBinding

class TutorialMessageActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTutorialMessageBinding

    // Menyiapkan keadaan awal layar, tampilan, dan tindakan pengguna ketika komponen dibuat.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityTutorialMessageBinding.inflate(layoutInflater)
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

        // Setup ViewPager dengan adapter
        val fragmentsList = listOf(
            Tutorial1Fragment(),
            Tutorial2Fragment(),
            Tutorial3Fragment()
        )

        val adapter = TutorialFragmentAdapter(this, fragmentsList)
        binding.tutorialMessageViewPager.adapter = adapter

        // Menghubungkan DotsIndicator dengan ViewPager2
        binding.dotIndicator.attachTo(binding.tutorialMessageViewPager)

        // ViewPager Page Change Listener untuk mengubah teks tombol di halaman terakhir
        binding.tutorialMessageViewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            // Menyesuaikan indikator atau kontrol dengan halaman yang sedang dipilih.
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                if (position == fragmentsList.size - 1) {
                    binding.btnNextTutorial.text = "Mulai Login"
                } else {
                    binding.btnNextTutorial.text = "Lanjut"
                }
            }
        })

        // Tombol Lanjut / Mulai Login
        binding.btnNextTutorial.setOnClickListener {
            val current = binding.tutorialMessageViewPager.currentItem
            if (current < fragmentsList.size - 1) {
                binding.tutorialMessageViewPager.currentItem = current + 1
            } else {
                navigateToLogin()
            }
        }

        // Tombol Lewati / Skip
        // Saat ditekan: membuka layar login setelah pengguna selesai atau melewati tutorial.
        binding.btnSkipTutorial.setOnClickListener {
            navigateToLogin()
        }
    }

    // Membuka layar login setelah pengguna selesai atau melewati tutorial.
    private fun navigateToLogin() {
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }
}
