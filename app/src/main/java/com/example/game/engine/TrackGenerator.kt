package com.example.game.engine

import com.example.game.model.CoinPattern
import com.example.game.model.LaneAction
import com.example.game.model.ObstacleType
import com.example.game.model.PowerUpType
import com.example.game.model.TrackBiome
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural track, obstacle, collectible, and scenery generator with strict fairness validation.
 */
class TrackGenerator(private val random: Random = Random.Default) {

    private var prevReachableMask = booleanArrayOf(true, true, true)
    private var prevForcedAction: LaneAction? = null
    private var consecutiveTurns = 0
    private var lastTurnDir = 0

    fun reset() {
        prevReachableMask = booleanArrayOf(true, true, true)
        prevForcedAction = null
        consecutiveTurns = 0
        lastTurnDir = 0
    }

    fun pickNextBiome(segmentIndex: Int, distanceMeters: Float): Pair<TrackBiome, Float> {
        if (segmentIndex < 2) {
            return TrackBiome.ANCIENT_JUNGLE to 0f
        }
        val difficulty = difficultyFactor(distanceMeters)
        val turnChance = 0.14f + 0.16f * difficulty
        val allowTurn = consecutiveTurns < 2 && segmentIndex >= 3
        val roll = random.nextFloat()

        if (allowTurn && roll < turnChance) {
            val turnLeft = if (lastTurnDir == 1) false else if (lastTurnDir == -1) true else random.nextBoolean()
            consecutiveTurns++
            return if (turnLeft) {
                lastTurnDir = 1
                TrackBiome.LEFT_TURN to 0.72f
            } else {
                lastTurnDir = -1
                TrackBiome.RIGHT_TURN to -0.72f
            }
        }

        consecutiveTurns = 0
        if (roll < turnChance + 0.14f) {
            val slightArc = if (random.nextBoolean()) 0.28f else -0.28f
            return TrackBiome.SLIGHT_CURVE to slightArc
        }

        lastTurnDir = 0
        val straightBiomes = arrayOf(
            TrackBiome.ANCIENT_JUNGLE,
            TrackBiome.TEMPLE_RUINS,
            TrackBiome.STONE_BRIDGE,
            TrackBiome.CAVE,
            TrackBiome.WATER_CROSSING,
            TrackBiome.BROKEN_TEMPLE,
            TrackBiome.CLIFF,
            TrackBiome.UNDERGROUND_PASSAGE,
            TrackBiome.ANCIENT_GATE,
            TrackBiome.FOREST_PATH,
            TrackBiome.RUINED_CITY,
            TrackBiome.MOUNTAIN_TEMPLE
        )
        return straightBiomes[random.nextInt(straightBiomes.size)] to 0f
    }

    fun populateSegment(segment: TrackSegment, isMenuPreview: Boolean) {
        populateScenery(segment)

        if (isMenuPreview || segment.segmentIndex < 3) {
            if (!isMenuPreview && (segment.segmentIndex == 1 || segment.segmentIndex == 2)) {
                spawnSafeCoinPattern(segment, CoinPattern.STRAIGHT_LINE, safeLane = 1, sStart = 6f, count = 6)
            }
            return
        }

        val difficulty = difficultyFactor(segment.startDistanceM)
        // Maintain generous reaction window (>= 14m between rows inside a 24m segment)
        val rowPositions = if (difficulty > 0.40f) floatArrayOf(4.8f, 19.0f) else floatArrayOf(12.0f)

        for (rowS in rowPositions) {
            val rowActions = generateValidatedRow(segment.biome, difficulty)
            applyObstacleRow(segment, rowS, rowActions)
        }

        val coinStart = if (rowPositions.size == 1) 3.5f else 9.0f
        val safeLane = prevReachableMask.indexOfFirst { it }.let { if (it >= 0) it else 1 }
        val pattern = CoinPattern.entries[random.nextInt(CoinPattern.entries.size)]
        spawnSafeCoinPattern(segment, pattern, safeLane, coinStart, count = 5 + random.nextInt(3))

        if (segment.segmentIndex >= 3 && random.nextFloat() < 0.24f) {
            val puSlot = segment.powerUps.firstOrNull { !it.active }
            if (puSlot != null) {
                puSlot.active = true
                puSlot.collected = false
                puSlot.type = PowerUpType.entries[random.nextInt(PowerUpType.entries.size)]
                puSlot.lane = safeLane
                puSlot.localS = if (rowPositions.size == 1) 20.5f else 14.5f
                puSlot.heightY = 1.1f
            }
        }
    }

