package com.example.ui.threed

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.game.RoadOfFortuneBoard
import com.example.model.BoardTile
import com.example.model.TileType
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
    val streetLamps: List<PropPlacement> by lazy { generateStreetLamps() }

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

    private fun generateTrees(): List<PropPlacement> {
        val list = ArrayList<PropPlacement>(110)
        var seed = 1337
        for (k in 0 until 260) {
            seed = (seed * 1103515245 + 12345) and 0x7fffffff
            val rx = ((seed % 2600) - 1300).toFloat()
            seed = (seed * 1103515245 + 12345) and 0x7fffffff
            val rz = ((seed % 2500) - 1200).toFloat()

            if (RoadOfFortuneBoard.isInRiver(rx, rz) || RoadOfFortuneBoard.isInOceanBay(rx, rz)) continue
            if (!isClearOfRoad(rx, rz, 74f)) continue
            // Keep clear of major hero buildings
            if (hypot(rx + 860f, rz - 620f) < 160f) continue // University
            if (hypot(rx - 680f, rz - 90f) < 180f) continue  // Downtown
            if (hypot(rx - 960f, rz + 1040f) < 180f) continue // Retirement
            list += PropPlacement(rx, RoadOfFortuneBoard.terrainHeight(rx, rz), rz, 0f, k % 3)
            if (list.size >= 96) break
        }
        return list
    }

    private fun generateStreetLamps(): List<PropPlacement> {
        val list = ArrayList<PropPlacement>(64)
        for (idx in 4 until tiles.size - 2 step 9) {
            val t = tiles[idx]
            val side = if ((idx / 9) % 2 == 0) 1f else -1f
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
}

fun Scene3DCollector.emitWorld3D(
    activeTileIndex: Int,
    fastMode: Boolean
) {
    emit3DTerrainGrid(stepCount = if (fastMode) 20 else 22)
    emit3DRiverAndBridges()
    emit3DRoadTiles(activeTileIndex)
    emit3DLandmarks()
    emit3DStreetLamps()
    emit3DTrees()
}

private fun Scene3DCollector.emit3DTerrainGrid(stepCount: Int) {
    val extent = 1420f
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
            val baseColor = when {
                RoadOfFortuneBoard.isInOceanBay(cx, cz) || avgY < -14f -> Color(0xFF0EA5E9)
                avgY < 2f -> Color(0xFFFDE68A) // sandy river bank / shoreline
                (gx + gz) % 2 == 0 -> Color(0xFF65A30D)
                else -> Color(0xFF84CC16)
            }

            // Faceted Triangle A (00-10-11)
            val nA = (p10 - p00).cross(p11 - p00).let { if (it.y < 0f) it * -1f else it }.normalized()
            val colA = shade(baseColor, nA, ambient = 0.60f)
            emitTri(p00, p10, p11, colA, depthBias = 30f)

            // Faceted Triangle B (00-11-01)
            val nB = (p11 - p00).cross(p01 - p00).let { if (it.y < 0f) it * -1f else it }.normalized()
            val colB = shade(baseColor, nB, ambient = 0.60f)
            emitTri(p00, p11, p01, colB, depthBias = 30f)
        }
    }

    // Solid sculpted 3D board rim walls when viewed from Bird's-Eye Overview
    val rimWallColor = Color(0xFF78350F).toArgb()
    val cliffBottom = -52f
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

