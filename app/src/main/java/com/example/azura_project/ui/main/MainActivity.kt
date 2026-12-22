package com.example.azura_project.ui.main

// Menjadi wadah utama fragment serta mengatur toolbar dan navigasi bagian aplikasi.

import com.example.azura_project.ui.user.LoginActivity
import com.example.azura_project.ui.shopping.CartActivity
import com.example.azura_project.ui.shopping.FavoritFragment
import com.example.azura_project.R

import android.content.Intent
import com.example.azura_project.ui.product.CatalogActivity
import com.example.azura_project.data.api.RetrofitClient
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.example.azura_project.ui.main.HomeFragment
import com.example.azura_project.ui.content.MessageFragment
import com.example.azura_project.ui.user.ProfileFragment
import com.example.azura_project.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    // Menyiapkan keadaan awal layar, tampilan, dan tindakan pengguna ketika komponen dibuat.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RetrofitClient.init(this)
        if (RetrofitClient.getSession()?.accessToken.isNullOrBlank()) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }
        enableEdgeToEdge()

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Menyesuaikan jarak isi layar terhadap bilah sistem agar komponen tidak tertutup.
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                0
            )
            insets
        }

        // Setup Toolbar Menu Listener (Message, Cart & Logout)
        binding.toolbar.setOnMenuItemClickListener { menuItem ->
            when (menuItem.itemId) {
                R.id.action_notifications -> {
                    startActivity(Intent(this, com.example.azura_project.ui.shopping.NotificationsActivity::class.java))
                    true
                }
                R.id.action_message -> {
                    replaceFragment(MessageFragment(), addToBackStack = true)
                    true
                }
                R.id.action_cart -> {
                    val intent = Intent(this, CartActivity::class.java)
                    startActivity(intent)
                    true
                }
                R.id.action_logout -> {
                    showLogoutDialog()
                    true
                }
                else -> false
            }
        }

        // Setup Live Search & Action Search
        binding.editToolbarSearch.addTextChangedListener(object : TextWatcher {
            // Callback wajib TextWatcher; tidak melakukan tindakan sebelum teks berubah.
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            // Meneruskan kata pencarian terbaru untuk memperbarui daftar produk.
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s?.toString()?.trim().orEmpty()
                val currentFragment = supportFragmentManager.findFragmentById(R.id.fragment_container)
                if (currentFragment is HomeFragment) {
                    currentFragment.filterProducts(query)
                }
            }
            // Callback wajib TextWatcher; tidak melakukan tindakan tambahan setelah teks berubah.
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.editToolbarSearch.setOnEditorActionListener { v, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH ||
                actionId == EditorInfo.IME_ACTION_DONE) {
                val query = v.text.toString().trim()
                if (query.isNotEmpty()) {
                    val intent = Intent(this, CatalogActivity::class.java).apply {
                        putExtra(CatalogActivity.EXTRA_SEARCH_QUERY, query)
                    }
                    startActivity(intent)
                }
                true
            } else {
                false
            }
        }

        // Set default fragment
        if (savedInstanceState == null) {
            replaceFragment(HomeFragment())
        }

        // Setup Bottom Navigation Listener
        // Menghubungkan pilihan navigasi bawah dengan fragment tujuan.
        binding.bottomNavigation.setOnItemSelectedListener { menuItem ->
            when (menuItem.itemId) {
                R.id.nav_home -> {
                    replaceFragment(HomeFragment())
                    true
                }
                R.id.nav_favorit -> {
                    replaceFragment(FavoritFragment())
                    true
                }
                R.id.nav_profile -> {
                    replaceFragment(ProfileFragment())
                    true
                }
                else -> false
            }
        }
    }

    // Helper untuk menampilkan atau menyembunyikan Main Toolbar
    // Mengatur apakah toolbar utama ditampilkan pada halaman yang sedang terbuka.
    fun showMainToolbar(show: Boolean) {
        binding.toolbar.visibility = if (show) View.VISIBLE else View.GONE
    }

    // Mengganti fragment dalam wadah utama dan menyesuaikan navigasi layar.
    private fun replaceFragment(fragment: Fragment, addToBackStack: Boolean = false) {
        val transaction = supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
        if (addToBackStack) {
            transaction.addToBackStack(null)
        }
        transaction.commit()
    }

    // Meminta konfirmasi sebelum menghapus sesi dan mengarahkan pengguna ke login.
    private fun showLogoutDialog() {
        AlertDialog.Builder(this)
            .setTitle("Logout")
            .setMessage("Yakin mau logout?")
            .setPositiveButton("Ya") { _, _ ->
                val sharedPref = getSharedPreferences("user_pref", MODE_PRIVATE)
                sharedPref.edit().clear().apply()
                RetrofitClient.clearSession()

                val intent = Intent(this, LoginActivity::class.java)
                startActivity(intent)
                finish()
            }
            .setNegativeButton("Tidak", null)
            .show()
    }
}
