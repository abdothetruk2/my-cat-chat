package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GiftCatalog
import com.example.data.GiftItem
import com.example.data.GiftTransaction
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GiftIconBadge
import com.example.ui.components.RoyalAvatar
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepPlumContainer
import com.example.ui.theme.DeepRoyalPurple
import com.example.ui.theme.ElevatedVioletCard
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.OrchidGlow
import com.example.ui.theme.VelvetMidnight

@Composable
fun GiftsScreen(
    currentUser: UserProfile,
    directoryUsers: List<UserProfile>,
    giftHistoryState: UiState<List<GiftTransaction>>,
    isBusy: Boolean,
    onClaimDailyBonus: () -> Unit,
    onSendGift: (recipient: UserProfile, gift: GiftItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedGiftToSend by remember { mutableStateOf<GiftItem?>(null) }
    var historyFilter by remember { mutableIntStateOf(0) } // 0 = All, 1 = Received, 2 = Sent

    val allTransactions = (giftHistoryState as? UiState.Success)?.data.orEmpty()
    val filteredHistory = remember(allTransactions, historyFilter, currentUser.userId) {
        when (historyFilter) {
            1 -> allTransactions.filter { it.recipientId == currentUser.userId }
            2 -> allTransactions.filter { it.senderId == currentUser.userId }
            else -> allTransactions
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        // Golden Coin Balance Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.5.dp, ImperialGold.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(DeepRoyalPurple, Color(0xFF34125E), BurnishedGold.copy(alpha = 0.5f))
                            )
                        )
                        .padding(20.dp),
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.gifts_balance_label),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ChampagneGold.copy(alpha = 0.9f),
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.MonetizationOn,
                                        contentDescription = null,
                                        tint = ImperialGold,
                                        modifier = Modifier.size(30.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "${currentUser.coinBalance}",
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = ChampagneGold,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }

                            Button(
                                onClick = onClaimDailyBonus,
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ImperialGold,
                                    contentColor = VelvetMidnight,
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.testTag("claim_daily_bonus_button"),
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.gifts_recharge_bonus), fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            GiftStatPill(
                                label = "هدايا مستلمة",
                                value = "${currentUser.receivedGiftsCount}",
                                modifier = Modifier.weight(1f),
                            )
                            GiftStatPill(
                                label = "هدايا مرسلة",
                                value = "${currentUser.sentGiftsCount}",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // Luxury Gift Catalog Grid (2 columns per row inside LazyColumn)
        item {
            Text(
                text = "متجر الهدايا الفاخرة",
                style = MaterialTheme.typography.titleLarge,
                color = ChampagneGold,
            )
        }

        items(GiftCatalog.items.chunked(2)) { rowGifts ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                rowGifts.forEach { gift ->
                    val canAfford = currentUser.coinBalance >= gift.cost
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = DeepPlumContainer,
                        border = BorderStroke(
                            1.dp,
                            if (canAfford) ImperialGold.copy(alpha = 0.45f) else OrchidGlow.copy(alpha = 0.2f),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { selectedGiftToSend = gift }
                            .testTag("gift_store_item_${gift.code}"),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(14.dp),
                        ) {
                            GiftIconBadge(giftCode = gift.code, size = 50.dp)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = gift.arabicName,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = gift.tierLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = OrchidGlow,
                            )
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = ElevatedVioletCard,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MonetizationOn,
                                        contentDescription = null,
                                        tint = ImperialGold,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "${gift.cost}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ChampagneGold,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Gift History Header & Filter Chips
        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.gifts_history_title),
                style = MaterialTheme.typography.titleLarge,
                color = ChampagneGold,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("الكل" to 0, "مستلمة" to 1, "مرسلة" to 2).forEach { (label, idx) ->
                    FilterChip(
                        selected = historyFilter == idx,
                        onClick = { historyFilter = idx },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ImperialGold,
                            selectedLabelColor = VelvetMidnight,
                            containerColor = DeepPlumContainer,
                            labelColor = Color.White,
                        ),
                    )
                }
            }
        }

        if (filteredHistory.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.CardGiftcard,
                    title = "سجل الهدايا فارغ حالياً",
                    subtitle = "اختر أي هدية من المتجر أعلاه وأرسلها لأحد الأعضاء لرفع مستواك وتوثيقها في السجل.",
                )
            }
        } else {
            items(filteredHistory, key = { it.id }) { tx ->
                val isReceived = tx.recipientId == currentUser.userId
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DeepPlumContainer,
                    border = BorderStroke(
                        1.dp,
                        if (isReceived) LiveEmerald.copy(alpha = 0.4f) else ImperialGold.copy(alpha = 0.35f),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp),
                    ) {
                        GiftIconBadge(giftCode = tx.giftCode, size = 44.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tx.giftName,
                                style = MaterialTheme.typography.titleSmall,
                                color = ChampagneGold,
                            )
                            Text(
                                text = if (isReceived) "مستلمة من ${tx.senderName}" else "مرسلة إلى ${tx.recipientName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isReceived) Icons.Rounded.SouthWest else Icons.Rounded.NorthEast,
                                contentDescription = null,
                                tint = if (isReceived) LiveEmerald else ImperialGold,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${tx.cost}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isReceived) LiveEmerald else ChampagneGold,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }

    // Recipient Selection Dialog for Sending Gift
    selectedGiftToSend?.let { gift ->
        val recipients = directoryUsers.filter { it.userId != currentUser.userId }
        AlertDialog(
            onDismissRequest = { selectedGiftToSend = null },
            containerColor = DeepPlumContainer,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GiftIconBadge(giftCode = gift.code, size = 36.dp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("إرسال ${gift.arabicName}", color = ChampagneGold, style = MaterialTheme.typography.titleMedium)
                        Text("التكلفة: ${gift.cost} عملة ذهبية", color = OrchidGlow, style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            text = {
                if (currentUser.coinBalance < gift.cost) {
                    Text(
                        text = "رصيدك الحالي (${currentUser.coinBalance}) غير كافٍ. يمكنك الحصول على مكافأة +500 عملة من الأعلى.",
                        color = MaterialTheme.colorScheme.error,
                    )
                } else if (recipients.isEmpty()) {
                    Text(
                        text = "لا يوجد أعضاء آخرون مسجلون حالياً لإرسال الهدية إليهم.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("اختر العضو المستلم:", color = Color.White, style = MaterialTheme.typography.labelLarge)
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.heightIn(max = 260.dp),
                        ) {
                            items(recipients, key = { it.userId }) { user ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ElevatedVioletCard,
                                    onClick = {
                                        selectedGiftToSend = null
                                        onSendGift(user, gift)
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
                                        Text("إرسال", color = ImperialGold, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedGiftToSend = null }) {
                    Text(stringResource(R.string.action_cancel), color = Color.White)
                }
            },
        )
    }
}

@Composable
private fun GiftStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = VelvetMidnight.copy(alpha = 0.45f),
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = ChampagneGold, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f), textAlign = TextAlign.Center)
        }
    }
}
