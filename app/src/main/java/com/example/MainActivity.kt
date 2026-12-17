package com.example

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.engine.TempleGLView
import com.example.game.model.GameState
import com.example.game.model.SubMenu
import com.example.ui.GameOverOverlay
import com.example.ui.GameplayHud
import com.example.ui.PauseMenuOverlay
import com.example.ui.RelicSprintViewModel
import com.example.ui.StartMenuOverlay
import com.example.ui.SubMenuScreen
import com.example.ui.theme.RelicSprintTheme

class MainActivity : ComponentActivity() {

    private val viewModel: RelicSprintViewModel by viewModels()
    private var glView: TempleGLView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            RelicSprintTheme {
                val hud by viewModel.hudState.collectAsStateWithLifecycle()
                val focusManager = LocalFocusManager.current

                LaunchedEffect(hud.gameState) {
                    if (hud.gameState == GameState.PLAYING) {
                        focusManager.clearFocus(force = true)
                    }
                }

                BackHandler(
                    enabled = hud.subMenu != SubMenu.NONE ||
                        hud.gameState == GameState.PLAYING ||
                        hud.gameState == GameState.PAUSED
                ) {
                    when {
                        hud.subMenu != SubMenu.NONE -> viewModel.closeSubMenu()
                        hud.gameState == GameState.PLAYING -> viewModel.pauseGame()
                        hud.gameState == GameState.PAUSED -> viewModel.resumeGame()
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            TempleGLView(
                                context = ctx,
                                renderer = viewModel.renderer,
                                onSwipeLeft = viewModel::moveLeft,
                                onSwipeRight = viewModel::moveRight,
                                onSwipeUp = viewModel::jump,
                                onSwipeDown = viewModel::slide,
                                sensitivityProvider = { viewModel.engine.settings.sensitivity }
                            ).also { view ->
                                glView = view
                            }
                        }
                    )

                    when (hud.gameState) {
                        GameState.MENU -> {
                            if (hud.subMenu == SubMenu.NONE) {
                                StartMenuOverlay(
                                    hud = hud,
                                    onPlay = viewModel::startRun,
                                    onOpenCharacters = { viewModel.openSubMenu(SubMenu.CHARACTERS) },
                                    onOpenSettings = { viewModel.openSubMenu(SubMenu.SETTINGS) },
                                    onOpenAchievements = { viewModel.openSubMenu(SubMenu.ACHIEVEMENTS) }
                                )
                            } else {
                                SubMenuScreen(
                                    hud = hud,
                                    onClose = viewModel::closeSubMenu,
                                    onSelectCharacter = viewModel::selectOrUnlockCharacter,
                                    onPreviewCharacter = viewModel::previewCharacter,
                                    onUpdateSettings = viewModel::updateSettings
                                )
                            }
                        }
                        GameState.PLAYING -> {
                            GameplayHud(
                                hud = hud,
                                onPause = viewModel::pauseGame,
                                onMoveLeft = viewModel::moveLeft,
                                onMoveRight = viewModel::moveRight,
                                onJump = viewModel::jump,
                                onSlide = viewModel::slide
                            )
                        }
                        GameState.PAUSED -> {
                            GameplayHud(
                                hud = hud,
                                onPause = viewModel::resumeGame,
                                onMoveLeft = {},
                                onMoveRight = {},
                                onJump = {},
                                onSlide = {}
                            )
                            if (hud.subMenu == SubMenu.SETTINGS) {
                                SubMenuScreen(
                                    hud = hud,
                                    onClose = viewModel::closeSubMenu,
                                    onSelectCharacter = viewModel::selectOrUnlockCharacter,
                                    onPreviewCharacter = viewModel::previewCharacter,
                                    onUpdateSettings = viewModel::updateSettings
                                )
                            } else {
                                PauseMenuOverlay(
                                    hud = hud,
                                    onResume = viewModel::resumeGame,
                                    onRestart = viewModel::startRun,
                                    onOpenSettings = { viewModel.openSubMenu(SubMenu.SETTINGS) },
                                    onMainMenu = viewModel::returnToMainMenu,
                                    onToggleSound = {
                                        viewModel.updateSettings { it.copy(soundEnabled = !it.soundEnabled) }
                                    },
                                    onToggleMusic = {
                                        viewModel.updateSettings { it.copy(musicEnabled = !it.musicEnabled) }
                                    }
                                )
                            }
                        }
                        GameState.GAME_OVER -> {
                            GameOverOverlay(
                                hud = hud,
                                onRestart = viewModel::startRun,
                                onMainMenu = viewModel::returnToMainMenu
                            )
                        }
                    }
                }
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            if (handleGameplayKey(event.keyCode)) {
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (event != null && event.repeatCount == 0 && handleGameplayKey(keyCode)) {
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun handleGameplayKey(keyCode: Int): Boolean {
        val state = viewModel.engine.gameState
        val inSubMenu = viewModel.hudState.value.subMenu != SubMenu.NONE
        return when (keyCode) {
            KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_NUMPAD_4 -> {
                if (state == GameState.PLAYING) {
                    viewModel.moveLeft()
                    true
                } else false
            }
            KeyEvent.KEYCODE_D, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_NUMPAD_6 -> {
                if (state == GameState.PLAYING) {
                    viewModel.moveRight()
                    true
                } else false
            }
            KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_NUMPAD_8 -> {
                when {
                    state == GameState.PLAYING -> {
                        viewModel.jump()
                        true
                    }
                    state == GameState.MENU && !inSubMenu && keyCode == KeyEvent.KEYCODE_SPACE -> {
                        viewModel.startRun()
                        true
                    }
                    else -> false
                }
            }
            KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_NUMPAD_2 -> {
                if (state == GameState.PLAYING) {
                    viewModel.slide()
                    true
                } else false
            }
            KeyEvent.KEYCODE_P, KeyEvent.KEYCODE_ESCAPE -> {
                if (state == GameState.PLAYING || state == GameState.PAUSED) {
                    viewModel.togglePause()
                    true
                } else false
            }
            else -> false
        }
    }

    override fun onPause() {
        super.onPause()
        glView?.onPause()
        viewModel.onActivityPause()
    }

    override fun onResume() {
        super.onResume()
        glView?.onResume()
        viewModel.onActivityResume()
    }
}
