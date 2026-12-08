package com.dinex.app.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

object Money {
    private val locale = Locale("pt", "BR")
    fun parseCents(raw: String): Long? = try {
        val normalized = raw.trim().replace("R$", "").replace(" ", "").replace(".", "").replace(',', '.')
        if (normalized.isBlank()) null else BigDecimal(normalized).setScale(2, RoundingMode.HALF_UP).movePointRight(2).longValueExact()
    } catch (_: Exception) { null }
    fun format(cents: Long): String = NumberFormat.getCurrencyInstance(locale).format(cents / 100.0)
    fun percent(part: Long, total: Long): Int = if (total <= 0) 0 else ((part.coerceAtLeast(0).toDouble() / total) * 100).toInt().coerceIn(0, 100)
}
