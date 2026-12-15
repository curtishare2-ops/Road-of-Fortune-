package com.example.ui.threed

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.game.RoadOfFortuneBoard
import kotlin.math.cos
import kotlin.math.sin

/**
 * Procedural mrdoob/slop-newyork urban architecture & landmark buildings tailored to Hamilton, Ohio:
 * Butler County Courthouse, High St. storefronts, Highland Elementary School, Riverfront Park Ferris wheel,
 * Craftsman/Colonial West Side homes, and copyright-safe commercial strip lookalikes.
 */
fun Scene3DCollector.emitHamiltonCityLandmarks3D(animTimeSec: Float) {
    // 1. Butler County Courthouse & Downtown High St. Core
    emitButlerCountyCourthouse(660f, 75f, animTimeSec)
    emitHighStreetDistrict(animTimeSec)
    emitHamiltonHospital(330f, 60f)

    // 2. Highland Elementary School (brick facade, cupola, playground, sports field & school bus)
    emitHighlandElementarySchool(-450f, 800f, animTimeSec)

    // 3. Great Miami Riverfront Park (rotating 3D Ferris wheel + gazebo)
    emitRiverfrontPark(-120f, -265f, animTimeSec)

    // 4. Copyright-Safe Hamilton Commercial Strip (Erie Blvd / Plaza Strip)
    emitSuperMart(-620f, -720f)
    emitBurgerArches(510f, -845f, animTimeSec)
    emitTacoCampana(795f, -825f)
    emitSevenCupCoffee(130f, -1010f)
    emitDunkInCoffee(-310f, -980f, animTimeSec)
    emitBlueWaterCarWash(420f, -975f, animTimeSec)

    // 5. Cycling 3D Traffic Lights & Ambient Moving Hamilton Street Cars
    emitDowntownTrafficAndStreets(animTimeSec)
}

private fun Scene3DCollector.emitButlerCountyCourthouse(x: Float, z: Float, animTimeSec: Float) {
    if (!camera.isVisible(x, z, 340f)) return
    val baseY = RoadOfFortuneBoard.terrainHeight(x, z)
    emitShadow3D(x + 12f, baseY + 1f, z + 12f, 118f, 92f, 0.25f)

    // Limestone plaza & wide front courthouse steps
    emitBox3D(Vec3(x, baseY + 4f, z), 156f, 8f, 112f, 0f, Color(0xFFCBD5E1), Color(0xFFF1F5F9))
    emitBox3D(Vec3(x, baseY + 9f, z + 52f), 88f, 6f, 18f, 0f, Color(0xFFCBD5E1), Color(0xFFE2E8F0))

    // Beaux-Arts limestone main hall with facade window grids
    emitFacadeBuilding3D(
        baseCenter = Vec3(x, baseY + 8f, z),
        width = 132f,
        height = 56f,
        depth = 84f,
        wallColor = Color(0xFFE2E8F0),
        trimColor = Color(0xFFF8FAFC),
        windowColor = Color(0xFF0284C7),
        cols = 5,
        floors = 3
    )

    // Portico pediment & 4 classical limestone columns
    listOf(-30f, -10f, 10f, 30f).forEach { cx ->
        emitCylinder3D(
            baseCenter = Vec3(x + cx, baseY + 8f, z + 46f),
            bottomRadius = 3.2f,
            topRadius = 2.8f,
            height = 46f,
            sides = 8,
            baseColor = Color(0xFFF1F5F9),
            topColor = Color.White
        )
    }
    emitBox3D(Vec3(x, baseY + 56f, z + 46f), 78f, 7f, 16f, 0f, Color(0xFFE2E8F0), Color.White)

    // Clocktower drum + Historic Copper-Green Dome + Golden Finial
    emitBox3D(Vec3(x, baseY + 82f, z), 52f, 36f, 52f, 0f, Color(0xFFF1F5F9), Color.White)
    emitCylinder3D(Vec3(x, baseY + 84f, z + 27f), 9.5f, 9.5f, 3f, sides = 8, baseColor = Color(0xFFFACC15), topColor = Color.White)
    emitDomeOrSphere3D(
        center = Vec3(x, baseY + 104f, z),
        rx = 26f,
        ry = 22f,
        rz = 26f,
        yawRad = animTimeSec * 0.05f,
        color = Color(0xFF10B981),
        rings = 3,
        sectors = 8
    )
    emitCylinder3D(Vec3(x, baseY + 124f, z), 2.5f, 0.8f, 18f, sides = 6, baseColor = Color(0xFFFACC15), topColor = Color(0xFFFEF08A))
}

