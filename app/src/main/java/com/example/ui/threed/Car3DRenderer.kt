package com.example.ui.threed

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.model.DriverGender
import com.example.model.HairStyle
import com.example.model.PlayerState
import kotlin.math.cos
import kotlin.math.sin

private const val CAR_DEPTH_BIAS = -8.0f
private const val CAR_TRIM_BIAS = -8.5f
private const val CAR_GLASS_BIAS = -9.2f
private const val CAR_HALO_BIAS = -9.6f

fun Scene3DCollector.emitCar3D(
    worldPos: Vec3,
    yawRad: Float,
    player: PlayerState,
    wheelSpinRad: Float,
    bounceY: Float,
    isHighlighted: Boolean,
    rollRad: Float = 0f,
    steerRad: Float = 0f,
    animTimeSec: Float = 0f,
    playerSeed: Int = 0
) {
    val cosY = cos(yawRad)
    val sinY = sin(yawRad)
    val cosR = if (rollRad != 0f) cos(rollRad) else 1f
    val sinR = if (rollRad != 0f) sin(rollRad) else 0f

    fun pt(lx: Float, ly: Float, lz: Float): Vec3 {
        val rx = lx * cosR - ly * sinR
        val ry = lx * sinR + ly * cosR
        return Vec3(
            worldPos.x + rx * cosY + lz * sinY,
            worldPos.y + ry + bounceY,
            worldPos.z - rx * sinY + lz * cosY
        )
    }

    val carColor = player.carColorEnum
    val skin = player.skinToneEnum
    val hair = player.hairStyleEnum
    val gender = player.driverGenderEnum

    // Soft layered ground shadow
    emitShadow3D(worldPos.x + 5f, worldPos.y + 1.0f, worldPos.z + 5f, 25f, 29f, alpha = 0.28f)

    // Golden spotlight beacon + bloom halo underneath active player's car
    if (isHighlighted) {
        emitBloomHalo3D(
            worldPos = Vec3(worldPos.x, worldPos.y + 3.5f, worldPos.z),
            worldRadius = 40f,
            glowColor = Color(0xFFFACC15),
            alpha = 0.30f,
            depthBias = 0.5f
        )
        emitOctagonPrism3D(
            center = Vec3(worldPos.x, worldPos.y + 1.5f, worldPos.z),
            radius = 33f,
            height = 2.0f,
            topColor = Color(0xFFFACC15),
            sideColor = Color(0xFFEAB308),
            rimColor = Color.White,
            rimStrokeWidth = 2.0f,
            depthBias = -1.2f
        )
    }

    // 1. Four Sculpted 8-Sided 3D Alloy Wheels with Brake Calipers & Front-Wheel Steering
    val wheelOffsets = listOf(
        Triple(-14.8f, 13.8f, false),
        Triple(14.8f, 13.8f, true),
        Triple(-14.8f, -13.8f, false),
        Triple(14.8f, -13.8f, true)
    )
    wheelOffsets.forEach { (wx, wz, isRight) ->
        val frontSteer = if (wz > 0f) steerRad else 0f
        emitWheel3D(
            center = pt(wx, 5.8f, wz),
            radius = 6.2f,
            width = 4.6f,
            yawRad = yawRad,
            wheelSpinRad = wheelSpinRad,
            tireColor = Color(0xFF0F172A),
            rimColor = Color(0xFFF1F5F9),
            isRightSide = isRight,
            rollRad = rollRad,
            steerRad = frontSteer,
            depthBias = CAR_DEPTH_BIAS
        )
    }

    // 2. Sculpted Glossy Clearcoat Sports Convertible Body
    // Lower chassis floor & aerodynamic side rocker skirts
    emitBox3D(
        center = pt(0f, 7.6f, 0f),
        sizeX = 27.6f,
        sizeY = 4.4f,
        sizeZ = 45.2f,
        yawRad = yawRad,
        baseColor = carColor.darkShade,
        topColor = carColor.primaryColor,
        depthBias = CAR_DEPTH_BIAS,
        rollRad = rollRad
    )
    // Sculpted flared wheel-arch fenders + rounded bevel shoulders
    listOf(-13.4f to 13.8f, 13.4f to 13.8f, -13.4f to -13.8f, 13.4f to -13.8f).forEach { (fx, fz) ->
        emitBox3D(
            center = pt(fx, 10.8f, fz),
            sizeX = 3.4f,
            sizeY = 4.4f,
            sizeZ = 13.0f,
            yawRad = yawRad,
            baseColor = carColor.primaryColor,
            topColor = carColor.accentColor,
            depthBias = CAR_DEPTH_BIAS,
            rollRad = rollRad
        )
        emitBox3D(
            center = pt(fx * 0.96f, 13.1f, fz),
            sizeX = 2.6f,
            sizeY = 1.4f,
            sizeZ = 10.6f,
            yawRad = yawRad,
            baseColor = carColor.accentColor,
            topColor = Color.White,
            depthBias = CAR_TRIM_BIAS,
            rollRad = rollRad
        )
    }

    // Sculpted Two-Tier Sloped Front Hood (+Z) + Aerodynamic Nose Cone
    emitBox3D(
        center = pt(0f, 11.8f, 14.2f),
        sizeX = 25.8f,
        sizeY = 6.8f,
        sizeZ = 13.8f,
        yawRad = yawRad,
        baseColor = carColor.primaryColor,
        topColor = carColor.accentColor,
        depthBias = CAR_DEPTH_BIAS,
        rollRad = rollRad
    )
    emitBox3D(
        center = pt(0f, 10.4f, 20.8f),
        sizeX = 23.8f,
        sizeY = 5.0f,
        sizeZ = 4.6f,
        yawRad = yawRad,
        baseColor = carColor.primaryColor,
        topColor = carColor.accentColor,
        depthBias = CAR_DEPTH_BIAS,
        rollRad = rollRad
    )
    // Twin Glossy White Racing & Specular Clearcoat Hood Stripes
    emitBox3D(pt(-3.2f, 15.5f, 14.6f), 2.2f, 0.7f, 12.6f, yawRad, Color.White, Color.White, depthBias = CAR_TRIM_BIAS, rollRad = rollRad)
    emitBox3D(pt(3.2f, 15.5f, 14.6f), 2.2f, 0.7f, 12.6f, yawRad, Color.White, Color.White, depthBias = CAR_TRIM_BIAS, rollRad = rollRad)
    emitBox3D(pt(-10.8f, 15.4f, 14.2f), 1.4f, 0.6f, 11.6f, yawRad, Color.White.copy(alpha = 0.82f), Color.White, depthBias = CAR_TRIM_BIAS, rollRad = rollRad)

    // Front Splitter, Chrome Bumper & Recessed Multi-Slat Grille + Glowing LED Headlights
    emitBox3D(pt(0f, 5.6f, 23.8f), 25.4f, 1.4f, 2.8f, yawRad, Color(0xFF1E293B), Color(0xFF334155), depthBias = CAR_DEPTH_BIAS, rollRad = rollRad)
    emitBox3D(pt(0f, 7.6f, 23.5f), 24.4f, 2.2f, 2.0f, yawRad, Color(0xFFCBD5E1), Color.White, depthBias = CAR_TRIM_BIAS, rollRad = rollRad)
    // Recessed grille frame + 3 horizontal chrome slats
    emitBox3D(pt(0f, 10.0f, 23.0f), 12.2f, 3.0f, 1.1f, yawRad, Color(0xFF0F172A), Color(0xFF1E293B), depthBias = CAR_TRIM_BIAS, rollRad = rollRad)
    listOf(9.1f, 10.0f, 10.9f).forEach { gy ->
        emitBox3D(pt(0f, gy, 23.5f), 11.2f, 0.45f, 0.5f, yawRad, Color(0xFFE2E8F0), Color.White, depthBias = CAR_GLASS_BIAS, rollRad = rollRad)
    }
    listOf(-8.2f, 8.2f).forEach { hx ->
        val hlPos = pt(hx, 11.2f, 23.1f)
        emitDomeOrSphere3D(hlPos, 2.5f, 1.9f, 1.4f, yawRad, Color(0xFFFEF9C3), rings = 2, sectors = 6, ambient = 0.90f, depthBias = CAR_TRIM_BIAS)
        emitBloomHalo3D(hlPos, 10.0f, Color(0xFFFEF08A), alpha = 0.40f, depthBias = CAR_HALO_BIAS)
    }

    // Left & Right Side Doors, Aero Mirrors, Chrome Handles
    listOf(-12.0f, 12.0f).forEach { dx ->
        emitBox3D(
            center = pt(dx, 12.0f, -1.8f),
            sizeX = 3.2f,
            sizeY = 7.2f,
            sizeZ = 19.4f,
            yawRad = yawRad,
            baseColor = carColor.primaryColor,
            topColor = carColor.accentColor,
            depthBias = CAR_DEPTH_BIAS,
            rollRad = rollRad
        )
        val mirrorSign = if (dx > 0f) 2.3f else -2.3f
        emitBox3D(pt(dx + mirrorSign, 15.9f, 6.2f), 2.3f, 1.6f, 2.2f, yawRad, Color(0xFFE2E8F0), Color.White, depthBias = CAR_TRIM_BIAS, rollRad = rollRad)
        emitBox3D(pt(dx + if (dx > 0f) 1.7f else -1.7f, 13.8f, -1.6f), 0.7f, 0.9f, 3.2f, yawRad, Color(0xFFF1F5F9), Color.White, depthBias = CAR_TRIM_BIAS, rollRad = rollRad)
    }

    // Swept Rear Trunk Deck (-Z), Spoiler Lip, Dual Chrome Exhausts & Ruby Taillights w/ Bloom
    emitBox3D(
        center = pt(0f, 12.4f, -16.8f),
        sizeX = 25.8f,
        sizeY = 7.8f,
        sizeZ = 10.8f,
        yawRad = yawRad,
        baseColor = carColor.primaryColor,
        topColor = carColor.accentColor,
        depthBias = CAR_DEPTH_BIAS,
        rollRad = rollRad
    )
    emitBox3D(pt(0f, 16.7f, -20.8f), 23.8f, 1.4f, 2.6f, yawRad, carColor.darkShade, carColor.accentColor, depthBias = CAR_TRIM_BIAS, rollRad = rollRad)
    emitBox3D(pt(0f, 7.8f, -23.0f), 24.4f, 2.4f, 2.0f, yawRad, Color(0xFFCBD5E1), Color.White, depthBias = CAR_TRIM_BIAS, rollRad = rollRad)
    // Dual chrome exhaust tips
    listOf(-6.4f, 6.4f).forEach { ex ->
        emitCylinder3D(pt(ex, 6.0f, -23.4f), 1.4f, 1.4f, 1.8f, yawRad, sides = 6, baseColor = Color(0xFFCBD5E1), topColor = Color.White, depthBias = CAR_TRIM_BIAS)
    }
    listOf(-8.2f, 8.2f).forEach { tx ->
        val tlPos = pt(tx, 12.4f, -22.2f)
        emitBox3D(tlPos, 5.0f, 2.6f, 1.3f, yawRad, Color(0xFFF43F5E), Color(0xFFFDA4AF), depthBias = CAR_TRIM_BIAS, rollRad = rollRad)
        emitBloomHalo3D(tlPos, 8.0f, Color(0xFFFB7185), alpha = 0.30f, depthBias = CAR_HALO_BIAS)
    }

    // 3. Two-Tone Plush Leather Interior Cabin, Center Console, Dashboard & Turning Steering Wheel
    emitBox3D(pt(0f, 9.8f, -2.0f), 20.6f, 2.0f, 19.0f, yawRad, Color(0xFF1E293B), Color(0xFF334155), depthBias = CAR_DEPTH_BIAS, rollRad = rollRad)
    // Center console divider
    emitBox3D(pt(0f, 11.4f, -0.5f), 2.2f, 2.6f, 11.5f, yawRad, Color(0xFF334155), Color(0xFF475569), depthBias = CAR_DEPTH_BIAS, rollRad = rollRad)
    // Cream-leather bolsters + warm tan seat backs
    emitBox3D(pt(-5.0f, 11.4f, 1.5f), 7.4f, 2.8f, 6.6f, yawRad, Color(0xFFFEF3C7), Color(0xFFFFFBEB), depthBias = CAR_DEPTH_BIAS, rollRad = rollRad)
    emitBox3D(pt(5.0f, 11.4f, 1.5f), 7.4f, 2.8f, 6.6f, yawRad, Color(0xFFFEF3C7), Color(0xFFFFFBEB), depthBias = CAR_DEPTH_BIAS, rollRad = rollRad)
    emitBox3D(pt(-5.0f, 13.8f, -2.0f), 6.8f, 4.4f, 2.0f, yawRad, Color(0xFFFDE68A), Color(0xFFFEF3C7), depthBias = CAR_DEPTH_BIAS, rollRad = rollRad)
    emitBox3D(pt(5.0f, 13.8f, -2.0f), 6.8f, 4.4f, 2.0f, yawRad, Color(0xFFFDE68A), Color(0xFFFEF3C7), depthBias = CAR_DEPTH_BIAS, rollRad = rollRad)
    emitBox3D(pt(0f, 11.6f, -7.8f), 18.8f, 3.2f, 6.8f, yawRad, Color(0xFFFDE68A), Color(0xFFFEF3C7), depthBias = CAR_DEPTH_BIAS, rollRad = rollRad)

    // Backseat empty peg sockets
    listOf(-5.6f, 0f, 5.6f).forEach { sx ->
        emitCylinder3D(
            baseCenter = pt(sx, 13.1f, -7.8f),
            bottomRadius = 1.3f,
            topRadius = 1.3f,
            height = 0.7f,
            sides = 6,
            baseColor = Color(0xFF94A3B8),
            topColor = Color(0xFF64748B),
            depthBias = CAR_TRIM_BIAS
        )
    }

    // Dashboard cowl + Glowing cyan instrument screen + Steering wheel rotated with steerRad
    emitBox3D(pt(0f, 16.0f, 6.6f), 18.6f, 2.8f, 2.2f, yawRad, Color(0xFF0F172A), Color(0xFF1E293B), depthBias = CAR_TRIM_BIAS, rollRad = rollRad)
    emitBox3D(pt(-5.0f, 16.7f, 5.5f), 4.6f, 1.8f, 0.7f, yawRad, Color(0xFF38BDF8), Color(0xFFBAE6FD), depthBias = CAR_GLASS_BIAS, rollRad = rollRad)
    emitCylinder3D(
        baseCenter = pt(-5.0f, 15.8f, 4.8f),
        bottomRadius = 2.6f,
        topRadius = 2.6f,
        height = 1.0f,
        yawRad = yawRad + steerRad * 2.2f,
        sides = 8,
        baseColor = Color(0xFF0F172A),
        topColor = Color(0xFFCBD5E1),
        depthBias = CAR_TRIM_BIAS
    )

    // 4. Animated 3D Driver Figure (Front-Left Seat)
    val idlePhase = playerSeed * 1.35f
    val headIdleYaw = sin(animTimeSec * 2.1f + idlePhase) * 0.16f + steerRad * 0.45f
    val armBob = sin(animTimeSec * 3.0f + idlePhase) * 0.9f
    emitPersonPeg3D(
        basePos = pt(-5.0f, 12.8f, 1.2f),
        yawRad = yawRad,
        headYawOffset = headIdleYaw,
        armBob = armBob,
        shirtColor = if (gender == DriverGender.FEMALE) Color(0xFFEC4899) else Color(0xFF2563EB),
        skinColor = skin.toneColor,
        hairColor = hair.hairColor,
        isFemale = gender == DriverGender.FEMALE,
        isSpiky = hair == HairStyle.SPIKY,
        scale = 1.0f
    )

    // 5. Animated 3D Spouse Peg (Front-Right Seat when Married)
    if (player.married) {
        val spouseFemale = gender != DriverGender.FEMALE
        emitPersonPeg3D(
            basePos = pt(5.0f, 12.8f, 1.2f),
            yawRad = yawRad,
            headYawOffset = -sin(animTimeSec * 1.9f + idlePhase) * 0.14f,
            armBob = sin(animTimeSec * 2.7f + 1.0f) * 0.7f,
            shirtColor = if (spouseFemale) Color(0xFFEC4899) else Color(0xFF2563EB),
            skinColor = skin.toneColor,
            hairColor = HairStyle.BOB.hairColor,
            isFemale = spouseFemale,
            isSpiky = false,
            scale = 0.96f
        )
    }

    // 6. 3D Backseat Kid & Pet Dog/Cat Pegs
    val visualKids = player.kidsCount.coerceAtMost(4)
    val totalBackPegs = visualKids + (if (player.hasPet) 1 else 0)
    if (totalBackPegs > 0) {
        val kidColors = listOf(
            Color(0xFF38BDF8),
            Color(0xFFF472B6),
            Color(0xFFA78BFA),
            Color(0xFF34D399)
        )
        val span = 12.4f
        val startX = -span * 0.5f
        for (i in 0 until totalBackPegs) {
            val lx = if (totalBackPegs == 1) 0f else startX + (span * i / (totalBackPegs - 1).toFloat())
            val pegPos = pt(lx, 13.3f, -7.8f)
            if (player.hasPet && i == totalBackPegs - 1) {
                emitPetPeg3D(
                    basePos = pegPos,
                    yawRad = yawRad,
                    isCat = player.petType.equals("CAT", ignoreCase = true),
                    animTimeSec = animTimeSec
                )
            } else {
                emitPersonPeg3D(
                    basePos = pegPos,
                    yawRad = yawRad,
                    headYawOffset = sin(animTimeSec * 2.5f + i) * 0.14f,
                    armBob = sin(animTimeSec * 3.4f + i) * 0.6f,
                    shirtColor = kidColors[i % kidColors.size],
                    skinColor = skin.toneColor,
                    hairColor = kidColors[i % kidColors.size],
                    isFemale = i % 2 == 1,
                    isSpiky = false,
                    scale = 0.72f
                )
            }
        }
    }

    // 7. Chrome A-Pillars & Angled Tinted Sky-Blue 3D Windshield + Glass Reflection Sheen
    val wbl = pt(-10.8f, 15.6f, 7.6f)
    val wbr = pt(10.8f, 15.6f, 7.6f)
    val wtr = pt(9.4f, 23.0f, 4.0f)
    val wtl = pt(-9.4f, 23.0f, 4.0f)
    // Chrome windshield A-pillars + top header frame
    emitBox3D(pt(-10.2f, 19.3f, 5.8f), 1.2f, 7.6f, 1.3f, yawRad, Color(0xFFCBD5E1), Color.White, depthBias = CAR_GLASS_BIAS, rollRad = rollRad)
    emitBox3D(pt(10.2f, 19.3f, 5.8f), 1.2f, 7.6f, 1.3f, yawRad, Color(0xFFCBD5E1), Color.White, depthBias = CAR_GLASS_BIAS, rollRad = rollRad)
    emitBox3D(pt(0f, 23.0f, 4.0f), 19.6f, 1.1f, 1.2f, yawRad, Color(0xFFE2E8F0), Color.White, depthBias = CAR_GLASS_BIAS, rollRad = rollRad)
    emitQuad(
        wbl, wbr, wtr, wtl,
        fillArgb = Color(0x8ABAE6FD).toArgb(),
        strokeArgb = Color(0xFFE2E8F0).toArgb(),
        strokeWidth = 2.0f,
        depthBias = CAR_GLASS_BIAS
    )
    // Specular glass highlight stripe
    emitQuad(
        pt(-6.0f, 16.0f, 7.4f),
        pt(-3.2f, 16.0f, 7.4f),
        pt(-1.0f, 22.5f, 4.2f),
        pt(-3.8f, 22.5f, 4.2f),
        fillArgb = Color(0x55FFFFFF).toArgb(),
        depthBias = CAR_HALO_BIAS
    )
}

