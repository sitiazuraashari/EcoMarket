package com.example.azura_project.Home

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.example.azura_project.CartActivity
import com.example.azura_project.CatalogActivity
import com.example.azura_project.DetailActivity
import com.example.azura_project.Kategori.FashionFragment
import com.example.azura_project.Kategori.RumahFragment
import com.example.azura_project.LoginActivity
import com.example.azura_project.MainActivity
import com.example.azura_project.Message.MessageFragment
import com.example.azura_project.R
import com.example.azura_project.SupabaseBarangAdapter
import com.example.azura_project.TipsFragment
import com.example.azura_project.WebActivity
import com.example.azura_project.data.api.RetrofitClient
import com.example.azura_project.data.model.Barang
import com.example.azura_project.databinding.FragmentHomeBinding
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: SupabaseBarangAdapter
    private var allBarangList: List<Barang> = emptyList()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Setup Header Actions (Message, Cart, Logout)
        binding.btnHeaderMessage.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, MessageFragment())
                .addToBackStack(null)
                .commit()
        }

        binding.btnHeaderCart.setOnClickListener {
            startActivity(Intent(requireContext(), CartActivity::class.java))
        }

        binding.btnHeaderLogout.setOnClickListener {
            showLogoutDialog()
        }

        // Setup Adapter & RecyclerView for Supabase Products
        adapter = SupabaseBarangAdapter(
            onItemClick = { item ->
                openDetail(
                    title = item.namaBarang ?: "Barang Bekas",
                    price = "Rp${item.harga?.toLong() ?: 0}",
                    imageRes = R.drawable.tas,
                    rating = "4.8 (Terlaris)",
                    desc = item.deskripsi ?: "Barang bekas berkualitas terawat pilihan."
                )
            },
            showEditDelete = false
        )

        binding.rvHomeProducts.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.rvHomeProducts.adapter = adapter

        // Load Dynamic Data from Supabase Database
        loadProductsFromSupabase()

        // Setup Search Listener
        binding.editHomeSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterProducts(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.editHomeSearch.setOnEditorActionListener { v, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                val query = v.text.toString().trim()
                if (query.isNotEmpty()) {
                    val intent = Intent(requireContext(), CatalogActivity::class.java).apply {
                        putExtra(CatalogActivity.EXTRA_SEARCH_QUERY, query)
                    }
                    startActivity(intent)
                }
                true
            } else {
                false
            }
        }

        // Banner Promo & Button -> Open Web Article
        val openWebArticle = View.OnClickListener {
            val intent = Intent(requireContext(), WebActivity::class.java).apply {
                putExtra(
                    WebActivity.EXTRA_URL,
                    "https://bpd.telkomuniversity.ac.id/17-ide-kerajinan-barang-bekas-ubah-sampah-jadi-karya/"
                )
                putExtra(
                    WebActivity.EXTRA_TITLE,
                    "Ide Kerajinan Barang Bekas"
                )
            }
            startActivity(intent)
        }

        binding.cardBanner.setOnClickListener(openWebArticle)
        binding.btnBannerMulai.setOnClickListener(openWebArticle)

        // Catalog Button -> Open CatalogActivity (TabLayout & ViewPager2 & RecyclerView)
        binding.cardCatalog.setOnClickListener {
            startActivity(Intent(requireContext(), CatalogActivity::class.java))
        }

        // Tips Belanja Button
        binding.cardTips.setOnClickListener {
            openCategoryFragment(TipsFragment())
        }

        // Category Buttons Filter
        binding.btnSemua.setOnClickListener {
            filterProducts("")
        }

        binding.btnFashion.setOnClickListener {
            filterProducts("fashion")
        }

        binding.btnBuku.setOnClickListener {
            filterProducts("buku")
        }

        binding.btnRumah.setOnClickListener {
            filterProducts("rumah")
        }
    }

    private fun loadProductsFromSupabase() {
        val b = _binding ?: return
        b.progressBarHomeProducts.visibility = View.VISIBLE
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val response = RetrofitClient.instance.getAllBarang()
                if (response.isSuccessful) {
                    allBarangList = response.body().orEmpty()
                    adapter.updateData(allBarangList)
                }
            } catch (e: Exception) {
                // Keep UI smooth on error
            } finally {
                _binding?.progressBarHomeProducts?.visibility = View.GONE
            }
        }
    }

    fun filterProducts(query: String) {
        val q = query.trim().lowercase()
        val list = if (q.isBlank()) {
            allBarangList
        } else {
            allBarangList.filter { item ->
                (item.namaBarang?.contains(q, ignoreCase = true) == true) ||
                (item.kategori?.contains(q, ignoreCase = true) == true) ||
                (item.deskripsi?.contains(q, ignoreCase = true) == true)
            }
        }
        adapter.updateData(list)
    }

    override fun onResume() {
        super.onResume()
        (activity as? MainActivity)?.showMainToolbar(false)
        loadProductsFromSupabase()
    }

    private fun showLogoutDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("Logout")
            .setMessage("Yakin mau logout?")
            .setPositiveButton("Ya") { _, _ ->
                val sharedPref = requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)
                sharedPref.edit().clear().apply()

                val intent = Intent(requireContext(), LoginActivity::class.java)
                startActivity(intent)
                requireActivity().finish()
            }
            .setNegativeButton("Tidak", null)
            .show()
    }

    private fun openCategoryFragment(fragment: Fragment) {
        parentFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .addToBackStack(null)
            .commit()
    }

    private fun openDetail(
        title: String,
        price: String,
        imageRes: Int,
        rating: String,
        desc: String
    ) {
        val intent = Intent(requireContext(), DetailActivity::class.java).apply {
            putExtra(DetailActivity.EXTRA_TITLE, title)
            putExtra(DetailActivity.EXTRA_PRICE, price)
            putExtra(DetailActivity.EXTRA_IMAGE_RES, imageRes)
            putExtra(DetailActivity.EXTRA_RATING, rating)
            putExtra(DetailActivity.EXTRA_DESC, desc)
        }
        startActivity(intent)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
