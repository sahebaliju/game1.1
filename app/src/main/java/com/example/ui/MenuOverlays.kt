package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.AchievementCatalog
import com.example.game.model.CharacterCatalog
import com.example.game.model.CharacterSkin
import com.example.game.model.GameSettings
import com.example.game.model.GraphicsQuality
import com.example.game.model.HudState
import com.example.game.model.SubMenu
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.JadeEmerald
import com.example.ui.theme.MutedStoneText
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SandstoneText
import com.example.ui.theme.StoneBorder
import com.example.ui.theme.TempleGold
import com.example.ui.theme.TempleGoldBright
import com.example.ui.theme.TorchAmber
import kotlinx.coroutines.delay

@Composable
fun StartMenuOverlay(
    hud: HudState,
    onPlay: () -> Unit,
    onOpenCharacters: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAchievements: () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ObsidianBg.copy(alpha = 0.68f),
                        Color.Transparent,
                        ObsidianBg.copy(alpha = 0.88f)
                    )
                )
            )
    ) {
        val isLandscape = maxWidth > maxHeight

        // Top Stats Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatBadge(Icons.Filled.EmojiEvents, "BEST ${formatNumber(hud.bestScore)}", SandstoneText)
            StatBadge(Icons.Filled.MonetizationOn, formatNumber(hud.totalCoins.toLong()), TempleGoldBright)
        }

        if (isLandscape) {
            // Landscape 2-column menu layout keeping center 3D scene open
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(top = 56.dp, start = 24.dp, end = 24.dp, bottom = 16.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.Start
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_relic_emblem_1797357672757),
                        contentDescription = "Relic Sprint emblem",
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .border(2.dp, TempleGold, CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("RELIC SPRINT", style = MaterialTheme.typography.displayMedium, color = TempleGoldBright)
                    Text("LOST KINGDOM", style = MaterialTheme.typography.titleLarge, color = TorchAmber)
                }

                Column(
                    modifier = Modifier.width(340.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    StartMenuActions(hud, onPlay, onOpenCharacters, onOpenAchievements, onOpenSettings)
                }
            }
        } else {
            // Portrait centered menu layout
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 72.dp, start = 20.dp, end = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_relic_emblem_1797357672757),
                    contentDescription = "Relic Sprint emblem",
                    modifier = Modifier
                        .size(70.dp)
                        .clip(CircleShape)
                        .border(2.dp, TempleGold, CircleShape),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "RELIC SPRINT",
                    style = MaterialTheme.typography.displayLarge,
                    color = TempleGoldBright,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "LOST KINGDOM",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TorchAmber,
                    textAlign = TextAlign.Center
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                StartMenuActions(hud, onPlay, onOpenCharacters, onOpenAchievements, onOpenSettings)
            }
        }
    }
}

@Composable
private fun StatBadge(icon: ImageVector, label: String, textColor: Color) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianSurface.copy(alpha = 0.86f),
        border = BorderStroke(1.dp, TempleGold.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = TempleGold, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = label, style = MaterialTheme.typography.labelLarge, color = textColor)
        }
    }
}

