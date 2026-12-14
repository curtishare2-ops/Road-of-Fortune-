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
        if (hypot(x + 860f, z - 620f) < 155f) return false // University
        if (hypot(x - 680f, z - 90f) < 175f) return false  // Downtown
        if (hypot(x - 980f, z + 1040f) < 175f) return false // Retirement
        if (hypot(x - 520f, z - 720f) < 130f) return false // Plaza
        if (hypot(x - 420f, z - 120f) < 120f) return false // Hospital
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
            // 0 = flower bed, 1 = low-poly bush cluster, 2 = river/hill boulder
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
            // 0 = Park Bench, 1 = Roadside Billboard, 2 = Parked NPC Car, 3 = Picket-Fence Cottage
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
    emit3DTerrainGrid(stepCount = if (fastMode) 20 else 24, animTimeSec = animTimeSec)
    emit3DPerimeterMountains()
    emit3DRiverAndBridges(animTimeSec)
    emit3DRoadTiles(activeTileIndex, animTimeSec)
    emit3DLandmarks()
    emit3DRoadsideProps()
    emit3DStreetLamps()
    emit3DFoliageAndFlowers()
    emit3DTrees()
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
            val baseColor = when {
                isOcean -> {
                    val wave = sin(animTimeSec * 2.2f + gx * 0.7f + gz * 0.5f)
                    if (wave > 0.35f) Color(0xFF38BDF8) else Color(0xFF0EA5E9)
                }
                avgY < 2f -> Color(0xFFFDE68A)
                (gx + gz) % 2 == 0 -> Color(0xFF65A30D)
                else -> Color(0xFF84CC16)
            }

            val nA = (p10 - p00).cross(p11 - p00).let { if (it.y < 0f) it * -1f else it }.normalized()
            val colA = shade(baseColor, nA, ambient = 0.58f)
            emitTri(p00, p10, p11, colA, depthBias = 30f)

            val nB = (p11 - p00).cross(p01 - p00).let { if (it.y < 0f) it * -1f else it }.normalized()
            val colB = shade(baseColor, nB, ambient = 0.58f)
            emitTri(p00, p11, p01, colB, depthBias = 30f)
        }
    }

    // Solid sculpted 3D board rim walls
    val rimWallColor = Color(0xFF78350F).toArgb()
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
    // Low-poly snow-capped mountain peaks framing the distant perimeter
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
        val baseSpan = 340f + (idx % 3) * 45f
        val rockColor = if (idx % 2 == 0) Color(0xFF4D7C0F) else Color(0xFF64748B)
        emitPyramidRoof3D(Vec3(mx, -18f, mz), baseSpan, h, baseSpan, idx * 0.45f, rockColor, null)
        // Snow cap peak
        emitPyramidRoof3D(
            Vec3(mx, -18f + h * 0.60f, mz),
            baseSpan * 0.40f,
            h * 0.40f,
            baseSpan * 0.40f,
            idx * 0.45f,
            Color(0xFFF8FAFC),
            Color.White.copy(alpha = 0.4f)
        )
    }
}

