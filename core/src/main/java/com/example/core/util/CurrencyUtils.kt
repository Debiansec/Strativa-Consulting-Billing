package com.example.core.util

import java.text.NumberFormat
import java.util.Locale

object CurrencyUtils {
    private val zarLocale = Locale("en", "ZA")

    fun formatZar(amount: Double): String {
        return try {
            val formatter = NumberFormat.getCurrencyInstance(zarLocale)
            val formatted = formatter.format(amount)
            if (formatted.contains("ZAR")) {
                formatted.replace("ZAR", "R").trim()
            } else formatted
        } catch (e: Exception) {
            String.format(Locale.US, "R %,.2f", amount)
        }
    }
}
