package com.abemedia.pawrelief.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.UUID

// ============================================
// Enums (used in UI and serialized to/from DB)
// ============================================

enum class SymptomType(val label: String) {
    ITCHING("Itching"),
    SCRATCHING("Scratching"),
    REDNESS("Redness"),
    SWELLING("Swelling"),
    HIVES("Hives"),
    SNEEZING("Sneezing"),
    COUGHING("Coughing"),
    VOMITING("Vomiting"),
    DIARRHEA("Diarrhea"),
    EAR_INFECTION("Ear Infection"),
    HOT_SPOTS("Hot Spots"),
    HAIR_LOSS("Hair Loss")
}

enum class TriggerType(val label: String) {
    FOOD("Food"),
    ENVIRONMENT("Environment"),
    WEATHER("Weather"),
    POLLEN("Pollen"),
    PRODUCT("Product"),
    LOCATION("Location"),
    OTHER("Other")
}

enum class ReminderType(val label: String) {
    MEDICATION("Medication"),
    TREATMENT("Treatment"),
    APPOINTMENT("Appointment"),
    BIRTHDAY("Birthday"),
    OTHER("Other");

    val dbValue: String get() = name.lowercase()

    companion object {
        fun fromDb(value: String): ReminderType =
            entries.find { it.dbValue == value } ?: OTHER
    }
}

enum class Repeat(val label: String) {
    ONCE("Once"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly");

    val dbValue: String get() = name.lowercase()

    companion object {
        fun fromDb(value: String?): Repeat =
            entries.find { it.dbValue == value } ?: ONCE
    }
}

// ============================================
// Database models (match Supabase schema)
// ============================================

@Serializable
data class DogProfile(
    val id: String = UUID.randomUUID().toString(),
    @SerialName("user_id") val userId: String = "",
    val name: String = "",
    val breed: String = "",
    val age: Int = 0,
    val weight: Double? = null,
    @SerialName("photo_url") val photoUrl: String? = null,
    @SerialName("known_allergies") val allergies: List<String> = emptyList(),
    val birthday: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class SymptomLog(
    val id: String = UUID.randomUUID().toString(),
    @SerialName("dog_id") val dogId: String = "",
    @SerialName("symptom_type") val symptom: String = "",
    val severity: Int = 0,
    val notes: String? = null,
    @SerialName("photo_url") val photoUrl: String? = null,
    val triggers: List<String> = emptyList(),
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class TriggerLog(
    val id: String = UUID.randomUUID().toString(),
    @SerialName("dog_id") val dogId: String = "",
    @SerialName("trigger_type") val triggerType: String = "",
    val location: String? = null,
    @SerialName("weather_conditions") val weatherConditions: String? = null,
    @SerialName("pollen_level") val pollenLevel: String? = null,
    val notes: String? = null,
    @SerialName("logged_date") val loggedDate: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class Reminder(
    val id: String = UUID.randomUUID().toString(),
    @SerialName("dog_id") val dogId: String = "",
    val type: String = "medication",
    val name: String = "",
    val dosage: String? = null,
    @SerialName("next_due") val nextDue: String? = null,
    @SerialName("repeat_interval") val repeatInterval: String? = null,
    val completed: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
) {
    val reminderType: ReminderType get() = ReminderType.fromDb(type)
    val repeat: Repeat get() = Repeat.fromDb(repeatInterval)
}