private fun Scene3DCollector.emit3DRiverAndBridges(animTimeSec: Float) {
    val waterSteps = 26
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
        val wavePhase = sin(animTimeSec * 2.8f + i * 0.65f)
        val waterY = -12f + wavePhase * 0.7f
        val waterColor = if (wavePhase > 0.25f) Color(0xFF38BDF8).toArgb() else Color(0xFF0EA5E9).toArgb()
        val foamColor = Color(0xFFE0F2FE).toArgb()

        emitQuad(
            Vec3(x0, waterY, z0 - 62f),
            Vec3(x1, waterY, z1 - 62f),
            Vec3(x1, waterY, z1 + 62f),
            Vec3(x0, waterY, z0 + 62f),
            fillArgb = waterColor,
            strokeArgb = foamColor,
            strokeWidth = 1.5f,
            depthBias = 22f
        )

        // Animated sparkling current crest ribbon drifting downstream
        val drift = ((animTimeSec * 45f + i * 34f) % 90f) - 45f
        val rx0 = x0 + drift * 0.25f
        val rx1 = rx0 + 26f
        emitQuad(
            Vec3(rx0, waterY + 0.8f, z0 - 10f + wavePhase * 8f),
            Vec3(rx1, waterY + 0.8f, z0 - 10f + wavePhase * 8f),
            Vec3(rx1, waterY + 0.8f, z0 - 3f + wavePhase * 8f),
            Vec3(rx0, waterY + 0.8f, z0 - 3f + wavePhase * 8f),
            fillArgb = Color(0xCCE0F2FE).toArgb(),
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

        val labelText: String? = when (tile.type) {
            TileType.START -> "START"
            TileType.PAYDAY -> "PAY$"
            TileType.TAXES_DUE -> "TAX"
            TileType.STOCK_INVEST -> "STK"
            TileType.NIGHT_SCHOOL -> "PRO"
            TileType.STOP_CAREER -> "JOB"
            TileType.STOP_MARRIAGE -> "LOVE"
            TileType.STOP_HOUSE -> "HOME"
            TileType.STOP_FAMILY -> "KIDS"
            TileType.RETIREMENT -> "END"
            TileType.LIFE_EVENT -> if (i % 5 == 0) "♥" else "★"
        }
        val labelArgb = if (topColor == Color(0xFFFACC15)) {
            android.graphics.Color.rgb(113, 63, 18)
        } else {
            android.graphics.Color.WHITE
        }

        if (isStop || isEndpoint) {
            emitShadow3D(tile.worldX + 4f, tile.worldY - 5f, tile.worldZ + 4f, 44f, 44f, 0.26f)
            emitOctagonPrism3D(
                center = Vec3(tile.worldX, tile.worldY + 4f, tile.worldZ),
                radius = if (isEndpoint) 42f else 36f,
                height = 12f,
                topColor = topColor,
                sideColor = sideColor,
                rimColor = if (isActive) Color(0xFFFACC15) else Color.White,
                rimStrokeWidth = if (isActive) 2.8f + pulse else 1.8f,
                topLabel = labelText
            )
            if (isStop) {
                emitBox3D(
                    center = Vec3(tile.worldX, tile.worldY + 28f, tile.worldZ - 30f),
                    sizeX = 4f, sizeY = 30f, sizeZ = 4f,
                    yawRad = 0f,
                    baseColor = Color(0xFFE2E8F0)
                )
                emitBox3D(
                    center = Vec3(tile.worldX, tile.worldY + 44f, tile.worldZ - 30f),
                    sizeX = 28f, sizeY = 16f, sizeZ = 6f,
                    yawRad = 0f,
                    baseColor = Color(0xFFDC2626),
                    topColor = Color.White,
                    topLabel = "STOP",
                    topLabelSize = 9f
                )
            }
        } else {
            val glowBorder = when {
                isActive -> Color(0xFFFACC15)
                isNearActive -> Color(0xFFFEF08A)
                else -> Color.White.copy(alpha = 0.85f)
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
                strokeWidth = if (isActive) 2.4f + pulse else 1.2f,
                depthBias = 4f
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
                strokeWidth = if (isActive) 2.2f else 1.1f,
                topLabel = labelText,
                topLabelArgb = labelArgb,
                topLabelSize = 11f
            )
        }
    }
}

private fun Scene3DCollector.emit3DLandmarks() {
    // 1. University Campus (College District quad)
    emitUniversityCampus(-860f, 620f)

    // 2. Shopping Plaza & Gas Station (Starter Suburbs)
    emitShoppingPlaza(520f, 720f)
    emitGasStation(260f, 890f)

    // 3. Downtown Office Towers & Hospital
    emitOfficeTowers(660f, 95f)
    emitHospital(420f, 120f)

    // 4. Clustered Suburban Neighborhoods with Driveways & Picket Fences
    emitSuburbanHouseWithFence(640f, 890f, Color(0xFFFEF3C7), Color(0xFFEF4444), scale = 1.0f)
    emitSuburbanHouseWithFence(240f, 640f, Color(0xFFDBEAFE), Color(0xFF2563EB), scale = 0.95f)
    emitSuburbanHouseWithFence(-120f, 760f, Color(0xFFFCE7F3), Color(0xFFEC4899), scale = 0.95f)
    emitSuburbanHouseWithFence(-360f, -35f, Color(0xFFDCFCE7), Color(0xFF10B981), scale = 1.15f)
    emitSuburbanHouseWithFence(-650f, -210f, Color(0xFFFFFBEB), Color(0xFFF97316), scale = 1.15f)
    emitSuburbanHouseWithFence(120f, -240f, Color(0xFFF5F3FF), Color(0xFF8B5CF6), scale = 1.1f)
    emitSuburbanHouseWithFence(840f, 720f, Color(0xFFE0F2FE), Color(0xFF0EA5E9), scale = 0.95f)
    emitSuburbanHouseWithFence(-620f, 780f, Color(0xFFFEF9C3), Color(0xFF16A34A), scale = 0.9f)

    // 5. Beach Boardwalk Pier & Coastline Luxury Mansions w/ Pools
    emitBeachBoardwalk(-480f, -1140f)
    emitMansionWithPool(-720f, -900f, Color(0xFFF97316))
    emitMansionWithPool(40f, -905f, Color(0xFF0EA5E9))
    emitMansionWithPool(660f, -860f, Color(0xFFEC4899))

    // 6. Golden Retirement Estates Grand Clubhouse
    emitRetirementClubhouse(980f, -1040f)
}

