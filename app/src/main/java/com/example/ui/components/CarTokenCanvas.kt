package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.CarColor
import com.example.model.DriverGender
import com.example.model.HairStyle
import com.example.model.PlayerState
import com.example.model.SkinTone

@Composable
fun CarTokenCanvas(
    player: PlayerState,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    rotationDegrees: Float = 0f,
    isHighlighted: Boolean = false
) {
    CarTokenGraphic(
        carColor = player.carColorEnum,
        driverGender = player.driverGenderEnum,
        hairStyle = player.hairStyleEnum,
        skinTone = player.skinToneEnum,
        married = player.married,
        kidsCount = player.kidsCount,
        hasPet = player.hasPet,
        modifier = modifier.size(size),
        rotationDegrees = rotationDegrees,
        isHighlighted = isHighlighted
    )
}

@Composable
fun CarTokenGraphic(
    carColor: CarColor,
    driverGender: DriverGender,
    hairStyle: HairStyle,
    skinTone: SkinTone,
    married: Boolean,
    kidsCount: Int,
    hasPet: Boolean,
    modifier: Modifier = Modifier,
    rotationDegrees: Float = 0f,
    isHighlighted: Boolean = false
) {
    Canvas(modifier = modifier) {
        val w = this.size.width
        val h = this.size.height

        if (isHighlighted) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFACC15).copy(alpha = 0.60f),
                        carColor.accentColor.copy(alpha = 0.25f),
                        Color.Transparent
                    )
                ),
                radius = minOf(w, h) * 0.52f,
                center = Offset(w / 2f, h / 2f)
            )
            drawCircle(
                color = Color.White,
                radius = minOf(w, h) * 0.46f,
                center = Offset(w / 2f, h / 2f),
                style = Stroke(width = w * 0.032f)
            )
        }

        rotate(degrees = rotationDegrees, pivot = Offset(w / 2f, h / 2f)) {
            val carLeft = w * 0.19f
            val carTop = h * 0.10f
            val carW = w * 0.62f
            val carH = h * 0.82f

            // Soft Elevated Shadow
            drawRoundRect(
                color = Color(0x360F172A),
                topLeft = Offset(carLeft + w * 0.03f, carTop + h * 0.05f),
                size = Size(carW, carH),
                cornerRadius = CornerRadius(carW * 0.34f, carW * 0.34f)
            )

            // Modern Rounded Wheels & Chrome Rims
            val wheelW = w * 0.10f
            val wheelH = h * 0.17f
            val wheelPositions = listOf(
                Offset(carLeft - wheelW * 0.42f, carTop + carH * 0.14f),
                Offset(carLeft + carW - wheelW * 0.58f, carTop + carH * 0.14f),
                Offset(carLeft - wheelW * 0.42f, carTop + carH * 0.68f),
                Offset(carLeft + carW - wheelW * 0.58f, carTop + carH * 0.68f)
            )
            wheelPositions.forEach { pos ->
                drawRoundRect(
                    color = Color(0xFF1E293B),
                    topLeft = pos,
                    size = Size(wheelW, wheelH),
                    cornerRadius = CornerRadius(wheelW * 0.42f, wheelW * 0.42f)
                )
                drawRoundRect(
                    color = Color(0xFFF1F5F9),
                    topLeft = Offset(pos.x + wheelW * 0.25f, pos.y + wheelH * 0.28f),
                    size = Size(wheelW * 0.50f, wheelH * 0.44f),
                    cornerRadius = CornerRadius(wheelW * 0.22f, wheelW * 0.22f)
                )
            }

            // 3D Lower Body Rim
            drawRoundRect(
                color = carColor.darkShade,
                topLeft = Offset(carLeft, carTop + h * 0.028f),
                size = Size(carW, carH),
                cornerRadius = CornerRadius(carW * 0.34f, carW * 0.34f)
            )

            // Glossy Candy-Coat Upper Shell
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(carColor.accentColor, carColor.primaryColor, carColor.darkShade),
                    startY = carTop,
                    endY = carTop + carH
                ),
                topLeft = Offset(carLeft, carTop),
                size = Size(carW, carH - h * 0.02f),
                cornerRadius = CornerRadius(carW * 0.34f, carW * 0.34f)
            )

            // Crisp Specular Rim Outline
            val rimInset = w * 0.014f
            drawRoundRect(
                color = Color.White.copy(alpha = 0.62f),
                topLeft = Offset(carLeft + rimInset, carTop + rimInset),
                size = Size(carW - rimInset * 2f, carH - h * 0.02f - rimInset * 2f),
                cornerRadius = CornerRadius(carW * 0.33f, carW * 0.33f),
                style = Stroke(width = w * 0.018f)
            )

            // Twin Sporty Hood Stripes
            drawRoundRect(
                color = Color.White.copy(alpha = 0.52f),
                topLeft = Offset(carLeft + carW * 0.38f, carTop + carH * 0.04f),
                size = Size(carW * 0.09f, carH * 0.16f),
                cornerRadius = CornerRadius(w * 0.025f, w * 0.025f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.52f),
                topLeft = Offset(carLeft + carW * 0.53f, carTop + carH * 0.04f),
                size = Size(carW * 0.09f, carH * 0.16f),
                cornerRadius = CornerRadius(w * 0.025f, w * 0.025f)
            )

            // Glowing Headlights & Taillights
            drawOval(
                color = Color(0xFFFEF9C3),
                topLeft = Offset(carLeft + carW * 0.12f, carTop + carH * 0.03f),
                size = Size(carW * 0.19f, carH * 0.07f)
            )
            drawOval(
                color = Color(0xFFFEF9C3),
                topLeft = Offset(carLeft + carW * 0.69f, carTop + carH * 0.03f),
                size = Size(carW * 0.19f, carH * 0.07f)
            )
            drawRoundRect(
                color = Color(0xFFFDA4AF),
                topLeft = Offset(carLeft + carW * 0.14f, carTop + carH * 0.90f),
                size = Size(carW * 0.22f, carH * 0.045f),
                cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
            )
            drawRoundRect(
                color = Color(0xFFFDA4AF),
                topLeft = Offset(carLeft + carW * 0.64f, carTop + carH * 0.90f),
                size = Size(carW * 0.22f, carH * 0.045f),
                cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
            )

            // Open-Top Interior
            val cabinLeft = carLeft + carW * 0.10f
            val cabinTop = carTop + carH * 0.25f
            val cabinW = carW * 0.80f
            val cabinH = carH * 0.58f
            drawRoundRect(
                color = Color(0xFF334155),
                topLeft = Offset(cabinLeft, cabinTop),
                size = Size(cabinW, cabinH),
                cornerRadius = CornerRadius(cabinW * 0.22f, cabinW * 0.22f)
            )

            // Bright Cream Interior Bench Seats + Peg Sockets
            val seatCorner = CornerRadius(cabinW * 0.12f, cabinW * 0.12f)
            drawRoundRect(
                color = Color(0xFFFFFBEB),
                topLeft = Offset(cabinLeft + cabinW * 0.08f, cabinTop + cabinH * 0.13f),
                size = Size(cabinW * 0.37f, cabinH * 0.34f),
                cornerRadius = seatCorner
            )
            drawRoundRect(
                color = Color(0xFFFFFBEB),
                topLeft = Offset(cabinLeft + cabinW * 0.55f, cabinTop + cabinH * 0.13f),
                size = Size(cabinW * 0.37f, cabinH * 0.34f),
                cornerRadius = seatCorner
            )
            drawRoundRect(
                color = Color(0xFFFEF3C7),
                topLeft = Offset(cabinLeft + cabinW * 0.08f, cabinTop + cabinH * 0.56f),
                size = Size(cabinW * 0.84f, cabinH * 0.36f),
                cornerRadius = CornerRadius(cabinW * 0.15f, cabinW * 0.15f)
            )

            listOf(0.24f, 0.50f, 0.76f).forEach { fx ->
                drawCircle(
                    color = Color(0xFFCBD5E1),
                    radius = cabinW * 0.06f,
                    center = Offset(cabinLeft + cabinW * fx, cabinTop + cabinH * 0.74f)
                )
            }

            // Curved Sky-Blue Glass Windshield
            val windPath = Path().apply {
                moveTo(carLeft + carW * 0.08f, cabinTop + carH * 0.04f)
                lineTo(carLeft + carW * 0.92f, cabinTop + carH * 0.04f)
                lineTo(carLeft + carW * 0.84f, cabinTop - carH * 0.07f)
                lineTo(carLeft + carW * 0.16f, cabinTop - carH * 0.07f)
                close()
            }
            drawPath(path = windPath, color = Color(0xFFBAE6FD).copy(alpha = 0.90f))
            drawPath(
                path = windPath,
                color = Color.White,
                style = Stroke(width = w * 0.024f, join = StrokeJoin.Round)
            )

            // Steering Wheel
            drawCircle(
                color = Color(0xFF1E293B),
                radius = cabinW * 0.12f,
                center = Offset(cabinLeft + cabinW * 0.26f, cabinTop + cabinH * 0.12f),
                style = Stroke(width = w * 0.022f)
            )

            // Driver Character Peg
            drawDriverPeg(
                center = Offset(cabinLeft + cabinW * 0.27f, cabinTop + cabinH * 0.29f),
                radius = cabinW * 0.20f,
                gender = driverGender,
                hairStyle = hairStyle,
                skinTone = skinTone,
                shirtColor = if (driverGender == DriverGender.FEMALE) Color(0xFFEC4899) else Color(0xFF3B82F6)
            )

            // Spouse Peg when Married
            if (married) {
                val spouseGender = if (driverGender == DriverGender.FEMALE) DriverGender.MALE else DriverGender.FEMALE
                drawDriverPeg(
                    center = Offset(cabinLeft + cabinW * 0.73f, cabinTop + cabinH * 0.29f),
                    radius = cabinW * 0.19f,
                    gender = spouseGender,
                    hairStyle = HairStyle.BOB,
                    skinTone = skinTone,
                    shirtColor = if (spouseGender == DriverGender.FEMALE) Color(0xFFEC4899) else Color(0xFF3B82F6)
                )
            }

            // Backseat Kids & Pet Pegs
            val visualKids = kidsCount.coerceAtMost(4)
            val totalBackPegs = visualKids + (if (hasPet) 1 else 0)
            if (totalBackPegs > 0) {
                val pegColors = listOf(
                    Color(0xFF38BDF8),
                    Color(0xFFF472B6),
                    Color(0xFFA78BFA),
                    Color(0xFF34D399)
                )
                val startX = cabinLeft + cabinW * 0.18f
                val spanW = cabinW * 0.64f
                val yPos = cabinTop + cabinH * 0.73f
                for (i in 0 until totalBackPegs) {
                    val xPos = if (totalBackPegs == 1) {
                        cabinLeft + cabinW * 0.50f
                    } else {
                        startX + (spanW * i / (totalBackPegs - 1).toFloat())
                    }
                    if (hasPet && i == totalBackPegs - 1) {
                        drawPetPeg(center = Offset(xPos, yPos), radius = cabinW * 0.135f)
                    } else {
                        drawKidPeg(
                            center = Offset(xPos, yPos),
                            radius = cabinW * 0.14f,
                            pegColor = pegColors[i % pegColors.size],
                            skinColor = skinTone.toneColor
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawDriverPeg(
    center: Offset,
    radius: Float,
    gender: DriverGender,
    hairStyle: HairStyle,
    skinTone: SkinTone,
    shirtColor: Color
) {
    drawCircle(
        color = Color(0x280F172A),
        radius = radius * 1.15f,
        center = Offset(center.x + radius * 0.08f, center.y + radius * 0.35f)
    )
    drawOval(
        color = shirtColor,
        topLeft = Offset(center.x - radius * 1.08f, center.y + radius * 0.08f),
        size = Size(radius * 2.16f, radius * 1.25f)
    )
    drawOval(
        color = Color.White.copy(alpha = 0.45f),
        topLeft = Offset(center.x - radius * 1.08f, center.y + radius * 0.08f),
        size = Size(radius * 2.16f, radius * 1.25f),
        style = Stroke(width = radius * 0.10f)
    )
    if (gender == DriverGender.FEMALE) {
        drawCircle(
            color = hairStyle.hairColor,
            radius = radius * 1.06f,
            center = Offset(center.x, center.y + radius * 0.05f)
        )
    }
    drawCircle(color = skinTone.toneColor, radius = radius * 0.85f, center = center)
    when (gender) {
        DriverGender.FEMALE -> {
            drawArc(
                color = hairStyle.hairColor,
                startAngle = 190f,
                sweepAngle = 160f,
                useCenter = true,
                topLeft = Offset(center.x - radius * 0.90f, center.y - radius * 0.95f),
                size = Size(radius * 1.80f, radius * 1.18f)
            )
            drawCircle(color = hairStyle.hairColor, radius = radius * 0.32f, center = Offset(center.x - radius * 0.65f, center.y - radius * 0.25f))
            drawCircle(color = hairStyle.hairColor, radius = radius * 0.32f, center = Offset(center.x + radius * 0.65f, center.y - radius * 0.25f))
        }
        DriverGender.MALE -> {
            drawArc(
                color = hairStyle.hairColor,
                startAngle = 185f,
                sweepAngle = 170f,
                useCenter = true,
                topLeft = Offset(center.x - radius * 0.86f, center.y - radius * 0.94f),
                size = Size(radius * 1.72f, radius * 1.04f)
            )
            if (hairStyle == HairStyle.SPIKY) {
                val spikePath = Path().apply {
                    moveTo(center.x - radius * 0.38f, center.y - radius * 0.7f)
                    lineTo(center.x, center.y - radius * 1.28f)
                    lineTo(center.x + radius * 0.38f, center.y - radius * 0.7f)
                    close()
                }
                drawPath(spikePath, hairStyle.hairColor)
            }
        }
    }
    drawCircle(color = Color(0xFF0F172A), radius = radius * 0.11f, center = Offset(center.x - radius * 0.28f, center.y + radius * 0.04f))
    drawCircle(color = Color(0xFF0F172A), radius = radius * 0.11f, center = Offset(center.x + radius * 0.28f, center.y + radius * 0.04f))
    drawArc(
        color = Color(0xFF9A3412),
        startAngle = 15f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(center.x - radius * 0.26f, center.y + radius * 0.14f),
        size = Size(radius * 0.52f, radius * 0.32f),
        style = Stroke(width = radius * 0.11f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawKidPeg(
    center: Offset,
    radius: Float,
    pegColor: Color,
    skinColor: Color
) {
    drawCircle(
        color = Color(0x280F172A),
        radius = radius * 1.15f,
        center = Offset(center.x + radius * 0.08f, center.y + radius * 0.40f)
    )
    drawCircle(color = pegColor, radius = radius * 1.08f, center = Offset(center.x, center.y + radius * 0.30f))
    drawCircle(
        color = Color.White.copy(alpha = 0.50f),
        radius = radius * 1.08f,
        center = Offset(center.x, center.y + radius * 0.30f),
        style = Stroke(width = radius * 0.12f)
    )
    drawCircle(color = skinColor, radius = radius * 0.76f, center = center)
    drawArc(
        color = pegColor,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(center.x - radius * 0.78f, center.y - radius * 0.85f),
        size = Size(radius * 1.56f, radius * 0.96f)
    )
    drawCircle(color = Color(0xFF0F172A), radius = radius * 0.10f, center = Offset(center.x - radius * 0.22f, center.y))
    drawCircle(color = Color(0xFF0F172A), radius = radius * 0.10f, center = Offset(center.x + radius * 0.22f, center.y))
}

private fun DrawScope.drawPetPeg(center: Offset, radius: Float) {
    val fur = Color(0xFFF59E0B)
    val ear = Color(0xFFB45309)
    drawOval(color = ear, topLeft = Offset(center.x - radius * 1.05f, center.y - radius * 0.3f), size = Size(radius * 0.55f, radius * 0.9f))
    drawOval(color = ear, topLeft = Offset(center.x + radius * 0.50f, center.y - radius * 0.3f), size = Size(radius * 0.55f, radius * 0.9f))
    drawCircle(color = fur, radius = radius * 0.85f, center = center)
    drawCircle(color = Color(0xFF1E293B), radius = radius * 0.18f, center = Offset(center.x, center.y + radius * 0.22f))
    drawCircle(color = Color(0xFF1E293B), radius = radius * 0.10f, center = Offset(center.x - radius * 0.28f, center.y - radius * 0.12f))
    drawCircle(color = Color(0xFF1E293B), radius = radius * 0.10f, center = Offset(center.x + radius * 0.28f, center.y - radius * 0.12f))
}
