package com.shift.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class PlaceSuggestion(
    val name: String,
    val detail: String,
    val lat: Double,
    val lon: Double
)

/**
 * Network services used by SHIFT. All are keyless OpenStreetMap based services:
 * - Photon (Komoot) for search / autocomplete
 * - Nominatim (OpenStreetMap Foundation) for reverse geocoding
 * - OSRM instances (routing.openstreetmap.de / project-osrm.org) for routes
 */
object Api {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .callTimeout(25, TimeUnit.SECONDS)
        .build()

    private const val UA = "SHIFT-Android/1.0 (mock location app)"

    private suspend fun get(url: String): String? = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder().url(url).header("User-Agent", UA).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null else resp.body?.string()
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")

    suspend fun search(query: String): List<PlaceSuggestion> {
        val body = get("https://photon.komoot.io/api/?q=${enc(query)}&limit=6&lang=en") ?: return emptyList()
        return try {
            val root = JSONObject(body)
            val arr = root.optJSONArray("features") ?: return emptyList()
            val out = ArrayList<PlaceSuggestion>()
            for (i in 0 until arr.length()) {
                val f = arr.optJSONObject(i) ?: continue
                val props = f.optJSONObject("properties") ?: continue
                val coords = f.optJSONObject("geometry")?.optJSONArray("coordinates") ?: continue
                if (coords.length() < 2) continue
                val street = props.optString("street").takeIf { it.isNotBlank() }
                val house = props.optString("housenumber").takeIf { it.isNotBlank() }
                val streetLine = listOfNotNull(street, house).joinToString(" ").takeIf { it.isNotBlank() }
                val name = props.optString("name").takeIf { it.isNotBlank() } ?: streetLine ?: continue
                val detail = listOfNotNull(
                    streetLine?.takeIf { it != name },
                    props.optString("city").takeIf { it.isNotBlank() },
                    props.optString("state").takeIf { it.isNotBlank() },
                    props.optString("country").takeIf { it.isNotBlank() }
                ).distinct().joinToString(", ")
                out.add(PlaceSuggestion(name, detail, coords.getDouble(1), coords.getDouble(0)))
            }
            out
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun reverseGeocode(p: GeoPoint): String? {
        val body = get(
            "https://nominatim.openstreetmap.org/reverse?format=jsonv2&zoom=18&addressdetails=1&lat=${p.lat}&lon=${p.lon}"
        ) ?: return null
        return try {
            val obj = JSONObject(body)
            val addr = obj.optJSONObject("address")
            val road = listOfNotNull(
                addr?.optString("road")?.takeIf { it.isNotBlank() },
                addr?.optString("house_number")?.takeIf { it.isNotBlank() }
            ).joinToString(" ")
            val locality = listOf("city", "town", "village", "municipality", "county")
                .firstNotNullOfOrNull { k -> addr?.optString(k)?.takeIf { it.isNotBlank() } }
            val country = addr?.optString("country")?.takeIf { it.isNotBlank() }
            val topName = obj.optString("name").takeIf { it.isNotBlank() && it != road }
            val parts = listOfNotNull(topName, road.takeIf { it.isNotBlank() }, locality, country).distinct().take(3)
            parts.joinToString(", ").ifBlank {
                obj.optString("display_name").split(",").take(3).joinToString(",").trim().ifBlank { null }
            }
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun osrm(base: String, from: GeoPoint, to: GeoPoint): RoutePlan? {
        val url = "$base/${from.lon},${from.lat};${to.lon},${to.lat}?overview=full&geometries=geojson&steps=false&alternatives=false"
        val body = get(url) ?: return null
        return try {
            val root = JSONObject(body)
            if (root.optString("code") != "Ok") return null
            val route = root.optJSONArray("routes")?.optJSONObject(0) ?: return null
            val coords = route.optJSONObject("geometry")?.optJSONArray("coordinates") ?: return null
            if (coords.length() < 2) return null
            val pts = ArrayList<GeoPoint>(coords.length())
            for (i in 0 until coords.length()) {
                val c = coords.getJSONArray(i)
                pts.add(GeoPoint(c.getDouble(1), c.getDouble(0)))
            }
            RoutePlan(pts, route.optDouble("distance", 0.0), route.optDouble("duration", 0.0), false)
        } catch (e: Exception) {
            null
        }
    }

    /** Real pedestrian (foot) or car routing. Returns null when no route can be fetched. */
    suspend fun route(from: GeoPoint, to: GeoPoint, foot: Boolean): RoutePlan? {
        val primary = if (foot) {
            osrm("https://routing.openstreetmap.de/routed-foot/route/v1/foot", from, to)
        } else {
            osrm("https://routing.openstreetmap.de/routed-car/route/v1/car", from, to)
        }
        if (primary != null) return primary
        if (!foot) return osrm("https://router.project-osrm.org/route/v1/driving", from, to)
        return null
    }
}