    /**
     * Generates a 3-lane obstacle row validated against [prevReachableMask] and [prevForcedAction]
     * so there is NEVER an unavoidable death or impossible jump->slide transition.
     */
    fun generateValidatedRow(biome: TrackBiome, difficulty: Float): Array<LaneAction> {
        val row = Array(3) { LaneAction.OPEN }
        val patternRoll = random.nextFloat()

        when {
            // Full-width jump or slide gate (avoid jumping immediately after a jump or sliding immediately after a jump)
            patternRoll < 0.18f + 0.10f * difficulty && prevForcedAction == null -> {
                val action = if (random.nextBoolean() && biome != TrackBiome.STONE_BRIDGE && biome != TrackBiome.WATER_CROSSING) {
                    LaneAction.SLIDE_ONLY
                } else {
                    LaneAction.JUMP_ONLY
                }
                for (i in 0..2) row[i] = action
                prevForcedAction = action
            }
            // Two lanes blocked/jump/slide, one guaranteed clean lane
            patternRoll < 0.56f + 0.15f * difficulty -> {
                val openLane = pickReachableLane()
                for (i in 0..2) {
                    if (i != openLane) {
                        row[i] = if (random.nextFloat() < 0.36f) LaneAction.JUMP_ONLY else LaneAction.BLOCKED
                    }
                }
                prevForcedAction = null
            }
            // Mixed row: one blocked, one jump/slide, one open
            patternRoll < 0.86f -> {
                val openLane = pickReachableLane()
                val blockedLane = (openLane + 1 + random.nextInt(2)) % 3
                row[blockedLane] = LaneAction.BLOCKED
                val thirdLane = 3 - openLane - blockedLane
                if (random.nextFloat() < 0.55f) {
                    row[thirdLane] = if (random.nextBoolean()) LaneAction.JUMP_ONLY else LaneAction.SLIDE_ONLY
                }
                prevForcedAction = null
            }
            // Single hazard
            else -> {
                val blocked = random.nextInt(3)
                row[blocked] = if (random.nextFloat() < 0.5f) LaneAction.BLOCKED else LaneAction.JUMP_ONLY
                prevForcedAction = null
            }
        }

        if (!isRowPassable(prevReachableMask, row)) {
            val fallbackLane = prevReachableMask.indexOfFirst { it }.let { if (it >= 0) it else 1 }
            row[fallbackLane] = LaneAction.OPEN
            prevForcedAction = null
        }

        for (i in 0..2) {
            prevReachableMask[i] = row[i] != LaneAction.BLOCKED
        }
        return row
    }

    private fun pickReachableLane(): Int {
        val candidates = ArrayList<Int>(3)
        for (lane in 0..2) {
            if ((0..2).any { prev -> prevReachableMask[prev] && abs(prev - lane) <= 2 }) {
                candidates.add(lane)
            }
        }
        return if (candidates.isEmpty()) 1 else candidates[random.nextInt(candidates.size)]
    }

