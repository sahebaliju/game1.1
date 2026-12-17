package com.example.game.engine

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import com.example.game.model.ObstacleType
import com.example.game.model.PlayerAnimState
import com.example.game.model.PowerUpType
import com.example.game.model.TrackBiome
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class TempleGLRenderer(
    private val engine: GameEngine,
    private val onFrameTick: (Float) -> Unit
) : GLSurfaceView.Renderer {

    @Volatile var selectedSkinId: String = "kaelen"

    private var programId = 0
    private var uMvpLoc = 0
    private var uModelLoc = 0
    private var uSunDirLoc = 0
    private var uTorchPosLoc = 0
    private var uFogColorLoc = 0
    private var uFogDensityLoc = 0
    private var uEmissiveLoc = 0
    private var uTintLoc = 0
    private var uQualityLoc = 0
    private var uCameraPosLoc = 0
    private var uTimeLoc = 0
    private var uRenderModeLoc = 0

    private lateinit var meshes: ProceduralMeshes

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private val rootMat = FloatArray(16)
    private val torsoMat = FloatArray(16)
    private val limbUpperMat = FloatArray(16)
    private val localMat = FloatArray(16)
    private val rollMat = FloatArray(16)
    private val tmpPos = Vec3()

    private var lastFrameNs = System.nanoTime()
    private var viewportAspect = 9f / 16f

    private var blendSlide = 0f
    private var blendJump = 0f
    private var blendHit = 0f
    private var blendIdle = 0f
    private var blendDeath = 0f
    private var blendLand = 0f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_BACK)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)

        programId = compileShaderProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        uMvpLoc = GLES30.glGetUniformLocation(programId, "uMVP")
        uModelLoc = GLES30.glGetUniformLocation(programId, "uModel")
        uSunDirLoc = GLES30.glGetUniformLocation(programId, "uSunDir")
        uTorchPosLoc = GLES30.glGetUniformLocation(programId, "uTorchPos")
        uFogColorLoc = GLES30.glGetUniformLocation(programId, "uFogColor")
        uFogDensityLoc = GLES30.glGetUniformLocation(programId, "uFogDensity")
        uEmissiveLoc = GLES30.glGetUniformLocation(programId, "uEmissive")
        uTintLoc = GLES30.glGetUniformLocation(programId, "uTint")
        uQualityLoc = GLES30.glGetUniformLocation(programId, "uQuality")
        uCameraPosLoc = GLES30.glGetUniformLocation(programId, "uCameraPos")
        uTimeLoc = GLES30.glGetUniformLocation(programId, "uTime")
        uRenderModeLoc = GLES30.glGetUniformLocation(programId, "uRenderMode")

        meshes = ProceduralMeshes()
        meshes.uploadAll()
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES30.glViewport(0, 0, width, height)
        viewportAspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
    }

    override fun onDrawFrame(gl: GL10?) {
        val nowNs = System.nanoTime()
        val dt = ((nowNs - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = nowNs

        onFrameTick(dt)

        val curBiome = engine.segments[engine.playerSegmentListIdx].biome
        val inCave = curBiome == TrackBiome.CAVE || curBiome == TrackBiome.UNDERGROUND_PASSAGE

        val fogR = if (inCave) 0.06f else 0.22f
        val fogG = if (inCave) 0.08f else 0.34f
        val fogB = if (inCave) 0.12f else 0.28f
        val fogDensity = if (inCave) 0.022f else 0.0115f

        GLES30.glClearColor(fogR, fogG, fogB, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        GLES30.glUseProgram(programId)

        Math3D.setPerspective(projMatrix, engine.cameraFov, viewportAspect, 0.35f, 195f)
        Math3D.setLookAt(
            viewMatrix,
            engine.cameraPos.x, engine.cameraPos.y, engine.cameraPos.z,
            engine.cameraTarget.x, engine.cameraTarget.y, engine.cameraTarget.z,
            0f, 1f, 0f
        )
        if (abs(engine.cameraRoll) > 0.001f) {
            Math3D.setTransform(rollMat, 0f, 0f, 0f, 0f, 0f, engine.cameraRoll, 1f, 1f, 1f)
            Math3D.multiply(vpMatrix, rollMat, viewMatrix)
            Math3D.multiply(vpMatrix, projMatrix, vpMatrix)
        } else {
            Math3D.multiply(vpMatrix, projMatrix, viewMatrix)
        }

        GLES30.glUniform3f(uSunDirLoc, 0.45f, 0.82f, 0.35f)
        val torchBob = sin(engine.worldTime * 11f) * 0.25f
        GLES30.glUniform3f(
            uTorchPosLoc,
            engine.playerWorldPos.x + torchBob,
            engine.playerWorldPos.y + 2.6f,
            engine.playerWorldPos.z - 2.0f
        )
        GLES30.glUniform3f(uFogColorLoc, fogR, fogG, fogB)
        GLES30.glUniform1f(uFogDensityLoc, fogDensity)
        GLES30.glUniform1i(uQualityLoc, engine.settings.graphicsQuality.shaderQuality)
        GLES30.glUniform3f(uCameraPosLoc, engine.cameraPos.x, engine.cameraPos.y, engine.cameraPos.z)
        GLES30.glUniform1f(uTimeLoc, engine.worldTime)
        GLES30.glUniform4f(uTintLoc, 1f, 1f, 1f, 1f)
        GLES30.glUniform1f(uEmissiveLoc, 0f)
        GLES30.glUniform1i(uRenderModeLoc, 0)

        if (!inCave) {
            GLES30.glDepthMask(false)
            GLES30.glDisable(GLES30.GL_CULL_FACE)
            Math3D.setTransformYaw(modelMatrix, engine.cameraPos.x, engine.cameraPos.y * 0.25f, engine.cameraPos.z, 0f)
            GLES30.glUniform1i(uRenderModeLoc, 1)
            drawMesh(meshes.skyDomeMesh, modelMatrix)

            GLES30.glUniform1i(uRenderModeLoc, 0)
            Math3D.setTransformYaw(modelMatrix, engine.cameraPos.x, 0f, engine.cameraPos.z, 0f)
            drawMesh(meshes.horizonSilhouetteMesh, modelMatrix)
            GLES30.glEnable(GLES30.GL_CULL_FACE)
            GLES30.glDepthMask(true)
        }

        val denseFoliage = engine.settings.graphicsQuality.denseFoliage
        val drawnCount = minOf(engine.segments.size, engine.settings.graphicsQuality.drawSegments)
        for (i in 0 until drawnCount) {
            val seg = engine.segments[i]
            if (!seg.active) continue
            drawTrackSegment(seg, denseFoliage)
        }

        drawPlayer(dt)
        drawGuardian()
        drawParticles()
    }

    private fun drawTrackSegment(seg: TrackSegment, denseFoliage: Boolean) {
        val baseMesh = meshes.biomeSlices[seg.biome] ?: return
        GLES30.glUniform1f(uEmissiveLoc, 0f)

        for (slice in 0 until TrackConstants.SLICES_PER_SEG) {
            val sMid = (slice + 0.5f) * TrackConstants.SLICE_LENGTH
            val yaw = seg.samplePoint(sMid, 0f, tmpPos)
            Math3D.setTransformYaw(modelMatrix, tmpPos.x, tmpPos.y, tmpPos.z, yaw)

            val missingLane = seg.sliceMissingLane[slice]
            val sliceMesh = when (missingLane) {
                0 -> meshes.brokenBridgeLeftMesh
                1 -> meshes.brokenBridgeCenterMesh
                2 -> meshes.brokenBridgeRightMesh
                else -> baseMesh
            }
            drawMesh(sliceMesh, modelMatrix)

            if (seg.biome == TrackBiome.WATER_CROSSING) {
                val shimmer = sin(engine.worldTime * 4f + sMid) * 0.025f
                Math3D.setTransformYaw(modelMatrix, tmpPos.x, tmpPos.y + shimmer, tmpPos.z, yaw)
                GLES30.glUniform1i(uRenderModeLoc, 2)
                GLES30.glUniform1f(uEmissiveLoc, 0.12f)
                drawMesh(meshes.waterSliceMesh, modelMatrix)
                GLES30.glUniform1f(uEmissiveLoc, 0f)
                GLES30.glUniform1i(uRenderModeLoc, 0)
            }
        }

        for (prop in seg.props) {
            if (!prop.active) continue
            if (prop.denseOnly && !denseFoliage) continue

            val yaw = seg.samplePoint(prop.localS, prop.lateralOffset, tmpPos)
            tmpPos.y += prop.baseY

            if (prop.kind == PropKind.SUN_RAY) {
                Math3D.setTransform(modelMatrix, tmpPos.x, tmpPos.y, tmpPos.z, 0.15f, yaw, prop.yawOffset, 1f, 1f, 1f)
                GLES30.glUniform1f(uEmissiveLoc, 0.95f)
                GLES30.glDepthMask(false)
                drawMesh(meshes.sunRayMesh, modelMatrix)
                GLES30.glDepthMask(true)
                GLES30.glUniform1f(uEmissiveLoc, 0f)
                continue
            }

            Math3D.setTransformYaw(modelMatrix, tmpPos.x, tmpPos.y, tmpPos.z, yaw + prop.yawOffset, prop.scale, prop.scale, prop.scale)
            val propMesh = when (prop.kind) {
                PropKind.TREE_TALL -> meshes.treeTallMesh
                PropKind.TREE_BROAD -> meshes.treeBroadMesh
                PropKind.BUSH_CLUSTER -> meshes.bushClusterMesh
                PropKind.FALLEN_BRANCH -> meshes.fallenBranchMesh
                PropKind.ROCK_SMALL -> meshes.rockSmallMesh
                PropKind.ROCK_MEDIUM -> meshes.rockMediumMesh
                PropKind.ROCK_LARGE -> meshes.rockLargeMesh
                PropKind.ANCIENT_PILLAR -> meshes.ancientPillarMesh
                PropKind.BROKEN_PILLAR -> meshes.brokenPillarMesh
                PropKind.STONE_STATUE -> meshes.stoneStatueMesh
                PropKind.RUINED_WALL -> meshes.ruinedWallMesh
                PropKind.TORCH -> meshes.torchStandMesh
                PropKind.TEMPLE_GATE_ARCH -> meshes.templeGateArchMesh
                PropKind.HANGING_VINES -> meshes.hangingVinesMesh
                PropKind.CLIFF_WALL -> meshes.cliffWallMesh
                PropKind.SUN_RAY -> meshes.sunRayMesh
            }
            drawMesh(propMesh, modelMatrix)

            if (prop.kind == PropKind.TORCH) {
                val flicker = 0.92f + 0.22f * sin(engine.worldTime * 15f + prop.localS)
                Math3D.setTransformYaw(modelMatrix, tmpPos.x, tmpPos.y + 1.98f, tmpPos.z, yaw, flicker, flicker * 1.15f, flicker)
                GLES30.glUniform1f(uEmissiveLoc, 0.95f)
                drawMesh(meshes.torchFlameMesh, modelMatrix)
                GLES30.glUniform1f(uEmissiveLoc, 0f)
            }
        }

        for (obs in seg.obstacles) {
            if (!obs.active || obs.smashed) continue
            val lat = TrackConstants.laneToOffset(obs.lane) + obs.dynamicLateralOffset
            val yaw = seg.samplePoint(obs.localS, lat, tmpPos)
            val obsMesh = meshes.obstacleMeshes[obs.type] ?: continue

            // Draw pulsing floor warning markers ahead of dangerous special obstacles
            if (obs.type in setOf(
                    ObstacleType.MOVING_SENTINEL,
                    ObstacleType.ROLLING_ROCK,
                    ObstacleType.SWINGING_PENDULUM,
                    ObstacleType.COLLAPSING_BRIDGE
                )
            ) {
                val pulse = 0.5f + 0.5f * sin(engine.worldTime * 10f)
                seg.samplePoint(obs.localS - 1.5f, TrackConstants.laneToOffset(obs.lane), tmpPos)
                Math3D.setTransformYaw(modelMatrix, tmpPos.x, tmpPos.y + 0.02f, tmpPos.z, yaw)
                GLES30.glUniform4f(uTintLoc, 1f, 0.45f + pulse * 0.45f, 0.2f, 0.85f)
                GLES30.glUniform1f(uEmissiveLoc, 0.8f)
                drawMesh(meshes.warningStripMesh, modelMatrix)
                GLES30.glUniform4f(uTintLoc, 1f, 1f, 1f, 1f)
                GLES30.glUniform1f(uEmissiveLoc, 0f)
                seg.samplePoint(obs.localS, lat, tmpPos)
            }

            when (obs.type) {
                ObstacleType.ROLLING_ROCK -> {
                    Math3D.setTransform(modelMatrix, tmpPos.x, tmpPos.y + 0.92f, tmpPos.z, obs.rollAngle, yaw, 0f, 1f, 1f, 1f)
                }
                ObstacleType.SWINGING_PENDULUM -> {
                    val swingRoll = sin(engine.worldTime * GameEngine.PENDULUM_FREQ + obs.movePhase) * GameEngine.PENDULUM_AMPLITUDE
                    seg.samplePoint(obs.localS, TrackConstants.laneToOffset(obs.lane), tmpPos)
                    Math3D.setTransform(modelMatrix, tmpPos.x, tmpPos.y + GameEngine.PENDULUM_PIVOT_Y, tmpPos.z, 0f, yaw, swingRoll, 1f, 1f, 1f)
                }
                else -> {
                    Math3D.setTransformYaw(modelMatrix, tmpPos.x, tmpPos.y, tmpPos.z, yaw)
                }
            }

            val emissive = if (obs.type == ObstacleType.FIRE_TRAP || obs.type == ObstacleType.MOVING_SENTINEL) 0.50f else 0f
            GLES30.glUniform1f(uEmissiveLoc, emissive)
            drawMesh(obsMesh, modelMatrix)
            GLES30.glUniform1f(uEmissiveLoc, 0f)

            if (obs.type == ObstacleType.ROLLING_ROCK || obs.type == ObstacleType.SWINGING_PENDULUM) {
                seg.samplePoint(obs.localS, lat, tmpPos)
                Math3D.setTransformYaw(modelMatrix, tmpPos.x, tmpPos.y + 0.03f, tmpPos.z, yaw, 1.45f, 1f, 1.45f)
                drawMesh(meshes.shadowDiskMesh, modelMatrix)
            }
        }

        val coinRot = engine.worldTime * 3.6f
        for (coin in seg.coins) {
            if (!coin.active) continue
            val bob = sin(engine.worldTime * 4.5f + coin.localS) * 0.08f
            val scale = if (coin.collected) (1f + coin.collectAnim * 0.7f) * (1f - coin.collectAnim) else 1f
            val rise = if (coin.collected) coin.collectAnim * 0.9f else 0f
            Math3D.setTransform(
                modelMatrix,
                coin.worldPos.x, coin.worldPos.y + bob + rise, coin.worldPos.z,
                0f, coinRot + coin.localS * 0.18f, 0f,
                scale, scale, scale
            )
            GLES30.glUniform1f(uEmissiveLoc, 0.52f)
            drawMesh(meshes.coinMesh, modelMatrix)
        }
        GLES30.glUniform1f(uEmissiveLoc, 0f)

        for (pu in seg.powerUps) {
            if (!pu.active || pu.collected) continue
            val yaw = seg.samplePoint(pu.localS, TrackConstants.laneToOffset(pu.lane), tmpPos)
            val bob = sin(engine.worldTime * 3.5f) * 0.16f
            Math3D.setTransform(
                modelMatrix,
                tmpPos.x, tmpPos.y + pu.heightY + bob, tmpPos.z,
                0f, yaw + engine.worldTime * 2.4f, 0f,
                1.15f, 1.15f, 1.15f
            )
            GLES30.glUniform1f(uEmissiveLoc, 0.68f)
            val puMesh = meshes.powerUpMeshes[pu.type] ?: continue
            drawMesh(puMesh, modelMatrix)
            GLES30.glUniform1f(uEmissiveLoc, 0f)

            Math3D.setTransformYaw(modelMatrix, tmpPos.x, tmpPos.y + 0.03f, tmpPos.z, yaw, 0.85f, 1f, 0.85f)
            drawMesh(meshes.shadowDiskMesh, modelMatrix)
        }
    }

    private fun drawPlayer(dt: Float) {
        val skinMeshes = meshes.skinMeshes[selectedSkinId] ?: meshes.skinMeshes.values.first()

        val rate = (dt * 15f).coerceAtMost(1f)
        blendSlide = Math3D.lerp(blendSlide, if (engine.animState == PlayerAnimState.SLIDE) 1f else 0f, rate)
        blendJump = Math3D.lerp(blendJump, if (engine.animState == PlayerAnimState.JUMP || engine.animState == PlayerAnimState.FALL) 1f else 0f, rate)
        blendHit = Math3D.lerp(blendHit, if (engine.animState == PlayerAnimState.HIT) 1f else 0f, rate)
        blendIdle = Math3D.lerp(blendIdle, if (engine.animState == PlayerAnimState.IDLE) 1f else 0f, rate)
        blendDeath = Math3D.lerp(blendDeath, if (engine.animState == PlayerAnimState.DEATH) 1f else 0f, rate)
        blendLand = Math3D.lerp(blendLand, if (engine.animState == PlayerAnimState.LANDING) 1f else 0f, rate)

        val px = engine.playerWorldPos.x
        val py = engine.playerWorldPos.y
        val pz = engine.playerWorldPos.z
        val pYaw = engine.playerYaw

        // Contact shadow remains anchored on the ground plane while shrinking smoothly with jump height
        val groundY = py - engine.playerY
        val shadowScale = Math3D.clamp(1.05f - engine.playerY * 0.22f, 0.40f, 1.08f)
        Math3D.setTransformYaw(modelMatrix, px, groundY + 0.03f, pz, pYaw, shadowScale, 1f, shadowScale)
        GLES30.glUniform1f(uEmissiveLoc, 0f)
        drawMesh(meshes.shadowDiskMesh, modelMatrix)

        if (engine.invulnTimer > 0f && ((engine.worldTime * 16f).toInt() % 2 == 0)) {
            GLES30.glUniform4f(uTintLoc, 1.0f, 0.7f, 0.7f, 0.7f)
        }

        val phase = engine.runAnimPhase
        val stride = sin(phase) * (1f - blendIdle) * (1f - blendDeath)
        val breath = sin(engine.worldTime * 2.8f) * 0.02f * blendIdle
        val bob = abs(cos(phase)) * 0.07f * (1f - blendJump) * (1f - blendSlide) * (1f - blendIdle) * (1f - blendDeath)

        val rootY = py + bob + breath - blendSlide * 0.46f - blendLand * 0.14f - blendDeath * 0.50f
        val rootPitch = Math3D.lerp(-0.14f, 0.92f, blendSlide) * (1f - blendIdle) + blendJump * 0.10f - blendHit * 0.35f + blendDeath * 1.30f
        Math3D.setTransform(rootMat, px, rootY, pz, rootPitch, pYaw, engine.laneBankAngle, 1f, 1f, 1f)

        // Hip / Torso pivot at y = 0.84m above sole with natural athletic counter-twist
        val torsoTwist = stride * 0.12f * (1f - blendSlide)
        Math3D.setTransform(localMat, 0f, 0.84f, 0f, 0f, torsoTwist, 0f, 1f, 1f, 1f)
        Math3D.multiply(torsoMat, rootMat, localMat)
        drawMesh(skinMeshes.torso, torsoMat)

        // Neck & Sculpted Human Head at y = 0.58m above hip pivot (head stabilizes forward against shoulder twist)
        Math3D.setTransform(localMat, 0f, 0.58f, 0f, -rootPitch * 0.40f, -torsoTwist * 0.72f, 0f, 1f, 1f, 1f)
        Math3D.multiply(modelMatrix, torsoMat, localMat)
        drawMesh(skinMeshes.head, modelMatrix)

        // Scarf / Explorer Cape trailing behind the BACK (+Z)
        val capeFlutter = -0.38f - sin(engine.worldTime * 15f) * 0.16f - (engine.currentSpeed / 38f) * 0.34f * (1f - blendIdle)
        Math3D.setTransform(localMat, 0f, 0.53f, 0.12f, capeFlutter, 0f, 0f, 1f, 1f, 1f)
        Math3D.multiply(modelMatrix, torsoMat, localMat)
        drawMesh(skinMeshes.cape, modelMatrix)

        // Arms (Left = -X, Right = +X) with natural human inward elbow adduction
        val runArmL = -stride * 0.90f
        val runArmR = stride * 0.90f
        val armLx = Math3D.lerp(runArmL, 1.05f, blendJump) * (1f - blendSlide) - blendSlide * 0.65f + blendDeath * 0.9f
        val armRx = Math3D.lerp(runArmR, 0.72f, blendJump) * (1f - blendSlide) + blendSlide * 0.35f + blendDeath * 0.7f
        val elbowBend = Math3D.lerp(0.84f * (1f - blendIdle * 0.65f), 0.58f, blendJump)

        Math3D.setTransform(localMat, -0.23f, 0.51f, 0f, armLx, 0f, -0.09f - blendDeath * 0.45f, 1f, 1f, 1f)
        Math3D.multiply(limbUpperMat, torsoMat, localMat)
        drawMesh(skinMeshes.armUpper, limbUpperMat)
        Math3D.setTransform(localMat, 0f, -0.27f, 0f, elbowBend, 0f, 0.10f * (1f - blendIdle), 1f, 1f, 1f)
        Math3D.multiply(modelMatrix, limbUpperMat, localMat)
        drawMesh(skinMeshes.armLower, modelMatrix)

        Math3D.setTransform(localMat, 0.23f, 0.51f, 0f, armRx, 0f, 0.09f + blendDeath * 0.45f, 1f, 1f, 1f)
        Math3D.multiply(limbUpperMat, torsoMat, localMat)
        drawMesh(skinMeshes.armUpper, limbUpperMat)
        Math3D.setTransform(localMat, 0f, -0.27f, 0f, elbowBend, 0f, -0.10f * (1f - blendIdle), 1f, 1f, 1f)
        Math3D.multiply(modelMatrix, limbUpperMat, localMat)
        drawMesh(skinMeshes.armLower, modelMatrix)

        // Legs (Left = -X, Right = +X, hip pivot at y = 0.84m, knee at -0.41m)
        val runLegL = stride * 0.92f
        val runLegR = -stride * 0.92f
        val legLx = Math3D.lerp(Math3D.lerp(runLegL, 0.82f, blendJump), 1.26f, blendSlide) * (1f - blendDeath)
        val legRx = Math3D.lerp(Math3D.lerp(runLegR, -0.38f, blendJump), 0.52f, blendSlide) * (1f - blendDeath)
        val kneeL = Math3D.lerp(Math3D.lerp(-0.42f - maxOf(0f, -stride) * 0.65f, -0.78f, blendJump), -0.24f, blendSlide) * (1f - blendIdle) - blendLand * 0.52f
        val kneeR = Math3D.lerp(Math3D.lerp(-0.42f - maxOf(0f, stride) * 0.65f, -0.52f, blendJump), -0.92f, blendSlide) * (1f - blendIdle) - blendLand * 0.52f

        Math3D.setTransform(localMat, -0.11f, 0.84f, 0f, legLx, 0f, 0f, 1f, 1f, 1f)
        Math3D.multiply(limbUpperMat, rootMat, localMat)
        drawMesh(skinMeshes.legUpper, limbUpperMat)
        Math3D.setTransform(localMat, 0f, -0.41f, 0f, kneeL, 0f, 0f, 1f, 1f, 1f)
        Math3D.multiply(modelMatrix, limbUpperMat, localMat)
        drawMesh(skinMeshes.legLower, modelMatrix)

        Math3D.setTransform(localMat, 0.11f, 0.84f, 0f, legRx, 0f, 0f, 1f, 1f, 1f)
        Math3D.multiply(limbUpperMat, rootMat, localMat)
        drawMesh(skinMeshes.legUpper, limbUpperMat)
        Math3D.setTransform(localMat, 0f, -0.41f, 0f, kneeR, 0f, 0f, 1f, 1f, 1f)
        Math3D.multiply(modelMatrix, limbUpperMat, localMat)
        drawMesh(skinMeshes.legLower, modelMatrix)

        GLES30.glUniform4f(uTintLoc, 1f, 1f, 1f, 1f)

        if ((engine.powerUpTimers[PowerUpType.SHIELD] ?: 0f) > 0f) {
            val pulse = 1.0f + sin(engine.worldTime * 6f) * 0.05f
            Math3D.setTransform(modelMatrix, px, py + 0.90f - blendSlide * 0.35f, pz, 0f, engine.worldTime * 1.4f, 0f, pulse, pulse, pulse)
            GLES30.glUniform1f(uEmissiveLoc, 0.65f)
            GLES30.glDepthMask(false)
            drawMesh(meshes.shieldBubbleMesh, modelMatrix)
            GLES30.glDepthMask(true)
            GLES30.glUniform1f(uEmissiveLoc, 0f)
        }
    }

    private fun drawGuardian() {
        val gx = engine.guardianWorldPos.x
        val gz = engine.guardianWorldPos.z
        val gYaw = engine.guardianYaw
        val phase = engine.guardianAnimPhase
        val stride = sin(phase)
        val stompBob = abs(cos(phase)) * 0.16f
        val breathScale = 1.04f + sin(engine.worldTime * 3.4f) * 0.03f

        Math3D.setTransformYaw(modelMatrix, gx, 0.04f, gz, gYaw, 1.8f, 1f, 1.8f)
        drawMesh(meshes.shadowDiskMesh, modelMatrix)

        Math3D.setTransform(rootMat, gx, stompBob, gz, -0.16f, gYaw, 0f, breathScale, breathScale, breathScale)

        Math3D.setTransform(localMat, 0f, 0.78f, 0f, 0f, stride * 0.08f, 0f, 1f, 1f, 1f)
        Math3D.multiply(torsoMat, rootMat, localMat)
        GLES30.glUniform1f(uEmissiveLoc, 0.18f)
        drawMesh(meshes.guardianTorsoMesh, torsoMat)

        Math3D.setTransform(localMat, 0f, 1.24f, -0.05f, 0.12f, 0f, 0f, 1f, 1f, 1f)
        Math3D.multiply(modelMatrix, torsoMat, localMat)
        GLES30.glUniform1f(uEmissiveLoc, 0.32f)
        drawMesh(meshes.guardianHeadMesh, modelMatrix)
        GLES30.glUniform1f(uEmissiveLoc, 0f)

        Math3D.setTransform(localMat, -0.90f, 1.00f, 0f, -stride * 0.75f + 0.35f, 0f, -0.14f, 1f, 1f, 1f)
        Math3D.multiply(modelMatrix, torsoMat, localMat)
        drawMesh(meshes.guardianArmMesh, modelMatrix)

        Math3D.setTransform(localMat, 0.90f, 1.00f, 0f, stride * 0.75f + 0.35f, 0f, 0.14f, 1f, 1f, 1f)
        Math3D.multiply(modelMatrix, torsoMat, localMat)
        drawMesh(meshes.guardianArmMesh, modelMatrix)

        Math3D.setTransform(localMat, -0.40f, 0.78f, 0f, stride * 0.82f, 0f, 0f, 1f, 1f, 1f)
        Math3D.multiply(modelMatrix, rootMat, localMat)
        drawMesh(meshes.guardianLegMesh, modelMatrix)

        Math3D.setTransform(localMat, 0.40f, 0.78f, 0f, -stride * 0.82f, 0f, 0f, 1f, 1f, 1f)
        Math3D.multiply(modelMatrix, rootMat, localMat)
        drawMesh(meshes.guardianLegMesh, modelMatrix)

        GLES30.glUniform1f(uEmissiveLoc, 0.95f)
        for (i in 0 until 4) {
            val a = engine.worldTime * 3.2f + i * Math3D.HALF_PI
            val rx = gx + cos(a) * 1.45f
            val rz = gz + sin(a) * 1.45f
            val ry = 1.6f + sin(engine.worldTime * 5f + i) * 0.25f
            Math3D.setTransform(modelMatrix, rx, ry, rz, a, a, 0f, 1f, 1f, 1f)
            drawMesh(meshes.guardianRingMesh, modelMatrix)
        }
        GLES30.glUniform1f(uEmissiveLoc, 0f)
    }

    private fun drawParticles() {
        val ps = engine.particles
        GLES30.glUniform1f(uEmissiveLoc, 0.75f)
        for (p in ps.particles) {
            if (!p.active) continue
            val lifeFrac = Math3D.clamp(p.life / p.maxLife, 0f, 1f)
            val r = ((p.colorArgb ushr 16) and 0xFF) / 255f
            val g = ((p.colorArgb ushr 8) and 0xFF) / 255f
            val b = (p.colorArgb and 0xFF) / 255f
            val sz = p.size * (0.4f + 0.6f * lifeFrac)
            GLES30.glUniform4f(uTintLoc, r, g, b, lifeFrac)
            Math3D.setTransform(modelMatrix, p.x, p.y, p.z, p.rotY, p.rotY, 0f, sz, sz, sz)
            drawMesh(meshes.particleCubeMesh, modelMatrix)
        }
        GLES30.glUniform4f(uTintLoc, 1f, 1f, 1f, 1f)
        GLES30.glUniform1f(uEmissiveLoc, 0f)
    }

    private fun drawMesh(mesh: Mesh, worldTransform: FloatArray) {
        Math3D.multiply(mvpMatrix, vpMatrix, worldTransform)
        GLES30.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
        GLES30.glUniformMatrix4fv(uModelLoc, 1, false, worldTransform, 0)
        mesh.draw()
    }

    private fun compileShaderProgram(vsSrc: String, fsSrc: String): Int {
        val vs = compileShader(GLES30.GL_VERTEX_SHADER, vsSrc)
        val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, fsSrc)
        val prog = GLES30.glCreateProgram()
        GLES30.glAttachShader(prog, vs)
        GLES30.glAttachShader(prog, fs)
        GLES30.glLinkProgram(prog)
        GLES30.glDeleteShader(vs)
        GLES30.glDeleteShader(fs)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, src)
        GLES30.glCompileShader(shader)
        return shader
    }

    companion object {
        private const val VERTEX_SHADER = """#version 300 es
            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec3 aNormal;
            layout(location = 2) in vec4 aColor;

            uniform mat4 uMVP;
            uniform mat4 uModel;

            out vec3 vWorldPos;
            out vec3 vNormal;
            out vec4 vColor;

            void main() {
                vec4 worldPos = uModel * vec4(aPos, 1.0);
                vWorldPos = worldPos.xyz;
                vNormal = normalize(mat3(uModel) * aNormal);
                vColor = aColor;
                gl_Position = uMVP * vec4(aPos, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """#version 300 es
            #ifdef GL_FRAGMENT_PRECISION_HIGH
            precision highp float;
            #else
            precision mediump float;
            #endif

            in vec3 vWorldPos;
            in vec3 vNormal;
            in vec4 vColor;

            uniform vec3 uSunDir;
            uniform vec3 uTorchPos;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform float uEmissive;
            uniform vec4 uTint;
            uniform int uQuality;
            uniform vec3 uCameraPos;
            uniform float uTime;
            uniform int uRenderMode;

            out vec4 fragColor;

            float hash3(vec3 p) {
                p = fract(p * 0.3183099 + 0.1);
                p *= 17.0;
                return fract(p.x * p.y * p.z * (p.x + p.y + p.z));
            }

            float noise3(vec3 x) {
                vec3 i = floor(x);
                vec3 f = fract(x);
                f = f * f * (3.0 - 2.0 * f);
                return mix(
                    mix(mix(hash3(i + vec3(0.0,0.0,0.0)), hash3(i + vec3(1.0,0.0,0.0)), f.x),
                        mix(hash3(i + vec3(0.0,1.0,0.0)), hash3(i + vec3(1.0,1.0,0.0)), f.x), f.y),
                    mix(mix(hash3(i + vec3(0.0,0.0,1.0)), hash3(i + vec3(1.0,0.0,1.0)), f.x),
                        mix(hash3(i + vec3(0.0,1.0,1.0)), hash3(i + vec3(1.0,1.0,1.0)), f.x), f.y),
                    f.z
                );
            }

            vec3 acesFilmic(vec3 x) {
                float a = 2.51;
                float b = 0.03;
                float c = 2.43;
                float d = 0.59;
                float e = 0.14;
                return clamp((x * (a * x + b)) / (x * (c * x + d) + e), 0.0, 1.0);
            }

            void main() {
                vec3 L = normalize(uSunDir);
                vec3 V = normalize(uCameraPos - vWorldPos);

                if (uRenderMode == 1) {
                    // Sky dome: warm sun disc, atmospheric Mie halo & soft drifting clouds
                    vec3 rayDir = normalize(vWorldPos - uCameraPos);
                    float sunAmt = max(dot(rayDir, L), 0.0);
                    vec3 skyCol = vColor.rgb;
                    skyCol += vec3(1.0, 0.78, 0.44) * pow(sunAmt, 10.0) * 0.42;
                    skyCol += vec3(1.0, 0.96, 0.84) * pow(sunAmt, 120.0) * 1.15;
                    if (rayDir.y > 0.04) {
                        vec2 cloudUv = rayDir.xz / (rayDir.y + 0.18) * 1.6 + vec2(uTime * 0.015, uTime * 0.008);
                        float cNoise = noise3(vec3(cloudUv * 2.2, 1.5)) * 0.65 + noise3(vec3(cloudUv * 4.5, 3.1)) * 0.35;
                        float cloudMask = smoothstep(0.54, 0.82, cNoise) * smoothstep(0.04, 0.28, rayDir.y);
                        skyCol = mix(skyCol, vec3(0.96, 0.95, 0.89), cloudMask * 0.55);
                    }
                    fragColor = vec4(acesFilmic(skyCol), 1.0);
                    return;
                }

                vec3 N = normalize(vNormal);
                vec4 baseCol = vColor * uTint;

                if (uRenderMode == 2) {
                    // Animated rippling water with Fresnel sky reflection & crisp sun glints
                    float w1 = sin(vWorldPos.x * 3.8 + uTime * 3.2) * cos(vWorldPos.z * 3.2 - uTime * 2.6);
                    float w2 = sin(vWorldPos.x * 7.5 - uTime * 4.1 + vWorldPos.z * 5.1);
                    vec3 waterN = normalize(vec3((w1 + w2 * 0.5) * 0.14, 1.0, (w1 - w2 * 0.5) * 0.14));
                    float fresnel = pow(1.0 - max(dot(waterN, V), 0.0), 3.0);
                    vec3 Hw = normalize(L + V);
                    float glint = pow(max(dot(waterN, Hw), 0.0), 64.0) * 1.4;
                    vec3 deepWater = vec3(0.07, 0.25, 0.31);
                    vec3 skyReflect = vec3(0.54, 0.76, 0.72);
                    vec3 waterRgb = mix(deepWater, skyReflect, clamp(fresnel * 0.85 + 0.15, 0.0, 1.0));
                    waterRgb += vec3(1.0, 0.95, 0.80) * glint;
                    float camDistW = length(uCameraPos - vWorldPos);
                    float fogW = clamp(1.0 - exp(-pow(camDistW * uFogDensity, 1.45)), 0.0, 1.0);
                    fragColor = vec4(acesFilmic(mix(waterRgb, uFogColor, fogW)), 0.82);
                    return;
                }

                // Multi-scale world-space procedural micro-detail & bump relief for stone, soil, moss, and bark
                float n1 = noise3(vWorldPos * 2.6);
                float n2 = (uQuality >= 1) ? noise3(vWorldPos * 8.2) : 0.5;
                float microDetail = 0.88 + n1 * 0.18 + n2 * 0.08;

                if (uQuality >= 1 && uEmissive < 0.05) {
                    float nx = noise3((vWorldPos + vec3(0.08, 0.0, 0.0)) * 3.8) - n1;
                    float nz = noise3((vWorldPos + vec3(0.0, 0.0, 0.08)) * 3.8) - n1;
                    N = normalize(N + vec3(-nx, 0.0, -nz) * 0.45);
                }

                // Soft dappled jungle canopy sunlight across outdoor ground
                float canopyWave = sin(vWorldPos.x * 0.55 + vWorldPos.z * 0.42) * cos(vWorldPos.z * 0.38 - vWorldPos.x * 0.31);
                float canopyShade = (uFogDensity < 0.015) ? (0.86 + 0.18 * canopyWave) : 1.0;

                float hemi = 0.5 + 0.5 * N.y;
                vec3 ambient = mix(vec3(0.15, 0.21, 0.16), vec3(0.46, 0.46, 0.40), hemi);

                float diff = max(dot(N, L), 0.0);
                vec3 sunLight = vec3(1.18, 1.02, 0.82) * diff * canopyShade;

                vec3 H = normalize(L + V);
                float spec = pow(max(dot(N, H), 0.0), 28.0) * 0.16 * canopyShade;

                vec3 torchLight = vec3(0.0);
                if (uQuality >= 1) {
                    vec3 toTorch = uTorchPos - vWorldPos;
                    float distT = length(toTorch);
                    vec3 torchDir = toTorch / max(distT, 0.001);
                    float atten = 1.0 / (1.0 + 0.055 * distT + 0.015 * distT * distT);
                    float tDiff = max(dot(N, torchDir), 0.0);
                    torchLight = vec3(1.22, 0.62, 0.25) * tDiff * atten;
                }

                vec3 surfaceRgb = baseCol.rgb * microDetail;
                vec3 lit = surfaceRgb * (ambient + sunLight * 0.82 + torchLight) + vec3(1.0, 0.92, 0.78) * spec;
                vec3 finalRgb = mix(lit, baseCol.rgb * 1.35, uEmissive);

                // Distance + low-altitude atmospheric valley mist
                float camDist = length(uCameraPos - vWorldPos);
                float distFog = 1.0 - exp(-pow(camDist * uFogDensity, 1.45));
                float heightMist = exp(-max(vWorldPos.y + 1.5, 0.0) * 0.35) * clamp(camDist * 0.014, 0.0, 0.45);
                float fogFactor = clamp(max(distFog, heightMist), 0.0, 1.0);
                vec3 mistColor = uFogColor + vec3(0.08, 0.06, 0.02) * max(dot(normalize(vWorldPos - uCameraPos), L), 0.0);
                finalRgb = mix(finalRgb, mistColor, fogFactor);

                fragColor = vec4(acesFilmic(finalRgb), baseCol.a);
            }
        """
    }
}
