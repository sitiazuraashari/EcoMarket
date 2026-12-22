package com.example.azura_project.ui.product

// Mengatur dialog filter harga, kondisi, dan urutan serta penyimpanan pilihan saat layar dibuat ulang.

import com.example.azura_project.R

import android.os.Bundle
import android.view.LayoutInflater
import android.widget.ArrayAdapter
import androidx.appcompat.app.AlertDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.example.azura_project.data.model.PriceOrder
import com.example.azura_project.data.model.ProductFilters
import com.example.azura_project.databinding.DialogProductFilterBinding

// Menampilkan pilihan kondisi, batas harga, dan urutan; memvalidasi rentang sebelum menerapkan filter.
fun showProductFilters(inflater: LayoutInflater, current: ProductFilters, conditions: List<String>, apply: (ProductFilters) -> Unit) {
    val builder = MaterialAlertDialogBuilder(inflater.context, R.style.ThemeOverlay_EcoMarket_ProductFilters)
    val context = builder.context
    val b = DialogProductFilterBinding.inflate(inflater.cloneInContext(context))
    b.editMinPrice.setText(current.minPrice?.toString().orEmpty())
    b.editMaxPrice.setText(current.maxPrice?.toString().orEmpty())
    val options = listOf("Semua kondisi") + (conditions + current.condition)
        .map { it.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }.sorted()
    b.spinnerCondition.adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, options)
    b.spinnerCondition.setSelection(options.indexOfFirst { it.equals(current.condition, true) }.coerceAtLeast(0))
    b.spinnerOrder.adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item,
        listOf("Urutan awal", "Harga termurah", "Harga termahal"))
    b.spinnerOrder.setSelection(current.order.ordinal)
    val dialog = builder.setTitle("Filter dan urutkan")
        .setView(b.root).setNegativeButton("Batal", null)
        .setPositiveButton("Terapkan", null).create()
    b.btnResetFilters.setOnClickListener { apply(ProductFilters()); dialog.dismiss() }
    dialog.setOnShowListener {
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val minText = b.editMinPrice.text.toString().trim()
            val maxText = b.editMaxPrice.text.toString().trim()
            val min = minText.toDoubleOrNull()
            val max = maxText.toDoubleOrNull()
            if (minText.isNotEmpty() && (min == null || !min.isFinite() || min < 0)) {
                b.editMinPrice.error = "Isi harga minimum yang valid"; return@setOnClickListener
            }
            if (maxText.isNotEmpty() && (max == null || !max.isFinite() || max < 0 || min != null && max < min)) {
                b.editMaxPrice.error = "Harga maksimum harus ≥ minimum"; return@setOnClickListener
            }
            apply(ProductFilters(min, max, if (b.spinnerCondition.selectedItemPosition == 0) "" else b.spinnerCondition.selectedItem.toString(),
                PriceOrder.values()[b.spinnerOrder.selectedItemPosition]))
            dialog.dismiss()
        }
    }
    dialog.show()
}

// Menyimpan nilai filter ke Bundle untuk pemulihan ketika layar dibuat ulang.
fun ProductFilters.save(out: Bundle) {
    out.putString("filter_min", minPrice?.toString())
    out.putString("filter_max", maxPrice?.toString())
    out.putString("filter_condition", condition)
    out.putString("filter_order", order.name)
}

// Membaca kembali pilihan filter dari Bundle atau menggunakan nilai awal.
fun restoreProductFilters(state: Bundle?) = ProductFilters(
    state?.getString("filter_min")?.toDoubleOrNull(), state?.getString("filter_max")?.toDoubleOrNull(),
    state?.getString("filter_condition").orEmpty(),
    PriceOrder.values().firstOrNull { it.name == state?.getString("filter_order") } ?: PriceOrder.DEFAULT
)

// Menyusun label tombol filter yang menunjukkan jumlah pilihan filter aktif.
fun ProductFilters.buttonLabel(): String {
    val count = listOf(minPrice != null || maxPrice != null, condition.isNotBlank(), order != PriceOrder.DEFAULT).count { it }
    return if (count == 0) "Filter dan urutkan" else "Filter dan urutkan ($count aktif)"
}