private fun Scene3DCollector.emit3DRiverAndBridges() {
    // Sparkling water plane along the river channel
    val waterSteps = 22
    val xStart = -1400f
    val xEnd = 1400f
    val dx = (xEnd - xStart) / waterSteps
    val waterColor = Color(0xFF38BDF8).toArgb()
    val foamColor = Color(0xFFBAE6FD).toArgb()

    for (i in 0 until waterSteps) {
        val x0 = xStart + i * dx
        val x1 = x0 + dx
        if (!camera.isVisible((x0 + x1) * 0.5f, RoadOfFortuneBoard.riverCenterZ((x0 + x1) * 0.5f), 260f)) continue

        val z0 = RoadOfFortuneBoard.riverCenterZ(x0)
        val z1 = RoadOfFortuneBoard.riverCenterZ(x1)
        val waterY = -12f
        emitQuad(
            Vec3(x0, waterY, z0 - 62f),
            Vec3(x1, waterY, z1 - 62f),
            Vec3(x1, waterY, z1 + 62f),
            Vec3(x0, waterY, z0 + 62f),
            fillArgb = waterColor,
            strokeArgb = foamColor,
            strokeWidth = 1.4f,
            depthBias = 22f
        )
    }

    // Bridge #1: Family Valley Stone Arch Bridge (around x = 460)
    val b1x = 460f
    val b1z = RoadOfFortuneBoard.riverCenterZ(b1x)
    if (camera.isVisible(b1x, b1z, 260f)) {
        emitBox3D(
            center = Vec3(b1x - 42f, 16f, b1z),
            sizeX = 14f, sizeY = 48f, sizeZ = 175f,
            yawRad = 0f,
            baseColor = Color(0xFFCBD5E1),
            topColor = Color(0xFFF1F5F9)
        )
        emitBox3D(
            center = Vec3(b1x + 42f, 16f, b1z),
            sizeX = 14f, sizeY = 48f, sizeZ = 175f,
            yawRad = 0f,
            baseColor = Color(0xFFCBD5E1),
            topColor = Color(0xFFF1F5F9)
        )
    }

    // Bridge #2: Coastline Iconic Red Suspension Bridge (around x = -980)
    val b2x = -980f
    val b2z = RoadOfFortuneBoard.riverCenterZ(b2x)
    if (camera.isVisible(b2x, b2z, 300f)) {
        val redTower = Color(0xFFEF4444)
        val redTop = Color(0xFFFCA5A5)
        // Two tall red suspension bridge towers on opposite riverbanks
        listOf(-62f, 62f).forEach { zOff ->
            emitBox3D(Vec3(b2x - 36f, 44f, b2z + zOff), 14f, 88f, 14f, 0f, redTower, redTop)
            emitBox3D(Vec3(b2x + 36f, 44f, b2z + zOff), 14f, 88f, 14f, 0f, redTower, redTop)
            emitBox3D(Vec3(b2x, 82f, b2z + zOff), 86f, 10f, 12f, 0f, redTower, redTop)
        }
        // Overhead cable spans
        emitBox3D(Vec3(b2x - 36f, 76f, b2z), 6f, 6f, 128f, 0f, Color(0xFFDC2626), redTop)
        emitBox3D(Vec3(b2x + 36f, 76f, b2z), 6f, 6f, 128f, 0f, Color(0xFFDC2626), redTop)
    }
}

private fun Scene3DCollector.emit3DRoadTiles(activeTileIndex: Int) {
    val tiles = RoadOfFortuneBoard.tiles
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
            emitShadow3D(tile.worldX + 4f, tile.worldY - 5f, tile.worldZ + 4f, 44f, 44f, 0.28f)
            emitOctagonPrism3D(
                center = Vec3(tile.worldX, tile.worldY + 4f, tile.worldZ),
                radius = if (isEndpoint) 42f else 36f,
                height = 12f,
                topColor = topColor,
                sideColor = sideColor,
                rimColor = if (isActive) Color(0xFFFACC15) else Color.White,
                topLabel = labelText
            )
            // Upright mini STOP / Milestone signpost pole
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
            // Extruded White Curbed Road Block
            emitBox3D(
                center = Vec3(tile.worldX, tile.worldY, tile.worldZ),
                sizeX = 56f,
                sizeY = 6f,
                sizeZ = 46f,
                yawRad = tile.yawRad,
                baseColor = Color(0xFFE2E8F0),
                topColor = if (isActive) Color(0xFFFACC15) else Color.White,
                depthBias = 4f
            )
            // Raised Colored Inner Tile Pad
            emitBox3D(
                center = Vec3(tile.worldX, tile.worldY + 4.5f, tile.worldZ),
                sizeX = 46f,
                sizeY = 6f,
                sizeZ = 38f,
                yawRad = tile.yawRad,
                baseColor = sideColor,
                topColor = topColor,
                strokeColor = Color.White.copy(alpha = 0.7f),
                strokeWidth = 1f,
                topLabel = labelText,
                topLabelArgb = labelArgb,
                topLabelSize = 11f
            )
        }
    }
}

