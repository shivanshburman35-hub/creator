package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

enum class CreatorCategory(
    val firestoreValue: String,
    val pluralEn: String,
    val labelHi: String
) {
    YOUTUBER("YouTuber", "YouTubers", "यूट्यूबर"),
    INSTAGRAMMER("Instagrammer", "Instagrammers", "इंस्टाग्रामर"),
    VLOGGER("Vlogger", "Vloggers", "व्लॉगर"),
    GAMER("Gamer", "Gamers", "गेमर"),
    TECH("Tech", "Tech", "टेक"),
    FOOD_TRAVEL("Food & Travel", "Food & Travel", "फूड और ट्रैवल");

    companion object {
        fun fromString(raw: String?): CreatorCategory =
            entries.firstOrNull { it.firestoreValue.equals(raw, ignoreCase = true) } ?: YOUTUBER
    }
}

enum class AppLanguage(val code: String, val displayLabel: String) {
    EN("en", "English"),
    HI("hi", "हिन्दी");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: EN
    }
}

@Keep
@IgnoreExtraProperties
data class CreatorProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = CreatorCategory.YOUTUBER.firestoreValue,
    val city: String = "",
    val areaName: String = "",
    val pinCode: String = "",
    val bio: String = "",
    val followerCount: Long = 0L,
    val youtubeUrl: String? = null,
    val instagramUrl: String? = null,
    val contactHandle: String? = null,
    val photoData: String? = null,
    val latitude: Double = 23.8388,
    val longitude: Double = 80.3942,
    val status: String = "published",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: CreatorCategory
        get() = CreatorCategory.fromString(category)

    val isSample: Boolean
        get() = id.startsWith("sample_")

    fun formattedFollowers(isHindi: Boolean): String {
        val countStr = when {
            followerCount >= 1_000_000L -> String.format("%.1fM", followerCount / 1_000_000.0)
            followerCount >= 1_000L -> String.format("%.1fK", followerCount / 1_000.0)
            else -> followerCount.toString()
        }.replace(".0", "")
        return when (categoryEnum) {
            CreatorCategory.INSTAGRAMMER -> if (isHindi) "$countStr फॉलोअर्स" else "$countStr Followers"
            else -> if (isHindi) "$countStr सब्सक्राइबर्स" else "$countStr Subscribers"
        }
    }

    fun primaryChannelUrl(): String? =
        youtubeUrl?.takeIf { it.isNotBlank() } ?: instagramUrl?.takeIf { it.isNotBlank() }
}

@Keep
@IgnoreExtraProperties
data class CollabNote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val message: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPreference(
    val userId: String = "",
    val displayName: String? = null,
    val preferredLanguage: String = "en",
    val darkMode: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CityCoordinates(
    val city: String,
    val defaultPin: String,
    val latitude: Double,
    val longitude: Double
)

object IndianCities {
    val presets = listOf(
        CityCoordinates("Katni", "483501", 23.8388, 80.3942),
        CityCoordinates("Jabalpur", "482001", 23.1815, 79.9864),
        CityCoordinates("Bhopal", "462011", 23.2599, 77.4126),
        CityCoordinates("Indore", "452010", 22.7196, 75.8577),
        CityCoordinates("Delhi", "110001", 28.6139, 77.2090),
        CityCoordinates("Mumbai", "400001", 19.0760, 72.8777),
        CityCoordinates("Jaipur", "302001", 26.9124, 75.7873),
        CityCoordinates("Lucknow", "226001", 26.8467, 80.9462)
    )

    fun resolveCoordinates(city: String, pinCode: String): Pair<Double, Double> {
        val normalizedCity = city.trim().lowercase()
        val matchByCity = presets.firstOrNull { normalizedCity.contains(it.city.lowercase()) }
        if (matchByCity != null) return matchByCity.latitude to matchByCity.longitude

        val trimmedPin = pinCode.trim()
        return when {
            trimmedPin.startsWith("483") -> 23.8388 to 80.3942 // Katni
            trimmedPin.startsWith("482") -> 23.1815 to 79.9864 // Jabalpur
            trimmedPin.startsWith("462") -> 23.2599 to 77.4126 // Bhopal
            trimmedPin.startsWith("452") -> 22.7196 to 75.8577 // Indore
            trimmedPin.startsWith("110") -> 28.6139 to 77.2090 // Delhi
            trimmedPin.startsWith("400") -> 19.0760 to 72.8777 // Mumbai
            trimmedPin.startsWith("302") -> 26.9124 to 75.7873 // Jaipur
            trimmedPin.startsWith("226") -> 26.8467 to 80.9462 // Lucknow
            else -> 23.2599 to 77.4126 // Central India (Bhopal)
        }
    }
}

fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    return r * 2 * atan2(sqrt(a), sqrt(1 - a))
}
