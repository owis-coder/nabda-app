package com.nabda.couples.data.model

import java.util.UUID

enum class AppLanguage(
    val code: String,
    val displayName: String,
    val subtitle: String,
    val isRtl: Boolean
) {
    AR_GULF("ar_gulf", "عربي • خليجي", "لهجة خليجية ودودة", true),
    AR_EGYPT("ar_egypt", "عربي • مصري", "عامية مصرية خفيفة", true),
    AR_LEVANT("ar_levant", "عربي • شامي", "لهجة شامية لطيفة", true),
    AR_MSA("ar_msa", "عربي • فصحى", "عربية فصحى بسيطة", true),
    EN("en", "English", "Casual & friendly", false),
    ID("id", "Indonesia • Santai", "Bahasa gaul sehari-hari", false);

    companion object {
        fun fromCode(code: String?): AppLanguage = entries.firstOrNull { it.code == code } ?: AR_GULF
    }
}

enum class RepeatType {
    ONCE,
    INTERVAL,
    DAILY,
    CUSTOM_DAYS
}

enum class ReminderTarget {
    ME,
    PARTNER,
    BOTH
}

enum class MoodOption(val id: String, val emoji: String) {
    LOVE("love", "🥰"),
    HAPPY("happy", "😊"),
    CALM("calm", "😌"),
    TIRED("tired", "😴"),
    BUSY("busy", "💼"),
    EXCITED("excited", "🤩"),
    SAD("sad", "🥺"),
    FOOD("food", "🍽️");

    companion object {
        fun fromId(id: String): MoodOption = entries.firstOrNull { it.id == id } ?: LOVE
    }
}

enum class PingType(val emoji: String) {
    MISS_YOU("❤️"),
    LOVE_YOU("💕"),
    HATE_YOU("😤"),
    EAT_FOOD("🍽️"),
    REMEMBER_ALLAH("📿"),
    ARRIVED("📍"),
    CALL_ME("📞"),
    DRINK_WATER("💧"),
    GOOD_NIGHT("🌙"),
    CUSTOM("✨")
}

data class CustomQuickPing(
    val id: String = UUID.randomUUID().toString(),
    val label: String = "",
    val body: String = "",
    val emoji: String = "💌"
)

data class PartnerStatus(
    val userId: String = "",
    val displayName: String = "",
    val nickname: String = "",
    val avatarEmoji: String = "😊",
    val moodId: String = MoodOption.LOVE.id,
    val moodEmoji: String = MoodOption.LOVE.emoji,
    val batteryLevel: Int = 0,
    val isCharging: Boolean = false,
    val ringerMode: String = "normal", // normal | vibrate | silent
    val networkType: String = "offline", // wifi | cellular | ethernet | other | offline
    val isScreenOn: Boolean = true,
    val hasLocation: Boolean = false,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val accuracyMeters: Float = 0f,
    val locationLabel: String = "",
    val locationSharingEnabled: Boolean = false,
    val lastSeenAt: Long = System.currentTimeMillis()
)

data class LocationEntry(
    val id: String = UUID.randomUUID().toString(),
    val userId: String = "",
    val ownerName: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val timestamp: Long = System.currentTimeMillis(),
    val label: String = ""
)

data class ReminderItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val message: String = "",
    val createdBy: String = "",
    val target: ReminderTarget = ReminderTarget.BOTH,
    val repeatType: RepeatType = RepeatType.INTERVAL,
    val intervalMinutes: Int = 60,
    val hour: Int = 9,
    val minute: Int = 0,
    val daysOfWeek: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7),
    val isEnabled: Boolean = true,
    val nextTriggerAt: Long = System.currentTimeMillis() + 3600_000L,
    val createdAt: Long = System.currentTimeMillis()
)

data class PingMessage(
    val id: String = UUID.randomUUID().toString(),
    val fromUserId: String = "",
    val fromName: String = "",
    val toUserId: String = "",
    val type: PingType = PingType.MISS_YOU,
    val title: String = "",
    val body: String = "",
    val emoji: String = "❤️",
    val timestamp: Long = System.currentTimeMillis()
)

data class SharedNote(
    val id: String = UUID.randomUUID().toString(),
    val authorId: String = "",
    val authorName: String = "",
    val title: String = "",
    val content: String = "",
    val categoryKey: String = "msg", // msg | memory | date | gentle
    val isPinned: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

data class CoupleProfile(
    val isOnboarded: Boolean = false,
    val languageCode: String = AppLanguage.AR_GULF.code,
    val coupleId: String = "",
    val pairCode: String = "",
    val isPairedWithCloud: Boolean = false,
    val isPartnerJoined: Boolean = false,
    val relationshipStartDate: Long = 0L, // 0L = not set yet by user
    val myUserId: String = "me",
    val partnerUserId: String = "",
    val locationIntervalMinutes: Int = 5,
    val lowBatteryAlertThreshold: Int = 20,
    val lastDeliveredPingTimestamp: Long = 0L,
    val backgroundPromptDismissed: Boolean = false
)

data class AppState(
    val profile: CoupleProfile = CoupleProfile(),
    val myStatus: PartnerStatus = PartnerStatus(userId = "me"),
    val partnerStatus: PartnerStatus? = null,
    val reminders: List<ReminderItem> = emptyList(),
    val customPings: List<CustomQuickPing> = emptyList(),
    val pings: List<PingMessage> = emptyList(),
    val notes: List<SharedNote> = emptyList(),
    val locationHistory: List<LocationEntry> = emptyList(),
    val isFirebaseReady: Boolean = false
)
