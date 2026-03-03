package com.example.act_googlemaps.api

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface RouteAPIService {

    @POST("v2/directions/driving-car/geojson")
    suspend fun rutaCotxe(
        @Body body: Enviament
    ): Response<Resposta>

    @POST("v2/directions/cycling-regular/geojson")
    suspend fun rutaBici(
        @Body body: Enviament
    ): Response<Resposta>

    @POST("v2/directions/foot-walking/geojson")
    suspend fun rutaCaminant(
        @Body body: Enviament
    ): Response<Resposta>
}

data class Enviament(
    val coordinates: List<List<Double>>,
    val language: String
)
