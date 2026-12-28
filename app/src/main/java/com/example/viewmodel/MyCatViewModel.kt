package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.VoiceMicMonitor
import com.example.data.Agency
import com.example.data.AgencyBadge
import com.example.data.AgencyMember
import com.example.data.GiftItem
import com.example.data.GiftTransaction
import com.example.data.MicSeat
import com.example.data.MyCatRepository
import com.example.data.RoomCategory
import com.example.data.RoomMessage
import com.example.data.RoomParticipant
import com.example.data.RoomType
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VoiceRoom
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MyCatViewModel(
    private val repository: MyCatRepository,
    val currentUserId: String,
) : ViewModel() {

    val isAdmin: Boolean
        get() = repository.isCurrentUserAdmin()

    private fun <T> Flow<T>.toUiStateFlow(tagLabel: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $tagLabel", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "تعذر تحميل البيانات"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiStateFlow("userProfile")

    val directoryUsersState: StateFlow<UiState<List<UserProfile>>> =
        repository.observeDirectoryUsers().toUiStateFlow("directoryUsers")

    val liveRoomsState: StateFlow<UiState<List<VoiceRoom>>> =
        repository.observeLiveRooms().toUiStateFlow("liveRooms")

    val agenciesState: StateFlow<UiState<List<Agency>>> =
        repository.observeActiveAgencies().toUiStateFlow("agencies")

    val giftHistoryState: StateFlow<UiState<List<GiftTransaction>>> =
        repository.observeGiftHistory(currentUserId).toUiStateFlow("giftHistory")

    // Active Voice Room selection
    private val _activeRoomId = MutableStateFlow<String?>(null)
    val activeRoomId: StateFlow<String?> = _activeRoomId.asStateFlow()

    val activeRoomState: StateFlow<UiState<VoiceRoom?>> = _activeRoomId
        .flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(null) else repository.observeRoom(id)
        }
        .toUiStateFlow("activeRoom")

    val activeRoomMicsState: StateFlow<UiState<List<MicSeat>>> = _activeRoomId
        .flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(emptyList()) else repository.observeMicSeats(id)
        }
        .toUiStateFlow("activeRoomMics")

    val activeRoomParticipantsState: StateFlow<UiState<List<RoomParticipant>>> = _activeRoomId
        .flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(emptyList()) else repository.observeParticipants(id)
        }
        .toUiStateFlow("activeRoomParticipants")

    val activeRoomMessagesState: StateFlow<UiState<List<RoomMessage>>> = _activeRoomId
        .flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(emptyList()) else repository.observeRoomMessages(id)
        }
        .toUiStateFlow("activeRoomMessages")

    // Selected Agency detail
    private val _selectedAgencyId = MutableStateFlow<String?>(null)
    val selectedAgencyId: StateFlow<String?> = _selectedAgencyId.asStateFlow()

    val selectedAgencyMembersState: StateFlow<UiState<List<AgencyMember>>> = _selectedAgencyId
        .flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(emptyList()) else repository.observeAgencyMembers(id)
        }
        .toUiStateFlow("agencyMembers")

    // Live audio input level for unmuted mic seat
    private val _liveMicAmplitude = MutableStateFlow(0f)
    val liveMicAmplitude: StateFlow<Float> = _liveMicAmplitude.asStateFlow()
    private var micMonitorJob: Job? = null

    // Transient feedback banners
    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    private fun postFeedback(msg: String) {
        _feedbackMessage.value = msg
    }

    private fun currentProfileOrNull(): UserProfile? =
        (userProfileState.value as? UiState.Success)?.data

    // ==================== PROFILE ACTIONS ====================

    fun createProfile(
        displayName: String,
        bio: String,
        avatarPreset: String,
        avatarUrl: String? = null,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createUserProfile(displayName, bio, avatarPreset, avatarUrl)
            _isBusy.value = false
            result.onSuccess {
                postFeedback("تم إنشاء حسابك في MyCat بنجاح! حصلت على 1000 عملة ترحيبية")
            }.onFailure { err ->
                postFeedback(err.localizedMessage ?: "تعذر إنشاء الحساب")
            }
        }
    }

    fun updateProfile(
        displayName: String,
        bio: String,
        avatarPreset: String,
        avatarUrl: String? = null,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateUserProfile(displayName, bio, avatarPreset, avatarUrl)
            _isBusy.value = false
            result.onSuccess {
                postFeedback("تم تحديث الملف الشخصي بنجاح")
            }.onFailure { err ->
                postFeedback(err.localizedMessage ?: "تعذر تحديث الملف الشخصي")
            }
        }
    }

    fun claimDailyBonus() {
        val profile = currentProfileOrNull() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.claimDailyCoins(profile)
            _isBusy.value = false
            result.onSuccess {
                postFeedback("تمت إضافة 500 عملة ذهبية إلى رصيدك!")
            }.onFailure { err ->
                postFeedback(err.localizedMessage ?: "تعذر إضافة المكافأة")
            }
        }
    }

    // ==================== VOICE ROOM ACTIONS ====================

    fun createRoom(
        title: String,
        roomType: RoomType,
        category: RoomCategory,
        micCapacity: Long,
        onRoomCreated: (String) -> Unit,
    ) {
        val profile = currentProfileOrNull() ?: run {
            postFeedback("يرجى إكمال ملفك الشخصي أولاً")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createVoiceRoom(title, roomType, category, micCapacity, profile)
            _isBusy.value = false
            result.onSuccess { roomId ->
                _activeRoomId.value = roomId
                postFeedback(
                    if (roomType == RoomType.VOICE) "تم إنشاء الغرفة الصوتية بنجاح"
                    else "تم إنشاء الغرفة العادية بنجاح"
                )
                onRoomCreated(roomId)
            }.onFailure { err ->
                postFeedback(err.localizedMessage ?: "تعذر إنشاء الغرفة")
            }
        }
    }

    fun openRoom(room: VoiceRoom) {
        _activeRoomId.value = room.id
        val profile = currentProfileOrNull() ?: return
        viewModelScope.launch {
            repository.enterRoom(room, profile)
        }
    }

    fun leaveActiveRoom() {
        val roomId = _activeRoomId.value ?: return
        stopMicMonitoring()
        val profile = currentProfileOrNull()
        val mySeat = (activeRoomMicsState.value as? UiState.Success)?.data
            ?.firstOrNull { it.occupantId == currentUserId }
        _activeRoomId.value = null
        viewModelScope.launch {
            repository.leaveRoom(roomId, profile, mySeat?.seatIndex)
        }
    }

    suspend fun cleanupBeforeSignOut() {
        stopMicMonitoring()
        val roomId = _activeRoomId.value
        if (!roomId.isNullOrBlank()) {
            val profile = currentProfileOrNull()
            val mySeat = (activeRoomMicsState.value as? UiState.Success)?.data
                ?.firstOrNull { it.occupantId == currentUserId }
            _activeRoomId.value = null
            repository.leaveRoom(roomId, profile, mySeat?.seatIndex)
        }
    }

    fun closeActiveRoom(onClosed: () -> Unit) {
        val roomId = _activeRoomId.value ?: return
        stopMicMonitoring()
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.closeVoiceRoom(roomId)
            _isBusy.value = false
            result.onSuccess {
                _activeRoomId.value = null
                postFeedback("تم إغلاق الغرفة الصوتية")
                onClosed()
            }.onFailure { err ->
                postFeedback(err.localizedMessage ?: "تعذر إغلاق الغرفة")
            }
        }
    }

    fun claimMicSeat(room: VoiceRoom, seatIndex: Long, existingSeat: MicSeat?) {
        val profile = currentProfileOrNull() ?: return
        val currentSeats = (activeRoomMicsState.value as? UiState.Success)?.data.orEmpty()
        val myCurrentSeat = currentSeats.firstOrNull { it.occupantId == currentUserId }
        viewModelScope.launch {
            if (myCurrentSeat != null && myCurrentSeat.seatIndex != seatIndex) {
                stopMicMonitoring()
                repository.leaveMicSeat(room.id, myCurrentSeat.seatIndex)
            }
            val result = repository.claimMicSeat(room, seatIndex, profile, existingSeat)
            result.onSuccess {
                postFeedback("صعدت إلى المايك رقم $seatIndex")
            }.onFailure { err ->
                postFeedback(err.localizedMessage ?: "تعذر الصعود إلى المايك")
            }
        }
    }

    fun leaveMicSeat(roomId: String, seatIndex: Long) {
        stopMicMonitoring()
        viewModelScope.launch {
            val result = repository.leaveMicSeat(roomId, seatIndex)
            result.onSuccess {
                postFeedback("تم النزول من المايك")
            }.onFailure { err ->
                postFeedback(err.localizedMessage ?: "تعذر النزول من المايك")
            }
        }
    }

    fun setMicMuteState(roomId: String, seatIndex: Long, muted: Boolean, hasAudioPermission: Boolean) {
        viewModelScope.launch {
            val result = repository.toggleMicMute(roomId, seatIndex, muted)
            result.onSuccess {
                if (!muted && hasAudioPermission) {
                    startMicMonitoring(roomId, seatIndex)
                } else {
                    stopMicMonitoring()
                }
            }.onFailure { err ->
                postFeedback(err.localizedMessage ?: "تعذر تغيير حالة المايك")
            }
        }
    }

    fun moderatorToggleLockSeat(room: VoiceRoom, seatIndex: Long, existingSeat: MicSeat?) {
        viewModelScope.launch {
            val result = repository.moderatorToggleLockSeat(room, seatIndex, existingSeat)
            result.onSuccess {
                val msg = if (existingSeat?.locked == true) "تم فتح المايك رقم $seatIndex" else "تم قفل المايك رقم $seatIndex"
                postFeedback(msg)
            }.onFailure { err ->
                postFeedback(err.localizedMessage ?: "تعذر تعديل قفل المايك")
            }
        }
    }

    fun moderatorKickSeat(room: VoiceRoom, seatIndex: Long) {
        viewModelScope.launch {
            val result = repository.moderatorKickFromSeat(room, seatIndex)
            result.onSuccess {
                postFeedback("تم إنزال المتحدث من المايك رقم $seatIndex")
            }.onFailure { err ->
                postFeedback(err.localizedMessage ?: "تعذر إنزال المتحدث")
            }
        }
    }

    fun sendRoomChatMessage(roomId: String, content: String) {
        val profile = currentProfileOrNull() ?: return
        if (content.isBlank()) return
        viewModelScope.launch {
            val result = repository.sendRoomMessage(roomId, profile, content, "chat")
            result.onFailure { err ->
                postFeedback(err.localizedMessage ?: "تعذر إرسال الرسالة")
            }
        }
    }

    private fun startMicMonitoring(roomId: String, seatIndex: Long) {
        stopMicMonitoring()
        micMonitorJob = viewModelScope.launch {
            var lastSpeakingSynced = false
            var lastSyncTimeMs = 0L
            VoiceMicMonitor.observeVoiceLevel().collect { level ->
                _liveMicAmplitude.value = level
                val now = System.currentTimeMillis()
                val speakingNow = level > 0.12f
                if (speakingNow != lastSpeakingSynced && now - lastSyncTimeMs >= 900L) {
                    lastSpeakingSynced = speakingNow
                    lastSyncTimeMs = now
                    repository.updateMicSpeaking(roomId, seatIndex, speakingNow)
                }
            }
        }
    }

    private fun stopMicMonitoring() {
        micMonitorJob?.cancel()
        micMonitorJob = null
        _liveMicAmplitude.value = 0f
    }

    // ==================== AGENCIES ACTIONS ====================

    fun selectAgency(agencyId: String?) {
        _selectedAgencyId.value = agencyId
    }

    fun createAgency(name: String, description: String, badge: AgencyBadge) {
        val profile = currentProfileOrNull() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createAgency(name, description, badge, profile)
            _isBusy.value = false
            result.onSuccess { id ->
                _selectedAgencyId.value = id
                postFeedback("تم تأسيس وكالة «$name» بنجاح!")
            }.onFailure { err ->
                postFeedback(err.localizedMessage ?: "تعذر إنشاء الوكالة")
            }
        }
    }

    fun addAgencyMember(agency: Agency, targetUser: UserProfile) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.addAgencyMember(agency, targetUser)
            _isBusy.value = false
            result.onSuccess {
                postFeedback("تمت إضافة ${targetUser.displayName} إلى الوكالة")
            }.onFailure { err ->
                postFeedback(err.localizedMessage ?: "تعذر إضافة العضو")
            }
        }
    }

    fun removeAgencyMember(agency: Agency, targetUid: String, targetName: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.removeAgencyMember(agency, targetUid)
            _isBusy.value = false
            result.onSuccess {
                postFeedback("تم حذف $targetName من الوكالة")
            }.onFailure { err ->
                postFeedback(err.localizedMessage ?: "تعذر حذف العضو")
            }
        }
    }

    fun assignAgencyManager(agency: Agency, newManager: AgencyMember) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.assignAgencyManager(agency, newManager, agency.managerId)
            _isBusy.value = false
            result.onSuccess {
                postFeedback("تم تعيين ${newManager.displayName} مديراً للوكالة")
            }.onFailure { err ->
                postFeedback(err.localizedMessage ?: "تعذر تعيين مدير الوكالة")
            }
        }
    }

    // ==================== GIFTS ACTIONS ====================

    fun sendGift(recipient: UserProfile, gift: GiftItem, roomId: String = "") {
        val sender = currentProfileOrNull() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.sendGift(sender, recipient, gift, roomId)
            _isBusy.value = false
            result.onSuccess {
                postFeedback("تم إرسال هدية «${gift.arabicName}» إلى ${recipient.displayName} بنجاح!")
            }.onFailure { err ->
                postFeedback(err.localizedMessage ?: "تعذر إرسال الهدية")
            }
        }
    }

    // ==================== ADMIN DASHBOARD ACTIONS ====================

    fun adminGrantCoins(targetUser: UserProfile, deltaCoins: Long = 500L) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.adminGrantCoins(targetUser, deltaCoins)
            _isBusy.value = false
            result.onSuccess {
                postFeedback("تمت إضافة $deltaCoins عملة إلى ${targetUser.displayName}")
            }.onFailure { err ->
                postFeedback(err.localizedMessage ?: "تعذر تعديل الرصيد")
            }
        }
    }

    fun adminPromoteUser(targetUser: UserProfile) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.adminPromoteUserLevel(targetUser)
            _isBusy.value = false
            result.onSuccess {
                postFeedback("تمت ترقية ${targetUser.displayName} إلى المستوى ${targetUser.level + 1}")
            }.onFailure { err ->
                postFeedback(err.localizedMessage ?: "تعذر ترقية العضو")
            }
        }
    }

    fun adminCloseRoom(room: VoiceRoom) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.closeVoiceRoom(room.id)
            _isBusy.value = false
            result.onSuccess {
                if (_activeRoomId.value == room.id) _activeRoomId.value = null
                postFeedback("تم إغلاق غرفة «${room.title}»")
            }.onFailure { err ->
                postFeedback(err.localizedMessage ?: "تعذر إغلاق الغرفة")
            }
        }
    }

    fun adminDeleteRoom(room: VoiceRoom) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.adminDeleteRoom(room.id)
            _isBusy.value = false
            result.onSuccess {
                if (_activeRoomId.value == room.id) _activeRoomId.value = null
                postFeedback("تم حذف غرفة «${room.title}»")
            }.onFailure { err ->
                postFeedback(err.localizedMessage ?: "تعذر حذف الغرفة")
            }
        }
    }

    fun adminDeleteAgency(agency: Agency) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.adminDeleteAgency(agency.id)
            _isBusy.value = false
            result.onSuccess {
                if (_selectedAgencyId.value == agency.id) _selectedAgencyId.value = null
                postFeedback("تم حذف وكالة «${agency.name}»")
            }.onFailure { err ->
                postFeedback(err.localizedMessage ?: "تعذر حذف الوكالة")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopMicMonitoring()
    }

    private companion object {
        const val TAG = "MyCatViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
