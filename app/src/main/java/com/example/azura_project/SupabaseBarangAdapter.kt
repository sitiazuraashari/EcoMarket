package com.example.azura_project

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.azura_project.data.model.Barang
import com.example.azura_project.databinding.ItemProductBinding
import java.text.NumberFormat
import java.util.Locale

class SupabaseBarangAdapter(
    private val onItemClick: (Barang) -> Unit,
    private val onEditClick: (Barang) -> Unit,
    private val onDeleteClick: (Barang) -> Unit
) : RecyclerView.Adapter<SupabaseBarangAdapter.Holder>() {

    private var items: List<Barang> = emptyList()

    class Holder(val binding: ItemProductBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder = Holder(
        ItemProductBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val barang = items[position]
        with(holder.binding) {
            tvProductName.text = barang.namaBarang ?: "Tanpa nama"
            tvProductPrice.text = NumberFormat.getCurrencyInstance(
                Locale("id", "ID")
            ).format(barang.harga ?: 0.0)

            root.setOnClickListener { onItemClick(barang) }
            imgProduct.setOnClickListener { onItemClick(barang) }
            tvProductName.setOnClickListener { onItemClick(barang) }
            btnEditProduct.setOnClickListener { onEditClick(barang) }
            btnDeleteProduct.setOnClickListener { onDeleteClick(barang) }
        }
    }

    override fun getItemCount(): Int = items.size

    fun updateData(data: List<Barang>) {
        items = data
        notifyDataSetChanged()
    }
}
