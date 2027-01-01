package com.nabda.couples.data

import android.content.Context
import android.util.Log
import com.nabda.couples.data.i18n.AppStrings
import com.nabda.couples.data.i18n.StringsCatalog
import com.nabda.couples.data.local.LocalStore
import com.nabda.couples.data.model.AppLanguage
import com.nabda.couples.data.model.AppState
import com.nabda.couples.data.model.CustomQuickPing
import com.nabda.couples.data.model.LocationEntry
import com.nabda.couples.data.model.MoodOption
import com.nabda.couples.data.model.PingMessage
import com.nabda.couples.data.model.PingType
import com.nabda.couples.data.model.ReminderItem
import com.nabda.couples.data.model.RepeatType
import com.nabda.couples.data.model.SharedNote
import com.nabda.couples.data.remote.FirebaseSyncManager
import com.nabda.couples.service.BackgroundSyncService
import com.nabda.couples.util.DeviceSnapshot
import com.nabda.couples.util.DeviceStatusMonitor
import com.nabda.couples.util.DeviceStatusObserver
import com.nabda.couples.util.NotificationHelper
import com.nabda.couples.util.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class PingSendResult { SENT, NOT_PAIRED, OFFLINE }

class NabdaRepository(private val context: Context) {
    private val localStore = LocalStore(context)
    val firebaseSync = FirebaseSyncManager(context)
    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(
        localStore.load().copy(isFirebaseReady = firebaseSync.isAvailable)
    )
    val state: StateFlow<AppState> = _state.asStateFlow()

    private val statusObserver = DeviceStatusObserver(context) { snapshot ->
        applyDeviceSnapshot(snapshot)
    }

    init {
        rescheduleAllReminders()
        refreshMyDeviceStatus()
        statusObserver.start()
        startHeartbeat()

        val cur = _state.value
        if (cur.profile.isPairedWithCloud && cur.profile.coupleId.isNotBlank() && firebaseSync.isAvailable) {
            attachCloudListeners(cur.profile.coupleId, firebaseSync.currentUserId ?: cur.profile.myUserId)
            BackgroundSyncService.start(context)
        }
    }

    private fun startHeartbeat() {
        repoScope.launch {
            while (isActive) {
                delay(25_000L)
                runCatching {
                    val snap = DeviceStatusMonitor.capture(context)
                    applyDeviceSnapshot(snap)
                }
            }
        }
    }

    private fun applyDeviceSnapshot(snap: DeviceSnapshot) {
        val now = System.currentTimeMillis()
        commit { s ->
            s.copy(
                myStatus = s.myStatus.copy(
                    batteryLevel = snap.batteryLevel,
                    isCharging = snap.isCharging,
                    ringerMode = snap.ringerMode,
                    networkType = snap.networkType,
                    isScreenOn = snap.isScreenOn,
                    lastSeenAt = now
                )
            )
        }
        val current = _state.value
        if (snap.isOnline && current.profile.isPairedWithCloud && firebaseSync.isAvailable) {
            firebaseSync.pushMyStatus(current.profile.coupleId, current.myStatus)
        }
    }

    /**
     * Localizes any incoming or displayed PingMessage using the RECEIVER'S (this phone's)
     * active language (`AppStrings`) instead of the sender's language!
     * For custom user-created pings (`PingType.CUSTOM`), preserves the custom label & body.
     */
    fun localizePingForCurrentPhone(ping: PingMessage, s: AppStrings = strings()): Pair<String, String> {
        val sender = ping.fromName.ifBlank {
            _state.value.partnerStatus?.nickname?.ifBlank { _state.value.partnerStatus?.displayName } ?: s.appName
        }
        return if (ping.type == PingType.CUSTOM) {
            val customTitle = ping.title.ifBlank { "$sender • ${s.pingLabel(PingType.CUSTOM)} ${ping.emoji}" }
            val customBody = ping.body.ifBlank { s.pingBody(PingType.CUSTOM) }
            customTitle to customBody
        } else {
            val localizedTitle = "$sender • ${s.pingLabel(ping.type)} ${ping.emoji.ifBlank { ping.type.emoji }}"
            val localizedBody = s.pingBody(ping.type)
            localizedTitle to localizedBody
        }
    }

