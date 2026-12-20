package com.example.azura_project

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.azura_project.databinding.ActivityCatalogBinding
import com.google.android.material.tabs.TabLayoutMediator

class CatalogActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCatalogBinding
    private var searchQuery: String? = null

    companion object {
        const val EXTRA_SEARCH_QUERY = "extra_search_query"
        const val EXTRA_CATEGORY = "extra_category"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        searchQuery = intent.getStringExtra(EXTRA_SEARCH_QUERY)

        binding = ActivityCatalogBinding.inflate(layoutInflater)
        setContentView(binding.root)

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

        binding.btnBackCatalog.setOnClickListener {
            finish()
        }

        // 1. Inisialisasi adapter dengan query pencarian jika ada
        val tabsAdapter = CatalogTabsAdapter(this, searchQuery, intent.getStringExtra(EXTRA_CATEGORY).orEmpty())

        // 2. Pasang adapter ke ViewPager2
        binding.viewPager.adapter = tabsAdapter

        // 3. Hubungkan TabLayout dan ViewPager2 dengan TabLayoutMediator
        TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            when (position) {
                0 -> {
                    tab.text = if (searchQuery.isNullOrEmpty()) "Barang Bekas" else "Hasil Cari: $searchQuery"
                    tab.icon = ContextCompat.getDrawable(this, R.drawable.ic_nav_home)
                    val badge = tab.getOrCreateBadge()
                    badge.isVisible = true
                }
                1 -> {
                    tab.text = "Daur Ulang"
                    tab.icon = ContextCompat.getDrawable(this, R.drawable.ic_nav_favorit)
                    val badge = tab.getOrCreateBadge()
                    badge.isVisible = true
                    badge.number = 5
                }
            }
        }.attach()
    }
}
