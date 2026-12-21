package com.example.azura_project.ui.content

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.azura_project.data.repository.ChatRepository
import com.example.azura_project.databinding.ActivityChatBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class ChatActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChatBinding
    private lateinit var adapter: ChatAdapter

    private var percakapanId: String? = null
    private var currentUserId: String? = null
    private var isSending = false

    private val chatMutex = Mutex()

    companion object {
        const val EXTRA_BARANG_ID = "extra_barang_id"
        const val EXTRA_PERCAKAPAN_ID = "extra_percakapan_id"

        fun forProduct(
            context: Context,
            barangId: Long
        ): Intent {
            return Intent(context, ChatActivity::class.java)
                .putExtra(EXTRA_BARANG_ID, barangId)
        }

        fun forConversation(
            context: Context,
            percakapanId: String
        ): Intent {
            return Intent(context, ChatActivity::class.java)
                .putExtra(EXTRA_PERCAKAPAN_ID, percakapanId)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        binding = ActivityChatBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupWindowInsets()
        setupNavigation()
        setupActions()

        binding.btnSendMessage.isEnabled = false

        startChat()
    }

    // WINDOW INSETS
    private fun setupWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(
            binding.root
        ) { view, insets ->

            val padding = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or
                        WindowInsetsCompat.Type.ime()
            )

            view.setPadding(
                padding.left,
                padding.top,
                padding.right,
                padding.bottom
            )

            insets
        }
    }

    // NAVIGATION
    private fun setupNavigation() {
        binding.btnBackChat.setOnClickListener {
            finish()
        }
    }

    private fun setupActions() {
        binding.btnSendMessage.setOnClickListener {
            sendMessage()
        }
    }

    // MEMULAI PERCAKAPAN
    private fun startChat() {

        lifecycleScope.launch {

            repeatOnLifecycle(Lifecycle.State.STARTED) {

                while (isActive) {

                    try {

                        if (percakapanId == null) {
                            setupConversation()
                        }

                        chatMutex.withLock {
                            refreshMessages()
                        }

                    } catch (e: CancellationException) {
                        throw e

                    } catch (e: Exception) {
                        showStatus(
                            e.localizedMessage
                                ?: "Gagal memuat percakapan"
                        )
                    }

                    delay(3000)
                }
            }
        }
    }

    // SETUP IDENTITAS PEMBELI / PENJUAL
    private suspend fun setupConversation() {

        val userId = ChatRepository.getCurrentUserId()

        val idFromIntent = intent.getStringExtra(
            EXTRA_PERCAKAPAN_ID
        )

        val barangId = intent.getLongExtra(
            EXTRA_BARANG_ID,
            -1L
        )

        val chatId = if (!idFromIntent.isNullOrBlank()) {

            idFromIntent

        } else {

            if (barangId <= 0) {
                throw Exception("ID barang tidak tersedia")
            }

            ChatRepository.bukaPercakapan(barangId)
        }

        val conversation = ChatRepository.getPercakapan()
            .firstOrNull { it.id == chatId }
            ?: throw Exception("Percakapan tidak ditemukan")

        currentUserId = userId
        percakapanId = chatId

        binding.txtChatName.text = conversation.namaLawan
            .ifBlank { "Pengguna" }

        binding.txtChatProduct.text =
            conversation.namaBarang

        adapter = ChatAdapter(userId)

        binding.rvChat.layoutManager =
            LinearLayoutManager(this).apply {
                stackFromEnd = true
            }

        binding.rvChat.adapter = adapter

        binding.btnSendMessage.isEnabled = true
    }

    // PERIKSA AKUN YANG LOGIN
    private suspend fun checkCurrentUser() {
        val activeUser = ChatRepository.getCurrentUserId()

        if (activeUser != currentUserId) {
            binding.btnSendMessage.isEnabled = false
            throw Exception("Sesi berubah. Silakan buka ulang chat.")
        }
    }

    // AMBIL PESAN DARI SUPABASE
    private suspend fun refreshMessages(
        forceScroll: Boolean = false
    ) {

        val id = percakapanId ?: return

        checkCurrentUser()

        val messages = ChatRepository.getPesan(id)

        val wasAtBottom =
            !binding.rvChat.canScrollVertically(1)

        val wasEmpty = adapter.itemCount == 0

        val changed = adapter.updateData(messages)

        if (
            changed &&
            messages.isNotEmpty() &&
            (forceScroll || wasAtBottom || wasEmpty)
        ) {
            binding.rvChat.scrollToPosition(
                messages.lastIndex
            )
        }

        showStatus(
            if (messages.isEmpty()) {
                "Belum ada pesan. Mulai percakapan."
            } else {
                ""
            }
        )

        val hasUnread = messages.any {
            it.pengirimId != currentUserId &&
                    it.dibacaAt == null
        }

        if (
            hasUnread &&
            lifecycle.currentState.isAtLeast(
                Lifecycle.State.STARTED
            )
        ) {
            ChatRepository.tandaiDibaca(id)
        }
    }

    // KIRIM PESAN
    private fun sendMessage() {

        val id = percakapanId ?: return

        if (isSending) return

        val message = binding.editChatMessage.text
            ?.toString()
            ?.trim()
            .orEmpty()

        if (message.isBlank()) return

        isSending = true

        binding.btnSendMessage.isEnabled = false
        binding.btnSendMessage.text = "..."

        lifecycleScope.launch {

            var sent = false

            try {

                chatMutex.withLock {

                    checkCurrentUser()

                    ChatRepository.kirimPesan(
                        percakapanId = id,
                        isi = message
                    )

                    sent = true

                    val currentText = binding.editChatMessage.text
                        ?.toString()
                        ?.trim()

                    if (currentText == message) {
                        binding.editChatMessage.text?.clear()
                    }

                    refreshMessages(
                        forceScroll = true
                    )
                }

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                toast(
                    if (sent) {
                        "Pesan terkirim, gagal memuat ulang"
                    } else {
                        e.localizedMessage
                            ?: "Gagal mengirim pesan"
                    }
                )

            } finally {

                isSending = false

                binding.btnSendMessage.isEnabled =
                    RetrofitClientUserMatches()

                binding.btnSendMessage.text = "Kirim"
            }
        }
    }

    private fun RetrofitClientUserMatches(): Boolean {
        return currentUserId != null &&
                currentUserId ==
                com.example.azura_project.data.api.RetrofitClient
                    .getSession()?.user?.id
    }

    private fun showStatus(message: String) {
        binding.txtChatStatus.text = message

        binding.txtChatStatus.visibility =
            if (message.isBlank()) {
                View.GONE
            } else {
                View.VISIBLE
            }
    }

    private fun toast(message: String) {
        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }

    override fun onDestroy() {
        binding.rvChat.adapter = null
        super.onDestroy()
    }
}