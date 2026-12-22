package com.example.azura_project.ui.product

// Mengatur formulir tambah atau edit barang, validasi isian, pemilihan foto, dan penyimpanan ke Supabase.

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.example.azura_project.R
import com.example.azura_project.data.api.RetrofitClient
import com.example.azura_project.data.model.Barang
import com.example.azura_project.databinding.FragmentProductFormBinding
import com.google.gson.Gson
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType
import okhttp3.RequestBody
import okhttp3.ResponseBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.UUID

class ProductFormFragment : Fragment() {

    private var _binding: FragmentProductFormBinding? = null
    private val binding get() = _binding!!

    private var barang: Barang? = null
    private var selectedImageUri: Uri? = null
    private var uploadedImageUrl: String? = null

    val isEdit: Boolean
        get() = arguments?.getString(ARG_BARANG) != null

    // Menyediakan konstanta atau fungsi bersama yang dapat diakses tanpa membuat objek kelas.
    companion object {

        private const val ARG_BARANG = "arg_barang"
        private const val ARG_CATEGORY = "arg_category"

        private const val MAX_IMAGE_SIZE = 5 * 1024 * 1024

        // Membuat fragment beserta argumen yang diperlukan untuk menampilkan atau mengedit data.
        fun newInstance(
            barang: Barang? = null,
            category: String = ""
        ): ProductFormFragment {

            return ProductFormFragment().apply {

                arguments = Bundle().apply {

                    barang?.let {
                        putString(ARG_BARANG, Gson().toJson(it))
                    }

                    putString(ARG_CATEGORY, category)
                }
            }
        }
    }

    // ==============================
    // PILIH FOTO DARI GALERI
    // ==============================

    // Menerima hasil pemilihan foto dan menyimpan URI untuk pratinjau atau unggahan.
    private val imagePicker = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->

        if (uri != null) {

            selectedImageUri = uri
            uploadedImageUrl = null

            try {

                requireContext().contentResolver
                    .takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )

            } catch (_: SecurityException) {

                // Gunakan izin sementara.
            }

