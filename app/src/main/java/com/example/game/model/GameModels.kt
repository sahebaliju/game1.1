package com.example.game.model

enum class GameState {
    MENU,
    PLAYING,
    PAUSED,
    GAME_OVER
}

enum class SubMenu {
    NONE,
    CHARACTERS,
    SETTINGS,
    ACHIEVEMENTS
}

enum class TrackBiome(val displayName: String) {
    ANCIENT_JUNGLE("Ancient Jungle"),
    TEMPLE_RUINS("Temple Ruins"),
    STONE_BRIDGE("Stone Gorge Bridge"),
    CAVE("Obsidian Cavern"),
    WATER_CROSSING("Sunken Water Crossing"),
    BROKEN_TEMPLE("Shattered Sanctum"),
    CLIFF("Highland Cliffside"),
    UNDERGROUND_PASSAGE("Underground Passage"),
    ANCIENT_GATE("Sun Gate Avenue"),
    FOREST_PATH("Emerald Forest Path"),
    RUINED_CITY("Forgotten City"),
    MOUNTAIN_TEMPLE("Mountain Shrine"),
    SLIGHT_CURVE("Sunlit Winding Path"),
    LEFT_TURN("Serpent Left Bend"),
    RIGHT_TURN("Canyon Right Bend")
}

enum class ObstacleType {
    // LOW (require JUMP)
    FALLEN_LOG,
    SMALL_WALL,
    LOW_ROCK,
    SPIKED_BARRICADE,

    // HIGH (require SLIDE)
    HANGING_BARRIER,
    OVERHEAD_BEAM,

    // LANE (require LANE SWITCH)
    STONE_BLOCK,
    TREE_TRUNK,
    TEMPLE_PILLAR,
    LARGE_GATE,

    // SPECIAL
    FIRE_TRAP,
    MOVING_SENTINEL,
    ROLLING_ROCK,
    COLLAPSING_BRIDGE,
    SWINGING_PENDULUM,
    WATER_HAZARD
}

enum class LaneAction {
    OPEN,
    JUMP_ONLY,
    SLIDE_ONLY,
    BLOCKED
}

enum class PowerUpType(
    val title: String,
    val baseDurationSec: Float,
    val accentHex: Long
) {
    COIN_MAGNET("Magnet", 10.0f, 0xFF3FD2FF),
    SHIELD("Shield", 14.0f, 0xFF2FD388),
    SCORE_MULTIPLIER("Multiplier", 11.0f, 0xFFA86BFF),
    SPEED_BOOST("Speed Boost", 6.5f, 0xFFFF7A2F),
    COIN_BOOST("Coin Boost", 11.0f, 0xFFF4B942)
}

enum class CoinPattern {
    STRAIGHT_LINE,
    ZIGZAG,
    CURVED,
    JUMP_TRAIL,
    LANE_SWITCH_TRAIL,
    SPIRAL_SEQUENCE
}

enum class PlayerAnimState {
    IDLE,
    RUN,
    JUMP,
    FALL,
    LANDING,
    SLIDE,
    HIT,
    DEATH
}

enum class GraphicsQuality(
    val label: String,
    val maxParticles: Int,
    val drawSegments: Int,
    val shaderQuality: Int,
    val denseFoliage: Boolean
) {
    LOW("Low", 75, 9, 0, false),
    MEDIUM("Medium", 150, 12, 1, true),
    HIGH("High", 260, 15, 2, true)
}

data class CharacterSkin(
    val id: String,
    val name: String,
    val title: String,
    val description: String,
    val costCoins: Int,
    val tunicColor: Int,
    val accentColor: Int,
    val skinTone: Int,
    val hairOrHelmColor: Int,
    val capeColor: Int,
    val bonusScoreMult: Int = 0,
    val coinMultiplier: Int = 1,
    val powerDurationBoost: Float = 1.0f,
    val startsWithShield: Boolean = false,
    val magnetAuraRange: Float = 0f,
    val powerRating: Int = 2,
    val powerPerks: List<String> = listOf("Balanced Agility")
)

