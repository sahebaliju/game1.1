package com.example.game.engine

import com.example.game.model.ActivePowerUpUi
import com.example.game.model.CharacterCatalog
import com.example.game.model.GameSettings
import com.example.game.model.GameState
import com.example.game.model.HudState
import com.example.game.model.ObstacleType
import com.example.game.model.PlayerAnimState
import com.example.game.model.PowerUpType
import com.example.game.model.SubMenu
import com.example.game.model.TrackBiome
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

interface GameAudioListener {
    fun onFootstep(inWater: Boolean)
    fun onJump()
    fun onLand()
    fun onSlide()
    fun onCoinPickup(comboStep: Int)
    fun onPowerUpPickup(type: PowerUpType)
    fun onPowerUpExpire()
    fun onShieldBreak()
    fun onStumble()
    fun onGuardianRoar()
    fun onGameOver()
}

interface GameProgressListener {
    fun onRunFinished(
        finalScore: Long,
        distanceMeters: Int,
        coinsCollected: Int,
        durationSeconds: Int,
        maxSpeedReached: Float,
        powerUpsUsedInRun: Int
    )
    fun onPowerUpCollectedProgress()
}

/**
 * Core 3D endless runner simulation: input buffering, smooth 3-lane spline movement,
 * jump/fall/land/slide/death kinematics, guardian chaser, and dynamic camera.
 */
