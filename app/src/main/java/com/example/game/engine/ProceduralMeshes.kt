package com.example.game.engine

import com.example.game.model.CharacterCatalog
import com.example.game.model.CharacterSkin
import com.example.game.model.ObstacleType
import com.example.game.model.PowerUpType
import com.example.game.model.TrackBiome
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-detail procedural 3D mesh registry uploaded once to OpenGL VBOs.
 * Includes sky dome & distant mountain/canopy skyline, sculpted realistic human explorer skins,
 * organic jungle trees with aerial roots & dense canopies, mossy boulders, draped vines,
 * weathered temple ruins, deep gorge bridges, caverns, water, and the Obsidian Warden.
 */
class ProceduralMeshes {
    val skyDomeMesh: Mesh
    val horizonSilhouetteMesh: Mesh

    val biomeSlices = HashMap<TrackBiome, Mesh>()
    val waterSliceMesh: Mesh
    val brokenBridgeLeftMesh: Mesh
    val brokenBridgeCenterMesh: Mesh
    val brokenBridgeRightMesh: Mesh

    val treeTallMesh: Mesh
    val treeBroadMesh: Mesh
    val bushClusterMesh: Mesh
    val fallenBranchMesh: Mesh
    val rockSmallMesh: Mesh
    val rockMediumMesh: Mesh
    val rockLargeMesh: Mesh
    val ancientPillarMesh: Mesh
    val brokenPillarMesh: Mesh
    val stoneStatueMesh: Mesh
    val ruinedWallMesh: Mesh
    val torchStandMesh: Mesh
    val torchFlameMesh: Mesh
    val templeGateArchMesh: Mesh
    val hangingVinesMesh: Mesh
    val cliffWallMesh: Mesh
    val sunRayMesh: Mesh
    val warningStripMesh: Mesh

    val obstacleMeshes = HashMap<ObstacleType, Mesh>()
    val coinMesh: Mesh
    val powerUpMeshes = HashMap<PowerUpType, Mesh>()

    val shadowDiskMesh: Mesh
    val particleCubeMesh: Mesh
    val shieldBubbleMesh: Mesh

    data class CharacterMeshes(
        val head: Mesh,
        val torso: Mesh,
        val armUpper: Mesh,
        val armLower: Mesh,
        val legUpper: Mesh,
        val legLower: Mesh,
        val cape: Mesh
    )
    val skinMeshes = HashMap<String, CharacterMeshes>()

    val guardianTorsoMesh: Mesh
    val guardianHeadMesh: Mesh
    val guardianArmMesh: Mesh
    val guardianLegMesh: Mesh
    val guardianRingMesh: Mesh

    private val allMeshes = ArrayList<Mesh>()

    init {
        skyDomeMesh = register(buildSkyDome())
        horizonSilhouetteMesh = register(buildHorizonSilhouette())

        for (biome in TrackBiome.entries) {
            biomeSlices[biome] = register(buildBiomeSlice(biome))
        }
        waterSliceMesh = register(buildWaterSlice())
        brokenBridgeLeftMesh = register(buildBrokenBridgeSlice(0))
        brokenBridgeCenterMesh = register(buildBrokenBridgeSlice(1))
        brokenBridgeRightMesh = register(buildBrokenBridgeSlice(2))

        treeTallMesh = register(buildTreeTall())
        treeBroadMesh = register(buildTreeBroad())
        bushClusterMesh = register(buildBushCluster())
        fallenBranchMesh = register(buildFallenBranch())
        rockSmallMesh = register(buildRock(0.48f, seed = 1.1f))
        rockMediumMesh = register(buildRock(0.95f, seed = 2.7f))
        rockLargeMesh = register(buildRock(1.65f, seed = 4.3f))
        ancientPillarMesh = register(buildAncientPillar(broken = false))
        brokenPillarMesh = register(buildAncientPillar(broken = true))
        stoneStatueMesh = register(buildStoneStatue())
        ruinedWallMesh = register(buildRuinedWall())
        torchStandMesh = register(buildTorchStand())
        torchFlameMesh = register(buildTorchFlame())
        templeGateArchMesh = register(buildTempleGateArch())
        hangingVinesMesh = register(buildHangingVines())
        cliffWallMesh = register(buildCliffWall())
        sunRayMesh = register(buildSunRay())
        warningStripMesh = register(buildWarningStrip())

        for (obs in ObstacleType.entries) {
            obstacleMeshes[obs] = register(buildObstacle(obs))
        }

        coinMesh = register(buildCoin())
        for (p in PowerUpType.entries) {
            powerUpMeshes[p] = register(buildPowerUp(p))
        }

        shadowDiskMesh = register(buildShadowDisk())
        particleCubeMesh = register(buildParticleCube())
        shieldBubbleMesh = register(buildShieldBubble())

        for (skin in CharacterCatalog.skins) {
            skinMeshes[skin.id] = buildCharacterMeshes(skin)
        }

        guardianTorsoMesh = register(buildGuardianTorso())
        guardianHeadMesh = register(buildGuardianHead())
        guardianArmMesh = register(buildGuardianArm())
        guardianLegMesh = register(buildGuardianLeg())
        guardianRingMesh = register(buildGuardianRing())
    }

    private fun register(mesh: Mesh): Mesh {
        allMeshes.add(mesh)
        return mesh
    }

    fun uploadAll() {
        for (m in allMeshes) m.upload()
    }

    fun releaseAll() {
        for (m in allMeshes) m.release()
    }

    private fun buildSkyDome(): Mesh {
        val mb = MeshBuilder()
        val rings = 10
        val sectors = 20
        val radius = 165f
        val horizonCol = 0xFF8AB5A0.toInt()
        val midSkyCol = 0xFF3E7C91.toInt()
        val zenithCol = 0xFF1A4668.toInt()
        for (r in 0 until rings) {
            val phi0 = (r.toFloat() / rings) * Math3D.HALF_PI * 1.10f - 0.10f
            val phi1 = ((r + 1).toFloat() / rings) * Math3D.HALF_PI * 1.10f - 0.10f
            val y0 = sin(phi0); val c0 = cos(phi0)
            val y1 = sin(phi1); val c1 = cos(phi1)
            val t0 = ((y0 + 0.1f) / 1.1f).coerceIn(0f, 1f)
            val t1 = ((y1 + 0.1f) / 1.1f).coerceIn(0f, 1f)
            val col0 = if (t0 < 0.35f) MeshBuilder.lerpColor(horizonCol, midSkyCol, t0 / 0.35f) else MeshBuilder.lerpColor(midSkyCol, zenithCol, (t0 - 0.35f) / 0.65f)
            val col1 = if (t1 < 0.35f) MeshBuilder.lerpColor(horizonCol, midSkyCol, t1 / 0.35f) else MeshBuilder.lerpColor(midSkyCol, zenithCol, (t1 - 0.35f) / 0.65f)
            for (s in 0 until sectors) {
                val th0 = (s.toFloat() / sectors) * Math3D.PI * 2f
                val th1 = ((s + 1).toFloat() / sectors) * Math3D.PI * 2f
                val x00 = cos(th0) * c0 * radius; val z00 = sin(th0) * c0 * radius
                val x01 = cos(th1) * c0 * radius; val z01 = sin(th1) * c0 * radius
                val x11 = cos(th1) * c1 * radius; val z11 = sin(th1) * c1 * radius
                val x10 = cos(th0) * c1 * radius; val z10 = sin(th0) * c1 * radius
                mb.addQuadLit(
                    x00, y0 * radius, z00,
                    x10, y1 * radius, z10,
                    x11, y1 * radius, z11,
                    x01, y0 * radius, z01,
                    col0, col1, col1, col0
                )
            }
        }
        return mb.build()
    }

