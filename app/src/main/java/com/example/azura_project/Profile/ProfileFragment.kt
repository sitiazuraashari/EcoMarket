package com.example.azura_project.Profile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.example.azura_project.HistoryActivity
import com.example.azura_project.LoginActivity
import com.example.azura_project.MainActivity
import com.example.azura_project.PenggunaActivity
import com.example.azura_project.databinding.FragmentProfileBinding

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val sharedPref = requireContext().getSharedPreferences("user_pref", Context.MODE_PRIVATE)
        val userEmail = sharedPref.getString("email", "azura@ecomarket.com")
        binding.txtEmail.text = userEmail

        val openHistory = View.OnClickListener {
            val intent = Intent(requireContext(), HistoryActivity::class.java)
            startActivity(intent)
        }

        binding.btnRiwayatPemesanan.setOnClickListener(openHistory)
        binding.layoutRiwayatContent.setOnClickListener(openHistory)

        val openPengguna = View.OnClickListener {
            val intent = Intent(requireContext(), PenggunaActivity::class.java)
            startActivity(intent)
        }

        binding.btnKelolaPengguna.setOnClickListener(openPengguna)
        binding.layoutPenggunaContent.setOnClickListener(openPengguna)

        binding.btnLogout.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Logout")
                .setMessage("Yakin mau logout?")
                .setPositiveButton("Ya") { _, _ ->
                    sharedPref.edit().clear().apply()
                    val intent = Intent(requireContext(), LoginActivity::class.java)
                    startActivity(intent)
                    requireActivity().finish()
                }
                .setNegativeButton("Tidak", null)
                .show()
        }
    }

    override fun onResume() {
        super.onResume()
        (activity as? MainActivity)?.showMainToolbar(true)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
