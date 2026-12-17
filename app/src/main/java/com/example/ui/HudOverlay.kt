package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Attractions
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.game.model.ActivePowerUpUi
import com.example.game.model.HudState
import com.example.game.model.PowerUpType
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.JadeEmerald
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SandstoneText
import com.example.ui.theme.StoneBorder
import com.example.ui.theme.TempleGold
import com.example.ui.theme.TempleGoldBright
import com.example.ui.theme.TorchAmber

@Composable
fun GameplayHud(
    hud: HudState,
    onPause: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onJump: () -> Unit,
    onSlide: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        if (hud.guardianProximity > 0.45f) {
            val alpha = ((hud.guardianProximity - 0.45f) / 0.55f * 0.45f).coerceIn(0f, 0.45f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.Transparent, CrimsonDanger.copy(alpha = alpha))
                        )
                    )
            )
        }

        // Top HUD Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // TOP LEFT: Score + Multiplier
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ObsidianSurface.copy(alpha = 0.84f),
                border = BorderStroke(1.dp, TempleGold.copy(alpha = 0.45f)),
                tonalElevation = 4.dp
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "SCORE",
                            style = MaterialTheme.typography.labelSmall,
                            color = TempleGold
                        )
                        if (hud.scoreMultiplier > 1) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFA86BFF))
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "${hud.scoreMultiplier}X",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                    Text(
                        text = formatNumber(hud.score),
                        style = MaterialTheme.typography.headlineMedium,
                        color = SandstoneText
                    )
                }
            }

            // TOP CENTER: Distance + Biome + Guardian Alert
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianSurface.copy(alpha = 0.84f),
                    border = BorderStroke(1.dp, StoneBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${hud.distanceMeters} m",
                            style = MaterialTheme.typography.titleLarge,
                            color = TempleGoldBright
                        )
                        Text(
                            text = hud.biomeName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (hud.guardianProximity > 0.55f) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = CrimsonDanger.copy(alpha = 0.92f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = "Guardian close",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "WARDEN CLOSE",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // TOP RIGHT: Coins + Pause Button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianSurface.copy(alpha = 0.84f),
                    border = BorderStroke(1.dp, TempleGold.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MonetizationOn,
                            contentDescription = "Coins collected",
                            tint = TempleGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "${hud.runCoins}",
                            style = MaterialTheme.typography.titleMedium,
                            color = SandstoneText
                        )
                    }
                }

                FilledIconButton(
                    onClick = onPause,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .testTag("pause_button"),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = ObsidianCard.copy(alpha = 0.9f),
                        contentColor = TempleGoldBright
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Pause,
                        contentDescription = "Pause game"
                    )
                }
            }
        }

        // Active Power-Up Timers
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 14.dp, top = 92.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            hud.activePowerUps.forEach { powerUp ->
                PowerUpChip(powerUp)
            }
        }

        // Action Banner
        AnimatedVisibility(
            visible = hud.bannerMessage.isNotBlank(),
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 112.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = ObsidianCard.copy(alpha = 0.92f),
                border = BorderStroke(1.5.dp, TorchAmber)
            ) {
                Text(
                    text = hud.bannerMessage,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = TempleGoldBright,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                )
            }
        }

        // Achievement Unlock Toast
        AnimatedVisibility(
            visible = hud.achievementToast.isNotBlank(),
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 66.dp)
        ) {
            AchievementUnlockToast(title = hud.achievementToast)
        }

        // Optional Large Touch Controls
        if (hud.settings.showTouchButtons) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TouchControlButton(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDesc = "Move left",
                        tag = "touch_left_button",
                        onClick = onMoveLeft
                    )
                    TouchControlButton(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDesc = "Move right",
                        tag = "touch_right_button",
                        onClick = onMoveRight
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TouchControlButton(
                        icon = Icons.Filled.KeyboardArrowDown,
                        contentDesc = "Slide",
                        tag = "touch_slide_button",
                        onClick = onSlide
                    )
                    TouchControlButton(
                        icon = Icons.Filled.KeyboardArrowUp,
                        contentDesc = "Jump",
                        tag = "touch_jump_button",
                        onClick = onJump
                    )
                }
            }
        }
    }
}

@Composable
fun AchievementUnlockToast(title: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianCard.copy(alpha = 0.96f),
        border = BorderStroke(1.5.dp, JadeEmerald)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = "Achievement unlocked",
                tint = TempleGold,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text("ACHIEVEMENT UNLOCKED", style = MaterialTheme.typography.labelSmall, color = JadeEmerald)
                Text(title, style = MaterialTheme.typography.titleMedium, color = SandstoneText)
            }
        }
    }
}

@Composable
private fun PowerUpChip(item: ActivePowerUpUi) {
    val accent = Color(item.type.accentHex)
    val frac = (item.remainingSec / item.totalSec).coerceIn(0f, 1f)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ObsidianSurface.copy(alpha = 0.86f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .width(156.dp)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = powerUpIcon(item.type),
                    contentDescription = item.type.title,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = item.type.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = SandstoneText,
                        maxLines = 1
                    )
                    Text(
                        text = "${item.remainingSec.toInt() + 1}s",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { frac },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = accent,
                    trackColor = StoneBorder
                )
            }
        }
    }
}

@Composable
private fun TouchControlButton(
    icon: ImageVector,
    contentDesc: String,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = ObsidianSurface.copy(alpha = 0.80f),
        border = BorderStroke(1.5.dp, TempleGold.copy(alpha = 0.60f)),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(62.dp)
            .testTag(tag)
            .pointerInput(onClick) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onClick()
                }
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = TempleGoldBright,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

fun powerUpIcon(type: PowerUpType): ImageVector = when (type) {
    PowerUpType.COIN_MAGNET -> Icons.Filled.Attractions
    PowerUpType.SHIELD -> Icons.Filled.Shield
    PowerUpType.SCORE_MULTIPLIER -> Icons.Filled.Star
    PowerUpType.SPEED_BOOST -> Icons.Filled.Bolt
    PowerUpType.COIN_BOOST -> Icons.Filled.MonetizationOn
}

fun formatNumber(value: Long): String {
    return "%,d".format(value)
}
