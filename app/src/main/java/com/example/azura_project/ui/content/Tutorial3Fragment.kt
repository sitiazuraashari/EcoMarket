package com.example.azura_project.ui.content

// Menampilkan halaman ketiga pengenalan aplikasi.



import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.azura_project.R

class Tutorial3Fragment : Fragment() {
    // Membentuk tampilan fragment dari layout XML agar dapat ditampilkan oleh activity.
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_tutorial3, container, false)
    }
}
