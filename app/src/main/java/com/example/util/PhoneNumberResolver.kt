package com.example.util

data class TraceResult(
    val isValid: Boolean,
    val phoneNumber: String,
    val country: String,
    val flag: String,
    val carrier: String,
    val region: String,
    val timeZone: String,
    val latitude: Double,
    val longitude: Double,
    val activeStatus: String,
    val lineType: String
)

object PhoneNumberResolver {
    fun resolve(phone: String): TraceResult {
        val sanitized = phone.replace(Regex("[^0-9+]"), "")
        if (sanitized.isEmpty()) {
            return defaultInvalid(phone)
        }

        // Try to match prefixes
        val prefix = when {
            sanitized.startsWith("+91") || (sanitized.length == 10 && sanitized.startsWith("9")) -> "91"
            sanitized.startsWith("+1") -> "1"
            sanitized.startsWith("+44") -> "44"
            sanitized.startsWith("+49") -> "49"
            sanitized.startsWith("+33") -> "33"
            sanitized.startsWith("+81") -> "81"
            sanitized.startsWith("+61") -> "61"
            sanitized.startsWith("+27") -> "27"
            sanitized.startsWith("91") -> "91"
            sanitized.startsWith("44") -> "44"
            sanitized.startsWith("49") -> "49"
            sanitized.startsWith("81") -> "81"
            sanitized.startsWith("61") -> "61"
            else -> ""
        }

        val cleanNumber = if (prefix.isNotEmpty() && sanitized.startsWith("+")) {
            sanitized
        } else if (prefix.isNotEmpty() && !sanitized.startsWith("+")) {
            "+$sanitized"
        } else {
            sanitized
        }

        return when (prefix) {
            "91" -> {
                // Determine carrier based on digits
                val carrier = when {
                    cleanNumber.contains("98") || cleanNumber.contains("99") -> "Airtel India"
                    cleanNumber.contains("97") || cleanNumber.contains("96") -> "Vodafone Idea (Vi)"
                    else -> "Reliance Jio Infocomm"
                }
                // Determine approximate state
                val region = when {
                    cleanNumber.endsWith("1") || cleanNumber.endsWith("9") -> "Maharashtra (Mumbai)"
                    cleanNumber.endsWith("2") || cleanNumber.endsWith("8") -> "Delhi NCR"
                    cleanNumber.endsWith("3") || cleanNumber.endsWith("7") -> "Karnataka (Bengaluru)"
                    cleanNumber.endsWith("4") -> "Tamil Nadu (Chennai)"
                    else -> "Uttar Pradesh"
                }
                TraceResult(
                    isValid = true,
                    phoneNumber = cleanNumber,
                    country = "India",
                    flag = "🇮🇳",
                    carrier = carrier,
                    region = region,
                    timeZone = "IST (UTC+05:30)",
                    latitude = 20.5937,
                    longitude = 78.9629,
                    activeStatus = "Active (Online)",
                    lineType = "Mobile"
                )
            }
            "1" -> {
                // Determine region based on US Area Codes if possible
                val region = when {
                    cleanNumber.contains("213") || cleanNumber.contains("415") || cleanNumber.contains("310") -> "California, USA"
                    cleanNumber.contains("212") || cleanNumber.contains("718") -> "New York, USA"
                    cleanNumber.contains("312") -> "Illinois (Chicago), USA"
                    cleanNumber.contains("416") || cleanNumber.contains("604") -> "Ontario/BC, Canada"
                    else -> "Texas, USA"
                }
                val carrier = when {
                    cleanNumber.endsWith("2") || cleanNumber.endsWith("4") -> "AT&T Mobility"
                    cleanNumber.endsWith("1") || cleanNumber.endsWith("7") -> "Verizon Wireless"
                    else -> "T-Mobile USA"
                }
                val isCanada = region.contains("Canada")
                TraceResult(
                    isValid = true,
                    phoneNumber = cleanNumber,
                    country = if (isCanada) "Canada" else "United States",
                    flag = if (isCanada) "🇨🇦" else "🇺🇸",
                    carrier = carrier,
                    region = region,
                    timeZone = if (isCanada) "EST (UTC-5)" else "PST/EST (UTC-8 to -5)",
                    latitude = if (isCanada) 56.1304 else 37.0902,
                    longitude = if (isCanada) -106.3468 else -95.7129,
                    activeStatus = "Active (Roaming)",
                    lineType = "Mobile / VoIP"
                )
            }
            "44" -> {
                val region = when {
                    cleanNumber.contains("20") -> "Greater London, England"
                    cleanNumber.contains("161") -> "Greater Manchester, England"
                    else -> "Scotland (Edinburgh)"
                }
                val carrier = when {
                    cleanNumber.endsWith("3") -> "EE (Everything Everywhere)"
                    cleanNumber.endsWith("5") -> "O2 UK"
                    else -> "Vodafone UK"
                }
                TraceResult(
                    isValid = true,
                    phoneNumber = cleanNumber,
                    country = "United Kingdom",
                    flag = "🇬🇧",
                    carrier = carrier,
                    region = region,
                    timeZone = "GMT (UTC+00:00)",
                    latitude = 55.3781,
                    longitude = -3.4360,
                    activeStatus = "Active (Online)",
                    lineType = "Mobile"
                )
            }
            "49" -> {
                val region = when {
                    cleanNumber.contains("30") -> "Berlin, Germany"
                    cleanNumber.contains("89") -> "Bavaria (Munich), Germany"
                    else -> "Frankfurt, Germany"
                }
                val carrier = when {
                    cleanNumber.endsWith("1") -> "Deutsche Telekom"
                    else -> "Vodafone Germany"
                }
                TraceResult(
                    isValid = true,
                    phoneNumber = cleanNumber,
                    country = "Germany",
                    flag = "🇩🇪",
                    carrier = carrier,
                    region = region,
                    timeZone = "CET (UTC+01:00)",
                    latitude = 51.1657,
                    longitude = 10.4515,
                    activeStatus = "Active (Offline / DND)",
                    lineType = "Mobile"
                )
            }
            "81" -> {
                TraceResult(
                    isValid = true,
                    phoneNumber = cleanNumber,
                    country = "Japan",
                    flag = "🇯🇵",
                    carrier = "NTT Docomo",
                    region = "Tokyo Kanto",
                    timeZone = "JST (UTC+09:00)",
                    latitude = 36.2048,
                    longitude = 138.2529,
                    activeStatus = "Active (Online)",
                    lineType = "Mobile"
                )
            }
            "61" -> {
                TraceResult(
                    isValid = true,
                    phoneNumber = cleanNumber,
                    country = "Australia",
                    flag = "🇦🇺",
                    carrier = "Telstra Corporation",
                    region = "New South Wales (Sydney)",
                    timeZone = "AEST (UTC+10:00)",
                    latitude = -25.2744,
                    longitude = 133.7751,
                    activeStatus = "Active (Roaming)",
                    lineType = "Mobile"
                )
            }
            "27" -> {
                TraceResult(
                    isValid = true,
                    phoneNumber = cleanNumber,
                    country = "South Africa",
                    flag = "🇿🇦",
                    carrier = "MTN Group / Vodacom",
                    region = "Gauteng (Johannesburg)",
                    timeZone = "SAST (UTC+02:00)",
                    latitude = -30.5595,
                    longitude = 22.9375,
                    activeStatus = "Active (Online)",
                    lineType = "Mobile"
                )
            }
            else -> {
                // Fallback / Unknown number analysis
                TraceResult(
                    isValid = true,
                    phoneNumber = cleanNumber,
                    country = "Global Network",
                    flag = "🌐",
                    carrier = "International Carrier Hub",
                    region = "Satellite Triangulated Sector",
                    timeZone = "UTC (Coordinated)",
                    latitude = 0.0,
                    longitude = 0.0,
                    activeStatus = "Pingable / Verifiable",
                    lineType = "Satellite/Standard"
                )
            }
        }
    }

    private fun defaultInvalid(phone: String): TraceResult {
        return TraceResult(
            isValid = false,
            phoneNumber = phone,
            country = "Unknown Sector",
            flag = "❓",
            carrier = "N/A",
            region = "N/A",
            timeZone = "N/A",
            latitude = 0.0,
            longitude = 0.0,
            activeStatus = "Inactive",
            lineType = "Unknown"
        )
    }
}
