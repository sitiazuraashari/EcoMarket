package com.example.azura_project.ui.product

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.azura_project.R
import com.example.azura_project.data.AppDatabase
import com.example.azura_project.data.api.RetrofitClient
import com.example.azura_project.data.entity.favoriteProductKey
import com.example.azura_project.data.model.Barang
import com.example.azura_project.databinding.ItemProductBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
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

    private var scope = createScope()

    private val pending = mutableSetOf<Pair<String, String>>()

    private val favoriteColor = Color.parseColor("#E53935")
    private val normalColor = Color.parseColor("#B0BEC5")

    private fun createScope() =
        CoroutineScope(
            SupervisorJob() + Dispatchers.Main.immediate
        )

    private fun currentUserId(): String? =
        RetrofitClient.getSession()?.user?.id
            ?.takeIf { it.isNotBlank() }

    class Holder(
        val binding: ItemProductBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        var favoriteJob: Job? = null
        var bindToken: Any? = null
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): Holder {

        return Holder(
            ItemProductBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(
        holder: Holder,
        position: Int
    ) {

        val barang = items[position]

        val context = holder.itemView.context

        val db = AppDatabase.getInstance(
            context.applicationContext
        )

        val userId = currentUserId()

        val title = barang.namaBarang ?: "Tanpa nama"

        val price = NumberFormat
            .getCurrencyInstance(Locale("id", "ID"))
            .format(barang.harga ?: 0.0)

        holder.favoriteJob?.cancel()

        val token = Any()

        holder.bindToken = token

        with(holder.binding) {

            tvProductName.text = title
            tvProductPrice.text = price

            Glide.with(imgProduct)
                .load(
                    barang.productPhotos().firstOrNull()
                )
                .placeholder(R.drawable.tas)
                .error(R.drawable.tas)
                .into(imgProduct)

            // Tombol edit dan hapus hanya untuk pemilik barang

            val ownProduct =
                showEditDelete &&
                        userId != null &&
                        barang.penjualId == userId

            layoutActionButtons.visibility =
                if (ownProduct) {
                    View.VISIBLE
                } else {
                    View.GONE
                }

            btnEditProduct.setOnClickListener {

                if (
                    userId != null &&
                    currentUserId() == userId &&
                    barang.penjualId == userId
                ) {
                    onEditClick?.invoke(barang)
                }
            }

            btnDeleteProduct.setOnClickListener {

                if (
                    userId != null &&
                    currentUserId() == userId &&
                    barang.penjualId == userId
                ) {
                    onDeleteClick?.invoke(barang)
                }
            }

            // Buka detail produk

            val openDetail = View.OnClickListener {
                onItemClick(barang)
            }

            root.setOnClickListener(openDetail)
            imgProduct.setOnClickListener(openDetail)
            tvProductName.setOnClickListener(openDetail)

            // Reset status favorit

            btnFavoriteProduct.setColorFilter(normalColor)

            btnFavoriteProduct.isEnabled = false

            btnFavoriteProduct.setOnClickListener(null)

            if (userId == null) return

            val productId = barang.id
                ?.toLong()
                ?.takeIf { it > 0L }

            val productKey = favoriteProductKey(
                productId,
                title
            )

            val pendingKey = userId to productKey

            if (pendingKey in pending) return

            // Periksa favorit berdasarkan akun

            holder.favoriteJob = scope.launch {

                try {

                    val isFavorite = withContext(
                        Dispatchers.IO
                    ) {

                        db.favoriteDao().isFavorite(
                            userId,
                            productKey
                        )
                    }

                    if (
                        holder.bindToken === token &&
                        currentUserId() == userId
                    ) {

                        btnFavoriteProduct.setColorFilter(
                            if (isFavorite) {
                                favoriteColor
                            } else {
                                normalColor
                            }
                        )

                        btnFavoriteProduct.isEnabled =
                            pendingKey !in pending
                    }

                } catch (e: CancellationException) {

                    throw e

                } catch (_: Exception) {

                    if (
                        holder.bindToken === token &&
                        currentUserId() == userId
                    ) {
                        btnFavoriteProduct.isEnabled = true
                    }
                }
            }

            // Tambah atau hapus favorit

            btnFavoriteProduct.setOnClickListener {

                if (
                    holder.bindToken !== token ||
                    currentUserId() != userId
                ) {
                    return@setOnClickListener
                }

                if (!pending.add(pendingKey)) {
                    return@setOnClickListener
                }

                btnFavoriteProduct.isEnabled = false

                val activeScope = scope

                activeScope.launch {

                    try {

                        val item = barang.favorite().copy(
                            id = 0,
                            productName = title,
                            productId = productId,
                            sellerId = barang.penjualId,
                            ownerId = userId,
                            productKey = productKey
                        )

                        val added = withContext(
                            Dispatchers.IO
                        ) {

                            db.favoriteDao()
                                .toggleFavorite(item)
                        }

                        if (currentUserId() == userId) {

                            Toast.makeText(
                                context,
                                if (added) {
                                    "'$title' disimpan ke Favorit"
                                } else {
                                    "'$title' dihapus dari Favorit"
                                },
                                Toast.LENGTH_SHORT
                            ).show()
                        }

                    } catch (e: CancellationException) {

                        throw e

                    } catch (_: Exception) {

                        if (currentUserId() == userId) {

                            Toast.makeText(
                                context,
                                "Gagal memperbarui favorit",
                                Toast.LENGTH_SHORT
                            ).show()
                        }

                    } finally {

                        pending.remove(pendingKey)

                        if (
                            activeScope.isActive &&
                            currentUserId() == userId
                        ) {
                            notifyDataSetChanged()
                        }
                    }
                }
            }
        }
    }

    override fun getItemCount(): Int =
        items.size

    fun updateData(data: List<Barang>) {

        items = data.toList()

        notifyDataSetChanged()
    }

    override fun onViewRecycled(holder: Holder) {

        holder.favoriteJob?.cancel()

        holder.bindToken = null

        super.onViewRecycled(holder)
    }

    override fun onAttachedToRecyclerView(
        recyclerView: RecyclerView
    ) {

        super.onAttachedToRecyclerView(recyclerView)

        if (!scope.isActive) {
            scope = createScope()
        }
    }

    override fun onDetachedFromRecyclerView(
        recyclerView: RecyclerView
    ) {

        scope.cancel()

        pending.clear()

        super.onDetachedFromRecyclerView(recyclerView)
    }
}