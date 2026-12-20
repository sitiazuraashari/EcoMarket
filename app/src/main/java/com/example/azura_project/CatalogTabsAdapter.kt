package com.example.azura_project

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter

class CatalogTabsAdapter(
    activity: FragmentActivity,
    private val searchQuery: String? = null,
    private val category: String = ""
) : FragmentStateAdapter(activity) {

    override fun getItemCount(): Int = 2

    override fun createFragment(position: Int): Fragment {
        return when (position) {
            0 -> TabBarangBekasFragment.newInstance(searchQuery, category)
            1 -> TabDaurUlangFragment()
            else -> throw IllegalStateException("Posisi tidak valid")
        }
    }
}
