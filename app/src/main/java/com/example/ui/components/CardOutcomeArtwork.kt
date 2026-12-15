package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.model.CutsceneCategory
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

fun DrawScope.drawEventOutcomeArtwork(
    category: CutsceneCategory,
    progress: Float
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val cy = h * 0.53f

    // Subtle radial stage backdrop glow
    drawCircle(
        color = Color.White.copy(alpha = 0.52f),
        radius = minOf(w, h) * 0.44f,
        center = Offset(cx, cy)
    )

    when (category) {
        CutsceneCategory.PAYDAY_GOLD,
        CutsceneCategory.LIFE_WINDFALL -> drawGoldAndConfettiArtwork(cx, cy, w, progress)

        CutsceneCategory.NIGHT_SCHOOL -> drawGraduationArtwork(cx, cy, progress)

        CutsceneCategory.MEDICAL -> drawMedicalArtwork(cx, cy, w, progress)

        CutsceneCategory.CAR_REPAIR -> drawCarRepairArtwork(cx, cy, progress)

        CutsceneCategory.BUY_HOUSE -> drawBuyHouseArtwork(cx, cy, progress)

        CutsceneCategory.CAREER_PICK -> drawCareerBriefcaseArtwork(cx, cy, progress)

        CutsceneCategory.MARRIAGE -> drawMarriageArtwork(cx, cy, progress)

        CutsceneCategory.FAMILY_KID -> drawFamilyKidArtwork(cx, cy, progress)

        CutsceneCategory.FAMILY_PET -> drawFamilyPetArtwork(cx, cy, progress)

        CutsceneCategory.STOCK_MARKET -> drawStockChartArtwork(cx, cy, h, progress)

        CutsceneCategory.TAX_OR_LOAN,
        CutsceneCategory.LIFE_BILL -> drawTaxStampArtwork(cx, cy, w, progress)
    }
}

private fun DrawScope.drawGoldAndConfettiArtwork(cx: Float, cy: Float, w: Float, progress: Float) {
    // Stacked gleaming gold bars at center-base
    val barCoords = listOf(
        Offset(cx - 38f, cy + 16f),
        Offset(cx + 2f, cy + 16f),
        Offset(cx - 18f, cy - 2f)
    )
    barCoords.forEach { topLeft ->
        drawPath(
            path = Path().apply {
                moveTo(topLeft.x + 4f, topLeft.y)
                lineTo(topLeft.x + 34f, topLeft.y)
                lineTo(topLeft.x + 40f, topLeft.y + 18f)
                lineTo(topLeft.x - 2f, topLeft.y + 18f)
                close()
            },
            color = Color(0xFFFACC15)
        )
        drawPath(
            path = Path().apply {
                moveTo(topLeft.x + 6f, topLeft.y + 2f)
                lineTo(topLeft.x + 32f, topLeft.y + 2f)
                lineTo(topLeft.x + 34f, topLeft.y + 7f)
                lineTo(topLeft.x + 4f, topLeft.y + 7f)
                close()
            },
            color = Color(0xFFFEF08A)
        )
        drawRoundRect(
            color = Color(0xFFB45309),
            topLeft = Offset(topLeft.x - 2f, topLeft.y + 16f),
            size = Size(42f, 5f),
            cornerRadius = CornerRadius(2f, 2f)
        )
    }

    // Bursting confetti ribbons
    val confettiColors = listOf(
        Color(0xFFEF4444), Color(0xFFFACC15), Color(0xFF22C55E),
        Color(0xFF3B82F6), Color(0xFFEC4899), Color(0xFFF97316)
    )
    for (i in 0 until 18) {
        val angle = (i / 18f) * 2f * PI.toFloat() + 0.15f
        val dist = (26f + (i % 3) * 18f) + progress * (w * 0.34f)
        val px = cx + cos(angle) * dist
        val py = cy + sin(angle) * dist * 0.68f - (1f - progress) * 14f + progress * progress * 20f
        rotate(degrees = progress * 340f + i * 32f, pivot = Offset(px, py)) {
            drawRect(
                color = confettiColors[i % confettiColors.size].copy(alpha = (1f - progress * 0.35f)),
                topLeft = Offset(px - 6f, py - 3f),
                size = Size(12f, 6f)
            )
        }
    }

    // Arcing spinning gold coins
    for (i in 0 until 6) {
        val spread = (i - 2.5f) * 0.42f
        val arcX = cx + spread * w * 0.22f
        val arcY = cy - 6f - sin(((progress + i * 0.08f) % 1f) * PI.toFloat()) * 42f
        val coinRx = (12f * abs(cos(progress * 8f + i))).coerceAtLeast(3.5f)
        drawOval(
            color = Color(0xFFEAB308),
            topLeft = Offset(arcX - coinRx, arcY - 12f),
            size = Size(coinRx * 2f, 24f)
        )
        drawOval(
            color = Color(0xFFFEF08A),
            topLeft = Offset(arcX - coinRx * 0.6f, arcY - 8f),
            size = Size(coinRx * 1.2f, 16f)
        )
    }
}

