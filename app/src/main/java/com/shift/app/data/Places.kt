package com.shift.app.data

object Places {
    const val CAT_POPULAR = "Popular"
    const val CAT_CITIES = "Cities"
    const val CAT_LUXURY = "Luxury"
    const val CAT_BEACHES = "Beaches"
    const val CAT_EUROPE = "Europe"
    const val CAT_NA = "North America"
    const val CAT_ASIA = "Asia"
    const val CAT_CUSTOM = "Custom"

    val categories = listOf(
        CAT_POPULAR, CAT_CITIES, CAT_LUXURY, CAT_BEACHES, CAT_EUROPE, CAT_NA, CAT_ASIA, CAT_CUSTOM
    )

    private fun p(
        id: String, name: String, country: String, code: String,
        lat: Double, lon: Double, tz: String, vararg cats: String
    ) = QuickPlace(id, name, country, code, lat, lon, cats.toList(), tz)

    val premade: List<QuickPlace> = listOf(
        // Popular destinations
        p("dubai", "Dubai", "United Arab Emirates", "AE", 25.2048, 55.2708, "Asia/Dubai", CAT_POPULAR, CAT_CITIES, CAT_ASIA, CAT_LUXURY),
        p("london", "London", "United Kingdom", "GB", 51.5074, -0.1278, "Europe/London", CAT_POPULAR, CAT_CITIES, CAT_EUROPE),
        p("newyork", "New York", "United States", "US", 40.7128, -74.0060, "America/New_York", CAT_POPULAR, CAT_CITIES, CAT_NA),
        p("paris", "Paris", "France", "FR", 48.8566, 2.3522, "Europe/Paris", CAT_POPULAR, CAT_CITIES, CAT_EUROPE),
        p("tokyo", "Tokyo", "Japan", "JP", 35.6762, 139.6503, "Asia/Tokyo", CAT_POPULAR, CAT_CITIES, CAT_ASIA),
        p("losangeles", "Los Angeles", "United States", "US", 34.0522, -118.2437, "America/Los_Angeles", CAT_POPULAR, CAT_CITIES, CAT_NA),
        p("miami", "Miami", "United States", "US", 25.7617, -80.1918, "America/New_York", CAT_POPULAR, CAT_CITIES, CAT_NA, CAT_BEACHES),
        p("singapore", "Singapore", "Singapore", "SG", 1.3521, 103.8198, "Asia/Singapore", CAT_POPULAR, CAT_CITIES, CAT_ASIA),
        p("amsterdam", "Amsterdam", "Netherlands", "NL", 52.3676, 4.9041, "Europe/Amsterdam", CAT_POPULAR, CAT_CITIES, CAT_EUROPE),
        p("barcelona", "Barcelona", "Spain", "ES", 41.3874, 2.1686, "Europe/Madrid", CAT_POPULAR, CAT_CITIES, CAT_EUROPE, CAT_BEACHES),
        p("rome", "Rome", "Italy", "IT", 41.9028, 12.4964, "Europe/Rome", CAT_POPULAR, CAT_CITIES, CAT_EUROPE),
        p("sydney", "Sydney", "Australia", "AU", -33.8688, 151.2093, "Australia/Sydney", CAT_POPULAR, CAT_CITIES, CAT_BEACHES),
        p("istanbul", "Istanbul", "Turkey", "TR", 41.0082, 28.9784, "Europe/Istanbul", CAT_POPULAR, CAT_CITIES, CAT_EUROPE),
        p("bangkok", "Bangkok", "Thailand", "TH", 13.7563, 100.5018, "Asia/Bangkok", CAT_POPULAR, CAT_CITIES, CAT_ASIA),
        p("hongkong", "Hong Kong", "Hong Kong", "HK", 22.3193, 114.1694, "Asia/Hong_Kong", CAT_POPULAR, CAT_CITIES, CAT_ASIA),

        // Luxury destinations
        p("monaco", "Monaco", "Monaco", "MC", 43.7384, 7.4246, "Europe/Monaco", CAT_LUXURY, CAT_EUROPE, CAT_BEACHES),
        p("zurich", "Zurich", "Switzerland", "CH", 47.3769, 8.5417, "Europe/Zurich", CAT_LUXURY, CAT_EUROPE),
        p("marbella", "Marbella", "Spain", "ES", 36.5101, -4.8824, "Europe/Madrid", CAT_LUXURY, CAT_EUROPE, CAT_BEACHES),
        p("ibiza", "Ibiza", "Spain", "ES", 38.9067, 1.4206, "Europe/Madrid", CAT_LUXURY, CAT_EUROPE, CAT_BEACHES),
        p("dubaimarina", "Dubai Marina", "United Arab Emirates", "AE", 25.0805, 55.1403, "Asia/Dubai", CAT_LUXURY, CAT_BEACHES, CAT_ASIA),

        // Beach destinations
        p("bali", "Bali", "Indonesia", "ID", -8.4095, 115.1889, "Asia/Makassar", CAT_BEACHES, CAT_ASIA),
        p("maldives", "Maldives", "Maldives", "MV", 4.1755, 73.5093, "Indian/Maldives", CAT_BEACHES, CAT_ASIA, CAT_LUXURY),
        p("mykonos", "Mykonos", "Greece", "GR", 37.4467, 25.3289, "Europe/Athens", CAT_BEACHES, CAT_EUROPE),
        p("santorini", "Santorini", "Greece", "GR", 36.4167, 25.4333, "Europe/Athens", CAT_BEACHES, CAT_EUROPE),
        p("phuket", "Phuket", "Thailand", "TH", 7.8804, 98.3923, "Asia/Bangkok", CAT_BEACHES, CAT_ASIA)
    )

    fun localTime(tz: String): String? {
        if (tz.isBlank()) return null
        return try {
            val fmt = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
            fmt.timeZone = java.util.TimeZone.getTimeZone(tz)
            fmt.format(java.util.Date())
        } catch (e: Exception) {
            null
        }
    }
}
