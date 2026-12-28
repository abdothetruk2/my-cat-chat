package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.GiftCatalog
import com.example.data.GiftItem
import com.example.data.MicSeat
import com.example.data.RoomCategory
import com.example.data.RoomMessage
import com.example.data.RoomParticipant
import com.example.data.RoomType
import com.example.data.UserProfile
import com.example.data.VoiceRoom
import com.example.ui.components.CoinBadge
import com.example.ui.components.GiftIconBadge
import com.example.ui.components.LevelBadge
import com.example.ui.components.RoyalAvatar
import com.example.ui.components.RoyalGradientBackground
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepPlumContainer
import com.example.ui.theme.DeepRoyalPurple
import com.example.ui.theme.ElevatedVioletCard
import com.example.ui.theme.GiftRose
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.MutedCrimson
import com.example.ui.theme.OrchidGlow
import com.example.ui.theme.VelvetMidnight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceRoomDetailScreen(
    room: VoiceRoom,
    currentUser: UserProfile,
    micSeats: List<MicSeat>,
    participants: List<RoomParticipant>,
    messages: List<RoomMessage>,
    directoryUsers: List<UserProfile>,
    liveMicAmplitude: Float,
    onLeaveRoom: () -> Unit,
    onCloseRoom: () -> Unit,
    onClaimMic: (seatIndex: Long, existingSeat: MicSeat?) -> Unit,
    onLeaveMic: (seatIndex: Long) -> Unit,
    onToggleMute: (seatIndex: Long, muted: Boolean, hasPermission: Boolean) -> Unit,
    onModeratorToggleLock: (seatIndex: Long, existingSeat: MicSeat?) -> Unit,
    onModeratorKickSeat: (seatIndex: Long) -> Unit,
    onSendMessage: (String) -> Unit,
    onSendGift: (recipient: UserProfile, gift: GiftItem) -> Unit,
) {
    BackHandler { onLeaveRoom() }

    val context = LocalContext.current
    val isHost = room.hostId == currentUser.userId
    val isVoiceRoom = RoomType.fromKey(room.roomType) == RoomType.VOICE
    val seatsByIndex = remember(micSeats) { micSeats.associateBy { it.seatIndex } }
    val mySeat = remember(micSeats, currentUser.userId) {
        micSeats.firstOrNull { it.occupantId == currentUser.userId }
    }

    var chatInput by remember { mutableStateOf("") }
    var selectedSeatDialog by remember { mutableStateOf<Pair<Long, MicSeat?>?>(null) }
    var showParticipantsSheet by remember { mutableStateOf(false) }
    var showGiftSheet by remember { mutableStateOf(false) }
    var preselectedGiftRecipientUid by remember { mutableStateOf<String?>(null) }
    var showCloseRoomConfirm by remember { mutableStateOf(false) }

    var pendingUnmuteSeat by remember { mutableStateOf<Long?>(null) }
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val seatIdx = pendingUnmuteSeat
        pendingUnmuteSeat = null
        if (seatIdx != null) {
            onToggleMute(seatIdx, false, granted)
        }
    }

    fun requestUnmuteOrToggle(seat: MicSeat) {
        if (!seat.muted) {
            onToggleMute(seat.seatIndex, true, false)
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                onToggleMute(seat.seatIndex, false, true)
            } else {
                pendingUnmuteSeat = seat.seatIndex
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    RoyalGradientBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            // Top Room Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    IconButton(
                        onClick = onLeaveRoom,
                        modifier = Modifier.testTag("room_leave_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.room_leave),
                            tint = ChampagneGold,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = room.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = ImperialGold,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isVoiceRoom) {
                                    "${room.hostName} • ${RoomCategory.fromKey(room.category).arabicLabel} • ${room.micCapacity} مايك"
                                } else {
                                    "${room.hostName} • ${RoomCategory.fromKey(room.category).arabicLabel} • غرفة عادية"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ElevatedVioletCard,
                        border = BorderStroke(1.dp, OrchidGlow.copy(alpha = 0.4f)),
                        onClick = { showParticipantsSheet = true },
                        modifier = Modifier.testTag("room_participants_button"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = null,
                                tint = ImperialGold,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "${participants.size.coerceAtLeast(1)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                            )
                        }
                    }
                    if (isHost) {
                        Spacer(Modifier.width(4.dp))
                        IconButton(
                            onClick = { showCloseRoomConfirm = true },
                            modifier = Modifier.testTag("room_close_host_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PowerSettingsNew,
                                contentDescription = "إغلاق الغرفة",
                                tint = MutedCrimson,
                            )
                        }
                    }
                }
            }

            val totalSeats = if (isVoiceRoom) room.micCapacity.toInt().coerceIn(10, 30) else 0
            val seatNumbers = remember(totalSeats) {
                if (totalSeats > 0) (1..totalSeats).map { it.toLong() } else emptyList()
            }

            if (isVoiceRoom) {
                // Mic Seats Stage Grid (10 / 20 / 30 seats)
                val columns = 5

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = DeepPlumContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1.15f)
                        .padding(horizontal = 12.dp),
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        contentPadding = PaddingValues(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(seatNumbers, key = { it }) { seatIndex ->
                            val seat = seatsByIndex[seatIndex]
                            val isMe = seat?.occupantId == currentUser.userId
                            MicSeatCell(
                                seatIndex = seatIndex,
                                seat = seat,
                                isHostSeat = seat?.occupantId == room.hostId && room.hostId.isNotBlank(),
                                localAmplitude = if (isMe && seat?.muted == false) liveMicAmplitude else 0f,
                                onClick = { selectedSeatDialog = seatIndex to seat },
                            )
                        }
                    }
                }
            } else {
                // Normal Room Lounge Card (No Mic Stage)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = DeepPlumContainer.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, OrchidGlow.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .testTag("normal_room_lounge_header"),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ElevatedVioletCard)
                                    .border(1.dp, OrchidGlow.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Forum,
                                    contentDescription = null,
                                    tint = OrchidGlow,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.room_normal_badge),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ChampagneGold,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "دردش مباشرة مع الأعضاء وأرسل الهدايا بدون الحاجة لصعود المايك",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        if (participants.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(participants, key = { it.userId }) { member ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.width(56.dp),
                                    ) {
                                        RoyalAvatar(
                                            presetKey = member.avatarPreset,
                                            size = 40.dp,
                                            isHost = member.role == "host",
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = member.displayName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Live Room Chat & Gift Announcements
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = VelvetMidnight.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, OrchidGlow.copy(alpha = 0.2f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(if (isVoiceRoom) 0.72f else 1f)
                    .padding(horizontal = 12.dp),
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (messages.isEmpty()) {
                        item {
                            Text(
                                text = if (isVoiceRoom) {
                                    "مرحباً بكم في الغرفة الصوتية! اصعد على أي مايك متاح أو أرسل رسالة في الدردشة."
                                } else {
                                    "مرحباً بكم في الغرفة العادية! ابدأ الدردشة المباشرة وأرسل الهدايا للأعضاء."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                            )
                        }
                    } else {
                        items(messages, key = { it.id }) { msg ->
                            RoomMessageRow(message = msg)
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Bottom Control Dock: Chat Input + Mic Mute/Unmute + Gift Button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                OutlinedTextField(
                    value = chatInput,
                    onValueChange = { if (it.length <= 240) chatInput = it },
                    placeholder = { Text("اكتب رسالة للغرفة...", style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ImperialGold,
                        unfocusedBorderColor = OrchidGlow.copy(alpha = 0.35f),
                        focusedContainerColor = DeepPlumContainer,
                        unfocusedContainerColor = DeepPlumContainer,
                    ),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                if (chatInput.isNotBlank()) {
                                    onSendMessage(chatInput)
                                    chatInput = ""
                                }
                            },
                            modifier = Modifier.testTag("room_send_chat_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "إرسال رسالة",
                                tint = ImperialGold,
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("room_chat_input"),
                )

                // Quick Mic Mute / Unmute or Take Mic button (Voice Rooms only)
                if (isVoiceRoom) {
                    val seat = mySeat
                    if (seat != null) {
                        Surface(
                            shape = CircleShape,
                            color = if (seat.muted) MutedCrimson.copy(alpha = 0.22f) else LiveEmerald.copy(alpha = 0.25f),
                            border = BorderStroke(
                                1.5.dp,
                                if (seat.muted) MutedCrimson else LiveEmerald,
                            ),
                            onClick = { requestUnmuteOrToggle(seat) },
                            modifier = Modifier.testTag("room_toggle_mute_button"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(50.dp),
                            ) {
                                Icon(
                                    imageVector = if (seat.muted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                    contentDescription = if (seat.muted) stringResource(R.string.room_unmute_mic) else stringResource(R.string.room_mute_mic),
                                    tint = if (seat.muted) MutedCrimson else LiveEmerald,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = ElevatedVioletCard,
                            border = BorderStroke(1.5.dp, ImperialGold),
                            onClick = {
                                val firstFree = seatNumbers.firstOrNull { idx ->
                                    val s = seatsByIndex[idx]
                                    s == null || (s.occupantId.isBlank() && !s.locked)
                                }
                                if (firstFree != null) {
                                    onClaimMic(firstFree, seatsByIndex[firstFree])
                                }
                            },
                            modifier = Modifier.testTag("room_quick_take_mic_button"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(50.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = stringResource(R.string.room_take_mic),
                                    tint = ImperialGold,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                    }
                }

                // Gift Button
                Surface(
                    shape = CircleShape,
                    color = DeepRoyalPurple,
                    border = BorderStroke(1.5.dp, ImperialGold),
                    onClick = {
                        preselectedGiftRecipientUid = null
                        showGiftSheet = true
                    },
                    modifier = Modifier.testTag("room_open_gift_sheet_button"),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(50.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = stringResource(R.string.room_send_gift),
                            tint = ChampagneGold,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }
    }

    // Seat Action Dialog
    selectedSeatDialog?.let { (seatIndex, seat) ->
        val isOccupied = seat != null && seat.occupantId.isNotBlank()
        val isOccupiedByMe = seat?.occupantId == currentUser.userId
        val isLocked = seat?.locked == true

        AlertDialog(
            onDismissRequest = { selectedSeatDialog = null },
            containerColor = DeepPlumContainer,
            title = {
                Text(
                    text = "المايك رقم $seatIndex",
                    color = ChampagneGold,
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (isOccupied) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RoyalAvatar(presetKey = seat.occupantAvatar, size = 44.dp, isHost = seat.occupantId == room.hostId)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = seat.occupantName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                )
                                Text(
                                    text = if (seat.muted) "المايك مكتوم" else "المايك مفتوح",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (seat.muted) MutedCrimson else LiveEmerald,
                                )
                            }
                        }
                    } else if (isLocked) {
                        Text(
                            text = "هذا المايك مقفل حالياً من قبل مشرف الغرفة.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            text = "هذا المايك متاح للصعود والتحدث في الغرفة.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    // Actions for User
                    if (!isOccupied && !isLocked) {
                        Button(
                            onClick = {
                                selectedSeatDialog = null
                                onClaimMic(seatIndex, seat)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ImperialGold,
                                contentColor = VelvetMidnight,
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("seat_dialog_take_mic"),
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.room_take_mic), fontWeight = FontWeight.Bold)
                        }
                    }

                    if (isOccupiedByMe && seat != null) {
                        Button(
                            onClick = {
                                selectedSeatDialog = null
                                requestUnmuteOrToggle(seat)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (seat.muted) LiveEmerald else MutedCrimson,
                                contentColor = VelvetMidnight,
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("seat_dialog_mute_toggle"),
                        ) {
                            Icon(
                                imageVector = if (seat.muted) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (seat.muted) stringResource(R.string.room_unmute_mic) else stringResource(R.string.room_mute_mic),
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                selectedSeatDialog = null
                                onLeaveMic(seatIndex)
                            },
                            border = BorderStroke(1.dp, OrchidGlow),
                            modifier = Modifier.fillMaxWidth().testTag("seat_dialog_leave_mic"),
                        ) {
                            Text(stringResource(R.string.room_leave_mic), color = Color.White)
                        }
                    }

                    if (isOccupied && !isOccupiedByMe && seat != null) {
                        Button(
                            onClick = {
                                selectedSeatDialog = null
                                preselectedGiftRecipientUid = seat.occupantId
                                showGiftSheet = true
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ImperialGold,
                                contentColor = VelvetMidnight,
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("seat_dialog_send_gift"),
                        ) {
                            Icon(Icons.Rounded.CardGiftcard, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("إرسال هدية إلى ${seat.occupantName}", fontWeight = FontWeight.Bold)
                        }
                    }

                    // Host Moderator Controls
                    if (isHost) {
                        if (isOccupied && !isOccupiedByMe && seat != null) {
                            OutlinedButton(
                                onClick = {
                                    selectedSeatDialog = null
                                    onToggleMute(seatIndex, !seat.muted, false)
                                },
                                border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(
                                    imageVector = if (seat.muted) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                                    contentDescription = null,
                                    tint = ChampagneGold,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (seat.muted) "فتح مايك المتحدث (مشرف)" else "كتم المتحدث (مشرف)",
                                    color = ChampagneGold,
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    selectedSeatDialog = null
                                    onModeratorKickSeat(seatIndex)
                                },
                                border = BorderStroke(1.dp, MutedCrimson),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Rounded.PersonRemove, contentDescription = null, tint = MutedCrimson, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("إنزال من المايك (مشرف)", color = MutedCrimson)
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                selectedSeatDialog = null
                                onModeratorToggleLock(seatIndex, seat)
                            },
                            border = BorderStroke(1.dp, OrchidGlow.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth().testTag("seat_dialog_lock_toggle"),
                        ) {
                            Icon(
                                imageVector = if (isLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = OrchidGlow,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isLocked) "فتح قفل المايك (مشرف)" else "قفل المايك (مشرف)",
                                color = OrchidGlow,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedSeatDialog = null }) {
                    Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
        )
    }

    // Active Participants Bottom Sheet
    if (showParticipantsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showParticipantsSheet = false },
            containerColor = DeepPlumContainer,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
            ) {
                Text(
                    text = "الأعضاء المتواجدون في الغرفة (${participants.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = ChampagneGold,
                )
                Spacer(Modifier.height(12.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.heightIn(max = 360.dp),
                ) {
                    items(participants, key = { it.userId }) { p ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ElevatedVioletCard)
                                .padding(12.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RoyalAvatar(
                                    presetKey = p.avatarPreset,
                                    size = 40.dp,
                                    isHost = p.role == "host",
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(p.displayName, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                    Text(
                                        text = if (p.role == "host") stringResource(R.string.room_host_badge) else "مستمع",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (p.role == "host") ChampagneGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            LevelBadge(level = p.level)
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // In-Room Gift Picker Bottom Sheet
    if (showGiftSheet) {
        val eligibleRecipients = remember(directoryUsers, participants, currentUser.userId) {
            val participantIds = participants.map { it.userId }.toSet()
            val inRoomUsers = directoryUsers.filter { it.userId != currentUser.userId && it.userId in participantIds }
            if (inRoomUsers.isNotEmpty()) inRoomUsers else directoryUsers.filter { it.userId != currentUser.userId }
        }
        var selectedRecipient by remember(eligibleRecipients, preselectedGiftRecipientUid) {
            mutableStateOf(
                eligibleRecipients.firstOrNull { it.userId == preselectedGiftRecipientUid }
                    ?: eligibleRecipients.firstOrNull()
            )
        }

        ModalBottomSheet(
            onDismissRequest = { showGiftSheet = false },
            containerColor = DeepPlumContainer,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.room_send_gift),
                        style = MaterialTheme.typography.titleLarge,
                        color = ChampagneGold,
                    )
                    CoinBadge(balance = currentUser.coinBalance)
                }
                Spacer(Modifier.height(12.dp))

                if (eligibleRecipients.isEmpty()) {
                    Text(
                        text = "لا يوجد أعضاء آخرون متاحون حالياً لاستلام الهدايا.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp),
                    )
                } else {
                    Text(
                        text = "اختر المستلم:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        eligibleRecipients.take(4).forEach { candidate ->
                            val isSelected = selectedRecipient?.userId == candidate.userId
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) ImperialGold else ElevatedVioletCard,
                                onClick = { selectedRecipient = candidate },
                            ) {
                                Text(
                                    text = candidate.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) VelvetMidnight else Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.height(210.dp),
                    ) {
                        items(GiftCatalog.items, key = { it.code }) { gift ->
                            val canAfford = currentUser.coinBalance >= gift.cost
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ElevatedVioletCard,
                                border = BorderStroke(
                                    1.dp,
                                    if (canAfford) ImperialGold.copy(alpha = 0.45f) else Color.Gray.copy(alpha = 0.25f),
                                ),
                                onClick = {
                                    val rec = selectedRecipient
                                    if (rec != null && canAfford) {
                                        showGiftSheet = false
                                        onSendGift(rec, gift)
                                    }
                                },
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(8.dp),
                                ) {
                                    GiftIconBadge(giftCode = gift.code, size = 38.dp)
                                    Spacer(Modifier.height(5.dp))
                                    Text(
                                        text = gift.arabicName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                    )
                                    Text(
                                        text = "${gift.cost}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChampagneGold,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    if (showCloseRoomConfirm) {
        AlertDialog(
            onDismissRequest = { showCloseRoomConfirm = false },
            containerColor = DeepPlumContainer,
            title = {
                Text(
                    if (isVoiceRoom) "إغلاق الغرفة الصوتية؟" else "إغلاق الغرفة العادية؟",
                    color = ChampagneGold,
                )
            },
            text = {
                Text(
                    text = "بصفتك مشرف الغرفة، سيتم إنهاء الجلسة وإغلاق الغرفة لجميع الأعضاء.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCloseRoomConfirm = false
                        onCloseRoom()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MutedCrimson, contentColor = VelvetMidnight),
                ) {
                    Text("إغلاق الغرفة", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCloseRoomConfirm = false }) {
                    Text(stringResource(R.string.action_cancel), color = Color.White)
                }
            },
        )
    }
}

@Composable
private fun MicSeatCell(
    seatIndex: Long,
    seat: MicSeat?,
    isHostSeat: Boolean,
    localAmplitude: Float,
    onClick: () -> Unit,
) {
    val occupied = seat != null && seat.occupantId.isNotBlank()
    val locked = seat?.locked == true
    val speaking = occupied && seat != null && !seat.muted && (seat.speaking || localAmplitude > 0.1f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .testTag("mic_seat_$seatIndex"),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (occupied && seat != null) {
                RoyalAvatar(
                    presetKey = seat.occupantAvatar,
                    size = 48.dp,
                    isSpeaking = speaking,
                    isHost = isHostSeat,
                    voiceAmplitude = localAmplitude,
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (locked) Color(0xFF2B132C) else ElevatedVioletCard
                        )
                        .border(
                            1.2.dp,
                            if (locked) MutedCrimson.copy(alpha = 0.6f) else OrchidGlow.copy(alpha = 0.45f),
                            CircleShape,
                        ),
                ) {
                    Icon(
                        imageVector = if (locked) Icons.Rounded.Lock else Icons.Rounded.Mic,
                        contentDescription = "مايك رقم $seatIndex",
                        tint = if (locked) MutedCrimson else OrchidGlow,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Mute/Unmute status dot for occupied seat
            if (occupied && seat != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(if (seat.muted) MutedCrimson else LiveEmerald)
                        .border(1.dp, VelvetMidnight, CircleShape),
                ) {
                    Icon(
                        imageVector = if (seat.muted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                        contentDescription = null,
                        tint = VelvetMidnight,
                        modifier = Modifier.size(11.dp),
                    )
                }
            }

            // Host crown icon
            if (isHostSeat) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(ImperialGold),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = VelvetMidnight,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = when {
                occupied && seat != null -> seat.occupantName
                locked -> "مقفل"
                else -> "مايك $seatIndex"
            },
            style = MaterialTheme.typography.labelSmall,
            color = when {
                isHostSeat -> ChampagneGold
                occupied -> Color.White
                locked -> MutedCrimson
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun RoomMessageRow(message: RoomMessage) {
    val bgColor = when (message.messageType) {
        "gift" -> ImperialGold.copy(alpha = 0.16f)
        "system" -> OrchidGlow.copy(alpha = 0.12f)
        else -> ElevatedVioletCard.copy(alpha = 0.72f)
    }
    val borderColor = when (message.messageType) {
        "gift" -> ImperialGold.copy(alpha = 0.6f)
        "system" -> OrchidGlow.copy(alpha = 0.3f)
        else -> Color.Transparent
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
        ) {
            if (message.messageType == "gift") {
                Icon(
                    imageVector = Icons.Rounded.CardGiftcard,
                    contentDescription = null,
                    tint = ChampagneGold,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodySmall,
                    color = ChampagneGold,
                    fontWeight = FontWeight.SemiBold,
                )
            } else if (message.messageType == "system") {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodySmall,
                    color = OrchidGlow,
                )
            } else {
                Text(
                    text = "${message.senderName}: ",
                    style = MaterialTheme.typography.labelMedium,
                    color = ChampagneGold,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White,
                )
            }
        }
    }
}
