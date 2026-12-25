package com.nabda.couples.data.local

import android.content.Context
import com.google.gson.Gson
import com.nabda.couples.data.model.AppLanguage
import com.nabda.couples.data.model.AppState
import com.nabda.couples.data.model.CoupleProfile
import com.nabda.couples.data.model.MoodOption
import com.nabda.couples.data.model.PartnerStatus
import com.nabda.couples.util.DeviceStatusMonitor

/**
 * Clean v2 LocalStore — ZERO fake/demo pre-populated data!
 * On first launch, `isOnboarded` is false and all lists (reminders, pings, notes, history) are empty.
 */
class LocalStore(private val context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()

    fun load(): AppState {
        val raw = prefs.getString(KEY_STATE, null)
        if (raw != null) {
            runCatching {
                val parsed = gson.fromJson(raw, AppState::class.java)
                if (parsed != null) return parsed
            }
        }
        val fresh = createCleanInitialState()
        save(fresh)
        return fresh
    }

    fun save(state: AppState) {
        prefs.edit().putString(KEY_STATE, gson.toJson(state)).apply()
    }

    fun clearAll(): AppState {
        prefs.edit().clear().apply()
        val fresh = createCleanInitialState()
        save(fresh)
        return fresh
    }

    private fun createCleanInitialState(): AppState {
        val device = DeviceStatusMonitor.capture(context)
        val now = System.currentTimeMillis()
        val pairCode = (100000..999999).random().toString()

        return AppState(
            profile = CoupleProfile(
                isOnboarded = false,
                languageCode = AppLanguage.AR_GULF.code,
                coupleId = "",
                pairCode = pairCode,
                isPairedWithCloud = false,
                isPartnerJoined = false,
                relationshipStartDate = 0L
            ),
            myStatus = PartnerStatus(
                userId = "me",
                displayName = "",
                nickname = "",
                moodId = MoodOption.LOVE.id,
                moodEmoji = MoodOption.LOVE.emoji,
                batteryLevel = device.batteryLevel,
                isCharging = device.isCharging,
                ringerMode = device.ringerMode,
                networkType = device.networkType,
                isScreenOn = device.isScreenOn,
                hasLocation = false,
                locationSharingEnabled = false,
                lastSeenAt = now
            ),
            partnerStatus = null,
            reminders = emptyList(),
            pings = emptyList(),
            notes = emptyList(),
            locationHistory = emptyList(),
            isFirebaseReady = false
        )
    }

    companion object {
        // Fresh prefs name so upgrading from v1 clears any old demo data automatically
        private const val PREFS_NAME = "nabda_v2_clean_prefs"
        private const val KEY_STATE = "app_state_v2_json"
    }
}