object CharacterCatalog {
    val skins = listOf(
        CharacterSkin(
            id = "kaelen",
            name = "Kaelen Vance",
            title = "Relic Pathfinder",
            description = "Agile explorer in weathered sandstone tunic with a crimson scarf.",
            costCoins = 0,
            tunicColor = 0xFFD2A874.toInt(),
            accentColor = 0xFFD94A38.toInt(),
            skinTone = 0xFFE0A982.toInt(),
            hairOrHelmColor = 0xFF3B281E.toInt(),
            capeColor = 0xFFB83B2E.toInt(),
            powerRating = 2,
            powerPerks = listOf("Standard 1x Coins", "Balanced Speed")
        ),
        CharacterSkin(
            id = "lyra",
            name = "Lyra Sunweaver",
            title = "Jade Mystic",
            description = "Temple scholar clad in emerald jade silk and enchanted gold trim.",
            costCoins = 150,
            tunicColor = 0xFF1F7A5C.toInt(),
            accentColor = 0xFFF4B942.toInt(),
            skinTone = 0xFFC98B64.toInt(),
            hairOrHelmColor = 0xFF1D1A24.toInt(),
            capeColor = 0xFF2FD388.toInt(),
            powerDurationBoost = 1.20f,
            powerRating = 3,
            powerPerks = listOf("+20% Power Duration")
        ),
        CharacterSkin(
            id = "thorne",
            name = "Thorne Ironstride",
            title = "Obsidian Vanguard",
            description = "Armored treasure hunter wearing forged slate plates and cobalt mantle.",
            costCoins = 350,
            tunicColor = 0xFF34414F.toInt(),
            accentColor = 0xFF3FD2FF.toInt(),
            skinTone = 0xFFD99E78.toInt(),
            hairOrHelmColor = 0xFF5A6876.toInt(),
            capeColor = 0xFF2874B8.toInt(),
            powerDurationBoost = 1.25f,
            startsWithShield = true,
            powerRating = 4,
            powerPerks = listOf("Starts With Shield", "+25% Power Duration")
        ),
        CharacterSkin(
            id = "jisan",
            name = "Jisan",
            title = "Royal Sunblade",
            description = "Legendary warrior-explorer in royal obsidian & crimson armor with gilded crest and radiant cloak.",
            costCoins = 500,
            tunicColor = 0xFF1D263B.toInt(),
            accentColor = 0xFFFFC947.toInt(),
            skinTone = 0xFFDCA178.toInt(),
            hairOrHelmColor = 0xFF151922.toInt(),
            capeColor = 0xFFD92B3A.toInt(),
            bonusScoreMult = 1,
            coinMultiplier = 2,
            powerDurationBoost = 1.60f,
            startsWithShield = true,
            magnetAuraRange = 4.2f,
            powerRating = 5,
            powerPerks = listOf(
                "2x Coin Value",
                "2x Base Score",
                "Starts With Shield",
                "Coin Magnet Aura",
                "+60% Power Duration"
            )
        ),
        CharacterSkin(
            id = "aurelia",
            name = "Aurelia Dawn",
            title = "Solar Sovereign",
            description = "Radiant guardian-breaker in ivory regalia, ember cloak, and sun crown.",
            costCoins = 750,
            tunicColor = 0xFFF2EAD7.toInt(),
            accentColor = 0xFFFF8833.toInt(),
            skinTone = 0xFF8C5638.toInt(),
            hairOrHelmColor = 0xFFF4B942.toInt(),
            capeColor = 0xFFE8522A.toInt(),
            bonusScoreMult = 1,
            powerDurationBoost = 1.35f,
            magnetAuraRange = 2.6f,
            powerRating = 4,
            powerPerks = listOf("2x Base Score", "+35% Power Duration", "Light Coin Aura")
        )
    )

    fun byId(id: String): CharacterSkin = skins.firstOrNull { it.id == id } ?: skins.first()
}

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val rewardCoins: Int,
    val targetValue: Int,
    val type: AchievementType
)

enum class AchievementType {
    TOTAL_RUNS,
    TOTAL_COINS,
    SINGLE_RUN_DISTANCE,
    TOTAL_DISTANCE,
    MAX_SPEED_MPS,
    SURVIVE_SECONDS,
    POWERUPS_USED
}

object AchievementCatalog {
    val all = listOf(
        AchievementDef("first_run", "First Run", "Complete your first expedition into the ruins", 50, 1, AchievementType.TOTAL_RUNS),
        AchievementDef("coin_collector", "Coin Collector", "Collect 100 total coins across runs", 75, 100, AchievementType.TOTAL_COINS),
        AchievementDef("temple_strider", "Temple Strider", "Run 1,000 meters in a single expedition", 100, 1000, AchievementType.SINGLE_RUN_DISTANCE),
        AchievementDef("speed_demon", "Speed Demon", "Reach maximum running speed (34 m/s)", 120, 34, AchievementType.MAX_SPEED_MPS),
        AchievementDef("power_collector", "Arcane Collector", "Use 10 power-ups across expeditions", 90, 10, AchievementType.POWERUPS_USED),
        AchievementDef("treasure_hunter", "Treasure Hunter", "Collect 500 total coins across runs", 200, 500, AchievementType.TOTAL_COINS),
        AchievementDef("long_run", "Long Run", "Travel 5,000 meters total distance", 250, 5000, AchievementType.TOTAL_DISTANCE),
        AchievementDef("survivor", "Survivor", "Survive for 10 minutes (600s) in a single run", 400, 600, AchievementType.SURVIVE_SECONDS)
    )
}

data class GameSettings(
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val sfxVolume: Float = 0.85f,
    val musicVolume: Float = 0.70f,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val recommendedQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val sensitivity: Float = 1.0f,
    val showTouchButtons: Boolean = true
)

data class ActivePowerUpUi(
    val type: PowerUpType,
    val remainingSec: Float,
    val totalSec: Float
)

data class HudState(
    val gameState: GameState = GameState.MENU,
    val subMenu: SubMenu = SubMenu.NONE,
    val score: Long = 0L,
    val distanceMeters: Int = 0,
    val runCoins: Int = 0,
    val bestScore: Long = 0L,
    val totalCoins: Int = 0,
    val speedMps: Float = 14.0f,
    val scoreMultiplier: Int = 1,
    val maxMultiplierInRun: Int = 1,
    val activePowerUps: List<ActivePowerUpUi> = emptyList(),
    val guardianProximity: Float = 0f,
    val deathReason: String = "",
    val isNewBest: Boolean = false,
    val bannerMessage: String = "",
    val achievementToast: String = "",
    val biomeName: String = TrackBiome.ANCIENT_JUNGLE.displayName,
    val selectedSkinId: String = "kaelen",
    val unlockedSkinIds: Set<String> = setOf("kaelen"),
    val unlockedAchievementIds: Set<String> = emptySet(),
    val totalDistanceAllTime: Long = 0L,
    val totalPowerUpsUsed: Int = 0,
    val totalRuns: Int = 0,
    val settings: GameSettings = GameSettings()
)