    private fun attachCloudListeners(coupleId: String, myUid: String) {
        val lastDeliveredTs = _state.value.profile.lastDeliveredPingTimestamp
        firebaseSync.startListening(
            coupleId = coupleId,
            myUid = myUid,
            lastDeliveredPingTimestamp = lastDeliveredTs,
            onCoupleStartDate = { remoteDate ->
                commit { s ->
                    if (s.profile.relationshipStartDate != remoteDate) {
                        s.copy(profile = s.profile.copy(relationshipStartDate = remoteDate))
                    } else s
                }
            },
            onPartnerStatus = { partner ->
                commit { s ->
                    s.copy(
                        partnerStatus = partner,
                        profile = s.profile.copy(isPartnerJoined = partner != null)
                    )
                }
            },
            onPingsUpdated = { allPings, incomingNew ->
                var newestTs = _state.value.profile.lastDeliveredPingTimestamp
                incomingNew.forEach { if (it.timestamp > newestTs) newestTs = it.timestamp }
                commit { s ->
                    s.copy(
                        pings = allPings,
                        profile = if (newestTs > s.profile.lastDeliveredPingTimestamp) {
                            s.profile.copy(lastDeliveredPingTimestamp = newestTs)
                        } else s.profile
                    )
                }

                // Notify ONLY for incoming pings sent by the PARTNER — translated into THIS phone's language
                // AND carrying the true sent timestamp (`ping.timestamp`)!
                val receiverLang = AppLanguage.fromCode(_state.value.profile.languageCode)
                val receiverStrings = StringsCatalog.forLanguage(receiverLang)
                incomingNew.forEach { ping ->
                    val (localizedTitle, localizedBody) = localizePingForCurrentPhone(ping, receiverStrings)
                    NotificationHelper.showLovePingNotification(
                        context = context,
                        title = localizedTitle,
                        body = localizedBody,
                        sentAtMs = ping.timestamp,
                        lang = receiverLang
                    )
                }
            },
            onRemindersUpdated = { remoteReminders ->
                if (remoteReminders.isNotEmpty()) {
                    commit { s -> s.copy(reminders = remoteReminders.sortedBy { it.nextTriggerAt }) }
                    rescheduleAllReminders()
                }
            },
            onNotesUpdated = { remoteNotes ->
                commit { s -> s.copy(notes = remoteNotes.sortedByDescending { it.isPinned }) }
            }
        )
    }

    private fun strings() = StringsCatalog.forLanguage(
        AppLanguage.fromCode(_state.value.profile.languageCode)
    )

    private fun commit(transform: (AppState) -> AppState) {
        val next = transform(_state.value).copy(isFirebaseReady = firebaseSync.isAvailable)
        _state.value = next
        localStore.save(next)
    }

    fun setLanguage(lang: AppLanguage) {
        commit { s ->
            s.copy(profile = s.profile.copy(languageCode = lang.code))
        }
    }

    fun dismissBackgroundPrompt() {
        commit { s ->
            s.copy(profile = s.profile.copy(backgroundPromptDismissed = true))
        }
    }

    fun saveOnboardingIdentity(firstName: String, nickname: String, avatarEmoji: String, lang: AppLanguage) {
        val cleanName = firstName.trim()
        val cleanNick = nickname.trim()
        val now = System.currentTimeMillis()
        commit { s ->
            s.copy(
                profile = s.profile.copy(languageCode = lang.code),
                myStatus = s.myStatus.copy(
                    displayName = cleanName,
                    nickname = cleanNick,
                    avatarEmoji = avatarEmoji,
                    lastSeenAt = now
                )
            )
        }
    }

    fun markOnboardingComplete() {
        commit { s -> s.copy(profile = s.profile.copy(isOnboarded = true)) }
    }

    fun completeOnboarding(firstName: String, nickname: String, lang: AppLanguage) {
        saveOnboardingIdentity(firstName, nickname, _state.value.myStatus.avatarEmoji, lang)
        markOnboardingComplete()
    }

    fun updateProfile(firstName: String, nickname: String) {
        commit { s ->
            s.copy(
                myStatus = s.myStatus.copy(
                    displayName = firstName.trim(),
                    nickname = nickname.trim()
                )
            )
        }
        val current = _state.value
        if (current.profile.isPairedWithCloud && firebaseSync.isAvailable && DeviceStatusMonitor.isOnline(context)) {
            firebaseSync.pushMyStatus(current.profile.coupleId, current.myStatus)
        }
    }