    private fun applyObstacleRow(segment: TrackSegment, rowS: Float, actions: Array<LaneAction>) {
        val isNarrowCenter = actions[0] == LaneAction.BLOCKED && actions[2] == LaneAction.BLOCKED && actions[1] == LaneAction.OPEN
        val difficulty = difficultyFactor(segment.startDistanceM)

        for (lane in 0..2) {
            val act = actions[lane]
            if (act == LaneAction.OPEN) continue
            val slot = segment.obstacles.firstOrNull { !it.active } ?: break
            slot.active = true
            slot.hitRegistered = false
            slot.smashed = false
            slot.lane = lane
            slot.localS = rowS
            slot.rollAngle = 0f
            slot.dynamicLateralOffset = 0f
            slot.movePhase = random.nextFloat() * 6.28f

            slot.type = when (act) {
                LaneAction.JUMP_ONLY -> pickJumpObstacle(segment.biome)
                LaneAction.SLIDE_ONLY -> {
                    if (segment.biome == TrackBiome.ANCIENT_JUNGLE || segment.biome == TrackBiome.FOREST_PATH) {
                        ObstacleType.OVERHEAD_BEAM
                    } else {
                        ObstacleType.HANGING_BARRIER
                    }
                }
                LaneAction.BLOCKED -> {
                    if (isNarrowCenter) {
                        ObstacleType.TEMPLE_PILLAR
                    } else {
                        pickBlockedObstacle(segment.biome, difficulty, actions.count { it == LaneAction.BLOCKED })
                    }
                }
                LaneAction.OPEN -> ObstacleType.SMALL_WALL
            }

            if (slot.type == ObstacleType.COLLAPSING_BRIDGE) {
                val sliceIdx = ((rowS / segment.length) * TrackConstants.SLICES_PER_SEG)
                    .toInt().coerceIn(0, TrackConstants.SLICES_PER_SEG - 1)
                segment.sliceMissingLane[sliceIdx] = lane
            }
        }
    }

    private fun pickJumpObstacle(biome: TrackBiome): ObstacleType {
        return when (biome) {
            TrackBiome.STONE_BRIDGE -> if (random.nextFloat() < 0.65f) ObstacleType.COLLAPSING_BRIDGE else ObstacleType.SMALL_WALL
            TrackBiome.WATER_CROSSING -> if (random.nextFloat() < 0.65f) ObstacleType.WATER_HAZARD else ObstacleType.LOW_ROCK
            TrackBiome.ANCIENT_JUNGLE, TrackBiome.FOREST_PATH -> if (random.nextFloat() < 0.60f) ObstacleType.FALLEN_LOG else ObstacleType.LOW_ROCK
            else -> when (random.nextInt(4)) {
                0 -> ObstacleType.SMALL_WALL
                1 -> ObstacleType.FALLEN_LOG
                2 -> ObstacleType.LOW_ROCK
                else -> ObstacleType.SPIKED_BARRICADE
            }
        }
    }

    private fun pickBlockedObstacle(biome: TrackBiome, difficulty: Float, blockedCount: Int): ObstacleType {
        // Only spawn laterally moving sentinels when at least 1 other lane isn't blocked and difficulty > 0.25
        val allowSpecial = difficulty > 0.20f && blockedCount == 1
        if (allowSpecial && random.nextFloat() < 0.35f) {
            return when (random.nextInt(3)) {
                0 -> ObstacleType.SWINGING_PENDULUM
                1 -> ObstacleType.ROLLING_ROCK
                else -> ObstacleType.MOVING_SENTINEL
            }
        }
        return when (biome) {
            TrackBiome.ANCIENT_JUNGLE, TrackBiome.FOREST_PATH -> if (random.nextBoolean()) ObstacleType.TREE_TRUNK else ObstacleType.STONE_BLOCK
            TrackBiome.TEMPLE_RUINS, TrackBiome.ANCIENT_GATE -> if (random.nextBoolean()) ObstacleType.LARGE_GATE else ObstacleType.FIRE_TRAP
            TrackBiome.CAVE, TrackBiome.UNDERGROUND_PASSAGE -> if (random.nextBoolean()) ObstacleType.ROLLING_ROCK else ObstacleType.STONE_BLOCK
            else -> when (random.nextInt(4)) {
                0 -> ObstacleType.STONE_BLOCK
                1 -> ObstacleType.TEMPLE_PILLAR
                2 -> ObstacleType.FIRE_TRAP
                else -> ObstacleType.LARGE_GATE
            }
        }
    }

