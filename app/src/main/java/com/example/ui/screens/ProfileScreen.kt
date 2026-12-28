package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AvatarPreset
import com.example.data.GiftTransaction
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GiftIconBadge
import com.example.ui.components.LevelBadge
import com.example.ui.components.RoyalAvatar
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepPlumContainer
import com.example.ui.theme.DeepRoyalPurple
import com.example.ui.theme.ElevatedVioletCard
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.MutedCrimson
import com.example.ui.theme.OrchidGlow
import com.example.ui.theme.VelvetMidnight

@Composable
fun ProfileScreen(
    userProfile: UserProfile,
    giftHistoryState: UiState<List<GiftTransaction>>,
    isBusy: Boolean,
    showAdminButton: Boolean = false,
    onOpenAdminDashboard: () -> Unit = {},
    onUpdateProfile: (displayName: String, bio: String, avatarPreset: String, avatarUrl: String?) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showEditDialog by remember { mutableStateOf(false) }

    val receivedGifts = remember(giftHistoryState, userProfile.userId) {
        (giftHistoryState as? UiState.Success)?.data
            ?.filter { it.recipientId == userProfile.userId }
            .orEmpty()
    }
    val xpWithinLevel = (userProfile.xp % 250L).toFloat() / 250f

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        // Royal Profile Header Card
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(
                    1.5.dp,
                    Brush.linearGradient(listOf(ImperialGold, OrchidGlow)),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(listOf(DeepRoyalPurple, DeepPlumContainer))
                        )
                        .padding(22.dp),
                ) {
                    RoyalAvatar(
                        presetKey = userProfile.avatarPreset,
                        avatarUrl = userProfile.avatarUrl,
                        size = 90.dp,
                        isHost = true,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = userProfile.displayName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = ChampagneGold,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(4.dp))
                    LevelBadge(level = userProfile.level)

                    if (userProfile.bio.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = userProfile.bio,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    // XP Progress to next level
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "الخبرة: ${userProfile.xp} XP",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold,
                            )
                            Text(
                                text = "المستوى التالي ${userProfile.level + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = OrchidGlow,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { xpWithinLevel.coerceIn(0.05f, 1f) },
                            color = ImperialGold,
                            trackColor = VelvetMidnight,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { showEditDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ImperialGold,
                            contentColor = VelvetMidnight,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("edit_profile_button"),
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.profile_edit), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Core Stats Grid: Level, Balance, Received Gifts
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                ProfileStatCard(
                    icon = Icons.Rounded.WorkspacePremium,
                    label = stringResource(R.string.profile_level),
                    value = "${userProfile.level}",
                    modifier = Modifier.weight(1f),
                )
                ProfileStatCard(
                    icon = Icons.Rounded.MonetizationOn,
                    label = stringResource(R.string.profile_balance),
                    value = "${userProfile.coinBalance}",
                    modifier = Modifier.weight(1f),
                )
                ProfileStatCard(
                    icon = Icons.Rounded.CardGiftcard,
                    label = stringResource(R.string.profile_received_gifts),
                    value = "${userProfile.receivedGiftsCount}",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Admin Dashboard Entry Card (visible for verified admins & guest local preview)
        if (showAdminButton) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = DeepPlumContainer,
                    border = BorderStroke(
                        1.5.dp,
                        Brush.horizontalGradient(listOf(ImperialGold, OrchidGlow)),
                    ),
                    onClick = onOpenAdminDashboard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_admin_dashboard_button"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .background(
                                Brush.horizontalGradient(
                                    listOf(DeepRoyalPurple.copy(alpha = 0.75f), DeepPlumContainer)
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ImperialGold.copy(alpha = 0.2f),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = ImperialGold,
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.admin_dashboard_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ChampagneGold,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = stringResource(R.string.admin_dashboard_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ImperialGold,
                        ) {
                            Text(
                                text = "فتح",
                                style = MaterialTheme.typography.labelLarge,
                                color = VelvetMidnight,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }

        // Received Gifts Showcase
        item {
            Text(
                text = stringResource(R.string.profile_received_gifts),
                style = MaterialTheme.typography.titleLarge,
                color = ChampagneGold,
            )
        }

        if (receivedGifts.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.CardGiftcard,
                    title = "لم تستلم هدايا بعد",
                    subtitle = "شارك في الغرف الصوتية والوكالات وستظهر جميع الهدايا التي تستلمها هنا في ملفك الشخصي.",
                )
            }
        } else {
            items(receivedGifts.take(10), key = { it.id }) { tx ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DeepPlumContainer,
                    border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp),
                    ) {
                        GiftIconBadge(giftCode = tx.giftCode, size = 44.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.giftName, style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                            Text("من ${tx.senderName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("${tx.cost} عملة", style = MaterialTheme.typography.labelMedium, color = OrchidGlow)
                    }
                }
            }
        }

        // Sign Out Button
        item {
            Spacer(Modifier.height(6.dp))
            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.dp, MutedCrimson.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("profile_sign_out_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    tint = MutedCrimson,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.profile_sign_out),
                    color = MutedCrimson,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }

    if (showEditDialog) {
        EditProfileDialog(
            userProfile = userProfile,
            isBusy = isBusy,
            onDismiss = { showEditDialog = false },
            onSave = { name, bio, preset, avatarUrl ->
                showEditDialog = false
                onUpdateProfile(name, bio, preset, avatarUrl)
            },
        )
    }
}

@Composable
private fun ProfileStatCard(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = DeepPlumContainer,
        border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.35f)),
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
        ) {
            Icon(icon, contentDescription = null, tint = ImperialGold, modifier = Modifier.size(24.dp))
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, color = ChampagneGold, fontWeight = FontWeight.Bold)
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun EditProfileDialog(
    userProfile: UserProfile,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (displayName: String, bio: String, avatarPreset: String, avatarUrl: String?) -> Unit,
) {
    var displayName by remember { mutableStateOf(userProfile.displayName) }
    var bio by remember { mutableStateOf(userProfile.bio) }
    var selectedPreset by remember { mutableStateOf(userProfile.avatarPreset) }
    var avatarUrl by remember { mutableStateOf(userProfile.avatarUrl) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            avatarUrl = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepPlumContainer,
        title = { Text(stringResource(R.string.profile_edit), color = ChampagneGold) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RoyalAvatar(presetKey = selectedPreset, avatarUrl = avatarUrl, size = 72.dp, isHost = true)
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.6f)),
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = ImperialGold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تغيير الصورة الشخصية", color = ChampagneGold)
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AvatarPreset.entries) { preset ->
                        val selected = selectedPreset == preset.key && avatarUrl.isBlank()
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedPreset = preset.key
                                    avatarUrl = ""
                                }
                                .border(
                                    width = if (selected) 2.dp else 0.dp,
                                    color = if (selected) ImperialGold else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .padding(4.dp),
                        ) {
                            RoyalAvatar(presetKey = preset.key, size = 40.dp)
                        }
                    }
                }

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { if (it.length <= 40) displayName = it },
                    label = { Text("اسم المستخدم") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ImperialGold,
                        unfocusedBorderColor = OrchidGlow.copy(alpha = 0.4f),
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("edit_profile_name_input"),
                )

                OutlinedTextField(
                    value = bio,
                    onValueChange = { if (it.length <= 180) bio = it },
                    label = { Text("النبذة") },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ImperialGold,
                        unfocusedBorderColor = OrchidGlow.copy(alpha = 0.4f),
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("edit_profile_bio_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(displayName, bio, selectedPreset, avatarUrl) },
                enabled = !isBusy && displayName.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = ImperialGold, contentColor = VelvetMidnight),
                modifier = Modifier.testTag("save_profile_button"),
            ) {
                Text(stringResource(R.string.action_save), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
    )
}
