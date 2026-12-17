package com.example.game.engine

import com.example.game.model.ObstacleType
import com.example.game.model.PowerUpType
import com.example.game.model.TrackBiome
import kotlin.math.abs

enum class PropKind {
    TREE_TALL,
    TREE_BROAD,
    BUSH_CLUSTER,
    FALLEN_BRANCH,
    ROCK_SMALL,
    ROCK_MEDIUM,
    ROCK_LARGE,
    ANCIENT_PILLAR,
    BROKEN_PILLAR,
    STONE_STATUE,
    RUINED_WALL,
    TORCH,
    TEMPLE_GATE_ARCH,
    HANGING_VINES,
    CLIFF_WALL,
    SUN_RAY
}

class PropInstance {
    var active = false
    var kind = PropKind.TREE_TALL
    var localS = 0f
    var lateralOffset = 0f
    var baseY = 0f
    var yawOffset = 0f
    var scale = 1f
    var denseOnly = false
}

class ObstacleInstance {
    var active = false
    var type = ObstacleType.STONE_BLOCK
    var localS = 0f
    var lane = 1
    var dynamicLateralOffset = 0f
    var movePhase = 0f
    var rollAngle = 0f
    var hitRegistered = false
    var smashed = false
}

class CoinInstance {
    var active = false
    var collected = false
    var collectAnim = 0f
    var localS = 0f
    var laneOffset = 0f
    var heightY = 0.85f
    var magnetAttracted = false
    val worldPos = Vec3()
}

class PowerUpInstance {
    var active = false
    var collected = false
    var type = PowerUpType.COIN_MAGNET
    var localS = 0f
    var lane = 1
    var heightY = 1.05f
}

class TrackSegment {
    var active = false
    var segmentIndex = 0
    var biome = TrackBiome.ANCIENT_JUNGLE
    val startPos = Vec3()
    var startYaw = 0f
    var arcAngle = 0f
    var length = TrackConstants.SEGMENT_LENGTH
    var startDistanceM = 0f

    val obstacles = Array(TrackConstants.MAX_OBSTACLES_PER_SEG) { ObstacleInstance() }
    val coins = Array(TrackConstants.MAX_COINS_PER_SEG) { CoinInstance() }
    val powerUps = Array(TrackConstants.MAX_POWERUPS_PER_SEG) { PowerUpInstance() }
    val props = Array(TrackConstants.MAX_PROPS_PER_SEG) { PropInstance() }

    val sliceMissingLane = IntArray(TrackConstants.SLICES_PER_SEG) { -1 }

    fun reset(index: Int, segBiome: TrackBiome, pos: Vec3, yaw: Float, arc: Float, distM: Float) {
        active = true
        segmentIndex = index
        biome = segBiome
        startPos.set(pos)
        startYaw = yaw
        arcAngle = arc
        length = TrackConstants.SEGMENT_LENGTH
        startDistanceM = distM
        for (o in obstacles) {
            o.active = false
            o.hitRegistered = false
            o.smashed = false
            o.rollAngle = 0f
            o.dynamicLateralOffset = 0f
            o.movePhase = 0f
        }
        for (c in coins) {
            c.active = false
            c.collected = false
            c.collectAnim = 0f
            c.magnetAttracted = false
        }
        for (p in powerUps) {
            p.active = false
            p.collected = false
        }
        for (pr in props) {
            pr.active = false
            pr.denseOnly = false
        }
        for (i in sliceMissingLane.indices) sliceMissingLane[i] = -1
    }

    fun endYaw(): Float = startYaw + arcAngle

    fun samplePoint(
        localS: Float,
        laneOffset: Float,
        outPos: Vec3,
        outForward: Vec3? = null,
        outRight: Vec3? = null
    ): Float {
        val sClamped = Math3D.clamp(localS, -12f, length + 12f)
        if (abs(arcAngle) < 1e-4f) {
            val fx = -kotlin.math.sin(startYaw)
            val fz = -kotlin.math.cos(startYaw)
            val rx = kotlin.math.cos(startYaw)
            val rz = -kotlin.math.sin(startYaw)
            outPos.set(
                startPos.x + fx * sClamped + rx * laneOffset,
                startPos.y,
                startPos.z + fz * sClamped + rz * laneOffset
            )
            outForward?.set(fx, 0f, fz)
            outRight?.set(rx, 0f, rz)
            return startYaw
        } else {
            val kappa = arcAngle / length
            val radius = 1f / kappa
            val startRx = kotlin.math.cos(startYaw)
            val startRz = -kotlin.math.sin(startYaw)
            val cx = startPos.x - startRx * radius
            val cz = startPos.z - startRz * radius

            val yaw = startYaw + kappa * sClamped
            val rx = kotlin.math.cos(yaw)
            val rz = -kotlin.math.sin(yaw)
            val fx = -kotlin.math.sin(yaw)
            val fz = -kotlin.math.cos(yaw)

            val radial = radius + laneOffset
            outPos.set(cx + rx * radial, startPos.y, cz + rz * radial)
            outForward?.set(fx, 0f, fz)
            outRight?.set(rx, 0f, rz)
            return yaw
        }
    }
}

object TrackConstants {
    const val LANE_WIDTH = 2.2f
    const val ROAD_HALF_WIDTH = 3.6f
    const val SEGMENT_LENGTH = 24.0f
    const val SLICES_PER_SEG = 8
    const val SLICE_LENGTH = SEGMENT_LENGTH / SLICES_PER_SEG
    const val POOL_SEGMENTS = 16
    const val MAX_OBSTACLES_PER_SEG = 8
    const val MAX_COINS_PER_SEG = 22
    const val MAX_POWERUPS_PER_SEG = 2
    const val MAX_PROPS_PER_SEG = 48

    fun laneToOffset(lane: Int): Float = (lane - 1) * LANE_WIDTH
}
