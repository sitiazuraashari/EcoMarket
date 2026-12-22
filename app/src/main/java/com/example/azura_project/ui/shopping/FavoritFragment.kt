package com.example.azura_project.ui.shopping

import com.example.azura_project.ui.main.MainActivity
import com.example.azura_project.ui.product.DetailActivity
import com.example.azura_project.ui.product.favorite
import com.example.azura_project.ui.product.decodePhotos
import com.example.azura_project.R

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.azura_project.data.AppDatabase
import com.example.azura_project.data.entity.FavoriteEntity
import com.example.azura_project.data.entity.CartEntity
import com.google.android.material.snackbar.Snackbar
import com.example.azura_project.databinding.FragmentFavoritBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FavoritFragment : Fragment() {

    private var _binding: FragmentFavoritBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: FavoriteAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFavoritBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = FavoriteAdapter(
            favoriteList = emptyList(),
            onItemClick = { favorite ->
                startActivity(Intent(requireContext(), DetailActivity::class.java).apply {
                    favorite.productId?.let { putExtra(DetailActivity.EXTRA_BARANG_ID, it) }
                    putExtra(DetailActivity.EXTRA_SELLER_ID, favorite.sellerId)
                    putExtra(DetailActivity.EXTRA_TITLE, favorite.productName)
                    putExtra(DetailActivity.EXTRA_PRICE, favorite.price)
                    putExtra(DetailActivity.EXTRA_IMAGE_RES, if (favorite.imageRes != 0) favorite.imageRes else R.drawable.tas)
                    putExtra(DetailActivity.EXTRA_DESC, favorite.description)
                    putExtra(DetailActivity.EXTRA_CONDITION, favorite.condition)
                    putExtra(DetailActivity.EXTRA_DEFECTS, favorite.defects)
                    putStringArrayListExtra(DetailActivity.EXTRA_PHOTOS, ArrayList(decodePhotos(favorite.photoUrlsJson)))
                })
            },
            onDeleteClick = { favorite ->
                removeFavorite(favorite)
            },
            onAddToCartClick = { favorite ->
                val db = AppDatabase.getInstance(requireContext())
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        db.cartDao().insertCartItem(CartEntity(productName = favorite.productName,
                            price = favorite.price, imageRes = favorite.imageRes, productId = favorite.productId))
                        _binding?.let { Snackbar.make(it.root, "Ditambahkan ke keranjang", Snackbar.LENGTH_SHORT).show() }
                    } catch (e: Exception) {
                        if (e is kotlinx.coroutines.CancellationException) throw e
                        _binding?.let { Snackbar.make(it.root, "Gagal menambahkan ke keranjang", Snackbar.LENGTH_LONG).show() }
                    }
                }
            }
        )

        binding.rvFavorites.layoutManager = LinearLayoutManager(requireContext())
        binding.rvFavorites.adapter = adapter

        loadFavorites()
    }

    private fun loadFavorites() {
        val db = AppDatabase.getInstance(requireContext())
        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            val list = db.favoriteDao().getAllFavorites()
            withContext(Dispatchers.Main) {
                _binding?.let { b ->
                    adapter.updateData(list)
                    if (list.isEmpty()) {
                        b.rvFavorites.visibility = View.GONE
                        b.layoutEmptyFavorites.visibility = View.VISIBLE
                    } else {
                        b.rvFavorites.visibility = View.VISIBLE
                        b.layoutEmptyFavorites.visibility = View.GONE
                    }
                }
            }
        }
    }

    private fun removeFavorite(favorite: FavoriteEntity) {
        val db = AppDatabase.getInstance(requireContext())
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                db.favoriteDao().deleteFavorite(favorite)
                loadFavorites()
                _binding?.let { b ->
                    Snackbar.make(b.root, "${favorite.productName} dihapus", Snackbar.LENGTH_LONG)
                        .setAction("Urungkan") {
                            viewLifecycleOwner.lifecycleScope.launch {
                                try {
                                    db.favoriteDao().insertFavorite(favorite)
                                    loadFavorites()
                                } catch (e: Exception) {
                                    if (e is kotlinx.coroutines.CancellationException) throw e
                                    _binding?.let { Snackbar.make(it.root, "Gagal mengembalikan favorit", Snackbar.LENGTH_LONG).show() }
                                }
                            }
                        }.show()
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                _binding?.let { Snackbar.make(it.root, "Gagal menghapus favorit", Snackbar.LENGTH_LONG).show() }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        (activity as? MainActivity)?.showMainToolbar(true)
        loadFavorites()
    }

    override fun onDestroyView() {
        binding.rvFavorites.adapter = null
        super.onDestroyView()
        _binding = null
    }
}