    /**
     * Spawns coin patterns while verifying zero coins ever sit inside a BLOCKED obstacle.
     */
    private fun spawnSafeCoinPattern(
        segment: TrackSegment,
        pattern: CoinPattern,
        safeLane: Int,
        sStart: Float,
        count: Int
    ) {
        val spacing = 1.65f
        for (i in 0 until count) {
            val s = sStart + i * spacing
            if (s > segment.length - 1.5f) break
            val coin = segment.coins.firstOrNull { !it.active } ?: break
            coin.active = true
            coin.collected = false
            coin.collectAnim = 0f
            coin.magnetAttracted = false
            coin.localS = s

            var desiredOffset: Float
            var desiredHeight = 0.85f

            when (pattern) {
                CoinPattern.STRAIGHT_LINE -> {
                    desiredOffset = TrackConstants.laneToOffset(safeLane)
                }
                CoinPattern.ZIGZAG -> {
                    val lane = (safeLane + (i % 2) * if (safeLane == 2) -1 else 1).coerceIn(0, 2)
                    desiredOffset = TrackConstants.laneToOffset(lane)
                }
                CoinPattern.CURVED -> {
                    val t = i.toFloat() / (count - 1).coerceAtLeast(1)
                    val sweep = sin(t * Math3D.PI) * 1.8f * if (safeLane == 2) -1f else 1f
                    desiredOffset = Math3D.clamp(
                        TrackConstants.laneToOffset(safeLane) + sweep,
                        -TrackConstants.LANE_WIDTH,
                        TrackConstants.LANE_WIDTH
                    )
                }
                CoinPattern.JUMP_TRAIL -> {
                    desiredOffset = TrackConstants.laneToOffset(safeLane)
                    val t = i.toFloat() / (count - 1).coerceAtLeast(1)
                    desiredHeight = 0.9f + (4f * t * (1f - t)) * 1.55f
                }
                CoinPattern.LANE_SWITCH_TRAIL -> {
                    val targetLane = if (i < count / 2) safeLane else ((safeLane + 1) % 3)
                    desiredOffset = TrackConstants.laneToOffset(targetLane)
                }
                CoinPattern.SPIRAL_SEQUENCE -> {
                    val t = i.toFloat() / (count - 1).coerceAtLeast(1)
                    val ang = t * Math3D.PI * 2f
                    desiredOffset = Math3D.clamp(
                        TrackConstants.laneToOffset(safeLane) + sin(ang) * 1.45f,
                        -TrackConstants.LANE_WIDTH,
                        TrackConstants.LANE_WIDTH
                    )
                    desiredHeight = 1.15f + cos(ang) * 0.45f
                }
            }

            // Safety check against obstacles on this segment: never put coins inside a blocked wall!
            for (obs in segment.obstacles) {
                if (!obs.active) continue
                if (abs(obs.localS - s) < 1.6f && abs(TrackConstants.laneToOffset(obs.lane) - desiredOffset) < 1.05f) {
                    desiredOffset = TrackConstants.laneToOffset(safeLane)
                    desiredHeight = maxOf(desiredHeight, 0.9f)
                }
            }

            coin.laneOffset = desiredOffset
            coin.heightY = desiredHeight
            segment.samplePoint(coin.localS, coin.laneOffset, coin.worldPos)
            coin.worldPos.y += coin.heightY
        }
    }

