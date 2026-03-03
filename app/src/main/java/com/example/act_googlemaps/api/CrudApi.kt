package com.example.act_googlemaps.api

import android.location.Geocoder
import android.content.Context
import android.util.Log
import com.google.android.gms.maps.model.LatLng
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.Locale

class CrudApi {

    private val API_KEY = "5b3ce3597851110001cf6248235a4d737f7c4aaaaff21b820951f57b"

    private val service: RouteAPIService by lazy {

        val client = OkHttpClient.Builder()
            .addInterceptor {
                it.proceed(
                    it.request().newBuilder()
                        .addHeader("Authorization", API_KEY)
                        .addHeader("Accept", "application/geo+json")
                        .build()
                )
            }.build()

        Retrofit.Builder()
            .baseUrl("https://api.openrouteservice.org/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(RouteAPIService::class.java)
    }


    suspend fun getRutaCotxe(inici: LatLng, final: LatLng) =
        getRuta(service::rutaCotxe, inici, final)

    suspend fun getRutaBici(inici: LatLng, final: LatLng) =
        getRuta(service::rutaBici, inici, final)

    suspend fun getRutaCaminant(inici: LatLng, final: LatLng) =
        getRuta(service::rutaCaminant, inici, final)


    private suspend fun getRuta(
        serviceCall: suspend (Enviament) -> retrofit2.Response<Resposta>,
        inici: LatLng,
        final: LatLng
    ): Resposta? {

        val enviament = Enviament(
            coordinates = listOf(
                listOf(inici.longitude, inici.latitude),
                listOf(final.longitude, final.latitude)
            ),
            language = "es-es"
        )

        Log.i("CrudAPI", "Enviant coordenades: $enviament")

        val response = try {
            serviceCall(enviament)
        } catch (e: Exception) {
            Log.e("CrudAPI", "Error crida API: ${e.message}")
            return null
        }

        if (!response.isSuccessful) {
            Log.e(
                "CrudAPI",
                "Resposta error: ${response.errorBody()?.string() ?: response.message()}"
            )
            return null
        }

        return response.body()
    }



    companion object {

        fun formatTemps(segons: Double): String {
            val h = (segons / 3600).toInt()
            val m = ((segons % 3600) / 60).toInt()
            return "%02d:%02d".format(h, m)
        }

    }
}