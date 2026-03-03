package com.example.act_googlemaps.api

data class Resposta(
    val features: List<Feature>
)

data class Feature(
    val geometry: Geometry,
    val properties: Properties
)

data class Geometry(
    val coordinates: List<List<Double>>
)

data class Properties(
    val summary: Summary,
    val segments: List<Segment>
)

data class Summary(
    val distance: Double,
    val duration: Double
)

data class Segment(
    val steps: List<Step>
)

data class Step(
    val instruction: String,
    val distance: Double,
    val duration: Double
)
