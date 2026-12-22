package com.example.azura_project.ui.shopping

// Mengisi baris keranjang dan meneruskan aksi hapus ke layar keranjang.

import com.example.azura_project.R

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.azura_project.data.entity.CartEntity
import com.example.azura_project.databinding.ItemCartBinding

class CartAdapter(
    private var cartList: List<CartEntity>,
    private val onDeleteClick: (CartEntity) -> Unit
) : RecyclerView.Adapter<CartAdapter.CartViewHolder>() {

    // Menyimpan referensi view satu item agar adapter dapat mengisi ulang tampilannya.
    inner class CartViewHolder(val binding: ItemCartBinding) :
        RecyclerView.ViewHolder(binding.root)

    // Membuat tampilan satu item daftar dan menyimpan referensinya dalam ViewHolder.
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CartViewHolder {
        val binding = ItemCartBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return CartViewHolder(binding)
    }

    // Mengisi tampilan item pada posisi ini dengan data dan menghubungkan tindakan pada item.
    override fun onBindViewHolder(holder: CartViewHolder, position: Int) {
        val item = cartList[position]
        with(holder.binding) {
            txtCartProductName.text = item.productName
            txtCartPrice.text = item.price
            if (item.imageRes != 0) {
                imgCartProduct.setImageResource(item.imageRes)
            } else {
                imgCartProduct.setImageResource(R.drawable.tas)
            }

            btnDeleteCartItem.setOnClickListener {
                onDeleteClick(item)
            }
        }
    }

    // Memberi tahu adapter jumlah item yang tersedia untuk ditampilkan.
    override fun getItemCount(): Int = cartList.size

    // Mengganti data adapter dan meminta daftar memperbarui item yang terlihat.
    fun updateData(newList: List<CartEntity>) {
        cartList = newList
        notifyDataSetChanged()
    }
}
