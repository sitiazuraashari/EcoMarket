package com.example.azura_project.ui.content

// Mengubah ringkasan percakapan menjadi baris daftar pesan yang dapat dibuka.

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import com.example.azura_project.R
import com.example.azura_project.data.model.Percakapan
import com.example.azura_project.databinding.ItemMessageBinding

class MessageAdapter(
    private val context: Context,
    private val onChatClick: (Percakapan) -> Unit
) : BaseAdapter() {

    private var messages: List<Percakapan> = emptyList()

    // Mengganti data adapter dan meminta daftar memperbarui item yang terlihat.
    fun updateData(newList: List<Percakapan>) {
        if (messages != newList) {
            messages = newList
            notifyDataSetChanged()
        }
    }

    // Mengembalikan jumlah percakapan yang ditampilkan dalam daftar.
    override fun getCount(): Int = messages.size

    // Mengambil data percakapan pada posisi yang diminta daftar.
    override fun getItem(position: Int): Percakapan {
        return messages[position]
    }

    // Memberikan identitas item berdasarkan posisinya pada daftar.
    override fun getItemId(position: Int): Long {
        return position.toLong()
    }

    // Membuat atau memakai ulang baris daftar lalu mengisinya dengan ringkasan percakapan.
    override fun getView(
        position: Int,
        convertView: View?,
        parent: ViewGroup
    ): View {

        val binding = if (convertView == null) {
            ItemMessageBinding.inflate(
                LayoutInflater.from(context),
                parent,
                false
            )
        } else {
            ItemMessageBinding.bind(convertView)
        }

        val data = getItem(position)

        val nama = data.namaLawan.orEmpty()
            .ifBlank { "Pengguna EcoMarket" }

        val barang = data.namaBarang.orEmpty()
            .ifBlank { "Barang EcoMarket" }

        val pesanTerakhir = data.pesanTerakhir.orEmpty()
            .ifBlank { "Belum ada pesan" }

        // FOTO PROFIL
        binding.avatarImg.setImageResource(R.drawable.profile)

        // NAMA DAN PESAN BELUM DIBACA
        binding.textSender.text =
            if (data.belumDibaca > 0) {
                "$nama (${data.belumDibaca})"
            } else {
                nama
            }

        // NAMA BARANG DAN PESAN TERAKHIR
        binding.textMessage.text =
            "$barang • $pesanTerakhir"

        // BUKA RUANG CHAT
        binding.root.setOnClickListener {
            onChatClick(data)
        }

        return binding.root
    }
}