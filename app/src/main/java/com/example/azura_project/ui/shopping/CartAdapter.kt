package com.example.azura_project.ui.shopping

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

    inner class CartViewHolder(val binding: ItemCartBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CartViewHolder {
        val binding = ItemCartBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return CartViewHolder(binding)
    }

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

    override fun getItemCount(): Int = cartList.size

    fun updateData(newList: List<CartEntity>) {
        cartList = newList
        notifyDataSetChanged()
    }
}