private fun Scene3DCollector.emitUniversityCampus(x: Float, z: Float) {
    if (!camera.isVisible(x, z, 280f)) return
    val baseY = RoadOfFortuneBoard.terrainHeight(x, z)
    emitShadow3D(x + 12f, baseY + 1f, z + 12f, 115f, 80f, 0.25f)
    emitBox3D(Vec3(x, baseY + 26f, z), 150f, 52f, 84f, 0f, Color(0xFFB91C1C), Color(0xFFDC2626), Color.White.copy(alpha = 0.5f))
    emitPyramidRoof3D(Vec3(x, baseY + 52f, z), 160f, 28f, 92f, 0f, Color(0xFF1E293B))
    emitBox3D(Vec3(x, baseY + 62f, z - 8f), 42f, 86f, 42f, 0f, Color(0xFFFEF3C7), Color.White)
    emitBox3D(Vec3(x, baseY + 86f, z + 14f), 18f, 18f, 4f, 0f, Color.White, Color.White, topLabel = "U")
    emitPyramidRoof3D(Vec3(x, baseY + 105f, z - 8f), 48f, 38f, 48f, 0f, Color(0xFF2563EB))
}

private fun Scene3DCollector.emitShoppingPlaza(x: Float, z: Float) {
    if (!camera.isVisible(x, z, 260f)) return
    val baseY = RoadOfFortuneBoard.terrainHeight(x, z)
    emitShadow3D(x + 8f, baseY + 1f, z + 8f, 100f, 70f, 0.24f)
    emitBox3D(Vec3(x, baseY + 22f, z), 140f, 44f, 70f, 0f, Color(0xFFF8FAFC), Color(0xFFE2E8F0))
    val awnings = listOf(Color(0xFFEF4444), Color(0xFFFACC15), Color(0xFF0EA5E9), Color(0xFFEC4899))
    awnings.forEachIndexed { idx, col ->
        val ax = x - 48f + idx * 32f
        emitBox3D(Vec3(ax, baseY + 18f, z + 38f), 28f, 8f, 14f, 0f, col, col)
    }
    emitBox3D(Vec3(x, baseY + 46f, z + 26f), 72f, 16f, 8f, 0f, Color(0xFF2563EB), Color(0xFF3B82F6), topLabel = "PLAZA")
}

private fun Scene3DCollector.emitGasStation(x: Float, z: Float) {
    if (!camera.isVisible(x, z, 240f)) return
    val baseY = RoadOfFortuneBoard.terrainHeight(x, z)
    emitShadow3D(x + 8f, baseY + 1f, z + 8f, 85f, 60f, 0.22f)
    // Concrete pad
    emitBox3D(Vec3(x, baseY + 2f, z), 110f, 4f, 78f, 0f, Color(0xFFCBD5E1), Color(0xFFE2E8F0))
    // Shop booth
    emitBox3D(Vec3(x - 28f, baseY + 18f, z - 16f), 44f, 32f, 34f, 0f, Color(0xFFF8FAFC), Color.White)
    // Red & yellow canopy
    emitBox3D(Vec3(x + 18f, baseY + 34f, z + 8f), 64f, 7f, 44f, 0f, Color(0xFFEF4444), Color(0xFFFACC15), topLabel = "GAS")
    // Fuel pumps & canopy pillars
    emitBox3D(Vec3(x - 4f, baseY + 18f, z + 8f), 6f, 30f, 6f, 0f, Color(0xFFE2E8F0))
    emitBox3D(Vec3(x + 38f, baseY + 18f, z + 8f), 6f, 30f, 6f, 0f, Color(0xFFE2E8F0))
    emitBox3D(Vec3(x + 18f, baseY + 10f, z + 8f), 16f, 16f, 8f, 0f, Color(0xFF2563EB), Color(0xFF38BDF8))
}

