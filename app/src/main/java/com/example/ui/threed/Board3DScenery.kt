package com.example.ui.threed

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.game.RoadOfFortuneBoard
import com.example.model.TileType
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class PropPlacement(
    val x: Float,
    val y: Float,
    val z: Float,
    val yaw: Float,
    val variant: Int
)

object Board3DSceneryCache {
    private val tiles = RoadOfFortuneBoard.tiles

    val trees: List<PropPlacement> by lazy { generateTrees() }
    val foliageAndFlowers: List<PropPlacement> by lazy { generateBushesFlowersBoulders() }
    val streetLamps: List<PropPlacement> by lazy { generateStreetLamps() }
    val roadsideProps: List<PropPlacement> by lazy { generateRoadsideProps() }

    @Volatile
    var isWarmedUp: Boolean = false
        private set

    fun warmUpStep(step: Int) {
        when (step) {
            0 -> tiles.size
            1 -> trees.size
            2 -> foliageAndFlowers.size
            3 -> streetLamps.size
            else -> {
                roadsideProps.size
                isWarmedUp = true
            }
        }
    }

    private fun isClearOfRoad(x: Float, z: Float, minDist: Float): Boolean {
        val minSq = minDist * minDist
        for (i in tiles.indices) {
            val t = tiles[i]
            val dx = t.worldX - x
            val dz = t.worldZ - z
            if (dx * dx + dz * dz < minSq) return false
        }
        return true
    }

    private fun isClearOfLandmarks(x: Float, z: Float): Boolean {
        if (hypot(x + 860f, z - 620f) < 155f) return false  // University
        if (hypot(x + 450f, z - 800f) < 165f) return false  // Highland Elementary School
        if (hypot(x - 660f, z - 75f) < 190f) return false   // Butler County Courthouse
        if (hypot(x - 875f, z - 75f) < 145f) return false   // High St. Cinema & Towers
        if (hypot(x - 465f, z - 115f) < 130f) return false  // Bank & Cafe
        if (hypot(x - 330f, z - 60f) < 120f) return false   // Hospital
        if (hypot(x + 120f, z + 265f) < 135f) return false  // Riverfront Park
        if (hypot(x + 620f, z + 720f) < 150f) return false  // SuperMart
        if (hypot(x - 510f, z + 845f) < 115f) return false  // Burger Arches
        if (hypot(x - 795f, z + 825f) < 115f) return false  // Taco Campana
        if (hypot(x - 130f, z + 1010f) < 105f) return false // 7-Cup Coffee
        if (hypot(x + 310f, z + 980f) < 110f) return false  // Dunk-In Coffee
        if (hypot(x - 420f, z + 975f) < 120f) return false  // BlueWater Car Wash
        if (hypot(x - 980f, z + 1040f) < 175f) return false // Lindenwald Estates Clubhouse
        return true
    }

    private fun generateTrees(): List<PropPlacement> {
        val list = ArrayList<PropPlacement>(260)
        var seed = 1337
        for (k in 0 until 1100) {
            seed = (seed * 1103515245 + 12345) and 0x7fffffff
            val rx = ((seed % 2680) - 1340).toFloat()
            seed = (seed * 1103515245 + 12345) and 0x7fffffff
            val rz = ((seed % 2560) - 1240).toFloat()

            if (RoadOfFortuneBoard.isInRiver(rx, rz) || RoadOfFortuneBoard.isInOceanBay(rx, rz)) continue
            if (!isClearOfRoad(rx, rz, 68f)) continue
            if (!isClearOfLandmarks(rx, rz)) continue
            // Coastline strip (z < -720) gets palm tree variant 3
            val variant = if (rz < -700f && k % 2 == 0) 3 else k % 3
            list += PropPlacement(rx, RoadOfFortuneBoard.terrainHeight(rx, rz), rz, (k % 6) * 0.4f, variant)
            if (list.size >= 240) break
        }
        return list
    }

    private fun generateBushesFlowersBoulders(): List<PropPlacement> {
        val list = ArrayList<PropPlacement>(180)
        var seed = 918273
        for (k in 0 until 950) {
            seed = (seed * 1103515245 + 12345) and 0x7fffffff
            val rx = ((seed % 2640) - 1320).toFloat()
            seed = (seed * 1103515245 + 12345) and 0x7fffffff
            val rz = ((seed % 2500) - 1210).toFloat()

            if (RoadOfFortuneBoard.isInRiver(rx, rz) || RoadOfFortuneBoard.isInOceanBay(rx, rz)) continue
            if (!isClearOfRoad(rx, rz, 48f)) continue
            if (!isClearOfLandmarks(rx, rz)) continue
            val variant = k % 3
            list += PropPlacement(rx, RoadOfFortuneBoard.terrainHeight(rx, rz), rz, (k % 8) * 0.5f, variant)
            if (list.size >= 170) break
        }
        return list
    }

    private fun generateStreetLamps(): List<PropPlacement> {
        val list = ArrayList<PropPlacement>(72)
        for (idx in 4 until tiles.size - 2 step 8) {
            val t = tiles[idx]
            val side = if ((idx / 8) % 2 == 0) 1f else -1f
            val perpX = cos(t.yawRad) * 44f * side
            val perpZ = -sin(t.yawRad) * 44f * side
            val lx = t.worldX + perpX
            val lz = t.worldZ + perpZ
            if (RoadOfFortuneBoard.isInRiver(lx, lz)) continue
            if (isClearOfRoad(lx, lz, 32f)) {
                list += PropPlacement(lx, RoadOfFortuneBoard.terrainHeight(lx, lz), lz, t.yawRad, idx % 2)
            }
        }
        return list
    }

