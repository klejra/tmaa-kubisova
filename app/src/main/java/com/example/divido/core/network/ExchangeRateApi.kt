package com.example.divido.core.network

import retrofit2.http.GET
import retrofit2.http.Query

/** Tvar odpovede z Frankfurter API na vymenne kurzy. (napr: GET <url na ziskanie kurzu>
 * -> zoznam: {amount, base, date, zoznam rates} ).
 */
data class ExchangeRateResponse(
    val amount: Double = 1.0,
    val base: String = "",
    val date: String = "",
    val rates: Map<String, Double> = emptyMap()
)

/** Retrofit sluzba pre Frankfurter API (data z Europskej centralnej banky).
 * Sluzi ako zdroj dat pre CurrencyRepository.
 */
interface ExchangeRateApi {
    @GET("v1/latest")
    suspend fun getLatestRates(
        @Query("base") base: String,
        @Query("symbols") symbols: String
    ): ExchangeRateResponse
}