            showImage(uri)
        }
    }

    // Menyiapkan keadaan awal layar, tampilan, dan tindakan pengguna ketika komponen dibuat.
    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        barang = arguments?.getString(ARG_BARANG)?.let {

            Gson().fromJson(it, Barang::class.java)
        }

        selectedImageUri = savedInstanceState
            ?.getString("selected_image_uri")
            ?.let { Uri.parse(it) }

        uploadedImageUrl = savedInstanceState
            ?.getString("uploaded_image_url")
    }

    // Membentuk tampilan fragment dari layout XML agar dapat ditampilkan oleh activity.
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        _binding = FragmentProductFormBinding.inflate(
            inflater,
            container,
            false
        )

        return binding.root
    }

    // Menghubungkan komponen tampilan dengan data dan tindakan setelah view fragment tersedia.
    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {

        super.onViewCreated(view, savedInstanceState)

        RetrofitClient.init(requireContext())

        setupForm()

        binding.btnPilihGambar.setOnClickListener {

            try {

                imagePicker.launch(arrayOf("image/*"))

            } catch (e: Exception) {

                tampilkanError(
                    "Gagal membuka galeri: ${e.localizedMessage}"
                )
            }
        }

        // Saat ditekan: memvalidasi formulir dan pemilik, mengunggah foto bila dipilih, lalu membuat atau memperbarui barang di Supabase.
        binding.btnSimpanBarang.setOnClickListener {

            saveBarang()
        }
    }

    // ==============================
    // SETUP FORM
    // ==============================

    // Mengisi formulir dari barang yang diedit atau nilai awal saat menambah barang.
    private fun setupForm() {

        val item = barang

        binding.editNamaBarang.setText(
            item?.namaBarang.orEmpty()
        )

        binding.editKategori.setText(
            item?.kategori
                ?: arguments?.getString(ARG_CATEGORY).orEmpty()
        )

        binding.editHarga.setText(
            item?.harga?.toString().orEmpty()
        )

        binding.editKondisi.setText(
            item?.kondisi ?: "Bekas Baik"
        )

        binding.editDeskripsi.setText(
            item?.deskripsi.orEmpty()
        )

        binding.editStatus.setText(
            item?.status ?: "Tersedia"
        )

        binding.btnSimpanBarang.text = if (isEdit) {

            "Simpan Perubahan"

        } else {

            "Simpan Barang"
        }

        val image = selectedImageUri
            ?: uploadedImageUrl
            ?: item?.productPhotos()?.firstOrNull()

        showImage(image)
    }

    // ==============================
    // PREVIEW FOTO
    // ==============================

    // Menampilkan pratinjau foto dengan Glide dan gambar pengganti bila foto tidak tersedia.
    private fun showImage(image: Any?) {

        val b = _binding ?: return

        Glide.with(this)

            .load(image ?: R.drawable.tas)

            .placeholder(R.drawable.tas)

            .error(R.drawable.tas)

            .into(b.imgPreviewBarang)
    }

    // ==============================
    // SIMPAN BARANG
    // ==============================

    // Memvalidasi formulir dan pemilik, mengunggah foto bila dipilih, lalu membuat atau memperbarui barang di Supabase.
    private fun saveBarang() {

        val b = _binding ?: return

        // Mengambil isian barang dan mengubah harga dari teks menjadi angka untuk divalidasi.
        val nama =
            b.editNamaBarang.text.toString().trim()

        val kategori =
            b.editKategori.text.toString().trim()

        val harga =
            b.editHarga.text.toString().trim().toDoubleOrNull()

        val kondisi =
            b.editKondisi.text.toString().trim()

        val deskripsi =
            b.editDeskripsi.text.toString().trim()

        val status =
            b.editStatus.text.toString().trim()

        // VALIDASI FORM

        // Memeriksa isian wajib dan harga positif sebelum mulai mengunggah atau menyimpan barang.
        if (nama.isBlank()) {

            b.editNamaBarang.error =
                "Nama barang wajib diisi"

            return
        }

        if (kategori.isBlank()) {

            b.editKategori.error =
                "Kategori wajib diisi"

            return
        }

        if (harga == null ||
            !harga.isFinite() ||
            harga <= 0
        ) {

            b.editHarga.error =
                "Masukkan harga yang valid"

            return
        }

        if (kondisi.isBlank()) {

            b.editKondisi.error =
                "Kondisi barang wajib diisi"

            return
        }

        if (isEdit && barang?.id == null) {

            pesan("ID barang tidak ditemukan")
            return
        }

        b.btnSimpanBarang.isEnabled = false
        b.btnPilihGambar.isEnabled = false

        b.btnSimpanBarang.text = "Menyimpan..."

        // Menjalankan pekerjaan asinkron sesuai umur layar agar pemuatan tidak memblokir interaksi pengguna.
        viewLifecycleOwner.lifecycleScope.launch {

            try {

                // SESSION SUPABASE AUTH

                val session =
                    RetrofitClient.getValidSession()
                        ?: throw IllegalStateException(
                            "Silakan login kembali"
                        )

                val userId = session.user?.id
                    ?.takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException(
                        "ID pengguna tidak ditemukan"
                    )

                val token = session.accessToken
                    ?.takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException(
                        "Token tidak tersedia"
                    )

                // VALIDASI PEMILIK BARANG

                // Membatasi perubahan barang hanya untuk akun penjual yang tercatat.
                if (isEdit && barang?.penjualId != userId) {

                    throw IllegalStateException(
                        "Kamu bukan pemilik barang ini"
                    )
                }

                // UPLOAD FOTO BARU

                selectedImageUri?.let { uri ->

                    b.btnSimpanBarang.text =
                        "Mengunggah foto..."

                    uploadedImageUrl = uploadImage(
                        uri = uri,
                        userId = userId,
                        token = token
                    )

                    selectedImageUri = null

                    showImage(uploadedImageUrl)
                }

                b.btnSimpanBarang.text = "Menyimpan barang..."

                // DATA BARANG

                val data = mutableMapOf<String, Any?>(

                    "nama_barang" to nama,

                    "kategori" to kategori,

                    "harga" to harga,

                    "kondisi" to kondisi,

                    "deskripsi" to deskripsi,

                    "status" to status.ifBlank { "Tersedia" }
                )

                // IDENTITAS PENJUAL UNTUK BARANG BARU

                if (!isEdit) {

                    data["penjual_id"] = userId
                }

                uploadedImageUrl?.let { url ->

                    data["gambar"] = url
                }

                // SIMPAN KE SUPABASE

                // Memilih API pembaruan untuk barang lama atau penyisipan untuk barang baru.
                val response = if (isEdit) {

                    RetrofitClient.instance.updateBarang(

                        idFilter = "eq.${barang?.id}",

                        barang = data
                    )

                } else {

                    RetrofitClient.instance.createBarang(

                        barang = data
                    )
                }

                if (!response.isSuccessful) {

                    throw IllegalStateException(
                        formatApiError(
                            title = "Gagal menyimpan barang",
                            statusCode = response.code(),
                            errorBody = response.errorBody()
                        )
                    )
                }

                if (response.body().isNullOrEmpty()) {

                    throw IllegalStateException(
                        "Tidak ada data barang yang dikembalikan."
                    )
                }

                pesan(
                    if (isEdit) {

                        "Barang berhasil diperbarui"

                    } else {

                        "Barang berhasil ditambahkan"
                    }
                )

                parentFragmentManager.popBackStack()

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                tampilkanError(
                    e.localizedMessage ?: "Terjadi kesalahan"
                )

            } finally {

                // Memulihkan tombol hanya jika hasil pekerjaan masih ditujukan ke view yang sama.
                if (_binding === b) {

                    b.btnSimpanBarang.isEnabled = true
                    b.btnPilihGambar.isEnabled = true

                    b.btnSimpanBarang.text =
                        if (isEdit) {

                            "Simpan Perubahan"

                        } else {

                            "Simpan Barang"
                        }
                }
            }
        }
    }

    // ==============================
    // UPLOAD FOTO KE SUPABASE
    // ==============================

    // Memeriksa jenis dan ukuran foto, mengunggahnya ke Storage pada folder akun, lalu mengembalikan URL gambar.
    private suspend fun uploadImage(
        uri: Uri,
        userId: String,
        token: String
    ): String {

        val resolver = requireContext()
            .applicationContext.contentResolver

        // Memindahkan operasi berkas atau database ke thread IO agar thread tampilan tetap responsif.
        val (mimeType, bytes) = withContext(Dispatchers.IO) {

            val mime = resolver.getType(uri)
                ?: throw IllegalStateException(
                    "Jenis file tidak diketahui"
                )

            // Menolak berkas yang jenis MIME-nya bukan gambar.
            if (!mime.startsWith("image/")) {

                throw IllegalStateException(
                    "File harus berupa gambar"
                )
            }

            val imageBytes =
                resolver.openInputStream(uri)?.use { input ->

                    val output = ByteArrayOutputStream()

                    val buffer = ByteArray(8192)

                    // Membaca berkas bertahap dengan batas ukuran agar foto terlalu besar tidak dimuat seluruhnya.
                    while (true) {

                        val count = input.read(buffer)

                        if (count == -1) break

                        if (output.size() + count > MAX_IMAGE_SIZE) {

                            throw IllegalStateException(
                                "Ukuran foto maksimal 5 MB"
                            )
                        }

                        output.write(buffer, 0, count)
                    }

                    output.toByteArray()

                } ?: throw IllegalStateException(
                    "Foto tidak dapat dibaca"
                )

            if (imageBytes.isEmpty()) {

                throw IllegalStateException(
                    "File gambar kosong"
                )
            }

            Pair(mime, imageBytes)
        }

        // EXTENSION FILE

        val extension = MimeTypeMap.getSingleton()
            .getExtensionFromMimeType(mimeType) ?: "img"

        // FOLDER UUID PENGGUNA

        val path =
            "$userId/${UUID.randomUUID()}.$extension"

        // OKHTTP VERSI LAMA

        val mediaType = MediaType.parse(mimeType)
            ?: throw IllegalStateException(
                "Format gambar tidak valid: $mimeType"
            )

        val requestBody = RequestBody.create(
            mediaType,
            bytes
        )

        // UPLOAD KE BUCKET BARANG-IMAGES

        val response =
            RetrofitClient.instance.uploadBarangImage(

                path = path,

                authorization = "Bearer $token",

                image = requestBody
            )

        if (!response.isSuccessful) {

            throw IllegalStateException(
                formatApiError(
                    title = "Upload foto gagal",
                    statusCode = response.code(),
                    errorBody = response.errorBody()
                )
            )
        }

        response.body()?.close()

        return RetrofitClient.getImageUrl(path)
    }

    // ==============================
    // DETAIL ERROR SUPABASE
    // ==============================

    // Mengambil kode dan pesan dari respons error Supabase untuk ditampilkan dalam dialog.
    private fun formatApiError(
        title: String,
        statusCode: Int,
        errorBody: ResponseBody?
    ): String {

        val rawError = try {

            errorBody?.use { it.string() }.orEmpty()

        } catch (_: Exception) {

            ""
        }

        var errorCode = ""
        var detail = rawError

        if (rawError.isNotBlank()) {

            try {

                val json = JSONObject(rawError)

                errorCode = json.optString("code")
                    .ifBlank {
                        json.optString("error")
                    }

                detail = json.optString("message")
                    .ifBlank {
                        json.optString("msg")
                    }
                    .ifBlank {
                        rawError
                    }

            } catch (_: Exception) {

                // Gunakan pesan error asli jika bukan JSON.
            }
        }

        return buildString {

            append(title)

            append("\n\nHTTP Status: $statusCode")

            if (errorCode.isNotBlank()) {

                append("\nError Code: ")
                append(errorCode.take(150))
            }

            if (detail.isNotBlank()) {

                append("\n\nDetail: ")
                append(detail.take(500))
            }
        }
    }

    // ==============================
    // DIALOG ERROR
    // ==============================

    // Menampilkan dialog error selama tampilan fragment masih tersedia.
    private fun tampilkanError(message: String) {

        val ctx = context ?: return

        if (_binding == null) return

        AlertDialog.Builder(ctx)

            .setTitle("Terjadi Kesalahan")

            .setMessage(message)

            .setPositiveButton("OK", null)

            .show()
    }

    // Menampilkan pesan singkat jika context fragment atau activity masih tersedia.
    private fun pesan(message: String) {

        context?.let {

            Toast.makeText(
                it,
                message,
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // Menyimpan pilihan layar ke Bundle agar dapat dipulihkan saat activity atau fragment dibuat ulang.
    override fun onSaveInstanceState(outState: Bundle) {

        super.onSaveInstanceState(outState)

        outState.putString(
            "selected_image_uri",
            selectedImageUri?.toString()
        )

        outState.putString(
            "uploaded_image_url",
            uploadedImageUrl
        )
    }

    // Melepas referensi view dan pekerjaan terkait agar fragment tidak memakai tampilan yang sudah dihancurkan.
    override fun onDestroyView() {

        _binding = null

        super.onDestroyView()
    }
}