    private fun generateRoadsideProps(): List<PropPlacement> {
        val list = ArrayList<PropPlacement>(48)
        for (idx in 18 until tiles.size - 14 step 18) {
            val t = tiles[idx]
            val side = if ((idx / 18) % 2 == 0) -1f else 1f
            val perpX = cos(t.yawRad) * 66f * side
            val perpZ = -sin(t.yawRad) * 66f * side
            val px = t.worldX + perpX
            val pz = t.worldZ + perpZ
            if (RoadOfFortuneBoard.isInRiver(px, pz) || RoadOfFortuneBoard.isInOceanBay(px, pz)) continue
            if (!isClearOfRoad(px, pz, 46f)) continue
            if (!isClearOfLandmarks(px, pz)) continue
            list += PropPlacement(px, RoadOfFortuneBoard.terrainHeight(px, pz), pz, t.yawRad, (idx / 18) % 4)
        }
        return list
    }
}

fun Scene3DCollector.emitWorld3D(
    activeTileIndex: Int,
    fastMode: Boolean,
    animTimeSec: Float = 0f
) {
    emit3DTerrainGrid(stepCount = if (fastMode) 20 else 26, animTimeSec = animTimeSec)
    emit3DPerimeterMountains()
    emit3DRiverAndBridges(animTimeSec)
    emit3DRoadTiles(activeTileIndex, animTimeSec)
    emit3DLandmarks(animTimeSec)
    emit3DRoadsideProps()
    emit3DStreetLamps()
    emit3DFoliageAndFlowers()
    emit3DTrees(animTimeSec)
    emit3DClouds(animTimeSec)
}

private fun Scene3DCollector.emit3DTerrainGrid(stepCount: Int, animTimeSec: Float) {
    val extent = 1440f
    val cell = (extent * 2f) / stepCount
    val cam = camera

    for (gx in 0 until stepCount) {
        val x0 = -extent + gx * cell
        val x1 = x0 + cell
        val cx = (x0 + x1) * 0.5f
        for (gz in 0 until stepCount) {
            val z0 = -extent + gz * cell
            val z1 = z0 + cell
            val cz = (z0 + z1) * 0.5f

            if (!cam.isVisible(cx, cz, margin = cell * 1.6f)) continue

            val y00 = RoadOfFortuneBoard.terrainHeight(x0, z0)
            val y10 = RoadOfFortuneBoard.terrainHeight(x1, z0)
            val y11 = RoadOfFortuneBoard.terrainHeight(x1, z1)
            val y01 = RoadOfFortuneBoard.terrainHeight(x0, z1)

            val p00 = Vec3(x0, y00, z0)
            val p10 = Vec3(x1, y10, z0)
            val p11 = Vec3(x1, y11, z1)
            val p01 = Vec3(x0, y01, z1)

            val avgY = (y00 + y10 + y11 + y01) * 0.25f
            val isOcean = RoadOfFortuneBoard.isInOceanBay(cx, cz) || avgY < -14f
            // Smooth continuous organic meadow tint without harsh checkerboard edges
            val grassBlend = (0.5f + 0.5f * sin(cx * 0.0032f + cz * 0.0028f)).coerceIn(0f, 1f)
            val baseColor = when {
                isOcean -> {
                    val wave = sin(animTimeSec * 2.2f + gx * 0.65f + gz * 0.45f)
                    if (wave > 0.3f) Color(0xFF38BDF8) else Color(0xFF0284C7)
                }
                avgY < 2f -> Color(0xFFFDE68A)
                else -> Color(
                    red = 0.40f + grassBlend * 0.11f,
                    green = 0.68f + grassBlend * 0.12f,
                    blue = 0.10f + grassBlend * 0.06f
                )
            }

            val nA = (p10 - p00).cross(p11 - p00).let { if (it.y < 0f) it * -1f else it }.normalized()
            val colA = shade(baseColor, nA, ambient = 0.58f)
            emitTri(p00, p10, p11, colA, depthBias = 30f)

            val nB = (p11 - p00).cross(p01 - p00).let { if (it.y < 0f) it * -1f else it }.normalized()
            val colB = shade(baseColor, nB, ambient = 0.58f)
            emitTri(p00, p11, p01, colB, depthBias = 30f)
        }
    }

    // Smooth sculpted tabletop rim walls
    val rimWallColor = shade(Color(0xFF78350F), Vec3(0f, 0.3f, 1f), 0.55f)
    val cliffBottom = -54f
    val corners = listOf(
        Vec3(-extent, 6f, extent),
        Vec3(extent, 6f, extent),
        Vec3(extent, -24f, -extent),
        Vec3(-extent, -24f, -extent)
    )
    for (i in 0 until 4) {
        val a = corners[i]
        val b = corners[(i + 1) % 4]
        emitQuad(
            a, b,
            Vec3(b.x, cliffBottom, b.z),
            Vec3(a.x, cliffBottom, a.z),
            fillArgb = rimWallColor,
            depthBias = 40f
        )
    }
}

private fun Scene3DCollector.emit3DPerimeterMountains() {
    // Smooth faceted snow-capped mountain peaks (no harsh outline strokes)
    val ring = listOf(
        Triple(-1560f, 1180f, 220f),
        Triple(-1620f, 360f, 260f),
        Triple(-1600f, -520f, 240f),
        Triple(-1560f, -1280f, 270f),
        Triple(-820f, -1580f, 250f),
        Triple(140f, -1620f, 290f),
        Triple(1060f, -1580f, 240f),
        Triple(1600f, -720f, 255f),
        Triple(1620f, 220f, 270f),
        Triple(1560f, 1080f, 235f),
        Triple(480f, 1580f, 220f),
        Triple(-560f, 1560f, 215f)
    )
    ring.forEachIndexed { idx, (mx, mz, h) ->
        if (!camera.isVisible(mx, mz, 520f)) return@forEachIndexed
        val baseRadius = 190f + (idx % 3) * 28f
        val rockColor = if (idx % 2 == 0) Color(0xFF4D7C0F) else Color(0xFF64748B)
        emitCylinder3D(
            baseCenter = Vec3(mx, -18f, mz),
            bottomRadius = baseRadius,
            topRadius = baseRadius * 0.42f,
            height = h * 0.62f,
            yawRad = idx * 0.45f,
            sides = 8,
            baseColor = rockColor,
            topColor = rockColor
        )
        emitCylinder3D(
            baseCenter = Vec3(mx, -18f + h * 0.60f, mz),
            bottomRadius = baseRadius * 0.43f,
            topRadius = 0f,
            height = h * 0.42f,
            yawRad = idx * 0.45f,
            sides = 8,
            baseColor = Color(0xFFF8FAFC),
            topColor = Color.White
        )
    }
}

