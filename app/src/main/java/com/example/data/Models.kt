package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val bio: String = "",
    val avatarPreset: String = "royal_cat",
    val avatarUrl: String = "",
    val level: Long = 1L,
    val xp: Long = 0L,
    val coinBalance: Long = 1000L,
    val receivedGiftsCount: Long = 0L,
    val sentGiftsCount: Long = 0L,
    val directoryVisible: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class VoiceRoom(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val title: String = "",
    val roomType: String = "voice",
    val category: String = "majlis",
    val micCapacity: Long = 10L,
    val status: String = "live",
    val participantCount: Long = 1L,
    val occupiedMicsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MicSeat(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val hostId: String = "",
    val seatIndex: Long = 1L,
    val occupantId: String = "",
    val occupantName: String = "",
    val occupantAvatar: String = "",
    val muted: Boolean = true,
    val locked: Boolean = false,
    val speaking: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RoomParticipant(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val avatarPreset: String = "royal_cat",
    val level: Long = 1L,
    val role: String = "listener",
    @ServerTimestamp val joinedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RoomMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val content: String = "",
    val messageType: String = "chat",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Agency(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val ownerId: String = "",
    val managerId: String = "",
    val managerName: String = "",
    val badgeIcon: String = "crown",
    val memberCount: Long = 1L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AgencyMember(
    @DocumentId val id: String = "",
    val agencyId: String = "",
    val ownerId: String = "",
    val managerId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val avatarPreset: String = "royal_cat",
    val role: String = "member",
    @ServerTimestamp val joinedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class GiftTransaction(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val recipientId: String = "",
    val recipientName: String = "",
    val participants: List<String> = emptyList(),
    val giftCode: String = "rose",
    val giftName: String = "",
    val cost: Long = 0L,
    val roomId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

enum class RoomType(val key: String, val arabicLabel: String) {
    VOICE("voice", "غرفة صوتية"),
    NORMAL("normal", "غرفة عادية");

    companion object {
        fun fromKey(raw: String): RoomType =
            entries.firstOrNull { it.key == raw } ?: VOICE
    }
}

enum class RoomCategory(val key: String, val arabicLabel: String) {
    MAJLIS("majlis", "مجلس عام"),
    CHAT("chat", "سوالف ودردشة"),
    MUSIC("music", "طرب وموسيقى"),
    POETRY("poetry", "شعر وأدب"),
    GAMING("gaming", "تحديات وألعاب");

    companion object {
        fun fromKey(raw: String): RoomCategory =
            entries.firstOrNull { it.key == raw } ?: MAJLIS
    }
}

enum class AvatarPreset(val key: String, val arabicLabel: String) {
    ROYAL_CAT("royal_cat", "قط ملكي"),
    GOLD_CROWN("gold_crown", "تاج ذهبي"),
    AMETHYST_STAR("amethyst_star", "نجمة بنفسجية"),
    ORCHID_MOON("orchid_moon", "قمر السهر"),
    EMERALD_GEM("emerald_gem", "زمردة فاخرة"),
    ROSE_VELVET("rose_velvet", "وردة مخملية");

    companion object {
        fun fromKey(raw: String): AvatarPreset =
            entries.firstOrNull { it.key == raw } ?: ROYAL_CAT
    }
}

enum class AgencyBadge(val key: String, val arabicLabel: String) {
    CROWN("crown", "تاج الملوك"),
    SHIELD("shield", "درع الفرسان"),
    STAR("star", "نجمة النخبة"),
    DIAMOND("diamond", "ماسة القمة");

    companion object {
        fun fromKey(raw: String): AgencyBadge =
            entries.firstOrNull { it.key == raw } ?: CROWN
    }
}

data class GiftItem(
    val code: String,
    val arabicName: String,
    val cost: Long,
    val xpReward: Long,
    val tierLabel: String,
)

object GiftCatalog {
    val items: List<GiftItem> = listOf(
        GiftItem("rose", "وردة ذهبية", 10L, 15L, "كلاسيكية"),
        GiftItem("coffee", "دلة قهوة عربية", 25L, 35L, "ضيافة"),
        GiftItem("perfume", "عطر عود ملكي", 50L, 70L, "فاخرة"),
        GiftItem("crown", "تاج MyCat", 120L, 160L, "ملكية"),
        GiftItem("falcon", "صقر الصحراء", 250L, 320L, "نادرة"),
        GiftItem("lion", "أسد المجالس", 500L, 650L, "أسطورية"),
        GiftItem("palace", "قصر البنفسج", 1000L, 1300L, "ملكية خاصة"),
        GiftItem("galaxy", "مجرة الذهب", 2500L, 3000L, "إمبراطورية"),
    )

    fun findByCode(code: String): GiftItem =
        items.firstOrNull { it.code == code } ?: items.first()
}

fun calculateLevelFromXp(xp: Long): Long {
    val computed = (xp / 250L) + 1L
    return computed.coerceIn(1L, 100L)
}