@Composable
private fun StartMenuActions(
    hud: HudState,
    onPlay: () -> Unit,
    onOpenCharacters: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val activeSkin = CharacterCatalog.byId(hud.selectedSkinId)
    Text(
        text = "Explorer: ${activeSkin.name} • ${activeSkin.title}",
        style = MaterialTheme.typography.bodyMedium,
        color = SandstoneText.copy(alpha = 0.92f)
    )
    if (activeSkin.powerPerks.isNotEmpty()) {
        Text(
            text = activeSkin.powerPerks.take(2).joinToString(" • "),
            style = MaterialTheme.typography.labelSmall,
            color = Color(activeSkin.accentColor)
        )
    }
    Spacer(modifier = Modifier.height(10.dp))

    Button(
        onClick = onPlay,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .testTag("play_button"),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = TempleGold, contentColor = ObsidianBg)
    ) {
        Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(26.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = "PLAY", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
    }

    Spacer(modifier = Modifier.height(10.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SecondaryMenuButton(Icons.Filled.Person, "Characters", "characters_button", Modifier.weight(1f), onOpenCharacters)
        SecondaryMenuButton(Icons.Filled.EmojiEvents, "Achievements", "achievements_button", Modifier.weight(1f), onOpenAchievements)
        SecondaryMenuButton(Icons.Filled.Settings, "Settings", "settings_button", Modifier.weight(1f), onOpenSettings)
    }

    Spacer(modifier = Modifier.height(10.dp))
    Text(
        text = "Swipe or WASD / Arrows • Space Jump • P Pause",
        style = MaterialTheme.typography.bodyMedium,
        color = MutedStoneText,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun SecondaryMenuButton(
    icon: ImageVector,
    label: String,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .height(50.dp)
            .testTag(tag),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, StoneBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = ObsidianCard.copy(alpha = 0.88f),
            contentColor = SandstoneText
        ),
        contentPadding = PaddingValues(horizontal = 6.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = TempleGold, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
fun PauseMenuOverlay(
    hud: HudState,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onOpenSettings: () -> Unit,
    onMainMenu: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.74f))
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth(0.92f),
            shape = RoundedCornerShape(22.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.5.dp, TempleGold.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("PAUSED", style = MaterialTheme.typography.displayMedium, color = TempleGoldBright)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${formatNumber(hud.score)} pts  •  ${hud.distanceMeters} m  •  ${hud.runCoins} coins",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedStoneText
                )
                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onResume,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("resume_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TempleGold, contentColor = ObsidianBg)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("RESUME", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onRestart,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("restart_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, StoneBorder)
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = TempleGold)
                    Spacer(Modifier.width(8.dp))
                    Text("RESTART", color = SandstoneText)
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_settings_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, StoneBorder)
                ) {
                    Icon(Icons.Filled.Settings, contentDescription = null, tint = TempleGold)
                    Spacer(Modifier.width(8.dp))
                    Text("SETTINGS", color = SandstoneText)
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onMainMenu,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("main_menu_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, StoneBorder)
                ) {
                    Icon(Icons.Filled.Home, contentDescription = null, tint = MutedStoneText)
                    Spacer(Modifier.width(8.dp))
                    Text("MAIN MENU", color = SandstoneText)
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    FilterChip(
                        selected = hud.settings.soundEnabled,
                        onClick = onToggleSound,
                        label = { Text("SFX") },
                        leadingIcon = { Icon(Icons.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = hud.settings.musicEnabled,
                        onClick = onToggleMusic,
                        label = { Text("Music") },
                        leadingIcon = { Icon(Icons.Filled.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }
        }
    }
}

@Composable
fun GameOverOverlay(
    hud: HudState,
    onRestart: () -> Unit,
    onMainMenu: () -> Unit
) {
    // Animate stats counting up smoothly + guard against accidental post-swipe taps
    val countAnim = remember { Animatable(0f) }
    var buttonsEnabled by remember { mutableStateOf(false) }

    LaunchedEffect(hud.score, hud.distanceMeters) {
        buttonsEnabled = false
        countAnim.snapTo(0f)
        countAnim.animateTo(1f, animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        delay(420L)
        buttonsEnabled = true
    }

    val p = countAnim.value
    val shownScore = (hud.score * p).toLong()
    val shownDist = (hud.distanceMeters * p).toInt()
    val shownCoins = (hud.runCoins * p).toInt()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg.copy(alpha = 0.78f))
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedVisibility(
                visible = hud.achievementToast.isNotBlank(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Column {
                    AchievementUnlockToast(title = hud.achievementToast)
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            Surface(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth(0.92f),
                shape = RoundedCornerShape(24.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.5.dp, CrimsonDanger.copy(alpha = 0.65f))
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (hud.isNewBest) {
                        Surface(shape = RoundedCornerShape(999.dp), color = TempleGold) {
                            Text(
                                text = "NEW BEST RECORD!",
                                style = MaterialTheme.typography.labelLarge,
                                color = ObsidianBg,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    Text(
                        text = "GAME OVER",
                        style = MaterialTheme.typography.displayMedium,
                        color = CrimsonDanger,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = hud.deathReason.ifBlank { "Caught by the Obsidian Warden" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedStoneText,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, StoneBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("SCORE", style = MaterialTheme.typography.labelSmall, color = TempleGold)
                            Text(
                                text = formatNumber(shownScore),
                                style = MaterialTheme.typography.displayMedium,
                                color = SandstoneText
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                StatCol("BEST", formatNumber(hud.bestScore))
                                StatCol("DISTANCE", "$shownDist m")
                                StatCol("COINS", "+$shownCoins")
                                StatCol("MAX MULT", "${hud.maxMultiplierInRun}x")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = onRestart,
                        enabled = buttonsEnabled,
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("gameover_restart_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = TempleGold, contentColor = ObsidianBg)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("RESTART", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onMainMenu,
                        enabled = buttonsEnabled,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("gameover_menu_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, StoneBorder)
                    ) {
                        Icon(Icons.Filled.Home, contentDescription = null, tint = MutedStoneText)
                        Spacer(Modifier.width(8.dp))
                        Text("MAIN MENU", color = SandstoneText)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCol(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MutedStoneText)
        Spacer(modifier = Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, color = TempleGoldBright)
    }
}

@Composable
fun SubMenuScreen(
    hud: HudState,
    onClose: () -> Unit,
    onSelectCharacter: (String) -> Unit,
    onPreviewCharacter: (String) -> Unit = {},
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit
) {
    val isCharInspect = hud.subMenu == SubMenu.CHARACTERS
    var previewSkinId by remember(hud.subMenu, hud.selectedSkinId) { mutableStateOf(hud.selectedSkinId) }
    val previewSkin = CharacterCatalog.byId(previewSkinId)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (isCharInspect) {
                    Brush.verticalGradient(
                        listOf(
                            ObsidianBg.copy(alpha = 0.50f),
                            ObsidianBg.copy(alpha = 0.22f),
                            ObsidianBg.copy(alpha = 0.92f)
                        )
                    )
                } else {
                    Brush.verticalGradient(listOf(ObsidianBg.copy(alpha = 0.90f), ObsidianBg.copy(alpha = 0.94f)))
                }
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("submenu_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TempleGoldBright)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = when (hud.subMenu) {
                            SubMenu.CHARACTERS -> "CHARACTER SELECTOR"
                            SubMenu.SETTINGS -> "SETTINGS"
                            SubMenu.ACHIEVEMENTS -> "ACHIEVEMENTS"
                            SubMenu.NONE -> ""
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = TempleGoldBright
                    )
                }

                StatBadge(Icons.Filled.MonetizationOn, formatNumber(hud.totalCoins.toLong()), SandstoneText)
            }

            if (isCharInspect) {
                Spacer(modifier = Modifier.height(106.dp))
                // Compact floating 3D turntable nameplate right below hero
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = ObsidianSurface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, Color(previewSkin.accentColor).copy(alpha = 0.7f)),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${previewSkin.name} • ${previewSkin.title}",
                            style = MaterialTheme.typography.labelLarge,
                            color = SandstoneText
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            repeat(5) { idx ->
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = if (idx < previewSkin.powerRating) TempleGoldBright else StoneBorder,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            } else {
                Spacer(modifier = Modifier.height(12.dp))
            }

            when (hud.subMenu) {
                SubMenu.CHARACTERS -> CharactersContent(
                    hud = hud,
                    previewSkinId = previewSkinId,
                    onSelectOrPreview = { skinId ->
                        previewSkinId = skinId
                        val skin = CharacterCatalog.byId(skinId)
                        val unlocked = skinId in hud.unlockedSkinIds
                        val canAfford = hud.totalCoins >= skin.costCoins
                        if (unlocked || canAfford) {
                            onSelectCharacter(skinId)
                        } else {
                            onPreviewCharacter(skinId)
                        }
                    },
                    onActionClick = { skinId ->
                        previewSkinId = skinId
                        onSelectCharacter(skinId)
                    }
                )
                SubMenu.SETTINGS -> SettingsContent(hud.settings, onUpdateSettings)
                SubMenu.ACHIEVEMENTS -> AchievementsContent(hud)
                SubMenu.NONE -> {}
            }
        }
    }
}

@Composable
private fun CharactersContent(
    hud: HudState,
    previewSkinId: String,
    onSelectOrPreview: (String) -> Unit,
    onActionClick: (String) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        modifier = Modifier.fillMaxHeight()
    ) {
        items(CharacterCatalog.skins, key = { it.id }) { skin ->
            val unlocked = skin.id in hud.unlockedSkinIds
            val selected = skin.id == hud.selectedSkinId
            val previewing = skin.id == previewSkinId
            val canAfford = hud.totalCoins >= skin.costCoins
            CharacterCard(
                skin = skin,
                unlocked = unlocked,
                selected = selected,
                previewing = previewing,
                canAfford = canAfford,
                totalCoins = hud.totalCoins,
                onCardClick = { onSelectOrPreview(skin.id) },
                onActionClick = { onActionClick(skin.id) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CharacterCard(
    skin: CharacterSkin,
    unlocked: Boolean,
    selected: Boolean,
    previewing: Boolean,
    canAfford: Boolean,
    totalCoins: Int,
    onCardClick: () -> Unit,
    onActionClick: () -> Unit
) {
    val isJisan = skin.id == "jisan"
    val borderCol = when {
        selected -> TempleGold
        previewing -> Color(skin.accentColor)
        isJisan -> Color(skin.accentColor).copy(alpha = 0.65f)
        else -> StoneBorder
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = (if (selected || previewing) ObsidianCard else ObsidianSurface).copy(alpha = 0.92f),
        border = BorderStroke(if (selected || previewing || isJisan) 1.8.dp else 1.dp, borderCol),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick)
            .testTag("character_card_${skin.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(skin.tunicColor), Color(skin.capeColor).copy(alpha = 0.85f))
                            )
                        )
                        .border(2.dp, Color(skin.accentColor), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = skin.name.take(1),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(skin.accentColor)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(skin.name, style = MaterialTheme.typography.titleMedium, color = SandstoneText)
                        if (isJisan) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(skin.accentColor).copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, Color(skin.accentColor))
                            ) {
                                Text(
                                    text = "SUPER HERO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TempleGoldBright,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(skin.title, style = MaterialTheme.typography.labelSmall, color = Color(skin.accentColor))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            repeat(5) { idx ->
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = if (idx < skin.powerRating) TempleGoldBright else StoneBorder,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(skin.description, style = MaterialTheme.typography.bodySmall, color = MutedStoneText)
                }
                Spacer(modifier = Modifier.width(10.dp))
                when {
                    selected -> Icon(Icons.Filled.CheckCircle, contentDescription = "Equipped", tint = JadeEmerald, modifier = Modifier.size(28.dp))
                    unlocked -> Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianCard,
                        border = BorderStroke(1.dp, TempleGold),
                        modifier = Modifier.clickable(onClick = onActionClick)
                    ) {
                        Text("EQUIP", style = MaterialTheme.typography.labelLarge, color = TempleGoldBright, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                    }
                    else -> Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (canAfford) TempleGold else StoneBorder.copy(alpha = 0.55f),
                        modifier = Modifier.clickable(onClick = onActionClick)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (canAfford) Icons.Filled.MonetizationOn else Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = if (canAfford) ObsidianBg else MutedStoneText,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (canAfford) "BUY ${skin.costCoins}" else "${skin.costCoins}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (canAfford) ObsidianBg else MutedStoneText
                                )
                            }
                            if (!canAfford) {
                                val need = (skin.costCoins - totalCoins).coerceAtLeast(0)
                                Text(
                                    text = "Need $need",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedStoneText
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                skin.powerPerks.forEach { perk ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isJisan) Color(skin.accentColor).copy(alpha = 0.14f) else ObsidianBg.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, if (isJisan) Color(skin.accentColor).copy(alpha = 0.55f) else StoneBorder)
                    ) {
                        Text(
                            text = perk,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isJisan) TempleGoldBright else SandstoneText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsContent(
    settings: GameSettings,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            SettingsCard("Audio & Volumes") {
                SettingToggleRow("Sound Effects (SFX)", settings.soundEnabled) { on ->
                    onUpdateSettings { it.copy(soundEnabled = on) }
                }
                Text("SFX Volume (${(settings.sfxVolume * 100).toInt()}%)", style = MaterialTheme.typography.bodyMedium, color = MutedStoneText)
                Slider(
                    value = settings.sfxVolume,
                    enabled = settings.soundEnabled,
                    onValueChange = { v -> onUpdateSettings { it.copy(sfxVolume = v) } },
                    colors = SliderDefaults.colors(thumbColor = TempleGold, activeTrackColor = TempleGold)
                )
                Spacer(modifier = Modifier.height(6.dp))
                SettingToggleRow("Background Music", settings.musicEnabled) { on ->
                    onUpdateSettings { it.copy(musicEnabled = on) }
                }
                Text("Music Volume (${(settings.musicVolume * 100).toInt()}%)", style = MaterialTheme.typography.bodyMedium, color = MutedStoneText)
                Slider(
                    value = settings.musicVolume,
                    enabled = settings.musicEnabled,
                    onValueChange = { v -> onUpdateSettings { it.copy(musicVolume = v) } },
                    colors = SliderDefaults.colors(thumbColor = TempleGold, activeTrackColor = TempleGold)
                )
            }
        }

        item {
            SettingsCard("Graphics & Controls") {
                Text(
                    text = "Graphics Quality (Recommended: ${settings.recommendedQuality.label})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SandstoneText
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GraphicsQuality.entries.forEach { q ->
                        FilterChip(
                            selected = settings.graphicsQuality == q,
                            onClick = { onUpdateSettings { it.copy(graphicsQuality = q) } },
                            label = {
                                Text(if (q == settings.recommendedQuality) "${q.label} ★" else q.label)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TempleGold,
                                selectedLabelColor = ObsidianBg
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("Swipe Sensitivity (${String.format("%.1fx", settings.sensitivity)})", style = MaterialTheme.typography.bodyMedium, color = SandstoneText)
                Slider(
                    value = settings.sensitivity,
                    onValueChange = { v -> onUpdateSettings { it.copy(sensitivity = v) } },
                    valueRange = 0.6f..1.8f,
                    colors = SliderDefaults.colors(thumbColor = TempleGold, activeTrackColor = TempleGold)
                )
                SettingToggleRow("On-Screen Touch Buttons", settings.showTouchButtons) { on ->
                    onUpdateSettings { it.copy(showTouchButtons = on) }
                }
            }
        }

        item {
            SettingsCard("Controls Guide") {
                ControlLine("Mobile Touch", "Swipe Left / Right / Up / Down anywhere, or enable On-Screen Touch Buttons above.")
                Spacer(modifier = Modifier.height(6.dp))
                ControlLine("Keyboard", "A / Left = Move Left • D / Right = Move Right • W / Up / Space = Jump • S / Down = Slide / Fast-Fall • P / Esc = Pause")
            }
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, StoneBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = TempleGold)
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SettingToggleRow(label: String, checked: Boolean, onChanged: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = SandstoneText)
        Switch(
            checked = checked,
            onCheckedChange = onChanged,
            colors = SwitchDefaults.colors(checkedThumbColor = ObsidianBg, checkedTrackColor = TempleGold)
        )
    }
}

@Composable
private fun ControlLine(heading: String, detail: String) {
    Column {
        Text(heading, style = MaterialTheme.typography.labelLarge, color = TempleGoldBright)
        Text(detail, style = MaterialTheme.typography.bodyMedium, color = MutedStoneText)
    }
}

@Composable
private fun AchievementsContent(hud: HudState) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ObsidianCard,
                border = BorderStroke(1.dp, TempleGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatCol("RUNS", "${hud.totalRuns}")
                    StatCol("TOTAL DIST", "${hud.totalDistanceAllTime} m")
                    StatCol("POWER-UPS", "${hud.totalPowerUpsUsed}")
                }
            }
        }

        items(AchievementCatalog.all, key = { it.id }) { ach ->
            val unlocked = ach.id in hud.unlockedAchievementIds
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, if (unlocked) JadeEmerald else StoneBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (unlocked) Icons.Filled.CheckCircle else Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = if (unlocked) JadeEmerald else MutedStoneText,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ach.title, style = MaterialTheme.typography.titleMedium, color = SandstoneText)
                        Text(ach.description, style = MaterialTheme.typography.bodyMedium, color = MutedStoneText)
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (unlocked) JadeEmerald.copy(alpha = 0.2f) else ObsidianCard
                    ) {
                        Text(
                            text = if (unlocked) "DONE" else "+${ach.rewardCoins}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (unlocked) JadeEmerald else TempleGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}