private fun Scene3DCollector.emitOfficeTowers(x: Float, z: Float) {
    if (!camera.isVisible(x, z, 320f)) return
    val baseY = RoadOfFortuneBoard.terrainHeight(x, z)
    val towers = listOf(
        Triple(Vec3(x - 56f, baseY, z + 22f), Vec3(48f, 118f, 48f), Color(0xFF0284C7)),
        Triple(Vec3(x, baseY, z - 12f), Vec3(56f, 162f, 56f), Color(0xFF2563EB)),
        Triple(Vec3(x + 58f, baseY, z + 18f), Vec3(44f, 104f, 44f), Color(0xFF0D9488))
    )
    towers.forEach { (pos, sz, col) ->
        emitShadow3D(pos.x + 12f, baseY + 1f, pos.z + 12f, sz.x * 0.75f, sz.z * 0.75f, 0.25f)
        emitBox3D(Vec3(pos.x, baseY + sz.y * 0.5f, pos.z), sz.x, sz.y, sz.z, 0f, col, Color(0xFF7DD3FC), Color.White.copy(alpha = 0.45f))
        emitBox3D(Vec3(pos.x, baseY + sz.y + 8f, pos.z), sz.x * 0.65f, 16f, sz.z * 0.65f, 0f, Color(0xFFE0F2FE), Color.White)
    }
}

private fun Scene3DCollector.emitHospital(x: Float, z: Float) {
    if (!camera.isVisible(x, z, 260f)) return
    val baseY = RoadOfFortuneBoard.terrainHeight(x, z)
    emitShadow3D(x + 10f, baseY + 1f, z + 10f, 85f, 65f, 0.24f)
    emitBox3D(Vec3(x, baseY + 34f, z), 116f, 68f, 70f, 0f, Color(0xFFE2E8F0), Color.White, Color(0xFF94A3B8))
    emitBox3D(Vec3(x, baseY + 70f, z), 38f, 4f, 12f, 0f, Color(0xFFEF4444), Color(0xFFEF4444))
    emitBox3D(Vec3(x, baseY + 70f, z), 12f, 4f, 38f, 0f, Color(0xFFEF4444), Color(0xFFEF4444))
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
    emitShadow3D(x + 8f, baseY + 1f, z + 8f, w * 0.72f, d * 0.72f, 0.24f)
    // Driveway slab
    emitBox3D(Vec3(x + w * 0.28f, baseY + 1.5f, z + d * 0.72f), 26f * scale, 2f, 34f * scale, 0f, Color(0xFFCBD5E1), Color(0xFFE2E8F0))
    // White picket fence rails flanking the yard
    emitBox3D(Vec3(x - w * 0.56f, baseY + 6f, z), 4f, 10f, d * 1.1f, 0f, Color.White, Color.White)
    emitBox3D(Vec3(x - w * 0.20f, baseY + 6f, z + d * 0.62f), w * 0.5f, 10f, 4f, 0f, Color.White, Color.White)
    // House body + pitched pyramid roof + chimney
    emitBox3D(Vec3(x, baseY + h * 0.5f, z), w, h, d, 0f, wallColor, wallColor, Color(0x400F172A))
    emitPyramidRoof3D(Vec3(x, baseY + h, z), w * 1.12f, 28f * scale, d * 1.12f, 0f, roofColor)
    emitBox3D(Vec3(x + w * 0.25f, baseY + h + 16f * scale, z - d * 0.15f), 10f * scale, 18f * scale, 10f * scale, 0f, Color(0xFFB45309))
}

private fun Scene3DCollector.emitBeachBoardwalk(x: Float, z: Float) {
    if (!camera.isVisible(x, z, 280f)) return
    val baseY = -10f
    // Wooden boardwalk deck jutting into the turquoise ocean bay
    emitBox3D(Vec3(x, baseY + 8f, z), 150f, 6f, 64f, 0f, Color(0xFFB45309), Color(0xFFD97706), topLabel = "PIER")
    // Bright striped beach umbrellas
    listOf(-46f to Color(0xFFEF4444), 46f to Color(0xFF0EA5E9)).forEach { (ux, col) ->
        emitBox3D(Vec3(x + ux, baseY + 20f, z), 3f, 20f, 3f, 0f, Color.White)
        emitPyramidRoof3D(Vec3(x + ux, baseY + 28f, z), 28f, 12f, 28f, 0.3f, col)
    }
}

