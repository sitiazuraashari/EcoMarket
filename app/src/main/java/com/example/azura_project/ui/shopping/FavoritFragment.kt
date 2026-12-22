package com.example.azura_project.ui.shopping

// Menampilkan favorit akun aktif serta menangani buka detail, tambah ke keranjang, dan hapus favorit.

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

    private var displayedOwnerId: String? = null

    // Mengambil ID pengguna yang sedang login untuk pemeriksaan kepemilikan data.
    private fun currentUserId(): String? =
        RetrofitClient.getSession()?.user?.id
            ?.takeIf { it.isNotBlank() }

    // Memastikan favorit berasal dari akun yang sedang aktif sebelum membuka atau mengubahnya.
    private fun ownsFavorite(
        favorite: FavoriteEntity
    ): Boolean {

        return favorite.ownerId.isNotBlank() &&
                favorite.ownerId == currentUserId()
    }

    // Membentuk tampilan fragment dari layout XML agar dapat ditampilkan oleh activity.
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

    // Menghubungkan komponen tampilan dengan data dan tindakan setelah view fragment tersedia.
    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {

        super.onViewCreated(view, savedInstanceState)

        RetrofitClient.init(requireContext())

        adapter = FavoriteAdapter(

            favoriteList = emptyList(),

            onItemClick = {
                openDetail(it)
            },

            onDeleteClick = {
                removeFavorite(it)
            },

            onAddToCartClick = {
                addFavoriteToCart(it)
            }
        )

        binding.rvFavorites.layoutManager =
            LinearLayoutManager(requireContext())

        binding.rvFavorites.adapter = adapter
    }

    // Buka detail produk favorit

    // Membuka detail produk dengan membawa data barang yang dipilih.
    private fun openDetail(
        favorite: FavoriteEntity
    ) {

        if (!ownsFavorite(favorite)) {

            loadFavorites()

            return
        }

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
                favorite.imageRes.takeIf {
                    it != 0
                } ?: R.drawable.tas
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

    // Ambil data favorit akun aktif

    // Memuat favorit milik akun aktif dan isi keranjang, lalu mengabaikan hasil jika akun atau view sudah berganti.
    private fun loadFavorites() {

        val b = _binding ?: return

        val ownerId = currentUserId()

        loadJob?.cancel()

        if (
            displayedOwnerId != ownerId ||
            ownerId == null
        ) {

            displayedOwnerId = ownerId

            adapter.updateData(
                emptyList(),
                emptyList()
            )

            b.rvFavorites.visibility = View.GONE

            b.layoutEmptyFavorites.visibility =
                View.VISIBLE
        }

        if (ownerId == null) return

        val db = AppDatabase.getInstance(
            requireContext().applicationContext
        )

        // Menjalankan pekerjaan asinkron sesuai umur layar agar pemuatan tidak memblokir interaksi pengguna.
        loadJob = viewLifecycleOwner.lifecycleScope.launch {

            try {

                // Membaca favorit akun dan keranjang bersama-sama untuk mengisi kartu serta status tombol tambah.
                val (favorites, cartItems) =
                    // Memindahkan operasi berkas atau database ke thread IO agar thread tampilan tetap responsif.
                    withContext(Dispatchers.IO) {

                        Pair(
                            db.favoriteDao()
                                .getAllFavorites(ownerId),

                            db.cartDao()
                                .getAllCartItems()
                        )
                    }

                if (
                    _binding !== b ||
                    currentUserId() != ownerId
                ) {
                    return@launch
                }

                adapter.updateData(
                    favorites,
                    cartItems
                )

                b.rvFavorites.visibility =
                    if (favorites.isEmpty()) {
                        View.GONE
                    } else {
                        View.VISIBLE
                    }

                b.layoutEmptyFavorites.visibility =
                    if (favorites.isEmpty()) {
                        View.VISIBLE
                    } else {
                        View.GONE
                    }

            } catch (e: CancellationException) {

                throw e

            } catch (_: Exception) {

                if (
                    _binding === b &&
                    currentUserId() == ownerId
                ) {

                    Snackbar.make(
                        b.root,
                        "Gagal memuat favorit",
                        Snackbar.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    // Tambahkan favorit ke keranjang

    // Menyalin favorit ke keranjang setelah memeriksa pemilik, penjual, dan status proses penambahan.
    private fun addFavoriteToCart(
        favorite: FavoriteEntity
    ) {

        val b = _binding ?: return

        val ownerId = currentUserId()

        if (
            ownerId == null ||
            favorite.ownerId != ownerId
        ) {

            Snackbar.make(
                b.root,
                "Silakan login kembali",
                Snackbar.LENGTH_SHORT
            ).show()

            loadFavorites()

            return
        }

        // Mencegah akun menambahkan barang miliknya sendiri ke keranjang.
        if (favorite.sellerId == ownerId) {

            Snackbar.make(
                b.root,
                "Tidak bisa menambahkan barang milik sendiri",
                Snackbar.LENGTH_SHORT
            ).show()

            return
        }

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

        // Menjalankan pekerjaan asinkron sesuai umur layar agar pemuatan tidak memblokir interaksi pengguna.
        viewLifecycleOwner.lifecycleScope.launch {

            var sudahTersimpan = false

            try {

                val berhasilDitambahkan =
                    // Memindahkan operasi berkas atau database ke thread IO agar thread tampilan tetap responsif.
                    withContext(Dispatchers.IO) {

                        db.cartDao().insertCartItem(item)
                    }

                sudahTersimpan = true

                if (
                    _binding === b &&
                    currentUserId() == ownerId
                ) {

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

            } catch (_: Exception) {

                if (
                    _binding === b &&
                    currentUserId() == ownerId
                ) {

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

    // Hapus favorit akun aktif

    // Menghapus favorit akun aktif dan menyediakan tindakan untuk mengembalikan penghapusan.
    private fun removeFavorite(
        favorite: FavoriteEntity
    ) {

        val b = _binding ?: return

        val ownerId = currentUserId() ?: return

        if (favorite.ownerId != ownerId) {

            loadFavorites()

            return
        }

        val db = AppDatabase.getInstance(
            requireContext().applicationContext
        )

        val viewOwner = viewLifecycleOwner

        // Menjalankan pekerjaan asinkron sesuai umur layar agar pemuatan tidak memblokir interaksi pengguna.
        viewOwner.lifecycleScope.launch {

            try {

                val deleted =
                    // Memindahkan operasi berkas atau database ke thread IO agar thread tampilan tetap responsif.
                    withContext(Dispatchers.IO) {

                        db.favoriteDao().deleteFavorite(
                            ownerId,
                            favorite.id
                        )
                    }

                if (
                    _binding !== b ||
                    currentUserId() != ownerId
                ) {
                    return@launch
                }

                loadFavorites()

                if (deleted == 0) return@launch

                Snackbar.make(
                    b.root,
                    "${favorite.productName} dihapus",
                    Snackbar.LENGTH_LONG
                ).setAction("Urungkan") {

                    if (
                        _binding === b &&
                        currentUserId() == ownerId
                    ) {

                        // Menjalankan pekerjaan asinkron sesuai umur layar agar pemuatan tidak memblokir interaksi pengguna.
                        viewOwner.lifecycleScope.launch {

                            try {

                                // Memindahkan operasi berkas atau database ke thread IO agar thread tampilan tetap responsif.
                                withContext(Dispatchers.IO) {

                                    db.favoriteDao()
                                        .insertFavorite(
                                            favorite.copy(id = 0)
                                        )
                                }

                                if (
                                    _binding === b &&
                                    currentUserId() == ownerId
                                ) {
                                    loadFavorites()
                                }

                            } catch (e: CancellationException) {

                                throw e

                            } catch (_: Exception) {

                                if (
                                    _binding === b &&
                                    currentUserId() == ownerId
                                ) {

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

            } catch (_: Exception) {

                if (
                    _binding === b &&
                    currentUserId() == ownerId
                ) {

                    Snackbar.make(
                        b.root,
                        "Gagal menghapus favorit",
                        Snackbar.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    // Menyegarkan tampilan atau data yang diperlukan ketika pengguna kembali ke layar ini.
    override fun onResume() {

        super.onResume()

        (activity as? MainActivity)
            ?.showMainToolbar(true)

        loadFavorites()
    }

    // Melepas referensi view dan pekerjaan terkait agar fragment tidak memakai tampilan yang sudah dihancurkan.
    override fun onDestroyView() {

        loadJob?.cancel()

        loadJob = null

        displayedOwnerId = null

        _binding?.rvFavorites?.adapter = null

        _binding = null

        super.onDestroyView()
    }
}