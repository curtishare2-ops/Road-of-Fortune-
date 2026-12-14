package com.example.ui.threed

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.model.DriverGender
import com.example.model.HairStyle
import com.example.model.PlayerState
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

fun Scene3DCollector.emitCar3D(
    worldPos: Vec3,
    yawRad: Float,
    player: PlayerState,
    wheelSpinRad: Float,
    bounceY: Float,
    isHighlighted: Boolean,
    rollRad: Float = 0f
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
    emitShadow3D(worldPos.x + 5f, worldPos.y + 1.0f, worldPos.z + 5f, 22f, 26f, alpha = 0.28f)

    // Golden spotlight ring underneath active player's car
    if (isHighlighted) {
        emitOctagonPrism3D(
            center = Vec3(worldPos.x, worldPos.y + 1.5f, worldPos.z),
            radius = 31f,
            height = 2.0f,
            topColor = Color(0xFFFACC15),
            sideColor = Color(0xFFEAB308),
            rimColor = Color.White,
            rimStrokeWidth = 2.2f
        )
    }

    // 1. Four Rotating 3D Wheels + Chrome Hubcaps
    val wheelOffsets = listOf(
        -15.2f to 13.5f,
        15.2f to 13.5f,
        -15.2f to -13.5f,
        15.2f to -13.5f
    )
    val spokeShiftZ = sin(wheelSpinRad) * 2.4f
    val spokeShiftY = abs(cos(wheelSpinRad)) * 1.6f
    wheelOffsets.forEach { (wx, wz) ->
        emitBox3D(
            center = pt(wx, 6.2f, wz),
            sizeX = 4.4f,
            sizeY = 10.2f,
            sizeZ = 10.2f,
            yawRad = yawRad,
            baseColor = Color(0xFF0F172A),
            topColor = Color(0xFF1E293B),
            strokeColor = Color(0xFF334155),
            strokeWidth = 0.8f
        )
        val sideSign = if (wx > 0f) 2.3f else -2.3f
        emitBox3D(
            center = pt(wx + sideSign, 6.2f + spokeShiftY, wz + spokeShiftZ),
            sizeX = 1.0f,
            sizeY = 4.6f,
            sizeZ = 4.6f,
            yawRad = yawRad,
            baseColor = Color(0xFFF8FAFC),
            topColor = Color.White
        )
    }

    // 2. Glossy Clearcoat 3D Convertible Chassis (with subtle cornering rollRad)
    emitBox3D(
        center = pt(0f, 7.6f, 0f),
        sizeX = 27.5f,
        sizeY = 4.6f,
        sizeZ = 43.0f,
        yawRad = yawRad,
        baseColor = carColor.darkShade,
        topColor = carColor.primaryColor,
        strokeColor = Color.White.copy(alpha = 0.40f),
        strokeWidth = 0.9f,
        rollRad = rollRad
    )

    // Front Hood (+Z) + Clearcoat Specular Reflection Strip
    emitBox3D(
        center = pt(0f, 12.2f, 14.5f),
        sizeX = 26.8f,
        sizeY = 7.4f,
        sizeZ = 14.0f,
        yawRad = yawRad,
        baseColor = carColor.primaryColor,
        topColor = carColor.accentColor,
        strokeColor = Color.White.copy(alpha = 0.65f),
        strokeWidth = 1.1f,
        rollRad = rollRad
    )
    emitBox3D(
        center = pt(-3.4f, 16.2f, 14.8f),
        sizeX = 2.4f,
        sizeY = 0.8f,
        sizeZ = 11.8f,
        yawRad = yawRad,
        baseColor = Color.White,
        topColor = Color.White,
        rollRad = rollRad
    )
    emitBox3D(
        center = pt(3.4f, 16.2f, 14.8f),
        sizeX = 2.4f,
        sizeY = 0.8f,
        sizeZ = 11.8f,
        yawRad = yawRad,
        baseColor = Color.White,
        topColor = Color.White,
        rollRad = rollRad
    )
    // Glossy Clearcoat Edge Trim along Hood & Trunk
    emitBox3D(
        center = pt(-11.2f, 16.2f, 14.5f),
        sizeX = 1.6f,
        sizeY = 0.6f,
        sizeZ = 12.0f,
        yawRad = yawRad,
        baseColor = Color.White.copy(alpha = 0.78f),
        topColor = Color.White,
        rollRad = rollRad
    )

    // Chrome Grille + Glowing Headlights (+Z front bumper)
    emitBox3D(pt(0f, 9.8f, 21.8f), 11.0f, 3.0f, 1.2f, yawRad, Color(0xFFE2E8F0), Color.White, rollRad = rollRad)
    emitBox3D(pt(-8.5f, 11.4f, 21.8f), 4.6f, 3.0f, 1.4f, yawRad, Color(0xFFFEF08A), Color(0xFFFEF9C3), rollRad = rollRad)
    emitBox3D(pt(8.5f, 11.4f, 21.8f), 4.6f, 3.0f, 1.4f, yawRad, Color(0xFFFEF08A), Color(0xFFFEF9C3), rollRad = rollRad)

    // Left & Right Side Doors
    emitBox3D(
        center = pt(-11.8f, 12.2f, -1.8f),
        sizeX = 3.4f,
        sizeY = 7.4f,
        sizeZ = 19.0f,
        yawRad = yawRad,
        baseColor = carColor.primaryColor,
        topColor = carColor.accentColor,
        strokeColor = Color.White.copy(alpha = 0.60f),
        strokeWidth = 0.9f,
        rollRad = rollRad
    )
    emitBox3D(
        center = pt(11.8f, 12.2f, -1.8f),
        sizeX = 3.4f,
        sizeY = 7.4f,
        sizeZ = 19.0f,
        yawRad = yawRad,
        baseColor = carColor.primaryColor,
        topColor = carColor.accentColor,
        strokeColor = Color.White.copy(alpha = 0.60f),
        strokeWidth = 0.9f,
        rollRad = rollRad
    )

    // Rear Trunk Deck (-Z) + Clearcoat Specular Highlight
    emitBox3D(
        center = pt(0f, 12.5f, -16.4f),
        sizeX = 26.8f,
        sizeY = 8.0f,
        sizeZ = 10.2f,
        yawRad = yawRad,
        baseColor = carColor.primaryColor,
        topColor = carColor.accentColor,
        strokeColor = Color.White.copy(alpha = 0.65f),
        strokeWidth = 1.1f,
        rollRad = rollRad
    )
    emitBox3D(
        center = pt(0f, 16.7f, -16.4f),
        sizeX = 16.0f,
        sizeY = 0.5f,
        sizeZ = 3.0f,
        yawRad = yawRad,
        baseColor = Color.White.copy(alpha = 0.72f),
        topColor = Color.White,
        rollRad = rollRad
    )
    // Ruby Taillights
    emitBox3D(pt(-8.4f, 12.6f, -21.7f), 5.0f, 2.8f, 1.2f, yawRad, Color(0xFFFDA4AF), Color(0xFFFECDD3), rollRad = rollRad)
    emitBox3D(pt(8.4f, 12.6f, -21.7f), 5.0f, 2.8f, 1.2f, yawRad, Color(0xFFFDA4AF), Color(0xFFFECDD3), rollRad = rollRad)

    // 3. Open Cabin Interior + Empty Backseat Peg Sockets
    emitBox3D(
        center = pt(0f, 9.8f, -2.0f),
        sizeX = 20.4f,
        sizeY = 2.0f,
        sizeZ = 18.8f,
        yawRad = yawRad,
        baseColor = Color(0xFF334155),
        topColor = Color(0xFF475569),
        rollRad = rollRad
    )
    emitBox3D(pt(-5.0f, 11.4f, 1.5f), 7.4f, 2.8f, 6.6f, yawRad, Color(0xFFFEF3C7), Color(0xFFFFFBEB), rollRad = rollRad)
    emitBox3D(pt(5.0f, 11.4f, 1.5f), 7.4f, 2.8f, 6.6f, yawRad, Color(0xFFFEF3C7), Color(0xFFFFFBEB), rollRad = rollRad)
    emitBox3D(pt(0f, 11.6f, -7.8f), 18.8f, 3.2f, 6.8f, yawRad, Color(0xFFFDE68A), Color(0xFFFEF3C7), rollRad = rollRad)

    listOf(-5.6f, 0f, 5.6f).forEach { sx ->
        emitBox3D(
            center = pt(sx, 13.5f, -7.8f),
            sizeX = 2.4f,
            sizeY = 0.7f,
            sizeZ = 2.4f,
            yawRad = yawRad,
            baseColor = Color(0xFF94A3B8),
            topColor = Color(0xFF64748B),
            rollRad = rollRad
        )
    }

    emitBox3D(pt(-5.0f, 16.5f, 6.4f), 5.0f, 3.0f, 1.6f, yawRad, Color(0xFF1E293B), Color(0xFF334155), rollRad = rollRad)

    // 4. 3D Driver Figure (Front-Left Seat)
    emitPersonPeg3D(
        basePos = pt(-5.0f, 13.0f, 1.2f),
        yawRad = yawRad,
        shirtColor = if (gender == DriverGender.FEMALE) Color(0xFFEC4899) else Color(0xFF2563EB),
        skinColor = skin.toneColor,
        hairColor = hair.hairColor,
        isFemale = gender == DriverGender.FEMALE,
        isSpiky = hair == HairStyle.SPIKY,
        scale = 1.0f
    )

    // 5. 3D Spouse Peg (Front-Right Seat when Married)
    if (player.married) {
        val spouseFemale = gender != DriverGender.FEMALE
        emitPersonPeg3D(
            basePos = pt(5.0f, 13.0f, 1.2f),
            yawRad = yawRad,
            shirtColor = if (spouseFemale) Color(0xFFEC4899) else Color(0xFF2563EB),
            skinColor = skin.toneColor,
            hairColor = HairStyle.BOB.hairColor,
            isFemale = spouseFemale,
            isSpiky = false,
            scale = 0.96f
        )
    }

    // 6. 3D Backseat Kid & Pet Pegs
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
            val pegPos = pt(lx, 13.4f, -7.8f)
            if (player.hasPet && i == totalBackPegs - 1) {
                emitPetPeg3D(pegPos, yawRad)
            } else {
                emitPersonPeg3D(
                    basePos = pegPos,
                    yawRad = yawRad,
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

    // 7. Angled Translucent Sky-Blue 3D Windshield
    val wbl = pt(-10.8f, 15.8f, 7.6f)
    val wbr = pt(10.8f, 15.8f, 7.6f)
    val wtr = pt(9.4f, 22.8f, 4.2f)
    val wtl = pt(-9.4f, 22.8f, 4.2f)
    emitQuad(
        wbl, wbr, wtr, wtl,
        fillArgb = Color(0x99BAE6FD).toArgb(),
        strokeArgb = Color.White.toArgb(),
        strokeWidth = 2.0f,
        depthBias = -1.5f
    )
}

private fun Scene3DCollector.emitPersonPeg3D(
    basePos: Vec3,
    yawRad: Float,
    shirtColor: Color,
    skinColor: Color,
    hairColor: Color,
    isFemale: Boolean,
    isSpiky: Boolean,
    scale: Float
) {
    emitBox3D(
        center = Vec3(basePos.x, basePos.y + 3.6f * scale, basePos.z),
        sizeX = 6.2f * scale,
        sizeY = 7.2f * scale,
        sizeZ = 4.8f * scale,
        yawRad = yawRad,
        baseColor = shirtColor,
        topColor = shirtColor,
        strokeColor = Color.White.copy(alpha = 0.45f),
        strokeWidth = 0.8f
    )
    emitBox3D(
        center = Vec3(basePos.x, basePos.y + 9.6f * scale, basePos.z),
        sizeX = 5.4f * scale,
        sizeY = 5.4f * scale,
        sizeZ = 5.4f * scale,
        yawRad = yawRad,
        baseColor = skinColor,
        topColor = skinColor,
        strokeColor = Color(0x300F172A),
        strokeWidth = 0.6f
    )
    emitBox3D(
        center = Vec3(basePos.x, basePos.y + 12.7f * scale, basePos.z),
        sizeX = 5.8f * scale,
        sizeY = 2.0f * scale,
        sizeZ = 5.8f * scale,
        yawRad = yawRad,
        baseColor = hairColor,
        topColor = hairColor
    )
    if (isFemale) {
        val cosY = cos(yawRad)
        val sinY = sin(yawRad)
        val backZ = basePos.z - 2.6f * scale * cosY
        val backX = basePos.x - 2.6f * scale * sinY
        emitBox3D(
            center = Vec3(backX, basePos.y + 9.0f * scale, backZ),
            sizeX = 6.2f * scale,
            sizeY = 5.8f * scale,
            sizeZ = 2.2f * scale,
            yawRad = yawRad,
            baseColor = hairColor,
            topColor = hairColor
        )
    } else if (isSpiky) {
        emitPyramidRoof3D(
            baseCenter = Vec3(basePos.x, basePos.y + 13.7f * scale, basePos.z),
            sizeX = 4.6f * scale,
            height = 3.2f * scale,
            sizeZ = 4.6f * scale,
            yawRad = yawRad,
            roofColor = hairColor,
            strokeColor = null
        )
    }
}

private fun Scene3DCollector.emitPetPeg3D(
    basePos: Vec3,
    yawRad: Float
) {
    val cosY = cos(yawRad)
    val sinY = sin(yawRad)
    fun offsetPt(lx: Float, ly: Float, lz: Float) = Vec3(
        basePos.x + lx * cosY + lz * sinY,
        basePos.y + ly,
        basePos.z - lx * sinY + lz * cosY
    )

    emitBox3D(offsetPt(0f, 2.5f, 0f), 4.6f, 5.0f, 4.4f, yawRad, Color(0xFFF59E0B), Color(0xFFFBBF24))
    emitBox3D(offsetPt(0f, 6.4f, 0.4f), 4.8f, 4.4f, 4.6f, yawRad, Color(0xFFFBBF24), Color(0xFFFDE68A))
    emitBox3D(offsetPt(-2.6f, 6.0f, 0.2f), 1.4f, 3.6f, 2.2f, yawRad, Color(0xFFB45309))
    emitBox3D(offsetPt(2.6f, 6.0f, 0.2f), 1.4f, 3.6f, 2.2f, yawRad, Color(0xFFB45309))
    emitBox3D(offsetPt(0f, 5.8f, 2.8f), 1.8f, 1.4f, 1.2f, yawRad, Color(0xFF1E293B))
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
