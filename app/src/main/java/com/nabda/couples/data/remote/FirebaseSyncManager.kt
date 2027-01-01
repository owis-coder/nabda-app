package com.nabda.couples.data.remote

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.nabda.couples.data.model.PartnerStatus
import com.nabda.couples.data.model.PingMessage
import com.nabda.couples.data.model.PingType
import com.nabda.couples.data.model.ReminderItem
import com.nabda.couples.data.model.ReminderTarget
import com.nabda.couples.data.model.RepeatType
import com.nabda.couples.data.model.SharedNote
import kotlinx.coroutines.tasks.await

/**
 * Firebase Cloud Sync layer with real-time Firestore listeners.
 * Uses explicit field maps matching firestore.rules so Kotlin `is*` Boolean fields
 * (isPinned, isEnabled, isCharging, isScreenOn, hasLocation) are NEVER renamed by JavaBean reflection.
 */
class FirebaseSyncManager(private val context: Context) {

    private val listeners = mutableListOf<ListenerRegistration>()

    val isAvailable: Boolean
        get() = try {
            FirebaseApp.getApps(context).isNotEmpty()
        } catch (_: Exception) {
            false
        }

    private val auth: FirebaseAuth?
        get() = if (isAvailable) FirebaseAuth.getInstance() else null

    private val db: FirebaseFirestore?
        get() = if (isAvailable) FirebaseFirestore.getInstance() else null

    val currentUserId: String?
        get() = auth?.currentUser?.uid

    suspend fun ensureSignedIn(displayName: String): Result<String> {
        val firebaseAuth = auth ?: return Result.failure(IllegalStateException("Firebase غير متوفر"))
        val firestore = db ?: return Result.failure(IllegalStateException("Firestore غير متوفر"))
        return try {
            val user = firebaseAuth.currentUser ?: firebaseAuth.signInAnonymously().await().user
            val uid = user?.uid ?: return Result.failure(IllegalStateException("لم يتم إرجاع معرّف مستخدم"))
            val fcmToken = try {
                FirebaseMessaging.getInstance().token.await()
            } catch (_: Exception) {
                null
            }
            val userData = mutableMapOf<String, Any>(
                "uid" to uid,
                "displayName" to displayName.ifBlank { "User" }.take(60),
                "updatedAt" to System.currentTimeMillis()
            )
            if (!fcmToken.isNullOrBlank()) {
                userData["fcmToken"] = fcmToken
            }
            firestore.collection("users").document(uid)
                .set(userData, SetOptions.merge()).await()
            Result.success(uid)
        } catch (e: Exception) {
            val msg = e.message ?: "Auth error"
            Log.e(TAG, "Firebase sign-in failed: $msg", e)
            val friendly = when {
                msg.contains("CONFIGURATION_NOT_FOUND", ignoreCase = true) ||
                    msg.contains("operation is not allowed", ignoreCase = true) ||
                    msg.contains("admin-restricted-operation", ignoreCase = true) ->
                    "يجب تفعيل Anonymous Sign-In من Firebase Console ← Authentication"
                msg.contains("network", ignoreCase = true) ->
                    "تأكد من اتصال الإنترنت وجرّب مرة أخرى"
                else -> "فشل الدخول للسحابة: $msg"
            }
            Result.failure(IllegalStateException(friendly))
        }
    }