private fun Scene3DCollector.emitHighStreetDistrict(animTimeSec: Float) {
    // Brick & Modern Downtown Storefronts + Bank + Cafe + Cinema Marquee
    val bx = 875f
    val bz = 75f
    if (camera.isVisible(bx, bz, 300f)) {
        val baseY = RoadOfFortuneBoard.terrainHeight(bx, bz)
        // Downtown Cinema with illuminated glowing marquee
        emitFacadeBuilding3D(
            baseCenter = Vec3(bx - 42f, baseY, bz - 14f),
            width = 62f,
            height = 68f,
            depth = 52f,
            wallColor = Color(0xFF991B1B),
            trimColor = Color(0xFFFACC15),
            windowColor = Color(0xFF38BDF8),
            cols = 3,
            floors = 3,
            awningColor = Color(0xFFDC2626)
        )
        emitBloomHalo3D(Vec3(bx - 42f, baseY + 22f, bz + 16f), 22f, Color(0xFFFDE047), alpha = 0.28f)

        // Procedural mid-rise office/loft towers in slop-newyork grid aesthetic
        emitFacadeBuilding3D(
            baseCenter = Vec3(bx + 36f, baseY, bz + 12f),
            width = 56f,
            height = 112f,
            depth = 50f,
            wallColor = Color(0xFF1E3A8A),
            trimColor = Color(0xFF7DD3FC),
            windowColor = Color(0xFF38BDF8),
            cols = 4,
            floors = 6
        )
    }

    // First Hamilton Bank w/ Columns & Sidewalk Cafe w/ Striped Umbrellas
    val fx = 465f
    val fz = 115f
    if (camera.isVisible(fx, fz, 260f)) {
        val baseY = RoadOfFortuneBoard.terrainHeight(fx, fz)
        emitFacadeBuilding3D(
            baseCenter = Vec3(fx, baseY, fz - 12f),
            width = 76f,
            height = 48f,
            depth = 48f,
            wallColor = Color(0xFFCBD5E1),
            trimColor = Color.White,
            windowColor = Color(0xFF0EA5E9),
            cols = 4,
            floors = 2
        )
        listOf(-22f, 0f, 22f).forEach { cx ->
            emitCylinder3D(Vec3(fx + cx, baseY, fz + 15f), 2.4f, 2.2f, 36f, sides = 6, baseColor = Color.White)
        }
        // High St. Cafe Patio beside Bank
        emitFacadeBuilding3D(
            baseCenter = Vec3(fx + 82f, baseY, fz - 22f),
            width = 54f,
            height = 42f,
            depth = 42f,
            wallColor = Color(0xFFB45309),
            trimColor = Color(0xFFFEF3C7),
            cols = 3,
            floors = 2,
            awningColor = Color(0xFF16A34A)
        )
        listOf(-14f, 14f).forEach { ux ->
            emitCylinder3D(Vec3(fx + 82f + ux, baseY, fz + 10f), 1.2f, 1.2f, 16f, sides = 6, baseColor = Color.White)
            emitCylinder3D(
                Vec3(fx + 82f + ux, baseY + 15f, fz + 10f),
                11f, 0f, 8f, animTimeSec * 0.2f, 8,
                if (ux < 0f) Color(0xFFEF4444) else Color(0xFF0EA5E9),
                Color.White
            )
        }
    }
}

private fun Scene3DCollector.emitHamiltonHospital(x: Float, z: Float) {
    if (!camera.isVisible(x, z, 260f)) return
    val baseY = RoadOfFortuneBoard.terrainHeight(x, z)
    emitShadow3D(x + 10f, baseY + 1f, z + 10f, 75f, 55f, 0.22f)
    emitFacadeBuilding3D(
        baseCenter = Vec3(x, baseY, z),
        width = 96f,
        height = 62f,
        depth = 58f,
        wallColor = Color(0xFFE2E8F0),
        trimColor = Color.White,
        windowColor = Color(0xFF38BDF8),
        cols = 4,
        floors = 3
    )
    emitBox3D(Vec3(x, baseY + 67f, z), 32f, 3.5f, 10f, 0f, Color(0xFFEF4444), Color(0xFFEF4444))
    emitBox3D(Vec3(x, baseY + 67f, z), 10f, 3.5f, 32f, 0f, Color(0xFFEF4444), Color(0xFFEF4444))
}

