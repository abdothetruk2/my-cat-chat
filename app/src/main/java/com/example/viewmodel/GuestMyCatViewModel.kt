package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.VoiceMicMonitor
import com.example.data.Agency
import com.example.data.AgencyBadge
import com.example.data.AgencyMember
import com.example.data.AvatarPreset
import com.example.data.GiftItem
import com.example.data.GiftTransaction
import com.example.data.MicSeat
import com.example.data.RoomCategory
import com.example.data.RoomMessage
import com.example.data.RoomParticipant
import com.example.data.RoomType
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VoiceRoom
import com.google.firebase.Timestamp
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Strictly local in-memory ViewModel for Guest sessions (username-only).
 * Never accesses Firebase Firestore or Firebase Auth; all cloud features
 * remain gated behind Google Sign-In.
 */
class GuestMyCatViewModel(
    initialUsername: String,
) : ViewModel() {

    val guestUserId: String = "guest_${initialUsername.trim().hashCode().toUInt()}"

    private val _userProfile = MutableStateFlow(
        UserProfile(
            id = guestUserId,
            userId = guestUserId,
            displayName = initialUsername.trim().take(40),
            bio = "ضيف في تطبيق MyCat (الوضع المحلي)",
            avatarPreset = AvatarPreset.ROYAL_CAT.key,
            avatarUrl = "",
            level = 1L,
            xp = 0L,
            coinBalance = 1000L,
            receivedGiftsCount = 0L,
            sentGiftsCount = 0L,
            directoryVisible = false,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now(),
        )
    )
    val userProfile: StateFlow<UserProfile> = _userProfile.asStateFlow()

    private val _liveRooms = MutableStateFlow<UiState<List<VoiceRoom>>>(UiState.Success(emptyList()))
    val liveRoomsState: StateFlow<UiState<List<VoiceRoom>>> = _liveRooms.asStateFlow()

    private val _agencies = MutableStateFlow<UiState<List<Agency>>>(UiState.Success(emptyList()))
    val agenciesState: StateFlow<UiState<List<Agency>>> = _agencies.asStateFlow()

    private val _giftHistory = MutableStateFlow<UiState<List<GiftTransaction>>>(UiState.Success(emptyList()))
    val giftHistoryState: StateFlow<UiState<List<GiftTransaction>>> = _giftHistory.asStateFlow()

    private val _activeRoomId = MutableStateFlow<String?>(null)
    val activeRoomId: StateFlow<String?> = _activeRoomId.asStateFlow()

    private val _activeRoom = MutableStateFlow<VoiceRoom?>(null)
    val activeRoom: StateFlow<VoiceRoom?> = _activeRoom.asStateFlow()

    private val roomMicsByRoom = mutableMapOf<String, List<MicSeat>>()
    private val roomParticipantsByRoom = mutableMapOf<String, List<RoomParticipant>>()
    private val roomMessagesByRoom = mutableMapOf<String, List<RoomMessage>>()
    private val agencyMembersByAgency = mutableMapOf<String, List<AgencyMember>>()

    private val _activeRoomMics = MutableStateFlow<List<MicSeat>>(emptyList())
    val activeRoomMics: StateFlow<List<MicSeat>> = _activeRoomMics.asStateFlow()

    private val _activeRoomParticipants = MutableStateFlow<List<RoomParticipant>>(emptyList())
    val activeRoomParticipants: StateFlow<List<RoomParticipant>> = _activeRoomParticipants.asStateFlow()

    private val _activeRoomMessages = MutableStateFlow<List<RoomMessage>>(emptyList())
    val activeRoomMessages: StateFlow<List<RoomMessage>> = _activeRoomMessages.asStateFlow()

    private val _selectedAgencyId = MutableStateFlow<String?>(null)
    val selectedAgencyId: StateFlow<String?> = _selectedAgencyId.asStateFlow()

    private val _selectedAgencyMembers = MutableStateFlow<UiState<List<AgencyMember>>>(UiState.Success(emptyList()))
    val selectedAgencyMembersState: StateFlow<UiState<List<AgencyMember>>> = _selectedAgencyMembers.asStateFlow()

    private val _liveMicAmplitude = MutableStateFlow(0f)
    val liveMicAmplitude: StateFlow<Float> = _liveMicAmplitude.asStateFlow()
    private var micMonitorJob: Job? = null

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    private fun postFeedback(msg: String) {
        _feedbackMessage.value = msg
    }

    // ==================== PROFILE ====================

    fun updateProfile(
        displayName: String,
        bio: String,
        avatarPreset: String,
        avatarUrl: String?,
    ) {
        val cleanName = displayName.trim().take(40)
        if (cleanName.length < 2) {
            postFeedback("اسم المستخدم يجب أن يكون حرفين على الأقل")
            return
        }
        _userProfile.update { current ->
            current.copy(
                displayName = cleanName,
                bio = bio.trim().take(180),
                avatarPreset = avatarPreset.ifBlank { AvatarPreset.ROYAL_CAT.key },
                avatarUrl = avatarUrl ?: current.avatarUrl,
                updatedAt = Timestamp.now(),
            )
        }
        postFeedback("تم تحديث الملف الشخصي (الوضع المحلي)")
    }

    fun claimDailyBonus() {
        _userProfile.update { it.copy(coinBalance = it.coinBalance + 500L, updatedAt = Timestamp.now()) }
        postFeedback("تمت إضافة 500 عملة ذهبية إلى رصيدك المحلي!")
    }

    // ==================== VOICE ROOMS & MICS ====================

    fun createRoom(title: String, roomType: RoomType, category: RoomCategory, micCapacity: Long) {
        val cleanTitle = title.trim().take(60)
        if (cleanTitle.length < 2) {
            postFeedback("عنوان الغرفة يجب أن يكون حرفين على الأقل")
            return
        }
        val profile = _userProfile.value
        val roomId = "local_room_${UUID.randomUUID().toString().take(8)}"
        val now = Timestamp.now()
        val resolvedCapacity = if (roomType == RoomType.NORMAL) 0L else micCapacity
        val room = VoiceRoom(
            id = roomId,
            hostId = profile.userId,
            hostName = profile.displayName,
            title = cleanTitle,
            roomType = roomType.key,
            category = category.key,
            micCapacity = resolvedCapacity,
            status = "live",
            participantCount = 1L,
            occupiedMicsCount = if (roomType == RoomType.VOICE) 1L else 0L,
            createdAt = now,
            updatedAt = now,
        )
        val initialSeats = if (roomType == RoomType.VOICE) {
            listOf(
                MicSeat(
                    id = "seat_1",
                    roomId = roomId,
                    hostId = profile.userId,
                    seatIndex = 1L,
                    occupantId = profile.userId,
                    occupantName = profile.displayName,
                    occupantAvatar = profile.avatarPreset,
                    muted = true,
                    locked = false,
                    speaking = false,
                    updatedAt = now,
                )
            )
        } else {
            emptyList()
        }
        val hostParticipant = RoomParticipant(
            id = profile.userId,
            roomId = roomId,
            userId = profile.userId,
            displayName = profile.displayName,
            avatarPreset = profile.avatarPreset,
            level = profile.level,
            role = "host",
            joinedAt = now,
        )
        val welcomeText = if (roomType == RoomType.VOICE) {
            "تم افتتاح الغرفة الصوتية المحلية بسعة $resolvedCapacity مايك. سجّل بحساب Google للانضمام للغرف السحابية."
        } else {
            "تم افتتاح الغرفة العادية المحلية للدردشة. سجّل بحساب Google للانضمام للغرف السحابية."
        }
        val welcomeMsg = RoomMessage(
            id = "msg_${UUID.randomUUID().toString().take(8)}",
            roomId = roomId,
            senderId = profile.userId,
            senderName = profile.displayName,
            content = welcomeText,
            messageType = "system",
            createdAt = now,
        )

        roomMicsByRoom[roomId] = initialSeats
        roomParticipantsByRoom[roomId] = listOf(hostParticipant)
        roomMessagesByRoom[roomId] = listOf(welcomeMsg)

        val currentList = (_liveRooms.value as? UiState.Success)?.data.orEmpty()
        _liveRooms.value = UiState.Success(listOf(room) + currentList)
        openRoom(room)
        postFeedback(if (roomType == RoomType.VOICE) "تم إنشاء الغرفة الصوتية بنجاح" else "تم إنشاء الغرفة العادية بنجاح")
    }

    fun openRoom(room: VoiceRoom) {
        _activeRoomId.value = room.id
        _activeRoom.value = room
        _activeRoomMics.value = roomMicsByRoom[room.id].orEmpty()
        _activeRoomParticipants.value = roomParticipantsByRoom[room.id].orEmpty()
        _activeRoomMessages.value = roomMessagesByRoom[room.id].orEmpty()
    }

    fun leaveActiveRoom() {
        stopMicMonitoring()
        _activeRoomId.value = null
        _activeRoom.value = null
    }

    fun closeActiveRoom() {
        val roomId = _activeRoomId.value ?: return
        stopMicMonitoring()
        val remaining = (_liveRooms.value as? UiState.Success)?.data.orEmpty().filterNot { it.id == roomId }
        _liveRooms.value = UiState.Success(remaining)
        roomMicsByRoom.remove(roomId)
        roomParticipantsByRoom.remove(roomId)
        roomMessagesByRoom.remove(roomId)
        _activeRoomId.value = null
        _activeRoom.value = null
        postFeedback("تم إغلاق الغرفة الصوتية")
    }

    fun claimMicSeat(room: VoiceRoom, seatIndex: Long) {
        val profile = _userProfile.value
        val existing = roomMicsByRoom[room.id].orEmpty().toMutableList()
        val target = existing.firstOrNull { it.seatIndex == seatIndex }
        if (target?.locked == true) {
            postFeedback("هذا المايك مقفل")
            return
        }
        // Step down from previous seat if seated elsewhere
        stopMicMonitoring()
        for (i in existing.indices) {
            if (existing[i].occupantId == profile.userId && existing[i].seatIndex != seatIndex) {
                existing[i] = existing[i].copy(
                    occupantId = "",
                    occupantName = "",
                    occupantAvatar = "",
                    muted = true,
                    speaking = false,
                )
            }
        }
        val updatedSeat = (target ?: MicSeat(
            id = "seat_$seatIndex",
            roomId = room.id,
            hostId = room.hostId,
            seatIndex = seatIndex,
        )).copy(
            occupantId = profile.userId,
            occupantName = profile.displayName,
            occupantAvatar = profile.avatarPreset,
            muted = true,
            speaking = false,
            updatedAt = Timestamp.now(),
        )
        val idx = existing.indexOfFirst { it.seatIndex == seatIndex }
        if (idx >= 0) existing[idx] = updatedSeat else existing.add(updatedSeat)
        persistMics(room.id, existing)
        postFeedback("صعدت إلى المايك رقم $seatIndex")
    }

    fun leaveMicSeat(roomId: String, seatIndex: Long) {
        stopMicMonitoring()
        val updated = roomMicsByRoom[roomId].orEmpty().map { seat ->
            if (seat.seatIndex == seatIndex) {
                seat.copy(occupantId = "", occupantName = "", occupantAvatar = "", muted = true, speaking = false)
            } else seat
        }
        persistMics(roomId, updated)
        postFeedback("تم النزول من المايك")
    }

    fun setMicMuteState(roomId: String, seatIndex: Long, muted: Boolean, hasAudioPermission: Boolean) {
        val updated = roomMicsByRoom[roomId].orEmpty().map { seat ->
            if (seat.seatIndex == seatIndex) seat.copy(muted = muted, speaking = false) else seat
        }
        persistMics(roomId, updated)
        if (!muted && hasAudioPermission) {
            startMicMonitoring(roomId, seatIndex)
        } else {
            stopMicMonitoring()
        }
    }

    fun moderatorToggleLockSeat(room: VoiceRoom, seatIndex: Long) {
        val list = roomMicsByRoom[room.id].orEmpty().toMutableList()
        val idx = list.indexOfFirst { it.seatIndex == seatIndex }
        if (idx >= 0) {
            val nextLocked = !list[idx].locked
            list[idx] = list[idx].copy(
                locked = nextLocked,
                occupantId = if (nextLocked) "" else list[idx].occupantId,
                occupantName = if (nextLocked) "" else list[idx].occupantName,
                occupantAvatar = if (nextLocked) "" else list[idx].occupantAvatar,
                muted = true,
                speaking = false,
            )
            postFeedback(if (nextLocked) "تم قفل المايك رقم $seatIndex" else "تم فتح المايك رقم $seatIndex")
        } else {
            list.add(
                MicSeat(
                    id = "seat_$seatIndex",
                    roomId = room.id,
                    hostId = room.hostId,
                    seatIndex = seatIndex,
                    locked = true,
                    muted = true,
                )
            )
            postFeedback("تم قفل المايك رقم $seatIndex")
        }
        persistMics(room.id, list)
    }

    fun moderatorKickSeat(roomId: String, seatIndex: Long) {
        leaveMicSeat(roomId, seatIndex)
    }

    fun sendRoomChatMessage(roomId: String, content: String) {
        val clean = content.trim().take(240)
        if (clean.isEmpty()) return
        val profile = _userProfile.value
        val msg = RoomMessage(
            id = "msg_${UUID.randomUUID().toString().take(8)}",
            roomId = roomId,
            senderId = profile.userId,
            senderName = profile.displayName,
            content = clean,
            messageType = "chat",
            createdAt = Timestamp.now(),
        )
        val updated = roomMessagesByRoom[roomId].orEmpty() + msg
        roomMessagesByRoom[roomId] = updated
        if (_activeRoomId.value == roomId) {
            _activeRoomMessages.value = updated
        }
    }

    private fun persistMics(roomId: String, seats: List<MicSeat>) {
        val sorted = seats.sortedBy { it.seatIndex }
        roomMicsByRoom[roomId] = sorted
        if (_activeRoomId.value == roomId) {
            _activeRoomMics.value = sorted
        }
        val occupied = sorted.count { it.occupantId.isNotBlank() }.toLong()
        val updatedRooms = (_liveRooms.value as? UiState.Success)?.data.orEmpty().map { r ->
            if (r.id == roomId) r.copy(occupiedMicsCount = occupied) else r
        }
        _liveRooms.value = UiState.Success(updatedRooms)
        if (_activeRoom.value?.id == roomId) {
            _activeRoom.value = updatedRooms.firstOrNull { it.id == roomId }
        }
    }

    private fun startMicMonitoring(roomId: String, seatIndex: Long) {
        stopMicMonitoring()
        micMonitorJob = viewModelScope.launch {
            VoiceMicMonitor.observeVoiceLevel().collect { level ->
                _liveMicAmplitude.value = level
            }
        }
    }

    private fun stopMicMonitoring() {
        micMonitorJob?.cancel()
        micMonitorJob = null
        _liveMicAmplitude.value = 0f
    }

    // ==================== AGENCIES ====================

    fun selectAgency(agencyId: String?) {
        _selectedAgencyId.value = agencyId
        _selectedAgencyMembers.value = UiState.Success(
            if (agencyId == null) emptyList() else agencyMembersByAgency[agencyId].orEmpty()
        )
    }

    fun createAgency(name: String, description: String, badge: AgencyBadge) {
        val cleanName = name.trim().take(60)
        if (cleanName.length < 2) {
            postFeedback("اسم الوكالة يجب أن يكون حرفين على الأقل")
            return
        }
        val profile = _userProfile.value
        val agencyId = "local_agency_${UUID.randomUUID().toString().take(8)}"
        val now = Timestamp.now()
        val agency = Agency(
            id = agencyId,
            name = cleanName,
            description = description.trim().take(220),
            ownerId = profile.userId,
            managerId = profile.userId,
            managerName = profile.displayName,
            badgeIcon = badge.key,
            memberCount = 1L,
            active = true,
            createdAt = now,
            updatedAt = now,
        )
        val ownerMember = AgencyMember(
            id = profile.userId,
            agencyId = agencyId,
            ownerId = profile.userId,
            managerId = profile.userId,
            userId = profile.userId,
            displayName = profile.displayName,
            avatarPreset = profile.avatarPreset,
            role = "owner",
            joinedAt = now,
        )
        agencyMembersByAgency[agencyId] = listOf(ownerMember)
        val current = (_agencies.value as? UiState.Success)?.data.orEmpty()
        _agencies.value = UiState.Success(listOf(agency) + current)
        selectAgency(agencyId)
        postFeedback("تم إنشاء وكالة «$cleanName» في الوضع المحلي")
    }

    fun notifyCloudRequiredForSocialAction(actionLabel: String) {
        postFeedback("$actionLabel يتطلب تسجيل الدخول بحساب Google للتواصل مع الأعضاء الآخرين")
    }

    // ==================== LOCAL ADMIN DASHBOARD ACTIONS ====================

    fun adminGrantCoins(deltaCoins: Long = 500L) {
        _userProfile.update { it.copy(coinBalance = it.coinBalance + deltaCoins, updatedAt = Timestamp.now()) }
        postFeedback("تمت إضافة $deltaCoins عملة (الوضع المحلي)")
    }

    fun adminPromoteSelf() {
        _userProfile.update { current ->
            val nextLevel = (current.level + 1L).coerceAtMost(100L)
            current.copy(level = nextLevel, xp = maxOf(current.xp, (nextLevel - 1L) * 250L), updatedAt = Timestamp.now())
        }
        postFeedback("تمت ترقية المستوى بنجاح (الوضع المحلي)")
    }

    fun adminDeleteRoom(room: VoiceRoom) {
        val remaining = (_liveRooms.value as? UiState.Success)?.data.orEmpty().filterNot { it.id == room.id }
        _liveRooms.value = UiState.Success(remaining)
        roomMicsByRoom.remove(room.id)
        roomParticipantsByRoom.remove(room.id)
        roomMessagesByRoom.remove(room.id)
        if (_activeRoomId.value == room.id) {
            stopMicMonitoring()
            _activeRoomId.value = null
            _activeRoom.value = null
        }
        postFeedback("تم حذف غرفة «${room.title}»")
    }

    fun adminDeleteAgency(agency: Agency) {
        val remaining = (_agencies.value as? UiState.Success)?.data.orEmpty().filterNot { it.id == agency.id }
        _agencies.value = UiState.Success(remaining)
        agencyMembersByAgency.remove(agency.id)
        if (_selectedAgencyId.value == agency.id) {
            _selectedAgencyId.value = null
        }
        postFeedback("تم حذف وكالة «${agency.name}»")
    }

    override fun onCleared() {
        super.onCleared()
        stopMicMonitoring()
    }
}