    fun resetAllData() {
        firebaseSync.stopListening()
        BackgroundSyncService.stop(context)
        _state.value.reminders.forEach { ReminderScheduler.cancel(context, it.id) }
        val fresh = localStore.clearAll().copy(isFirebaseReady = firebaseSync.isAvailable)
        _state.value = fresh
        refreshMyDeviceStatus()
    }

    fun refreshMyDeviceStatus() {
        applyDeviceSnapshot(DeviceStatusMonitor.capture(context))
    }

    fun updateMyLocation(lat: Double, lon: Double, accuracy: Float, label: String) {
        val now = System.currentTimeMillis()
        commit { s ->
            val ownerDisplay = s.myStatus.nickname.ifBlank { s.myStatus.displayName }
            val newEntry = LocationEntry(
                userId = s.myStatus.userId,
                ownerName = ownerDisplay,
                latitude = lat,
                longitude = lon,
                timestamp = now,
                label = label
            )
            s.copy(
                myStatus = s.myStatus.copy(
                    hasLocation = true,
                    latitude = lat,
                    longitude = lon,
                    accuracyMeters = accuracy,
                    locationLabel = label,
                    lastSeenAt = now
                ),
                locationHistory = (listOf(newEntry) + s.locationHistory).take(50)
            )
        }
        val current = _state.value
        if (current.profile.isPairedWithCloud && firebaseSync.isAvailable && DeviceStatusMonitor.isOnline(context)) {
            firebaseSync.pushMyStatus(current.profile.coupleId, current.myStatus)
        }
    }

    fun setLocationSharingEnabled(enabled: Boolean) {
        commit { s ->
            s.copy(myStatus = s.myStatus.copy(locationSharingEnabled = enabled))
        }
        val current = _state.value
        if (current.profile.isPairedWithCloud && firebaseSync.isAvailable && DeviceStatusMonitor.isOnline(context)) {
            firebaseSync.pushMyStatus(current.profile.coupleId, current.myStatus)
        }
    }

    fun setMyMood(mood: MoodOption) {
        val now = System.currentTimeMillis()
        commit { s ->
            s.copy(
                myStatus = s.myStatus.copy(
                    moodId = mood.id,
                    moodEmoji = mood.emoji,
                    lastSeenAt = now
                )
            )
        }
        val current = _state.value
        if (current.profile.isPairedWithCloud && firebaseSync.isAvailable && DeviceStatusMonitor.isOnline(context)) {
            firebaseSync.pushMyStatus(current.profile.coupleId, current.myStatus)
        }
    }

    fun addCustomQuickPing(label: String, body: String, emoji: String): CustomQuickPing? {
        val cleanLabel = label.trim().take(40)
        if (cleanLabel.isEmpty()) return null
        val item = CustomQuickPing(
            label = cleanLabel,
            body = body.trim().take(240),
            emoji = emoji.ifBlank { "💌" }
        )
        commit { s ->
            s.copy(customPings = s.customPings + item)
        }
        return item
    }

    fun deleteCustomQuickPing(id: String) {
        commit { s ->
            s.copy(customPings = s.customPings.filterNot { it.id == id })
        }
    }

    fun sendPing(
        type: PingType,
        customBody: String? = null,
        customTitleLabel: String? = null,
        customEmoji: String? = null
    ): PingSendResult {
        val current = _state.value
        val partner = current.partnerStatus
        if (!DeviceStatusMonitor.isOnline(context)) {
            return PingSendResult.OFFLINE
        }
        if (!current.profile.isPairedWithCloud || partner == null) {
            return PingSendResult.NOT_PAIRED
        }
        val s = strings()
        val senderName = current.myStatus.nickname.ifBlank { current.myStatus.displayName }
        val uid = firebaseSync.currentUserId ?: current.myStatus.userId
        val chosenEmoji = customEmoji?.takeIf { it.isNotBlank() } ?: type.emoji
        val chosenLabel = customTitleLabel?.takeIf { it.isNotBlank() } ?: s.pingLabel(type)
        val body = customBody?.takeIf { it.isNotBlank() } ?: if (type == PingType.CUSTOM) chosenLabel else s.pingBody(type)

        val ping = PingMessage(
            fromUserId = uid,
            fromName = senderName,
            toUserId = partner.userId,
            type = type,
            title = "$senderName • $chosenLabel $chosenEmoji",
            body = body,
            emoji = chosenEmoji,
            timestamp = System.currentTimeMillis()
        )
        commit { st ->
            st.copy(pings = (listOf(ping) + st.pings).take(40))
        }
        if (firebaseSync.isAvailable) {
            firebaseSync.pushPing(current.profile.coupleId, ping)
        }
        return PingSendResult.SENT
    }