private fun DrawScope.drawGraduationArtwork(cx: Float, cy: Float, progress: Float) {
    val lift = sin(progress * PI.toFloat()) * 10f
    val capY = cy - 12f - lift

    // Rolled cream diploma with crimson ribbon underneath cap
    rotate(degrees = -12f, pivot = Offset(cx + 26f, cy + 28f)) {
        drawRoundRect(
            color = Color(0xFFFFFBEB),
            topLeft = Offset(cx - 28f, cy + 16f),
            size = Size(92f, 22f),
            cornerRadius = CornerRadius(10f, 10f)
        )
        drawRoundRect(
            color = Color(0xFFCBD5E1),
            topLeft = Offset(cx - 28f, cy + 16f),
            size = Size(92f, 22f),
            cornerRadius = CornerRadius(10f, 10f),
            style = Stroke(width = 2.5f)
        )
        drawRoundRect(
            color = Color(0xFFEF4444),
            topLeft = Offset(cx + 10f, cy + 14f),
            size = Size(14f, 26f),
            cornerRadius = CornerRadius(4f, 4f)
        )
    }

    // Graduation Mortarboard Cap
    drawPath(
        path = Path().apply {
            moveTo(cx - 10f, capY - 26f)
            lineTo(cx + 48f, capY - 6f)
            lineTo(cx - 10f, capY + 14f)
            lineTo(cx - 68f, capY - 6f)
            close()
        },
        color = Color(0xFF0F172A)
    )
    drawRoundRect(
        color = Color(0xFF1E293B),
        topLeft = Offset(cx - 38f, capY + 6f),
        size = Size(56f, 22f),
        cornerRadius = CornerRadius(7f, 7f)
    )
    // Swaying gold tassel
    val tasselSway = sin(progress * 6f) * 8f
    drawLine(
        color = Color(0xFFFACC15),
        start = Offset(cx - 10f, capY - 6f),
        end = Offset(cx + 40f, capY - 6f),
        strokeWidth = 3.5f
    )
    drawLine(
        color = Color(0xFFFACC15),
        start = Offset(cx + 40f, capY - 6f),
        end = Offset(cx + 42f + tasselSway, capY + 28f),
        strokeWidth = 4.5f,
        cap = StrokeCap.Round
    )
    for (i in 0 until 8) {
        val ang = i * (PI.toFloat() / 4f) + progress * 0.6f
        val dist = 42f + sin(progress * PI.toFloat()) * 22f
        drawCircle(
            color = Color(0xFFFACC15),
            radius = 4.5f,
            center = Offset(cx - 8f + cos(ang) * dist, capY + sin(ang) * dist * 0.55f)
        )
    }
}