private fun Scene3DCollector.emit3DRiverAndBridges(animTimeSec: Float) {
    val waterSteps = 28
    val xStart = -1400f
    val xEnd = 1400f
    val dx = (xEnd - xStart) / waterSteps

    for (i in 0 until waterSteps) {
        val x0 = xStart + i * dx
        val x1 = x0 + dx
        val midX = (x0 + x1) * 0.5f
        val midZ = RoadOfFortuneBoard.riverCenterZ(midX)
        if (!camera.isVisible(midX, midZ, 260f)) continue

        val z0 = RoadOfFortuneBoard.riverCenterZ(x0)
        val z1 = RoadOfFortuneBoard.riverCenterZ(x1)
        val wavePhase = sin(animTimeSec * 2.6f + i * 0.60f)
        val waterY = -12f + wavePhase * 0.8f
        val shimmer = (0.5f + 0.5f * wavePhase).coerceIn(0f, 1f)
        val waterColor = Color(
            red = 0.04f + shimmer * 0.14f,
            green = 0.62f + shimmer * 0.14f,
            blue = 0.90f + shimmer * 0.08f
        ).toArgb()

        // Smooth edge-free river surface
        emitQuad(
            Vec3(x0, waterY, z0 - 66f),
            Vec3(x1, waterY, z1 - 66f),
            Vec3(x1, waterY, z1 + 66f),
            Vec3(x0, waterY, z0 + 66f),
            fillArgb = waterColor,
            depthBias = 22f
        )

        // Reflective normal-ripple sheen ribbons drifting downstream
        val drift = ((animTimeSec * 48f + i * 34f) % 90f) - 45f
        val rx0 = x0 + drift * 0.25f
        val rx1 = rx0 + 28f
        emitQuad(
            Vec3(rx0, waterY + 0.8f, z0 - 12f + wavePhase * 9f),
            Vec3(rx1, waterY + 0.8f, z0 - 12f + wavePhase * 9f),
            Vec3(rx1, waterY + 0.8f, z0 - 5f + wavePhase * 9f),
            Vec3(rx0, waterY + 0.8f, z0 - 5f + wavePhase * 9f),
            fillArgb = Color(0x88E0F2FE).toArgb(),
            depthBias = 20f
        )
        emitQuad(
            Vec3(rx0 + 18f, waterY + 0.9f, z0 + 20f - wavePhase * 7f),
            Vec3(rx1 + 14f, waterY + 0.9f, z0 + 20f - wavePhase * 7f),
            Vec3(rx1 + 14f, waterY + 0.9f, z0 + 26f - wavePhase * 7f),
            Vec3(rx0 + 18f, waterY + 0.9f, z0 + 26f - wavePhase * 7f),
            fillArgb = Color(0x66FFFFFF).toArgb(),
            depthBias = 20f
        )
    }

    // Bridge #1: Family Valley Stone Arch Bridge (around x = 460)
    val b1x = 460f
    val b1z = RoadOfFortuneBoard.riverCenterZ(b1x)
    if (camera.isVisible(b1x, b1z, 260f)) {
        emitBox3D(Vec3(b1x - 42f, 16f, b1z), 14f, 48f, 175f, 0f, Color(0xFFCBD5E1), Color(0xFFF1F5F9))
        emitBox3D(Vec3(b1x + 42f, 16f, b1z), 14f, 48f, 175f, 0f, Color(0xFFCBD5E1), Color(0xFFF1F5F9))
    }

    // Bridge #2: Coastline Iconic Red Suspension Bridge (around x = -980)
    val b2x = -980f
    val b2z = RoadOfFortuneBoard.riverCenterZ(b2x)
    if (camera.isVisible(b2x, b2z, 300f)) {
        val redTower = Color(0xFFEF4444)
        val redTop = Color(0xFFFCA5A5)
        listOf(-62f, 62f).forEach { zOff ->
            emitBox3D(Vec3(b2x - 36f, 44f, b2z + zOff), 14f, 88f, 14f, 0f, redTower, redTop)
            emitBox3D(Vec3(b2x + 36f, 44f, b2z + zOff), 14f, 88f, 14f, 0f, redTower, redTop)
            emitBox3D(Vec3(b2x, 82f, b2z + zOff), 86f, 10f, 12f, 0f, redTower, redTop)
        }
        emitBox3D(Vec3(b2x - 36f, 76f, b2z), 6f, 6f, 128f, 0f, Color(0xFFDC2626), redTop)
        emitBox3D(Vec3(b2x + 36f, 76f, b2z), 6f, 6f, 128f, 0f, Color(0xFFDC2626), redTop)
    }
}