private fun Scene3DCollector.emitMansionWithPool(x: Float, z: Float, roofColor: Color) {
    if (!camera.isVisible(x, z, 280f)) return
    val baseY = RoadOfFortuneBoard.terrainHeight(x, z)
    emitShadow3D(x + 12f, baseY + 1f, z + 12f, 105f, 80f, 0.25f)
    emitBox3D(Vec3(x, baseY + 26f, z - 12f), 116f, 52f, 58f, 0f, Color(0xFFFFFBEB), Color.White)
    emitPyramidRoof3D(Vec3(x, baseY + 52f, z - 12f), 126f, 30f, 66f, 0f, roofColor)
    emitBox3D(Vec3(x, baseY + 3f, z + 40f), 94f, 6f, 38f, 0f, Color(0xFFE2E8F0), Color.White)
    emitBox3D(Vec3(x, baseY + 6.5f, z + 40f), 78f, 2f, 26f, 0f, Color(0xFF0EA5E9), Color(0xFF38BDF8))
}

private fun Scene3DCollector.emitRetirementClubhouse(x: Float, z: Float) {
    if (!camera.isVisible(x, z, 320f)) return
    val baseY = RoadOfFortuneBoard.terrainHeight(x, z)
    emitShadow3D(x + 14f, baseY + 1f, z + 14f, 125f, 95f, 0.28f)
    emitBox3D(Vec3(x, baseY + 6f, z), 170f, 12f, 130f, 0f, Color(0xFFE2E8F0), Color.White)
    emitBox3D(Vec3(x, baseY + 38f, z - 10f), 130f, 56f, 80f, 0f, Color.White, Color(0xFFF8FAFC))
    emitPyramidRoof3D(Vec3(x, baseY + 66f, z - 10f), 140f, 40f, 90f, 0f, Color(0xFF7C3AED))
    emitBox3D(Vec3(x, baseY + 108f, z - 10f), 18f, 18f, 18f, 0f, Color(0xFFFACC15), Color(0xFFFEF08A), topLabel = "★")
    emitBox3D(Vec3(x, baseY + 13f, z + 45f), 84f, 3f, 26f, 0f, Color(0xFF38BDF8), Color(0xFF38BDF8))
}

private fun Scene3DCollector.emit3DRoadsideProps() {
    val props = Board3DSceneryCache.roadsideProps
    val npcColors = listOf(Color(0xFF38BDF8), Color(0xFFF97316), Color(0xFFA855F7), Color(0xFF10B981))
    val billboardTitles = listOf("LIFE", "PAY$", "FORTUNE", "HOME")
    for (i in props.indices) {
        val p = props[i]
        if (!camera.isVisible(p.x, p.z, 160f)) continue
        when (p.variant) {
            0 -> {
                // Park Bench
                emitShadow3D(p.x + 3f, p.y + 0.5f, p.z + 3f, 14f, 10f, 0.18f)
                emitBox3D(Vec3(p.x, p.y + 5f, p.z), 22f, 5f, 9f, p.yaw, Color(0xFFB45309), Color(0xFFD97706))
                emitBox3D(Vec3(p.x, p.y + 10f, p.z - 3f), 22f, 7f, 3f, p.yaw, Color(0xFF92400E))
            }
            1 -> {
                // Roadside Billboard
                emitBox3D(Vec3(p.x, p.y + 14f, p.z), 4f, 28f, 4f, p.yaw, Color(0xFF475569))
                emitBox3D(
                    Vec3(p.x, p.y + 30f, p.z),
                    36f, 18f, 5f, p.yaw,
                    Color(0xFF2563EB), Color.White,
                    topLabel = billboardTitles[i % billboardTitles.size],
                    topLabelSize = 9f
                )
            }
            2 -> {
                // Parked NPC Sedan beside road
                val col = npcColors[i % npcColors.size]
                emitShadow3D(p.x + 4f, p.y + 0.5f, p.z + 4f, 16f, 20f, 0.22f)
                emitBox3D(Vec3(p.x, p.y + 6f, p.z), 19f, 9f, 32f, p.yaw, col, col)
                emitBox3D(Vec3(p.x, p.y + 13f, p.z - 2f), 15f, 7f, 16f, p.yaw, Color(0xFFE0F2FE), Color.White)
            }
            else -> {
                // Cozy Roadside Cottage w/ Picket Fence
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
        emitBox3D(Vec3(l.x, l.y + 18f, l.z), 4f, 36f, 4f, 0f, Color(0xFF334155))
        // Warm glow halo on ground beneath streetlamp
        emitQuad(
            Vec3(l.x - 14f, l.y + 0.8f, l.z + 14f),
            Vec3(l.x + 14f, l.y + 0.8f, l.z + 14f),
            Vec3(l.x + 14f, l.y + 0.8f, l.z - 14f),
            Vec3(l.x - 14f, l.y + 0.8f, l.z - 14f),
            fillArgb = Color(0x36FDE047).toArgb(),
            depthBias = 4f
        )
        emitBox3D(Vec3(l.x, l.y + 38f, l.z), 10f, 9f, 10f, 0f, Color(0xFFFDE047), Color(0xFFFEF9C3))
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
                // Colorful Flower Bed
                emitBox3D(Vec3(f.x, f.y + 2.5f, f.z), 18f, 4f, 12f, f.yaw, Color(0xFF15803D), Color(0xFF22C55E))
                val bloom = flowerColors[i % flowerColors.size]
                emitBox3D(Vec3(f.x - 4f, f.y + 5.5f, f.z), 5f, 3f, 5f, 0f, bloom, bloom)
                emitBox3D(Vec3(f.x + 4f, f.y + 5.5f, f.z + 2f), 5f, 3f, 5f, 0f, Color.White, Color(0xFFFEF08A))
            }
            1 -> {
                // Low-poly Bush Cluster
                emitShadow3D(f.x + 3f, f.y + 0.5f, f.z + 3f, 12f, 12f, 0.16f)
                emitBox3D(Vec3(f.x, f.y + 6f, f.z), 18f, 12f, 18f, f.yaw, Color(0xFF16A34A), Color(0xFF4ADE80))
            }
            else -> {
                // Low-poly Granite Boulder
                emitShadow3D(f.x + 3f, f.y + 0.5f, f.z + 3f, 13f, 11f, 0.18f)
                emitBox3D(Vec3(f.x, f.y + 6f, f.z), 17f, 12f, 15f, f.yaw, Color(0xFF64748B), Color(0xFF94A3B8))
            }
        }
    }
}

