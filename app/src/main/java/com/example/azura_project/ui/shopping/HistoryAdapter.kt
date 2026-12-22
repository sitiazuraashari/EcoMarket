package com.example.azura_project.ui.shopping

// Mengisi baris riwayat checkout lokal dengan data penerima, barang, harga, dan waktu.



import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.azura_project.data.entity.CheckoutEntity
import com.example.azura_project.databinding.ItemHistoryBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryAdapter(
    private var historyList: List<CheckoutEntity>,
    private val onDeleteClick: (CheckoutEntity) -> Unit
) : RecyclerView.Adapter<HistoryAdapter.HistoryViewHolder>() {

    // Menyimpan referensi view satu item agar adapter dapat mengisi ulang tampilannya.
    inner class HistoryViewHolder(val binding: ItemHistoryBinding) :
        RecyclerView.ViewHolder(binding.root)

    // Membuat tampilan satu item daftar dan menyimpan referensinya dalam ViewHolder.
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryViewHolder {
        val binding = ItemHistoryBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return HistoryViewHolder(binding)
    }

    // Mengisi tampilan item pada posisi ini dengan data dan menghubungkan tindakan pada item.
    override fun onBindViewHolder(holder: HistoryViewHolder, position: Int) {
        val item = historyList[position]
        with(holder.binding) {
            txtHistoryProductName.text = item.productName
            txtHistoryPrice.text = item.price
            txtHistoryFullName.text = ": ${item.fullName}"
            txtHistoryPhone.text = ": ${item.phone}"
            txtHistoryAddress.text = ": ${item.address}"

            val dateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
            txtHistoryDate.text = dateFormat.format(Date(item.createdAt))

            btnDeleteHistory.setOnClickListener {
                onDeleteClick(item)
            }
        }
    }

    // Memberi tahu adapter jumlah item yang tersedia untuk ditampilkan.
    override fun getItemCount(): Int = historyList.size

    // Mengganti data adapter dan meminta daftar memperbarui item yang terlihat.
    fun updateData(newList: List<CheckoutEntity>) {
        historyList = newList
        notifyDataSetChanged()
    }
}
