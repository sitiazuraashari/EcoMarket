package com.example.azura_project.ui.content

// Menyediakan tiga halaman tutorial untuk komponen geser ViewPager2.



import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter

class TutorialFragmentAdapter(
    activity: FragmentActivity,
    private val fragments: List<Fragment>
) : FragmentStateAdapter(activity) {

    // Memberi tahu adapter jumlah item yang tersedia untuk ditampilkan.
    override fun getItemCount(): Int = fragments.size

    // Memilih fragment tutorial berdasarkan nomor halaman yang diminta ViewPager2.
    override fun createFragment(position: Int): Fragment = fragments[position]
}
