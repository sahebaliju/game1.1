package com.example.game.data

import android.app.ActivityManager
import android.content.Context
import android.content.SharedPreferences
import com.example.game.model.AchievementCatalog
import com.example.game.model.AchievementType
import com.example.game.model.CharacterCatalog
import com.example.game.model.GameSettings
import com.example.game.model.GraphicsQuality
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

data class SaveData(
    val bestScore: Long = 0L,
    val totalCoins: Int = 0,
    val totalDistanceAllTime: Long = 0L,
    val totalPowerUpsUsed: Int = 0,
    val totalRuns: Int = 0,
    val selectedSkinId: String = "kaelen",
    val unlockedSkinIds: Set<String> = setOf("kaelen"),
    val unlockedAchievementIds: Set<String> = emptySet(),
    val settings: GameSettings = GameSettings()
)

class SaveRepository(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("relic_sprint_save_v1", Context.MODE_PRIVATE)
    private val recommendedQuality: GraphicsQuality = detectRecommendedQuality(context)

    private val _saveData = MutableStateFlow(loadFromPrefs())
    val saveData: StateFlow<SaveData> = _saveData.asStateFlow()

    private fun detectRecommendedQuality(context: Context): GraphicsQuality {
        val cores = Runtime.getRuntime().availableProcessors()
        val memInfo = ActivityManager.MemoryInfo()
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        am?.getMemoryInfo(memInfo)
        val totalRamMb = (memInfo.totalMem / (1024L * 1024L)).toInt()
        return when {
            cores >= 6 && totalRamMb >= 3500 -> GraphicsQuality.HIGH
            cores >= 4 && totalRamMb >= 1800 -> GraphicsQuality.MEDIUM
            else -> GraphicsQuality.LOW
        }
    }

    private fun loadFromPrefs(): SaveData {
        val unlockedSkins = parseStringSet(prefs.getString("unlocked_skins", null))
            .ifEmpty { setOf("kaelen") } + "kaelen"
        val unlockedAch = parseStringSet(prefs.getString("unlocked_ach", null))

        val qualityStr = prefs.getString("graphics_quality", null)
        val quality = if (qualityStr != null) {
            runCatching { GraphicsQuality.valueOf(qualityStr) }.getOrDefault(recommendedQuality)
        } else {
            recommendedQuality
        }

        val legacyMaster = prefs.getFloat("master_volume", 0.85f)
        val settings = GameSettings(
            soundEnabled = prefs.getBoolean("sound_enabled", true),
            musicEnabled = prefs.getBoolean("music_enabled", true),
            sfxVolume = prefs.getFloat("sfx_volume", legacyMaster),
            musicVolume = prefs.getFloat("music_volume", (legacyMaster * 0.85f).coerceIn(0f, 1f)),
            graphicsQuality = quality,
            recommendedQuality = recommendedQuality,
            sensitivity = prefs.getFloat("sensitivity", 1.0f),
            showTouchButtons = prefs.getBoolean("show_touch_buttons", false)
        )

        val selected = prefs.getString("selected_skin", "kaelen") ?: "kaelen"
        return SaveData(
            bestScore = prefs.getLong("best_score", 0L),
            totalCoins = prefs.getInt("total_coins", 0),
            totalDistanceAllTime = prefs.getLong("total_distance", 0L),
            totalPowerUpsUsed = prefs.getInt("total_powerups", 0),
            totalRuns = prefs.getInt("total_runs", 0),
            selectedSkinId = if (selected in unlockedSkins) selected else "kaelen",
            unlockedSkinIds = unlockedSkins,
            unlockedAchievementIds = unlockedAch,
            settings = settings
        )
    }

    private fun persist(data: SaveData) {
        _saveData.value = data
        prefs.edit()
            .putLong("best_score", data.bestScore)
            .putInt("total_coins", data.totalCoins)
            .putLong("total_distance", data.totalDistanceAllTime)
            .putInt("total_powerups", data.totalPowerUpsUsed)
            .putInt("total_runs", data.totalRuns)
            .putString("selected_skin", data.selectedSkinId)
            .putString("unlocked_skins", JSONArray(data.unlockedSkinIds.toList()).toString())
            .putString("unlocked_ach", JSONArray(data.unlockedAchievementIds.toList()).toString())
            .putBoolean("sound_enabled", data.settings.soundEnabled)
            .putBoolean("music_enabled", data.settings.musicEnabled)
            .putFloat("sfx_volume", data.settings.sfxVolume)
            .putFloat("music_volume", data.settings.musicVolume)
            .putString("graphics_quality", data.settings.graphicsQuality.name)
            .putFloat("sensitivity", data.settings.sensitivity)
            .putBoolean("show_touch_buttons", data.settings.showTouchButtons)
            .apply()
    }

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        val cur = _saveData.value
        persist(cur.copy(settings = transform(cur.settings).copy(recommendedQuality = recommendedQuality)))
    }

    fun selectOrUnlockSkin(skinId: String): Boolean {
        val cur = _saveData.value
        val skin = CharacterCatalog.byId(skinId)
        if (skin.id in cur.unlockedSkinIds) {
            persist(cur.copy(selectedSkinId = skin.id))
            return true
        }
        if (cur.totalCoins >= skin.costCoins) {
            persist(
                cur.copy(
                    totalCoins = cur.totalCoins - skin.costCoins,
                    unlockedSkinIds = cur.unlockedSkinIds + skin.id,
                    selectedSkinId = skin.id
                )
            )
            return true
        }
        return false
    }

    fun recordPowerUpUsed(): List<String> {
        val cur = _saveData.value
        val nextPowerUps = cur.totalPowerUpsUsed + 1
        var nextCoins = cur.totalCoins
        val unlockedAch = cur.unlockedAchievementIds.toMutableSet()
        val unlockedNow = ArrayList<String>()
        for (ach in AchievementCatalog.all) {
            if (ach.id !in unlockedAch && ach.type == AchievementType.POWERUPS_USED && nextPowerUps >= ach.targetValue) {
                unlockedAch.add(ach.id)
                nextCoins += ach.rewardCoins
                unlockedNow.add(ach.title)
            }
        }
        persist(cur.copy(totalPowerUpsUsed = nextPowerUps, totalCoins = nextCoins, unlockedAchievementIds = unlockedAch))
        return unlockedNow
    }

    fun recordRunResult(
        finalScore: Long,
        distanceMeters: Int,
        coinsCollected: Int,
        durationSeconds: Int,
        maxSpeedReached: Float
    ): List<String> {
        val cur = _saveData.value
        var newCoins = cur.totalCoins + coinsCollected
        val newTotalDist = cur.totalDistanceAllTime + distanceMeters
        val newRuns = cur.totalRuns + 1
        val newBest = maxOf(cur.bestScore, finalScore)
        val unlockedAch = cur.unlockedAchievementIds.toMutableSet()
        val newlyUnlockedNames = ArrayList<String>()

        for (ach in AchievementCatalog.all) {
            if (ach.id in unlockedAch) continue
            val met = when (ach.type) {
                AchievementType.TOTAL_RUNS -> newRuns >= ach.targetValue
                AchievementType.SINGLE_RUN_DISTANCE -> distanceMeters >= ach.targetValue
                AchievementType.TOTAL_COINS -> newCoins >= ach.targetValue
                AchievementType.SURVIVE_SECONDS -> durationSeconds >= ach.targetValue
                AchievementType.POWERUPS_USED -> cur.totalPowerUpsUsed >= ach.targetValue
                AchievementType.MAX_SPEED_MPS -> maxSpeedReached >= ach.targetValue.toFloat()
                AchievementType.TOTAL_DISTANCE -> newTotalDist >= ach.targetValue.toLong()
            }
            if (met) {
                unlockedAch.add(ach.id)
                newCoins += ach.rewardCoins
                newlyUnlockedNames.add(ach.title)
            }
        }

        persist(
            cur.copy(
                bestScore = newBest,
                totalCoins = newCoins,
                totalDistanceAllTime = newTotalDist,
                totalRuns = newRuns,
                unlockedAchievementIds = unlockedAch
            )
        )
        return newlyUnlockedNames
    }

    private fun parseStringSet(jsonStr: String?): Set<String> {
        if (jsonStr.isNullOrBlank()) return emptySet()
        return runCatching {
            val arr = JSONArray(jsonStr)
            buildSet {
                for (i in 0 until arr.length()) {
                    add(arr.getString(i))
                }
            }
        }.getOrDefault(emptySet())
    }
}
