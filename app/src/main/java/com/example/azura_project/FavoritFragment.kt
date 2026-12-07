package com.example.azura_project

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.azura_project.data.AppDatabase
import com.example.azura_project.data.entity.FavoriteEntity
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
                    putExtra(DetailActivity.EXTRA_TITLE, favorite.productName)
                    putExtra(DetailActivity.EXTRA_PRICE, favorite.price)
                    putExtra(DetailActivity.EXTRA_IMAGE_RES, if (favorite.imageRes != 0) favorite.imageRes else R.drawable.tas)
                    putExtra(DetailActivity.EXTRA_RATING, "4.8 (Favorit)")
                    putExtra(DetailActivity.EXTRA_DESC, "Produk favorit pilihan Anda.")
                })
            },
            onDeleteClick = { favorite ->
                removeFavorite(favorite)
            }
        )

        binding.rvFavorites.layoutManager = LinearLayoutManager(requireContext())
        binding.rvFavorites.adapter = adapter

        loadFavorites()
    }

    private fun loadFavorites() {
        val db = AppDatabase.getInstance(requireContext())
        lifecycleScope.launch(Dispatchers.IO) {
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
        lifecycleScope.launch(Dispatchers.IO) {
            db.favoriteDao().deleteFavorite(favorite)
            withContext(Dispatchers.Main) {
                Toast.makeText(requireContext(), "'${favorite.productName}' dihapus dari Favorit", Toast.LENGTH_SHORT).show()
                loadFavorites()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        (activity as? MainActivity)?.showMainToolbar(true)
        loadFavorites()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
