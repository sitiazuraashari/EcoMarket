package com.example.azura_project.ui.product

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.azura_project.R
import com.example.azura_project.data.api.RetrofitClient
import com.example.azura_project.databinding.ActivityCatalogBinding

class CatalogActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_SEARCH_QUERY = "extra_search_query"
        const val EXTRA_CATEGORY = "extra_category"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        RetrofitClient.init(this)
        val binding = ActivityCatalogBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        binding.btnBackCatalog.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction().replace(
                R.id.catalog_fragment_container,
                ProductListFragment.newInstance(
                    intent.getStringExtra(EXTRA_SEARCH_QUERY), intent.getStringExtra(EXTRA_CATEGORY).orEmpty(),
                    filters = restoreProductFilters(intent.getBundleExtra("product_filters"))
                )
            ).commit()
        }
    }
}
