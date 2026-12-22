package com.example.azura_project.ui.product



import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide

class ProductPhotoAdapter(private val photos: List<String>, private val fallback: Int) : RecyclerView.Adapter<ProductPhotoAdapter.Holder>() {
    class Holder(val image: ImageView) : RecyclerView.ViewHolder(image)
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(ImageView(parent.context).apply {
        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        scaleType = ImageView.ScaleType.FIT_CENTER
    })
    override fun getItemCount() = photos.size.coerceAtLeast(1)
    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.image.contentDescription = if (photos.isEmpty()) "Gambar ilustrasi produk" else "Foto barang ${position + 1} dari ${photos.size}"
        Glide.with(holder.image).load(photos.getOrNull(position)).placeholder(fallback).error(fallback).into(holder.image)
    }
}
