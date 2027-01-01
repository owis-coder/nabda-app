package com.nabda.couples.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nabda.couples.data.NabdaRepository
import com.nabda.couples.data.PingSendResult
import com.nabda.couples.data.i18n.StringsCatalog
import com.nabda.couples.data.model.AppLanguage
import com.nabda.couples.data.model.AppState
import com.nabda.couples.data.model.CustomQuickPing
import com.nabda.couples.data.model.MoodOption
import com.nabda.couples.data.model.PingType
import com.nabda.couples.data.model.ReminderItem
import com.nabda.couples.util.NotificationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class NabdaViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = NabdaRepository.getInstance(application)

    val state: StateFlow<AppState> = repository.state

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private fun s() = StringsCatalog.forLanguage(
        AppLanguage.fromCode(state.value.profile.languageCode)
    )

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun setLanguage(lang: AppLanguage) {
        repository.setLanguage(lang)
    }

    fun dismissBackgroundPrompt() {
        repository.dismissBackgroundPrompt()
    }

    fun saveOnboardingIdentity(firstName: String, nickname: String, avatarEmoji: String, lang: AppLanguage) {
        repository.saveOnboardingIdentity(firstName, nickname, avatarEmoji, lang)
    }

    fun completeOnboarding(firstName: String, nickname: String, lang: AppLanguage) {
        repository.completeOnboarding(firstName, nickname, lang)
    }

    fun pairAndFinishOnboarding(pairCode: String, isCreating: Boolean, onDone: (Result<String>) -> Unit) {
        viewModelScope.launch {
            val result = repository.pairWithCloud(pairCode, isCreating)
            if (result.isSuccess) {
                repository.markOnboardingComplete()
                _toastMessage.value = s().toastPairedOk
            } else {
                _toastMessage.value = result.exceptionOrNull()?.message ?: s().toastJoinFail
            }
            onDone(result)
        }
    }

    fun updateProfile(firstName: String, nickname: String) {
        repository.updateProfile(firstName, nickname)
        _toastMessage.value = s().toastProfileSaved
    }

    fun resetAllData() {
        repository.resetAllData()
    }

    fun refreshMyStatus() {
        repository.refreshMyDeviceStatus()
    }

    fun refreshMyStatusWithToast() {
        repository.refreshMyDeviceStatus()
        _toastMessage.value = s().toastStatusUpdated
    }

    fun updateMyLocation(lat: Double, lon: Double, accuracy: Float) {
        repository.updateMyLocation(lat, lon, accuracy, s().myLiveLocationLabel)
    }

    fun setLocationSharing(enabled: Boolean) {
        repository.setLocationSharingEnabled(enabled)
        _toastMessage.value = if (enabled) s().toastLocOn else s().toastLocOff
    }

    fun setMyMood(mood: MoodOption) {
        repository.setMyMood(mood)
        _toastMessage.value = s().toastMoodUpdated("${s().moodLabel(mood)} ${mood.emoji}")
    }

    fun sendPing(type: PingType, customBody: String? = null) {
        _toastMessage.value = when (repository.sendPing(type, customBody)) {
            PingSendResult.SENT -> s().toastPingSent("${s().pingLabel(type)} ${type.emoji}")
            PingSendResult.OFFLINE -> s().netOffline
            PingSendResult.NOT_PAIRED -> s().notPairedTitle
        }
    }

    fun sendCustomPing(custom: CustomQuickPing) {
        val result = repository.sendPing(
            type = PingType.CUSTOM,
            customBody = custom.body.ifBlank { custom.label },
            customTitleLabel = custom.label,
            customEmoji = custom.emoji
        )
        _toastMessage.value = when (result) {
            PingSendResult.SENT -> s().toastPingSent("${custom.label} ${custom.emoji}")
            PingSendResult.OFFLINE -> s().netOffline
            PingSendResult.NOT_PAIRED -> s().notPairedTitle
        }
    }

    fun addCustomQuickPing(label: String, body: String, emoji: String, sendImmediately: Boolean) {
        val created = repository.addCustomQuickPing(label, body, emoji) ?: return
        if (sendImmediately) {
            sendCustomPing(created)
        } else {
            _toastMessage.value = s().toastCustomPingAdded
        }
    }

    fun deleteCustomQuickPing(id: String) {
        repository.deleteCustomQuickPing(id)
    }

    fun addReminder(reminder: ReminderItem) {
        repository.addReminder(reminder)
        _toastMessage.value = s().toastReminderSaved
    }

    fun toggleReminder(reminderId: String, enabled: Boolean) {
        repository.toggleReminder(reminderId, enabled)
    }

    fun deleteReminder(reminderId: String) {
        repository.deleteReminder(reminderId)
        _toastMessage.value = s().toastReminderDeleted
    }

    fun testReminderNotification() {
        val lang = AppLanguage.fromCode(state.value.profile.languageCode)
        val str = StringsCatalog.forLanguage(lang)
        NotificationHelper.showReminderNotification(
            context = getApplication(),
            reminderId = "test-${System.currentTimeMillis()}",
            title = str.appName,
            message = str.toastTestSent,
            lang = lang
        )
        _toastMessage.value = str.toastTestSent
    }

    fun addNote(content: String, categoryKey: String = "msg", title: String = "", isPinned: Boolean = false) {
        repository.addNote(content, categoryKey, title, isPinned) { err ->
            _toastMessage.value = err
        }
        _toastMessage.value = s().toastNoteAdded
    }

    fun togglePinNote(noteId: String) {
        repository.togglePinNote(noteId)
    }

    fun deleteNote(noteId: String) {
        repository.deleteNote(noteId)
        _toastMessage.value = s().toastNoteDeleted
    }

    fun updateRelationshipStartDate(startDateMs: Long) {
        repository.updateRelationshipStartDate(startDateMs)
        _toastMessage.value = s().toastDateUpdated
    }

    fun updateSettings(locationIntervalMinutes: Int, lowBatteryThreshold: Int) {
        repository.updateSettings(locationIntervalMinutes, lowBatteryThreshold)
        _toastMessage.value = s().toastSettingsSaved
    }

    fun regeneratePairCode(): String {
        val code = repository.regeneratePairCode()
        _toastMessage.value = s().toastNewCode(code)
        return code
    }

    fun pairWithCloud(pairCode: String, isCreating: Boolean) {
        viewModelScope.launch {
            val result = repository.pairWithCloud(pairCode, isCreating)
            result.onSuccess {
                _toastMessage.value = s().toastPairedOk
            }.onFailure { err ->
                _toastMessage.value = err.message ?: s().toastJoinFail
            }
        }
    }
}