private fun Scene3DCollector.emit3DRoadTiles(activeTileIndex: Int, animTimeSec: Float) {
    val tiles = RoadOfFortuneBoard.tiles
    val pulse = 0.5f + 0.5f * sin(animTimeSec * 5f)
    for (i in tiles.indices) {
        val tile = tiles[i]
        if (!camera.isVisible(tile.worldX, tile.worldZ, margin = 120f)) continue

        val isStop = tile.type in listOf(
            TileType.STOP_CAREER,
            TileType.STOP_MARRIAGE,
            TileType.STOP_HOUSE,
            TileType.STOP_FAMILY
        )
        val isEndpoint = tile.type == TileType.START || tile.type == TileType.RETIREMENT
        val isActive = i == activeTileIndex
        val isNearActive = abs(i - activeTileIndex) in 1..6

        val topColor = when (tile.type) {
            TileType.START -> Color(0xFF0EA5E9)
            TileType.PAYDAY -> Color(0xFF10B981)
            TileType.LIFE_EVENT -> when (i % 5) {
                0 -> Color(0xFFEC4899)
                1 -> Color(0xFF38BDF8)
                else -> Color(0xFFFACC15)
            }
            TileType.TAXES_DUE -> Color(0xFFF97316)
            TileType.STOCK_INVEST -> Color(0xFF6366F1)
            TileType.NIGHT_SCHOOL -> Color(0xFF06B6D4)
            TileType.STOP_CAREER,
            TileType.STOP_MARRIAGE,
            TileType.STOP_HOUSE,
            TileType.STOP_FAMILY -> Color(0xFFEF4444)
            TileType.RETIREMENT -> Color(0xFF8B5CF6)
        }
        val sideColor = Color(
            topColor.red * 0.72f,
            topColor.green * 0.72f,
            topColor.blue * 0.72f
        )

        if (isStop || isEndpoint) {
            emitShadow3D(tile.worldX + 4f, tile.worldY - 5f, tile.worldZ + 4f, 44f, 44f, 0.24f)
            emitOctagonPrism3D(
                center = Vec3(tile.worldX, tile.worldY + 4f, tile.worldZ),
                radius = if (isEndpoint) 42f else 36f,
                height = 12f,
                topColor = topColor,
                sideColor = sideColor,
                rimColor = if (isActive) Color(0xFFFACC15) else Color.White,
                rimStrokeWidth = if (isActive) 2.8f + pulse else 1.6f,
                depthBias = 4f
            )
            // Sculpted 3D tile emblem (no 2D flat text!)
            emitTileEmblem3D(tile.worldX, tile.worldY + 11f, tile.worldZ, tile.yawRad, tile.type, i, animTimeSec)

            if (isStop) {
                // Sleek 3D Red Octagon Stop Sign Pillar (no text)
                emitCylinder3D(
                    baseCenter = Vec3(tile.worldX, tile.worldY + 10f, tile.worldZ - 30f),
                    bottomRadius = 2.4f,
                    topRadius = 2.0f,
                    height = 30f,
                    sides = 6,
                    baseColor = Color(0xFFE2E8F0),
                    depthBias = 2f
                )
                emitOctagonPrism3D(
                    center = Vec3(tile.worldX, tile.worldY + 42f, tile.worldZ - 30f),
                    radius = 12f,
                    height = 4.5f,
                    topColor = Color(0xFFEF4444),
                    sideColor = Color(0xFFB91C1C),
                    rimColor = Color.White,
                    rimStrokeWidth = 2.0f,
                    depthBias = 2f
                )
            }
        } else {
            val glowBorder = when {
                isActive -> Color(0xFFFACC15)
                isNearActive -> Color(0xFFFEF08A)
                else -> Color.White.copy(alpha = 0.75f)
            }
            emitBox3D(
                center = Vec3(tile.worldX, tile.worldY, tile.worldZ),
                sizeX = 56f,
                sizeY = 6f,
                sizeZ = 46f,
                yawRad = tile.yawRad,
                baseColor = Color(0xFFE2E8F0),
                topColor = if (isActive) Color(0xFFFACC15) else Color.White,
                strokeColor = if (isActive || isNearActive) glowBorder else null,
                strokeWidth = if (isActive) 2.2f + pulse else 1.0f,
                depthBias = 6f
            )
            emitBox3D(
                center = Vec3(tile.worldX, tile.worldY + 4.5f, tile.worldZ),
                sizeX = 46f,
                sizeY = 6f,
                sizeZ = 38f,
                yawRad = tile.yawRad,
                baseColor = sideColor,
                topColor = topColor,
                strokeColor = glowBorder,
                strokeWidth = if (isActive) 2.0f else 0.9f,
                depthBias = 4f
            )
            // Soft bloom halo + 3D emblems on special/active tiles
            if (isActive) {
                emitBloomHalo3D(
                    worldPos = Vec3(tile.worldX, tile.worldY + 10f, tile.worldZ),
                    worldRadius = 36f + pulse * 6f,
                    glowColor = Color(0xFFFACC15),
                    alpha = 0.34f,
                    depthBias = 1.5f
                )
            }
            if (tile.type == TileType.PAYDAY) {
                emitBloomHalo3D(
                    worldPos = Vec3(tile.worldX, tile.worldY + 11f, tile.worldZ),
                    worldRadius = 26f,
                    glowColor = Color(0xFFFDE047),
                    alpha = 0.25f,
                    depthBias = 1.5f
                )
            }
            if (tile.type != TileType.LIFE_EVENT || i % 2 == 0) {
                emitTileEmblem3D(tile.worldX, tile.worldY + 8.5f, tile.worldZ, tile.yawRad, tile.type, i, animTimeSec)
            }
        }
    }
}

/**
 * True sculpted 3D geometric emblems mounted on tiles (100% 3D meshes, zero flat 2D text).
 */
