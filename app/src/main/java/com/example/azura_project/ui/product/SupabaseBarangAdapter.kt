package com.example.azura_project.ui.product

import com.example.azura_project.R

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.example.azura_project.data.AppDatabase
import com.example.azura_project.data.entity.FavoriteEntity
import com.example.azura_project.data.model.Barang
import com.example.azura_project.data.api.RetrofitClient
import com.example.azura_project.databinding.ItemProductBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.util.Locale

class SupabaseBarangAdapter(
    private val onItemClick: (Barang) -> Unit,
    private val onEditClick: ((Barang) -> Unit)? = null,
    private val onDeleteClick: ((Barang) -> Unit)? = null,
    private val showEditDelete: Boolean = true
) : RecyclerView.Adapter<SupabaseBarangAdapter.Holder>() {

    private var items: List<Barang> = emptyList()

    class Holder(val binding: ItemProductBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder = Holder(
        ItemProductBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val barang = items[position]
        val context = holder.itemView.context
        val db = AppDatabase.getInstance(context)

        with(holder.binding) {
            val title = barang.namaBarang ?: "Tanpa nama"
            val formattedPrice = NumberFormat.getCurrencyInstance(Locale("id", "ID")).format(barang.harga ?: 0.0)

            tvProductName.text = title
            tvProductPrice.text = formattedPrice
            com.bumptech.glide.Glide.with(imgProduct).load(barang.productPhotos().firstOrNull())
                .placeholder(R.drawable.tas).error(R.drawable.tas).into(imgProduct)

            val currentUserId = RetrofitClient.getSession()?.user?.id
            if (showEditDelete && !currentUserId.isNullOrBlank() && barang.penjualId == currentUserId) {
                layoutActionButtons.visibility = View.VISIBLE
                btnEditProduct.setOnClickListener { onEditClick?.invoke(barang) }
                btnDeleteProduct.setOnClickListener { onDeleteClick?.invoke(barang) }
            } else {
                layoutActionButtons.visibility = View.GONE
            }

            // Check favorite state in Room Database
            CoroutineScope(Dispatchers.IO).launch {
                val isFav = db.favoriteDao().isFavorite(title)
                withContext(Dispatchers.Main) {
                    if (isFav) {
                        btnFavoriteProduct.setColorFilter(Color.parseColor("#E53935"))
                    } else {
                        btnFavoriteProduct.setColorFilter(Color.parseColor("#B0BEC5"))
                    }
                }
            }

            // Favorite Button Click Listener
            btnFavoriteProduct.setOnClickListener {
                CoroutineScope(Dispatchers.IO).launch {
                    val isFav = db.favoriteDao().isFavorite(title)
                    if (isFav) {
                        db.favoriteDao().deleteFavoriteByName(title)
                        withContext(Dispatchers.Main) {
                            btnFavoriteProduct.setColorFilter(Color.parseColor("#B0BEC5"))
                            Toast.makeText(context, "'$title' dihapus dari Favorit", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        val fav = barang.favorite()
                        db.favoriteDao().insertFavorite(fav)
                        withContext(Dispatchers.Main) {
                            btnFavoriteProduct.setColorFilter(Color.parseColor("#E53935"))
                            Toast.makeText(context, "'$title' disimpan ke Favorit ❤️", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }

            root.setOnClickListener { onItemClick(barang) }
            imgProduct.setOnClickListener { onItemClick(barang) }
            tvProductName.setOnClickListener { onItemClick(barang) }
        }
    }

    override fun getItemCount(): Int = items.size

    fun updateData(data: List<Barang>) {
        items = data
        notifyDataSetChanged()
    }
}
