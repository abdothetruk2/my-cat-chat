package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Castle
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AgencyBadge
import com.example.data.AvatarPreset
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepPlumContainer
import com.example.ui.theme.DeepRoyalPurple
import com.example.ui.theme.ElevatedVioletCard
import com.example.ui.theme.GiftRose
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.OrchidGlow
import com.example.ui.theme.RoyalAmethystSurface
import com.example.ui.theme.VelvetMidnight

@Composable
fun RoyalGradientBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1E0D3B),
                        RoyalAmethystSurface,
                        VelvetMidnight,
                    )
                )
            )
    ) {
        content()
    }
}

fun avatarPresetStyle(presetKey: String): Pair<ImageVector, List<Color>> =
    when (AvatarPreset.fromKey(presetKey)) {
        AvatarPreset.ROYAL_CAT -> Icons.Rounded.Pets to listOf(ImperialGold, BurnishedGold)
        AvatarPreset.GOLD_CROWN -> Icons.Rounded.WorkspacePremium to listOf(ChampagneGold, Color(0xFFD97706))
        AvatarPreset.AMETHYST_STAR -> Icons.Rounded.Star to listOf(OrchidGlow, DeepRoyalPurple)
        AvatarPreset.ORCHID_MOON -> Icons.Rounded.NightlightRound to listOf(Color(0xFF93C5FD), Color(0xFF4F46E5))
        AvatarPreset.EMERALD_GEM -> Icons.Rounded.Diamond to listOf(LiveEmerald, Color(0xFF0F766E))
        AvatarPreset.ROSE_VELVET -> Icons.Rounded.Favorite to listOf(GiftRose, Color(0xFF9D174D))
    }

fun agencyBadgeIcon(badgeKey: String): ImageVector =
    when (AgencyBadge.fromKey(badgeKey)) {
        AgencyBadge.CROWN -> Icons.Rounded.WorkspacePremium
        AgencyBadge.SHIELD -> Icons.Rounded.Shield
        AgencyBadge.STAR -> Icons.Rounded.Star
        AgencyBadge.DIAMOND -> Icons.Rounded.Diamond
    }

fun giftVisualStyle(giftCode: String): Pair<ImageVector, List<Color>> =
    when (giftCode) {
        "rose" -> Icons.Rounded.LocalFlorist to listOf(GiftRose, Color(0xFFBE185D))
        "coffee" -> Icons.Rounded.LocalCafe to listOf(Color(0xFFF59E0B), Color(0xFF92400E))
        "perfume" -> Icons.Rounded.Spa to listOf(OrchidGlow, Color(0xFF6D28D9))
        "crown" -> Icons.Rounded.WorkspacePremium to listOf(ChampagneGold, BurnishedGold)
        "falcon" -> Icons.Rounded.EmojiEvents to listOf(Color(0xFFFBBF24), Color(0xFFB45309))
        "lion" -> Icons.Rounded.Pets to listOf(Color(0xFFFB923C), Color(0xFF9A3412))
        "palace" -> Icons.Rounded.Castle to listOf(Color(0xFFC084FC), Color(0xFF581C87))
        else -> Icons.Rounded.AutoAwesome to listOf(ChampagneGold, OrchidGlow)
    }

@Composable
fun RoyalAvatar(
    presetKey: String,
    avatarUrl: String = "",
    size: Dp = 52.dp,
    isSpeaking: Boolean = false,
    isHost: Boolean = false,
    voiceAmplitude: Float = 0f,
    modifier: Modifier = Modifier,
) {
    val (icon, colors) = avatarPresetStyle(presetKey)
    val infiniteTransition = rememberInfiniteTransition(label = "voice_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isSpeaking) (1.14f + voiceAmplitude * 0.14f) else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_scale",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size),
    ) {
        if (isSpeaking) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(ImperialGold.copy(alpha = 0.28f))
                    .border(2.dp, ChampagneGold, CircleShape)
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(Brush.linearGradient(colors))
                .border(
                    width = if (isHost || isSpeaking) 2.5.dp else 1.5.dp,
                    brush = Brush.linearGradient(
                        if (isHost || isSpeaking) listOf(ChampagneGold, ImperialGold)
                        else listOf(OrchidGlow.copy(alpha = 0.7f), ImperialGold.copy(alpha = 0.5f))
                    ),
                    shape = CircleShape,
                ),
        ) {
            if (avatarUrl.isNotBlank()) {
                AsyncImage(
                    model = avatarUrl,
                    contentDescription = stringResource(R.string.cd_user_avatar),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = stringResource(R.string.cd_user_avatar),
                    tint = VelvetMidnight,
                    modifier = Modifier.size(size * 0.52f),
                )
            }
        }
    }
}

@Composable
fun CoinBadge(
    balance: Long,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = ElevatedVioletCard,
        border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.55f)),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.MonetizationOn,
                contentDescription = null,
                tint = ImperialGold,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = balance.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = ChampagneGold,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
fun LevelBadge(
    level: Long,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = DeepRoyalPurple,
        border = BorderStroke(1.dp, ImperialGold.copy(alpha = 0.65f)),
        modifier = modifier,
    ) {
        Text(
            text = "المستوى $level",
            style = MaterialTheme.typography.labelSmall,
            color = ChampagneGold,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun GiftIconBadge(
    giftCode: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val (icon, gradient) = giftVisualStyle(giftCode)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(gradient))
            .border(1.dp, ChampagneGold.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size * 0.56f),
        )
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = DeepPlumContainer.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, OrchidGlow.copy(alpha = 0.25f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(28.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(ElevatedVioletCard)
                    .border(1.5.dp, ImperialGold.copy(alpha = 0.5f), CircleShape),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ImperialGold,
                    modifier = Modifier.size(32.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ImperialGold,
                        contentColor = VelvetMidnight,
                    ),
                ) {
                    Text(text = actionLabel, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
