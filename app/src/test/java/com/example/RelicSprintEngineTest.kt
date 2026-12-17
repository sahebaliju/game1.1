package com.example

import com.example.game.engine.GameEngine
import com.example.game.engine.TrackConstants
import com.example.game.engine.TrackGenerator
import com.example.game.engine.TrackSegment
import com.example.game.engine.Vec3
import com.example.game.model.CharacterCatalog
import com.example.game.model.GameState
import com.example.game.model.LaneAction
import com.example.game.model.PlayerAnimState
import com.example.game.model.PowerUpType
import com.example.game.model.TrackBiome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class RelicSprintEngineTest {

    @Test
    fun trackGeneratorNeverSpawnsImpossibleRowOrJumpToSlideTrap() {
        val gen = TrackGenerator(Random(1234))
        var prevFullForced = false
        for (step in 0 until 600) {
            val biome = TrackBiome.entries[step % TrackBiome.entries.size]
            val difficulty = (step / 600f).coerceIn(0f, 1f)
            val row = gen.generateValidatedRow(biome, difficulty)
            val hasLegalAction = row.any { it != LaneAction.BLOCKED }
            assertTrue("Row $step in $biome had all 3 lanes blocked!", hasLegalAction)

            val allJump = row.all { it == LaneAction.JUMP_ONLY }
            val allSlide = row.all { it == LaneAction.SLIDE_ONLY }
            if (prevFullForced) {
                assertFalse("Back-to-back full forced jump/slide at row $step!", allJump || allSlide)
            }
            prevFullForced = allJump || allSlide
        }
    }

    @Test
    fun curvedTrackSegmentsConnectSeamlessly() {
        val seg1 = TrackSegment()
        val seg2 = TrackSegment()
        seg1.reset(0, TrackBiome.LEFT_TURN, Vec3(0f, 0f, 0f), 0f, 0.72f, 0f)
        val endPos1 = Vec3()
        val endYaw1 = seg1.samplePoint(seg1.length, 0f, endPos1)

        seg2.reset(1, TrackBiome.RIGHT_TURN, endPos1, endYaw1, -0.72f, seg1.length)
        val startPos2 = Vec3()
        val startYaw2 = seg2.samplePoint(0f, 0f, startPos2)

        assertTrue(abs(endPos1.x - startPos2.x) < 1e-4f)
        assertTrue(abs(endPos1.z - startPos2.z) < 1e-4f)
        assertTrue(abs(endYaw1 - startYaw2) < 1e-4f)
    }

    @Test
    fun playerControlsPreventDoubleJumpAndFreezeDuringPause() {
        val engine = GameEngine()
        assertEquals(GameState.MENU, engine.gameState)

        engine.startNewRun(bestScore = 500L)
        assertEquals(GameState.PLAYING, engine.gameState)
        assertEquals(1, engine.targetLane)

        // Lane clamping & smooth switching
        engine.onMoveLeft()
        engine.onMoveLeft() // Extra left should clamp at 0
        assertEquals(0, engine.targetLane)
        engine.onMoveRight()
        engine.onMoveRight()
        engine.onMoveRight() // Extra right should clamp at 2
        assertEquals(2, engine.targetLane)

        // Jump & prevent mid-air double jump
        engine.onJump()
        assertFalse(engine.isGrounded)
        val initialVy = engine.playerVy
        for (i in 0 until 8) engine.update(0.016f)
        val midAirVy = engine.playerVy
        engine.onJump() // Attempt mid-air jump
        assertTrue("Double jump must not boost upward velocity mid-air", engine.playerVy <= midAirVy + 0.01f)
        assertTrue(initialVy > midAirVy)

        for (i in 0 until 60) engine.update(0.016f)
        assertTrue("Player should land cleanly", engine.isGrounded)
        assertEquals(0f, engine.playerY, 0.001f)

        // Slide
        engine.onSlide()
        assertTrue(engine.slideTimer > 0.5f)
        assertEquals(PlayerAnimState.RUN, engine.animState) // Updates on next tick
        engine.update(0.016f)
        assertEquals(PlayerAnimState.SLIDE, engine.animState)

        // Pause freezes score, timers, worldTime, and blocks movement
        engine.powerUpTimers[PowerUpType.SCORE_MULTIPLIER] = 5.0f
        engine.pauseGame()
        assertEquals(GameState.PAUSED, engine.gameState)
        val scoreWhilePaused = engine.runScore
        val timeWhilePaused = engine.worldTime
        val timerWhilePaused = engine.powerUpTimers[PowerUpType.SCORE_MULTIPLIER]!!
        val laneBeforeMove = engine.targetLane
        engine.onMoveLeft()
        engine.update(0.03f)
        assertEquals(laneBeforeMove, engine.targetLane)
        assertEquals(scoreWhilePaused, engine.runScore, 0.001)
        assertEquals(timeWhilePaused, engine.worldTime, 0.001f)
        assertEquals(timerWhilePaused, engine.powerUpTimers[PowerUpType.SCORE_MULTIPLIER]!!, 0.001f)

        engine.resumeGame()
        assertEquals(GameState.PLAYING, engine.gameState)
        assertEquals(3, engine.getScoreMultiplier())

        // Restart resets distance & coins
        engine.startNewRun(bestScore = 500L)
        assertEquals(0f, engine.distanceMeters, 0.001f)
        assertEquals(0, engine.runCoins)
        assertEquals(1, engine.targetLane)
    }

    @Test
    fun spawnedCoinsHaveValidPositionsAndAvoidBlockedObstacles() {
        val engine = GameEngine()
        engine.startNewRun(bestScore = 0L)
        var checkedCoins = 0
        for (seg in engine.segments) {
            for (coin in seg.coins) {
                if (!coin.active) continue
                checkedCoins++
                assertTrue("Coin height should be positive", coin.worldPos.y > 0.4f)
                assertTrue(
                    "Coin must stay inside track width",
                    abs(coin.laneOffset) <= TrackConstants.LANE_WIDTH + 0.05f
                )
            }
        }
        assertTrue("Expected coins to be spawned on track", checkedCoins > 5)
    }

    @Test
    fun cameraShowsEnemyForOneSecondThenFocusesUnobstructedHero() {
        val engine = GameEngine()

        // Menu camera should sit behind the hero with Guardian far behind the camera
        val menuCamDot =
            (engine.cameraPos.x - engine.playerWorldPos.x) * engine.playerForward.x +
            (engine.cameraPos.z - engine.playerWorldPos.z) * engine.playerForward.z
        assertTrue("Menu camera should be behind hero, was dot=$menuCamDot", menuCamDot < -3.0f)
        assertTrue("Guardian must stay behind menu camera", engine.guardianDistance > 6.0f)

        // Start run: 1-second enemy intro reveal from front-right angle
        engine.startNewRun(bestScore = 0L)
        assertEquals(1.0f, engine.introRevealTimer, 0.001f)
        assertTrue("Guardian should be close for 1s reveal", engine.guardianDistance < 4.5f)
        val introStartDot =
            (engine.cameraPos.x - engine.playerWorldPos.x) * engine.playerForward.x +
            (engine.cameraPos.z - engine.playerWorldPos.z) * engine.playerForward.z
        assertTrue("Intro camera should start ahead looking back at Guardian", introStartDot > 2.0f)

        // Mid-intro (~0.5s): still revealing enemy
        for (i in 0 until 25) engine.update(0.02f)
        assertTrue("Intro reveal timer should still be active at 0.5s", engine.introRevealTimer > 0.3f)
        val midIntroDot =
            (engine.cameraPos.x - engine.playerWorldPos.x) * engine.playerForward.x +
            (engine.cameraPos.z - engine.playerWorldPos.z) * engine.playerForward.z
        assertTrue("Camera should remain ahead during 1s enemy reveal", midIntroDot > 2.0f)

        // Advance past 1.0s intro + transition (~1.5s more = 2.0s total)
        for (i in 0 until 75) engine.update(0.02f)
        assertEquals(0f, engine.introRevealTimer, 0.001f)
        val chaseDot =
            (engine.cameraPos.x - engine.playerWorldPos.x) * engine.playerForward.x +
            (engine.cameraPos.z - engine.playerWorldPos.z) * engine.playerForward.z
        assertTrue("Camera should sit behind hero after 1s intro, was dot=$chaseDot", chaseDot < -3.5f)
        assertTrue(
            "Guardian (${engine.guardianDistance}) must drop behind camera (-chaseDot=${-chaseDot}) so hero is unobstructed",
            engine.guardianDistance > -chaseDot + 1.0f
        )
    }

    @Test
    fun physicalJumpUpdatesBothPlayerYAndWorldYAndLandsCleanly() {
        val engine = GameEngine()
        engine.startNewRun(bestScore = 0L)

        // Cannot jump while paused
        engine.pauseGame()
        engine.performJump()
        assertTrue(engine.isGrounded)
        assertEquals(0f, engine.playerY, 0.001f)

        engine.resumeGame()
        engine.onJump()
        assertFalse("Player must leave ground on jump", engine.isGrounded)
        assertTrue("Upward velocity must be positive", engine.playerVy > 10f)

        var maxWorldY = 0f
        var sawJumpState = false
        var sawFallState = false
        for (i in 0 until 80) {
            engine.update(0.016f)
            if (engine.playerWorldPos.y > maxWorldY) maxWorldY = engine.playerWorldPos.y
            assertEquals("playerWorldPos.y must mirror playerY", engine.playerY, engine.playerWorldPos.y, 0.001f)
            if (engine.animState == PlayerAnimState.JUMP) sawJumpState = true
            if (engine.animState == PlayerAnimState.FALL) sawFallState = true
            if (engine.isGrounded && i > 10) break
        }

        assertTrue("Character must physically rise off ground (maxWorldY=$maxWorldY)", maxWorldY > 2.2f)
        assertTrue("Expected JUMP state during ascent", sawJumpState)
        assertTrue("Expected FALL state during descent", sawFallState)
        assertTrue("Character should land back on ground", engine.isGrounded)
        assertEquals(0f, engine.playerWorldPos.y, 0.001f)

        // Settle landing timer -> returns to RUN
        for (i in 0 until 15) engine.update(0.016f)
        assertEquals(PlayerAnimState.RUN, engine.animState)

        // Jump buffer right before landing
        engine.performJump()
        for (i in 0 until 40) engine.update(0.016f)
        assertFalse(engine.isGrounded)
        engine.onJump() // Trigger buffer near landing
        for (i in 0 until 20) {
            engine.update(0.016f)
            if (!engine.isGrounded && engine.playerVy > 10f) break
        }
        assertFalse("Buffered jump should re-launch on touchdown", engine.isGrounded)
    }

    @Test
    fun proceduralCharacterAndMapMeshesBuildWithoutErrors() {
        val meshes = com.example.game.engine.ProceduralMeshes()
        assertEquals(CharacterCatalog.skins.size, meshes.skinMeshes.size)
        assertEquals(TrackBiome.entries.size, meshes.biomeSlices.size)
        assertTrue("Sky dome mesh empty", meshes.skyDomeMesh.indexCount > 100)
        assertTrue("Horizon silhouette mesh empty", meshes.horizonSilhouetteMesh.indexCount > 50)
        assertTrue("Water slice mesh empty", meshes.waterSliceMesh.indexCount > 6)
        for ((biome, sliceMesh) in meshes.biomeSlices) {
            assertTrue("Biome slice $biome empty", sliceMesh.indexCount > 24)
        }
        for ((id, charMesh) in meshes.skinMeshes) {
            assertTrue("Head mesh empty for $id", charMesh.head.indexCount > 30)
            assertTrue("Torso mesh empty for $id", charMesh.torso.indexCount > 30)
            assertTrue("ArmUpper mesh empty for $id", charMesh.armUpper.indexCount > 30)
            assertTrue("ArmLower mesh empty for $id", charMesh.armLower.indexCount > 30)
            assertTrue("LegUpper mesh empty for $id", charMesh.legUpper.indexCount > 30)
            assertTrue("LegLower mesh empty for $id", charMesh.legLower.indexCount > 30)
            assertTrue("Cape mesh empty for $id", charMesh.cape.indexCount > 12)
        }
    }

    @Test
    fun jisanUnlocksAt500CoinsAndGrantsEnhancedPowers() {
        val jisan = CharacterCatalog.byId("jisan")
        assertEquals("jisan", jisan.id)
        assertEquals(500, jisan.costCoins)
        assertEquals(2, jisan.coinMultiplier)
        assertEquals(1, jisan.bonusScoreMult)
        assertTrue(jisan.startsWithShield)
        assertTrue(jisan.powerDurationBoost >= 1.5f)
        assertTrue(jisan.magnetAuraRange >= 3.5f)

        val engine = GameEngine()
        engine.activeSkinId = "jisan"
        engine.startNewRun(bestScore = 0L)

        // Starts with enhanced Shield + 2x base score multiplier
        val shieldTimer = engine.powerUpTimers[PowerUpType.SHIELD] ?: 0f
        assertTrue("Jisan must start with boosted Shield", shieldTimer > PowerUpType.SHIELD.baseDurationSec)
        assertEquals(2, engine.getScoreMultiplier())

        // Clear pre-spawned coins across segments for deterministic single-coin & magnet-aura test
        for (s in engine.segments) {
            for (c in s.coins) {
                c.active = false
            }
        }
        val seg = engine.segments[engine.playerSegmentListIdx]
        val coin = seg.coins[0]
        coin.active = true
        coin.collected = false
        coin.magnetAttracted = false
        coin.laneOffset = engine.laneOffset
        coin.heightY = 0.95f
        coin.localS = engine.playerLocalS + 0.1f

        val auraCoin = seg.coins[1]
        auraCoin.active = true
        auraCoin.collected = false
        auraCoin.magnetAttracted = false
        auraCoin.laneOffset = 2.2f
        auraCoin.heightY = 0.95f
        auraCoin.localS = engine.playerLocalS + 3.0f

        engine.update(0.016f)
        assertEquals("Jisan must collect 2x coins per pickup", 2, engine.runCoins)
        assertTrue("Jisan magnet aura must attract nearby coins", auraCoin.magnetAttracted)
    }

    @Test
    fun sweptCollisionPreventsTunnelingAndJumpApexIsFrameRateIndependent() {
        // 1. Verify frame-rate-independent Velocity-Verlet jump apex (v0^2 / 2g ~= 2.693m)
        fun measureApex(dt: Float): Float {
            val e = GameEngine()
            e.startNewRun(0L)
            e.performJump()
            var maxY = 0f
            val steps = (1.0f / dt).toInt()
            for (i in 0 until steps) {
                e.update(dt)
                if (e.playerY > maxY) maxY = e.playerY
                if (e.isGrounded && i > 4) break
            }
            return maxY
        }
        val apex60 = measureApex(1f / 60f)
        val apex30 = measureApex(1f / 30f)
        assertTrue("Jump apex mismatch across frame rates: 60fps=$apex60 vs 30fps=$apex30", abs(apex60 - apex30) < 0.04f)
        assertEquals(2.693f, apex60, 0.05f)

        // 2. Verify zero tunneling at 38 m/s with max dt (1.71m step across a thin STONE_BLOCK)
        val engine = GameEngine()
        engine.startNewRun(0L)
        engine.introRevealTimer = 0f
        engine.invulnTimer = 0f
        engine.currentSpeed = 38.0f
        engine.baseSpeed = 38.0f
        val curSeg = engine.segments[engine.playerSegmentListIdx]
        val block = curSeg.obstacles[0]
        block.active = true
        block.hitRegistered = false
        block.smashed = false
        block.type = com.example.game.model.ObstacleType.STONE_BLOCK
        block.lane = 1
        block.localS = engine.playerLocalS + 0.85f
        block.dynamicLateralOffset = 0f

        engine.update(0.045f) // Single step moves ~1.71m straight past +0.85m
        assertEquals("Swept collision must catch obstacle at max speed without tunneling", GameState.GAME_OVER, engine.gameState)

        // 3. Smooth spring-damper lane switch stays within playable corridor [-2.2, +2.2]
        val laneEngine = GameEngine()
        laneEngine.startNewRun(0L)
        laneEngine.onMoveRight()
        for (i in 0 until 25) {
            laneEngine.update(0.016f)
            assertTrue("Lane offset exceeded right boundary", laneEngine.laneOffset <= TrackConstants.LANE_WIDTH + 1e-4f)
        }
        assertEquals(TrackConstants.LANE_WIDTH, laneEngine.laneOffset, 0.05f)
    }
}


