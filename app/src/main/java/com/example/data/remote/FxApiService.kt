package com.example.data.remote

import android.util.Log
import com.example.data.model.FxRates
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class OpenErApiResponse(
    @Json(name = "result") val result: String? = null,
    @Json(name = "base_code") val baseCode: String? = null,
    @Json(name = "time_last_update_utc") val timeLastUpdateUtc: String? = null,
    @Json(name = "rates") val rates: Map<String, Double>? = null
)

interface FxApiService {
    @GET("v6/latest/USD")
    suspend fun fetchUsdRates(): OpenErApiResponse
}

class FxRepository(
    private val service: FxApiService = createDefaultService()
) {
    private var lastKnown: FxRates? = null

    suspend fun fetchLatestRates(): FxRates = withContext(Dispatchers.IO) {
        try {
            val response = service.fetchUsdRates()
            val ngn = response.rates?.get("NGN")
            val cny = response.rates?.get("CNY")
            if (response.result == "success" && ngn != null && ngn > 0.0 && cny != null && cny > 0.0) {
                val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                val live = FxRates(
                    ngnPerUsd = ngn,
                    cnyPerUsd = cny,
                    lastUpdatedLabel = "Updated $timeFmt",
                    isLive = true,
                    sourceLabel = "open.er-api.com (Live)"
                )
                lastKnown = live
                live
            } else {
                Log.w(TAG, "FX response missing NGN/CNY rates")
                (lastKnown ?: FxRates.Fallback).copy(
                    isLive = false,
                    lastUpdatedLabel = "Using cached rate",
                    sourceLabel = "Reference Fallback"
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "FX fetch failed: ${e.message}")
            (lastKnown ?: FxRates.Fallback).copy(
                isLive = false,
                lastUpdatedLabel = "Offline • Retry to sync",
                sourceLabel = "Reference Fallback"
            )
        }
    }

    companion object {
        private const val TAG = "FxRepository"
        private const val BASE_URL = "https://open.er-api.com/"

        fun createDefaultService(): FxApiService {
            val okHttp = OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .build()
            val moshi = Moshi.Builder()
                .add(KotlinJsonAdapterFactory())
                .build()
            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(okHttp)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(FxApiService::class.java)
        }
    }
}
