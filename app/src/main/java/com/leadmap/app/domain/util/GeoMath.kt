package com.leadmap.app.domain.util

import com.leadmap.app.domain.model.LatLng
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object GeoMath {
    private const val EARTH_RADIUS_METERS = 6_371_000.0

    fun distanceMeters(a: LatLng, b: LatLng): Double =
        distanceMeters(a.lat, a.lng, b.lat, b.lng)

    fun distanceMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)
        val h = sin(dLat / 2).pow(2) + cos(rLat1) * cos(rLat2) * sin(dLng / 2).pow(2)
        return 2 * EARTH_RADIUS_METERS * asin(sqrt(h.coerceIn(0.0, 1.0)))
    }

    fun formatDistance(meters: Double): String {
        return if (meters < 1000.0) {
            "${meters.toInt()} ม."
        } else {
            String.format("%.1f กม.", meters / 1000.0)
        }
    }

    fun formatDuration(seconds: Long): String {
        val mins = (seconds / 60).coerceAtLeast(1)
        return if (mins < 60) {
            "$mins นาที"
        } else {
            val hours = mins / 60
            val rem = mins % 60
            if (rem == 0L) "$hours ชม." else "$hours ชม. $rem นาที"
        }
    }
}