private fun Scene3DCollector.emitHighlandElementarySchool(x: Float, z: Float, animTimeSec: Float) {
    if (!camera.isVisible(x, z, 320f)) return
    val baseY = RoadOfFortuneBoard.terrainHeight(x, z)
    emitShadow3D(x + 10f, baseY + 1f, z + 10f, 115f, 85f, 0.22f)

    // Red-brick schoolhouse + white cupola + gabled roof
    emitFacadeBuilding3D(
        baseCenter = Vec3(x, baseY, z - 16f),
        width = 120f,
        height = 46f,
        depth = 56f,
        wallColor = Color(0xFFB91C1C),
        trimColor = Color.White,
        windowColor = Color(0xFFBAE6FD),
        cols = 5,
        floors = 2,
        gableRoofColor = Color(0xFF334155)
    )
    // White clock cupola
    emitBox3D(Vec3(x, baseY + 66f, z - 16f), 24f, 18f, 24f, 0f, Color.White, Color.White)
    emitPyramidRoof3D(Vec3(x, baseY + 75f, z - 16f), 26f, 14f, 26f, 0f, Color(0xFF1E293B))

    // Flagpole with gently waving banner
    emitCylinder3D(Vec3(x - 42f, baseY, z + 26f), 1.4f, 1.0f, 44f, sides = 6, baseColor = Color(0xFFE2E8F0))
    val wave = sin(animTimeSec * 4.5f) * 2.2f
    emitBox3D(Vec3(x - 34f, baseY + 38f, z + 26f + wave * 0.3f), 14f, 8f, 1.5f, wave * 0.08f, Color(0xFF2563EB), Color(0xFFEF4444))

    // Drop-off lane + Bright Yellow 3D School Bus
    emitBox3D(Vec3(x, baseY + 1f, z + 36f), 124f, 2f, 22f, 0f, Color(0xFF475569), Color(0xFF64748B))
    emitBox3D(Vec3(x + 14f, baseY + 9f, z + 36f), 38f, 13f, 14f, 0f, Color(0xFFFACC15), Color(0xFFFEF08A))
    emitBox3D(Vec3(x + 12f, baseY + 11f, z + 43.2f), 28f, 4.5f, 0.5f, 0f, Color(0xFF0F172A), Color(0xFF38BDF8))
    listOf(2f, 26f).forEach { wx ->
        emitCylinder3D(Vec3(x + wx, baseY + 2f, z + 43f), 3.2f, 3.2f, 2f, sides = 6, baseColor = Color(0xFF0F172A))
    }

    // Playground Swings, Yellow Slide & Fenced Sports Field
    emitBox3D(Vec3(x - 74f, baseY + 1.5f, z + 10f), 44f, 2.5f, 52f, 0f, Color(0xFF16A34A), Color(0xFF22C55E))
    emitBox3D(Vec3(x + 68f, baseY + 16f, z - 6f), 22f, 2.4f, 3f, 0f, Color(0xFFEF4444), Color(0xFFEF4444))
    emitBox3D(Vec3(x + 84f, baseY + 9f, z + 14f), 8f, 3f, 22f, 0.3f, Color(0xFFFACC15), Color(0xFFFEF08A))
}

private fun Scene3DCollector.emitRiverfrontPark(x: Float, z: Float, animTimeSec: Float) {
    if (!camera.isVisible(x, z, 280f)) return
    val baseY = RoadOfFortuneBoard.terrainHeight(x, z)
    // Octagonal White Park Gazebo
    emitOctagonPrism3D(Vec3(x - 42f, baseY + 3f, z + 18f), 22f, 6f, Color.White, Color(0xFFCBD5E1))
    listOf(-12f to -12f, 12f to -12f, -12f to 12f, 12f to 12f).forEach { (gx, gz) ->
        emitCylinder3D(Vec3(x - 42f + gx, baseY + 6f, z + 18f + gz), 1.6f, 1.6f, 20f, sides = 6, baseColor = Color.White)
    }
    emitPyramidRoof3D(Vec3(x - 42f, baseY + 26f, z + 18f), 44f, 18f, 44f, 0f, Color(0xFF0D9488))

    // Rotating Great Miami Riverfront 3D Ferris Wheel
    val fx = x + 36f
    val fz = z - 6f
    val hubY = baseY + 46f
    // A-frame support legs
    emitCylinder3D(Vec3(fx - 14f, baseY, fz), 2.8f, 2.2f, 46f, sides = 6, baseColor = Color(0xFFE2E8F0))
    emitCylinder3D(Vec3(fx + 14f, baseY, fz), 2.8f, 2.2f, 46f, sides = 6, baseColor = Color(0xFFE2E8F0))
    val gondolas = 8
    val wheelR = 34f
    val gondolaColors = listOf(Color(0xFFEF4444), Color(0xFFFACC15), Color(0xFF38BDF8), Color(0xFFEC4899))
    for (i in 0 until gondolas) {
        val ang = animTimeSec * 0.55f + i * (Math.PI.toFloat() * 2f / gondolas)
        val gx = fx + cos(ang) * wheelR
        val gy = hubY + sin(ang) * wheelR
        emitBox3D(
            center = Vec3(gx, gy - 4f, fz),
            sizeX = 8f,
            sizeY = 8f,
            sizeZ = 8f,
            yawRad = 0f,
            baseColor = gondolaColors[i % gondolaColors.size],
            topColor = Color.White
        )
    }
    emitDomeOrSphere3D(Vec3(fx, hubY, fz), 5f, 5f, 6f, 0f, Color(0xFFFACC15), rings = 2, sectors = 6)
}