private fun DrawScope.drawMedicalArtwork(cx: Float, cy: Float, w: Float, progress: Float) {
    // Glowing white hospital badge + crimson medical cross
    val pulse = 1f + sin(progress * 10f) * 0.06f
    drawCircle(
        color = Color(0xFFFEE2E2),
        radius = 44f * pulse,
        center = Offset(cx - 24f, cy - 2f)
    )
    drawCircle(
        color = Color.White,
        radius = 36f,
        center = Offset(cx - 24f, cy - 2f)
    )
    drawRoundRect(
        color = Color(0xFFEF4444),
        topLeft = Offset(cx - 44f, cy - 11f),
        size = Size(40f, 18f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    drawRoundRect(
        color = Color(0xFFEF4444),
        topLeft = Offset(cx - 33f, cy - 22f),
        size = Size(18f, 40f),
        cornerRadius = CornerRadius(4f, 4f)
    )

    // Metallic Stethoscope curve on right side
    val stPath = Path().apply {
        moveTo(cx + 22f, cy - 30f)
        cubicTo(cx + 16f, cy + 4f, cx + 62f, cy + 4f, cx + 56f, cy - 30f)
        moveTo(cx + 39f, cy + 2f)
        cubicTo(cx + 39f, cy + 36f, cx + 8f, cy + 40f, cx + 8f, cy + 20f)
    }
    drawPath(
        path = stPath,
        color = Color(0xFF334155),
        style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawCircle(color = Color(0xFF94A3B8), radius = 11f, center = Offset(cx + 8f, cy + 16f))
    drawCircle(color = Color(0xFFE2E8F0), radius = 6f, center = Offset(cx + 8f, cy + 16f))

    // Animated ECG heartbeat trace near bottom
    val ecgY = cy + 44f
    val ecgStartX = cx - w * 0.34f
    val ecgEndX = cx + w * 0.34f
    val ecgSpan = ecgEndX - ecgStartX
    val ecgPath = Path().apply {
        moveTo(ecgStartX, ecgY)
        lineTo(ecgStartX + ecgSpan * 0.34f, ecgY)
        lineTo(ecgStartX + ecgSpan * 0.42f, ecgY - 18f)
        lineTo(ecgStartX + ecgSpan * 0.49f, ecgY + 14f)
        lineTo(ecgStartX + ecgSpan * 0.56f, ecgY - 22f)
        lineTo(ecgStartX + ecgSpan * 0.63f, ecgY + 6f)
        lineTo(ecgStartX + ecgSpan * 0.70f, ecgY)
        lineTo(ecgEndX, ecgY)
    }
    drawPath(
        path = ecgPath,
        color = Color(0xFF0EA5E9),
        style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawCarRepairArtwork(cx: Float, cy: Float, progress: Float) {
    val hoodBounce = abs(sin(progress * 12f)) * 8f
    val hoodY = cy + 16f - hoodBounce
    drawRoundRect(
        color = Color(0xFFEF4444),
        topLeft = Offset(cx - 64f, hoodY - 18f),
        size = Size(110f, 36f),
        cornerRadius = CornerRadius(14f, 14f)
    )
    drawPath(
        path = Path().apply {
            moveTo(cx - 50f, hoodY - 16f)
            lineTo(cx - 14f, hoodY - 48f)
            lineTo(cx + 38f, hoodY - 34f)
            lineTo(cx + 36f, hoodY - 16f)
            close()
        },
        color = Color(0xFFF87171)
    )
    // Spinning metallic gear
    val gearCenter = Offset(cx + 42f, cy - 18f)
    rotate(degrees = progress * 220f, pivot = gearCenter) {
        drawCircle(color = Color(0xFF64748B), radius = 18f, center = gearCenter)
        for (i in 0 until 6) {
            val a = i * (PI.toFloat() / 3f)
            drawRoundRect(
                color = Color(0xFF475569),
                topLeft = Offset(gearCenter.x + cos(a) * 16f - 4f, gearCenter.y + sin(a) * 16f - 4f),
                size = Size(8f, 8f),
                cornerRadius = CornerRadius(2f, 2f)
            )
        }
        drawCircle(color = Color.White, radius = 7f, center = gearCenter)
    }
    // Swinging chrome wrench
    rotate(degrees = sin(progress * 14f) * 26f - 22f, pivot = Offset(cx + 12f, hoodY - 26f)) {
        drawLine(
            color = Color(0xFF94A3B8),
            start = Offset(cx + 12f, hoodY - 26f),
            end = Offset(cx + 56f, hoodY - 56f),
            strokeWidth = 10f,
            cap = StrokeCap.Round
        )
        drawCircle(color = Color(0xFF64748B), radius = 11f, center = Offset(cx + 12f, hoodY - 26f))
    }
    // Sparks
    for (i in 0 until 8) {
        val ang = i * (PI.toFloat() / 4f) + progress * 2.5f
        val sr = 12f + ((progress * 2.2f + i * 0.14f) % 1f) * 38f
        drawCircle(
            color = if (i % 2 == 0) Color(0xFFFACC15) else Color(0xFFF97316),
            radius = 4f,
            center = Offset(cx - 12f + cos(ang) * sr, hoodY - 28f + sin(ang) * sr)
        )
    }
}

private fun DrawScope.drawBuyHouseArtwork(cx: Float, cy: Float, progress: Float) {
    // Green lawn base
    drawOval(
        color = Color(0xFF86EFAC),
        topLeft = Offset(cx - 88f, cy + 28f),
        size = Size(176f, 34f)
    )
    // Brick house walls
    drawRoundRect(
        color = Color(0xFFDC2626),
        topLeft = Offset(cx - 56f, cy - 8f),
        size = Size(90f, 52f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    // Pitched slate roof
    drawPath(
        path = Path().apply {
            moveTo(cx - 68f, cy - 6f)
            lineTo(cx - 11f, cy - 48f)
            lineTo(cx + 46f, cy - 6f)
            close()
        },
        color = Color(0xFF1E293B)
    )
    // Front white door & sunlit windows
    drawRoundRect(
        color = Color(0xFFF8FAFC),
        topLeft = Offset(cx - 22f, cy + 12f),
        size = Size(20f, 32f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    drawRoundRect(
        color = Color(0xFFBAE6FD),
        topLeft = Offset(cx - 46f, cy + 4f),
        size = Size(16f, 16f),
        cornerRadius = CornerRadius(3f, 3f)
    )
    drawRoundRect(
        color = Color(0xFFBAE6FD),
        topLeft = Offset(cx + 8f, cy + 4f),
        size = Size(16f, 16f),
        cornerRadius = CornerRadius(3f, 3f)
    )
    // "SOLD" Yard Sign on Left
    drawLine(
        color = Color(0xFF78350F),
        start = Offset(cx - 72f, cy + 16f),
        end = Offset(cx - 72f, cy + 44f),
        strokeWidth = 4f
    )
    drawRoundRect(
        color = Color(0xFF16A34A),
        topLeft = Offset(cx - 90f, cy + 2f),
        size = Size(36f, 20f),
        cornerRadius = CornerRadius(5f, 5f)
    )
    // Giant gleaming Golden House Key bobbing on Right
    val keyBounce = sin(progress * 6f) * 6f
    val kx = cx + 62f
    val ky = cy - 10f + keyBounce
    drawCircle(color = Color(0xFFEAB308), radius = 15f, center = Offset(kx, ky), style = Stroke(width = 6f))
    drawLine(
        color = Color(0xFFFACC15),
        start = Offset(kx, ky + 14f),
        end = Offset(kx, ky + 48f),
        strokeWidth = 6f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0xFFFACC15),
        start = Offset(kx, ky + 36f),
        end = Offset(kx + 11f, ky + 36f),
        strokeWidth = 5f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0xFFFACC15),
        start = Offset(kx, ky + 45f),
        end = Offset(kx + 8f, ky + 45f),
        strokeWidth = 5f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawCareerBriefcaseArtwork(cx: Float, cy: Float, progress: Float) {
    val lift = sin(progress * PI.toFloat()) * 8f
    val by = cy - lift
    // Briefcase handle
    drawRoundRect(
        color = Color(0xFF451A03),
        topLeft = Offset(cx - 22f, by - 36f),
        size = Size(44f, 18f),
        cornerRadius = CornerRadius(8f, 8f),
        style = Stroke(width = 6f)
    )
    // Leather briefcase shell
    drawRoundRect(
        color = Color(0xFF92400E),
        topLeft = Offset(cx - 56f, by - 22f),
        size = Size(112f, 68f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    drawRoundRect(
        color = Color(0xFFB45309),
        topLeft = Offset(cx - 56f, by - 22f),
        size = Size(112f, 30f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    // Twin golden clasps
    drawRoundRect(
        color = Color(0xFFFACC15),
        topLeft = Offset(cx - 34f, by + 2f),
        size = Size(14f, 12f),
        cornerRadius = CornerRadius(3f, 3f)
    )
    drawRoundRect(
        color = Color(0xFFFACC15),
        topLeft = Offset(cx + 20f, by + 2f),
        size = Size(14f, 12f),
        cornerRadius = CornerRadius(3f, 3f)
    )
    // Twinkling stars around badge
    for (i in 0 until 6) {
        val a = i * (PI.toFloat() / 3f) + progress * 1.4f
        drawCircle(
            color = Color(0xFF38BDF8),
            radius = 5f,
            center = Offset(cx + cos(a) * 68f, by + 10f + sin(a) * 44f)
        )
    }
}

private fun DrawScope.drawMarriageArtwork(cx: Float, cy: Float, progress: Float) {
    val ringSpread = 16f - progress * 3f
    drawCircle(
        color = Color(0xFFEAB308),
        radius = 25f,
        center = Offset(cx - ringSpread, cy + 6f),
        style = Stroke(width = 7.5f)
    )
    drawCircle(
        color = Color(0xFFFACC15),
        radius = 25f,
        center = Offset(cx + ringSpread, cy + 6f),
        style = Stroke(width = 7.5f)
    )
    for (i in 0 until 7) {
        val hx = cx + (i - 3) * 28f + sin(progress * 6f + i) * 6f
        val hy = cy + 28f - progress * (74f + (i % 3) * 14f)
        drawHeartShape(center = Offset(hx, hy), size = 11f, color = Color(0xFFEC4899))
    }
}

private fun DrawScope.drawFamilyKidArtwork(cx: Float, cy: Float, progress: Float) {
    val rollX = cx - 36f + progress * 72f
    val rollY = cy + 16f
    drawArc(
        color = Color(0xFFEC4899),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(rollX - 28f, rollY - 28f),
        size = Size(56f, 44f)
    )
    drawCircle(color = Color(0xFF0F172A), radius = 9f, center = Offset(rollX - 18f, rollY + 12f))
    drawCircle(color = Color(0xFF0F172A), radius = 9f, center = Offset(rollX + 18f, rollY + 12f))
    for (i in 0 until 6) {
        val sx = cx + (i - 2.5f) * 34f
        val sy = cy - 12f - progress * 36f + sin(progress * 8f + i) * 8f
        drawCircle(
            color = if (i % 2 == 0) Color(0xFF38BDF8) else Color(0xFFFACC15),
            radius = 5.5f,
            center = Offset(sx, sy)
        )
    }
}

private fun DrawScope.drawFamilyPetArtwork(cx: Float, cy: Float, progress: Float) {
    for (i in 0 until 4) {
        val stepP = ((progress * 1.35f) - i * 0.16f).coerceIn(0f, 1f)
        if (stepP > 0f) {
            val px = cx - 64f + i * 42f
            val py = cy + 16f - sin(stepP * PI.toFloat()) * 24f
            drawCircle(color = Color(0xFFF59E0B), radius = 10f, center = Offset(px, py))
            drawCircle(color = Color(0xFFF59E0B), radius = 4f, center = Offset(px - 10f, py - 12f))
            drawCircle(color = Color(0xFFF59E0B), radius = 4f, center = Offset(px, py - 15f))
            drawCircle(color = Color(0xFFF59E0B), radius = 4f, center = Offset(px + 10f, py - 12f))
        }
    }
}

private fun DrawScope.drawStockChartArtwork(cx: Float, cy: Float, h: Float, progress: Float) {
    val heights = listOf(0.28f, 0.42f, 0.35f, 0.58f, 0.72f, 0.90f)
    val barW = 22f
    val startX = cx - (heights.size * 32f) * 0.5f + 5f
    heights.forEachIndexed { idx, targetFrac ->
        val grow = ((progress * 1.4f) - idx * 0.08f).coerceIn(0f, 1f)
        val barH = h * 0.68f * targetFrac * grow
        val bx = startX + idx * 32f
        val by = h * 0.86f - barH
        drawRoundRect(
            color = if (idx == 2) Color(0xFFF59E0B) else Color(0xFF10B981),
            topLeft = Offset(bx, by),
            size = Size(barW, barH),
            cornerRadius = CornerRadius(6f, 6f)
        )
    }
}

private fun DrawScope.drawTaxStampArtwork(cx: Float, cy: Float, w: Float, progress: Float) {
    for (i in 0 until 6) {
        val dir = if (i % 2 == 0) 1f else -1f
        val bx = cx + dir * (16f + progress * w * 0.28f * (0.6f + (i % 3) * 0.22f))
        val by = cy - 20f + (i - 2.5f) * 15f - progress * 14f
        rotate(degrees = dir * progress * 34f, pivot = Offset(bx, by)) {
            drawRoundRect(
                color = Color(0xFF4ADE80).copy(alpha = 1f - progress * 0.38f),
                topLeft = Offset(bx - 18f, by - 9f),
                size = Size(36f, 18f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawCircle(
                color = Color(0xFF15803D).copy(alpha = 0.6f),
                radius = 5f,
                center = Offset(bx, by)
            )
        }
    }
    val slam = (progress * 2.2f).coerceIn(0f, 1f)
    val stampScale = 1.65f - 0.65f * slam
    val stampY = cy - (1f - slam) * 48f
    rotate(degrees = -12f, pivot = Offset(cx, stampY)) {
        drawRoundRect(
            color = Color(0xFFDC2626),
            topLeft = Offset(cx - 56f * stampScale, stampY - 22f * stampScale),
            size = Size(112f * stampScale, 44f * stampScale),
            cornerRadius = CornerRadius(8f, 8f),
            style = Stroke(width = 6f)
        )
        drawLine(
            color = Color(0xFFDC2626),
            start = Offset(cx - 42f * stampScale, stampY),
            end = Offset(cx + 42f * stampScale, stampY),
            strokeWidth = 6f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawHeartShape(center: Offset, size: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y + size * 0.65f)
        cubicTo(
            center.x - size * 1.15f, center.y,
            center.x - size * 0.7f, center.y - size * 0.9f,
            center.x, center.y - size * 0.25f
        )
        cubicTo(
            center.x + size * 0.7f, center.y - size * 0.9f,
            center.x + size * 1.15f, center.y,
            center.x, center.y + size * 0.65f
        )
        close()
    }
    drawPath(path, color = color)
}
