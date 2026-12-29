package com.shift.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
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
 * - OSRM (routing.openstreetmap.de / project-osrm.org) and Valhalla (valhalla1.openstreetmap.de)
 *   for routes, tried in order until one answers
 */
object Api {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .callTimeout(25, TimeUnit.SECONDS)
        .build()

    private const val UA = "SHIFT-Android/1.0 (mock location app)"

    private data class Fetched(val body: String?, val error: String?)

    private suspend fun fetch(url: String, jsonBody: String? = null): Fetched = withContext(Dispatchers.IO) {
        try {
            val builder = Request.Builder().url(url).header("User-Agent", UA)
            if (jsonBody != null) {
                builder.post(jsonBody.toRequestBody("application/json; charset=utf-8".toMediaType()))
            }
            client.newCall(builder.build()).execute().use { resp ->
                val text = resp.body?.string()
                if (resp.isSuccessful) Fetched(text, null)
                else Fetched(null, "HTTP ${resp.code}${codeSuffix(text)}")
            }
        } catch (e: Exception) {
            Fetched(null, e.javaClass.simpleName)
        }
    }

    private fun codeSuffix(body: String?): String {
        if (body.isNullOrBlank()) return ""
        return try {
            val o = JSONObject(body)
            val c = o.optString("code").takeIf { it.isNotBlank() && it != "Ok" }
                ?: o.optString("error").takeIf { it.isNotBlank() }
            if (c != null) " $c" else ""
        } catch (e: Exception) {
            ""
        }
    }

    private suspend fun get(url: String): String? = fetch(url).body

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

    /** Short description of why the last route request failed, for the UI notice. */
    @Volatile
    var lastRoutingError: String? = null
        private set

    private suspend fun osrm(
        base: String,
        from: GeoPoint,
        to: GeoPoint,
        label: String,
        errors: MutableList<String>
    ): RoutePlan? {
        val url = "$base/${from.lon},${from.lat};${to.lon},${to.lat}?overview=full&geometries=geojson&steps=false&alternatives=false"
        val res = fetch(url)
        val body = res.body
        if (body == null) {
            errors.add("$label: ${res.error ?: "no response"}")
            return null
        }
        return try {
            val root = JSONObject(body)
            val code = root.optString("code")
            if (code != "Ok") {
                errors.add("$label: ${code.ifBlank { "no route" }}")
                return null
            }
            val route = root.optJSONArray("routes")?.optJSONObject(0)
            val coords = route?.optJSONObject("geometry")?.optJSONArray("coordinates")
            if (route == null || coords == null || coords.length() < 2) {
                errors.add("$label: empty route")
                return null
            }
            val pts = ArrayList<GeoPoint>(coords.length())
            for (i in 0 until coords.length()) {
                val c = coords.getJSONArray(i)
                pts.add(GeoPoint(c.getDouble(1), c.getDouble(0)))
            }
            RoutePlan(pts, route.optDouble("distance", 0.0), route.optDouble("duration", 0.0), false)
        } catch (e: Exception) {
            errors.add("$label: bad data")
            null
        }
    }

    private suspend fun valhalla(
        costing: String,
        from: GeoPoint,
        to: GeoPoint,
        label: String,
        errors: MutableList<String>
    ): RoutePlan? {
        val json = "{\"locations\":[{\"lat\":${from.lat},\"lon\":${from.lon}},{\"lat\":${to.lat},\"lon\":${to.lon}}]," +
            "\"costing\":\"$costing\",\"directions_options\":{\"units\":\"kilometers\"}}"
        val res = fetch("https://valhalla1.openstreetmap.de/route", json)
        val body = res.body
        if (body == null) {
            errors.add("$label: ${res.error ?: "no response"}")
            return null
        }
        return try {
            val root = JSONObject(body)
            val trip = root.optJSONObject("trip")
            val summary = trip?.optJSONObject("summary")
            val legs = trip?.optJSONArray("legs")
            if (trip == null || summary == null || legs == null || legs.length() == 0) {
                val msg = root.optString("error").ifBlank { "no route" }
                errors.add("$label: $msg")
                return null
            }
            val pts = ArrayList<GeoPoint>()
            for (i in 0 until legs.length()) {
                val shape = legs.optJSONObject(i)?.optString("shape")
                if (!shape.isNullOrBlank()) pts.addAll(decodePolyline6(shape))
            }
            if (pts.size < 2) {
                errors.add("$label: empty route")
                return null
            }
            RoutePlan(
                pts,
                summary.optDouble("length", 0.0) * 1000.0,
                summary.optDouble("time", 0.0),
                false
            )
        } catch (e: Exception) {
            errors.add("$label: bad data")
            null
        }
    }

    /** Decodes a Valhalla/Google encoded polyline with 1e6 precision. */
    private fun decodePolyline6(encoded: String): List<GeoPoint> {
        val out = ArrayList<GeoPoint>()
        var index = 0
        var lat = 0
        var lng = 0
        val factor = 1e6
        while (index < encoded.length) {
            var result = 0
            var shift = 0
            var b: Int
            do {
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20 && index < encoded.length)
            lat += if (result and 1 != 0) (result shr 1).inv() else (result shr 1)
            result = 0
            shift = 0
            do {
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20 && index < encoded.length)
            lng += if (result and 1 != 0) (result shr 1).inv() else (result shr 1)
            out.add(GeoPoint(lat / factor, lng / factor))
        }
        return out
    }

    /**
     * Real pedestrian (foot) or car routing. Tries several public routing servers in
     * order and returns null only when all of them fail. For foot requests the last
     * fallback is a car route, which is still a real route on roads.
     */
    suspend fun route(from: GeoPoint, to: GeoPoint, foot: Boolean): RoutePlan? {
        val errors = ArrayList<String>()
        val attempts = ArrayList<suspend () -> RoutePlan?>()
        if (foot) {
            attempts.add { osrm("https://routing.openstreetmap.de/routed-foot/route/v1/foot", from, to, "OSRM foot", errors) }
        } else {
            attempts.add { osrm("https://routing.openstreetmap.de/routed-car/route/v1/car", from, to, "OSRM car", errors) }
        }
        attempts.add { valhalla(if (foot) "pedestrian" else "auto", from, to, "Valhalla", errors) }
        attempts.add {
            osrm(
                "https://router.project-osrm.org/route/v1/driving",
                from, to,
                if (foot) "OSRM demo (car)" else "OSRM demo",
                errors
            )
        }
        lastRoutingError = null
        for (attempt in attempts) {
            val r = try {
                attempt()
            } catch (e: Exception) {
                errors.add(e.javaClass.simpleName)
                null
            }
            if (r != null && r.points.size >= 2) return r
        }
        lastRoutingError = errors.distinct().joinToString(", ").takeIf { it.isNotBlank() }
        return null
    }
}
