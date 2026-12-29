package com.shift.app.data

import kotlinx.serialization.Serializable

@Serializable
data class GeoPoint(val lat: Double, val lon: Double)

@Serializable
data class QuickPlace(
    val id: String,
    val name: String,
    val country: String,
    val code: String,
    val lat: Double,
    val lon: Double,
    val categories: List<String>,
    val tz: String = "",
    val custom: Boolean = false
)

@Serializable
data class SavedPlace(
    val id: String,
    val name: String,
    val lat: Double,
    val lon: Double,
    val savedAt: Long
) {
    val point: GeoPoint get() = GeoPoint(lat, lon)
}

@Serializable
data class RecentPlace(
    val id: String,
    val name: String,
    val lat: Double,
    val lon: Double,
    val usedAt: Long
) {
    val point: GeoPoint get() = GeoPoint(lat, lon)
}

enum class MoveMode(val speedKmh: Float, val minKmh: Float, val maxKmh: Float) {
    WALKING(5.0f, 1f, 10f),
    JOGGING(9.0f, 4f, 16f),
    RUNNING(13.0f, 6f, 30f),
    DRIVING(50.0f, 10f, 150f),
    CUSTOM(5.0f, 1f, 200f);

    val foot: Boolean get() = this == WALKING || this == JOGGING || this == RUNNING
}

@Serializable
data class RoutePlan(
    val points: List<GeoPoint>,
    val distanceM: Double,
    val providerDurationS: Double,
    val straightLine: Boolean = false
)

@Serializable
data class PersistedState(
    val onboarded: Boolean = false,
    val favourites: List<SavedPlace> = emptyList(),
    val recents: List<RecentPlace> = emptyList(),
    val customs: List<QuickPlace> = emptyList(),
    val theme: String = "DARK",
    val language: String = "EN",
    val mapStyle: String = "DARK",
    val updateIntervalMs: Int = 1000,
    val accuracyM: Float = 5f,
    val detailedNotification: Boolean = true
)

enum class PickTarget { FROM, TO }

data class FocusRequest(val point: GeoPoint, val zoom: Double, val nonce: Long = System.nanoTime())
