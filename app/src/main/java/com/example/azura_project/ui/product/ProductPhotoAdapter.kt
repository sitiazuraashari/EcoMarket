package com.example.azura_project.ui.product

// Menampilkan setiap foto produk sebagai halaman pada galeri geser.



import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide

class ProductPhotoAdapter(private val photos: List<String>, private val fallback: Int) : RecyclerView.Adapter<ProductPhotoAdapter.Holder>() {
    // Menyimpan referensi view satu item agar adapter dapat mengisi ulang tampilannya.
    class Holder(val image: ImageView) : RecyclerView.ViewHolder(image)
    // Membuat tampilan satu item daftar dan menyimpan referensinya dalam ViewHolder.
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(ImageView(parent.context).apply {
        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        scaleType = ImageView.ScaleType.FIT_CENTER
    })
    // Memberi tahu adapter jumlah item yang tersedia untuk ditampilkan.
    override fun getItemCount() = photos.size.coerceAtLeast(1)
    // Mengisi tampilan item pada posisi ini dengan data dan menghubungkan tindakan pada item.
    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.image.contentDescription = if (photos.isEmpty()) "Gambar ilustrasi produk" else "Foto barang ${position + 1} dari ${photos.size}"
        Glide.with(holder.image).load(photos.getOrNull(position)).placeholder(fallback).error(fallback).into(holder.image)
    }
}
