package com.example.divido.core.network

import com.example.divido.core.Currency
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Vysledok konverzie aby UI mohlo ukazat uspech/neuspech. */
sealed interface ConversionResult {
    data class Success(
        val convertedAmount: Double,
        val rate: Double,
        val target: Currency,
        val date: String
    ) : ConversionResult

    data class Error(val message: String) : ConversionResult
}

/** Repozitar na prevod mien. Jeho zdroj dat je Retrofit rozhranie ExchangeRateApi. */
class CurrencyRepository(
    private val api: ExchangeRateApi = NetworkModule.exchangeRateApi
) {

    /** Prevedie <amount> z <from> na inu menu. */
    suspend fun convert(amount: Double, from: Currency): ConversionResult =
        withContext(Dispatchers.IO) {
            val target = if (from == Currency.EUR) Currency.CZK else Currency.EUR
            convertBetween(amount, from, target)
        }

    /** Vrati kurz a jednotkovu sumu z meny <from> na menu <to>. */
    suspend fun convertOne(from: Currency, to: Currency): ConversionResult =
        withContext(Dispatchers.IO) {
            convertBetween(1.0, from, to)
        }

    private suspend fun convertBetween(
        amount: Double,
        from: Currency,
        target: Currency
    ): ConversionResult {
        if (from == target) {
            return ConversionResult.Success(amount, 1.0, target, "")
        }
        return try {
            val response = api.getLatestRates(base = from.code, symbols = target.code)
            val rate = response.rates[target.code]
            if (rate == null) {
                ConversionResult.Error("Rate for ${target.code} was not returned.")
            } else {
                ConversionResult.Success(
                    convertedAmount = amount * rate,
                    rate = rate,
                    target = target,
                    date = response.date
                )
            }
        } catch (e: Exception) {
            ConversionResult.Error(
                e.localizedMessage ?: "Could not reach the exchange-rate service."
            )
        }
    }
}
