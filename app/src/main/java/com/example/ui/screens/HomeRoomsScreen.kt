package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.RoomCategory
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VoiceRoom
import com.example.ui.components.CoinBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LevelBadge
import com.example.ui.components.RoyalAvatar
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepPlumContainer
import com.example.ui.theme.DeepRoyalPurple
import com.example.ui.theme.ElevatedVioletCard
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.OrchidGlow
import com.example.ui.theme.VelvetMidnight

@Composable
fun HomeRoomsScreen(
    userProfile: UserProfile,
    roomsState: UiState<List<VoiceRoom>>,
    isBusy: Boolean,
    onCreateRoom: (title: String, category: RoomCategory, micCapacity: Long) -> Unit,
    onEnterRoom: (VoiceRoom) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedCategory by remember { mutableStateOf<RoomCategory?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_mycat_hero_1798441259744)
    } else null

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        // Top Header Bar with greeting & coin wallet
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RoyalAvatar(
                        presetKey = userProfile.avatarPreset,
                        avatarUrl = userProfile.avatarUrl,
                        size = 46.dp,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "مرحباً، ${userProfile.displayName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        LevelBadge(level = userProfile.level)
                    }
                }
                CoinBadge(balance = userProfile.coinBalance)
            }
        }

        // Luxury Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(
                        1.dp,
                        Brush.horizontalGradient(listOf(ImperialGold.copy(alpha = 0.7f), OrchidGlow.copy(alpha = 0.4f))),
                        RoundedCornerShape(24.dp),
                    ),
            ) {
                AsyncImage(
                    model = R.drawable.img_mycat_hero_1798441259744,
                    contentDescription = stringResource(R.string.cd_hero_banner),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    VelvetMidnight.copy(alpha = 0.88f),
                                    VelvetMidnight.copy(alpha = 0.35f),
                                )
                            )
                        )
                )
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                ) {
                    Column {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ImperialGold.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.6f)),
                        ) {
                            Text(
                                text = "مجالس MyCat المباشرة",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "افتح غرفتك الصوتية الآن",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "اختر سعة 10 أو 20 أو 30 مايك واستقبل أصدقائك",
                            style = MaterialTheme.typography.bodySmall,
                            color = ChampagneGold.copy(alpha = 0.9f),
                        )
                    }
                    Button(
                        onClick = { showCreateDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ImperialGold,
                            contentColor = VelvetMidnight,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("hero_create_room_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.home_create_room),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // Category Filter Row
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("الكل") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ImperialGold,
                            selectedLabelColor = VelvetMidnight,
                            containerColor = DeepPlumContainer,
                            labelColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier.testTag("filter_category_all"),
                    )
                }
                items(RoomCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.arabicLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ImperialGold,
                            selectedLabelColor = VelvetMidnight,
                            containerColor = DeepPlumContainer,
                            labelColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier.testTag("filter_category_${cat.key}"),
                    )
                }
            }
        }

        // Section Header
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = ImperialGold,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.home_live_rooms),
                        style = MaterialTheme.typography.titleLarge,
                        color = ChampagneGold,
                    )
                }
                val liveCount = (roomsState as? UiState.Success)?.data?.size ?: 0
                Text(
                    text = "$liveCount غرفة نشطة",
                    style = MaterialTheme.typography.labelMedium,
                    color = LiveEmerald,
                )
            }
        }

        when (roomsState) {
            is UiState.Loading -> {
                item {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxWidth().padding(36.dp),
                    ) {
                        CircularProgressIndicator(color = ImperialGold)
                    }
                }
            }

            is UiState.Error -> {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Mic,
                        title = "تعذر تحميل الغرف الصوتية",
                        subtitle = roomsState.message,
                    )
                }
            }

            is UiState.Success -> {
                val filtered = if (selectedCategory == null) {
                    roomsState.data
                } else {
                    roomsState.data.filter { it.category == selectedCategory!!.key }
                }

                if (filtered.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Mic,
                            title = stringResource(R.string.home_empty_rooms),
                            subtitle = "أنشئ غرفتك الصوتية بسعة 10 أو 20 أو 30 مايك وابدأ البث المباشر مع أصدقائك.",
                            actionLabel = stringResource(R.string.home_create_room),
                            onAction = { showCreateDialog = true },
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { room ->
                        VoiceRoomCard(
                            room = room,
                            onEnter = { onEnterRoom(room) },
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }

    if (showCreateDialog) {
        CreateVoiceRoomDialog(
            isBusy = isBusy,
            onDismiss = { showCreateDialog = false },
            onConfirm = { title, category, capacity ->
                showCreateDialog = false
                onCreateRoom(title, category, capacity)
            },
        )
    }
}

@Composable
private fun VoiceRoomCard(
    room: VoiceRoom,
    onEnter: () -> Unit,
) {
    val category = RoomCategory.fromKey(room.category)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = DeepPlumContainer,
        border = BorderStroke(
            1.dp,
            Brush.horizontalGradient(
                listOf(ImperialGold.copy(alpha = 0.55f), OrchidGlow.copy(alpha = 0.35f))
            ),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEnter)
            .testTag("voice_room_card_${room.id}"),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.linearGradient(listOf(DeepRoyalPurple, ElevatedVioletCard))
                            )
                            .border(1.5.dp, ImperialGold.copy(alpha = 0.65f), RoundedCornerShape(16.dp)),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = ImperialGold,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = room.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = ImperialGold,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "المشرف: ${room.hostName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ChampagneGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = LiveEmerald.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.5f)),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(LiveEmerald)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "مباشر",
                            style = MaterialTheme.typography.labelSmall,
                            color = LiveEmerald,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RoomMetaPill(text = category.arabicLabel)
                    RoomMetaPill(
                        icon = Icons.Rounded.Mic,
                        text = "${room.occupiedMicsCount}/${room.micCapacity} مايك",
                    )
                    RoomMetaPill(
                        icon = Icons.Rounded.Groups,
                        text = "${room.participantCount}",
                    )
                }

                Button(
                    onClick = onEnter,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ImperialGold,
                        contentColor = VelvetMidnight,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("enter_room_button_${room.id}"),
                ) {
                    Text(
                        text = stringResource(R.string.room_enter),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun RoomMetaPill(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ElevatedVioletCard,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = OrchidGlow,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun CreateVoiceRoomDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (title: String, category: RoomCategory, micCapacity: Long) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(RoomCategory.MAJLIS) }
    var selectedCapacity by remember { mutableLongStateOf(10L) }
    val capacities = listOf(10L, 20L, 30L)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepPlumContainer,
        title = {
            Text(
                text = stringResource(R.string.home_create_room),
                color = ChampagneGold,
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 60) title = it },
                    label = { Text("اسم الغرفة الصوتية") },
                    placeholder = { Text("مثال: مجلس السهر الذهبي") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ImperialGold,
                        unfocusedBorderColor = OrchidGlow.copy(alpha = 0.45f),
                        focusedLabelColor = ChampagneGold,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_room_title_input"),
                )

                Column {
                    Text(
                        text = stringResource(R.string.room_mic_capacity),
                        style = MaterialTheme.typography.labelLarge,
                        color = ChampagneGold,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        capacities.forEach { cap ->
                            val isSelected = selectedCapacity == cap
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) ImperialGold else ElevatedVioletCard,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) ChampagneGold else OrchidGlow.copy(alpha = 0.35f),
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedCapacity = cap }
                                    .testTag("mic_capacity_$cap"),
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(vertical = 12.dp),
                                ) {
                                    Text(
                                        text = "$cap",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) VelvetMidnight else ChampagneGold,
                                    )
                                    Text(
                                        text = "مايك",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) VelvetMidnight else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                Column {
                    Text(
                        text = "تصنيف الغرفة",
                        style = MaterialTheme.typography.labelLarge,
                        color = ChampagneGold,
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(RoomCategory.entries) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat.arabicLabel) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ImperialGold,
                                    selectedLabelColor = VelvetMidnight,
                                    containerColor = ElevatedVioletCard,
                                    labelColor = MaterialTheme.colorScheme.onSurface,
                                ),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, selectedCategory, selectedCapacity) },
                enabled = !isBusy && title.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ImperialGold,
                    contentColor = VelvetMidnight,
                ),
                modifier = Modifier.testTag("confirm_create_room_button"),
            ) {
                Text(stringResource(R.string.action_create), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
    )
}
