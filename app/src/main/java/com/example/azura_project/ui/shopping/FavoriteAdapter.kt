package com.example.azura_project.ui.shopping

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.azura_project.R
import com.example.azura_project.data.api.RetrofitClient
import com.example.azura_project.data.entity.CartEntity
import com.example.azura_project.data.entity.FavoriteEntity
import com.example.azura_project.databinding.ItemFavoriteBinding
import com.example.azura_project.ui.product.decodePhotos

class FavoriteAdapter(

    private var favoriteList: List<FavoriteEntity>,

    private val onItemClick: (FavoriteEntity) -> Unit,

    private val onDeleteClick: (FavoriteEntity) -> Unit,

    private val onAddToCartClick: (FavoriteEntity) -> Unit

) : RecyclerView.Adapter<FavoriteAdapter.FavoriteViewHolder>() {

    private var cartItems: List<CartEntity> = emptyList()

    private val pendingIds = mutableSetOf<Int>()

    private var cartStatusLoaded = false

    class FavoriteViewHolder(
        val binding: ItemFavoriteBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        private val cartButton: View =
            binding.btnAddFavoriteToCart

        val originalButtonText =
            (cartButton as? TextView)?.text

        val originalButtonIcon =
            (cartButton as? ImageView)?.drawable

        val originalDescription =
            cartButton.contentDescription
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): FavoriteViewHolder {

        val binding = ItemFavoriteBinding.inflate(

            LayoutInflater.from(parent.context),

            parent,

            false
        )

        return FavoriteViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: FavoriteViewHolder,
        position: Int
    ) {

        val favorite = favoriteList[position]

        with(holder.binding) {

            txtFavoriteProductName.text =
                favorite.productName

            txtFavoritePrice.text =
                favorite.price

            val fallback =

                if (favorite.imageRes != 0) {

                    favorite.imageRes

                } else {

                    R.drawable.tas
                }

            // GAMBAR PRODUK

            Glide.with(imgFavoriteProduct)

                .load(
                    decodePhotos(favorite.photoUrlsJson)
                        .firstOrNull()
                )

                .placeholder(fallback)

                .error(fallback)

                .into(imgFavoriteProduct)

            // BUKA DETAIL

            root.setOnClickListener {

                onItemClick(favorite)
            }

            // HAPUS FAVORIT

            btnDeleteFavoriteItem.setOnClickListener {

                onDeleteClick(favorite)
            }

            // TAMBAH KE KERANJANG

            btnAddFavoriteToCart.setOnClickListener {

                if (canAddToCart(favorite)) {

                    onAddToCartClick(favorite)
                }
            }
        }

        updateCartButton(holder, favorite)
    }

    // ==============================
    // CEK BARANG DI KERANJANG
    // ==============================

    private fun isInCart(favorite: FavoriteEntity): Boolean {

        val productId = favorite.productId
            ?.takeIf { it > 0 }

        return cartItems.any { item ->

            val sameId =
                productId != null &&
                        item.productId == productId

            val sameLegacyName =
                item.productName == favorite.productName &&
                        (item.productId == null ||
                                productId == null)

            sameId || sameLegacyName
        }
    }

    // ==============================
    // CEK PEMILIK BARANG
    // ==============================

    private fun isOwnProduct(
        favorite: FavoriteEntity
    ): Boolean {

        val currentUserId =
            RetrofitClient.getSession()?.user?.id

        return !currentUserId.isNullOrBlank() &&
                !favorite.sellerId.isNullOrBlank() &&
                favorite.sellerId == currentUserId
    }

    private fun canAddToCart(
        favorite: FavoriteEntity
    ): Boolean {

        return cartStatusLoaded &&
                !RetrofitClient.getSession()
                    ?.user?.id.isNullOrBlank() &&
                !isOwnProduct(favorite) &&
                !isInCart(favorite) &&
                favorite.id !in pendingIds
    }

    // ==============================
    // UBAH TAMPILAN TOMBOL CART
    // ==============================

    private fun updateCartButton(
        holder: FavoriteViewHolder,
        favorite: FavoriteEntity
    ) {

        val button: View =
            holder.binding.btnAddFavoriteToCart

        val sudahAda = isInCart(favorite)

        val sedangDiproses =
            favorite.id in pendingIds

        val milikSendiri =
            isOwnProduct(favorite)

        val loginTersedia =
            !RetrofitClient.getSession()
                ?.user?.id.isNullOrBlank()

        button.isEnabled =
            canAddToCart(favorite)

        button.alpha =

            if (button.isEnabled) {

                1f

            } else {

                0.6f
            }

        // KETERANGAN STATUS

        val status = when {

            !loginTersedia -> "Login kembali"

            milikSendiri -> "Barang milikmu"

            sedangDiproses -> "Memproses..."

            !cartStatusLoaded -> "Memeriksa..."

            sudahAda -> "Sudah di Keranjang"

            else -> null
        }

        // JIKA TOMBOL BERUPA BUTTON TEKS

        if (button is TextView) {

            button.text = status
                ?: holder.originalButtonText
                        ?: "Keranjang"
        }

        // JIKA TOMBOL BERUPA IMAGE BUTTON

        if (button is ImageView) {

            if (sudahAda && !milikSendiri) {

                button.setImageResource(
                    android.R.drawable.checkbox_on_background
                )

            } else {

                button.setImageDrawable(
                    holder.originalButtonIcon
                )
            }
        }

        button.contentDescription = status
            ?: holder.originalDescription
                    ?: "Tambah ke keranjang"
    }

    // ==============================
    // PROSES TAMBAH KERANJANG
    // ==============================

    fun beginAdd(favorite: FavoriteEntity): Boolean {

        if (!canAddToCart(favorite)) return false

        pendingIds.add(favorite.id)

        notifyFavoriteChanged(favorite.id)

        return true
    }

    fun finishAdd(
        favorite: FavoriteEntity,
        item: CartEntity? = null
    ) {

        pendingIds.remove(favorite.id)

        if (item != null && !isInCart(favorite)) {

            cartItems = cartItems + item
        }

        notifyDataSetChanged()
    }

    private fun notifyFavoriteChanged(id: Int) {

        val position = favoriteList.indexOfFirst {
            it.id == id
        }

        if (position >= 0) {

            notifyItemChanged(position)
        }
    }

    override fun getItemCount(): Int =

        favoriteList.size

    // ==============================
    // UPDATE DATA FAVORIT DAN CART
    // ==============================

    fun updateData(
        newList: List<FavoriteEntity>,
        newCartItems: List<CartEntity>
    ) {

        favoriteList = newList.toList()

        cartItems = newCartItems.toList()

        cartStatusLoaded = true

        notifyDataSetChanged()
    }
}