package com.example.divido.core.network

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/** Zostavi Retrofit klienta pre API na vymenne kurzy. Je to lazy singleton
 * (kurz pouziva rucne prepojenie, bez kotlin).
 */
object NetworkModule {

    private const val BASE_URL = "https://api.frankfurter.dev/"

    val exchangeRateApi: ExchangeRateApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ExchangeRateApi::class.java)
    }
}