private fun Scene3DCollector.emitTileEmblem3D(
    x: Float,
    y: Float,
    z: Float,
    yawRad: Float,
    type: TileType,
    index: Int,
    animTimeSec: Float
) {
    val bob = sin(animTimeSec * 3.2f + index * 0.5f) * 1.4f
    val spin = animTimeSec * 1.4f + index * 0.3f
    when (type) {
        TileType.PAYDAY -> {
            // Stacked 3D Gold Coins
            emitCylinder3D(Vec3(x, y, z), 7.5f, 7.5f, 3.2f, sides = 8, baseColor = Color(0xFFEAB308), topColor = Color(0xFFFACC15))
            emitCylinder3D(Vec3(x, y + 3.4f, z), 6.5f, 6.5f, 2.8f, sides = 8, baseColor = Color(0xFFFACC15), topColor = Color(0xFFFEF08A))
        }
        TileType.TAXES_DUE -> {
            // 3D Amber Ledger Prism
            emitBox3D(Vec3(x, y + 2.5f, z), 12f, 4.5f, 9f, yawRad, Color(0xFFB45309), Color(0xFFFDE68A))
        }
        TileType.STOCK_INVEST -> {
            // 3D Ascending Chart Bars
            emitBox3D(Vec3(x - 6f, y + 2f, z), 4f, 4f, 4f, yawRad, Color(0xFF38BDF8), Color(0xFFBAE6FD))
            emitBox3D(Vec3(x, y + 3.5f, z), 4f, 7f, 4f, yawRad, Color(0xFF22C55E), Color(0xFF86EFAC))
            emitBox3D(Vec3(x + 6f, y + 5f, z), 4f, 10f, 4f, yawRad, Color(0xFFFACC15), Color(0xFFFEF08A))
        }
        TileType.NIGHT_SCHOOL -> {
            // 3D Graduation Mortarboard
            emitCylinder3D(Vec3(x, y, z), 6f, 6f, 4f, sides = 6, baseColor = Color(0xFF0F172A))
            emitBox3D(Vec3(x, y + 4.5f, z), 13f, 2f, 13f, yawRad + 0.6f, Color(0xFF1E293B), Color(0xFFFACC15))
        }
        TileType.STOP_CAREER -> {
            // 3D Executive Briefcase Sculpture
            emitBox3D(Vec3(x, y + 4f, z), 14f, 9f, 6f, yawRad, Color(0xFF78350F), Color(0xFFD97706))
            emitBox3D(Vec3(x, y + 9.5f, z), 6f, 2.5f, 3f, yawRad, Color(0xFFFACC15), Color(0xFFFEF08A))
        }
        TileType.STOP_MARRIAGE -> {
            // Twin Interlocking 3D Gold Wedding Rings + Pink Gem
            emitCylinder3D(Vec3(x - 4f, y + 2f, z), 5.5f, 5.5f, 3f, sides = 8, baseColor = Color(0xFFFACC15), topColor = Color(0xFFFEF08A))
            emitCylinder3D(Vec3(x + 4f, y + 2f, z), 5.5f, 5.5f, 3f, sides = 8, baseColor = Color(0xFFFACC15), topColor = Color(0xFFFEF08A))
            emitDomeOrSphere3D(Vec3(x, y + 7f + bob, z), 3.2f, 3.2f, 3.2f, spin, Color(0xFFEC4899), rings = 2, sectors = 6)
        }
        TileType.STOP_HOUSE -> {
            // Miniature 3D House Icon
            emitBox3D(Vec3(x, y + 3.5f, z), 12f, 7f, 11f, yawRad, Color(0xFFFEF3C7), Color.White)
            emitPyramidRoof3D(Vec3(x, y + 7f, z), 14f, 6f, 13f, yawRad, Color(0xFFF97316))
        }
        TileType.STOP_FAMILY -> {
            // Trio of Colorful 3D Family Pegs
            emitCylinder3D(Vec3(x - 6f, y, z), 2.8f, 2.5f, 7f, sides = 6, baseColor = Color(0xFF38BDF8))
            emitCylinder3D(Vec3(x, y, z), 2.8f, 2.5f, 8.5f, sides = 6, baseColor = Color(0xFFEC4899))
            emitCylinder3D(Vec3(x + 6f, y, z), 2.5f, 2.2f, 6f, sides = 6, baseColor = Color(0xFFFACC15))
        }
        TileType.START -> {
            // 3D Checkered Archway Pillars
            emitBox3D(Vec3(x - 12f, y + 9f, z), 4f, 18f, 4f, yawRad, Color.White, Color(0xFF0EA5E9))
            emitBox3D(Vec3(x + 12f, y + 9f, z), 4f, 18f, 4f, yawRad, Color.White, Color(0xFF0EA5E9))
            emitBox3D(Vec3(x, y + 18f, z), 28f, 4f, 5f, yawRad, Color(0xFF22C55E), Color(0xFFFACC15))
        }
        TileType.RETIREMENT -> {
            // Grand 3D Golden Trophy & Bloom
            emitCylinder3D(Vec3(x, y, z), 9f, 5f, 6f, sides = 8, baseColor = Color(0xFFEAB308))
            emitDomeOrSphere3D(Vec3(x, y + 12f + bob, z), 7.5f, 7.5f, 7.5f, spin, Color(0xFFFACC15), rings = 2, sectors = 8)
            emitBloomHalo3D(Vec3(x, y + 12f, z), 38f, Color(0xFFFDE047), alpha = 0.42f, depthBias = -2f)
        }
        TileType.LIFE_EVENT -> {
            // Small raised 3D diamond/gem emblem
            val gemCol = if (index % 5 == 0) Color(0xFFFDF2F8) else Color(0xFFFEF9C3)
            emitPyramidRoof3D(Vec3(x, y, z), 8.5f, 5.2f, 8.5f, spin, gemCol)
        }
    }
}

private fun Scene3DCollector.emit3DLandmarks(animTimeSec: Float) {
    emitUniversityCampus(-860f, 620f)
    emitHamiltonCityLandmarks3D(animTimeSec)

    // West Side & Lindenwald Craftsman/Colonial Neighborhood Homes
    emitSuburbanHouseWithFence(640f, 890f, Color(0xFFFEF3C7), Color(0xFFEF4444), scale = 1.0f)
    emitSuburbanHouseWithFence(240f, 640f, Color(0xFFDBEAFE), Color(0xFF2563EB), scale = 0.95f)
    emitSuburbanHouseWithFence(-120f, 760f, Color(0xFFFCE7F3), Color(0xFFEC4899), scale = 0.95f)
    emitSuburbanHouseWithFence(-360f, -35f, Color(0xFFDCFCE7), Color(0xFF10B981), scale = 1.15f)
    emitSuburbanHouseWithFence(-650f, -210f, Color(0xFFFFFBEB), Color(0xFFF97316), scale = 1.15f)
    emitSuburbanHouseWithFence(120f, -240f, Color(0xFFF5F3FF), Color(0xFF8B5CF6), scale = 1.1f)
    emitSuburbanHouseWithFence(840f, 720f, Color(0xFFE0F2FE), Color(0xFF0EA5E9), scale = 0.95f)
    emitSuburbanHouseWithFence(-620f, 780f, Color(0xFFFEF9C3), Color(0xFF16A34A), scale = 0.9f)

    emitBeachBoardwalk(-480f, -1140f)
    emitMansionWithPool(-720f, -900f, Color(0xFFF97316))
    emitMansionWithPool(40f, -905f, Color(0xFF0EA5E9))
    emitMansionWithPool(660f, -860f, Color(0xFFEC4899))

    emitRetirementClubhouse(980f, -1040f, animTimeSec)
}