private fun Scene3DCollector.emitPersonPeg3D(
    basePos: Vec3,
    yawRad: Float,
    headYawOffset: Float,
    armBob: Float,
    shirtColor: Color,
    skinColor: Color,
    hairColor: Color,
    isFemale: Boolean,
    isSpiky: Boolean,
    scale: Float
) {
    val headYaw = yawRad + headYawOffset
    val cosY = cos(yawRad)
    val sinY = sin(yawRad)

    emitCylinder3D(
        baseCenter = basePos,
        bottomRadius = 3.2f * scale,
        topRadius = 2.8f * scale,
        height = 7.4f * scale,
        yawRad = yawRad,
        sides = 8,
        baseColor = shirtColor,
        topColor = shirtColor,
        depthBias = CAR_TRIM_BIAS
    )
    listOf(-3.3f to armBob, 3.3f to -armBob * 0.6f).forEach { (ax, bob) ->
        val armX = basePos.x + ax * scale * cosY + 1.1f * scale * sinY
        val armZ = basePos.z - ax * scale * sinY + 1.1f * scale * cosY
        emitCylinder3D(
            baseCenter = Vec3(armX, basePos.y + (3.2f + bob) * scale, armZ),
            bottomRadius = 1.05f * scale,
            topRadius = 1.15f * scale,
            height = 3.8f * scale,
            yawRad = yawRad,
            sides = 6,
            baseColor = shirtColor,
            topColor = skinColor,
            depthBias = CAR_TRIM_BIAS
        )
    }

    val headCenter = Vec3(basePos.x, basePos.y + 10.2f * scale, basePos.z)
    emitDomeOrSphere3D(
        center = headCenter,
        rx = 2.9f * scale,
        ry = 3.0f * scale,
        rz = 2.9f * scale,
        yawRad = headYaw,
        color = skinColor,
        rings = 3,
        sectors = 8,
        depthBias = CAR_TRIM_BIAS
    )

    emitDomeOrSphere3D(
        center = Vec3(basePos.x, basePos.y + 11.4f * scale, basePos.z - 0.3f * scale * cos(headYaw)),
        rx = 3.1f * scale,
        ry = 2.2f * scale,
        rz = 3.1f * scale,
        yawRad = headYaw,
        color = hairColor,
        rings = 2,
        sectors = 8,
        depthBias = CAR_TRIM_BIAS
    )

    if (isFemale) {
        val cosH = cos(headYaw)
        val sinH = sin(headYaw)
        val backZ = basePos.z - 2.4f * scale * cosH
        val backX = basePos.x - 2.4f * scale * sinH
        emitCylinder3D(
            baseCenter = Vec3(backX, basePos.y + 6.2f * scale, backZ),
            bottomRadius = 2.8f * scale,
            topRadius = 2.3f * scale,
            height = 5.4f * scale,
            yawRad = headYaw,
            sides = 6,
            baseColor = hairColor,
            topColor = hairColor,
            depthBias = CAR_TRIM_BIAS
        )
    } else if (isSpiky) {
        emitPyramidRoof3D(
            baseCenter = Vec3(basePos.x, basePos.y + 12.8f * scale, basePos.z),
            sizeX = 4.4f * scale,
            height = 3.4f * scale,
            sizeZ = 4.4f * scale,
            yawRad = headYaw,
            roofColor = hairColor,
            strokeColor = null,
            depthBias = CAR_TRIM_BIAS
        )
    }
}

