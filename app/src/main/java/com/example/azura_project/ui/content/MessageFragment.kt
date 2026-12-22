package com.example.azura_project.ui.content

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

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        return FragmentMessageBinding.inflate(inflater, container, false).also { _binding = it }.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = _binding ?: return
        adapter = MessageAdapter(requireContext()) { conversation ->
            startActivity(ChatActivity.forConversation(requireContext(), conversation.id))
        }
        b.listMessageItems.adapter = adapter
        b.btnBackMessage.setOnClickListener { requireActivity().onBackPressedDispatcher.onBackPressed() }
        b.chipPenting.visibility = View.GONE
        b.chipGroupFilter.setOnCheckedStateChangeListener { _, _ -> applyFilter() }
        viewLifecycleOwner.lifecycleScope.launch {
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

    private fun applyFilter() {
        val b = _binding ?: return
        adapter.updateData(if (b.chipGroupFilter.checkedChipId == R.id.chipBelumDibaca)
            conversations.filter { it.belumDibaca > 0 } else conversations)
    }

    override fun onResume() {
        super.onResume()
        (activity as? MainActivity)?.showMainToolbar(false)
    }

    override fun onDestroyView() {
        _binding?.listMessageItems?.adapter = null
        _binding = null
        super.onDestroyView()
    }
}