private fun Scene3DCollector.emit3DLandmarks() {
    // 1. University Campus (College District quad around -860, 620)
    emitUniversityCampus(-860f, 620f)

    // 2. Shopping Plaza (Starter Suburbs around 520, 720)
    emitShoppingPlaza(520f, 720f)

    // 3. Downtown Office Towers (around 660, 95)
    emitOfficeTowers(660f, 95f)

    // 4. Downtown Hospital (around 420, 120)
    emitHospital(420f, 120f)

    // 5. Suburban Houses (Starter Suburbs & Family Valley)
    emitHouse3D(640f, 890f, Color(0xFFFEF3C7), Color(0xFFEF4444), scale = 1.0f)
    emitHouse3D(240f, 640f, Color(0xFFDBEAFE), Color(0xFF2563EB), scale = 0.95f)
    emitHouse3D(-120f, 760f, Color(0xFFFCE7F3), Color(0xFFEC4899), scale = 0.95f)
    emitHouse3D(-360f, -35f, Color(0xFFDCFCE7), Color(0xFF10B981), scale = 1.15f)
    emitHouse3D(-650f, -210f, Color(0xFFFFFBEB), Color(0xFFF97316), scale = 1.15f)
    emitHouse3D(120f, -240f, Color(0xFFF5F3FF), Color(0xFF8B5CF6), scale = 1.1f)

    // 6. Coastline Luxury Mansions w/ Glowing Pools
    emitMansionWithPool(-720f, -900f, Color(0xFFF97316))
    emitMansionWithPool(40f, -905f, Color(0xFF0EA5E9))
    emitMansionWithPool(660f, -860f, Color(0xFFEC4899))

    // 7. Grand Retirement Estates Clubhouse (near tile 489 at 980, -1040)
    emitRetirementClubhouse(980f, -1040f)
}

private fun Scene3DCollector.emitUniversityCampus(x: Float, z: Float) {
    if (!camera.isVisible(x, z, 280f)) return
    val baseY = RoadOfFortuneBoard.terrainHeight(x, z)
    emitShadow3D(x + 12f, baseY + 1f, z + 12f, 115f, 80f, 0.25f)
    // Academic Brick Main Wing
    emitBox3D(Vec3(x, baseY + 26f, z), 150f, 52f, 84f, 0f, Color(0xFFB91C1C), Color(0xFFDC2626), Color.White.copy(alpha = 0.5f))
    emitPyramidRoof3D(Vec3(x, baseY + 52f, z), 160f, 28f, 92f, 0f, Color(0xFF1E293B))
    // Tall University Clocktower Spire
    emitBox3D(Vec3(x, baseY + 62f, z - 8f), 42f, 86f, 42f, 0f, Color(0xFFFEF3C7), Color.White)
    emitBox3D(Vec3(x, baseY + 86f, z + 14f), 18f, 18f, 4f, 0f, Color.White, Color.White, topLabel = "U")
    emitPyramidRoof3D(Vec3(x, baseY + 105f, z - 8f), 48f, 38f, 48f, 0f, Color(0xFF2563EB))
}

private fun Scene3DCollector.emitShoppingPlaza(x: Float, z: Float) {
    if (!camera.isVisible(x, z, 260f)) return
    val baseY = RoadOfFortuneBoard.terrainHeight(x, z)
    emitShadow3D(x + 8f, baseY + 1f, z + 8f, 100f, 70f, 0.24f)
    emitBox3D(Vec3(x, baseY + 22f, z), 140f, 44f, 70f, 0f, Color(0xFFF8FAFC), Color(0xFFE2E8F0))
    // Colorful storefront awnings
    val awnings = listOf(Color(0xFFEF4444), Color(0xFFFACC15), Color(0xFF0EA5E9), Color(0xFFEC4899))
    awnings.forEachIndexed { idx, col ->
        val ax = x - 48f + idx * 32f
        emitBox3D(Vec3(ax, baseY + 18f, z + 38f), 28f, 8f, 14f, 0f, col, col)
    }
    emitBox3D(Vec3(x, baseY + 46f, z + 26f), 72f, 16f, 8f, 0f, Color(0xFF2563EB), Color(0xFF3B82F6), topLabel = "PLAZA")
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
    // Red cross helipad emblem on roof
    emitBox3D(Vec3(x, baseY + 70f, z), 38f, 4f, 12f, 0f, Color(0xFFEF4444), Color(0xFFEF4444))
    emitBox3D(Vec3(x, baseY + 70f, z), 12f, 4f, 38f, 0f, Color(0xFFEF4444), Color(0xFFEF4444))
}

private fun Scene3DCollector.emitHouse3D(x: Float, z: Float, wallColor: Color, roofColor: Color, scale: Float) {
    if (!camera.isVisible(x, z, 200f)) return
    val baseY = RoadOfFortuneBoard.terrainHeight(x, z)
    val w = 68f * scale
    val h = 38f * scale
    val d = 56f * scale
    emitShadow3D(x + 8f, baseY + 1f, z + 8f, w * 0.7f, d * 0.7f, 0.24f)
    emitBox3D(Vec3(x, baseY + h * 0.5f, z), w, h, d, 0f, wallColor, wallColor, Color(0x400F172A))
    emitPyramidRoof3D(Vec3(x, baseY + h, z), w * 1.12f, 28f * scale, d * 1.12f, 0f, roofColor)
    // Chimney
    emitBox3D(Vec3(x + w * 0.25f, baseY + h + 16f * scale, z - d * 0.15f), 10f * scale, 18f * scale, 10f * scale, 0f, Color(0xFFB45309))
}