private fun Scene3DCollector.emitSuperMart(x: Float, z: Float) {
    if (!camera.isVisible(x, z, 320f)) return
    val baseY = RoadOfFortuneBoard.terrainHeight(x, z)
    emitShadow3D(x + 12f, baseY + 1f, z + 12f, 115f, 75f, 0.22f)
    // Striped asphalt parking lot
    emitBox3D(Vec3(x, baseY + 1f, z + 42f), 148f, 2f, 56f, 0f, Color(0xFF334155), Color(0xFF475569))
    // Shopping cart corral
    emitBox3D(Vec3(x + 48f, baseY + 5f, z + 46f), 18f, 6f, 14f, 0f, Color(0xFFDC2626), Color(0xFFF87171))
    // Big-Box Royal Blue & Slate facade + yellow sun-spark 6-ray emblem
    emitBox3D(Vec3(x, baseY + 22f, z - 8f), 148f, 44f, 62f, 0f, Color(0xFF94A3B8), Color(0xFFE2E8F0))
    emitBox3D(Vec3(x, baseY + 34f, z + 24f), 124f, 16f, 4f, 0f, Color(0xFF1D4ED8), Color(0xFF2563EB))
    emitBox3D(Vec3(x - 36f, baseY + 12f, z + 24f), 32f, 18f, 3f, 0f, Color(0xFF38BDF8), Color(0xFFBAE6FD))
    emitDomeOrSphere3D(Vec3(x + 36f, baseY + 34f, z + 27f), 7f, 7f, 2.5f, 0f, Color(0xFFFACC15), rings = 2, sectors = 6)
}

private fun Scene3DCollector.emitBurgerArches(x: Float, z: Float, animTimeSec: Float) {
    if (!camera.isVisible(x, z, 260f)) return
    val baseY = RoadOfFortuneBoard.terrainHeight(x, z)
    emitShadow3D(x + 8f, baseY + 1f, z + 8f, 66f, 54f, 0.22f)
    // Charcoal/Red modern restaurant + drive-thru canopy
    emitFacadeBuilding3D(
        baseCenter = Vec3(x, baseY, z),
        width = 68f,
        height = 30f,
        depth = 48f,
        wallColor = Color(0xFF334155),
        trimColor = Color(0xFFDC2626),
        windowColor = Color(0xFFFEF08A),
        cols = 3,
        floors = 2,
        awningColor = Color(0xFFEF4444)
    )
    // Tall Roadside Sign Pole + Glowing Golden Twin Arches
    val sx = x + 44f
    val sz = z + 18f
    emitCylinder3D(Vec3(sx, baseY, sz), 2.4f, 2.0f, 48f, sides = 6, baseColor = Color(0xFFCBD5E1))
    emitBox3D(Vec3(sx, baseY + 52f, sz), 22f, 14f, 4f, 0f, Color(0xFFDC2626), Color(0xFFDC2626))
    emitBox3D(Vec3(sx - 4f, baseY + 52f, sz + 2.5f), 5f, 10f, 2f, 0f, Color(0xFFFACC15), Color(0xFFFEF08A))
    emitBox3D(Vec3(sx + 4f, baseY + 52f, sz + 2.5f), 5f, 10f, 2f, 0f, Color(0xFFFACC15), Color(0xFFFEF08A))
    emitBloomHalo3D(Vec3(sx, baseY + 52f, sz + 3f), 18f + sin(animTimeSec * 3f) * 2f, Color(0xFFFDE047), alpha = 0.28f)
}