class GameEngine(
    private val audioListener: GameAudioListener? = null,
    private val progressListener: GameProgressListener? = null
) {
    val segments = ArrayList<TrackSegment>(TrackConstants.POOL_SEGMENTS)
    val particles = ParticleSystem()
    private val trackGen = TrackGenerator()

    @Volatile var gameState = GameState.MENU
        private set
    @Volatile var inspectCharacterMode = false
    @Volatile var activeSkinId: String = "kaelen"
    var settings = GameSettings()

    var playerSegmentListIdx = 2
    var playerLocalS = 6.0f
    var nextSegmentIndex = 0
    val tailEndPos = Vec3()
    var tailEndYaw = 0f

    // Player kinematics
    var targetLane = 1
    var laneOffset = 0f
    var laneVel = 0f
    var laneBankAngle = 0f
    var playerY = 0f
    var playerVy = 0f
    var isGrounded = true
    var coyoteTimer = 0f
    var slideTimer = 0f
    var landingTimer = 0f
    var hitStumbleTimer = 0f
    var invulnTimer = 0f
    var jumpBufferTimer = 0f
    var queuedSlideAfterFall = false
    var animState = PlayerAnimState.RUN
    var runAnimPhase = 0f
    private var prevStepSin = 0f

    val playerWorldPos = Vec3()
    val playerForward = Vec3(0f, 0f, -1f)
    val playerRight = Vec3(1f, 0f, 0f)
    var playerYaw = 0f

    // Guardian Chaser (stays behind camera in normal play so hero is never blocked)
    var guardianDistance = 8.8f
    private var guardianTargetDistance = 8.8f
    val guardianWorldPos = Vec3()
    var guardianYaw = 0f
    var guardianAnimPhase = 0f
    private var guardianRoarCooldown = 0f
    var introRevealTimer = 0f

    // Camera state
    val cameraPos = Vec3(0f, 2.95f, 4.6f)
    val cameraTarget = Vec3(0f, 1.25f, -7.2f)
    var cameraYaw = 0f
    var cameraRoll = 0f
    var cameraFov = 58f
    var shakeTrauma = 0f

    // Run metrics
    var baseSpeed = 14.0f
    var currentSpeed = 14.0f
    var maxSpeedInRun = 14.0f
    var distanceMeters = 0f
    var runScore = 0.0
    var runCoins = 0
    var runElapsedSec = 0f
    var coinComboCount = 0
    var coinComboResetTimer = 0f
    var powerUpsUsedInRun = 0
    var maxMultiplierInRun = 1
    var bannerText = ""
    var bannerTimer = 0f
    var achievementToastText = ""
    var achievementToastTimer = 0f
    var deathReason = ""

    val powerUpTimers = HashMap<PowerUpType, Float>().apply {
        for (p in PowerUpType.entries) put(p, 0f)
    }

    var worldTime = 0f
    private var ambientParticleTimer = 0f
    private var speedBoostTrailTimer = 0f
    private var runDustTimer = 0f
    private var bestScoreSnapshot = 0L

    private val tmpPos = Vec3()
    private val tmpFwd = Vec3()
    private val tmpRight = Vec3()
    private val tmpObsPos = Vec3()

    init {
        for (i in 0 until TrackConstants.POOL_SEGMENTS) {
            segments.add(TrackSegment())
        }
        resetWorld(startPlaying = false, bestScore = 0L)
    }

    fun updateBestScore(best: Long) {
        bestScoreSnapshot = best
    }

    fun resetWorld(startPlaying: Boolean, bestScore: Long) {
        bestScoreSnapshot = bestScore
        trackGen.reset()
        nextSegmentIndex = 0
        tailEndPos.set(0f, 0f, 12f)
        tailEndYaw = 0f

        for (i in 0 until TrackConstants.POOL_SEGMENTS) {
            val seg = segments[i]
            val (biome, arc) = trackGen.pickNextBiome(nextSegmentIndex, 0f)
            seg.reset(nextSegmentIndex, biome, tailEndPos, tailEndYaw, arc, nextSegmentIndex * TrackConstants.SEGMENT_LENGTH)
            trackGen.populateSegment(seg, isMenuPreview = !startPlaying)

            seg.samplePoint(seg.length, 0f, tmpPos)
            tailEndPos.set(tmpPos)
            tailEndYaw = seg.endYaw()
            nextSegmentIndex++
        }

        playerSegmentListIdx = 1
        playerLocalS = 8.0f
        targetLane = 1
        laneOffset = 0f
        laneVel = 0f
        laneBankAngle = 0f
        playerY = 0f
        playerVy = 0f
        isGrounded = true
        coyoteTimer = COYOTE_TIME_SEC
        slideTimer = 0f
        landingTimer = 0f
        hitStumbleTimer = 0f
        invulnTimer = 0f
        jumpBufferTimer = 0f
        queuedSlideAfterFall = false

        guardianDistance = if (startPlaying) 3.6f else 8.8f
        guardianTargetDistance = guardianDistance
        introRevealTimer = if (startPlaying) 1.0f else 0f
        guardianRoarCooldown = 0f
        baseSpeed = 14.0f
        currentSpeed = 14.0f
        maxSpeedInRun = 14.0f
        distanceMeters = 0f
        runScore = 0.0
        runCoins = 0
        runElapsedSec = 0f
        coinComboCount = 0
        coinComboResetTimer = 0f
        powerUpsUsedInRun = 0
        maxMultiplierInRun = 1
        bannerText = ""
        bannerTimer = 0f
        achievementToastText = ""
        achievementToastTimer = 0f
        deathReason = ""
        shakeTrauma = 0f
        for (p in PowerUpType.entries) powerUpTimers[p] = 0f
        val activeSkin = CharacterCatalog.byId(activeSkinId)
        if (startPlaying && activeSkin.startsWithShield) {
            powerUpTimers[PowerUpType.SHIELD] = PowerUpType.SHIELD.baseDurationSec * activeSkin.powerDurationBoost
        }
        particles.clear()

        val seg = segments[playerSegmentListIdx]
        playerYaw = seg.samplePoint(playerLocalS, laneOffset, playerWorldPos, playerForward, playerRight)
        updateGuardianPosition(0f)
        cameraYaw = playerYaw
        cameraRoll = 0f
        cameraFov = 58f
        updateCameraInstant(isIntroReveal = startPlaying)

        gameState = if (startPlaying) GameState.PLAYING else GameState.MENU
        animState = PlayerAnimState.RUN
    }

    fun startNewRun(bestScore: Long) {
        inspectCharacterMode = false
        resetWorld(startPlaying = true, bestScore = bestScore)
        audioListener?.onGuardianRoar()
        showBanner("OUTRUN THE WARDEN!", 2.0f)
    }

    fun pauseGame() {
        if (gameState == GameState.PLAYING) {
            gameState = GameState.PAUSED
        }
    }

    fun resumeGame() {
        if (gameState == GameState.PAUSED) {
            gameState = GameState.PLAYING
        }
    }

    fun returnToMenu(bestScore: Long) {
        resetWorld(startPlaying = false, bestScore = bestScore)
    }

    fun onMoveLeft() {
        if (gameState != GameState.PLAYING) return
        if (targetLane > 0) {
            targetLane--
            if (isGrounded) particles.spawnDustPuff(playerWorldPos.x, playerWorldPos.y, playerWorldPos.z, 3)
        }
    }

    fun onMoveRight() {
        if (gameState != GameState.PLAYING) return
        if (targetLane < 2) {
            targetLane++
            if (isGrounded) particles.spawnDustPuff(playerWorldPos.x, playerWorldPos.y, playerWorldPos.z, 3)
        }
    }

    fun onJump() {
        if (gameState != GameState.PLAYING) return
        // No double jump: jump only when grounded (or within brief coyote window), else buffer for landing
        if (isGrounded || (coyoteTimer > 0f && playerVy <= 0f)) {
            performJump()
        } else {
            jumpBufferTimer = JUMP_BUFFER_SEC
        }
    }

    /**
     * Central jump execution used by keyboard (Up / W / Space), swipe up, and Touch Jump button.
     */
    fun performJump() {
        val canCoyoteJump = !isGrounded && coyoteTimer > 0f && playerVy <= 0f
        if (gameState != GameState.PLAYING || (!isGrounded && !canCoyoteJump)) return
        isGrounded = false
        coyoteTimer = 0f
        slideTimer = 0f
        landingTimer = 0f
        queuedSlideAfterFall = false
        playerVy = JUMP_VELOCITY
        jumpBufferTimer = 0f
        particles.spawnDustPuff(playerWorldPos.x, playerWorldPos.y, playerWorldPos.z, 6)
        audioListener?.onJump()
    }

    fun onSlide() {
        if (gameState != GameState.PLAYING) return
        if (isGrounded) {
            if (slideTimer <= 0.15f) {
                audioListener?.onSlide()
                particles.spawnDustPuff(playerWorldPos.x, 0f, playerWorldPos.z, 5)
            }
            slideTimer = SLIDE_DURATION_SEC
            landingTimer = 0f
        } else {
            // Fast-fall slam into slide on touchdown
            playerVy = minOf(playerVy, FAST_FALL_VY)
            queuedSlideAfterFall = true
            jumpBufferTimer = 0f
        }
    }

    fun showBanner(text: String, duration: Float = 1.8f) {
        bannerText = text
        bannerTimer = duration
    }

    fun showAchievementToast(title: String) {
        achievementToastText = title
        achievementToastTimer = 3.2f
    }

    fun update(rawDt: Float) {
        // Strict pause freeze: freeze player, enemy, timers, score, particles, and environment!
        if (gameState == GameState.PAUSED) {
            return
        }

        val dt = Math3D.clamp(rawDt, 0.001f, 0.045f)

        if (gameState == GameState.GAME_OVER) {
            worldTime += dt * 0.6f
            guardianAnimPhase += dt * 2.2f
            particles.update(dt * 0.5f)
            if (achievementToastTimer > 0f) achievementToastTimer = maxOf(0f, achievementToastTimer - dt)
            updateCameraGameOver(dt)
            return
        }

        worldTime += dt

        if (gameState == GameState.MENU) {
            if (inspectCharacterMode) {
                animState = PlayerAnimState.IDLE
                runAnimPhase += dt * 2.2f
            } else {
                currentSpeed = 10.5f
                advanceAlongTrack(dt, isMenuPreview = true)
                animState = PlayerAnimState.RUN
                runAnimPhase += dt * 9.5f
                guardianDistance = 9.0f
                updateGuardianPosition(dt)
            }
            updateCameraSmooth(dt, isMenu = true)
            updateAmbientEffects(dt)
            particles.update(dt)
            return
        }

        // PLAYING
        runElapsedSec += dt
        if (introRevealTimer > 0f) introRevealTimer = maxOf(0f, introRevealTimer - dt)
        if (bannerTimer > 0f) bannerTimer = maxOf(0f, bannerTimer - dt)
        if (achievementToastTimer > 0f) achievementToastTimer = maxOf(0f, achievementToastTimer - dt)
        if (invulnTimer > 0f) invulnTimer = maxOf(0f, invulnTimer - dt)
        if (hitStumbleTimer > 0f) hitStumbleTimer = maxOf(0f, hitStumbleTimer - dt)
        if (landingTimer > 0f) landingTimer = maxOf(0f, landingTimer - dt)
        if (jumpBufferTimer > 0f) jumpBufferTimer = maxOf(0f, jumpBufferTimer - dt)
        if (coinComboResetTimer > 0f) {
            coinComboResetTimer -= dt
            if (coinComboResetTimer <= 0f) coinComboCount = 0
        }
        if (guardianRoarCooldown > 0f) guardianRoarCooldown = maxOf(0f, guardianRoarCooldown - dt)

        // Update power-up timers & expiration effects
        for (p in PowerUpType.entries) {
            val cur = powerUpTimers[p] ?: 0f
            if (cur > 0f) {
                val next = maxOf(0f, cur - dt)
                powerUpTimers[p] = next
                if (next <= 0f) {
                    audioListener?.onPowerUpExpire()
                    particles.spawnPowerUpBurst(playerWorldPos.x, playerWorldPos.y + 0.5f, playerWorldPos.z, p.accentHex.toInt())
                }
            }
        }

        // Smooth speed progression curve (beginner 14 m/s -> max 34 m/s)
        val difficulty = TrackGenerator.difficultyFactor(distanceMeters)
        val targetBaseSpeed = 14.0f + difficulty * 20.0f
        baseSpeed = Math3D.lerp(baseSpeed, targetBaseSpeed, 1f - exp(-1.2f * dt))

        val boostActive = (powerUpTimers[PowerUpType.SPEED_BOOST] ?: 0f) > 0f
        val stumbleFactor = if (hitStumbleTimer > 0f) 0.72f else 1.0f
        val desiredSpeed = minOf(38.0f, (if (boostActive) baseSpeed * 1.45f else baseSpeed) * stumbleFactor)
        currentSpeed = Math3D.lerp(currentSpeed, desiredSpeed, 1f - exp(-6.5f * dt))
        if (currentSpeed > maxSpeedInRun) maxSpeedInRun = currentSpeed

        if (boostActive || currentSpeed > 26f) {
            speedBoostTrailTimer += dt
            val interval = if (boostActive) 0.035f else 0.09f
            if (speedBoostTrailTimer >= interval) {
                speedBoostTrailTimer = 0f
                particles.spawn(
                    playerWorldPos.x + (Math.random().toFloat() - 0.5f) * 1.6f,
                    playerWorldPos.y + 0.6f + Math.random().toFloat() * 1.1f,
                    playerWorldPos.z,
                    0f, 0.4f, 0f,
                    0.12f, 0.24f, 0f,
                    if (boostActive) 0xFFFF8833.toInt() else 0xAAFFFFFF.toInt()
                )
            }
        }

        val prevGlobalS = segments[playerSegmentListIdx].startDistanceM + playerLocalS
        val prevLaneOffset = laneOffset
        val prevPlayerY = playerY

        advanceAlongTrack(dt, isMenuPreview = false)

        // Second-order damped spring-damper for smooth 3-lane lateral motion without abrupt acceleration spikes
        val desiredLaneX = TrackConstants.laneToOffset(targetLane)
        val springAccel = (desiredLaneX - laneOffset) * (LANE_SPRING_OMEGA * LANE_SPRING_OMEGA) -
            laneVel * (2f * LANE_SPRING_ZETA * LANE_SPRING_OMEGA)
        val prevLaneVel = laneVel
        laneVel += springAccel * dt
        laneOffset += 0.5f * (prevLaneVel + laneVel) * dt
        if (laneOffset <= -TrackConstants.LANE_WIDTH) {
            laneOffset = -TrackConstants.LANE_WIDTH
            if (laneVel < 0f) laneVel = 0f
        } else if (laneOffset >= TrackConstants.LANE_WIDTH) {
            laneOffset = TrackConstants.LANE_WIDTH
            if (laneVel > 0f) laneVel = 0f
        }

        val curSeg = segments[playerSegmentListIdx]
        val curvature = if (abs(curSeg.arcAngle) > 1e-4f) curSeg.arcAngle / curSeg.length else 0f
        val centripetalLean = Math3D.clamp(curvature * currentSpeed * 0.12f, -0.14f, 0.14f)
        val desiredBank = Math3D.clamp(-laneVel * 0.030f + centripetalLean, -0.32f, 0.32f)
        laneBankAngle = Math3D.lerp(laneBankAngle, desiredBank, 1f - exp(-14.0f * dt))

        // Exact Velocity-Verlet vertical jump & gravity kinematics
        if (isGrounded) {
            coyoteTimer = COYOTE_TIME_SEC
        } else {
            if (coyoteTimer > 0f) coyoteTimer = maxOf(0f, coyoteTimer - dt)
            val prevVy = playerVy
            playerVy -= GRAVITY * dt
            playerY += 0.5f * (prevVy + playerVy) * dt
            if (playerY <= 0f) {
                playerY = 0f
                playerVy = 0f
                isGrounded = true
                coyoteTimer = COYOTE_TIME_SEC
                landingTimer = 0.14f
                particles.spawnDustPuff(playerWorldPos.x, 0f, playerWorldPos.z, 7)
                audioListener?.onLand()
                if (queuedSlideAfterFall) {
                    queuedSlideAfterFall = false
                    slideTimer = SLIDE_DURATION_SEC
                    audioListener?.onSlide()
                } else if (jumpBufferTimer > 0f) {
                    performJump()
                }
            }
        }

        if (slideTimer > 0f) {
            slideTimer = maxOf(0f, slideTimer - dt)
            runDustTimer += dt
            if (runDustTimer >= 0.06f) {
                runDustTimer = 0f
                particles.spawnDustPuff(playerWorldPos.x, 0f, playerWorldPos.z, 2)
            }
        }

        playerYaw = curSeg.samplePoint(playerLocalS, laneOffset, playerWorldPos, playerForward, playerRight)
        playerWorldPos.y += playerY

        animState = when {
            hitStumbleTimer > 0f -> PlayerAnimState.HIT
            slideTimer > 0f -> PlayerAnimState.SLIDE
            !isGrounded && playerVy > 0.8f -> PlayerAnimState.JUMP
            !isGrounded -> PlayerAnimState.FALL
            landingTimer > 0f -> PlayerAnimState.LANDING
            else -> PlayerAnimState.RUN
        }

        val strideRate = currentSpeed * 0.72f
        runAnimPhase += dt * strideRate
        val stepSin = sin(runAnimPhase)
        if (isGrounded && slideTimer <= 0f && ((prevStepSin <= 0f && stepSin > 0f) || (prevStepSin >= 0f && stepSin < 0f))) {
            val inWater = curSeg.biome == TrackBiome.WATER_CROSSING
            audioListener?.onFootstep(inWater)
            if (inWater) {
                particles.spawnSplash(playerWorldPos.x, 0f, playerWorldPos.z)
            } else {
                particles.spawnDustPuff(playerWorldPos.x, 0f, playerWorldPos.z, 2)
            }
        }
        prevStepSin = stepSin

        val distDelta = currentSpeed * dt
        distanceMeters += distDelta
        val mult = getScoreMultiplier()
        if (mult > maxMultiplierInRun) maxMultiplierInRun = mult
        runScore += distDelta * 10.0 * mult

        val currGlobalS = curSeg.startDistanceM + playerLocalS
        updateObstaclesAndCollisions(dt, prevGlobalS, currGlobalS, prevLaneOffset, laneOffset, prevPlayerY, playerY)
        updateCollectibles(dt, prevGlobalS, currGlobalS)

        // Guardian chases smoothly toward target distance (surging in rapidly on stumble, dropping back safely once recovered)
        if (introRevealTimer <= 0f) {
            if (hitStumbleTimer <= 0f) {
                guardianTargetDistance = 8.8f
            }
            val rate = if (guardianTargetDistance < guardianDistance) 14.0f else if (guardianDistance < 6.0f) 4.0f else 1.2f
            guardianDistance = Math3D.lerp(guardianDistance, guardianTargetDistance, 1f - exp(-rate * dt))
            guardianDistance = Math3D.clamp(guardianDistance, 1.2f, 8.8f)
        }
        updateGuardianPosition(dt)

        updateCameraSmooth(dt, isMenu = false)
        updateAmbientEffects(dt)
        particles.update(dt)
    }

    private fun advanceAlongTrack(dt: Float, isMenuPreview: Boolean) {
        playerLocalS += currentSpeed * dt
        while (playerLocalS >= segments[playerSegmentListIdx].length) {
            playerLocalS -= segments[playerSegmentListIdx].length
            playerSegmentListIdx++

            while (playerSegmentListIdx > 2) {
                val recycled = segments.removeAt(0)
                playerSegmentListIdx--

                val (biome, arc) = trackGen.pickNextBiome(nextSegmentIndex, distanceMeters)
                recycled.reset(
                    nextSegmentIndex,
                    biome,
                    tailEndPos,
                    tailEndYaw,
                    arc,
                    nextSegmentIndex * TrackConstants.SEGMENT_LENGTH
                )
                trackGen.populateSegment(recycled, isMenuPreview)
                recycled.samplePoint(recycled.length, 0f, tmpPos)
                tailEndPos.set(tmpPos)
                tailEndYaw = recycled.endYaw()
                nextSegmentIndex++
                segments.add(recycled)
            }
        }
        val curSeg = segments[playerSegmentListIdx]
        playerYaw = curSeg.samplePoint(playerLocalS, laneOffset, playerWorldPos, playerForward, playerRight)
        playerWorldPos.y += playerY
    }

    private fun updateObstaclesAndCollisions(
        dt: Float,
        prevPlayerGlobalS: Float,
        currPlayerGlobalS: Float,
        prevLaneX: Float,
        currLaneX: Float,
        prevPlayerY: Float,
        currPlayerY: Float
    ) {
        val bodyHeight = if (slideTimer > 0f) PLAYER_SLIDE_HEIGHT else PLAYER_STANDING_HEIGHT
        val boostActive = (powerUpTimers[PowerUpType.SPEED_BOOST] ?: 0f) > 0f
        val shieldActive = (powerUpTimers[PowerUpType.SHIELD] ?: 0f) > 0f

        for (segOffset in -1..1) {
            val segIdx = playerSegmentListIdx + segOffset
            if (segIdx < 0 || segIdx >= segments.size) continue
            val seg = segments[segIdx]

            for (obs in seg.obstacles) {
                if (!obs.active || obs.smashed) continue

                val prevObsGlobalS = seg.startDistanceM + obs.localS
                when (obs.type) {
                    ObstacleType.ROLLING_ROCK -> {
                        val rockSpeed = 4.2f
                        val rockRadius = 0.92f
                        obs.localS -= rockSpeed * dt
                        obs.rollAngle -= (rockSpeed / rockRadius) * dt // True no-slip rolling: omega = v / r
                    }
                    ObstacleType.MOVING_SENTINEL -> {
                        val baseLat = TrackConstants.laneToOffset(obs.lane)
                        val offset = sin(worldTime * 2.4f + obs.movePhase) * 1.4f
                        val clampedWorldLat = Math3D.clamp(baseLat + offset, -2.2f, 2.2f)
                        obs.dynamicLateralOffset = clampedWorldLat - baseLat
                    }
                    ObstacleType.SWINGING_PENDULUM -> {
                        val swingRoll = sin(worldTime * PENDULUM_FREQ + obs.movePhase) * PENDULUM_AMPLITUDE
                        obs.dynamicLateralOffset = PENDULUM_ARM_LENGTH * sin(swingRoll)
                    }
                    else -> {}
                }

                if (obs.hitRegistered) continue

                val currObsGlobalS = seg.startDistanceM + obs.localS
                val halfDepth = when (obs.type) {
                    ObstacleType.COLLAPSING_BRIDGE, ObstacleType.WATER_HAZARD -> 1.05f
                    ObstacleType.ROLLING_ROCK -> 0.92f
                    ObstacleType.STONE_BLOCK -> 0.56f
                    ObstacleType.TEMPLE_PILLAR, ObstacleType.TREE_TRUNK, ObstacleType.FIRE_TRAP -> 0.68f
                    ObstacleType.MOVING_SENTINEL -> 0.54f
                    ObstacleType.LARGE_GATE -> 0.45f
                    ObstacleType.FALLEN_LOG -> 0.44f
                    ObstacleType.SPIKED_BARRICADE -> 0.40f
                    ObstacleType.HANGING_BARRIER, ObstacleType.OVERHEAD_BEAM -> 0.36f
                    ObstacleType.SWINGING_PENDULUM -> 0.28f
                    ObstacleType.LOW_ROCK -> 0.58f
                    ObstacleType.SMALL_WALL -> 0.28f
                } + PLAYER_RADIUS

                // Continuous swept S-overlap between [prevRelS, currRelS] and [-halfDepth, +halfDepth]
                val prevRelS = prevPlayerGlobalS - prevObsGlobalS
                val currRelS = currPlayerGlobalS - currObsGlobalS
                val minRelS = minOf(prevRelS, currRelS)
                val maxRelS = maxOf(prevRelS, currRelS)
                if (maxRelS < -halfDepth || minRelS > halfDepth) continue

                // Interpolate player height & lateral position at the longitudinal contact instant tHit
                val relSpan = currRelS - prevRelS
                val tHit = if (abs(relSpan) > 1e-5f) {
                    val tEnter = (-halfDepth - prevRelS) / relSpan
                    val tExit = (halfDepth - prevRelS) / relSpan
                    val tMin = minOf(tEnter, tExit)
                    val tMax = maxOf(tEnter, tExit)
                    Math3D.clamp(0.5f * (maxOf(0f, tMin) + minOf(1f, tMax)), 0f, 1f)
                } else {
                    1f
                }

                val hitLaneX = Math3D.lerp(prevLaneX, currLaneX, tHit)
                val hitPlayerBottom = Math3D.lerp(prevPlayerY, currPlayerY, tHit)
                val hitPlayerTop = hitPlayerBottom + bodyHeight

                val obsLateral = TrackConstants.laneToOffset(obs.lane) + obs.dynamicLateralOffset
                val latDist = abs(obsLateral - hitLaneX)
                val midRelS = Math3D.lerp(prevRelS, currRelS, tHit)

                val obsHalfWidth = when (obs.type) {
                    ObstacleType.COLLAPSING_BRIDGE, ObstacleType.WATER_HAZARD -> 0.96f
                    ObstacleType.ROLLING_ROCK -> 0.92f
                    ObstacleType.SWINGING_PENDULUM -> 0.72f
                    ObstacleType.STONE_BLOCK, ObstacleType.LARGE_GATE -> 0.92f
                    ObstacleType.HANGING_BARRIER, ObstacleType.OVERHEAD_BEAM -> 0.96f
                    ObstacleType.FALLEN_LOG, ObstacleType.SMALL_WALL, ObstacleType.SPIKED_BARRICADE -> 0.92f
                    ObstacleType.LOW_ROCK -> 0.74f
                    ObstacleType.MOVING_SENTINEL -> 0.80f
                    ObstacleType.TREE_TRUNK, ObstacleType.TEMPLE_PILLAR, ObstacleType.FIRE_TRAP -> 0.68f
                } + PLAYER_RADIUS * 0.75f

                if (latDist > obsHalfWidth) continue

                // True 3D geometric shape tests matched to ProceduralMeshes geometry
                val cleared = when (obs.type) {
                    ObstacleType.FALLEN_LOG -> hitPlayerBottom >= 0.84f
                    ObstacleType.SMALL_WALL -> hitPlayerBottom >= 0.88f
                    ObstacleType.SPIKED_BARRICADE -> hitPlayerBottom >= 0.92f
                    ObstacleType.LOW_ROCK -> {
                        val normX = Math3D.clamp(latDist / 0.84f, 0f, 1f)
                        val rockSurfaceY = 0.44f + 0.50f * sqrt(maxOf(0f, 1f - normX * normX))
                        hitPlayerBottom >= rockSurfaceY - 0.06f
                    }
                    ObstacleType.COLLAPSING_BRIDGE, ObstacleType.WATER_HAZARD -> hitPlayerBottom >= 0.34f
                    ObstacleType.HANGING_BARRIER, ObstacleType.OVERHEAD_BEAM -> hitPlayerTop <= 1.12f
                    ObstacleType.ROLLING_ROCK -> {
                        val closestY = Math3D.clamp(0.92f, hitPlayerBottom, hitPlayerTop)
                        val dy = 0.92f - closestY
                        val distSq = latDist * latDist + dy * dy + midRelS * midRelS
                        distSq > (0.92f + PLAYER_RADIUS) * (0.92f + PLAYER_RADIUS)
                    }
                    ObstacleType.SWINGING_PENDULUM -> {
                        val swingRoll = sin(worldTime * PENDULUM_FREQ + obs.movePhase) * PENDULUM_AMPLITUDE
                        val bladeCenterY = PENDULUM_PIVOT_Y - PENDULUM_ARM_LENGTH * cos(swingRoll)
                        val closestY = Math3D.clamp(bladeCenterY, hitPlayerBottom, hitPlayerTop)
                        val dy = bladeCenterY - closestY
                        (latDist * latDist + dy * dy) > (0.72f + PLAYER_RADIUS) * (0.72f + PLAYER_RADIUS)
                    }
                    ObstacleType.TREE_TRUNK, ObstacleType.TEMPLE_PILLAR, ObstacleType.FIRE_TRAP -> {
                        val r = (if (obs.type == ObstacleType.TEMPLE_PILLAR) 0.64f else 0.68f) + PLAYER_RADIUS * 0.75f
                        (latDist * latDist + midRelS * midRelS) > r * r
                    }
                    ObstacleType.MOVING_SENTINEL -> hitPlayerBottom >= 2.38f
                    ObstacleType.STONE_BLOCK -> hitPlayerBottom >= 2.68f
                    ObstacleType.LARGE_GATE -> hitPlayerBottom >= 3.30f
                }
                if (cleared) continue

                obs.hitRegistered = true
                if (boostActive) {
                    obs.smashed = true
                    shakeTrauma = Math3D.clamp(shakeTrauma + 0.35f, 0f, 1f)
                    seg.samplePoint(obs.localS, obsLateral, tmpObsPos)
                    particles.spawnPowerUpBurst(tmpObsPos.x, 0.9f, tmpObsPos.z, 0xFFFF7A2F.toInt())
                    runScore += 75.0 * getScoreMultiplier()
                    showBanner("SMASH +${75 * getScoreMultiplier()}", 0.9f)
                    continue
                }

                if (shieldActive) {
                    powerUpTimers[PowerUpType.SHIELD] = 0f
                    invulnTimer = 1.3f
                    shakeTrauma = Math3D.clamp(shakeTrauma + 0.55f, 0f, 1f)
                    particles.spawnShieldShatter(playerWorldPos.x, playerWorldPos.y, playerWorldPos.z)
                    audioListener?.onShieldBreak()
                    showBanner("SHIELD ABSORBED HIT!", 1.4f)
                    continue
                }

                if (invulnTimer > 0f) continue

                val isGraze = latDist > obsHalfWidth * 0.62f ||
                    obs.type == ObstacleType.SMALL_WALL ||
                    obs.type == ObstacleType.FALLEN_LOG ||
                    obs.type == ObstacleType.LOW_ROCK ||
                    obs.type == ObstacleType.HANGING_BARRIER ||
                    obs.type == ObstacleType.OVERHEAD_BEAM

                if (isGraze && guardianDistance > 3.6f) {
                    hitStumbleTimer = 0.55f
                    invulnTimer = 1.0f
                    guardianTargetDistance = 2.15f
                    shakeTrauma = 0.72f
                    audioListener?.onStumble()
                    if (guardianRoarCooldown <= 0f) {
                        audioListener?.onGuardianRoar()
                        guardianRoarCooldown = 4.0f
                    }
                    showBanner("STUMBLED! WARDEN CLOSE!", 1.6f)
                } else {
                    triggerGameOver(obstacleDeathMessage(obs.type))
                    return
                }
            }
        }
    }

    private fun updateCollectibles(dt: Float, prevPlayerGlobalS: Float, currPlayerGlobalS: Float) {
        val activeSkin = CharacterCatalog.byId(activeSkinId)
        val magnetActive = (powerUpTimers[PowerUpType.COIN_MAGNET] ?: 0f) > 0f
        val coinBoostActive = (powerUpTimers[PowerUpType.COIN_BOOST] ?: 0f) > 0f
        val effectiveMagnetRange = if (magnetActive) 8.8f else activeSkin.magnetAuraRange
        val playerChestY = playerY + if (slideTimer > 0f) 0.5f else 0.95f
        val minSweptS = minOf(prevPlayerGlobalS, currPlayerGlobalS) - 0.65f
        val maxSweptS = maxOf(prevPlayerGlobalS, currPlayerGlobalS) + 0.65f

        for (segOffset in -1..1) {
            val segIdx = playerSegmentListIdx + segOffset
            if (segIdx < 0 || segIdx >= segments.size) continue
            val seg = segments[segIdx]

            for (coin in seg.coins) {
                if (!coin.active) continue
                if (coin.collected) {
                    coin.collectAnim += dt * 4.5f
                    if (coin.collectAnim >= 1f) coin.active = false
                    continue
                }

                if (!coin.magnetAttracted) {
                    seg.samplePoint(coin.localS, coin.laneOffset, coin.worldPos)
                    coin.worldPos.y += coin.heightY
                }

                val dx = playerWorldPos.x - coin.worldPos.x
                val dy = playerChestY - coin.worldPos.y
                val dz = playerWorldPos.z - coin.worldPos.z
                val distSq = dx * dx + dy * dy + dz * dz

                if (effectiveMagnetRange > 0f && distSq < effectiveMagnetRange * effectiveMagnetRange) {
                    coin.magnetAttracted = true
                }

                if (coin.magnetAttracted) {
                    val pull = 1f - exp(-15.0f * dt)
                    coin.worldPos.x = Math3D.lerp(coin.worldPos.x, playerWorldPos.x, pull)
                    coin.worldPos.y = Math3D.lerp(coin.worldPos.y, playerChestY, pull)
                    coin.worldPos.z = Math3D.lerp(coin.worldPos.z, playerWorldPos.z, pull)
                }

                val pdx = playerWorldPos.x - coin.worldPos.x
                val pdy = playerChestY - coin.worldPos.y
                val pdz = playerWorldPos.z - coin.worldPos.z
                val coinGlobalS = seg.startDistanceM + coin.localS
                val sweptLaneCatch = !coin.magnetAttracted &&
                    coinGlobalS in minSweptS..maxSweptS &&
                    abs(coin.laneOffset - laneOffset) < 1.15f &&
                    abs(coin.heightY - playerChestY) < 1.05f

                if (sweptLaneCatch || pdx * pdx + pdy * pdy + pdz * pdz < 1.25f * 1.25f) {
                    coin.collected = true
                    coin.collectAnim = 0f
                    val value = activeSkin.coinMultiplier * (if (coinBoostActive) 2 else 1)
                    runCoins += value
                    runScore += 20.0 * value * getScoreMultiplier()
                    coinComboCount++
                    coinComboResetTimer = 1.1f
                    particles.spawnCoinBurst(coin.worldPos.x, coin.worldPos.y, coin.worldPos.z)
                    audioListener?.onCoinPickup(coinComboCount)
                }
            }

            for (pu in seg.powerUps) {
                if (!pu.active || pu.collected) continue
                seg.samplePoint(pu.localS, TrackConstants.laneToOffset(pu.lane), tmpPos)
                tmpPos.y += pu.heightY
                val dx = playerWorldPos.x - tmpPos.x
                val dy = playerChestY - tmpPos.y
                val dz = playerWorldPos.z - tmpPos.z
                val puGlobalS = seg.startDistanceM + pu.localS
                val sweptPuCatch = puGlobalS in minSweptS..maxSweptS &&
                    abs(TrackConstants.laneToOffset(pu.lane) - laneOffset) < 1.25f &&
                    abs(pu.heightY - playerChestY) < 1.25f
                if (sweptPuCatch || dx * dx + dy * dy + dz * dz < 1.38f * 1.38f) {
                    pu.collected = true
                    pu.active = false
                    powerUpTimers[pu.type] = pu.type.baseDurationSec * activeSkin.powerDurationBoost
                    powerUpsUsedInRun++
                    progressListener?.onPowerUpCollectedProgress()
                    particles.spawnPowerUpBurst(tmpPos.x, tmpPos.y, tmpPos.z, pu.type.accentHex.toInt())
                    audioListener?.onPowerUpPickup(pu.type)
                    showBanner("${pu.type.title.uppercase()}!", 1.8f)
                }
            }
        }
    }

    private fun updateGuardianPosition(dt: Float) {
        guardianAnimPhase += dt * (currentSpeed * 0.56f)
        var targetSegIdx = playerSegmentListIdx
        var s = playerLocalS - guardianDistance
        while (s < 0f && targetSegIdx > 0) {
            targetSegIdx--
            s += segments[targetSegIdx].length
        }
        val gSeg = segments[targetSegIdx]
        val clampedS = Math3D.clamp(s, 0f, gSeg.length)
        // During stumbles, offset Guardian slightly to the side shoulder so it never blocks the hero
        val shoulderOffset = if (introRevealTimer <= 0f && guardianDistance < 5.0f && gameState == GameState.PLAYING) {
            if (laneOffset >= 0f) -1.25f else 1.25f
        } else {
            0f
        }
        val gLat = Math3D.clamp(laneOffset * 0.55f + shoulderOffset, -2.6f, 2.6f)
        guardianYaw = gSeg.samplePoint(clampedS, gLat, guardianWorldPos)
    }

    private fun updateCameraInstant(isIntroReveal: Boolean = false) {
        if (isIntroReveal) {
            // Frame the roaring Guardian chasing right behind the Main Hero for 1 second
            cameraPos.set(
                playerWorldPos.x + playerForward.x * 5.2f + playerRight.x * 2.1f,
                2.45f,
                playerWorldPos.z + playerForward.z * 5.2f + playerRight.z * 2.1f
            )
            cameraTarget.set(
                guardianWorldPos.x * 0.6f + playerWorldPos.x * 0.4f,
                1.45f,
                guardianWorldPos.z * 0.6f + playerWorldPos.z * 0.4f
            )
        } else {
            val backDist = 4.95f
            val camHeight = 2.80f
            cameraPos.set(
                playerWorldPos.x - playerForward.x * backDist,
                playerWorldPos.y + camHeight,
                playerWorldPos.z - playerForward.z * backDist
            )
            cameraTarget.set(
                playerWorldPos.x + playerForward.x * 7.6f,
                playerWorldPos.y + 1.12f,
                playerWorldPos.z + playerForward.z * 7.6f
            )
        }
    }

    private fun updateCameraSmooth(dt: Float, isMenu: Boolean) {
        val seg = segments[playerSegmentListIdx]

        if (isMenu && inspectCharacterMode) {
            val orbitYaw = playerYaw + 0.42f + sin(worldTime * 0.55f) * 0.25f
            Math3D.forwardFromYaw(orbitYaw, tmpFwd)
            val desiredX = playerWorldPos.x + tmpFwd.x * 3.4f
            val desiredZ = playerWorldPos.z + tmpFwd.z * 3.4f
            val rate = 1f - exp(-7f * dt)
            cameraPos.x = Math3D.lerp(cameraPos.x, desiredX, rate)
            cameraPos.y = Math3D.lerp(cameraPos.y, 1.75f, rate)
            cameraPos.z = Math3D.lerp(cameraPos.z, desiredZ, rate)
            cameraTarget.set(playerWorldPos.x, 1.1f, playerWorldPos.z)
            cameraRoll = Math3D.lerp(cameraRoll, 0f, rate)
            cameraFov = Math3D.lerp(cameraFov, 48f, rate)
            return
        }

        // Carry camera forward with runner velocity so there is zero speed-dependent longitudinal lag
        cameraPos.x += playerForward.x * (currentSpeed * dt)
        cameraPos.z += playerForward.z * (currentSpeed * dt)

        // First 1 second of run: show Guardian chasing behind the hero from a front-side cinematic angle
        if (!isMenu && introRevealTimer > 0f) {
            val desiredX = playerWorldPos.x + playerForward.x * 5.2f + playerRight.x * 2.1f
            val desiredY = 2.45f
            val desiredZ = playerWorldPos.z + playerForward.z * 5.2f + playerRight.z * 2.1f
            val rate = 1f - exp(-12.0f * dt)
            cameraPos.x = Math3D.lerp(cameraPos.x, desiredX, rate)
            cameraPos.y = Math3D.lerp(cameraPos.y, desiredY, rate)
            cameraPos.z = Math3D.lerp(cameraPos.z, desiredZ, rate)
            cameraTarget.set(
                guardianWorldPos.x * 0.62f + playerWorldPos.x * 0.38f,
                1.45f,
                guardianWorldPos.z * 0.62f + playerWorldPos.z * 0.38f
            )
            cameraYaw = playerYaw
            cameraRoll = 0f
            cameraFov = Math3D.lerp(cameraFov, 54f, rate)
            return
        }

        val yawDiff = normalizeAngle(playerYaw - cameraYaw)
        cameraYaw += yawDiff * (1f - exp(-7.2f * dt))

        val turnTilt = seg.arcAngle * 0.08f
        val desiredRoll = Math3D.clamp(-laneBankAngle * 0.24f + turnTilt, -0.085f, 0.085f)
        cameraRoll = Math3D.lerp(cameraRoll, desiredRoll, 1f - exp(-8f * dt))

        val boostActive = (powerUpTimers[PowerUpType.SPEED_BOOST] ?: 0f) > 0f
        val speedNorm = Math3D.clamp((currentSpeed - 14.0f) / 22f, 0f, 1f)
        val desiredFov = if (isMenu) 55f else (58f + speedNorm * 8.5f + if (boostActive) 9f else 0f)
        cameraFov = Math3D.lerp(cameraFov, desiredFov, 1f - exp(-6f * dt))

        Math3D.forwardFromYaw(cameraYaw, tmpFwd)
        Math3D.rightFromYaw(cameraYaw, tmpRight)

        val menuSideDrift = if (isMenu) sin(worldTime * 0.45f) * 0.85f else 0f
        val backDist = if (isMenu) 4.6f else (4.95f + if (boostActive) 0.45f else 0f)
        val stumbleLift = if (!isMenu && guardianDistance < 5.0f) 0.55f else 0f
        var desiredCamY = (playerWorldPos.y * 0.56f) + (if (isMenu) 2.55f else 2.85f) + stumbleLift
        if (seg.biome == TrackBiome.CAVE || seg.biome == TrackBiome.UNDERGROUND_PASSAGE) {
            desiredCamY = minOf(desiredCamY, 4.10f)
        }

        val lateralFollow = laneOffset * 0.68f + menuSideDrift
        seg.samplePoint(playerLocalS, lateralFollow, tmpPos)
        val desiredX = tmpPos.x - tmpFwd.x * backDist
        val desiredZ = tmpPos.z - tmpFwd.z * backDist

        val followRate = 1f - exp(-10.5f * dt)
        cameraPos.x = Math3D.lerp(cameraPos.x, desiredX, followRate)
        cameraPos.y = Math3D.lerp(cameraPos.y, desiredCamY, followRate)
        cameraPos.z = Math3D.lerp(cameraPos.z, desiredZ, followRate)

        if (shakeTrauma > 0f) {
            val shakeMag = shakeTrauma * shakeTrauma * 0.34f
            cameraPos.x += sin(worldTime * 57f) * shakeMag
            cameraPos.y += sin(worldTime * 71f) * shakeMag
            shakeTrauma = maxOf(0f, shakeTrauma - 2.2f * dt)
        }

        cameraTarget.set(
            tmpPos.x + tmpFwd.x * 7.6f - menuSideDrift * tmpRight.x * 0.25f,
            (playerWorldPos.y * 0.48f) + 1.12f,
            tmpPos.z + tmpFwd.z * 7.6f - menuSideDrift * tmpRight.z * 0.25f
        )
    }

    private fun updateAmbientEffects(dt: Float) {
        ambientParticleTimer += dt
        val curSeg = segments[playerSegmentListIdx]
        if (ambientParticleTimer >= 0.14f) {
            ambientParticleTimer = 0f
            val inCave = curSeg.biome == TrackBiome.CAVE || curSeg.biome == TrackBiome.UNDERGROUND_PASSAGE
            particles.spawnAmbientLeafOrMote(playerWorldPos.x, playerWorldPos.y, playerWorldPos.z, inCave)
        }
    }

    private fun updateCameraGameOver(dt: Float) {
        val rate = 1f - exp(-5.5f * dt)
        val desiredX = playerWorldPos.x + playerForward.x * 3.8f + playerRight.x * 2.5f
        val desiredY = playerWorldPos.y + 2.05f
        val desiredZ = playerWorldPos.z + playerForward.z * 3.8f + playerRight.z * 2.5f
        cameraPos.x = Math3D.lerp(cameraPos.x, desiredX, rate)
        cameraPos.y = Math3D.lerp(cameraPos.y, desiredY, rate)
        cameraPos.z = Math3D.lerp(cameraPos.z, desiredZ, rate)
        if (shakeTrauma > 0f) {
            val shakeMag = shakeTrauma * shakeTrauma * 0.34f
            cameraPos.x += sin(worldTime * 57f) * shakeMag
            cameraPos.y += sin(worldTime * 71f) * shakeMag
            shakeTrauma = maxOf(0f, shakeTrauma - 2.2f * dt)
        }
        cameraTarget.set(
            playerWorldPos.x * 0.65f + guardianWorldPos.x * 0.35f,
            playerWorldPos.y + 0.95f,
            playerWorldPos.z * 0.65f + guardianWorldPos.z * 0.35f
        )
        cameraRoll = Math3D.lerp(cameraRoll, 0f, rate)
        cameraFov = Math3D.lerp(cameraFov, 52f, rate)
    }

    private fun triggerGameOver(reason: String) {
        gameState = GameState.GAME_OVER
        animState = PlayerAnimState.DEATH
        guardianDistance = 1.85f
        updateGuardianPosition(0f)
        shakeTrauma = 1.0f
        deathReason = reason
        audioListener?.onGameOver()
        progressListener?.onRunFinished(
            finalScore = runScore.toLong(),
            distanceMeters = distanceMeters.toInt(),
            coinsCollected = runCoins,
            durationSeconds = runElapsedSec.toInt(),
            maxSpeedReached = maxSpeedInRun,
            powerUpsUsedInRun = powerUpsUsedInRun
        )
    }

    private fun obstacleDeathMessage(type: ObstacleType): String = when (type) {
        ObstacleType.FALLEN_LOG -> "Tripped over a fallen jungle log"
        ObstacleType.SMALL_WALL -> "Clipped an ancient stone hurdle"
        ObstacleType.LOW_ROCK -> "Stumbled over a mossy boulder"
        ObstacleType.SPIKED_BARRICADE -> "Caught on iron temple spikes"
        ObstacleType.HANGING_BARRIER -> "Struck by a hanging temple barrier"
        ObstacleType.OVERHEAD_BEAM -> "Hit an overhead timber beam"
        ObstacleType.STONE_BLOCK -> "Slammed into a carved monolith"
        ObstacleType.TREE_TRUNK -> "Crashed into a massive jungle tree"
        ObstacleType.TEMPLE_PILLAR -> "Collided with a temple column"
        ObstacleType.LARGE_GATE -> "Blocked by a sealed sanctum gate"
        ObstacleType.FIRE_TRAP -> "Scorched by a temple fire brazier"
        ObstacleType.MOVING_SENTINEL -> "Intercepted by a sliding stone sentinel"
        ObstacleType.ROLLING_ROCK -> "Crushed by a rolling stone boulder"
        ObstacleType.COLLAPSING_BRIDGE -> "Plunged through a collapsing bridge"
        ObstacleType.SWINGING_PENDULUM -> "Struck by a swinging pendulum trap"
        ObstacleType.WATER_HAZARD -> "Swept into a flooded crossing"
    }

    fun getScoreMultiplier(): Int {
        val base = 1 + CharacterCatalog.byId(activeSkinId).bonusScoreMult
        return if ((powerUpTimers[PowerUpType.SCORE_MULTIPLIER] ?: 0f) > 0f) base * 3 else base
    }

    fun buildHudSnapshot(
        subMenu: SubMenu,
        totalCoins: Int,
        selectedSkinId: String,
        unlockedSkins: Set<String>,
        unlockedAchievements: Set<String>,
        totalDistanceAllTime: Long,
        totalPowerUpsUsed: Int,
        totalRuns: Int
    ): HudState {
        val activePows = ArrayList<ActivePowerUpUi>(5)
        val durationBoost = CharacterCatalog.byId(activeSkinId).powerDurationBoost
        for (p in PowerUpType.entries) {
            val rem = powerUpTimers[p] ?: 0f
            if (rem > 0f) {
                activePows.add(ActivePowerUpUi(p, rem, p.baseDurationSec * durationBoost))
            }
        }
        val finalScore = runScore.toLong()
        val prox = Math3D.clamp(1f - (guardianDistance - 1.5f) / 4.2f, 0f, 1f)
        return HudState(
            gameState = gameState,
            subMenu = subMenu,
            score = finalScore,
            distanceMeters = distanceMeters.toInt(),
            runCoins = runCoins,
            bestScore = maxOf(bestScoreSnapshot, finalScore),
            totalCoins = totalCoins,
            speedMps = currentSpeed,
            scoreMultiplier = getScoreMultiplier(),
            maxMultiplierInRun = maxMultiplierInRun,
            activePowerUps = activePows,
            guardianProximity = prox,
            deathReason = deathReason,
            isNewBest = finalScore > bestScoreSnapshot && finalScore > 0L,
            bannerMessage = if (bannerTimer > 0f) bannerText else "",
            achievementToast = if (achievementToastTimer > 0f) achievementToastText else "",
            biomeName = segments[playerSegmentListIdx].biome.displayName,
            selectedSkinId = selectedSkinId,
            unlockedSkinIds = unlockedSkins,
            unlockedAchievementIds = unlockedAchievements,
            totalDistanceAllTime = totalDistanceAllTime,
            totalPowerUpsUsed = totalPowerUpsUsed,
            totalRuns = totalRuns,
            settings = settings
        )
    }

    private fun normalizeAngle(a: Float): Float {
        var r = a
        while (r > Math3D.PI) r -= Math3D.PI * 2f
        while (r < -Math3D.PI) r += Math3D.PI * 2f
        return r
    }

    companion object {
        const val GRAVITY = 38.5f
        const val JUMP_VELOCITY = 14.4f
        const val FAST_FALL_VY = -26.0f
        const val COYOTE_TIME_SEC = 0.09f
        const val JUMP_BUFFER_SEC = 0.16f
        const val SLIDE_DURATION_SEC = 0.72f
        const val PLAYER_STANDING_HEIGHT = 1.74f
        const val PLAYER_SLIDE_HEIGHT = 0.85f
        const val PLAYER_RADIUS = 0.24f
        const val LANE_SPRING_OMEGA = 22.0f
        const val LANE_SPRING_ZETA = 0.94f
        const val PENDULUM_FREQ = 3.2f
        const val PENDULUM_AMPLITUDE = 0.58f
        const val PENDULUM_PIVOT_Y = 3.20f
        const val PENDULUM_ARM_LENGTH = 2.15f
    }
}