private fun Scene3DCollector.emitUniversityCampus(x: Float, z: Float) {
    if (!camera.isVisible(x, z, 280f)) return
    val baseY = RoadOfFortuneBoard.terrainHeight(x, z)
    emitShadow3D(x + 12f, baseY + 1f, z + 12f, 115f, 80f, 0.24f)
    emitFacadeBuilding3D(
        baseCenter = Vec3(x, baseY, z),
        width = 150f,
        height = 52f,
        depth = 84f,
        wallColor = Color(0xFFB91C1C),
        trimColor = Color(0xFFF8FAFC),
        windowColor = Color(0xFFBAE6FD),
        cols = 5,
        floors = 2,
        gableRoofColor = Color(0xFF1E293B)
    )
    emitBox3D(Vec3(x, baseY + 62f, z - 8f), 42f, 86f, 42f, 0f, Color(0xFFFEF3C7), Color.White)
    emitCylinder3D(Vec3(x, baseY + 80f, z + 15f), 9f, 9f, 4f, sides = 8, baseColor = Color(0xFFFACC15), topColor = Color.White)
    emitPyramidRoof3D(Vec3(x, baseY + 105f, z - 8f), 48f, 38f, 48f, 0f, Color(0xFF2563EB))
    emitDomeOrSphere3D(Vec3(x, baseY + 145f, z - 8f), 7f, 7f, 7f, 0f, Color(0xFFFACC15), rings = 2, sectors = 6)
}

private fun Scene3DCollector.emitSuburbanHouseWithFence(
    x: Float,
    z: Float,
    wallColor: Color,
    roofColor: Color,
    scale: Float
) {
    if (!camera.isVisible(x, z, 210f)) return
    val baseY = RoadOfFortuneBoard.terrainHeight(x, z)
    val w = 68f * scale
    val h = 38f * scale
    val d = 56f * scale
    emitShadow3D(x + 8f, baseY + 1f, z + 8f, w * 0.72f, d * 0.72f, 0.22f)
    // Paved driveway + roadside mailbox
    emitBox3D(Vec3(x + w * 0.28f, baseY + 1.5f, z + d * 0.72f), 26f * scale, 2f, 34f * scale, 0f, Color(0xFFCBD5E1), Color(0xFFE2E8F0))
    emitCylinder3D(Vec3(x + w * 0.50f, baseY + 1f, z + d * 0.92f), 1.2f, 1.2f, 10f * scale, sides = 6, baseColor = Color(0xFF78350F))
    emitBox3D(Vec3(x + w * 0.50f, baseY + 11f * scale, z + d * 0.92f), 4.5f, 3.5f, 6.5f, 0f, Color(0xFF1E293B), Color(0xFFEF4444))
    // White picket fence + trimmed front hedges
    emitBox3D(Vec3(x - w * 0.56f, baseY + 6f, z), 4f, 10f, d * 1.1f, 0f, Color.White, Color.White)
    emitBox3D(Vec3(x - w * 0.20f, baseY + 6f, z + d * 0.62f), w * 0.5f, 10f, 4f, 0f, Color.White, Color.White)
    emitBox3D(Vec3(x - w * 0.22f, baseY + 4f, z + d * 0.54f), w * 0.36f, 7f, 6f, 0f, Color(0xFF15803D), Color(0xFF22C55E))
    // Front Porch deck + roof overhang
    emitBox3D(Vec3(x - w * 0.14f, baseY + 3f, z + d * 0.54f), w * 0.52f, 5f, 12f * scale, 0f, Color(0xFFE2E8F0), Color.White)
    // Craftsman/Colonial home with procedural lit windows
    emitFacadeBuilding3D(
        baseCenter = Vec3(x, baseY, z),
        width = w,
        height = h,
        depth = d,
        wallColor = wallColor,
        trimColor = Color.White,
        windowColor = Color(0xFF38BDF8),
        cols = 3,
        floors = 2,
        gableRoofColor = roofColor,
        awningColor = roofColor
    )
    emitBox3D(Vec3(x + w * 0.25f, baseY + h + 16f * scale, z - d * 0.15f), 10f * scale, 18f * scale, 10f * scale, 0f, Color(0xFFB45309))
}

private fun Scene3DCollector.emitBeachBoardwalk(x: Float, z: Float) {
    if (!camera.isVisible(x, z, 280f)) return
    val baseY = -10f
    // Wooden support pilings + boardwalk deck
    listOf(-60f, 0f, 60f).forEach { px ->
        emitCylinder3D(Vec3(x + px, baseY - 10f, z - 24f), 4f, 4f, 18f, sides = 6, baseColor = Color(0xFF78350F))
        emitCylinder3D(Vec3(x + px, baseY - 10f, z + 24f), 4f, 4f, 18f, sides = 6, baseColor = Color(0xFF78350F))
    }
    emitBox3D(Vec3(x, baseY + 8f, z), 150f, 6f, 64f, 0f, Color(0xFFB45309), Color(0xFFD97706))
    listOf(-46f to Color(0xFFEF4444), 46f to Color(0xFF0EA5E9)).forEach { (ux, col) ->
        emitCylinder3D(Vec3(x + ux, baseY + 11f, z), 1.6f, 1.6f, 18f, sides = 6, baseColor = Color.White)
        emitCylinder3D(Vec3(x + ux, baseY + 27f, z), 15f, 0f, 11f, sides = 8, baseColor = col, topColor = Color.White)
    }
}