    private fun buildHorizonSilhouette(): Mesh {
        val b = MeshBuilder()
        val segs = 48
        val radius = 138f
        val baseY = -10f
        val ridgeBase = 0xFF1D3B2A.toInt()
        val ridgePeak = 0xFF2B523B.toInt()
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * Math3D.PI * 2f
            val a1 = ((i + 1).toFloat() / segs) * Math3D.PI * 2f
            val h0 = 9f + sin(a0 * 5f) * 6.5f + cos(a0 * 13f) * 3.2f
            val h1 = 9f + sin(a1 * 5f) * 6.5f + cos(a1 * 13f) * 3.2f
            val x0 = cos(a0) * radius; val z0 = sin(a0) * radius
            val x1 = cos(a1) * radius; val z1 = sin(a1) * radius
            b.addQuadLit(
                x0, baseY, z0,
                x0, h0, z0,
                x1, h1, z1,
                x1, baseY, z1,
                ridgeBase, ridgePeak, ridgePeak, ridgeBase
            )
        }
        return b.build()
    }

    private fun addRoadSurfaceDetails(
        b: MeshBuilder,
        len: Float,
        slabCol: Int,
        crackCol: Int,
        mossCol: Int,
        pebbleCol: Int,
        addLeaves: Boolean = true
    ) {
        // Deep foundation bed
        b.addBox(0f, -0.34f, 0f, 7.6f, 0.68f, len, crackCol, MeshBuilder.shadeColor(crackCol, 0.75f))
        // Staggered weathered stone flagstones with beveled edges & dirt seams
        for (lane in -1..1) {
            val lx = lane * 2.2f
            for (row in -1..1 step 2) {
                val lz = row * 0.80f + (lane * 0.14f)
                val shade = when (((lane + row) and 3)) {
                    0 -> slabCol
                    1 -> MeshBuilder.shadeColor(slabCol, 0.91f)
                    2 -> MeshBuilder.shadeColor(slabCol, 0.96f)
                    else -> MeshBuilder.shadeColor(slabCol, 0.87f)
                }
                b.addBox(lx, -0.02f, lz, 1.94f, 0.10f, 1.44f, shade)
                // Raised weathered stone bevel cap
                b.addBox(lx, 0.032f, lz, 1.76f, 0.015f, 1.28f, MeshBuilder.shadeColor(shade, 1.05f))
            }
        }
        // Sunken mortar joints & worn edge curbs
        b.addBox(-1.10f, 0.030f, 0f, 0.18f, 0.02f, len, crackCol)
        b.addBox(1.10f, 0.030f, 0f, 0.18f, 0.02f, len, crackCol)
        b.addBox(-3.54f, 0.055f, 0f, 0.34f, 0.08f, len, MeshBuilder.shadeColor(crackCol, 0.72f))
        b.addBox(3.54f, 0.055f, 0f, 0.34f, 0.08f, len, MeshBuilder.shadeColor(crackCol, 0.72f))

        // Organic mossy pads & rounded path-edge stones
        b.addEllipsoid(-3.22f, 0.045f, -0.75f, 0.38f, 0.08f, 0.44f, 4, 7, mossCol, noiseAmp = 0.16f, seed = 1.2f)
        b.addEllipsoid(3.20f, 0.045f, 0.82f, 0.40f, 0.08f, 0.38f, 4, 7, mossCol, noiseAmp = 0.16f, seed = 2.4f)
        b.addEllipsoid(-1.12f, 0.035f, 0.45f, 0.20f, 0.05f, 0.28f, 3, 6, mossCol)
        b.addEllipsoid(1.12f, 0.035f, -0.65f, 0.18f, 0.045f, 0.24f, 3, 6, mossCol)
        b.addEllipsoid(-3.38f, 0.10f, 0.65f, 0.18f, 0.11f, 0.20f, 4, 7, pebbleCol, noiseAmp = 0.18f, seed = 3.1f)
        b.addEllipsoid(3.36f, 0.11f, -0.85f, 0.20f, 0.12f, 0.18f, 4, 7, pebbleCol, noiseAmp = 0.18f, seed = 4.5f)

        if (addLeaves) {
            b.addEllipsoid(-2.45f, 0.045f, 0.25f, 0.14f, 0.02f, 0.10f, 3, 5, 0xFFB87834.toInt())
            b.addEllipsoid(2.25f, 0.045f, -0.45f, 0.12f, 0.02f, 0.12f, 3, 5, 0xFF5D963C.toInt())
            b.addEllipsoid(0.85f, 0.045f, 0.95f, 0.11f, 0.02f, 0.09f, 3, 5, 0xFFA2682C.toInt())
        }
    }

    private fun buildBiomeSlice(biome: TrackBiome): Mesh {
        val b = MeshBuilder()
        val len = 3.44f

        when (biome) {
            TrackBiome.STONE_BRIDGE -> {
                val stone = 0xFF7D7466.toInt()
                val trim = 0xFF595247.toInt()
                addRoadSurfaceDetails(b, len, stone, trim, 0xFF3E6C36.toInt(), 0xFF696256.toInt(), addLeaves = false)
                // Carved stone balustrades, fluted piers, and deep canyon piers
                b.addBox(-3.76f, 0.44f, 0f, 0.46f, 0.92f, len, trim)
                b.addBox(3.76f, 0.44f, 0f, 0.46f, 0.92f, len, trim)
                b.addCylinderY(-3.76f, 0.92f, 0f, 0.30f, 0.26f, 0.62f, 8, stone)
                b.addCylinderY(3.76f, 0.92f, 0f, 0.30f, 0.26f, 0.62f, 8, stone)
                b.addEllipsoid(-3.76f, 1.26f, 0f, 0.22f, 0.16f, 0.22f, 4, 7, 0xFFC59B4A.toInt())
                b.addEllipsoid(3.76f, 1.26f, 0f, 0.22f, 0.16f, 0.22f, 4, 7, 0xFFC59B4A.toInt())
                // Deep bridge support arches + canyon river gorge floor below
                b.addBox(0f, -1.05f, 0f, 6.8f, 1.05f, 0.95f, MeshBuilder.shadeColor(trim, 0.78f))
                b.addBox(-3.2f, -4.0f, 0f, 1.15f, 6.5f, 1.25f, MeshBuilder.shadeColor(trim, 0.70f))
                b.addBox(3.2f, -4.0f, 0f, 1.15f, 6.5f, 1.25f, MeshBuilder.shadeColor(trim, 0.70f))
                // Deep gorge river floor & steep canyon banks
                b.addBox(0f, -7.2f, 0f, 18.0f, 0.4f, len, 0xFF1A4652.toInt())
                b.addTerrainBank(-7.5f, -26.0f, -7.0f, 4.2f, len, 5, 4, 0xFF423930.toInt(), 0xFF214722.toInt(), 0.75f, 1.3f)
                b.addTerrainBank(7.5f, 26.0f, -7.0f, 4.2f, len, 5, 4, 0xFF423930.toInt(), 0xFF214722.toInt(), 0.75f, 3.7f)
            }
            TrackBiome.CAVE, TrackBiome.UNDERGROUND_PASSAGE -> {
                val isUnderground = biome == TrackBiome.UNDERGROUND_PASSAGE
                val floorCol = if (isUnderground) 0xFF5A544C.toInt() else 0xFF494E57.toInt()
                val crackCol = 0xFF2B2F36.toInt()
                addRoadSurfaceDetails(b, len, floorCol, crackCol, 0xFF2E5948.toInt(), 0xFF626770.toInt(), addLeaves = false)
                val wallCol = if (isUnderground) 0xFF3A342E.toInt() else 0xFF292E37.toInt()
                b.addEllipsoid(-4.5f, 2.4f, 0f, 1.45f, 3.3f, len * 0.58f, 6, 9, wallCol, noiseAmp = 0.20f, seed = 1.7f)
                b.addEllipsoid(4.5f, 2.4f, 0f, 1.45f, 3.3f, len * 0.58f, 6, 9, wallCol, noiseAmp = 0.20f, seed = 3.1f)
                b.addEllipsoid(0f, 5.9f, 0f, 5.6f, 1.35f, len * 0.60f, 5, 10, 0xFF1D2128.toInt(), noiseAmp = 0.16f, seed = 5.2f)
                // Jagged hanging stalactites
                b.addCylinderY(-2.4f, 4.6f, 0.5f, 0.03f, 0.28f, 1.25f, 6, wallCol, capTop = false)
                b.addCylinderY(2.2f, 4.7f, -0.6f, 0.03f, 0.24f, 1.05f, 6, wallCol, capTop = false)
                b.addCylinderY(0.1f, 5.1f, 0.1f, 0.02f, 0.18f, 0.85f, 6, wallCol, capTop = false)
                // Glowing crystal clusters
                val crystalCol = if (isUnderground) 0xFFFF9233.toInt() else 0xFF3FD2FF.toInt()
                b.addCylinderY(-3.45f, 3.0f, 0.4f, 0.16f, 0.02f, 0.72f, 5, crystalCol, capTop = false)
                b.addCylinderY(3.45f, 2.8f, -0.5f, 0.15f, 0.02f, 0.64f, 5, if (isUnderground) 0xFFF4B942.toInt() else 0xFF2FD388.toInt(), capTop = false)
            }
            TrackBiome.WATER_CROSSING -> {
                val stoneCol = 0xFF6E7A70.toInt()
                b.addBox(0f, -0.46f, 0f, 8.0f, 0.48f, len, 0xFF1B3A42.toInt())
                // Mossy stepping stone causeways with rounded edges
                b.addBox(-2.2f, -0.02f, 0f, 1.72f, 0.14f, len, stoneCol)
                b.addBox(0f, -0.02f, 0f, 1.72f, 0.14f, len, stoneCol)
                b.addBox(2.2f, -0.02f, 0f, 1.72f, 0.14f, len, stoneCol)
                b.addBox(-3.85f, 0.30f, 0f, 0.65f, 0.80f, len, 0xFF535E54.toInt())
                b.addBox(3.85f, 0.30f, 0f, 0.65f, 0.80f, len, 0xFF535E54.toInt())
                // Wide lush riverbanks rising into jungle hills
                b.addTerrainBank(-3.7f, -24.0f, -0.32f, 3.1f, len, 6, 5, 0xFF2B5436.toInt(), 0xFF1A3A1E.toInt(), 0.55f, 1.5f)
                b.addTerrainBank(3.7f, 24.0f, -0.32f, 3.1f, len, 6, 5, 0xFF2B5436.toInt(), 0xFF1A3A1E.toInt(), 0.55f, 4.2f)
            }
            TrackBiome.CLIFF -> {
                addRoadSurfaceDetails(b, len, 0xFF83715E.toInt(), 0xFF56493C.toInt(), 0xFF477238.toInt(), 0xFF6E5E4E.toInt())
                b.addBox(0f, -0.75f, 0f, 7.4f, 0.9f, len, 0xFF4D4136.toInt())
                // Towering layered cliff rock face on left, deep valley drop on right
                b.addEllipsoid(-5.2f, 3.2f, 0f, 2.0f, 4.1f, len * 0.60f, 6, 9, 0xFF4C4036.toInt(), noiseAmp = 0.22f, seed = 2.1f)
                b.addEllipsoid(-5.0f, 6.8f, 0f, 1.8f, 0.55f, len * 0.56f, 4, 7, 0xFF3A6A33.toInt(), noiseAmp = 0.16f, seed = 3.4f)
                b.addBox(3.80f, 0.16f, 0f, 0.48f, 0.38f, len, 0xFF5E5044.toInt())
                b.addTerrainBank(4.0f, 25.0f, -6.5f, 0.8f, len, 6, 4, 0xFF2B352D.toInt(), 0xFF1C3E21.toInt(), 0.70f, 5.2f)
            }
            TrackBiome.ANCIENT_JUNGLE, TrackBiome.FOREST_PATH -> {
                val dirt = if (biome == TrackBiome.FOREST_PATH) 0xFF634E36.toInt() else 0xFF70593E.toInt()
                val stone = 0xFF8A7F6A.toInt()
                addRoadSurfaceDetails(b, len, dirt, 0xFF453624.toInt(), 0xFF3C7534.toInt(), 0xFF6D6659.toInt())
                b.addBox(-2.2f, 0.036f, 0.1f, 1.32f, 0.03f, 2.2f, stone)
                b.addBox(0f, 0.036f, -0.15f, 1.36f, 0.03f, 2.3f, stone)
                b.addBox(2.2f, 0.036f, 0.15f, 1.32f, 0.03f, 2.2f, stone)
                // Wide rolling jungle terrain out to ±26m
                b.addTerrainBank(-3.55f, -26.0f, -0.05f, 3.6f, len, 6, 5, 0xFF3A6D31.toInt(), 0xFF1A3B1B.toInt(), 0.62f, 0.8f)
                b.addTerrainBank(3.55f, 26.0f, -0.05f, 3.6f, len, 6, 5, 0xFF3A6D31.toInt(), 0xFF1A3B1B.toInt(), 0.62f, 3.6f)
                b.addEllipsoid(-3.95f, 0.24f, -0.4f, 0.36f, 0.26f, 0.36f, 4, 6, 0xFF448A3B.toInt(), noiseAmp = 0.20f, seed = 0.9f)
                b.addEllipsoid(3.95f, 0.24f, 0.5f, 0.36f, 0.26f, 0.36f, 4, 6, 0xFF448A3B.toInt(), noiseAmp = 0.20f, seed = 1.9f)
            }
            TrackBiome.TEMPLE_RUINS, TrackBiome.BROKEN_TEMPLE, TrackBiome.ANCIENT_GATE, TrackBiome.RUINED_CITY, TrackBiome.MOUNTAIN_TEMPLE -> {
                val stoneCol = when (biome) {
                    TrackBiome.MOUNTAIN_TEMPLE -> 0xFF94897B.toInt()
                    TrackBiome.RUINED_CITY -> 0xFF807464.toInt()
                    else -> 0xFF8C7D65.toInt()
                }
                val trimCol = 0xFFC89E4A.toInt()
                addRoadSurfaceDetails(b, len, stoneCol, 0xFF564B3C.toInt(), 0xFF42733A.toInt(), 0xFF696154.toInt())
                val wallHeight = if (biome == TrackBiome.BROKEN_TEMPLE) 1.35f else 2.85f
                b.addBox(-4.05f, wallHeight * 0.5f, 0f, 0.92f, wallHeight, len, 0xFF6A5C48.toInt())
                b.addBox(4.05f, wallHeight * 0.5f, 0f, 0.92f, wallHeight, len, 0xFF6A5C48.toInt())
                b.addBox(-3.56f, wallHeight - 0.45f, 0f, 0.14f, 0.24f, len, trimCol)
                b.addBox(3.56f, wallHeight - 0.45f, 0f, 0.14f, 0.24f, len, trimCol)
                b.addBox(-3.55f, 0.22f, 0f, 0.28f, 0.44f, len, 0xFF5B5040.toInt())
                b.addBox(3.55f, 0.22f, 0f, 0.28f, 0.44f, len, 0xFF5B5040.toInt())
                // Mossy overgrown capstones on wall tops
                b.addEllipsoid(-4.05f, wallHeight + 0.08f, 0.2f, 0.44f, 0.14f, 1.1f, 4, 6, 0xFF3E7037.toInt(), noiseAmp = 0.16f, seed = 1.5f)
                b.addEllipsoid(4.05f, wallHeight + 0.08f, -0.3f, 0.44f, 0.14f, 1.1f, 4, 6, 0xFF3E7037.toInt(), noiseAmp = 0.16f, seed = 2.8f)
                // Wide rolling jungle foothills beyond temple walls
                b.addTerrainBank(-4.45f, -26.0f, -0.15f, 3.2f, len, 6, 5, 0xFF345E2F.toInt(), 0xFF1A391B.toInt(), 0.55f, 2.3f)
                b.addTerrainBank(4.45f, 26.0f, -0.15f, 3.2f, len, 6, 5, 0xFF345E2F.toInt(), 0xFF1A391B.toInt(), 0.55f, 5.1f)
            }
            else -> {
                addRoadSurfaceDetails(b, len, 0xFF8C7E68.toInt(), 0xFF574E40.toInt(), 0xFF417038.toInt(), 0xFF6B6256.toInt())
                b.addBox(-3.88f, 0.24f, 0f, 0.68f, 0.58f, len, 0xFF635A4B.toInt())
                b.addBox(3.88f, 0.24f, 0f, 0.68f, 0.58f, len, 0xFF635A4B.toInt())
                b.addEllipsoid(-3.88f, 0.58f, 0f, 0.35f, 0.12f, 0.95f, 4, 6, 0xFF42733A.toInt(), noiseAmp = 0.14f, seed = 1.1f)
                b.addEllipsoid(3.88f, 0.58f, 0f, 0.35f, 0.12f, 0.95f, 4, 6, 0xFF42733A.toInt(), noiseAmp = 0.14f, seed = 2.9f)
                b.addTerrainBank(-4.2f, -26.0f, -0.18f, 3.0f, len, 6, 5, 0xFF325A2C.toInt(), 0xFF1A391A.toInt(), 0.58f, 1.4f)
                b.addTerrainBank(4.2f, 26.0f, -0.18f, 3.0f, len, 6, 5, 0xFF325A2C.toInt(), 0xFF1A391A.toInt(), 0.58f, 4.7f)
            }
        }
        return b.build()
    }

    private fun buildWaterSlice(): Mesh {
        val b = MeshBuilder()
        b.addBox(0f, -0.13f, 0f, 7.0f, 0.04f, 3.44f, 0xB8218CA6.toInt())
        return b.build()
    }

    private fun buildBrokenBridgeSlice(missingLane: Int): Mesh {
        val b = MeshBuilder()
        val len = 3.44f
        val plankColor = 0xFF7A5230.toInt()
        val beamColor = 0xFF52341D.toInt()
        for (lane in 0..2) {
            if (lane != missingLane) {
                val lx = (lane - 1) * 2.2f
                b.addBox(lx, -0.02f, 0f, 2.02f, 0.14f, len, plankColor)
                b.addBox(lx, -0.32f, 0f, 0.36f, 0.42f, len, beamColor)
            }
        }
        b.addCylinderY(-3.65f, 0.55f, 0f, 0.16f, 0.14f, 1.25f, 7, beamColor)
        b.addCylinderY(3.65f, 0.55f, 0f, 0.16f, 0.14f, 1.25f, 7, beamColor)
        b.addBox(0f, -7.2f, 0f, 18.0f, 0.4f, len, 0xFF1A4652.toInt())
        b.addTerrainBank(-7.5f, -26.0f, -7.0f, 4.2f, len, 5, 4, 0xFF423930.toInt(), 0xFF214722.toInt(), 0.75f, 1.3f)
        b.addTerrainBank(7.5f, 26.0f, -7.0f, 4.2f, len, 5, 4, 0xFF423930.toInt(), 0xFF214722.toInt(), 0.75f, 3.7f)
        return b.build()
    }

    private fun buildTreeTall(): Mesh {
        val b = MeshBuilder()
        val bark = 0xFF5B3D25.toInt()
        val barkDark = 0xFF442C19.toInt()
        b.addLoftedProfile(
            listOf(
                ProfileRing(0.0f, 0.96f, 0.96f, color = barkDark),
                ProfileRing(1.0f, 0.56f, 0.56f, color = bark),
                ProfileRing(3.6f, 0.42f, 0.40f, cx = 0.14f, color = bark),
                ProfileRing(6.8f, 0.28f, 0.28f, cx = -0.06f, color = bark)
            ),
            sectors = 10,
            fluteAmp = 0.14f,
            fluteFreq = 5
        )
        b.addCapsuleLimb(0.05f, 4.6f, 0f, -1.4f, 6.4f, 0.7f, 0.22f, 0.22f, 0.12f, 0.12f, 7, bark)
        b.addCapsuleLimb(0.05f, 5.1f, 0f, 1.5f, 6.8f, -0.6f, 0.20f, 0.20f, 0.11f, 0.11f, 7, bark)
        // Hanging aerial banyan roots
        b.addCapsuleLimb(-0.9f, 5.7f, 0.4f, -1.0f, 0.5f, 0.45f, 0.045f, 0.045f, 0.03f, 0.03f, 5, barkDark)
        b.addCapsuleLimb(1.1f, 6.0f, -0.4f, 1.2f, 1.4f, -0.35f, 0.04f, 0.04f, 0.025f, 0.025f, 5, barkDark)
        // Multi-tiered organic canopy
        b.addEllipsoid(0f, 7.1f, 0f, 2.50f, 1.50f, 2.35f, 6, 10, 0xFF28632A.toInt(), noiseAmp = 0.18f, seed = 1.2f)
        b.addEllipsoid(-1.3f, 6.4f, 0.7f, 1.65f, 1.10f, 1.55f, 5, 8, 0xFF337834.toInt(), noiseAmp = 0.18f, seed = 2.6f)
        b.addEllipsoid(1.4f, 6.8f, -0.6f, 1.70f, 1.15f, 1.60f, 5, 8, 0xFF3E8C3D.toInt(), noiseAmp = 0.18f, seed = 3.9f)
        b.addEllipsoid(0.2f, 8.3f, 0.1f, 1.75f, 1.05f, 1.68f, 5, 8, 0xFF479842.toInt(), noiseAmp = 0.16f, seed = 5.1f)
        return b.build()
    }

    private fun buildTreeBroad(): Mesh {
        val b = MeshBuilder()
        val bark = 0xFF61432A.toInt()
        val barkDark = 0xFF47301C.toInt()
        b.addLoftedProfile(
            listOf(
                ProfileRing(0.0f, 1.20f, 1.20f, color = barkDark),
                ProfileRing(0.9f, 0.74f, 0.72f, color = bark),
                ProfileRing(2.7f, 0.56f, 0.54f, cx = -0.10f, color = bark),
                ProfileRing(4.4f, 0.42f, 0.42f, cx = 0.05f, color = bark)
            ),
            sectors = 10,
            fluteAmp = 0.16f,
            fluteFreq = 6
        )
        b.addCapsuleLimb(-0.1f, 3.2f, 0f, -1.8f, 4.8f, 0.9f, 0.28f, 0.28f, 0.16f, 0.16f, 7, bark)
        b.addCapsuleLimb(0.1f, 3.4f, 0f, 1.9f, 4.9f, -0.8f, 0.26f, 0.26f, 0.15f, 0.15f, 7, bark)
        b.addCapsuleLimb(-1.2f, 4.2f, 0.6f, -1.3f, 0.2f, 0.65f, 0.05f, 0.05f, 0.03f, 0.03f, 5, barkDark)
        b.addEllipsoid(0f, 5.2f, 0f, 3.25f, 1.50f, 2.95f, 6, 10, 0xFF275E29.toInt(), noiseAmp = 0.18f, seed = 4.1f)
        b.addEllipsoid(-1.8f, 4.9f, 0.9f, 1.95f, 1.20f, 1.85f, 5, 8, 0xFF3E893C.toInt(), noiseAmp = 0.18f, seed = 5.3f)
        b.addEllipsoid(1.9f, 5.0f, -0.8f, 1.90f, 1.15f, 1.80f, 5, 8, 0xFF347834.toInt(), noiseAmp = 0.18f, seed = 6.7f)
        return b.build()
    }

    private fun buildBushCluster(): Mesh {
        val b = MeshBuilder()
        b.addEllipsoid(0f, 0.48f, 0f, 0.80f, 0.58f, 0.76f, 5, 8, 0xFF2F6C30.toInt(), noiseAmp = 0.18f, seed = 1.4f)
        b.addEllipsoid(-0.54f, 0.36f, 0.22f, 0.58f, 0.44f, 0.56f, 5, 7, 0xFF3E843C.toInt(), noiseAmp = 0.18f, seed = 2.8f)
        b.addEllipsoid(0.50f, 0.40f, -0.22f, 0.60f, 0.46f, 0.58f, 5, 7, 0xFF265A27.toInt(), noiseAmp = 0.18f, seed = 4.2f)
        for (i in 0 until 7) {
            val a = i * (Math3D.PI * 2f / 7f)
            b.addCapsuleLimb(
                0f, 0.16f, 0f,
                cos(a) * 1.05f, 0.48f, sin(a) * 1.05f,
                0.08f, 0.03f, 0.02f, 0.01f,
                5, 0xFF4B9642.toInt()
            )
        }
        return b.build()
    }

    private fun buildFallenBranch(): Mesh {
        val b = MeshBuilder()
        b.addCapsuleLimb(-0.72f, 0.14f, -0.10f, 0.72f, 0.20f, 0.10f, 0.15f, 0.15f, 0.10f, 0.10f, 8, 0xFF5B3D24.toInt())
        b.addCapsuleLimb(0.10f, 0.18f, 0.02f, 0.55f, 0.34f, 0.28f, 0.07f, 0.07f, 0.03f, 0.03f, 6, 0xFF427A3B.toInt())
        return b.build()
    }

    private fun buildRock(scale: Float, seed: Float): Mesh {
        val b = MeshBuilder()
        val rock = 0xFF625F59.toInt()
        val moss = 0xFF417238.toInt()
        b.addEllipsoid(0f, 0.42f * scale, 0f, 0.78f * scale, 0.52f * scale, 0.70f * scale, 6, 9, rock, noiseAmp = 0.24f, seed = seed)
        b.addEllipsoid(0.35f * scale, 0.32f * scale, 0.22f * scale, 0.48f * scale, 0.34f * scale, 0.45f * scale, 5, 7, MeshBuilder.shadeColor(rock, 0.88f), noiseAmp = 0.22f, seed = seed + 1.5f)
        b.addEllipsoid(-0.10f * scale, 0.72f * scale, -0.05f * scale, 0.48f * scale, 0.16f * scale, 0.42f * scale, 4, 7, moss, noiseAmp = 0.16f, seed = seed + 3.1f)
        return b.build()
    }

    private fun buildAncientPillar(broken: Boolean): Mesh {
        val b = MeshBuilder()
        val stone = 0xFF7D7465.toInt()
        val darkStone = 0xFF5E5649.toInt()
        val moss = 0xFF426F39.toInt()
        b.addBox(0f, 0.28f, 0f, 1.32f, 0.56f, 1.32f, darkStone)
        b.addCylinderY(0f, 0.68f, 0f, 0.58f, 0.50f, 0.24f, 12, stone)
        val h = if (broken) 2.2f else 4.8f
        b.addLoftedProfile(
            listOf(
                ProfileRing(0.80f, 0.48f, 0.48f, color = stone),
                ProfileRing(0.80f + h * 0.5f, 0.44f, 0.44f, color = MeshBuilder.shadeColor(stone, 0.96f)),
                ProfileRing(0.80f + h, 0.40f, 0.40f, color = stone)
            ),
            sectors = 12,
            fluteAmp = 0.08f,
            fluteFreq = 12
        )
        if (!broken) {
            b.addBox(0f, 5.78f, 0f, 1.28f, 0.42f, 1.28f, 0xFFC59B4A.toInt())
        } else {
            b.addEllipsoid(0.08f, 3.05f, 0f, 0.42f, 0.22f, 0.38f, 4, 7, moss, noiseAmp = 0.22f, seed = 2.2f)
        }
        return b.build()
    }

    private fun buildStoneStatue(): Mesh {
        val b = MeshBuilder()
        val stone = 0xFF6B675E.toInt()
        val dark = 0xFF524E46.toInt()
        val gold = 0xFFD9A33A.toInt()
        b.addBox(0f, 0.45f, 0f, 1.55f, 0.90f, 1.55f, dark)
        b.addBox(0f, 1.02f, 0f, 1.25f, 0.24f, 1.25f, stone)
        b.addLoftedProfile(
            listOf(
                ProfileRing(1.14f, 0.52f, 0.46f, color = stone),
                ProfileRing(2.10f, 0.44f, 0.38f, color = stone),
                ProfileRing(2.95f, 0.56f, 0.42f, color = MeshBuilder.shadeColor(stone, 1.06f)),
                ProfileRing(3.15f, 0.28f, 0.26f, color = stone)
            ),
            sectors = 10
        )
        b.addEllipsoid(0f, 3.55f, 0f, 0.36f, 0.42f, 0.38f, 6, 10, stone)
        b.addBox(0f, 4.08f, 0f, 1.12f, 0.28f, 0.42f, gold)
        b.addBox(-0.14f, 3.60f, 0.36f, 0.12f, 0.08f, 0.08f, 0xFF2FD388.toInt())
        b.addBox(0.14f, 3.60f, 0.36f, 0.12f, 0.08f, 0.08f, 0xFF2FD388.toInt())
        return b.build()
    }

    private fun buildRuinedWall(): Mesh {
        val b = MeshBuilder()
        val stone = 0xFF726756.toInt()
        b.addBox(0f, 0.95f, 0f, 0.85f, 1.9f, 3.2f, stone)
        b.addEllipsoid(0f, 2.05f, -0.5f, 0.44f, 0.55f, 0.90f, 4, 7, MeshBuilder.shadeColor(stone, 0.9f), noiseAmp = 0.18f, seed = 1.9f)
        b.addEllipsoid(0f, 1.98f, 0.7f, 0.40f, 0.22f, 0.75f, 4, 6, 0xFF42733A.toInt(), noiseAmp = 0.18f, seed = 3.2f)
        return b.build()
    }

    private fun buildTorchStand(): Mesh {
        val b = MeshBuilder()
        b.addCylinderY(0f, 0.9f, 0f, 0.13f, 0.09f, 1.8f, 8, 0xFF4F463D.toInt())
        b.addCylinderY(0f, 1.85f, 0f, 0.14f, 0.26f, 0.24f, 8, 0xFFB8883B.toInt())
        return b.build()
    }

    private fun buildTorchFlame(): Mesh {
        val b = MeshBuilder()
        b.addCylinderY(0f, 0.22f, 0f, 0.22f, 0.02f, 0.48f, 6, 0xFFFF7A2F.toInt(), capTop = false)
        b.addCylinderY(0f, 0.16f, 0f, 0.12f, 0.01f, 0.30f, 6, 0xFFFFDF6B.toInt(), capTop = false)
        return b.build()
    }

    private fun buildTempleGateArch(): Mesh {
        val b = MeshBuilder()
        val stone = 0xFF7D705C.toInt()
        val gold = 0xFFC59B4A.toInt()
        b.addBox(-3.95f, 0.35f, 0f, 1.4f, 0.7f, 1.4f, 0xFF5D5346.toInt())
        b.addBox(3.95f, 0.35f, 0f, 1.4f, 0.7f, 1.4f, 0xFF5D5346.toInt())
        b.addCylinderY(-4.15f, 3.0f, 0f, 0.62f, 0.54f, 4.7f, 10, stone)
        b.addCylinderY(4.15f, 3.0f, 0f, 0.62f, 0.54f, 4.7f, 10, stone)
        b.addBox(0f, 5.7f, 0f, 9.9f, 1.10f, 1.25f, stone)
        b.addBox(0f, 6.4f, 0f, 6.4f, 0.45f, 0.9f, gold)
        b.addEllipsoid(-2.4f, 6.35f, 0f, 1.1f, 0.25f, 0.65f, 4, 6, 0xFF3B6E35.toInt(), noiseAmp = 0.16f, seed = 2.1f)
        b.addEllipsoid(2.6f, 6.35f, 0f, 1.0f, 0.25f, 0.65f, 4, 6, 0xFF3B6E35.toInt(), noiseAmp = 0.16f, seed = 4.1f)
        return b.build()
    }

    private fun buildHangingVines(): Mesh {
        val b = MeshBuilder()
        val vine = 0xFF2D6E32.toInt()
        val leaf = 0xFF429246.toInt()
        val xs = floatArrayOf(-2.8f, -1.35f, 1.45f, 2.9f)
        val bottoms = floatArrayOf(3.0f, 3.9f, 3.8f, 3.2f)
        for (i in xs.indices) {
            val x = xs[i]
            val bot = bottoms[i]
            val sway = if (i % 2 == 0) 0.22f else -0.22f
            b.addCapsuleLimb(x, 5.8f, 0f, x + sway, (5.8f + bot) * 0.5f, 0.1f, 0.05f, 0.05f, 0.045f, 0.045f, 6, vine)
            b.addCapsuleLimb(x + sway, (5.8f + bot) * 0.5f, 0.1f, x, bot, -0.05f, 0.045f, 0.045f, 0.03f, 0.03f, 6, leaf)
            b.addEllipsoid(x + sway * 0.6f, bot + 0.55f, 0f, 0.18f, 0.14f, 0.14f, 3, 5, leaf)
        }
        return b.build()
    }

    private fun buildCliffWall(): Mesh {
        val b = MeshBuilder()
        b.addEllipsoid(0f, 2.8f, 0f, 1.45f, 3.1f, 2.0f, 5, 8, 0xFF51443A.toInt(), noiseAmp = 0.22f, seed = 2.5f)
        b.addEllipsoid(0f, 5.7f, 0f, 1.50f, 0.38f, 2.05f, 4, 7, 0xFF3A6C35.toInt(), noiseAmp = 0.16f, seed = 4.1f)
        return b.build()
    }

    private fun buildSunRay(): Mesh {
        val b = MeshBuilder()
        b.addCylinderY(0f, 4.2f, 0f, 0.72f, 0.32f, 9.2f, 8, 0x22FFE8A8, capTop = false)
        return b.build()
    }

    private fun buildWarningStrip(): Mesh {
        val b = MeshBuilder()
        b.addBox(0f, 0.05f, 0f, 1.85f, 0.04f, 0.45f, 0xCCFF5A24.toInt())
        return b.build()
    }

    private fun buildObstacle(type: ObstacleType): Mesh {
        val b = MeshBuilder()
        when (type) {
            ObstacleType.FALLEN_LOG -> {
                b.addCapsuleLimb(-0.96f, 0.46f, 0f, 0.96f, 0.48f, 0f, 0.42f, 0.42f, 0.38f, 0.38f, 10, 0xFF6B4829.toInt())
                b.addEllipsoid(-0.45f, 0.86f, 0.08f, 0.38f, 0.12f, 0.24f, 4, 6, 0xFF3E7837.toInt(), noiseAmp = 0.16f, seed = 1.1f)
            }
            ObstacleType.SMALL_WALL -> {
                b.addBox(-0.78f, 0.45f, 0f, 0.24f, 0.90f, 0.36f, 0xFF685C4D.toInt())
                b.addBox(0.78f, 0.45f, 0f, 0.24f, 0.90f, 0.36f, 0xFF685C4D.toInt())
                b.addBox(0f, 0.76f, 0f, 1.88f, 0.34f, 0.30f, 0xFFD99838.toInt())
            }
            ObstacleType.LOW_ROCK -> {
                b.addEllipsoid(0f, 0.44f, 0f, 0.72f, 0.50f, 0.62f, 6, 9, 0xFF6D6A63.toInt(), noiseAmp = 0.22f, seed = 3.3f)
                b.addEllipsoid(0f, 0.84f, 0f, 0.44f, 0.14f, 0.36f, 4, 7, 0xFF42733A.toInt(), noiseAmp = 0.14f, seed = 1.8f)
            }
            ObstacleType.SPIKED_BARRICADE -> {
                b.addBox(0f, 0.24f, 0f, 1.8f, 0.48f, 0.68f, 0xFF534E4A.toInt())
                for (i in -2..2) {
                    b.addCylinderY(i * 0.35f, 0.72f, 0f, 0.14f, 0.01f, 0.54f, 6, 0xFFD5DCE3.toInt(), capTop = false)
                }
            }
            ObstacleType.HANGING_BARRIER, ObstacleType.OVERHEAD_BEAM -> {
                val beamCol = if (type == ObstacleType.OVERHEAD_BEAM) 0xFF6B4829.toInt() else 0xFF7F715D.toInt()
                b.addCylinderY(-0.88f, 1.35f, 0f, 0.14f, 0.12f, 2.7f, 8, 0xFF5D5346.toInt())
                b.addCylinderY(0.88f, 1.35f, 0f, 0.14f, 0.12f, 2.7f, 8, 0xFF5D5346.toInt())
                b.addBox(0f, 2.00f, 0f, 2.02f, 1.48f, 0.65f, beamCol)
                b.addBox(0f, 1.26f, 0f, 2.04f, 0.20f, 0.70f, 0xFFFF6A24.toInt())
            }
            ObstacleType.STONE_BLOCK -> {
                b.addBox(0f, 1.25f, 0f, 1.78f, 2.5f, 1.02f, 0xFF7B7060.toInt())
                b.addBox(0f, 2.55f, 0f, 1.92f, 0.26f, 1.15f, 0xFF5D5346.toInt())
                b.addBox(0f, 1.35f, 0.54f, 1.12f, 0.24f, 0.08f, 0xFFC59B4A.toInt())
            }
            ObstacleType.TREE_TRUNK -> {
                b.addLoftedProfile(
                    listOf(
                        ProfileRing(0.0f, 0.88f, 0.88f, color = 0xFF4A301B.toInt()),
                        ProfileRing(1.6f, 0.64f, 0.64f, color = 0xFF5A3C24.toInt()),
                        ProfileRing(3.2f, 0.52f, 0.52f, color = 0xFF5A3C24.toInt())
                    ),
                    sectors = 10, fluteAmp = 0.10f, fluteFreq = 5
                )
                b.addEllipsoid(0f, 3.65f, 0f, 1.35f, 0.85f, 1.30f, 5, 8, 0xFF2D6D31.toInt(), noiseAmp = 0.18f, seed = 2.1f)
            }
            ObstacleType.TEMPLE_PILLAR -> {
                b.addBox(0f, 0.35f, 0f, 1.55f, 0.7f, 1.55f, 0xFF6B6050.toInt())
                b.addCylinderY(0f, 2.15f, 0f, 0.62f, 0.56f, 2.9f, 10, 0xFF837663.toInt())
            }
            ObstacleType.LARGE_GATE -> {
                b.addBox(0f, 1.65f, 0f, 1.95f, 3.3f, 0.85f, 0xFF6A5E4D.toInt())
                b.addBox(0f, 1.65f, 0.45f, 1.25f, 2.4f, 0.08f, 0xFF3E352B.toInt())
                b.addBox(0f, 2.9f, 0.48f, 1.55f, 0.30f, 0.10f, 0xFFC59B4A.toInt())
            }
            ObstacleType.FIRE_TRAP -> {
                b.addCylinderY(0f, 0.65f, 0f, 0.72f, 0.58f, 1.3f, 10, 0xFF453D37.toInt())
                b.addCylinderY(0f, 1.95f, 0f, 0.56f, 0.08f, 1.55f, 8, 0xFFFF6A24.toInt(), capTop = false)
                b.addCylinderY(0f, 1.75f, 0f, 0.34f, 0.04f, 1.05f, 7, 0xFFFFDF59.toInt(), capTop = false)
            }
            ObstacleType.MOVING_SENTINEL -> {
                b.addLoftedProfile(
                    listOf(
                        ProfileRing(0.15f, 0.82f, 0.54f, color = 0xFFC59B4A.toInt()),
                        ProfileRing(0.35f, 0.74f, 0.46f, color = 0xFF363D48.toInt()),
                        ProfileRing(2.15f, 0.62f, 0.40f, color = 0xFF2D333D.toInt()),
                        ProfileRing(2.35f, 0.42f, 0.30f, color = 0xFFC59B4A.toInt())
                    ),
                    sectors = 8
                )
                b.addEllipsoid(0f, 1.55f, 0.44f, 0.34f, 0.18f, 0.10f, 4, 6, 0xFFFF4224.toInt())
            }
            ObstacleType.ROLLING_ROCK -> {
                b.addEllipsoid(0f, 0f, 0f, 0.94f, 0.92f, 0.94f, 7, 10, 0xFF7A7367.toInt(), noiseAmp = 0.16f, seed = 4.9f)
                b.addCylinderZ(0f, 0f, 0f, 0.32f, 1.92f, 8, 0xFFC59B4A.toInt())
            }
            ObstacleType.COLLAPSING_BRIDGE -> {
                b.addBox(0f, -0.02f, 0f, 1.95f, 0.08f, 2.2f, 0xFF14181E.toInt())
                b.addBox(0f, 0.10f, -1.0f, 1.85f, 0.16f, 0.24f, 0xFF7A5230.toInt())
                b.addBox(0f, 0.10f, 1.0f, 1.85f, 0.16f, 0.24f, 0xFF7A5230.toInt())
            }
            ObstacleType.SWINGING_PENDULUM -> {
                b.addCylinderY(0f, -1.1f, 0f, 0.11f, 0.11f, 2.2f, 8, 0xFF5D5346.toInt())
                b.addCylinderZ(0f, -2.15f, 0f, 0.72f, 0.36f, 10, 0xFF3E444E.toInt())
                b.addBox(0f, -2.15f, 0.20f, 1.30f, 0.18f, 0.08f, 0xFFFF5A24.toInt())
            }
            ObstacleType.WATER_HAZARD -> {
                b.addBox(0f, 0.02f, 0f, 1.90f, 0.14f, 2.1f, 0xFF1A5E7A.toInt())
                b.addBox(0f, 0.10f, -0.95f, 1.95f, 0.18f, 0.22f, 0xFF7AD2E8.toInt())
                b.addBox(0f, 0.10f, 0.95f, 1.95f, 0.18f, 0.22f, 0xFF7AD2E8.toInt())
            }
        }
        return b.build()
    }

    private fun buildCoin(): Mesh {
        val b = MeshBuilder()
        b.addCylinderZ(0f, 0f, 0f, 0.42f, 0.11f, 12, 0xFFF4B942.toInt())
        b.addCylinderZ(0f, 0f, 0f, 0.24f, 0.15f, 8, 0xFFFFE585.toInt())
        return b.build()
    }

    private fun buildPowerUp(type: PowerUpType): Mesh {
        val b = MeshBuilder()
        val col = type.accentHex.toInt()
        when (type) {
            PowerUpType.COIN_MAGNET -> {
                b.addCapsuleLimb(-0.28f, -0.18f, 0f, -0.28f, 0.32f, 0f, 0.09f, 0.09f, 0.09f, 0.09f, 8, col)
                b.addCapsuleLimb(0.28f, -0.18f, 0f, 0.28f, 0.32f, 0f, 0.09f, 0.09f, 0.09f, 0.09f, 8, col)
                b.addCapsuleLimb(-0.28f, -0.20f, 0f, 0.28f, -0.20f, 0f, 0.09f, 0.09f, 0.09f, 0.09f, 8, 0xFFD8E4EC.toInt())
                b.addEllipsoid(-0.28f, 0.36f, 0f, 0.11f, 0.09f, 0.11f, 4, 6, 0xFFF25252.toInt())
                b.addEllipsoid(0.28f, 0.36f, 0f, 0.11f, 0.09f, 0.11f, 4, 6, 0xFFF25252.toInt())
            }
            PowerUpType.SHIELD -> {
                b.addEllipsoid(0f, 0f, 0f, 0.34f, 0.42f, 0.10f, 5, 8, col)
                b.addEllipsoid(0f, 0f, 0f, 0.18f, 0.24f, 0.13f, 4, 7, 0xFFFFE078.toInt())
            }
            PowerUpType.SCORE_MULTIPLIER -> {
                b.addCylinderY(0f, 0.22f, 0f, 0.38f, 0.02f, 0.44f, 6, col, capTop = false)
                b.addCylinderY(0f, -0.22f, 0f, 0.02f, 0.38f, 0.44f, 6, MeshBuilder.shadeColor(col, 0.85f), capBottom = false)
            }
            PowerUpType.SPEED_BOOST -> {
                b.addBox(0.06f, 0.18f, 0f, 0.28f, 0.46f, 0.18f, col)
                b.addBox(-0.06f, -0.18f, 0f, 0.28f, 0.46f, 0.18f, 0xFFFFDF59.toInt())
            }
            PowerUpType.COIN_BOOST -> {
                b.addSphere(0f, 0f, 0f, 0.36f, 6, 10, col)
                b.addCylinderY(0f, 0f, 0f, 0.46f, 0.46f, 0.10f, 10, 0xFFFFF0A8.toInt())
            }
        }
        return b.build()
    }

    private fun buildShadowDisk(): Mesh {
        val flat = MeshBuilder()
        flat.addCylinderY(0f, 0f, 0f, 0.56f, 0.56f, 0.02f, 14, 0x8805070A.toInt())
        return flat.build()
    }

    private fun buildParticleCube(): Mesh {
        val b = MeshBuilder()
        b.addBox(0f, 0f, 0f, 1f, 1f, 1f, 0xFFFFFFFF.toInt())
        return b.build()
    }

    private fun buildShieldBubble(): Mesh {
        val b = MeshBuilder()
        b.addSphere(0f, 0f, 0f, 1.05f, 8, 12, 0x552FD388)
        return b.build()
    }

    private fun buildCharacterMeshes(skin: CharacterSkin): CharacterMeshes {
        val isJisan = skin.id == "jisan"
        val tunicDark = MeshBuilder.shadeColor(skin.tunicColor, 0.76f)
        val tunicLight = MeshBuilder.shadeColor(skin.tunicColor, 1.12f)
        val skinShadow = MeshBuilder.shadeColor(skin.skinTone, 0.87f)
        val lipTone = MeshBuilder.lerpColor(skin.skinTone, 0xFFAE5850.toInt(), 0.42f)
        val trousersCol = if (isJisan) 0xFF1A202E.toInt() else 0xFF333B46.toInt()
        val bootLeather = if (isJisan) 0xFF2B1C16.toInt() else 0xFF4B301C.toInt()
        val bootSole = 0xFF1C1511.toInt()
        val beltCol = if (isJisan) 0xFF2C1B12.toInt() else 0xFF3E2918.toInt()
        val irisCol = if (isJisan) 0xFF2A6F8E.toInt() else 0xFF3B281B.toInt()

        // --- Realistic Sculpted Human Head (-Z facing forward) ---
        val headB = MeshBuilder()
        // Muscular neck + open collar trim
        headB.addCapsuleLimb(0f, -0.025f, 0.012f, 0f, 0.105f, 0f, 0.056f, 0.054f, 0.049f, 0.047f, 12, skinShadow)
        headB.addLoftedProfile(
            listOf(
                ProfileRing(-0.01f, 0.072f, 0.068f, cz = 0.008f, color = tunicDark),
                ProfileRing(0.022f, 0.064f, 0.060f, cz = 0.006f, color = skin.accentColor)
            ),
            sectors = 14, capBottom = false, capTop = false
        )
        // Cranium + cheekbones + tapered human jawline & chin
        headB.addEllipsoid(0f, 0.200f, 0.004f, 0.098f, 0.120f, 0.108f, 9, 16, skin.skinTone)
        headB.addEllipsoid(-0.048f, 0.175f, -0.072f, 0.036f, 0.024f, 0.030f, 4, 8, skin.skinTone)
        headB.addEllipsoid(0.048f, 0.175f, -0.072f, 0.036f, 0.024f, 0.030f, 4, 8, skin.skinTone)
        headB.addEllipsoid(0f, 0.125f, -0.026f, 0.064f, 0.052f, 0.068f, 6, 12, skin.skinTone)
        headB.addEllipsoid(0f, 0.102f, -0.072f, 0.034f, 0.024f, 0.028f, 4, 8, skinShadow)
        // Nose bridge & tip
        headB.addCapsuleLimb(0f, 0.202f, -0.098f, 0f, 0.166f, -0.112f, 0.011f, 0.012f, 0.015f, 0.015f, 6, skin.skinTone, skinShadow)
        // Natural upper & lower lips
        headB.addEllipsoid(0f, 0.138f, -0.095f, 0.024f, 0.008f, 0.013f, 3, 6, lipTone, shadeGradient = false)
        headB.addEllipsoid(0f, 0.129f, -0.093f, 0.021f, 0.008f, 0.012f, 3, 6, lipTone, shadeGradient = false)
        // Ears
        headB.addEllipsoid(-0.098f, 0.186f, 0.010f, 0.017f, 0.034f, 0.024f, 4, 7, skinShadow)
        headB.addEllipsoid(0.098f, 0.186f, 0.010f, 0.017f, 0.034f, 0.024f, 4, 7, skinShadow)
        // Eyes: sclera + iris + pupil + brow ridge + eyebrows
        headB.addEllipsoid(-0.038f, 0.204f, -0.094f, 0.018f, 0.011f, 0.011f, 3, 6, 0xFFF7F7F7.toInt(), shadeGradient = false)
        headB.addEllipsoid(0.038f, 0.204f, -0.094f, 0.018f, 0.011f, 0.011f, 3, 6, 0xFFF7F7F7.toInt(), shadeGradient = false)
        headB.addEllipsoid(-0.038f, 0.204f, -0.101f, 0.010f, 0.010f, 0.007f, 3, 5, irisCol, shadeGradient = false)
        headB.addEllipsoid(0.038f, 0.204f, -0.101f, 0.010f, 0.010f, 0.007f, 3, 5, irisCol, shadeGradient = false)
        headB.addEllipsoid(-0.038f, 0.204f, -0.105f, 0.005f, 0.005f, 0.004f, 3, 5, 0xFF14181F.toInt(), shadeGradient = false)
        headB.addEllipsoid(0.038f, 0.204f, -0.105f, 0.005f, 0.005f, 0.004f, 3, 5, 0xFF14181F.toInt(), shadeGradient = false)
        headB.addCapsuleLimb(-0.056f, 0.226f, -0.094f, -0.020f, 0.231f, -0.098f, 0.007f, 0.007f, 0.005f, 0.005f, 5, skin.hairOrHelmColor)
        headB.addCapsuleLimb(0.020f, 0.231f, -0.098f, 0.056f, 0.226f, -0.094f, 0.005f, 0.005f, 0.007f, 0.007f, 5, skin.hairOrHelmColor)
        // Sculpted layered human hair & sideburns
        headB.addEllipsoid(0f, 0.254f, 0.016f, 0.108f, 0.088f, 0.118f, 6, 12, skin.hairOrHelmColor, noiseAmp = 0.05f, seed = 1.5f)
        headB.addEllipsoid(0f, 0.194f, 0.068f, 0.100f, 0.092f, 0.068f, 5, 10, skin.hairOrHelmColor)
        headB.addEllipsoid(-0.088f, 0.195f, -0.018f, 0.018f, 0.042f, 0.032f, 4, 6, skin.hairOrHelmColor)
        headB.addEllipsoid(0.088f, 0.195f, -0.018f, 0.018f, 0.042f, 0.032f, 4, 6, skin.hairOrHelmColor)
        headB.addEllipsoid(-0.048f, 0.278f, -0.062f, 0.052f, 0.035f, 0.054f, 4, 8, skin.hairOrHelmColor)
        headB.addEllipsoid(0.042f, 0.284f, -0.058f, 0.060f, 0.038f, 0.056f, 4, 8, skin.hairOrHelmColor)
        if (isJisan) {
            // Swept royal heroic hair spike + golden Sunblade circlet with jewel crest
            headB.addEllipsoid(0f, 0.302f, -0.044f, 0.046f, 0.036f, 0.062f, 4, 8, skin.hairOrHelmColor)
            headB.addLoftedProfile(
                listOf(
                    ProfileRing(0.228f, 0.106f, 0.114f, cz = 0.005f, color = skin.accentColor),
                    ProfileRing(0.258f, 0.108f, 0.116f, cz = 0.005f, color = 0xFFFFE078.toInt())
                ),
                sectors = 16, capBottom = false, capTop = false
            )
            headB.addEllipsoid(0f, 0.246f, -0.112f, 0.022f, 0.028f, 0.014f, 4, 6, 0xFFE63946.toInt(), shadeGradient = false)
        } else {
            headB.addLoftedProfile(
                listOf(
                    ProfileRing(0.228f, 0.106f, 0.114f, cz = 0.005f, color = skin.accentColor),
                    ProfileRing(0.256f, 0.107f, 0.115f, cz = 0.005f, color = skin.accentColor)
                ),
                sectors = 14, capBottom = false, capTop = false
            )
        }
        val head = register(headB.build())

        // --- Athletic Human Torso (-Z chest forward, +Z pack back) ---
        val torsoB = MeshBuilder()
        torsoB.addLoftedProfile(
            listOf(
                ProfileRing(-0.045f, 0.156f, 0.100f, color = trousersCol),
                ProfileRing(0.035f, 0.150f, 0.096f, color = tunicDark),
                ProfileRing(0.115f, 0.136f, 0.088f, color = skin.tunicColor),
                ProfileRing(0.275f, 0.168f, 0.108f, cz = -0.008f, color = skin.tunicColor),
                ProfileRing(0.435f, 0.208f, 0.124f, cz = -0.014f, color = tunicLight),
                ProfileRing(0.545f, 0.220f, 0.106f, color = skin.tunicColor),
                ProfileRing(0.595f, 0.082f, 0.070f, color = tunicDark)
            ),
            sectors = 16
        )
        // Subtle anatomical pectoral chest contour & V-neck skin throat
        torsoB.addEllipsoid(-0.072f, 0.43f, -0.100f, 0.068f, 0.068f, 0.034f, 4, 8, tunicLight)
        torsoB.addEllipsoid(0.072f, 0.43f, -0.100f, 0.068f, 0.068f, 0.034f, 4, 8, tunicLight)
        torsoB.addEllipsoid(0f, 0.565f, -0.068f, 0.044f, 0.036f, 0.028f, 4, 7, skinShadow)
        // Belt, buckle, cross-harness & pack
        torsoB.addLoftedProfile(
            listOf(
                ProfileRing(0.042f, 0.152f, 0.098f, color = beltCol),
                ProfileRing(0.095f, 0.148f, 0.095f, color = beltCol)
            ),
            sectors = 16, capBottom = false, capTop = false
        )
        torsoB.addBox(0f, 0.07f, -0.100f, 0.076f, 0.056f, 0.024f, skin.accentColor)
        torsoB.addCapsuleLimb(-0.15f, 0.52f, -0.105f, 0.15f, 0.09f, -0.095f, 0.022f, 0.014f, 0.022f, 0.014f, 6, beltCol)
        torsoB.addCapsuleLimb(-0.15f, 0.52f, 0.105f, 0.15f, 0.09f, 0.095f, 0.022f, 0.014f, 0.022f, 0.014f, 6, beltCol)
        torsoB.addEllipsoid(0f, 0.34f, 0.162f, 0.128f, 0.162f, 0.068f, 5, 10, if (isJisan) 0xFF361F1C.toInt() else 0xFF6B4728.toInt())
        torsoB.addCylinderZ(0f, 0.48f, 0.172f, 0.050f, 0.24f, 8, skin.accentColor)
        if (isJisan) {
            // Royal Sunblade golden chest emblem & gilded shoulder trim
            torsoB.addEllipsoid(0f, 0.42f, -0.126f, 0.048f, 0.048f, 0.018f, 4, 8, skin.accentColor, shadeGradient = false)
            torsoB.addEllipsoid(0f, 0.42f, -0.136f, 0.022f, 0.022f, 0.012f, 3, 6, 0xFFE63946.toInt(), shadeGradient = false)
        }
        val torso = register(torsoB.build())

        // --- Sculpted Human Upper Arm (deltoid + bicep) ---
        val armUB = MeshBuilder()
        armUB.addEllipsoid(0f, 0f, 0f, 0.074f, 0.072f, 0.074f, 5, 10, if (isJisan) skin.accentColor else tunicLight)
        armUB.addCapsuleLimb(0f, -0.02f, 0f, 0f, -0.27f, 0f, 0.060f, 0.058f, 0.046f, 0.046f, 10, skin.tunicColor, skin.skinTone)
        val armUpper = register(armUB.build())

        // --- Sculpted Forearm + Wrist Cuff + Articulated 5-Finger Human Hand ---
        val armLB = MeshBuilder()
        armLB.addCapsuleLimb(0f, 0f, 0f, 0f, -0.24f, 0f, 0.046f, 0.046f, 0.032f, 0.030f, 10, skin.skinTone, skinShadow)
        armLB.addCylinderY(0f, -0.185f, 0f, 0.040f, 0.044f, 0.080f, 10, skin.accentColor)
        // Palm
        armLB.addEllipsoid(0f, -0.270f, -0.004f, 0.034f, 0.038f, 0.020f, 4, 8, skin.skinTone)
        // Individual fingers (4 curved fingers + opposable thumb)
        for (f in 0 until 4) {
            val fx = -0.022f + f * 0.0145f
            armLB.addCapsuleLimb(fx, -0.296f, -0.004f, fx * 0.9f, -0.340f, -0.018f, 0.007f, 0.007f, 0.0055f, 0.0055f, 5, skinShadow)
        }
        armLB.addCapsuleLimb(0f, -0.264f, -0.018f, 0f, -0.292f, -0.046f, 0.011f, 0.011f, 0.008f, 0.008f, 6, skin.skinTone)
        val armLower = register(armLB.build())

        // --- Athletic Human Thigh ---
        val legUB = MeshBuilder()
        legUB.addCapsuleLimb(0f, 0f, 0f, 0f, -0.41f, 0f, 0.094f, 0.098f, 0.064f, 0.066f, 12, trousersCol, MeshBuilder.shadeColor(trousersCol, 0.85f))
        val legUpper = register(legUB.build())

        // --- Knee Pad + Muscular Calf Taper + Trail Boot ---
        val legLB = MeshBuilder()
        legLB.addEllipsoid(0f, 0f, -0.014f, 0.066f, 0.062f, 0.066f, 4, 8, if (isJisan) skin.accentColor else beltCol)
        legLB.addCapsuleLimb(0f, 0f, 0f, 0f, -0.20f, 0.008f, 0.063f, 0.066f, 0.064f, 0.070f, 10, trousersCol, bootLeather)
        legLB.addCapsuleLimb(0f, -0.20f, 0.008f, 0f, -0.37f, 0f, 0.062f, 0.066f, 0.043f, 0.045f, 10, bootLeather, MeshBuilder.shadeColor(bootLeather, 0.85f))
        legLB.addEllipsoid(0f, -0.392f, 0.018f, 0.056f, 0.038f, 0.064f, 4, 8, bootLeather)
        legLB.addEllipsoid(0f, -0.398f, -0.072f, 0.054f, 0.034f, 0.076f, 4, 8, bootSole)
        if (isJisan) {
            legLB.addCylinderY(0f, -0.22f, 0.006f, 0.064f, 0.066f, 0.04f, 10, skin.accentColor)
        }
        val legLower = register(legLB.build())

        // --- Flowing Scarf / Royal Cloak (+Z back) ---
        val capeB = MeshBuilder()
        val capeWidth = if (isJisan) 0.25f else 0.21f
        val capeLen = if (isJisan) -0.72f else -0.56f
        capeB.addLoftedProfile(
            listOf(
                ProfileRing(0.0f, 0.14f, 0.025f, color = skin.capeColor),
                ProfileRing(capeLen * 0.5f, capeWidth * 0.86f, 0.022f, cz = 0.025f, color = skin.capeColor),
                ProfileRing(capeLen, capeWidth, 0.018f, cz = 0.050f, color = if (isJisan) skin.accentColor else MeshBuilder.shadeColor(skin.capeColor, 0.84f))
            ),
            sectors = 10
        )
        val cape = register(capeB.build())

        return CharacterMeshes(head, torso, armUpper, armLower, legUpper, legLower, cape)
    }

    private fun buildGuardianTorso(): Mesh {
        val b = MeshBuilder()
        val obsidian = 0xFF23272E.toInt()
        val basalt = 0xFF3B404A.toInt()
        val ember = 0xFFFF5E26.toInt()
        b.addLoftedProfile(
            listOf(
                ProfileRing(0.0f, 0.56f, 0.40f, color = obsidian),
                ProfileRing(0.55f, 0.72f, 0.48f, color = basalt),
                ProfileRing(1.05f, 0.84f, 0.54f, color = obsidian),
                ProfileRing(1.25f, 0.42f, 0.36f, color = basalt)
            ),
            sectors = 10
        )
        b.addEllipsoid(0f, 0.65f, -0.46f, 0.30f, 0.28f, 0.12f, 5, 8, ember)
        b.addEllipsoid(-0.84f, 1.00f, 0f, 0.34f, 0.30f, 0.36f, 5, 8, basalt, noiseAmp = 0.14f, seed = 1.3f)
        b.addEllipsoid(0.84f, 1.00f, 0f, 0.34f, 0.30f, 0.36f, 5, 8, basalt, noiseAmp = 0.14f, seed = 2.6f)
        return b.build()
    }

    private fun buildGuardianHead(): Mesh {
        val b = MeshBuilder()
        val obsidian = 0xFF1B1E24.toInt()
        val gold = 0xFFC59B4A.toInt()
        b.addEllipsoid(0f, 0.30f, 0f, 0.38f, 0.40f, 0.38f, 6, 10, obsidian, noiseAmp = 0.10f, seed = 3.1f)
        b.addCapsuleLimb(-0.34f, 0.48f, 0f, -0.56f, 0.96f, -0.14f, 0.11f, 0.11f, 0.03f, 0.03f, 7, gold)
        b.addCapsuleLimb(0.34f, 0.48f, 0f, 0.56f, 0.96f, -0.14f, 0.11f, 0.11f, 0.03f, 0.03f, 7, gold)
        b.addEllipsoid(-0.16f, 0.34f, -0.36f, 0.09f, 0.05f, 0.05f, 3, 6, 0xFFFF4224.toInt())
        b.addEllipsoid(0.16f, 0.34f, -0.36f, 0.09f, 0.05f, 0.05f, 3, 6, 0xFFFF4224.toInt())
        return b.build()
    }

    private fun buildGuardianArm(): Mesh {
        val b = MeshBuilder()
        b.addCapsuleLimb(0f, 0f, 0f, 0f, -0.88f, -0.06f, 0.21f, 0.21f, 0.16f, 0.16f, 8, 0xFF2D3139.toInt())
        b.addEllipsoid(0f, -0.94f, -0.08f, 0.22f, 0.15f, 0.24f, 4, 8, 0xFFFF5E26.toInt())
        return b.build()
    }

    private fun buildGuardianLeg(): Mesh {
        val b = MeshBuilder()
        b.addCapsuleLimb(0f, 0f, 0f, 0f, -0.78f, 0f, 0.24f, 0.25f, 0.18f, 0.20f, 8, 0xFF262A31.toInt())
        return b.build()
    }

    private fun buildGuardianRing(): Mesh {
        val b = MeshBuilder()
        b.addEllipsoid(0f, 0f, 0f, 0.12f, 0.12f, 0.12f, 4, 6, 0xFFFF7A2F.toInt())
        return b.build()
    }
}
