package com.example.azura_project.ui.user



import android.content.Context
import android.content.Intent
import com.example.azura_project.data.api.RetrofitClient
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.example.azura_project.ui.shopping.HistoryActivity
import com.example.azura_project.ui.shopping.OrderListActivity
import com.example.azura_project.ui.shopping.NotificationsActivity
import com.example.azura_project.ui.shopping.SellerReviewsActivity
import com.example.azura_project.ui.user.LoginActivity
import com.example.azura_project.ui.main.MainActivity
import com.example.azura_project.ui.user.PenggunaActivity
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
        val userEmail = sharedPref.getString("email", "")
        binding.txtEmail.text = userEmail
        binding.txtNama.text = sharedPref.getString("nama", null) ?: "Pengguna EcoMarket"

        val openHistory = View.OnClickListener {
            val intent = Intent(requireContext(), OrderListActivity::class.java)
            startActivity(intent)
        }

        binding.btnRiwayatPemesanan.setOnClickListener(openHistory)
        binding.layoutRiwayatContent.setOnClickListener(openHistory)
        binding.btnNotifications.setOnClickListener {
            startActivity(Intent(requireContext(), NotificationsActivity::class.java))
        }
        binding.btnMyReputation.setOnClickListener {
            RetrofitClient.getSession()?.user?.id?.let {
                startActivity(SellerReviewsActivity.intent(requireContext(), it))
            }
        }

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
                    RetrofitClient.clearSession()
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
