package com.example.azura_project

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import com.example.azura_project.databinding.FragmentTabDaurUlangBinding

class TabDaurUlangFragment : Fragment() {

    private var _binding: FragmentTabDaurUlangBinding? = null
    private val binding get() = _binding!!

    private val productList = listOf(
        ProductModel("Pot Tanaman Daur Ulang", "Rp15.000", "https://picsum.photos/300/200?random=7"),
        ProductModel("Lampu Hias Botol Kaca", "Rp35.000", "https://picsum.photos/300/200?random=8"),
        ProductModel("Tas Tote Bag Recycled", "Rp45.000", "https://picsum.photos/300/200?random=9"),
        ProductModel("Hiasan Dinding Kayu", "Rp60.000", "https://picsum.photos/300/200?random=10"),
        ProductModel("Tempat Pensil Kaleng", "Rp12.000", "https://picsum.photos/300/200?random=11"),
        ProductModel("Dompet Kain Perca", "Rp20.000", "https://picsum.photos/300/200?random=12")
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTabDaurUlangBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.rvProducts.layoutManager = GridLayoutManager(requireContext(), 2)
        val adapter = ProductAdapter(productList) { item ->
            val intent = Intent(requireContext(), DetailActivity::class.java).apply {
                putExtra(DetailActivity.EXTRA_TITLE, item.name)
                putExtra(DetailActivity.EXTRA_PRICE, item.price)
                putExtra(DetailActivity.EXTRA_IMAGE_RES, R.drawable.novel)
                putExtra(DetailActivity.EXTRA_RATING, "4.9 (850 ulasan)")
                putExtra(DetailActivity.EXTRA_DESC, "Produk kreasi daur ulang unik ramah lingkungan buatan tangan pengrajin EcoMarket.")
            }
            startActivity(intent)
        }
        binding.rvProducts.adapter = adapter
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
