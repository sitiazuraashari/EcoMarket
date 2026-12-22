package com.example.azura_project.ui.user

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.example.azura_project.data.repository.UserProfileRepository
import com.example.azura_project.ui.shopping.OrderListActivity
import com.example.azura_project.ui.shopping.NotificationsActivity
import com.example.azura_project.ui.shopping.SellerReviewsActivity
import com.example.azura_project.data.api.RetrofitClient
import com.example.azura_project.databinding.FragmentProfileBinding
import com.example.azura_project.ui.main.MainActivity

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null

    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        _binding = FragmentProfileBinding.inflate(
            inflater,
            container,
            false
        )

        return binding.root
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {

        super.onViewCreated(view, savedInstanceState)

        RetrofitClient.init(requireContext())

        setupActions()
    }

    // ==============================
    // LOAD PROFILE
    // ==============================

    private fun loadProfile() {
        val profiles = UserProfileRepository(requireContext())
        val cached = profiles.cached()
        binding.txtNama.text = cached.name
        binding.txtEmail.text = cached.email
        viewLifecycleOwner.lifecycleScope.launch {
            val updated = profiles.refresh()
            _binding?.let {
                it.txtNama.text = updated.name
                it.txtEmail.text = updated.email
            }
        }
    }

    // ==============================
    // PROFILE ACTIONS
    // ==============================

    private fun setupActions() {

        // RIWAYAT PEMESANAN

        val openHistory = View.OnClickListener {

            val intent = Intent(
                requireContext(),
                OrderListActivity::class.java
            )

            startActivity(intent)
        }

        binding.btnRiwayatPemesanan
            .setOnClickListener(openHistory)

        binding.layoutRiwayatContent
            .setOnClickListener(openHistory)

        binding.btnNotifications.setOnClickListener {
            startActivity(Intent(requireContext(), NotificationsActivity::class.java))
        }
        binding.btnMyReputation.setOnClickListener {
            val userId = RetrofitClient.getSession()?.user?.id
            if (userId != null) startActivity(SellerReviewsActivity.intent(requireContext(), userId))
            else startActivity(Intent(requireContext(), LoginActivity::class.java))
        }

        // KELOLA INFORMASI PENGGUNA

        val openPengguna = View.OnClickListener {

            val intent = Intent(
                requireContext(),
                PenggunaActivity::class.java
            )

            startActivity(intent)
        }

        binding.btnKelolaPengguna
            .setOnClickListener(openPengguna)

        binding.layoutPenggunaContent
            .setOnClickListener(openPengguna)

        // LOGOUT

        binding.btnLogout.setOnClickListener {

            showLogoutDialog()
        }
    }

    // ==============================
    // LOGOUT CONFIRMATION
    // ==============================

    private fun showLogoutDialog() {

        AlertDialog.Builder(requireContext())

            .setTitle("Logout")

            .setMessage("Yakin mau logout?")

            .setPositiveButton("Ya") { _, _ ->

                logout()
            }

            .setNegativeButton("Tidak", null)

            .show()
    }

    // ==============================
    // LOGOUT PROCESS
    // ==============================

    private fun logout() {

        // Hapus token dan sesi Supabase

        RetrofitClient.clearSession()

        // Hapus informasi login lokal

        val sharedPref = requireContext()
            .getSharedPreferences(
                "user_pref",
                Context.MODE_PRIVATE
            )

        sharedPref.edit()
            .clear()
            .apply()

        // Kembali ke halaman login

        val intent = Intent(
            requireContext(),
            LoginActivity::class.java
        )

        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)

        requireActivity().finish()
    }

    // ==============================
    // FRAGMENT LIFECYCLE
    // ==============================

    override fun onResume() {

        super.onResume()

        (activity as? MainActivity)
            ?.showMainToolbar(true)

        loadProfile()
    }

    override fun onDestroyView() {

        super.onDestroyView()

        _binding = null
    }
}
