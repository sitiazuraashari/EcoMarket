package com.example.azura_project.ui.user

// Mengisi baris profil pengguna dan meneruskan pilihan edit atau hapus ke layar pengelola.



import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.azura_project.data.model.Pengguna
import com.example.azura_project.databinding.ItemSupabasePenggunaBinding

class PenggunaAdapter(
    private var penggunaList: List<Pengguna>,
    private val onEditClick: (Pengguna) -> Unit,
    private val onDeleteClick: (Pengguna) -> Unit
) : RecyclerView.Adapter<PenggunaAdapter.PenggunaViewHolder>() {

    // Menyimpan referensi view satu item agar adapter dapat mengisi ulang tampilannya.
    inner class PenggunaViewHolder(val binding: ItemSupabasePenggunaBinding) :
        RecyclerView.ViewHolder(binding.root)

    // Membuat tampilan satu item daftar dan menyimpan referensinya dalam ViewHolder.
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PenggunaViewHolder {
        val binding = ItemSupabasePenggunaBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return PenggunaViewHolder(binding)
    }

    // Mengisi tampilan item pada posisi ini dengan data dan menghubungkan tindakan pada item.
    override fun onBindViewHolder(holder: PenggunaViewHolder, position: Int) {
        val item = penggunaList[position]
        with(holder.binding) {
            txtPenggunaNama.text = item.nama ?: "Tanpa Nama"
            txtPenggunaRole.text = item.role ?: "Customer / Pengguna"
            txtPenggunaEmail.text = item.email ?: "Email tidak tersedia"
            txtPenggunaPhone.text = item.noTelepon ?: "-"
            txtPenggunaAlamat.text = item.alamat ?: "-"

            btnEditPengguna.setOnClickListener { onEditClick(item) }
            btnDeletePengguna.setOnClickListener { onDeleteClick(item) }
        }
    }

    // Memberi tahu adapter jumlah item yang tersedia untuk ditampilkan.
    override fun getItemCount(): Int = penggunaList.size

    // Mengganti data adapter dan meminta daftar memperbarui item yang terlihat.
    fun updateData(newList: List<Pengguna>) {
        penggunaList = newList
        notifyDataSetChanged()
    }
}