    fun addReminder(reminder: ReminderItem) {
        val uid = firebaseSync.currentUserId ?: _state.value.myStatus.userId
        val scheduled = reminder.copy(
            createdBy = uid,
            nextTriggerAt = ReminderScheduler.computeNextTrigger(reminder)
        )
        commit { s ->
            s.copy(reminders = (listOf(scheduled) + s.reminders).sortedBy { it.nextTriggerAt })
        }
        if (scheduled.isEnabled) {
            ReminderScheduler.schedule(context, scheduled)
        }
        val current = _state.value
        if (current.profile.isPairedWithCloud && firebaseSync.isAvailable) {
            firebaseSync.pushReminder(current.profile.coupleId, scheduled)
        }
    }

    fun toggleReminder(reminderId: String, enabled: Boolean) {
        var updated: ReminderItem? = null
        commit { s ->
            s.copy(
                reminders = s.reminders.map { r ->
                    if (r.id == reminderId) {
                        val next = r.copy(
                            isEnabled = enabled,
                            nextTriggerAt = if (enabled) {
                                ReminderScheduler.computeNextTrigger(r)
                            } else {
                                r.nextTriggerAt
                            }
                        )
                        updated = next
                        next
                    } else r
                }
            )
        }
        updated?.let { r ->
            if (r.isEnabled) ReminderScheduler.schedule(context, r)
            else ReminderScheduler.cancel(context, r.id)
            val current = _state.value
            if (current.profile.isPairedWithCloud && firebaseSync.isAvailable) {
                firebaseSync.pushReminder(current.profile.coupleId, r)
            }
        }
    }

    fun deleteReminder(reminderId: String) {
        ReminderScheduler.cancel(context, reminderId)
        commit { s ->
            s.copy(reminders = s.reminders.filterNot { it.id == reminderId })
        }
        val current = _state.value
        if (current.profile.isPairedWithCloud && firebaseSync.isAvailable) {
            firebaseSync.deleteReminder(current.profile.coupleId, reminderId)
        }
    }

    fun onReminderFired(reminderId: String) {
        val target = _state.value.reminders.firstOrNull { it.id == reminderId } ?: return
        if (target.repeatType == RepeatType.ONCE) {
            toggleReminder(reminderId, false)
        } else {
            val nextTime = ReminderScheduler.computeNextTrigger(
                reminder = target,
                fromTimeMs = System.currentTimeMillis() + 60_000L
            )
            val updated = target.copy(nextTriggerAt = nextTime)
            commit { s ->
                s.copy(
                    reminders = s.reminders.map { if (it.id == reminderId) updated else it }
                        .sortedBy { it.nextTriggerAt }
                )
            }
            ReminderScheduler.schedule(context, updated)
        }
    }

    fun rescheduleAllReminders() {
        _state.value.reminders.filter { it.isEnabled }.forEach { reminder ->
            val updated = reminder.copy(
                nextTriggerAt = if (reminder.nextTriggerAt > System.currentTimeMillis()) {
                    reminder.nextTriggerAt
                } else {
                    ReminderScheduler.computeNextTrigger(reminder)
                }
            )
            ReminderScheduler.schedule(context, updated)
        }
    }