    private fun populateScenery(segment: TrackSegment) {
        fun addProp(
            kind: PropKind,
            s: Float,
            lateral: Float,
            baseY: Float = 0f,
            yaw: Float = 0f,
            scale: Float = 1f,
            denseOnly: Boolean = false
        ) {
            val p = segment.props.firstOrNull { !it.active } ?: return
            p.active = true
            p.kind = kind
            p.localS = s
            p.lateralOffset = lateral
            p.baseY = baseY
            p.yawOffset = yaw
            p.scale = scale
            p.denseOnly = denseOnly
        }

        // Wall torches for ruins/caves/bridges/turns
        if (segment.biome in setOf(
                TrackBiome.TEMPLE_RUINS, TrackBiome.CAVE, TrackBiome.UNDERGROUND_PASSAGE,
                TrackBiome.ANCIENT_GATE, TrackBiome.MOUNTAIN_TEMPLE, TrackBiome.LEFT_TURN, TrackBiome.RIGHT_TURN
            )
        ) {
            for (s in listOf(4f, 12f, 20f)) {
                addProp(PropKind.TORCH, s, -3.78f)
                addProp(PropKind.TORCH, s, 3.78f)
            }
        }

        // Helper for dense distant jungle canopy treeline (never leaves flat empty terrain flanks)
        fun addDistantForestTreeline(yBase: Float = 0.8f) {
            for (s in listOf(3.0f, 11.0f, 19.0f)) {
                val leftKind = if (random.nextBoolean()) PropKind.TREE_TALL else PropKind.TREE_BROAD
                val rightKind = if (random.nextBoolean()) PropKind.TREE_BROAD else PropKind.TREE_TALL
                addProp(leftKind, s, -13.5f - random.nextFloat() * 6.5f, baseY = yBase, scale = 1.25f + random.nextFloat() * 0.55f, denseOnly = true)
                addProp(rightKind, s + 2f, 13.5f + random.nextFloat() * 6.5f, baseY = yBase, scale = 1.25f + random.nextFloat() * 0.55f, denseOnly = true)
            }
        }

        when (segment.biome) {
            TrackBiome.ANCIENT_JUNGLE, TrackBiome.FOREST_PATH -> {
                for (s in listOf(2.5f, 8.5f, 14.5f, 20.5f)) {
                    val kL = if (random.nextBoolean()) PropKind.TREE_TALL else PropKind.TREE_BROAD
                    val kR = if (random.nextBoolean()) PropKind.TREE_BROAD else PropKind.TREE_TALL
                    addProp(kL, s, -6.0f - random.nextFloat() * 2.0f, scale = 0.90f + random.nextFloat() * 0.45f)
                    addProp(kR, s, 6.0f + random.nextFloat() * 2.0f, scale = 0.90f + random.nextFloat() * 0.45f)
                    addProp(PropKind.BUSH_CLUSTER, s + 1.4f, -4.45f, scale = 0.85f + random.nextFloat() * 0.45f, denseOnly = true)
                    addProp(PropKind.BUSH_CLUSTER, s + 2.0f, 4.45f, scale = 0.85f + random.nextFloat() * 0.45f, denseOnly = true)
                }
                addDistantForestTreeline(yBase = 1.1f)
                addProp(PropKind.FALLEN_BRANCH, 7f, -4.1f, yaw = 0.4f, denseOnly = true)
                addProp(PropKind.ROCK_MEDIUM, 16f, 4.5f, scale = 0.7f, denseOnly = true)
                addProp(PropKind.HANGING_VINES, 9f, 0f)
                addProp(PropKind.SUN_RAY, 8f, -1.8f, yaw = 0.22f, denseOnly = true)
                addProp(PropKind.SUN_RAY, 18f, 1.8f, yaw = -0.18f, denseOnly = true)
            }
            TrackBiome.TEMPLE_RUINS, TrackBiome.ANCIENT_GATE, TrackBiome.RUINED_CITY, TrackBiome.MOUNTAIN_TEMPLE -> {
                for (s in listOf(5.5f, 17.5f)) {
                    addProp(PropKind.STONE_STATUE, s, -4.85f, yaw = Math3D.HALF_PI)
                    addProp(PropKind.STONE_STATUE, s, 4.85f, yaw = -Math3D.HALF_PI)
                }
                addProp(PropKind.TEMPLE_GATE_ARCH, 2.0f, 0f)
                if (segment.biome == TrackBiome.ANCIENT_GATE) {
                    addProp(PropKind.TEMPLE_GATE_ARCH, 14.0f, 0f)
                }
                addProp(PropKind.RUINED_WALL, 11f, -5.6f, denseOnly = true)
                addProp(PropKind.RUINED_WALL, 12f, 5.6f, denseOnly = true)
                addProp(PropKind.BUSH_CLUSTER, 8f, -5.2f, scale = 0.9f, denseOnly = true)
                addProp(PropKind.BUSH_CLUSTER, 16f, 5.2f, scale = 0.9f, denseOnly = true)
                addDistantForestTreeline(yBase = 0.9f)
                addProp(PropKind.SUN_RAY, 10f, 1.5f, yaw = -0.18f, denseOnly = true)
            }
            TrackBiome.BROKEN_TEMPLE -> {
                for (s in listOf(4f, 11f, 18f)) {
                    addProp(PropKind.BROKEN_PILLAR, s, -4.8f, scale = 0.95f)
                    addProp(PropKind.ANCIENT_PILLAR, s + 2f, 4.8f, scale = 0.9f)
                    addProp(PropKind.ROCK_MEDIUM, s, 4.4f, denseOnly = true)
                }
                addProp(PropKind.BUSH_CLUSTER, 8f, -4.6f, denseOnly = true)
                addDistantForestTreeline(yBase = 0.9f)
                addProp(PropKind.SUN_RAY, 12f, -1.2f, yaw = 0.2f, denseOnly = true)
            }
            TrackBiome.CLIFF -> {
                for (s in listOf(4f, 10f, 16f, 22f)) {
                    addProp(PropKind.CLIFF_WALL, s, -6.0f)
                    addProp(PropKind.ROCK_LARGE, s, 5.6f, baseY = -2.2f)
                    addProp(PropKind.ROCK_SMALL, s + 2f, 3.9f, denseOnly = true)
                }
                for (s in listOf(6f, 16f)) {
                    addProp(PropKind.TREE_TALL, s, 14.5f, baseY = -2.5f, scale = 1.4f, denseOnly = true)
                }
            }
            TrackBiome.STONE_BRIDGE -> {
                addProp(PropKind.TREE_BROAD, 6f, -12.5f, baseY = -4.2f, scale = 1.45f)
                addProp(PropKind.TREE_TALL, 15f, 12.5f, baseY = -4.2f, scale = 1.45f)
                addProp(PropKind.ROCK_LARGE, 11f, -9.5f, baseY = -5.8f, denseOnly = true)
                addProp(PropKind.ROCK_LARGE, 19f, 9.5f, baseY = -5.8f, denseOnly = true)
            }
            TrackBiome.CAVE, TrackBiome.UNDERGROUND_PASSAGE -> {
                addProp(PropKind.HANGING_VINES, 6f, 0f)
                addProp(PropKind.HANGING_VINES, 18f, 0f)
                addProp(PropKind.ROCK_SMALL, 10f, -3.7f, denseOnly = true)
                addProp(PropKind.ROCK_SMALL, 15f, 3.7f, denseOnly = true)
            }
            else -> {
                for (s in listOf(5f, 13f, 20f)) {
                    val leftKind = if (random.nextBoolean()) PropKind.ANCIENT_PILLAR else PropKind.TREE_TALL
                    val rightKind = if (random.nextBoolean()) PropKind.BROKEN_PILLAR else PropKind.TREE_BROAD
                    addProp(leftKind, s, -5.2f - random.nextFloat() * 1.4f, scale = 0.9f + random.nextFloat() * 0.3f)
                    addProp(rightKind, s, 5.2f + random.nextFloat() * 1.4f, scale = 0.9f + random.nextFloat() * 0.3f)
                }
                addDistantForestTreeline(yBase = 0.9f)
                addProp(PropKind.ROCK_MEDIUM, 9f, -4.3f, scale = 0.8f, denseOnly = true)
                addProp(PropKind.BUSH_CLUSTER, 17f, 4.4f, scale = 0.85f, denseOnly = true)
                addProp(PropKind.SUN_RAY, 11f, 0.8f, yaw = 0.16f, denseOnly = true)
                if (segment.segmentIndex % 4 == 0) {
                    addProp(PropKind.TEMPLE_GATE_ARCH, 1.5f, 0f)
                }
            }
        }
    }

    companion object {
        fun difficultyFactor(distanceMeters: Float): Float {
            return Math3D.clamp(distanceMeters / 1600f, 0f, 1f)
        }

        fun isRowPassable(prevReachable: BooleanArray, row: Array<LaneAction>): Boolean {
            for (lane in 0..2) {
                if (row[lane] != LaneAction.BLOCKED) {
                    for (prev in 0..2) {
                        if (prevReachable[prev]) return true
                    }
                }
            }
            return false
        }
    }
}
