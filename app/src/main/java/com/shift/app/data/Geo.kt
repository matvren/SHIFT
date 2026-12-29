package com.shift.app.data

import java.util.Locale
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object Geo {
    private const val EARTH_R = 6371000.0

    fun distanceMeters(a: GeoPoint, b: GeoPoint): Double {
        val lat1 = Math.toRadians(a.lat)
        val lat2 = Math.toRadians(b.lat)
        val dLat = lat2 - lat1
        val dLon = Math.toRadians(b.lon - a.lon)
        val h = sin(dLat / 2) * sin(dLat / 2) + cos(lat1) * cos(lat2) * sin(dLon / 2) * sin(dLon / 2)
        return 2 * EARTH_R * asin(sqrt(h.coerceIn(0.0, 1.0)))
    }

    fun bearing(a: GeoPoint, b: GeoPoint): Float {
        val lat1 = Math.toRadians(a.lat)
        val lat2 = Math.toRadians(b.lat)
        val dLon = Math.toRadians(b.lon - a.lon)
        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        return ((Math.toDegrees(atan2(y, x)) + 360.0) % 360.0).toFloat()
    }

    /** Cumulative distance at each vertex of a polyline. */
    fun cumulative(points: List<GeoPoint>): DoubleArray {
        val out = DoubleArray(points.size)
        for (i in 1 until points.size) {
            out[i] = out[i - 1] + distanceMeters(points[i - 1], points[i])
        }
        return out
    }

    /** Point and bearing at a distance (m) along a polyline. */
    fun interpolate(points: List<GeoPoint>, cum: DoubleArray, distM: Double): Pair<GeoPoint, Float> {
        if (points.isEmpty()) return GeoPoint(0.0, 0.0) to 0f
        if (points.size == 1) return points[0] to 0f
        val total = cum.last()
        if (distM <= 0.0) return points[0] to bearing(points[0], points[1])
        if (distM >= total) return points.last() to bearing(points[points.size - 2], points.last())
        var lo = 0
        var hi = points.size - 1
        while (hi - lo > 1) {
            val mid = (lo + hi) / 2
            if (cum[mid] <= distM) lo = mid else hi = mid
        }
        val segLen = cum[hi] - cum[lo]
        val t = if (segLen > 0) (distM - cum[lo]) / segLen else 0.0
        val a = points[lo]
        val b = points[hi]
        val p = GeoPoint(a.lat + (b.lat - a.lat) * t, a.lon + (b.lon - a.lon) * t)
        return p to bearing(a, b)
    }

    /** Straight-line fallback route, subdivided so motion stays smooth. */
    fun straightRoute(from: GeoPoint, to: GeoPoint): RoutePlan {
        val total = distanceMeters(from, to)
        val steps = (total / 20.0).toInt().coerceIn(12, 600)
        val pts = (0..steps).map { i ->
            val t = i / steps.toDouble()
            GeoPoint(from.lat + (to.lat - from.lat) * t, from.lon + (to.lon - from.lon) * t)
        }
        return RoutePlan(pts, total, total / 1.4, true)
    }

    fun isValid(p: GeoPoint): Boolean =
        !p.lat.isNaN() && !p.lon.isNaN() && p.lat in -90.0..90.0 && p.lon in -180.0..180.0

    fun validCoords(lat: Double, lon: Double): Boolean =
        !lat.isNaN() && !lon.isNaN() && lat in -90.0..90.0 && lon in -180.0..180.0

    fun formatLat(lat: Double): String = String.format(Locale.US, "%.5f", lat)
    fun formatLon(lon: Double): String = String.format(Locale.US, "%.5f", lon)
    fun formatPoint(p: GeoPoint): String = "${formatLat(p.lat)}, ${formatLon(p.lon)}"

    fun formatDistance(m: Double): String =
        if (m >= 1000) String.format(Locale.US, "%.2f km", m / 1000.0) else "${m.roundToInt()} m"

    fun formatDuration(seconds: Double): String {
        val s = seconds.roundToInt().coerceAtLeast(0)
        val h = s / 3600
        val m = (s % 3600) / 60
        val sec = s % 60
        return when {
            h > 0 -> "${h} h ${String.format(Locale.US, "%02d", m)} min"
            m > 0 -> "${m} min${if (sec > 0) " ${sec} s" else ""}"
            else -> "$sec s"
        }
    }

    fun formatClock(ms: Long): String =
        if (ms <= 0) "—" else java.text.SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(java.util.Date(ms))

    fun formatTimer(ms: Long): String {
        val s = (ms / 1000).coerceAtLeast(0)
        return String.format(Locale.US, "%02d:%02d", s / 60, s % 60)
    }
}