    fun addNote(
        content: String,
        categoryKey: String = "msg",
        title: String = "",
        isPinned: Boolean = false,
        onError: ((String) -> Unit)? = null
    ) {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return
        val current = _state.value
        val author = current.myStatus.nickname.ifBlank { current.myStatus.displayName }.ifBlank { "User" }
        val uid = firebaseSync.currentUserId ?: current.myStatus.userId
        val note = SharedNote(
            authorId = uid,
            authorName = author,
            title = title.trim(),
            content = trimmed,
            categoryKey = categoryKey,
            isPinned = isPinned,
            timestamp = System.currentTimeMillis()
        )
        commit { s ->
            s.copy(notes = (listOf(note) + s.notes).sortedByDescending { it.isPinned })
        }
        if (current.profile.isPairedWithCloud && firebaseSync.isAvailable) {
            firebaseSync.pushNote(current.profile.coupleId, note) { err ->
                Log.e("NabdaRepository", "pushNote error: $err")
                onError?.invoke(err)
            }
        }
    }

    fun togglePinNote(noteId: String) {
        var newPinned = false
        commit { s ->
            s.copy(
                notes = s.notes.map { n ->
                    if (n.id == noteId) {
                        newPinned = !n.isPinned
                        n.copy(isPinned = newPinned)
                    } else n
                }.sortedByDescending { it.isPinned }
            )
        }
        val current = _state.value
        if (current.profile.isPairedWithCloud && firebaseSync.isAvailable) {
            firebaseSync.updateNotePin(current.profile.coupleId, noteId, newPinned)
        }
    }

    fun deleteNote(noteId: String) {
        commit { s ->
            s.copy(notes = s.notes.filterNot { it.id == noteId })
        }
        val current = _state.value
        if (current.profile.isPairedWithCloud && firebaseSync.isAvailable) {
            firebaseSync.deleteNote(current.profile.coupleId, noteId)
        }
    }

    fun updateRelationshipStartDate(startDateMs: Long) {
        val clamped = startDateMs.coerceAtMost(System.currentTimeMillis())
        commit { s ->
            s.copy(profile = s.profile.copy(relationshipStartDate = clamped))
        }
        val current = _state.value
        if (current.profile.isPairedWithCloud && firebaseSync.isAvailable) {
            firebaseSync.pushRelationshipStartDate(current.profile.coupleId, clamped)
        }
    }

    fun updateSettings(locationIntervalMinutes: Int, lowBatteryThreshold: Int) {
        commit { s ->
            s.copy(
                profile = s.profile.copy(
                    locationIntervalMinutes = locationIntervalMinutes,
                    lowBatteryAlertThreshold = lowBatteryThreshold
                )
            )
        }
    }

    fun regeneratePairCode(): String {
        val code = (100000..999999).random().toString()
        commit { s ->
            s.copy(profile = s.profile.copy(pairCode = code))
        }
        return code
    }

    suspend fun pairWithCloud(pairCode: String, isCreating: Boolean): Result<String> {
        val s = strings()
        if (!DeviceStatusMonitor.isOnline(context)) {
            return Result.failure(IllegalStateException(s.netOffline))
        }
        if (!firebaseSync.isAvailable) {
            return Result.failure(IllegalStateException(s.toastNeedFirebase))
        }
        val myDisplay = _state.value.myStatus.nickname.ifBlank { _state.value.myStatus.displayName }
        val uidResult = firebaseSync.ensureSignedIn(myDisplay)
        val uid = uidResult.getOrElse { return Result.failure(it) }

        val coupleResult = if (isCreating) {
            firebaseSync.createOrGetCouple(uid, pairCode, _state.value.profile.relationshipStartDate)
        } else {
            firebaseSync.joinCoupleByCode(uid, pairCode)
        }
        val coupleId = coupleResult.getOrElse { return Result.failure(it) }

        commit { st ->
            st.copy(
                profile = st.profile.copy(
                    coupleId = coupleId,
                    pairCode = pairCode,
                    isPairedWithCloud = true,
                    myUserId = uid,
                    lastDeliveredPingTimestamp = System.currentTimeMillis()
                ),
                myStatus = st.myStatus.copy(userId = uid)
            )
        }
        firebaseSync.pushMyStatus(coupleId, _state.value.myStatus)
        attachCloudListeners(coupleId, uid)
        BackgroundSyncService.start(context)
        return Result.success(coupleId)
    }

    companion object {
        @Volatile
        private var instance: NabdaRepository? = null

        fun getInstance(context: Context): NabdaRepository {
            return instance ?: synchronized(this) {
                instance ?: NabdaRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
