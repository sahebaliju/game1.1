package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.game.audio.SoundEngine
import com.example.game.data.SaveRepository
import com.example.game.engine.GameEngine
import com.example.game.engine.GameProgressListener
import com.example.game.engine.TempleGLRenderer
import com.example.game.model.GameSettings
import com.example.game.model.GameState
import com.example.game.model.HudState
import com.example.game.model.SubMenu
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentLinkedQueue

class RelicSprintViewModel(application: Application) : AndroidViewModel(application), GameProgressListener {

    private val saveRepo = SaveRepository(application)
    val soundEngine = SoundEngine()

    private val inputQueue = ConcurrentLinkedQueue<() -> Unit>()
    private var subMenuState = SubMenu.NONE
    private var hudSyncAccum = 0f

    val engine: GameEngine = GameEngine(
        audioListener = soundEngine,
        progressListener = this
    )

    val renderer: TempleGLRenderer = TempleGLRenderer(engine) { dt ->
        while (true) {
            val action = inputQueue.poll() ?: break
            action()
        }
        engine.update(dt)
        hudSyncAccum += dt
        if (hudSyncAccum >= 0.045f || engine.gameState != _hudState.value.gameState) {
            hudSyncAccum = 0f
            emitHudSnapshot()
        }
    }

    private val _hudState = MutableStateFlow(HudState())
    val hudState: StateFlow<HudState> = _hudState.asStateFlow()

    init {
        val initialSave = saveRepo.saveData.value
        engine.settings = initialSave.settings
        engine.particles.setBudget(initialSave.settings.graphicsQuality.maxParticles)
        engine.updateBestScore(initialSave.bestScore)
        engine.activeSkinId = initialSave.selectedSkinId
        renderer.selectedSkinId = initialSave.selectedSkinId
        soundEngine.applySettings(initialSave.settings)
        soundEngine.setIntensity(inGameplay = false)
        soundEngine.start()
        emitHudSnapshot()
    }

    private fun emitHudSnapshot() {
        val save = saveRepo.saveData.value
        _hudState.value = engine.buildHudSnapshot(
            subMenu = subMenuState,
            totalCoins = save.totalCoins,
            selectedSkinId = save.selectedSkinId,
            unlockedSkins = save.unlockedSkinIds,
            unlockedAchievements = save.unlockedAchievementIds,
            totalDistanceAllTime = save.totalDistanceAllTime,
            totalPowerUpsUsed = save.totalPowerUpsUsed,
            totalRuns = save.totalRuns
        )
    }

    fun startRun() {
        soundEngine.onMenuClick()
        subMenuState = SubMenu.NONE
        engine.inspectCharacterMode = false
        val equipped = saveRepo.saveData.value.selectedSkinId
        engine.activeSkinId = equipped
        renderer.selectedSkinId = equipped
        val best = saveRepo.saveData.value.bestScore
        soundEngine.setIntensity(inGameplay = true)
        inputQueue.add {
            engine.startNewRun(best)
            emitHudSnapshot()
        }
    }

    fun pauseGame() {
        soundEngine.onMenuClick()
        inputQueue.add {
            engine.pauseGame()
            soundEngine.setIntensity(inGameplay = false)
            emitHudSnapshot()
        }
    }

    fun resumeGame() {
        soundEngine.onMenuClick()
        subMenuState = SubMenu.NONE
        inputQueue.add {
            engine.resumeGame()
            soundEngine.setIntensity(inGameplay = true)
            emitHudSnapshot()
        }
    }

    fun togglePause() {
        when (engine.gameState) {
            GameState.PLAYING -> pauseGame()
            GameState.PAUSED -> {
                if (subMenuState != SubMenu.NONE) closeSubMenu() else resumeGame()
            }
            else -> {}
        }
    }

    fun returnToMainMenu() {
        soundEngine.onMenuClick()
        subMenuState = SubMenu.NONE
        engine.inspectCharacterMode = false
        val best = saveRepo.saveData.value.bestScore
        soundEngine.setIntensity(inGameplay = false)
        inputQueue.add {
            engine.returnToMenu(best)
            emitHudSnapshot()
        }
    }

    fun openSubMenu(subMenu: SubMenu) {
        soundEngine.onMenuClick()
        subMenuState = subMenu
        engine.inspectCharacterMode = (subMenu == SubMenu.CHARACTERS && engine.gameState == GameState.MENU)
        emitHudSnapshot()
    }

    fun closeSubMenu() {
        soundEngine.onMenuClick()
        subMenuState = SubMenu.NONE
        engine.inspectCharacterMode = false
        val equipped = saveRepo.saveData.value.selectedSkinId
        engine.activeSkinId = equipped
        renderer.selectedSkinId = equipped
        emitHudSnapshot()
    }

    fun moveLeft() {
        inputQueue.add { engine.onMoveLeft() }
    }

    fun moveRight() {
        inputQueue.add { engine.onMoveRight() }
    }

    fun jump() {
        inputQueue.add { engine.onJump() }
    }

    fun slide() {
        inputQueue.add { engine.onSlide() }
    }

    fun previewCharacter(skinId: String) {
        soundEngine.onMenuClick()
        renderer.selectedSkinId = skinId
    }

    fun selectOrUnlockCharacter(skinId: String) {
        soundEngine.onMenuClick()
        renderer.selectedSkinId = skinId
        if (saveRepo.selectOrUnlockSkin(skinId)) {
            val equipped = saveRepo.saveData.value.selectedSkinId
            engine.activeSkinId = equipped
            renderer.selectedSkinId = equipped
            emitHudSnapshot()
        }
    }

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        saveRepo.updateSettings(transform)
        val newSettings = saveRepo.saveData.value.settings
        engine.settings = newSettings
        engine.particles.setBudget(newSettings.graphicsQuality.maxParticles)
        soundEngine.applySettings(newSettings)
        emitHudSnapshot()
    }

    fun onActivityPause() {
        if (engine.gameState == GameState.PLAYING) {
            engine.pauseGame()
            emitHudSnapshot()
        }
        soundEngine.pause()
    }

    fun onActivityResume() {
        soundEngine.resume()
    }

    override fun onPowerUpCollectedProgress() {
        val unlocked = saveRepo.recordPowerUpUsed()
        if (unlocked.isNotEmpty()) {
            engine.showAchievementToast(unlocked.first())
        }
    }

    override fun onRunFinished(
        finalScore: Long,
        distanceMeters: Int,
        coinsCollected: Int,
        durationSeconds: Int,
        maxSpeedReached: Float,
        powerUpsUsedInRun: Int
    ) {
        soundEngine.setIntensity(inGameplay = false)
        val newAchievements = saveRepo.recordRunResult(
            finalScore = finalScore,
            distanceMeters = distanceMeters,
            coinsCollected = coinsCollected,
            durationSeconds = durationSeconds,
            maxSpeedReached = maxSpeedReached
        )
        if (newAchievements.isNotEmpty()) {
            engine.showAchievementToast(newAchievements.first())
        }
        emitHudSnapshot()
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.release()
    }
}
