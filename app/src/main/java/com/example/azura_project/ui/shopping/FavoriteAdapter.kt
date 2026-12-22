package com.example.azura_project.ui.shopping

import com.example.azura_project.ui.product.favorite
import com.example.azura_project.ui.product.decodePhotos
import com.example.azura_project.R

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.azura_project.data.entity.FavoriteEntity
import com.example.azura_project.databinding.ItemFavoriteBinding

class FavoriteAdapter(
    private var favoriteList: List<FavoriteEntity>,
    private val onItemClick: (FavoriteEntity) -> Unit,
    private val onDeleteClick: (FavoriteEntity) -> Unit,
    private val onAddToCartClick: (FavoriteEntity) -> Unit
) : RecyclerView.Adapter<FavoriteAdapter.FavoriteViewHolder>() {

    class FavoriteViewHolder(val binding: ItemFavoriteBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FavoriteViewHolder {
        val binding = ItemFavoriteBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return FavoriteViewHolder(binding)
    }

    override fun onBindViewHolder(holder: FavoriteViewHolder, position: Int) {
        val favorite = favoriteList[position]
        with(holder.binding) {
            txtFavoriteProductName.text = favorite.productName
            txtFavoritePrice.text = favorite.price
            imgFavoriteProduct.setImageResource(
                if (favorite.imageRes != 0) favorite.imageRes else R.drawable.tas
            )
            com.bumptech.glide.Glide.with(imgFavoriteProduct)
                .load(decodePhotos(favorite.photoUrlsJson).firstOrNull())
                .placeholder(if (favorite.imageRes != 0) favorite.imageRes else R.drawable.tas)
                .error(if (favorite.imageRes != 0) favorite.imageRes else R.drawable.tas)
                .into(imgFavoriteProduct)
            btnAddFavoriteToCart.setOnClickListener { onAddToCartClick(favorite) }
            root.setOnClickListener { onItemClick(favorite) }
            btnDeleteFavoriteItem.setOnClickListener { onDeleteClick(favorite) }
        }
    }

    override fun getItemCount(): Int = favoriteList.size

    fun updateData(newList: List<FavoriteEntity>) {
        favoriteList = newList
        notifyDataSetChanged()
    }
}