private fun Scene3DCollector.emitTacoCampana(x: Float, z: Float) {
    if (!camera.isVisible(x, z, 260f)) return
    val baseY = RoadOfFortuneBoard.terrainHeight(x, z)
    emitShadow3D(x + 8f, baseY + 1f, z + 8f, 64f, 52f, 0.22f)
    emitFacadeBuilding3D(
        baseCenter = Vec3(x, baseY, z),
        width = 64f,
        height = 32f,
        depth = 46f,
        wallColor = Color(0xFF6B21A8),
        trimColor = Color(0xFFEC4899),
        windowColor = Color(0xFFBAE6FD),
        cols = 3,
        floors = 2,
        awningColor = Color(0xFFD946EF)
    )
    // Mission Bell Tower Arch + Hanging Golden Bell
    emitBox3D(Vec3(x, baseY + 42f, z + 12f), 26f, 20f, 12f, 0f, Color(0xFF7E22CE), Color(0xFFA855F7))
    emitCylinder3D(Vec3(x, baseY + 38f, z + 12f), 5f, 2.5f, 8f, sides = 8, baseColor = Color(0xFFFACC15), topColor = Color(0xFFFEF08A))
}

private fun Scene3DCollector.emitSevenCupCoffee(x: Float, z: Float) {
    if (!camera.isVisible(x, z, 250f)) return
    val baseY = RoadOfFortuneBoard.terrainHeight(x, z)
    emitShadow3D(x + 6f, baseY + 1f, z + 6f, 56f, 44f, 0.20f)
    // Compact Blue & White Double-Lane Drive-Thru Coffee Kiosk + Cyan Trim
    emitBox3D(Vec3(x, baseY + 1f, z), 78f, 2f, 54f, 0f, Color(0xFF475569), Color(0xFF64748B))
    emitBox3D(Vec3(x, baseY + 16f, z), 34f, 30f, 24f, 0f, Color(0xFF1D4ED8), Color.White)
    emitBox3D(Vec3(x, baseY + 33f, z), 42f, 4f, 32f, 0f, Color(0xFF06B6D4), Color(0xFF67E8F9))
    listOf(-20f, 20f).forEach { cx ->
        emitBox3D(Vec3(x + cx, baseY + 18f, z), 12f, 3f, 24f, 0f, Color.White, Color(0xFF0EA5E9))
    }
    emitBloomHalo3D(Vec3(x, baseY + 34f, z), 18f, Color(0xFF22D3EE), alpha = 0.25f)
}

private fun Scene3DCollector.emitDunkInCoffee(x: Float, z: Float, animTimeSec: Float) {
    if (!camera.isVisible(x, z, 250f)) return
    val baseY = RoadOfFortuneBoard.terrainHeight(x, z)
    emitShadow3D(x + 7f, baseY + 1f, z + 7f, 60f, 50f, 0.20f)
    emitFacadeBuilding3D(
        baseCenter = Vec3(x, baseY, z),
        width = 62f,
        height = 30f,
        depth = 44f,
        wallColor = Color(0xFFF97316),
        trimColor = Color(0xFFEC4899),
        windowColor = Color(0xFFFEF08A),
        cols = 3,
        floors = 2,
        awningColor = Color(0xFFDB2777)
    )
    // Giant Steaming Coffee Cup Roof Sculpture
    emitCylinder3D(Vec3(x, baseY + 34f, z), 7f, 9f, 16f, sides = 8, baseColor = Color.White, topColor = Color(0xFFF97316))
    emitDomeOrSphere3D(Vec3(x, baseY + 54f + sin(animTimeSec * 2.5f) * 2f, z), 4f, 4f, 4f, 0f, Color.White, rings = 2, sectors = 6)
}