    suspend fun createOrGetCouple(uid: String, pairCode: String, startDateMs: Long): Result<String> {
        val firestore = db ?: return Result.failure(IllegalStateException("Firestore غير متوفر"))
        return try {
            val coupleId = "couple_$pairCode"
            val docRef = firestore.collection("couples").document(coupleId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "coupleId" to coupleId,
                        "pairCode" to pairCode,
                        "members" to listOf(uid),
                        "relationshipStartDate" to startDateMs.coerceAtLeast(0L),
                        "createdBy" to uid,
                        "createdAt" to System.currentTimeMillis()
                    )
                ).await()
            }
            firestore.collection("users").document(uid)
                .set(mapOf("coupleId" to coupleId), SetOptions.merge()).await()
            Result.success(coupleId)
        } catch (e: Exception) {
            Log.e(TAG, "createOrGetCouple failed: ${e.message}", e)
            Result.failure(IllegalStateException("تعذر إنشاء الغرفة: ${e.message}"))
        }
    }

    suspend fun joinCoupleByCode(uid: String, pairCode: String): Result<String> {
        val firestore = db ?: return Result.failure(IllegalStateException("Firestore غير متوفر"))
        return try {
            val coupleId = "couple_${pairCode.trim()}"
            val docRef = firestore.collection("couples").document(coupleId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("الكود غير صحيح أو الغرفة غير موجودة"))
            }
            @Suppress("UNCHECKED_CAST")
            val members = (snap.get("members") as? List<String>)?.toMutableList() ?: mutableListOf()
            if (!members.contains(uid)) {
                if (members.size >= 2) {
                    return Result.failure(IllegalStateException("هذه الغرفة ممتلئة بالفعل (شخصان)"))
                }
                members.add(uid)
                docRef.update("members", members).await()
            }
            firestore.collection("users").document(uid)
                .set(mapOf("coupleId" to coupleId), SetOptions.merge()).await()
            Result.success(coupleId)
        } catch (e: Exception) {
            val msg = e.message ?: ""
            Log.e(TAG, "joinCoupleByCode failed: $msg", e)
            val friendly = if (msg.contains("PERMISSION_DENIED", ignoreCase = true)) {
                "الكود غير متاح أو الغرفة ممتلئة بالفعل (شخصان). أنشئ كوداً جديداً أو تأكد من الكود."
            } else {
                "تعذر الانضمام للغرفة: $msg"
            }
            Result.failure(IllegalStateException(friendly))
        }
    }

    fun startListening(
        coupleId: String,
        myUid: String,
        lastDeliveredPingTimestamp: Long,
        onCoupleStartDate: (Long) -> Unit,
        onPartnerStatus: (PartnerStatus?) -> Unit,
        onPingsUpdated: (List<PingMessage>, List<PingMessage>) -> Unit,
        onRemindersUpdated: (List<ReminderItem>) -> Unit,
        onNotesUpdated: (List<SharedNote>) -> Unit
    ) {
        stopListening()
        val firestore = db ?: return
        val seenPingIds = mutableSetOf<String>()
        var isFirstPingLoad = true
        val baselineTs = if (lastDeliveredPingTimestamp > 0L) {
            lastDeliveredPingTimestamp
        } else {
            // If never tracked before, catch up missed partner pings from the last 72 hours
            System.currentTimeMillis() - (72L * 3600_000L)
        }

        // 0. Couple metadata (relationshipStartDate real-time sync)
        val coupleReg = firestore.collection("couples").document(coupleId)
            .addSnapshotListener { doc, err ->
                if (err != null || doc == null || !doc.exists()) return@addSnapshotListener
                val startDate = doc.getLong("relationshipStartDate") ?: 0L
                if (startDate > 0L) {
                    onCoupleStartDate(startDate)
                }
            }
        listeners.add(coupleReg)

        // 1. Partner live status & location
        val membersReg = firestore.collection("couples").document(coupleId)
            .collection("members")
            .addSnapshotListener { snapshot, err ->
                if (err != null || snapshot == null) return@addSnapshotListener
                val partnerDoc = snapshot.documents.firstOrNull { it.id != myUid }
                if (partnerDoc == null) {
                    onPartnerStatus(null)
                } else {
                    val lat = partnerDoc.getDouble("latitude") ?: 0.0
                    val lon = partnerDoc.getDouble("longitude") ?: 0.0
                    val hasLoc = partnerDoc.getBoolean("hasLocation") ?: (lat != 0.0 || lon != 0.0)
                    onPartnerStatus(
                        PartnerStatus(
                            userId = partnerDoc.id,
                            displayName = partnerDoc.getString("displayName") ?: "",
                            nickname = partnerDoc.getString("nickname") ?: "",
                            moodId = partnerDoc.getString("moodId") ?: "love",
                            moodEmoji = partnerDoc.getString("moodEmoji") ?: "🥰",
                            batteryLevel = (partnerDoc.getLong("batteryLevel") ?: 0L).toInt(),
                            isCharging = partnerDoc.getBoolean("isCharging") ?: false,
                            ringerMode = partnerDoc.getString("ringerMode") ?: "normal",
                            networkType = partnerDoc.getString("networkType") ?: "offline",
                            isScreenOn = partnerDoc.getBoolean("isScreenOn") ?: false,
                            hasLocation = hasLoc,
                            latitude = lat,
                            longitude = lon,
                            accuracyMeters = (partnerDoc.getDouble("accuracyMeters") ?: 0.0).toFloat(),
                            locationLabel = partnerDoc.getString("locationLabel") ?: "",
                            locationSharingEnabled = partnerDoc.getBoolean("locationSharingEnabled") ?: false,
                            lastSeenAt = partnerDoc.getLong("lastSeenAt") ?: System.currentTimeMillis()
                        )
                    )
                }
            }
        listeners.add(membersReg)

        // 2. Real-time Pings (notify ONLY when a NEW ping arrives from PARTNER!)
        val pingsReg = firestore.collection("couples").document(coupleId)
            .collection("pings")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(40)
            .addSnapshotListener { snapshot, err ->
                if (err != null || snapshot == null) return@addSnapshotListener
                val allPings = snapshot.documents.mapNotNull { doc ->
                    val typeStr = doc.getString("type") ?: return@mapNotNull null
                    val type = runCatching { PingType.valueOf(typeStr) }.getOrDefault(PingType.MISS_YOU)
                    PingMessage(
                        id = doc.id,
                        fromUserId = doc.getString("fromUserId") ?: "",
                        fromName = doc.getString("fromName") ?: "",
                        toUserId = doc.getString("toUserId") ?: "",
                        type = type,
                        title = doc.getString("title") ?: "",
                        body = doc.getString("body") ?: "",
                        emoji = doc.getString("emoji") ?: type.emoji,
                        timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis()
                    )
                }
                val newIncoming = if (isFirstPingLoad) {
                    isFirstPingLoad = false
                    seenPingIds.addAll(allPings.map { it.id })
                    // Deliver missed pings sent while the app was closed/offline (with their REAL past timestamp!)
                    allPings.filter { it.fromUserId != myUid && it.timestamp > baselineTs }
                        .sortedBy { it.timestamp }
                } else {
                    allPings.filter { it.id !in seenPingIds && it.fromUserId != myUid }
                        .sortedBy { it.timestamp }
                        .also { seenPingIds.addAll(allPings.map { p -> p.id }) }
                }
                onPingsUpdated(allPings, newIncoming)
            }
        listeners.add(pingsReg)

        // 3. Shared Notes (manual field parsing to preserve isPinned!)
        val notesReg = firestore.collection("couples").document(coupleId)
            .collection("notes")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(60)
            .addSnapshotListener { snapshot, err ->
                if (err != null || snapshot == null) {
                    Log.w(TAG, "notes listener error: ${err?.message}")
                    return@addSnapshotListener
                }
                val notes = snapshot.documents.mapNotNull { doc ->
                    val rawContent = doc.getString("content") ?: return@mapNotNull null
                    val (parsedTitle, parsedBody) = if (rawContent.contains(TITLE_SEP)) {
                        val parts = rawContent.split(TITLE_SEP, limit = 2)
                        parts[0] to parts[1]
                    } else {
                        "" to rawContent
                    }
                    SharedNote(
                        id = doc.getString("id") ?: doc.id,
                        authorId = doc.getString("authorId") ?: "",
                        authorName = doc.getString("authorName") ?: "",
                        title = parsedTitle,
                        content = parsedBody,
                        categoryKey = doc.getString("categoryKey") ?: doc.getString("category") ?: "msg",
                        isPinned = doc.getBoolean("isPinned") ?: doc.getBoolean("pinned") ?: false,
                        timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis()
                    )
                }
                onNotesUpdated(notes)
            }
        listeners.add(notesReg)

        // 4. Shared Reminders (manual field parsing to preserve isEnabled & enums!)
        val remindersReg = firestore.collection("couples").document(coupleId)
            .collection("reminders")
            .addSnapshotListener { snapshot, err ->
                if (err != null || snapshot == null) {
                    Log.w(TAG, "reminders listener error: ${err?.message}")
                    return@addSnapshotListener
                }
                val reminders = snapshot.documents.mapNotNull { doc ->
                    val title = doc.getString("title") ?: return@mapNotNull null
                    val targetStr = doc.getString("target") ?: "BOTH"
                    val repeatStr = doc.getString("repeatType") ?: "INTERVAL"
                    @Suppress("UNCHECKED_CAST")
                    val rawDays = (doc.get("daysOfWeek") as? List<Number>)?.map { it.toInt() }
                        ?: listOf(1, 2, 3, 4, 5, 6, 7)
                    ReminderItem(
                        id = doc.getString("id") ?: doc.id,
                        title = title,
                        message = doc.getString("message") ?: "",
                        createdBy = doc.getString("createdBy") ?: "",
                        target = runCatching { ReminderTarget.valueOf(targetStr) }.getOrDefault(ReminderTarget.BOTH),
                        repeatType = runCatching { RepeatType.valueOf(repeatStr) }.getOrDefault(RepeatType.INTERVAL),
                        intervalMinutes = (doc.getLong("intervalMinutes") ?: 60L).toInt(),
                        hour = (doc.getLong("hour") ?: 9L).toInt(),
                        minute = (doc.getLong("minute") ?: 0L).toInt(),
                        daysOfWeek = rawDays,
                        isEnabled = doc.getBoolean("isEnabled") ?: doc.getBoolean("enabled") ?: true,
                        nextTriggerAt = doc.getLong("nextTriggerAt") ?: System.currentTimeMillis() + 3600_000L,
                        createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
                    )
                }
                onRemindersUpdated(reminders)
            }
        listeners.add(remindersReg)
    }

    fun stopListening() {
        listeners.forEach { it.remove() }
        listeners.clear()
    }

    fun pushRelationshipStartDate(coupleId: String, startDateMs: Long) {
        val firestore = db ?: return
        firestore.collection("couples").document(coupleId)
            .update("relationshipStartDate", startDateMs.coerceAtLeast(0L))
            .addOnFailureListener { e -> Log.e(TAG, "pushRelationshipStartDate failed: ${e.message}") }
    }

    fun pushMyStatus(coupleId: String, status: PartnerStatus) {
        val firestore = db ?: return
        val uid = currentUserId ?: return
        firestore.collection("couples").document(coupleId)
            .collection("members").document(uid)
            .set(
                mapOf(
                    "userId" to uid,
                    "displayName" to status.displayName.ifBlank { "User" }.take(60),
                    "nickname" to status.nickname.take(60),
                    "moodId" to status.moodId,
                    "moodEmoji" to status.moodEmoji,
                    "batteryLevel" to status.batteryLevel.coerceIn(0, 100),
                    "isCharging" to status.isCharging,
                    "ringerMode" to status.ringerMode,
                    "networkType" to status.networkType,
                    "isScreenOn" to status.isScreenOn,
                    "hasLocation" to status.hasLocation,
                    "latitude" to status.latitude.coerceIn(-90.0, 90.0),
                    "longitude" to status.longitude.coerceIn(-180.0, 180.0),
                    "accuracyMeters" to status.accuracyMeters.coerceIn(0f, 100000f),
                    "locationLabel" to status.locationLabel.take(120),
                    "locationSharingEnabled" to status.locationSharingEnabled,
                    "lastSeenAt" to status.lastSeenAt
                ),
                SetOptions.merge()
            )
            .addOnFailureListener { e -> Log.e(TAG, "pushMyStatus failed: ${e.message}") }
    }

    fun pushReminder(coupleId: String, reminder: ReminderItem) {
        val firestore = db ?: return
        val uid = currentUserId ?: reminder.createdBy
        firestore.collection("couples").document(coupleId)
            .collection("reminders").document(reminder.id)
            .set(
                mapOf(
                    "id" to reminder.id,
                    "title" to reminder.title.ifBlank { "Reminder" }.take(120),
                    "message" to reminder.message.take(500),
                    "createdBy" to uid,
                    "target" to reminder.target.name,
                    "repeatType" to reminder.repeatType.name,
                    "intervalMinutes" to reminder.intervalMinutes.coerceIn(0, 525600),
                    "hour" to reminder.hour.coerceIn(0, 23),
                    "minute" to reminder.minute.coerceIn(0, 59),
                    "daysOfWeek" to reminder.daysOfWeek.take(7),
                    "isEnabled" to reminder.isEnabled,
                    "nextTriggerAt" to reminder.nextTriggerAt.coerceAtLeast(0L),
                    "createdAt" to reminder.createdAt.coerceAtLeast(0L)
                )
            )
            .addOnFailureListener { e -> Log.e(TAG, "pushReminder failed: ${e.message}") }
    }

    fun deleteReminder(coupleId: String, reminderId: String) {
        val firestore = db ?: return
        firestore.collection("couples").document(coupleId)
            .collection("reminders").document(reminderId)
            .delete()
            .addOnFailureListener { e -> Log.e(TAG, "deleteReminder failed: ${e.message}") }
    }

    fun pushPing(coupleId: String, ping: PingMessage, onError: ((String) -> Unit)? = null) {
        val firestore = db ?: return
        val uid = currentUserId ?: ping.fromUserId
        firestore.collection("couples").document(coupleId)
            .collection("pings").document(ping.id)
            .set(
                mapOf(
                    "id" to ping.id,
                    "fromUserId" to uid,
                    "fromName" to ping.fromName.take(60),
                    "toUserId" to ping.toUserId.ifBlank { "partner" },
                    "type" to ping.type.name,
                    "title" to ping.title.take(100),
                    "body" to ping.body.take(500),
                    "emoji" to ping.emoji.take(16),
                    "timestamp" to ping.timestamp
                )
            )
            .addOnFailureListener { e ->
                Log.e(TAG, "pushPing failed: ${e.message}")
                onError?.invoke(e.message ?: "Ping upload failed")
            }
    }

    fun pushNote(coupleId: String, note: SharedNote, onError: ((String) -> Unit)? = null) {
        val firestore = db ?: return
        val uid = currentUserId ?: note.authorId
        val encodedContent = if (note.title.isNotBlank()) "${note.title}$TITLE_SEP${note.content}" else note.content
        firestore.collection("couples").document(coupleId)
            .collection("notes").document(note.id)
            .set(
                mapOf(
                    "id" to note.id,
                    "authorId" to uid,
                    "authorName" to note.authorName.ifBlank { "User" }.take(60),
                    "content" to encodedContent.take(2000),
                    "categoryKey" to note.categoryKey.ifBlank { "msg" }.take(40),
                    "isPinned" to note.isPinned,
                    "timestamp" to note.timestamp.coerceAtLeast(0L)
                )
            )
            .addOnFailureListener { e ->
                Log.e(TAG, "pushNote failed: ${e.message}")
                onError?.invoke(e.message ?: "Note upload failed")
            }
    }

    fun updateNotePin(coupleId: String, noteId: String, isPinned: Boolean) {
        val firestore = db ?: return
        firestore.collection("couples").document(coupleId)
            .collection("notes").document(noteId)
            .update("isPinned", isPinned)
            .addOnFailureListener { e -> Log.e(TAG, "updateNotePin failed: ${e.message}") }
    }

    fun deleteNote(coupleId: String, noteId: String) {
        val firestore = db ?: return
        firestore.collection("couples").document(coupleId)
            .collection("notes").document(noteId)
            .delete()
            .addOnFailureListener { e -> Log.e(TAG, "deleteNote failed: ${e.message}") }
    }

    companion object {
        private const val TAG = "FirebaseSyncManager"
        private const val TITLE_SEP = "\u001F"
    }
}
