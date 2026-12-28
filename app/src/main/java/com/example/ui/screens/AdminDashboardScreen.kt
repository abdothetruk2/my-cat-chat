package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Upgrade
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Agency
import com.example.data.RoomCategory
import com.example.data.RoomType
import com.example.data.UserProfile
import com.example.data.VoiceRoom
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LevelBadge
import com.example.ui.components.RoyalAvatar
import com.example.ui.components.RoyalGradientBackground
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepPlumContainer
import com.example.ui.theme.DeepRoyalPurple
import com.example.ui.theme.ElevatedVioletCard
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.MutedCrimson
import com.example.ui.theme.OrchidGlow
import com.example.ui.theme.VelvetMidnight

private enum class AdminSection(val key: String, val label: String) {
    ROOMS("rooms", "الغرف"),
    USERS("users", "الأعضاء"),
    AGENCIES("agencies", "الوكالات"),
}

@Composable
fun AdminDashboardScreen(
    rooms: List<VoiceRoom>,
    users: List<UserProfile>,
    agencies: List<Agency>,
    isBusy: Boolean,
    isLocalGuestMode: Boolean,
    onClose: () -> Unit,
    onCloseRoom: ((VoiceRoom) -> Unit)?,
    onDeleteRoom: (VoiceRoom) -> Unit,
    onGrantCoins: (UserProfile) -> Unit,
    onPromoteUser: (UserProfile) -> Unit,
    onDeleteAgency: (Agency) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onClose() }

    var selectedSection by rememberSaveable { mutableStateOf(AdminSection.ROOMS) }

    val voiceRoomsCount = rooms.count { RoomType.fromKey(it.roomType) == RoomType.VOICE }
    val normalRoomsCount = rooms.count { RoomType.fromKey(it.roomType) == RoomType.NORMAL }

    RoyalGradientBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Top Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("admin_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = ChampagneGold,
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.admin_dashboard_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = ChampagneGold,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (isLocalGuestMode) {
                                stringResource(R.string.admin_local_preview_badge)
                            } else {
                                stringResource(R.string.admin_cloud_badge)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isLocalGuestMode) OrchidGlow else LiveEmerald,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = ImperialGold.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.65f)),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = ImperialGold,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Admin",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                // KPI Summary Grid (2 x 2)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            AdminKpiCard(
                                icon = Icons.Rounded.Person,
                                label = stringResource(R.string.admin_kpi_users),
                                value = "${users.size}",
                                accentColor = ImperialGold,
                                modifier = Modifier.weight(1f),
                            )
                            AdminKpiCard(
                                icon = Icons.Rounded.GraphicEq,
                                label = stringResource(R.string.admin_kpi_voice_rooms),
                                value = "$voiceRoomsCount",
                                accentColor = LiveEmerald,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            AdminKpiCard(
                                icon = Icons.Rounded.Forum,
                                label = stringResource(R.string.admin_kpi_normal_rooms),
                                value = "$normalRoomsCount",
                                accentColor = OrchidGlow,
                                modifier = Modifier.weight(1f),
                            )
                            AdminKpiCard(
                                icon = Icons.Rounded.Groups,
                                label = stringResource(R.string.admin_kpi_agencies),
                                value = "${agencies.size}",
                                accentColor = ChampagneGold,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Section Switcher Tabs
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        AdminSection.entries.forEach { section ->
                            val selected = selectedSection == section
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) ImperialGold else DeepPlumContainer,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) ChampagneGold else OrchidGlow.copy(alpha = 0.35f),
                                ),
                                onClick = { selectedSection = section },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("admin_tab_${section.key}"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = section.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) VelvetMidnight else ChampagneGold,
                                    )
                                }
                            }
                        }
                    }
                }

                // Tab Content
                when (selectedSection) {
                    AdminSection.ROOMS -> {
                        if (rooms.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Rounded.GraphicEq,
                                    title = "لا توجد غرف نشطة حالياً",
                                    subtitle = "ستظهر جميع الغرف الصوتية والعادية هنا للرقابة والإدارة الفورية.",
                                )
                            }
                        } else {
                            items(rooms, key = { it.id }) { room ->
                                AdminRoomRowCard(
                                    room = room,
                                    isBusy = isBusy,
                                    onCloseRoom = onCloseRoom?.let { cb -> { cb(room) } },
                                    onDeleteRoom = { onDeleteRoom(room) },
                                )
                            }
                        }
                    }

                    AdminSection.USERS -> {
                        if (users.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Rounded.Person,
                                    title = "لا يوجد أعضاء في الدليل",
                                    subtitle = "سيظهر أعضاء التطبيق هنا لمنح المكافآت أو ترقية المستويات.",
                                )
                            }
                        } else {
                            items(users, key = { it.userId }) { user ->
                                AdminUserRowCard(
                                    user = user,
                                    isBusy = isBusy,
                                    onGrantCoins = { onGrantCoins(user) },
                                    onPromoteUser = { onPromoteUser(user) },
                                )
                            }
                        }
                    }

                    AdminSection.AGENCIES -> {
                        if (agencies.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Rounded.Groups,
                                    title = "لا توجد وكالات نشطة",
                                    subtitle = "ستظهر الوكالات هنا لمراجعة الأعضاء أو حذف الوكالات المخالفة.",
                                )
                            }
                        } else {
                            items(agencies, key = { it.id }) { agency ->
                                AdminAgencyRowCard(
                                    agency = agency,
                                    isBusy = isBusy,
                                    onDeleteAgency = { onDeleteAgency(agency) },
                                )
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun AdminKpiCard(
    icon: ImageVector,
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = DeepPlumContainer,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(DeepRoyalPurple.copy(alpha = 0.5f), DeepPlumContainer)
                    )
                )
                .padding(14.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accentColor.copy(alpha = 0.16f),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun AdminRoomRowCard(
    room: VoiceRoom,
    isBusy: Boolean,
    onCloseRoom: (() -> Unit)?,
    onDeleteRoom: () -> Unit,
) {
    val roomType = RoomType.fromKey(room.roomType)
    val category = RoomCategory.fromKey(room.category)
    val isVoice = roomType == RoomType.VOICE

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = DeepPlumContainer,
        border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = room.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "المشرف: ${room.hostName} • ${category.arabicLabel} • ${room.participantCount} متواجد",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isVoice) LiveEmerald.copy(alpha = 0.16f) else OrchidGlow.copy(alpha = 0.18f),
                ) {
                    Text(
                        text = if (isVoice) "${roomType.arabicLabel} (${room.micCapacity})" else roomType.arabicLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isVoice) LiveEmerald else OrchidGlow,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (onCloseRoom != null) {
                    OutlinedButton(
                        onClick = onCloseRoom,
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_close_room_${room.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PowerSettingsNew,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("إغلاق", color = ChampagneGold, fontWeight = FontWeight.Bold)
                    }
                }
                Button(
                    onClick = onDeleteRoom,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MutedCrimson,
                        contentColor = VelvetMidnight,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_delete_room_${room.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("حذف الغرفة", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun AdminUserRowCard(
    user: UserProfile,
    isBusy: Boolean,
    onGrantCoins: () -> Unit,
    onPromoteUser: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = DeepPlumContainer,
        border = BorderStroke(1.dp, OrchidGlow.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    RoyalAvatar(
                        presetKey = user.avatarPreset,
                        avatarUrl = user.avatarUrl,
                        size = 44.dp,
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = user.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "الرصيد: ${user.coinBalance} عملة • هدايا مستلمة: ${user.receivedGiftsCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ChampagneGold,
                        )
                    }
                }
                LevelBadge(level = user.level)
            }

            Spacer(Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Button(
                    onClick = onGrantCoins,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ImperialGold,
                        contentColor = VelvetMidnight,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_grant_coins_${user.userId}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MonetizationOn,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("+500 عملة", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onPromoteUser,
                    enabled = !isBusy && user.level < 100L,
                    border = BorderStroke(1.dp, OrchidGlow),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_promote_user_${user.userId}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Upgrade,
                        contentDescription = null,
                        tint = OrchidGlow,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("ترقية المستوى", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun AdminAgencyRowCard(
    agency: Agency,
    isBusy: Boolean,
    onDeleteAgency: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = DeepPlumContainer,
        border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = agency.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = ChampagneGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "المدير: ${agency.managerName} • ${agency.memberCount} أعضاء",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = onDeleteAgency,
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MutedCrimson,
                    contentColor = VelvetMidnight,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("admin_delete_agency_${agency.id}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text("حذف", fontWeight = FontWeight.Bold)
            }
        }
    }
}