private fun Scene3DCollector.emitMansionWithPool(x: Float, z: Float, roofColor: Color) {
    if (!camera.isVisible(x, z, 280f)) return
    val baseY = RoadOfFortuneBoard.terrainHeight(x, z)
    emitShadow3D(x + 12f, baseY + 1f, z + 12f, 105f, 80f, 0.24f)
    emitBox3D(Vec3(x, baseY + 26f, z - 12f), 116f, 52f, 58f, 0f, Color(0xFFFFFBEB), Color.White)
    emitPyramidRoof3D(Vec3(x, baseY + 52f, z - 12f), 126f, 30f, 66f, 0f, roofColor)
    emitBox3D(Vec3(x, baseY + 3f, z + 40f), 94f, 6f, 38f, 0f, Color(0xFFE2E8F0), Color.White)
    emitBox3D(Vec3(x, baseY + 6.5f, z + 40f), 78f, 2f, 26f, 0f, Color(0xFF0EA5E9), Color(0xFF38BDF8))
}

private fun Scene3DCollector.emitRetirementClubhouse(x: Float, z: Float, animTimeSec: Float) {
    if (!camera.isVisible(x, z, 320f)) return
    val baseY = RoadOfFortuneBoard.terrainHeight(x, z)
    emitShadow3D(x + 14f, baseY + 1f, z + 14f, 125f, 95f, 0.26f)
    emitBox3D(Vec3(x, baseY + 6f, z), 170f, 12f, 130f, 0f, Color(0xFFE2E8F0), Color.White)
    emitBox3D(Vec3(x, baseY + 38f, z - 10f), 130f, 56f, 80f, 0f, Color.White, Color(0xFFF8FAFC))
    emitPyramidRoof3D(Vec3(x, baseY + 66f, z - 10f), 140f, 40f, 90f, 0f, Color(0xFF7C3AED))
    // Floating rotating Golden 3D Globe Finial + Bloom Halo
    val globeCenter = Vec3(x, baseY + 114f + sin(animTimeSec * 2.4f) * 3f, z - 10f)
    emitDomeOrSphere3D(globeCenter, 12f, 12f, 12f, animTimeSec, Color(0xFFFACC15), rings = 3, sectors = 8)
    emitBloomHalo3D(globeCenter, 36f, Color(0xFFFDE047), alpha = 0.36f, depthBias = -2f)
    emitBox3D(Vec3(x, baseY + 13f, z + 45f), 84f, 3f, 26f, 0f, Color(0xFF38BDF8), Color(0xFF38BDF8))
}

private fun Scene3DCollector.emit3DRoadsideProps() {
    val props = Board3DSceneryCache.roadsideProps
    val npcColors = listOf(Color(0xFF38BDF8), Color(0xFFF97316), Color(0xFFA855F7), Color(0xFF10B981))
    val monumentColors = listOf(Color(0xFF2563EB), Color(0xFF10B981), Color(0xFFEC4899), Color(0xFFF59E0B))
    for (i in props.indices) {
        val p = props[i]
        if (!camera.isVisible(p.x, p.z, 160f)) continue
        when (p.variant) {
            0 -> {
                emitShadow3D(p.x + 3f, p.y + 0.5f, p.z + 3f, 14f, 10f, 0.18f)
                emitBox3D(Vec3(p.x, p.y + 5f, p.z), 22f, 5f, 9f, p.yaw, Color(0xFFB45309), Color(0xFFD97706))
                emitBox3D(Vec3(p.x, p.y + 10f, p.z - 3f), 22f, 7f, 3f, p.yaw, Color(0xFF92400E))
            }
            1 -> {
                // Sculpted 3D Roadside Trophy/Obelisk Art Monument (no flat text!)
                val col = monumentColors[i % monumentColors.size]
                emitCylinder3D(Vec3(p.x, p.y, p.z), 8f, 6f, 6f, sides = 6, baseColor = Color(0xFFE2E8F0))
                emitCylinder3D(Vec3(p.x, p.y + 6f, p.z), 2.5f, 2.5f, 18f, sides = 6, baseColor = Color(0xFF475569))
                emitDomeOrSphere3D(Vec3(p.x, p.y + 28f, p.z), 8.5f, 8.5f, 8.5f, p.yaw, col, rings = 2, sectors = 8)
            }
            2 -> {
                // Parked NPC Sedan beside road with rounded cabin
                val col = npcColors[i % npcColors.size]
                emitShadow3D(p.x + 4f, p.y + 0.5f, p.z + 4f, 16f, 20f, 0.22f)
                emitBox3D(Vec3(p.x, p.y + 6f, p.z), 19f, 9f, 32f, p.yaw, col, col)
                emitBox3D(Vec3(p.x, p.y + 13f, p.z - 2f), 15f, 7f, 16f, p.yaw, Color(0xFFE0F2FE), Color.White)
            }
            else -> {
                emitSuburbanHouseWithFence(p.x, p.z, Color(0xFFFFFBEB), Color(0xFF0EA5E9), scale = 0.62f)
            }
        }
    }
}

private fun Scene3DCollector.emit3DStreetLamps() {
    val lamps = Board3DSceneryCache.streetLamps
    for (i in lamps.indices) {
        val l = lamps[i]
        if (!camera.isVisible(l.x, l.z, 120f)) continue
        emitCylinder3D(Vec3(l.x, l.y, l.z), 2.2f, 1.6f, 36f, sides = 6, baseColor = Color(0xFF334155))
        val bulbPos = Vec3(l.x, l.y + 39f, l.z)
        emitDomeOrSphere3D(bulbPos, 5.2f, 5.2f, 5.2f, 0f, Color(0xFFFEF9C3), rings = 2, sectors = 6, ambient = 0.85f)
        emitBloomHalo3D(bulbPos, 18f, Color(0xFFFDE047), alpha = 0.34f, depthBias = -2f)
    }
}

