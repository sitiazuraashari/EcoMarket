package com.example.azura_project.ui.content

// Mengubah daftar pesan menjadi gelembung chat sesuai pengirim dan waktu pesan.

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.azura_project.data.model.Pesan
import com.example.azura_project.databinding.ItemChatMessageBinding
import java.text.SimpleDateFormat
import java.util.Locale

class ChatAdapter(
    private val currentUserId: String
) : RecyclerView.Adapter<ChatAdapter.ChatViewHolder>() {

    private var messages: List<Pesan> = emptyList()

    // Menyimpan referensi view satu item agar adapter dapat mengisi ulang tampilannya.
    class ChatViewHolder(
        val binding: ItemChatMessageBinding
    ) : RecyclerView.ViewHolder(binding.root)

    // Membuat tampilan satu item daftar dan menyimpan referensinya dalam ViewHolder.
    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): ChatViewHolder {

        val binding = ItemChatMessageBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )

        return ChatViewHolder(binding)
    }

    // Mengisi tampilan item pada posisi ini dengan data dan menghubungkan tindakan pada item.
    override fun onBindViewHolder(
        holder: ChatViewHolder,
        position: Int
    ) {
        val pesan = messages[position]

        val isMine = pesan.pengirimId == currentUserId

        with(holder.binding) {

            root.gravity = if (isMine) {
                Gravity.END
            } else {
                Gravity.START
            }

            txtChatMessage.text = pesan.isi

            val background = GradientDrawable().apply {
                cornerRadius = 16f *
                        holder.itemView.resources.displayMetrics.density

                setColor(
                    Color.parseColor(
                        if (isMine) "#D6EBCF" else "#FFFFFF"
                    )
                )
            }

            layoutChatBubble.background = background

            val time = formatTime(pesan.createdAt)

            val status = if (isMine) {
                if (pesan.dibacaAt != null) {
                    "Dibaca"
                } else {
                    "Terkirim"
                }
            } else {
                ""
            }

            val meta = listOf(time, status)
                .filter { it.isNotBlank() }
                .joinToString(" • ")

            txtMessageMeta.text = meta

            txtMessageMeta.visibility = if (meta.isBlank()) {
                View.GONE
            } else {
                View.VISIBLE
            }
        }
    }

    // Memberi tahu adapter jumlah item yang tersedia untuk ditampilkan.
    override fun getItemCount(): Int =
        messages.size

    // Mengganti data adapter dan meminta daftar memperbarui item yang terlihat.
    fun updateData(newMessages: List<Pesan>): Boolean {
        if (messages == newMessages) {
            return false
        }

        messages = newMessages
        notifyDataSetChanged()

        return true
    }

    // Memformat waktu pesan agar dapat ditampilkan pada baris chat.
    private fun formatTime(value: String): String {
        return runCatching {
            val normalized = value.replace(
                Regex("\\.\\d+(?=Z|[+-])"),
                ""
            )

            val parser = SimpleDateFormat(
                "yyyy-MM-dd'T'HH:mm:ssXXX",
                Locale.US
            )

            val date = parser.parse(normalized)
                ?: return ""

            SimpleDateFormat(
                "HH:mm",
                Locale.getDefault()
            ).format(date)
        }.getOrDefault("")
    }
}