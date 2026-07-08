package com.example.divido.core

/** Pomocna trieda pre konzistentne formatovanie mien na obrazovkach. Neskor sa
 * jednoducho pridaju na toto miesto dalsie polozky.
 */
enum class Currency(val code: String, val symbol: String, val label: String) {
    EUR("EUR", "€", "Euro (€)"),
    CZK("CZK", "Kč", "Czech koruna (Kč)");

    companion object {
        fun fromCode(code: String?): Currency =
            entries.firstOrNull { it.code == code } ?: EUR
    }
}

/** Formatuje napr 12.5 s EUR -> "€12.50", s CZK -> "12.50 Kč". */
fun formatAmount(amount: Double, currency: Currency): String {
    val number = "%.2f".format(amount)
    return when (currency) {
        Currency.EUR -> "${currency.symbol}$number"
        Currency.CZK -> "$number ${currency.symbol}"
    }
}