private fun Scene3DCollector.emit3DTrees() {
    val trees = Board3DSceneryCache.trees
    for (i in trees.indices) {
        val t = trees[i]
        if (!camera.isVisible(t.x, t.z, 120f)) continue
        val s = 0.82f + ((i % 3) * 0.20f)
        emitShadow3D(t.x + 5f, t.y + 0.5f, t.z + 5f, 18f * s, 18f * s, 0.20f)
        emitBox3D(Vec3(t.x, t.y + 8f * s, t.z), 7f * s, 16f * s, 7f * s, 0f, Color(0xFF78350F))
        when (t.variant) {
            0 -> {
                // Deep emerald 2-tier pine
                emitPyramidRoof3D(Vec3(t.x, t.y + 14f * s, t.z), 30f * s, 28f * s, 30f * s, 0.4f, Color(0xFF15803D), null)
                emitPyramidRoof3D(Vec3(t.x, t.y + 30f * s, t.z), 22f * s, 24f * s, 22f * s, 0.8f, Color(0xFF22C55E), null)
            }
            1 -> {
                // Lime-teal 2-tier spruce
                emitPyramidRoof3D(Vec3(t.x, t.y + 14f * s, t.z), 28f * s, 26f * s, 28f * s, 0.2f, Color(0xFF047857), null)
                emitPyramidRoof3D(Vec3(t.x, t.y + 29f * s, t.z), 20f * s, 22f * s, 20f * s, 0.6f, Color(0xFF10B981), null)
            }
            2 -> {
                // Rounded Oak Crown
                emitBox3D(Vec3(t.x, t.y + 26f * s, t.z), 28f * s, 24f * s, 28f * s, t.yaw, Color(0xFF16A34A), Color(0xFFA3E635))
            }
            else -> {
                // Coastal Palm Tree (tall curved trunk + tropical canopy fronds)
                emitBox3D(Vec3(t.x + 2f, t.y + 22f * s, t.z), 6f * s, 32f * s, 6f * s, 0.1f, Color(0xFF92400E))
                emitBox3D(Vec3(t.x + 3f, t.y + 40f * s, t.z), 34f * s, 6f * s, 12f * s, t.yaw, Color(0xFF22C55E), Color(0xFF84CC16))
                emitBox3D(Vec3(t.x + 3f, t.y + 40f * s, t.z), 12f * s, 6f * s, 34f * s, t.yaw, Color(0xFF16A34A), Color(0xFF4ADE80))
            }
        }
    }
}
