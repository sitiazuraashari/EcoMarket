package com.example.azura_project.ui.shopping

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.azura_project.R
import com.example.azura_project.data.AppDatabase
import com.example.azura_project.data.api.RetrofitClient
import com.example.azura_project.data.entity.CartEntity
import com.example.azura_project.data.entity.FavoriteEntity
import com.example.azura_project.databinding.FragmentFavoritBinding
import com.example.azura_project.ui.main.MainActivity
import com.example.azura_project.ui.product.DetailActivity
import com.example.azura_project.ui.product.decodePhotos
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FavoritFragment : Fragment() {

    private var _binding: FragmentFavoritBinding? = null

    private val binding get() = _binding!!

    private lateinit var adapter: FavoriteAdapter

    private var loadJob: Job? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        _binding = FragmentFavoritBinding.inflate(

            inflater,

            container,

            false
        )

        return binding.root
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {

        super.onViewCreated(view, savedInstanceState)

        RetrofitClient.init(requireContext())

        setupRecyclerView()
    }

    // ==============================
    // RECYCLER VIEW
    // ==============================

    private fun setupRecyclerView() {

        adapter = FavoriteAdapter(

            favoriteList = emptyList(),

            onItemClick = { favorite ->

                openDetail(favorite)
            },

            onDeleteClick = { favorite ->

                removeFavorite(favorite)
            },

            onAddToCartClick = { favorite ->

                addFavoriteToCart(favorite)
            }
        )

        binding.rvFavorites.layoutManager =

            LinearLayoutManager(requireContext())

        binding.rvFavorites.adapter = adapter
    }

    // ==============================
    // BUKA DETAIL PRODUK
    // ==============================

    private fun openDetail(
        favorite: FavoriteEntity
    ) {

        val detailIntent = Intent(

            requireContext(),

            DetailActivity::class.java

        ).apply {

            favorite.productId?.let {

                putExtra(
                    DetailActivity.EXTRA_BARANG_ID,
                    it
                )
            }

            putExtra(

                DetailActivity.EXTRA_SELLER_ID,

                favorite.sellerId
            )

            putExtra(

                DetailActivity.EXTRA_TITLE,

                favorite.productName
            )

            putExtra(

                DetailActivity.EXTRA_PRICE,

                favorite.price
            )

            putExtra(

                DetailActivity.EXTRA_IMAGE_RES,

                if (favorite.imageRes != 0) {

                    favorite.imageRes

                } else {

                    R.drawable.tas
                }
            )

            putExtra(

                DetailActivity.EXTRA_DESC,

                favorite.description
            )

            putExtra(

                DetailActivity.EXTRA_CONDITION,

                favorite.condition
            )

            putExtra(

                DetailActivity.EXTRA_DEFECTS,

                favorite.defects
            )

            putStringArrayListExtra(

                DetailActivity.EXTRA_PHOTOS,

                ArrayList(
                    decodePhotos(favorite.photoUrlsJson)
                )
            )
        }

        startActivity(detailIntent)
    }

    // ==============================
    // LOAD FAVORIT DAN KERANJANG
    // ==============================

    private fun loadFavorites() {

        val b = _binding ?: return

        val db = AppDatabase.getInstance(

            requireContext().applicationContext
        )

        loadJob?.cancel()

        loadJob = viewLifecycleOwner.lifecycleScope.launch {

            try {

                val (favoriteList, cartList) =

                    withContext(Dispatchers.IO) {

                        val favorites =
                            db.favoriteDao().getAllFavorites()

                        val cartItems =
                            db.cartDao().getAllCartItems()

                        Pair(favorites, cartItems)
                    }

                if (_binding !== b) return@launch

                // UPDATE STATUS FAVORIT DAN CART

                adapter.updateData(

                    favoriteList,

                    cartList
                )

                if (favoriteList.isEmpty()) {

                    b.rvFavorites.visibility = View.GONE

                    b.layoutEmptyFavorites.visibility =
                        View.VISIBLE

                } else {

                    b.rvFavorites.visibility = View.VISIBLE

                    b.layoutEmptyFavorites.visibility =
                        View.GONE
                }

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                if (_binding === b) {

                    Snackbar.make(

                        b.root,

                        "Gagal memuat favorit",

                        Snackbar.LENGTH_LONG

                    ).show()
                }
            }
        }
    }

    // ==============================
    // TAMBAHKAN FAVORIT KE KERANJANG
    // ==============================

    private fun addFavoriteToCart(
        favorite: FavoriteEntity
    ) {

        val b = _binding ?: return

        val currentUserId =
            RetrofitClient.getSession()?.user?.id

        // CEK LOGIN

        if (currentUserId.isNullOrBlank()) {

            Snackbar.make(

                b.root,

                "Silakan login kembali",

                Snackbar.LENGTH_SHORT

            ).show()

            return
        }

        // CEK BARANG MILIK SENDIRI

        if (!favorite.sellerId.isNullOrBlank() &&
            favorite.sellerId == currentUserId
        ) {

            Snackbar.make(

                b.root,

                "Tidak bisa menambahkan barang milik sendiri",

                Snackbar.LENGTH_SHORT

            ).show()

            return
        }

        // CEGAH SPAM CLICK

        if (!adapter.beginAdd(favorite)) return

        val db = AppDatabase.getInstance(

            requireContext().applicationContext
        )

        val item = CartEntity(

            productName = favorite.productName,

            price = favorite.price,

            quantity = 1,

            imageRes = favorite.imageRes,

            productId = favorite.productId
                ?.takeIf { it > 0 }
        )

        viewLifecycleOwner.lifecycleScope.launch {

            var sudahTersimpan = false

            try {

                val berhasilDitambahkan =

                    withContext(Dispatchers.IO) {

                        db.cartDao().insertCartItem(item)
                    }

                // TRUE = BARANG BARU DITAMBAHKAN
                // FALSE = BARANG SUDAH ADA

                sudahTersimpan = true

                if (_binding === b) {

                    Snackbar.make(

                        b.root,

                        if (berhasilDitambahkan) {

                            "${favorite.productName} ditambahkan ke keranjang"

                        } else {

                            "Barang ini sudah ada di keranjang"
                        },

                        Snackbar.LENGTH_SHORT

                    ).show()
                }

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                if (_binding === b) {

                    Snackbar.make(

                        b.root,

                        "Gagal menambahkan ke keranjang",

                        Snackbar.LENGTH_LONG

                    ).show()
                }

            } finally {

                if (_binding === b) {

                    adapter.finishAdd(

                        favorite,

                        if (sudahTersimpan) {

                            item

                        } else {

                            null
                        }
                    )

                    if (sudahTersimpan) {

                        loadFavorites()
                    }
                }
            }
        }
    }

    // ==============================
    // HAPUS FAVORIT
    // ==============================

    private fun removeFavorite(
        favorite: FavoriteEntity
    ) {

        val b = _binding ?: return

        val db = AppDatabase.getInstance(

            requireContext().applicationContext
        )

        val owner = viewLifecycleOwner

        owner.lifecycleScope.launch {

            try {

                withContext(Dispatchers.IO) {

                    db.favoriteDao().deleteFavorite(favorite)
                }

                if (_binding !== b) return@launch

                loadFavorites()

                Snackbar.make(

                    b.root,

                    "${favorite.productName} dihapus",

                    Snackbar.LENGTH_LONG

                ).setAction("Urungkan") {

                    if (_binding === b) {

                        owner.lifecycleScope.launch {

                            try {

                                withContext(Dispatchers.IO) {

                                    db.favoriteDao()
                                        .insertFavorite(favorite)
                                }

                                if (_binding === b) {

                                    loadFavorites()
                                }

                            } catch (e: CancellationException) {

                                throw e

                            } catch (e: Exception) {

                                if (_binding === b) {

                                    Snackbar.make(

                                        b.root,

                                        "Gagal mengembalikan favorit",

                                        Snackbar.LENGTH_LONG

                                    ).show()
                                }
                            }
                        }
                    }

                }.show()

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                if (_binding === b) {

                    Snackbar.make(

                        b.root,

                        "Gagal menghapus favorit",

                        Snackbar.LENGTH_LONG

                    ).show()
                }
            }
        }
    }

    // ==============================
    // REFRESH SAAT KEMBALI KE FAVORIT
    // ==============================

    override fun onResume() {

        super.onResume()

        (activity as? MainActivity)
            ?.showMainToolbar(true)

        loadFavorites()
    }

    override fun onDestroyView() {

        loadJob?.cancel()

        loadJob = null

        _binding?.rvFavorites?.adapter = null

        _binding = null

        super.onDestroyView()
    }
}