package com.example.azura_project.ui.content

// Menampilkan daftar percakapan dan memfilter daftar sesuai pilihan pengguna.

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.azura_project.R
import com.example.azura_project.data.model.Percakapan
import com.example.azura_project.data.repository.ChatRepository
import com.example.azura_project.databinding.FragmentMessageBinding
import com.example.azura_project.ui.main.MainActivity
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MessageFragment : Fragment() {
    private var _binding: FragmentMessageBinding? = null
    private lateinit var adapter: MessageAdapter
    private var conversations = emptyList<Percakapan>()

    // Membentuk tampilan fragment dari layout XML agar dapat ditampilkan oleh activity.
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        return FragmentMessageBinding.inflate(inflater, container, false).also { _binding = it }.root
    }

    // Menghubungkan komponen tampilan dengan data dan tindakan setelah view fragment tersedia.
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = _binding ?: return
        adapter = MessageAdapter(requireContext()) { conversation ->
            startActivity(ChatActivity.forConversation(requireContext(), conversation.id))
        }
        b.listMessageItems.adapter = adapter
        // Menghubungkan tombol kembali dengan navigasi ke tampilan sebelumnya.
        b.btnBackMessage.setOnClickListener { requireActivity().onBackPressedDispatcher.onBackPressed() }
        b.chipPenting.visibility = View.GONE
        b.chipGroupFilter.setOnCheckedStateChangeListener { _, _ -> applyFilter() }
        // Menjalankan pekerjaan asinkron sesuai umur layar agar pemuatan tidak memblokir interaksi pengguna.
        viewLifecycleOwner.lifecycleScope.launch {
            // Menjalankan pembaruan hanya selama layar berada pada keadaan lifecycle yang ditentukan.
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                var errorShown = false
                var firstLoad = true
                while (isActive) {
                    try {
                        conversations = ChatRepository.getPercakapan()
                        applyFilter()
                        if (firstLoad && conversations.isEmpty()) {
                            Snackbar.make(b.root, "Belum ada percakapan. Buka produk untuk menghubungi penjual.", Snackbar.LENGTH_LONG).show()
                        }
                        firstLoad = false
                        errorShown = false
                    } catch (e: CancellationException) { throw e }
                    catch (_: Exception) {
                        if (!errorShown) Snackbar.make(b.root, "Pesan belum dapat dimuat. Periksa koneksi dan sesi login.", Snackbar.LENGTH_LONG).show()
                        errorShown = true
                    }
                    delay(5000)
                }
            }
        }
    }

    // Menyaring percakapan sesuai pilihan pengguna lalu memperbarui adapter.
    private fun applyFilter() {
        val b = _binding ?: return
        adapter.updateData(if (b.chipGroupFilter.checkedChipId == R.id.chipBelumDibaca)
            conversations.filter { it.belumDibaca > 0 } else conversations)
    }

    // Menyembunyikan toolbar utama karena daftar pesan mempunyai navigasi sendiri.
    override fun onResume() {
        super.onResume()
        (activity as? MainActivity)?.showMainToolbar(false)
    }

    // Melepas referensi view dan pekerjaan terkait agar fragment tidak memakai tampilan yang sudah dihancurkan.
    override fun onDestroyView() {
        _binding?.listMessageItems?.adapter = null
        _binding = null
        super.onDestroyView()
    }
}
