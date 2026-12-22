package com.example.azura_project.ui.shopping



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

    inner class HistoryViewHolder(val binding: ItemHistoryBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryViewHolder {
        val binding = ItemHistoryBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return HistoryViewHolder(binding)
    }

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

    override fun getItemCount(): Int = historyList.size

    fun updateData(newList: List<CheckoutEntity>) {
        historyList = newList
        notifyDataSetChanged()
    }
}