private fun Scene3DCollector.emitBlueWaterCarWash(x: Float, z: Float, animTimeSec: Float) {
    if (!camera.isVisible(x, z, 270f)) return
    val baseY = RoadOfFortuneBoard.terrainHeight(x, z)
    emitShadow3D(x + 8f, baseY + 1f, z + 8f, 76f, 48f, 0.22f)
    // Cobalt & Cyan Arched Car Wash Tunnel + Vacuum Bays
    emitBox3D(Vec3(x, baseY + 1f, z), 92f, 2f, 56f, 0f, Color(0xFF334155), Color(0xFF475569))
    emitBox3D(Vec3(x, baseY + 16f, z - 12f), 68f, 30f, 12f, 0f, Color(0xFF1E40AF), Color(0xFF06B6D4))
    emitBox3D(Vec3(x, baseY + 16f, z + 12f), 68f, 30f, 12f, 0f, Color(0xFF1E40AF), Color(0xFF06B6D4))
    emitBox3D(Vec3(x, baseY + 32f, z), 70f, 6f, 36f, 0f, Color(0xFF0EA5E9), Color(0xFF67E8F9))
    // Animated Spinning Cyan Foam Brushes inside tunnel
    listOf(-14f, 14f).forEach { bx ->
        emitCylinder3D(
            baseCenter = Vec3(x + bx, baseY + 4f, z),
            bottomRadius = 5.5f,
            topRadius = 5.5f,
            height = 24f,
            yawRad = animTimeSec * 5.2f,
            sides = 6,
            baseColor = Color(0xFF22D3EE),
            topColor = Color.White
        )
    }
    // Vacuum booms
    listOf(-26f, 26f).forEach { vx ->
        emitCylinder3D(Vec3(x + vx, baseY + 2f, z + 24f), 2f, 2f, 18f, sides = 6, baseColor = Color(0xFF38BDF8))
    }
    emitBloomHalo3D(Vec3(x, baseY + 34f, z), 20f, Color(0xFF38BDF8), alpha = 0.25f)
}

private fun Scene3DCollector.emitDowntownTrafficAndStreets(animTimeSec: Float) {
    // Crisp slop-newyork asphalt avenue cross-grids & crosswalk stripes in Downtown
    val ax = 660f
    val az = 150f
    if (camera.isVisible(ax, az, 450f)) {
        val ay = RoadOfFortuneBoard.terrainHeight(ax, az) + 1.4f
        emitQuad(
            Vec3(340f, ay, 140f), Vec3(980f, ay, 140f),
            Vec3(980f, ay, 168f), Vec3(340f, ay, 168f),
            fillArgb = Color(0xFF334155).toArgb(),
            depthBias = 16f
        )
        // Crosswalk white bars
        for (cw in 0 until 5) {
            val cz = 143f + cw * 5.2f
            emitQuad(
                Vec3(648f, ay + 0.3f, cz), Vec3(672f, ay + 0.3f, cz),
                Vec3(672f, ay + 0.3f, cz + 2.6f), Vec3(648f, ay + 0.3f, cz + 2.6f),
                fillArgb = Color.White.toArgb(),
                depthBias = 15f
            )
        }
        // Cycling 3D Traffic Light Pole (Green -> Yellow -> Red)
        emitCylinder3D(Vec3(636f, ay, 134f), 1.6f, 1.4f, 34f, sides = 6, baseColor = Color(0xFF1E293B))
        emitBox3D(Vec3(642f, ay + 34f, 134f), 14f, 3f, 3f, 0f, Color(0xFF1E293B))
        val phase = ((animTimeSec * 0.5f) % 3f).toInt()
        val signalColor = when (phase) {
            0 -> Color(0xFF22C55E)
            1 -> Color(0xFFFACC15)
            else -> Color(0xFFEF4444)
        }
        emitBox3D(Vec3(648f, ay + 30f, 134f), 5f, 10f, 4f, 0f, Color(0xFF0F172A))
        emitDomeOrSphere3D(Vec3(648f, ay + 30f, 136.4f), 2.1f, 2.1f, 1.5f, 0f, signalColor, rings = 2, sectors = 6, ambient = 0.9f)
        emitBloomHalo3D(Vec3(648f, ay + 30f, 137f), 9f, signalColor, alpha = 0.34f)

        // Ambient animated city commuter cars cruising High St.
        val carA = 380f + ((animTimeSec * 65f) % 560f)
        val carB = 940f - ((animTimeSec * 52f) % 560f)
        listOf(carA to Color(0xFF38BDF8), carB to Color(0xFFF97316)).forEach { (cx, col) ->
            val cy = RoadOfFortuneBoard.terrainHeight(cx, 154f) + 6f
            emitBox3D(Vec3(cx, cy, 154f), 26f, 8f, 14f, 0f, col, col)
            emitBox3D(Vec3(cx, cy + 6f, 154f), 14f, 5f, 12f, 0f, Color(0xFFE0F2FE), Color.White)
        }
    }
}