private fun Scene3DCollector.emit3DFoliageAndFlowers() {
    val items = Board3DSceneryCache.foliageAndFlowers
    val flowerColors = listOf(Color(0xFFEC4899), Color(0xFFFACC15), Color(0xFFFB923C), Color(0xFFA855F7))
    for (i in items.indices) {
        val f = items[i]
        if (!camera.isVisible(f.x, f.z, 110f)) continue
        when (f.variant) {
            0 -> {
                // Smooth Flower Bed with 3D Rounded Blooms
                emitCylinder3D(Vec3(f.x, f.y, f.z), 10f, 9f, 3.5f, f.yaw, sides = 6, baseColor = Color(0xFF15803D), topColor = Color(0xFF22C55E))
                val bloom = flowerColors[i % flowerColors.size]
                emitDomeOrSphere3D(Vec3(f.x - 4f, f.y + 5f, f.z), 3.4f, 2.6f, 3.4f, 0f, bloom, rings = 2, sectors = 6)
                emitDomeOrSphere3D(Vec3(f.x + 4f, f.y + 5f, f.z + 2f), 3.2f, 2.6f, 3.2f, 0f, Color(0xFFFEF08A), rings = 2, sectors = 6)
            }
            1 -> {
                // Smooth Rounded 3D Shrub Cluster (zero boxy edges!)
                emitShadow3D(f.x + 3f, f.y + 0.5f, f.z + 3f, 12f, 12f, 0.16f)
                emitDomeOrSphere3D(Vec3(f.x, f.y + 6f, f.z), 10f, 8.5f, 10f, f.yaw, Color(0xFF22C55E), rings = 2, sectors = 6)
            }
            else -> {
                // Smooth Faceted River/Hill Boulder
                emitShadow3D(f.x + 3f, f.y + 0.5f, f.z + 3f, 13f, 11f, 0.18f)
                emitDomeOrSphere3D(Vec3(f.x, f.y + 5f, f.z), 10f, 7.5f, 8.5f, f.yaw, Color(0xFF94A3B8), rings = 2, sectors = 6)
            }
        }
    }
}

private fun Scene3DCollector.emitDTreesUnusedMarker() = Unit

private fun Scene3DCollector.emit3DTrees(animTimeSec: Float) {
    val trees = Board3DSceneryCache.trees
    for (i in trees.indices) {
        val t = trees[i]
        if (!camera.isVisible(t.x, t.z, 120f)) continue
        val s = 0.82f + ((i % 3) * 0.20f)
        val sway = sin(animTimeSec * 1.45f + t.x * 0.01f + t.z * 0.01f) * 1.8f
        emitShadow3D(t.x + 5f, t.y + 0.5f, t.z + 5f, 18f * s, 18f * s, 0.18f)
        emitCylinder3D(Vec3(t.x, t.y, t.z), 4.0f * s, 3.0f * s, 16f * s, sides = 6, baseColor = Color(0xFF78350F))
        when (t.variant) {
            0 -> {
                emitCylinder3D(Vec3(t.x + sway * 0.25f, t.y + 13f * s, t.z), 16f * s, 2.5f * s, 26f * s, 0.4f + sway * 0.02f, 8, Color(0xFF15803D))
                emitCylinder3D(Vec3(t.x + sway * 0.5f, t.y + 28f * s, t.z), 11.5f * s, 0f, 24f * s, 0.8f + sway * 0.03f, 8, Color(0xFF22C55E))
            }
            1 -> {
                emitCylinder3D(Vec3(t.x + sway * 0.25f, t.y + 13f * s, t.z), 15f * s, 2.5f * s, 25f * s, 0.2f + sway * 0.02f, 8, Color(0xFF047857))
                emitCylinder3D(Vec3(t.x + sway * 0.5f, t.y + 27f * s, t.z), 10.5f * s, 0f, 22f * s, 0.6f + sway * 0.03f, 8, Color(0xFF10B981))
            }
            2 -> {
                emitDomeOrSphere3D(Vec3(t.x + sway * 0.4f, t.y + 26f * s, t.z), 16f * s, 14f * s, 16f * s, t.yaw + sway * 0.02f, Color(0xFF4ADE80), rings = 3, sectors = 8)
            }
            else -> {
                emitCylinder3D(Vec3(t.x + 2f, t.y, t.z), 3.4f * s, 2.6f * s, 38f * s, 0.1f, 6, Color(0xFF92400E))
                emitDomeOrSphere3D(Vec3(t.x + 2f + sway * 0.5f, t.y + 40f * s, t.z), 18f * s, 5f * s, 7f * s, t.yaw + sway * 0.03f, Color(0xFF22C55E), rings = 2, sectors = 6)
                emitDomeOrSphere3D(Vec3(t.x + 2f + sway * 0.5f, t.y + 40f * s, t.z), 7f * s, 5f * s, 18f * s, t.yaw + sway * 0.03f, Color(0xFF4ADE80), rings = 2, sectors = 6)
            }
        }
    }
}

private fun Scene3DCollector.emit3DClouds(animTimeSec: Float) {
    val cloudSeeds = listOf(
        Triple(-760f, 275f, 380f),
        Triple(120f, 295f, -140f),
        Triple(680f, 280f, 420f),
        Triple(-260f, 305f, -720f),
        Triple(480f, 290f, -680f)
    )
    cloudSeeds.forEachIndexed { idx, (cx0, cy, cz) ->
        val cx = ((cx0 + animTimeSec * (14f + idx * 3f) + 1400f) % 2800f) - 1400f
        if (!camera.isVisible(cx, cz, 380f)) return@forEachIndexed
        emitDomeOrSphere3D(Vec3(cx, cy, cz), 54f, 20f, 36f, 0f, Color(0xFFF8FAFC), rings = 2, sectors = 6, ambient = 0.85f, depthBias = -12f)
        emitDomeOrSphere3D(Vec3(cx - 34f, cy - 4f, cz + 10f), 36f, 16f, 26f, 0f, Color.White, rings = 2, sectors = 6, ambient = 0.88f, depthBias = -12f)
        emitDomeOrSphere3D(Vec3(cx + 36f, cy - 3f, cz - 8f), 38f, 16f, 28f, 0f, Color.White, rings = 2, sectors = 6, ambient = 0.88f, depthBias = -12f)
    }
}
