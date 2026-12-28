package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MyCatRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val BOOTSTRAPPED_ADMIN_EMAIL = "ahmed.khaterai95@gmail.com"
    }

    fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("يجب تسجيل الدخول أولاً لإتمام العملية")
        }
        return uid
    }

    private fun <T> Flow<T>.logFirestoreErrors(
        expectedUid: String,
        operationType: OperationType,
        path: String,
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    // ==================== USERS ====================

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observeDirectoryUsers(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val path = "users"
        emitAll(
            db.collection("users")
                .whereEqualTo("directoryVisible", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.level }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun createUserProfile(
        displayName: String,
        bio: String,
        avatarPreset: String,
        avatarUrl: String? = null,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val path = "users/$uid"
        return try {
            val cleanName = displayName.trim().take(40)
            require(cleanName.length >= 2) { "اسم المستخدم يجب أن يكون حرفين على الأقل" }
            val cleanBio = bio.trim().take(180)
            val cleanPreset = avatarPreset.trim().ifBlank { AvatarPreset.ROYAL_CAT.key }.take(40)

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "displayName" to cleanName,
                "bio" to cleanBio,
                "avatarPreset" to cleanPreset,
                "level" to 1L,
                "xp" to 0L,
                "coinBalance" to 1000L,
                "receivedGiftsCount" to 0L,
                "sentGiftsCount" to 0L,
                "directoryVisible" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (!avatarUrl.isNullOrBlank()) {
                payload["avatarUrl"] = avatarUrl.trim().take(500)
            }
            db.collection("users").document(uid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        displayName: String,
        bio: String,
        avatarPreset: String,
        avatarUrl: String? = null,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val path = "users/$uid"
        return try {
            val cleanName = displayName.trim().take(40)
            require(cleanName.length >= 2) { "اسم المستخدم يجب أن يكون حرفين على الأقل" }
            val updates = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "bio" to bio.trim().take(180),
                "avatarPreset" to avatarPreset.trim().ifBlank { AvatarPreset.ROYAL_CAT.key }.take(40),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (avatarUrl != null) {
                updates["avatarUrl"] = avatarUrl.trim().take(500)
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimDailyCoins(currentProfile: UserProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val path = "users/$uid"
        return try {
            val newBalance = (currentProfile.coinBalance + 500L).coerceAtMost(100_000_000L)
            db.collection("users").document(uid).update(
                mapOf(
                    "coinBalance" to newBalance,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ==================== VOICE ROOMS & MICS ====================

    fun observeLiveRooms(): Flow<List<VoiceRoom>> = flow {
        val uid = requireUserId()
        val path = "voice_rooms"
        emitAll(
            db.collection("voice_rooms")
                .whereEqualTo("status", "live")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(VoiceRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeRoom(roomId: String): Flow<VoiceRoom?> = flow {
        val uid = requireUserId()
        val path = "voice_rooms/$roomId"
        emitAll(
            db.collection("voice_rooms").document(roomId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(VoiceRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observeMicSeats(roomId: String): Flow<List<MicSeat>> = flow {
        val uid = requireUserId()
        val path = "voice_rooms/$roomId/mics"
        emitAll(
            db.collection("voice_rooms").document(roomId)
                .collection("mics")
                .whereEqualTo("roomId", roomId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(MicSeat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.seatIndex }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeParticipants(roomId: String): Flow<List<RoomParticipant>> = flow {
        val uid = requireUserId()
        val path = "voice_rooms/$roomId/participants"
        emitAll(
            db.collection("voice_rooms").document(roomId)
                .collection("participants")
                .whereEqualTo("roomId", roomId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RoomParticipant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.joinedAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeRoomMessages(roomId: String): Flow<List<RoomMessage>> = flow {
        val uid = requireUserId()
        val path = "voice_rooms/$roomId/messages"
        emitAll(
            db.collection("voice_rooms").document(roomId)
                .collection("messages")
                .whereEqualTo("roomId", roomId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RoomMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                        .takeLast(60)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun createVoiceRoom(
        title: String,
        roomType: RoomType,
        category: RoomCategory,
        micCapacity: Long,
        hostProfile: UserProfile,
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val roomRef = db.collection("voice_rooms").document()
        val path = roomRef.path
        return try {
            val cleanTitle = title.trim().take(60)
            require(cleanTitle.length >= 2) { "عنوان الغرفة يجب أن يكون حرفين على الأقل" }
            val resolvedCapacity = if (roomType == RoomType.NORMAL) 0L else micCapacity
            if (roomType == RoomType.VOICE) {
                require(resolvedCapacity in listOf(10L, 20L, 30L)) { "سعة المايكات يجب أن تكون 10 أو 20 أو 30" }
            }

            val roomPayload = mapOf(
                "hostId" to uid,
                "hostName" to hostProfile.displayName.take(40).ifBlank { "مشرف الغرفة" },
                "title" to cleanTitle,
                "roomType" to roomType.key,
                "category" to category.key,
                "micCapacity" to resolvedCapacity,
                "status" to "live",
                "participantCount" to 1L,
                "occupiedMicsCount" to if (roomType == RoomType.VOICE) 1L else 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            roomRef.set(roomPayload).await()

            val hostParticipant = mapOf(
                "roomId" to roomRef.id,
                "userId" to uid,
                "displayName" to hostProfile.displayName.take(40),
                "avatarPreset" to hostProfile.avatarPreset.take(40),
                "level" to hostProfile.level.coerceIn(1L, 100L),
                "role" to "host",
                "joinedAt" to FieldValue.serverTimestamp(),
            )
            roomRef.collection("participants").document(uid).set(hostParticipant).await()

            if (roomType == RoomType.VOICE) {
                val seat1 = mapOf(
                    "roomId" to roomRef.id,
                    "hostId" to uid,
                    "seatIndex" to 1L,
                    "occupantId" to uid,
                    "occupantName" to hostProfile.displayName.take(40),
                    "occupantAvatar" to hostProfile.avatarPreset.take(40),
                    "muted" to true,
                    "locked" to false,
                    "speaking" to false,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                roomRef.collection("mics").document("seat_1").set(seat1).await()
            }

            val welcomeText = if (roomType == RoomType.VOICE) {
                "تم افتتاح الغرفة الصوتية بسعة $resolvedCapacity مايك، أهلاً بالجميع!"
            } else {
                "تم افتتاح الغرفة العادية للدردشة والهدايا، أهلاً بالجميع!"
            }
            val welcomeMsg = mapOf(
                "roomId" to roomRef.id,
                "senderId" to uid,
                "senderName" to hostProfile.displayName.take(40),
                "content" to welcomeText,
                "messageType" to "system",
                "createdAt" to FieldValue.serverTimestamp(),
            )
            roomRef.collection("messages").document().set(welcomeMsg).await()

            Result.success(roomRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun enterRoom(room: VoiceRoom, profile: UserProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val path = "voice_rooms/${room.id}/participants/$uid"
        return try {
            val partRef = db.collection("voice_rooms").document(room.id)
                .collection("participants").document(uid)
            val existing = partRef.get().await()
            val role = if (room.hostId == uid) "host" else "listener"
            if (!existing.exists()) {
                partRef.set(
                    mapOf(
                        "roomId" to room.id,
                        "userId" to uid,
                        "displayName" to profile.displayName.take(40),
                        "avatarPreset" to profile.avatarPreset.take(40),
                        "level" to profile.level.coerceIn(1L, 100L),
                        "role" to role,
                        "joinedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()

                val count = db.collection("voice_rooms").document(room.id)
                    .collection("participants")
                    .whereEqualTo("roomId", room.id)
                    .get().await().size().toLong().coerceIn(1L, 500L)

                db.collection("voice_rooms").document(room.id).update(
                    mapOf(
                        "participantCount" to count,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()

                sendRoomMessage(room.id, profile, "انضم ${profile.displayName} إلى الغرفة", "system")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveRoom(roomId: String, profile: UserProfile?, occupiedSeatIndex: Long?): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val path = "voice_rooms/$roomId/participants/$uid"
        return try {
            if (occupiedSeatIndex != null) {
                leaveMicSeat(roomId, occupiedSeatIndex)
            }
            val roomRef = db.collection("voice_rooms").document(roomId)
            roomRef.collection("participants").document(uid).delete().await()
            val remaining = roomRef.collection("participants")
                .whereEqualTo("roomId", roomId)
                .get().await().size().toLong().coerceIn(0L, 500L)

            val roomSnap = roomRef.get().await()
            if (roomSnap.exists() && roomSnap.getString("status") == "live") {
                roomRef.update(
                    mapOf(
                        "participantCount" to remaining,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                if (profile != null) {
                    sendRoomMessage(roomId, profile, "غادر ${profile.displayName} الغرفة", "system")
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun closeVoiceRoom(roomId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val path = "voice_rooms/$roomId"
        return try {
            db.collection("voice_rooms").document(roomId).update(
                mapOf(
                    "status" to "closed",
                    "participantCount" to 0L,
                    "occupiedMicsCount" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimMicSeat(
        room: VoiceRoom,
        seatIndex: Long,
        profile: UserProfile,
        existingSeat: MicSeat?,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val seatKey = "seat_$seatIndex"
        val path = "voice_rooms/${room.id}/mics/$seatKey"
        return try {
            require(seatIndex in 1L..room.micCapacity) { "رقم المايك خارج سعة الغرفة" }
            val seatRef = db.collection("voice_rooms").document(room.id)
                .collection("mics").document(seatKey)
            if (existingSeat == null) {
                seatRef.set(
                    mapOf(
                        "roomId" to room.id,
                        "hostId" to room.hostId,
                        "seatIndex" to seatIndex,
                        "occupantId" to uid,
                        "occupantName" to profile.displayName.take(40),
                        "occupantAvatar" to profile.avatarPreset.take(40),
                        "muted" to true,
                        "locked" to false,
                        "speaking" to false,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                require(!existingSeat.locked) { "هذا المايك مقفل من قبل مشرف الغرفة" }
                require(existingSeat.occupantId.isBlank()) { "هذا المايك مشغول حالياً" }
                seatRef.update(
                    mapOf(
                        "occupantId" to uid,
                        "occupantName" to profile.displayName.take(40),
                        "occupantAvatar" to profile.avatarPreset.take(40),
                        "muted" to true,
                        "speaking" to false,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            syncOccupiedMicsCount(room.id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveMicSeat(roomId: String, seatIndex: Long): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val seatKey = "seat_$seatIndex"
        val path = "voice_rooms/$roomId/mics/$seatKey"
        return try {
            db.collection("voice_rooms").document(roomId)
                .collection("mics").document(seatKey)
                .update(
                    mapOf(
                        "occupantId" to "",
                        "occupantName" to "",
                        "occupantAvatar" to "",
                        "muted" to true,
                        "speaking" to false,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            syncOccupiedMicsCount(roomId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleMicMute(roomId: String, seatIndex: Long, muted: Boolean): Result<Unit> {
        auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val seatKey = "seat_$seatIndex"
        val path = "voice_rooms/$roomId/mics/$seatKey"
        return try {
            db.collection("voice_rooms").document(roomId)
                .collection("mics").document(seatKey)
                .update(
                    mapOf(
                        "muted" to muted,
                        "speaking" to false,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMicSpeaking(roomId: String, seatIndex: Long, speaking: Boolean): Result<Unit> {
        auth.currentUser?.uid ?: return Result.success(Unit)
        val seatKey = "seat_$seatIndex"
        val path = "voice_rooms/$roomId/mics/$seatKey"
        return try {
            db.collection("voice_rooms").document(roomId)
                .collection("mics").document(seatKey)
                .update(
                    mapOf(
                        "speaking" to speaking,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun moderatorToggleLockSeat(
        room: VoiceRoom,
        seatIndex: Long,
        existingSeat: MicSeat?,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val seatKey = "seat_$seatIndex"
        val path = "voice_rooms/${room.id}/mics/$seatKey"
        return try {
            check(room.hostId == uid) { "فقط مشرف الغرفة يمكنه قفل أو فتح المايك" }
            val seatRef = db.collection("voice_rooms").document(room.id)
                .collection("mics").document(seatKey)
            if (existingSeat == null) {
                seatRef.set(
                    mapOf(
                        "roomId" to room.id,
                        "hostId" to room.hostId,
                        "seatIndex" to seatIndex,
                        "occupantId" to "",
                        "occupantName" to "",
                        "occupantAvatar" to "",
                        "muted" to true,
                        "locked" to true,
                        "speaking" to false,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                val nextLocked = !existingSeat.locked
                seatRef.update(
                    mapOf(
                        "locked" to nextLocked,
                        "occupantId" to if (nextLocked) "" else existingSeat.occupantId,
                        "occupantName" to if (nextLocked) "" else existingSeat.occupantName,
                        "occupantAvatar" to if (nextLocked) "" else existingSeat.occupantAvatar,
                        "muted" to true,
                        "speaking" to false,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            syncOccupiedMicsCount(room.id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun moderatorKickFromSeat(room: VoiceRoom, seatIndex: Long): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val seatKey = "seat_$seatIndex"
        val path = "voice_rooms/${room.id}/mics/$seatKey"
        return try {
            check(room.hostId == uid) { "فقط مشرف الغرفة يمكنه إنزال المتحدث" }
            db.collection("voice_rooms").document(room.id)
                .collection("mics").document(seatKey)
                .update(
                    mapOf(
                        "occupantId" to "",
                        "occupantName" to "",
                        "occupantAvatar" to "",
                        "muted" to true,
                        "speaking" to false,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            syncOccupiedMicsCount(room.id)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendRoomMessage(
        roomId: String,
        profile: UserProfile,
        content: String,
        messageType: String = "chat",
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val path = "voice_rooms/$roomId/messages"
        return try {
            val clean = content.trim().take(240)
            require(clean.isNotEmpty()) { "الرسالة فارغة" }
            db.collection("voice_rooms").document(roomId)
                .collection("messages")
                .document()
                .set(
                    mapOf(
                        "roomId" to roomId,
                        "senderId" to uid,
                        "senderName" to profile.displayName.take(40),
                        "content" to clean,
                        "messageType" to messageType,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private suspend fun syncOccupiedMicsCount(roomId: String) {
        try {
            val roomRef = db.collection("voice_rooms").document(roomId)
            val occupied = roomRef.collection("mics")
                .whereEqualTo("roomId", roomId)
                .get().await()
                .toObjects(MicSeat::class.java)
                .count { it.occupantId.isNotBlank() }
                .toLong()
                .coerceIn(0L, 30L)
            roomRef.update(
                mapOf(
                    "occupiedMicsCount" to occupied,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "voice_rooms/$roomId")
        }
    }

    // ==================== AGENCIES ====================

    fun observeActiveAgencies(): Flow<List<Agency>> = flow {
        val uid = requireUserId()
        val path = "agencies"
        emitAll(
            db.collection("agencies")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Agency::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAgencyMembers(agencyId: String): Flow<List<AgencyMember>> = flow {
        val uid = requireUserId()
        val path = "agencies/$agencyId/members"
        emitAll(
            db.collection("agencies").document(agencyId)
                .collection("members")
                .whereEqualTo("agencyId", agencyId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(AgencyMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { member ->
                            when (member.role) {
                                "owner" -> 0
                                "manager" -> 1
                                else -> 2
                            }
                        }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun createAgency(
        name: String,
        description: String,
        badge: AgencyBadge,
        ownerProfile: UserProfile,
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val agencyRef = db.collection("agencies").document()
        val path = agencyRef.path
        return try {
            val cleanName = name.trim().take(60)
            require(cleanName.length >= 2) { "اسم الوكالة يجب أن يكون حرفين على الأقل" }
            agencyRef.set(
                mapOf(
                    "name" to cleanName,
                    "description" to description.trim().take(220),
                    "ownerId" to uid,
                    "managerId" to uid,
                    "managerName" to ownerProfile.displayName.take(40),
                    "badgeIcon" to badge.key,
                    "memberCount" to 1L,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            agencyRef.collection("members").document(uid).set(
                mapOf(
                    "agencyId" to agencyRef.id,
                    "ownerId" to uid,
                    "managerId" to uid,
                    "userId" to uid,
                    "displayName" to ownerProfile.displayName.take(40),
                    "avatarPreset" to ownerProfile.avatarPreset.take(40),
                    "role" to "owner",
                    "joinedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            Result.success(agencyRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addAgencyMember(agency: Agency, targetUser: UserProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val path = "agencies/${agency.id}/members/${targetUser.userId}"
        return try {
            check(agency.ownerId == uid || agency.managerId == uid) {
                "فقط مؤسس أو مدير الوكالة يمكنه إضافة أعضاء"
            }
            val agencyRef = db.collection("agencies").document(agency.id)
            agencyRef.collection("members").document(targetUser.userId).set(
                mapOf(
                    "agencyId" to agency.id,
                    "ownerId" to agency.ownerId,
                    "managerId" to agency.managerId,
                    "userId" to targetUser.userId,
                    "displayName" to targetUser.displayName.take(40),
                    "avatarPreset" to targetUser.avatarPreset.take(40),
                    "role" to "member",
                    "joinedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            val count = agencyRef.collection("members")
                .whereEqualTo("agencyId", agency.id)
                .get().await().size().toLong().coerceIn(1L, 100L)

            agencyRef.update(
                mapOf(
                    "memberCount" to count,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeAgencyMember(agency: Agency, targetUid: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val path = "agencies/${agency.id}/members/$targetUid"
        return try {
            require(targetUid != agency.ownerId) { "لا يمكن حذف مؤسس الوكالة" }
            check(agency.ownerId == uid || agency.managerId == uid || targetUid == uid) {
                "ليس لديك صلاحية لحذف هذا العضو"
            }
            val agencyRef = db.collection("agencies").document(agency.id)
            agencyRef.collection("members").document(targetUid).delete().await()

            val count = agencyRef.collection("members")
                .whereEqualTo("agencyId", agency.id)
                .get().await().size().toLong().coerceIn(1L, 100L)

            val updates = mutableMapOf<String, Any>(
                "memberCount" to count,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            // If the removed member was the assigned manager, revert manager to owner
            if (targetUid == agency.managerId && agency.ownerId == uid) {
                val ownerDoc = agencyRef.collection("members").document(agency.ownerId).get().await()
                val ownerName = ownerDoc.getString("displayName") ?: "المؤسس"
                updates["managerId"] = agency.ownerId
                updates["managerName"] = ownerName.take(40)
            }
            agencyRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun assignAgencyManager(
        agency: Agency,
        newManager: AgencyMember,
        previousManagerId: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val path = "agencies/${agency.id}"
        return try {
            check(agency.ownerId == uid) { "فقط مؤسس الوكالة يمكنه تعيين مدير الوكالة" }
            val agencyRef = db.collection("agencies").document(agency.id)
            agencyRef.update(
                mapOf(
                    "managerId" to newManager.userId,
                    "managerName" to newManager.displayName.take(40),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            // Demote previous manager to member if not owner
            if (previousManagerId.isNotBlank() &&
                previousManagerId != agency.ownerId &&
                previousManagerId != newManager.userId
            ) {
                try {
                    agencyRef.collection("members").document(previousManagerId).update(
                        mapOf("role" to "member", "managerId" to newManager.userId)
                    ).await()
                } catch (_: Exception) {
                }
            }

            // Promote selected member (unless owner, who stays 'owner')
            val targetRole = if (newManager.userId == agency.ownerId) "owner" else "manager"
            agencyRef.collection("members").document(newManager.userId).update(
                mapOf("role" to targetRole, "managerId" to newManager.userId)
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ==================== GIFTS ====================

    fun observeGiftHistory(userId: String): Flow<List<GiftTransaction>> = flow {
        val uid = requireUserId()
        val path = "gift_transactions"
        emitAll(
            db.collection("gift_transactions")
                .whereArrayContains("participants", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(GiftTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun sendGift(
        sender: UserProfile,
        recipient: UserProfile,
        gift: GiftItem,
        roomId: String = "",
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("غير مسجل الدخول"))
        val txRef = db.collection("gift_transactions").document()
        val path = txRef.path
        return try {
            require(sender.userId == uid) { "بيانات المرسل غير متطابقة" }
            require(recipient.userId != uid) { "لا يمكنك إرسال هدية لنفسك" }
            require(sender.coinBalance >= gift.cost) { "رصيدك غير كافٍ لإرسال هذه الهدية" }

            // 1. Write immutable gift transaction record
            txRef.set(
                mapOf(
                    "senderId" to uid,
                    "senderName" to sender.displayName.take(40),
                    "recipientId" to recipient.userId,
                    "recipientName" to recipient.displayName.take(40),
                    "participants" to listOf(uid, recipient.userId),
                    "giftCode" to gift.code,
                    "giftName" to gift.arabicName.take(40),
                    "cost" to gift.cost,
                    "roomId" to roomId.take(128),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            // 2. Deduct sender coins & grant sender XP
            val newSenderXp = sender.xp + gift.xpReward
            val newSenderLevel = calculateLevelFromXp(newSenderXp)
            db.collection("users").document(uid).update(
                mapOf(
                    "coinBalance" to (sender.coinBalance - gift.cost).coerceAtLeast(0L),
                    "sentGiftsCount" to (sender.sentGiftsCount + 1L),
                    "xp" to newSenderXp,
                    "level" to newSenderLevel,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            // 3. Credit recipient received gifts count & XP
            val freshRecipientDoc = db.collection("users").document(recipient.userId).get().await()
            if (freshRecipientDoc.exists()) {
                val currentReceived = freshRecipientDoc.getLong("receivedGiftsCount") ?: recipient.receivedGiftsCount
                val currentRecipientXp = freshRecipientDoc.getLong("xp") ?: recipient.xp
                val xpGain = (gift.xpReward / 2L).coerceIn(1L, 5000L)
                val nextRecipientXp = currentRecipientXp + xpGain
                val currentLevel = freshRecipientDoc.getLong("level") ?: recipient.level
                val nextLevel = calculateLevelFromXp(nextRecipientXp).coerceIn(currentLevel, currentLevel + 5L)
                db.collection("users").document(recipient.userId).update(
                    mapOf(
                        "receivedGiftsCount" to (currentReceived + 1L),
                        "xp" to nextRecipientXp,
                        "level" to nextLevel,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            // 4. Announce gift inside the voice room if sent from a room
            if (roomId.isNotBlank()) {
                sendRoomMessage(
                    roomId = roomId,
                    profile = sender,
                    content = "أرسل ${sender.displayName} هدية «${gift.arabicName}» إلى ${recipient.displayName} (${gift.cost} عملة)",
                    messageType = "gift",
                )
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // ==================== ADMIN DASHBOARD OPERATIONS ====================

    suspend fun adminGrantCoins(targetUser: UserProfile, deltaCoins: Long): Result<Unit> {
        val path = "users/${targetUser.userId}"
        return try {
            requireUserId()
            val nextBalance = (targetUser.coinBalance + deltaCoins).coerceIn(0L, 100_000_000L)
            db.collection("users").document(targetUser.userId).update(
                mapOf(
                    "coinBalance" to nextBalance,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminPromoteUserLevel(targetUser: UserProfile): Result<Unit> {
        val path = "users/${targetUser.userId}"
        return try {
            requireUserId()
            val nextLevel = (targetUser.level + 1L).coerceIn(1L, 100L)
            val nextXp = maxOf(targetUser.xp, (nextLevel - 1L) * 250L)
            db.collection("users").document(targetUser.userId).update(
                mapOf(
                    "level" to nextLevel,
                    "xp" to nextXp,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteRoom(roomId: String): Result<Unit> {
        val path = "voice_rooms/$roomId"
        return try {
            requireUserId()
            db.collection("voice_rooms").document(roomId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteAgency(agencyId: String): Result<Unit> {
        val path = "agencies/$agencyId"
        return try {
            requireUserId()
            db.collection("agencies").document(agencyId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
