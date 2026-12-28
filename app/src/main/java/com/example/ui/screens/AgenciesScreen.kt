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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import com.example.data.Agency
import com.example.data.AgencyBadge
import com.example.data.AgencyMember
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RoyalAvatar
import com.example.ui.components.agencyBadgeIcon
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepPlumContainer
import com.example.ui.theme.DeepRoyalPurple
import com.example.ui.theme.ElevatedVioletCard
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.MutedCrimson
import com.example.ui.theme.OrchidGlow
import com.example.ui.theme.VelvetMidnight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgenciesScreen(
    currentUser: UserProfile,
    agenciesState: UiState<List<Agency>>,
    selectedAgencyId: String?,
    selectedAgencyMembersState: UiState<List<AgencyMember>>,
    directoryUsers: List<UserProfile>,
    isBusy: Boolean,
    onSelectAgency: (String?) -> Unit,
    onCreateAgency: (name: String, description: String, badge: AgencyBadge) -> Unit,
    onAddMember: (Agency, UserProfile) -> Unit,
    onRemoveMember: (Agency, targetUid: String, targetName: String) -> Unit,
    onAssignManager: (Agency, AgencyMember) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var showAddMemberDialog by remember { mutableStateOf(false) }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_agency_banner_1798441261115)
    } else null

    val agenciesList = (agenciesState as? UiState.Success)?.data.orEmpty()
    val selectedAgency = agenciesList.firstOrNull { it.id == selectedAgencyId }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        // Royal Agencies Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(164.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .border(
                        1.dp,
                        Brush.horizontalGradient(listOf(ImperialGold.copy(alpha = 0.7f), OrchidGlow.copy(alpha = 0.4f))),
                        RoundedCornerShape(24.dp),
                    ),
            ) {
                AsyncImage(
                    model = R.drawable.img_agency_banner_1798441261115,
                    contentDescription = stringResource(R.string.cd_agency_banner),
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
                                listOf(VelvetMidnight.copy(alpha = 0.9f), VelvetMidnight.copy(alpha = 0.35f))
                            )
                        )
                )
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxSize().padding(18.dp),
                ) {
                    Column {
                        Text(
                            text = "نظام الوكالات الملكي",
                            style = MaterialTheme.typography.headlineSmall,
                            color = ChampagneGold,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "أسّس وكالتك، عيّن مديراً للوكالة، وأضف نخبة الأعضاء",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f),
                        )
                    }
                    Button(
                        onClick = { showCreateDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ImperialGold,
                            contentColor = VelvetMidnight,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("create_agency_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.agency_create), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        when (agenciesState) {
            is UiState.Loading -> {
                item {
                    Box(Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = ImperialGold)
                    }
                }
            }

            is UiState.Error -> {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Groups,
                        title = "تعذر تحميل الوكالات",
                        subtitle = agenciesState.message,
                    )
                }
            }

            is UiState.Success -> {
                if (agenciesState.data.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.WorkspacePremium,
                            title = "لا توجد وكالات مسجلة بعد",
                            subtitle = "كن أول من يؤسس وكالة في MyCat ويدير أعضاءه ويعيّن مديراً للوكالة.",
                            actionLabel = stringResource(R.string.agency_create),
                            onAction = { showCreateDialog = true },
                        )
                    }
                } else {
                    items(agenciesState.data, key = { it.id }) { agency ->
                        AgencyCard(
                            agency = agency,
                            isMyAgency = agency.ownerId == currentUser.userId || agency.managerId == currentUser.userId,
                            onClick = { onSelectAgency(agency.id) },
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }

    // Agency Details & Management Sheet
    if (selectedAgency != null) {
        val isOwner = selectedAgency.ownerId == currentUser.userId
        val isManager = selectedAgency.managerId == currentUser.userId
        val canManageMembers = isOwner || isManager
        val members = (selectedAgencyMembersState as? UiState.Success)?.data.orEmpty()

        ModalBottomSheet(
            onDismissRequest = { onSelectAgency(null) },
            containerColor = DeepPlumContainer,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
            ) {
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
                                .background(DeepRoyalPurple)
                                .border(1.5.dp, ImperialGold, RoundedCornerShape(16.dp)),
                        ) {
                            Icon(
                                imageVector = agencyBadgeIcon(selectedAgency.badgeIcon),
                                contentDescription = null,
                                tint = ChampagneGold,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = selectedAgency.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = ChampagneGold,
                            )
                            Text(
                                text = "${stringResource(R.string.agency_manager)}: ${selectedAgency.managerName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = OrchidGlow,
                            )
                        }
                    }
                    if (canManageMembers) {
                        Button(
                            onClick = { showAddMemberDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ImperialGold,
                                contentColor = VelvetMidnight,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("agency_add_member_button"),
                        ) {
                            Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(stringResource(R.string.agency_add_member), fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (selectedAgency.description.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = selectedAgency.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    text = "${stringResource(R.string.agency_members)} (${members.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                )
                Spacer(Modifier.height(10.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.heightIn(max = 360.dp),
                ) {
                    items(members, key = { it.userId }) { member ->
                        val roleLabel = when {
                            member.userId == selectedAgency.ownerId -> "مؤسس الوكالة"
                            member.userId == selectedAgency.managerId -> "مدير الوكالة"
                            else -> "عضو"
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ElevatedVioletCard,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(12.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    RoyalAvatar(
                                        presetKey = member.avatarPreset,
                                        size = 40.dp,
                                        isHost = member.userId == selectedAgency.ownerId || member.userId == selectedAgency.managerId,
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = member.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = roleLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (member.userId == selectedAgency.managerId || member.userId == selectedAgency.ownerId) {
                                                ChampagneGold
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    // Owner can assign any member as Agency Manager
                                    if (isOwner && member.userId != selectedAgency.managerId) {
                                        IconButton(
                                            onClick = { onAssignManager(selectedAgency, member) },
                                            modifier = Modifier.testTag("assign_manager_${member.userId}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AdminPanelSettings,
                                                contentDescription = stringResource(R.string.agency_assign_manager),
                                                tint = ImperialGold,
                                            )
                                        }
                                    }
                                    // Owner/Manager can remove non-owner members
                                    if (canManageMembers && member.userId != selectedAgency.ownerId) {
                                        IconButton(
                                            onClick = { onRemoveMember(selectedAgency, member.userId, member.displayName) },
                                            modifier = Modifier.testTag("remove_member_${member.userId}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = stringResource(R.string.agency_remove_member),
                                                tint = MutedCrimson,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }

        // Add Member Picker Dialog
        if (showAddMemberDialog) {
            val existingIds = members.map { it.userId }.toSet()
            val candidates = directoryUsers.filter { it.userId !in existingIds }

            AlertDialog(
                onDismissRequest = { showAddMemberDialog = false },
                containerColor = DeepPlumContainer,
                title = { Text("إضافة عضو إلى ${selectedAgency.name}", color = ChampagneGold) },
                text = {
                    if (candidates.isEmpty()) {
                        Text(
                            text = "جميع المستخدمين المسجلين منضمون بالفعل إلى هذه الوكالة.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.heightIn(max = 300.dp),
                        ) {
                            items(candidates, key = { it.userId }) { user ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ElevatedVioletCard,
                                    onClick = {
                                        showAddMemberDialog = false
                                        onAddMember(selectedAgency, user)
                                    },
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    ) {
                                        RoyalAvatar(presetKey = user.avatarPreset, avatarUrl = user.avatarUrl, size = 38.dp)
                                        Spacer(Modifier.width(10.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(user.displayName, color = Color.White, style = MaterialTheme.typography.titleSmall)
                                            Text("المستوى ${user.level}", color = ChampagneGold, style = MaterialTheme.typography.labelSmall)
                                        }
                                        Icon(Icons.Rounded.Add, contentDescription = null, tint = ImperialGold)
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showAddMemberDialog = false }) {
                        Text(stringResource(R.string.action_cancel), color = Color.White)
                    }
                },
            )
        }
    }

    if (showCreateDialog) {
        CreateAgencyDialog(
            isBusy = isBusy,
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, desc, badge ->
                showCreateDialog = false
                onCreateAgency(name, desc, badge)
            },
        )
    }
}

@Composable
private fun AgencyCard(
    agency: Agency,
    isMyAgency: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = DeepPlumContainer,
        border = BorderStroke(
            1.dp,
            if (isMyAgency) ImperialGold else OrchidGlow.copy(alpha = 0.3f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("agency_card_${agency.id}"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(DeepRoyalPurple, ElevatedVioletCard)))
                    .border(1.5.dp, ImperialGold.copy(alpha = 0.7f), RoundedCornerShape(16.dp)),
            ) {
                Icon(
                    imageVector = agencyBadgeIcon(agency.badgeIcon),
                    contentDescription = null,
                    tint = ImperialGold,
                    modifier = Modifier.size(30.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = agency.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = ChampagneGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (agency.description.isNotBlank()) {
                    Text(
                        text = agency.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "المدير: ${agency.managerName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = OrchidGlow,
                    )
                    Text(
                        text = "• ${agency.memberCount} أعضاء",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun CreateAgencyDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (name: String, description: String, badge: AgencyBadge) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedBadge by remember { mutableStateOf(AgencyBadge.CROWN) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepPlumContainer,
        title = { Text(stringResource(R.string.agency_create), color = ChampagneGold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 60) name = it },
                    label = { Text("اسم الوكالة") },
                    placeholder = { Text("مثال: وكالة الفرسان الذهبية") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ImperialGold,
                        unfocusedBorderColor = OrchidGlow.copy(alpha = 0.4f),
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("create_agency_name_input"),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 220) description = it },
                    label = { Text("وصف الوكالة") },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ImperialGold,
                        unfocusedBorderColor = OrchidGlow.copy(alpha = 0.4f),
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("create_agency_desc_input"),
                )
                Text("شعار الوكالة", style = MaterialTheme.typography.labelLarge, color = ChampagneGold)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    AgencyBadge.entries.forEach { badge ->
                        val selected = selectedBadge == badge
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) ImperialGold else ElevatedVioletCard,
                            onClick = { selectedBadge = badge },
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 10.dp),
                            ) {
                                Icon(
                                    imageVector = agencyBadgeIcon(badge.key),
                                    contentDescription = badge.arabicLabel,
                                    tint = if (selected) VelvetMidnight else ChampagneGold,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, description, selectedBadge) },
                enabled = !isBusy && name.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = ImperialGold, contentColor = VelvetMidnight),
                modifier = Modifier.testTag("confirm_create_agency_button"),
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