private fun Scene3DCollector.emitMansionWithPool(x: Float, z: Float, roofColor: Color) {
    if (!camera.isVisible(x, z, 280f)) return
    val baseY = RoadOfFortuneBoard.terrainHeight(x, z)
    emitShadow3D(x + 12f, baseY + 1f, z + 12f, 105f, 80f, 0.25f)
    // Main villa & side wing
    emitBox3D(Vec3(x, baseY + 26f, z - 12f), 116f, 52f, 58f, 0f, Color(0xFFFFFBEB), Color.White)
    emitPyramidRoof3D(Vec3(x, baseY + 52f, z - 12f), 126f, 30f, 66f, 0f, roofColor)
    // Turquoise Swimming Pool Courtyard
    emitBox3D(Vec3(x, baseY + 3f, z + 40f), 94f, 6f, 38f, 0f, Color(0xFFE2E8F0), Color.White)
    emitBox3D(Vec3(x, baseY + 6.5f, z + 40f), 78f, 2f, 26f, 0f, Color(0xFF0EA5E9), Color(0xFF38BDF8))
}

private fun Scene3DCollector.emitRetirementClubhouse(x: Float, z: Float) {
    if (!camera.isVisible(x, z, 320f)) return
    val baseY = RoadOfFortuneBoard.terrainHeight(x, z)
    emitShadow3D(x + 14f, baseY + 1f, z + 14f, 125f, 95f, 0.28f)
    // Grand Marble Terrace & Columns
    emitBox3D(Vec3(x, baseY + 6f, z), 170f, 12f, 130f, 0f, Color(0xFFE2E8F0), Color.White)
    emitBox3D(Vec3(x, baseY + 38f, z - 10f), 130f, 56f, 80f, 0f, Color.White, Color(0xFFF8FAFC))
    emitPyramidRoof3D(Vec3(x, baseY + 66f, z - 10f), 140f, 40f, 90f, 0f, Color(0xFF7C3AED))
    // Golden Crown Spire
    emitBox3D(Vec3(x, baseY + 108f, z - 10f), 18f, 18f, 18f, 0f, Color(0xFFFACC15), Color(0xFFFEF08A), topLabel = "★")
    // Pool in front
    emitBox3D(Vec3(x, baseY + 13f, z + 45f), 84f, 3f, 26f, 0f, Color(0xFF38BDF8), Color(0xFF38BDF8))
}

private fun Scene3DCollector.emit3DStreetLamps() {
    val lamps = Board3DSceneryCache.streetLamps
    for (i in lamps.indices) {
        val l = lamps[i]
        if (!camera.isVisible(l.x, l.z, 120f)) continue
        // Pole
        emitBox3D(Vec3(l.x, l.y + 18f, l.z), 4f, 36f, 4f, 0f, Color(0xFF334155))
        // Glowing warm lantern head
        emitBox3D(Vec3(l.x, l.y + 38f, l.z), 10f, 9f, 10f, 0f, Color(0xFFFDE047), Color(0xFFFEF9C3))
    }
}

private fun Scene3DCollector.emit3DTrees() {
    val trees = Board3DSceneryCache.trees
    for (i in trees.indices) {
        val t = trees[i]
        if (!camera.isVisible(t.x, t.z, 120f)) continue
        val s = 0.85f + (t.variant * 0.20f)
        emitShadow3D(t.x + 5f, t.y + 0.5f, t.z + 5f, 18f * s, 18f * s, 0.20f)
        // Trunk
        emitBox3D(Vec3(t.x, t.y + 8f * s, t.z), 7f * s, 16f * s, 7f * s, 0f, Color(0xFF78350F))
        if (t.variant != 2) {
            // Two-tier 3D Pine Foliage Cones (Pyramids)
            emitPyramidRoof3D(Vec3(t.x, t.y + 14f * s, t.z), 30f * s, 28f * s, 30f * s, 0.4f, Color(0xFF15803D), null)
            emitPyramidRoof3D(Vec3(t.x, t.y + 30f * s, t.z), 22f * s, 24f * s, 22f * s, 0.8f, Color(0xFF22C55E), null)
        } else {
            // Rounded 3D Leafy Tree Crown
            emitBox3D(Vec3(t.x, t.y + 26f * s, t.z), 28f * s, 24f * s, 28f * s, 0.3f, Color(0xFF16A34A), Color(0xFF4ADE80))
        }
    }
}