private fun Scene3DCollector.emitPetPeg3D(
    basePos: Vec3,
    yawRad: Float,
    isCat: Boolean,
    animTimeSec: Float
) {
    val cosY = cos(yawRad)
    val sinY = sin(yawRad)
    fun offsetPt(lx: Float, ly: Float, lz: Float) = Vec3(
        basePos.x + lx * cosY + lz * sinY,
        basePos.y + ly,
        basePos.z - lx * sinY + lz * cosY
    )

    if (isCat) {
        val furBody = Color(0xFFFB923C)
        val furLight = Color(0xFFFED7AA)
        val tailWag = sin(animTimeSec * 4.5f) * 1.4f
        emitCylinder3D(offsetPt(0f, 0f, 0f), 2.3f, 2.0f, 4.6f, yawRad, 8, furBody, furLight, depthBias = CAR_TRIM_BIAS)
        emitDomeOrSphere3D(offsetPt(0f, 6.2f, 0.4f), 2.4f, 2.2f, 2.4f, yawRad, furLight, rings = 2, sectors = 8, depthBias = CAR_TRIM_BIAS)
        emitPyramidRoof3D(offsetPt(-1.4f, 8.0f, 0.3f), 1.6f, 2.2f, 1.6f, yawRad, Color(0xFFEA580C), depthBias = CAR_TRIM_BIAS)
        emitPyramidRoof3D(offsetPt(1.4f, 8.0f, 0.3f), 1.6f, 2.2f, 1.6f, yawRad, Color(0xFFEA580C), depthBias = CAR_TRIM_BIAS)
        emitBox3D(offsetPt(0f, 6.0f, 2.5f), 1.0f, 0.8f, 0.7f, yawRad, Color(0xFFF472B6), depthBias = CAR_TRIM_BIAS)
        emitCylinder3D(offsetPt(tailWag * 0.5f, 2.0f, -2.5f), 0.7f, 0.5f, 4.4f, yawRad, 6, furBody, furLight, depthBias = CAR_TRIM_BIAS)
    } else {
        val furBody = Color(0xFFF59E0B)
        val furLight = Color(0xFFFDE68A)
        val tailWag = sin(animTimeSec * 7.8f) * 1.8f
        emitCylinder3D(offsetPt(0f, 0f, 0f), 2.5f, 2.2f, 4.8f, yawRad, 8, furBody, furLight, depthBias = CAR_TRIM_BIAS)
        emitCylinder3D(offsetPt(0f, 4.5f, 0.1f), 2.3f, 2.3f, 0.9f, yawRad, 8, Color(0xFFEF4444), Color(0xFFF87171), depthBias = CAR_TRIM_BIAS)
        emitDomeOrSphere3D(offsetPt(0f, 6.6f, 0.5f), 2.6f, 2.4f, 2.6f, yawRad, furLight, rings = 2, sectors = 8, depthBias = CAR_TRIM_BIAS)
        emitBox3D(offsetPt(-2.6f, 5.8f, 0.3f), 1.2f, 3.4f, 2.0f, yawRad, Color(0xFFB45309), depthBias = CAR_TRIM_BIAS)
        emitBox3D(offsetPt(2.6f, 5.8f, 0.3f), 1.2f, 3.4f, 2.0f, yawRad, Color(0xFFB45309), depthBias = CAR_TRIM_BIAS)
        emitBox3D(offsetPt(0f, 6.0f, 2.8f), 1.8f, 1.4f, 1.2f, yawRad, Color(0xFF1E293B), depthBias = CAR_TRIM_BIAS)
        emitCylinder3D(offsetPt(tailWag * 0.6f, 2.2f, -2.6f), 0.8f, 0.6f, 3.6f, yawRad, 6, furBody, furLight, depthBias = CAR_TRIM_BIAS)
    }
}

fun projectCarBadgeOffset(
    camera: Camera3D,
    worldPos: Vec3,
    bounceY: Float,
    halfW: Float,
    halfH: Float
): Offset? {
    val out = FloatArray(4)
    val anchor = Vec3(worldPos.x, worldPos.y + 34f + bounceY, worldPos.z)
    if (!camera.projectInto(anchor, halfW, halfH, out)) return null
    val sx = out[0]
    val sy = out[1]
    if (sx < -80f || sx > halfW * 2f + 80f || sy < -80f || sy > halfH * 2f + 80f) return null
    return Offset(sx, sy)
}

fun projectFloatingPopupOffset(
    camera: Camera3D,
    worldPos: Vec3,
    liftY: Float,
    halfW: Float,
    halfH: Float
): Offset? {
    val out = FloatArray(4)
    val anchor = Vec3(worldPos.x, worldPos.y + liftY, worldPos.z)
    if (!camera.projectInto(anchor, halfW, halfH, out)) return null
    val sx = out[0]
    val sy = out[1]
    if (sx < -100f || sx > halfW * 2f + 100f || sy < -100f || sy > halfH * 2f + 100f) return null
    return Offset(sx, sy)
}
