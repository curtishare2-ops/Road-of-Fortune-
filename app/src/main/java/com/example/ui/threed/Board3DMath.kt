package com.example.ui.threed

import android.graphics.Paint
import android.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z
    fun cross(o: Vec3): Vec3 = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x
    )
    fun length(): Float = sqrt(x * x + y * y + z * z)
    fun normalized(): Vec3 {
        val len = length()
        return if (len > 1e-5f) Vec3(x / len, y / len, z / len) else Vec3(0f, 1f, 0f)
    }
}

val SUN_LIGHT_DIR = Vec3(0.46f, 0.82f, 0.34f).normalized()
val FILL_LIGHT_DIR = Vec3(-0.48f, 0.48f, -0.38f).normalized()
val WORLD_UP = Vec3(0f, 1f, 0f)

class Camera3D(
    val target: Vec3,
    yawDeg: Float,
    pitchDeg: Float,
    val distance: Float,
    val focalLength: Float
) {
    val forward: Vec3
    val right: Vec3
    val up: Vec3
    val eye: Vec3

    init {
        val yaw = Math.toRadians(yawDeg.toDouble()).toFloat()
        val pitch = Math.toRadians(pitchDeg.toDouble()).toFloat()
        forward = Vec3(
            cos(pitch) * sin(yaw),
            -sin(pitch),
            cos(pitch) * cos(yaw)
        ).normalized()
        right = WORLD_UP.cross(forward).normalized()
        up = forward.cross(right).normalized()
        eye = target - forward * distance
    }

    fun projectInto(
        p: Vec3,
        halfW: Float,
        halfH: Float,
        out: FloatArray
    ): Boolean {
        val rx = p.x - eye.x
        val ry = p.y - eye.y
        val rz = p.z - eye.z
        val cz = rx * forward.x + ry * forward.y + rz * forward.z
        if (cz <= 35f) return false
        val cx = rx * right.x + ry * right.y + rz * right.z
        val cy = rx * up.x + ry * up.y + rz * up.z
        val scale = focalLength / cz
        out[0] = halfW + cx * scale
        out[1] = halfH - cy * scale
        out[2] = cz
        out[3] = scale
        return true
    }

    fun isVisible(worldX: Float, worldZ: Float, margin: Float = 260f): Boolean {
        val dx = worldX - target.x
        val dz = worldZ - target.z
        val maxR = distance * 1.28f + margin
        return dx * dx + dz * dz <= maxR * maxR
    }
}

class Poly3D(
    val x0: Float, val y0: Float,
    val x1: Float, val y1: Float,
    val x2: Float, val y2: Float,
    val x3: Float, val y3: Float,
    val isQuad: Boolean,
    val depth: Float,
    val fillArgb: Int,
    val strokeArgb: Int,
    val strokeWidth: Float,
    val label: String? = null,
    val labelArgb: Int = 0,
    val labelSize: Float = 0f,
    val labelX: Float = 0f,
    val labelY: Float = 0f,
    val isBloomHalo: Boolean = false,
    val haloRadius: Float = 0f
)

class Scene3DCollector(
    val camera: Camera3D,
    val halfW: Float,
    val halfH: Float
) {
    val polys = ArrayList<Poly3D>(4200)

    private val p0 = FloatArray(4)
    private val p1 = FloatArray(4)
    private val p2 = FloatArray(4)
    private val p3 = FloatArray(4)

    // Atmospheric distance fog (FogExp2) parameters
    private val fogR = 196f
    private val fogG = 234f
    private val fogB = 254f
    private val effectiveFogDensity = if (camera.distance > 1250f) 0.00009f else 0.00024f

    private fun acesFilmic(x: Float): Float {
        val v = x.coerceAtLeast(0f) * 1.62f
        return ((v * (2.51f * v + 0.03f)) / (v * (2.43f * v + 0.59f) + 0.14f)).coerceIn(0f, 1f)
    }

    /**
     * Smooth 3-point sunlit lighting (key sun + cool sky fill + hemisphere bounce) + ACES Filmic tone mapping.
     */
    fun shade(base: Color, normal: Vec3, ambient: Float = 0.56f): Int {
        val ndotl = max(0f, normal.dot(SUN_LIGHT_DIR))
        val fill = max(0f, normal.dot(FILL_LIGHT_DIR)) * 0.24f
        val hemi = ((normal.y + 1f) * 0.5f).coerceIn(0f, 1f)
        val hemiBoost = 0.90f + 0.14f * hemi
        val sunWarmthR = 1.0f + ndotl * 0.08f
        val sunWarmthG = 1.0f + ndotl * 0.04f
        val skyFillB = 1.0f + fill * 0.18f + (1f - ndotl) * 0.07f * hemi
        val factor = (ambient + (1f - ambient) * ndotl + fill) * hemiBoost

        val r = acesFilmic(base.red * factor * sunWarmthR)
        val g = acesFilmic(base.green * factor * sunWarmthG)
        val b = acesFilmic(base.blue * factor * skyFillB)
        return Color(r, g, b, base.alpha).toArgb()
    }

    private fun applyFog(argb: Int, depth: Float): Int {
        if (argb == 0) return 0
        val a = (argb ushr 24) and 0xFF
        if (a < 200) return argb // Preserve translucent shadows/glass/halos
        val startFade = if (camera.distance > 1250f) 1150f else 360f
        val distPastStart = (depth - startFade).coerceAtLeast(0f)
        if (distPastStart <= 0f) return argb
        val fogFactor = (1f - exp(-distPastStart * effectiveFogDensity)).coerceIn(0f, 0.52f)
        val r = (argb ushr 16) and 0xFF
        val g = (argb ushr 8) and 0xFF
        val b = argb and 0xFF
        val nr = (r + (fogR - r) * fogFactor).toInt().coerceIn(0, 255)
        val ng = (g + (fogG - g) * fogFactor).toInt().coerceIn(0, 255)
        val nb = (b + (fogB - b) * fogFactor).toInt().coerceIn(0, 255)
        return (a shl 24) or (nr shl 16) or (ng shl 8) or nb
    }

    fun emitBloomHalo3D(
        worldPos: Vec3,
        worldRadius: Float,
        glowColor: Color,
        alpha: Float = 0.42f,
        depthBias: Float = -3.0f
    ) {
        if (!camera.projectInto(worldPos, halfW, halfH, p0)) return
        val screenRadius = (worldRadius * p0[3]).coerceIn(3f, 88f)
        if (p0[0] + screenRadius < -40f || p0[0] - screenRadius > halfW * 2f + 40f ||
            p0[1] + screenRadius < -40f || p0[1] - screenRadius > halfH * 2f + 40f
        ) return
        val argb = glowColor.copy(alpha = alpha.coerceIn(0.05f, 0.85f)).toArgb()
        polys += Poly3D(
            x0 = p0[0], y0 = p0[1],
            x1 = 0f, y1 = 0f,
            x2 = 0f, y2 = 0f,
            x3 = 0f, y3 = 0f,
            isQuad = false,
            depth = p0[2] + depthBias,
            fillArgb = argb,
            strokeArgb = 0,
            strokeWidth = 0f,
            isBloomHalo = true,
            haloRadius = screenRadius
        )
    }

    fun emitTri(
        a: Vec3,
        b: Vec3,
        c: Vec3,
        fillArgb: Int,
        strokeArgb: Int = 0,
        strokeWidth: Float = 0f,
        depthBias: Float = 0f,
        cullBackface: Boolean = false
    ) {
        if (cullBackface) {
            val n = (b - a).cross(c - a)
            val center = Vec3((a.x + b.x + c.x) / 3f, (a.y + b.y + c.y) / 3f, (a.z + b.z + c.z) / 3f)
            if (n.dot(camera.eye - center) <= 0f) return
        }
        if (!camera.projectInto(a, halfW, halfH, p0)) return
        if (!camera.projectInto(b, halfW, halfH, p1)) return
        if (!camera.projectInto(c, halfW, halfH, p2)) return

        val minX = min(p0[0], min(p1[0], p2[0]))
        val maxX = max(p0[0], max(p1[0], p2[0]))
        val minY = min(p0[1], min(p1[1], p2[1]))
        val maxY = max(p0[1], max(p1[1], p2[1]))
        if (maxX < -60f || minX > halfW * 2f + 60f || maxY < -60f || minY > halfH * 2f + 60f) return

        val rawDepth = (p0[2] + p1[2] + p2[2]) / 3f
        val avgDepth = rawDepth + depthBias
        polys += Poly3D(
            p0[0], p0[1], p1[0], p1[1], p2[0], p2[1], 0f, 0f,
            isQuad = false,
            depth = avgDepth,
            fillArgb = applyFog(fillArgb, rawDepth),
            strokeArgb = applyFog(strokeArgb, rawDepth),
            strokeWidth = strokeWidth
        )
    }

    fun emitQuad(
        a: Vec3,
        b: Vec3,
        c: Vec3,
        d: Vec3,
        fillArgb: Int,
        strokeArgb: Int = 0,
        strokeWidth: Float = 0f,
        depthBias: Float = 0f,
        label: String? = null,
        labelArgb: Int = android.graphics.Color.WHITE,
        labelWorldScale: Float = 12f
    ) {
        if (!camera.projectInto(a, halfW, halfH, p0)) return
        if (!camera.projectInto(b, halfW, halfH, p1)) return
        if (!camera.projectInto(c, halfW, halfH, p2)) return
        if (!camera.projectInto(d, halfW, halfH, p3)) return

        val minX = min(min(p0[0], p1[0]), min(p2[0], p3[0]))
        val maxX = max(max(p0[0], p1[0]), max(p2[0], p3[0]))
        val minY = min(min(p0[1], p1[1]), min(p2[1], p3[1]))
        val maxY = max(max(p0[1], p1[1]), max(p2[1], p3[1]))
        if (maxX < -80f || minX > halfW * 2f + 80f || maxY < -80f || minY > halfH * 2f + 80f) return

        val rawDepth = (p0[2] + p1[2] + p2[2] + p3[2]) * 0.25f
        val avgDepth = rawDepth + depthBias
        val avgPersp = (p0[3] + p1[3] + p2[3] + p3[3]) * 0.25f
        val lx = (p0[0] + p1[0] + p2[0] + p3[0]) * 0.25f
        val ly = (p0[1] + p1[1] + p2[1] + p3[1]) * 0.25f

        polys += Poly3D(
            p0[0], p0[1], p1[0], p1[1], p2[0], p2[1], p3[0], p3[1],
            isQuad = true,
            depth = avgDepth,
            fillArgb = applyFog(fillArgb, rawDepth),
            strokeArgb = applyFog(strokeArgb, rawDepth),
            strokeWidth = strokeWidth,
            label = label,
            labelArgb = labelArgb,
            labelSize = (labelWorldScale * avgPersp).coerceIn(6f, 34f),
            labelX = lx,
            labelY = ly
        )
    }

    fun emitBox3D(
        center: Vec3,
        sizeX: Float,
        sizeY: Float,
        sizeZ: Float,
        yawRad: Float,
        baseColor: Color,
        topColor: Color = baseColor,
        strokeColor: Color? = null,
        strokeWidth: Float = 1.0f,
        depthBias: Float = 0f,
        topLabel: String? = null,
        topLabelArgb: Int = android.graphics.Color.WHITE,
        topLabelSize: Float = 11f,
        rollRad: Float = 0f
    ) {
        val hx = sizeX * 0.5f
        val hy = sizeY * 0.5f
        val hz = sizeZ * 0.5f
        val cosY = cos(yawRad)
        val sinY = sin(yawRad)
        val cosR = if (rollRad != 0f) cos(rollRad) else 1f
        val sinR = if (rollRad != 0f) sin(rollRad) else 0f

        fun pt(lx: Float, ly: Float, lz: Float): Vec3 {
            val rx = lx * cosR - ly * sinR
            val ry = lx * sinR + ly * cosR
            return Vec3(
                center.x + rx * cosY + lz * sinY,
                center.y + ry,
                center.z - rx * sinY + lz * cosY
            )
        }

        val tfl = pt(-hx, hy, hz)
        val tfr = pt(hx, hy, hz)
        val tbr = pt(hx, hy, -hz)
        val tbl = pt(-hx, hy, -hz)

        val bfl = pt(-hx, -hy, hz)
        val bfr = pt(hx, -hy, hz)
        val bbr = pt(hx, -hy, -hz)
        val bbl = pt(-hx, -hy, -hz)

        val sArgb = strokeColor?.toArgb() ?: 0

        if (camera.eye.y >= center.y + hy * 0.18f) {
            emitQuad(
                tfl, tfr, tbr, tbl,
                fillArgb = shade(topColor, WORLD_UP, ambient = 0.65f),
                strokeArgb = sArgb,
                strokeWidth = strokeWidth,
                depthBias = depthBias,
                label = topLabel,
                labelArgb = topLabelArgb,
                labelWorldScale = topLabelSize
            )
        }

        val frontNormal = Vec3(sinY, 0f, cosY)
        val rightNormal = Vec3(cosY, 0f, -sinY)

        if (frontNormal.dot(camera.eye - center) > 0f) {
            emitQuad(tfl, tfr, bfr, bfl, shade(baseColor, frontNormal), sArgb, strokeWidth, depthBias)
        } else {
            val backNormal = Vec3(-sinY, 0f, -cosY)
            emitQuad(tbr, tbl, bbl, bbr, shade(baseColor, backNormal), sArgb, strokeWidth, depthBias)
        }

        if (rightNormal.dot(camera.eye - center) > 0f) {
            emitQuad(tfr, tbr, bbr, bfr, shade(baseColor, rightNormal), sArgb, strokeWidth, depthBias)
        } else {
            val leftNormal = Vec3(-cosY, 0f, sinY)
            emitQuad(tbl, tfl, bfl, bbl, shade(baseColor, leftNormal), sArgb, strokeWidth, depthBias)
        }
    }

    /**
     * Smooth faceted 3D cylinder / tapered cone frustum centered along local +Y from baseCenter.
     */
    fun emitCylinder3D(
        baseCenter: Vec3,
        bottomRadius: Float,
        topRadius: Float,
        height: Float,
        yawRad: Float = 0f,
        sides: Int = 8,
        baseColor: Color,
        topColor: Color = baseColor,
        strokeColor: Color? = null,
        strokeWidth: Float = 0.8f,
        depthBias: Float = 0f
    ) {
        val step = (2.0 * Math.PI / sides)
        val botPts = Array(sides) { i ->
            val a = yawRad + i * step
            Vec3(
                baseCenter.x + (bottomRadius * cos(a)).toFloat(),
                baseCenter.y,
                baseCenter.z + (bottomRadius * sin(a)).toFloat()
            )
        }
        val topPts = Array(sides) { i ->
            val a = yawRad + i * step
            Vec3(
                baseCenter.x + (topRadius * cos(a)).toFloat(),
                baseCenter.y + height,
                baseCenter.z + (topRadius * sin(a)).toFloat()
            )
        }
        val sArgb = strokeColor?.toArgb() ?: 0
        val slopeY = (bottomRadius - topRadius) / height.coerceAtLeast(1f)

        for (i in 0 until sides) {
            val next = (i + 1) % sides
            val midA = yawRad + (i + 0.5) * step
            val normal = Vec3(cos(midA).toFloat(), slopeY * 0.5f, sin(midA).toFloat()).normalized()
            val mid = Vec3(
                (botPts[i].x + topPts[next].x) * 0.5f,
                baseCenter.y + height * 0.5f,
                (botPts[i].z + topPts[next].z) * 0.5f
            )
            if (normal.dot(camera.eye - mid) > -0.05f) {
                if (topRadius <= 0.2f) {
                    emitTri(botPts[i], botPts[next], topPts[i], shade(baseColor, normal), sArgb, strokeWidth, depthBias)
                } else {
                    emitQuad(topPts[i], topPts[next], botPts[next], botPts[i], shade(baseColor, normal), sArgb, strokeWidth, depthBias)
                }
            }
        }
        if (topRadius > 0.4f && camera.eye.y >= baseCenter.y + height * 0.85f) {
            val topCenter = Vec3(baseCenter.x, baseCenter.y + height, baseCenter.z)
            val topArgb = shade(topColor, WORLD_UP, ambient = 0.65f)
            for (i in 0 until sides) {
                val next = (i + 1) % sides
                emitTri(topCenter, topPts[i], topPts[next], topArgb, sArgb, strokeWidth, depthBias)
            }
        }
    }

    /**
     * Smooth 3D ellipsoid / sphere (zero sharp blocky corners) for character heads, bushes, tree crowns & globes.
     */
    fun emitDomeOrSphere3D(
        center: Vec3,
        rx: Float,
        ry: Float,
        rz: Float,
        yawRad: Float = 0f,
        color: Color,
        rings: Int = 3,
        sectors: Int = 8,
        ambient: Float = 0.58f,
        depthBias: Float = 0f
    ) {
        val cosY = cos(yawRad)
        val sinY = sin(yawRad)
        fun spherePt(lat: Float, lon: Float): Vec3 {
            val cl = cos(lat)
            val lx = rx * cl * cos(lon)
            val ly = ry * sin(lat)
            val lz = rz * cl * sin(lon)
            return Vec3(
                center.x + lx * cosY + lz * sinY,
                center.y + ly,
                center.z - lx * sinY + lz * cosY
            )
        }

        val totalRings = rings.coerceAtLeast(2)
        for (r in 0 until totalRings) {
            val lat0 = (-Math.PI / 2.0 + (r.toDouble() / totalRings) * Math.PI).toFloat()
            val lat1 = (-Math.PI / 2.0 + ((r + 1).toDouble() / totalRings) * Math.PI).toFloat()
            val midLat = (lat0 + lat1) * 0.5f

            for (s in 0 until sectors) {
                val lon0 = (s.toDouble() / sectors * 2.0 * Math.PI).toFloat()
                val lon1 = ((s + 1).toDouble() / sectors * 2.0 * Math.PI).toFloat()
                val midLon = (lon0 + lon1) * 0.5f

                val cMidLat = cos(midLat)
                val lnx = cMidLat * cos(midLon)
                val lny = sin(midLat)
                val lnz = cMidLat * sin(midLon)
                val worldNormal = Vec3(lnx * cosY + lnz * sinY, lny, -lnx * sinY + lnz * cosY).normalized()

                val p00 = spherePt(lat0, lon0)
                val p10 = spherePt(lat0, lon1)
                val p11 = spherePt(lat1, lon1)
                val p01 = spherePt(lat1, lon0)

                val faceCenter = Vec3(
                    (p00.x + p10.x + p11.x + p01.x) * 0.25f,
                    (p00.y + p10.y + p11.y + p01.y) * 0.25f,
                    (p00.z + p10.z + p11.z + p01.z) * 0.25f
                )
                if (worldNormal.dot(camera.eye - faceCenter) <= -0.05f) continue

                val col = shade(color, worldNormal, ambient = ambient)
                when {
                    r == 0 -> emitTri(p01, p11, Vec3(center.x, center.y - ry, center.z), col, depthBias = depthBias)
                    r == totalRings - 1 -> emitTri(p00, p10, Vec3(center.x, center.y + ry, center.z), col, depthBias = depthBias)
                    else -> emitQuad(p01, p11, p10, p00, col, depthBias = depthBias)
                }
            }
        }
    }

    /**
     * True 8-sided sculpted 3D wheel with rubber tire tread, recessed silver alloy rim, spinning spokes,
     * crimson brake caliper, and optional steering angle for front wheels.
     */
    fun emitWheel3D(
        center: Vec3,
        radius: Float,
        width: Float,
        yawRad: Float,
        wheelSpinRad: Float,
        tireColor: Color = Color(0xFF0F172A),
        rimColor: Color = Color(0xFFE2E8F0),
        isRightSide: Boolean,
        rollRad: Float = 0f,
        steerRad: Float = 0f,
        depthBias: Float = 0f
    ) {
        val effYaw = yawRad + steerRad
        val cosY = cos(effYaw)
        val sinY = sin(effYaw)
        val cosR = if (rollRad != 0f) cos(rollRad) else 1f
        val sinR = if (rollRad != 0f) sin(rollRad) else 0f

        fun pt(lx: Float, ly: Float, lz: Float): Vec3 {
            val rx = lx * cosR - ly * sinR
            val ry = lx * sinR + ly * cosR
            return Vec3(
                center.x + rx * cosY + lz * sinY,
                center.y + ry,
                center.z - rx * sinY + lz * cosY
            )
        }

        val sides = 8
        val hx = width * 0.5f
        val outerPts = Array(sides) { i ->
            val a = wheelSpinRad + i * (2.0 * Math.PI / sides).toFloat()
            pt(if (isRightSide) hx else -hx, radius * sin(a), radius * cos(a))
        }
        val innerPts = Array(sides) { i ->
            val a = wheelSpinRad + i * (2.0 * Math.PI / sides).toFloat()
            pt(if (isRightSide) -hx else hx, radius * sin(a), radius * cos(a))
        }

        // Rubber tire tread ring
        for (i in 0 until sides) {
            val next = (i + 1) % sides
            val aMid = wheelSpinRad + (i + 0.5f) * (2.0 * Math.PI / sides).toFloat()
            val ny = sin(aMid)
            val nz = cos(aMid)
            val worldN = Vec3(nz * sinY, ny, nz * cosY).normalized()
            val mid = Vec3(
                (outerPts[i].x + innerPts[next].x) * 0.5f,
                (outerPts[i].y + innerPts[next].y) * 0.5f,
                (outerPts[i].z + innerPts[next].z) * 0.5f
            )
            if (worldN.dot(camera.eye - mid) > -0.1f) {
                emitQuad(
                    outerPts[i],
                    outerPts[next],
                    innerPts[next],
                    innerPts[i],
                    fillArgb = shade(tireColor, worldN, 0.50f),
                    depthBias = depthBias
                )
            }
        }

        // Visible sidewall + alloy rim + crimson brake caliper + spinning spokes
        val sideNormal = Vec3(if (isRightSide) cosY else -cosY, 0f, if (isRightSide) -sinY else sinY).normalized()
        val tireSideArgb = shade(Color(0xFF1E293B), sideNormal, 0.55f)
        val rimSideArgb = shade(rimColor, sideNormal, 0.72f)
        val hubX = if (isRightSide) hx + 0.15f else -hx - 0.15f
        val hubCenter = pt(hubX, 0f, 0f)
        val rimRadius = radius * 0.62f

        for (i in 0 until sides) {
            val next = (i + 1) % sides
            emitTri(hubCenter, outerPts[i], outerPts[next], tireSideArgb, depthBias = depthBias)
            val a0 = wheelSpinRad + i * (2.0 * Math.PI / sides).toFloat()
            val a1 = wheelSpinRad + next * (2.0 * Math.PI / sides).toFloat()
            val r0 = pt(hubX + if (isRightSide) 0.12f else -0.12f, rimRadius * sin(a0), rimRadius * cos(a0))
            val r1 = pt(hubX + if (isRightSide) 0.12f else -0.12f, rimRadius * sin(a1), rimRadius * cos(a1))
            emitTri(hubCenter, r0, r1, rimSideArgb, depthBias = depthBias - 0.1f)
        }

        // Inner crimson brake caliper accent
        val calX = hubX + if (isRightSide) 0.24f else -0.24f
        emitQuad(
            pt(calX, radius * 0.44f, radius * 0.12f),
            pt(calX, radius * 0.44f, -radius * 0.24f),
            pt(calX, radius * 0.14f, -radius * 0.24f),
            pt(calX, radius * 0.14f, radius * 0.12f),
            fillArgb = Color(0xFFDC2626).toArgb(),
            depthBias = depthBias - 0.25f
        )

        // Spinning chrome spoke cross + center hub cap
        val spokeX = hubX + if (isRightSide) 0.35f else -0.35f
        val spokeArgb = Color.White.toArgb()
        for (s in 0 until 2) {
            val ang = wheelSpinRad + s * (Math.PI / 2.0).toFloat()
            val dy = rimRadius * 0.88f * sin(ang)
            val dz = rimRadius * 0.88f * cos(ang)
            val py = 0.72f * cos(ang)
            val pz = -0.72f * sin(ang)
            emitQuad(
                pt(spokeX, dy + py, dz + pz),
                pt(spokeX, -dy + py, -dz + pz),
                pt(spokeX, -dy - py, -dz - pz),
                pt(spokeX, dy - py, dz - pz),
                fillArgb = spokeArgb,
                depthBias = depthBias - 0.4f
            )
        }
    }

    fun emitPyramidRoof3D(
        baseCenter: Vec3,
        sizeX: Float,
        height: Float,
        sizeZ: Float,
        yawRad: Float,
        roofColor: Color,
        strokeColor: Color? = null,
        depthBias: Float = 0f
    ) {
        val hx = sizeX * 0.5f
        val hz = sizeZ * 0.5f
        val cosY = cos(yawRad)
        val sinY = sin(yawRad)

        fun pt(lx: Float, ly: Float, lz: Float) = Vec3(
            baseCenter.x + lx * cosY + lz * sinY,
            baseCenter.y + ly,
            baseCenter.z - lx * sinY + lz * cosY
        )

        val apex = pt(0f, height, 0f)
        val fl = pt(-hx, 0f, hz)
        val fr = pt(hx, 0f, hz)
        val br = pt(hx, 0f, -hz)
        val bl = pt(-hx, 0f, -hz)
        val sArgb = strokeColor?.toArgb() ?: 0

        val faces = listOf(
            Triple(fl, fr, apex) to Vec3(sinY, 0.7f, cosY).normalized(),
            Triple(fr, br, apex) to Vec3(cosY, 0.7f, -sinY).normalized(),
            Triple(br, bl, apex) to Vec3(-sinY, 0.7f, -cosY).normalized(),
            Triple(bl, fl, apex) to Vec3(-cosY, 0.7f, sinY).normalized()
        )
        faces.forEach { (pts, n) ->
            val mid = Vec3(
                (pts.first.x + pts.second.x + apex.x) / 3f,
                (pts.first.y + pts.second.y + apex.y) / 3f,
                (pts.first.z + pts.second.z + apex.z) / 3f
            )
            if (n.dot(camera.eye - mid) > -0.1f) {
                emitTri(
                    pts.first,
                    pts.second,
                    pts.third,
                    shade(roofColor, n),
                    sArgb,
                    if (sArgb != 0) 0.9f else 0f,
                    depthBias = depthBias
                )
            }
        }
    }

    fun emitOctagonPrism3D(
        center: Vec3,
        radius: Float,
        height: Float,
        topColor: Color,
        sideColor: Color,
        rimColor: Color = Color.White,
        rimStrokeWidth: Float = 1.4f,
        topLabel: String? = null,
        depthBias: Float = 0f
    ) {
        val topY = center.y + height * 0.5f
        val botY = center.y - height * 0.5f
        val topPts = Array(8) { i ->
            val a = Math.toRadians(22.5 + i * 45.0)
            Vec3(center.x + (radius * cos(a)).toFloat(), topY, center.z + (radius * sin(a)).toFloat())
        }
        val botPts = Array(8) { i ->
            val a = Math.toRadians(22.5 + i * 45.0)
            Vec3(center.x + (radius * cos(a)).toFloat(), botY, center.z + (radius * sin(a)).toFloat())
        }

        for (i in 0 until 8) {
            val next = (i + 1) % 8
            val mid = Vec3(
                (topPts[i].x + topPts[next].x) * 0.5f,
                center.y,
                (topPts[i].z + topPts[next].z) * 0.5f
            )
            val normal = Vec3(mid.x - center.x, 0f, mid.z - center.z).normalized()
            if (normal.dot(camera.eye - mid) > 0f) {
                emitQuad(topPts[i], topPts[next], botPts[next], botPts[i], shade(sideColor, normal), depthBias = depthBias)
            }
        }

        val rimArgb = rimColor.toArgb()
        val topArgb = shade(topColor, WORLD_UP, 0.68f)
        for (i in 0 until 8) {
            val next = (i + 1) % 8
            emitTri(Vec3(center.x, topY, center.z), topPts[i], topPts[next], topArgb, rimArgb, rimStrokeWidth, depthBias = depthBias)
        }
        if (topLabel != null) {
            emitQuad(
                Vec3(center.x - 10f, topY + 0.5f, center.z + 10f),
                Vec3(center.x + 10f, topY + 0.5f, center.z + 10f),
                Vec3(center.x + 10f, topY + 0.5f, center.z - 10f),
                Vec3(center.x - 10f, topY + 0.5f, center.z - 10f),
                fillArgb = 0,
                depthBias = depthBias - 2f,
                label = topLabel,
                labelArgb = android.graphics.Color.WHITE,
                labelWorldScale = 12f
            )
        }
    }

    /**
     * Modular procedural building inspired by mrdoob/slop-newyork: crisp facade volume, cornice trim,
     * animated-look lit & reflective glass window grids on camera-facing walls, and optional awning/roof.
     */
    fun emitFacadeBuilding3D(
        baseCenter: Vec3,
        width: Float,
        height: Float,
        depth: Float,
        yawRad: Float = 0f,
        wallColor: Color,
        trimColor: Color,
        windowColor: Color = Color(0xFF38BDF8),
        cols: Int = 3,
        floors: Int = 3,
        gableRoofColor: Color? = null,
        awningColor: Color? = null,
        depthBias: Float = 0f
    ) {
        val bodyCenter = Vec3(baseCenter.x, baseCenter.y + height * 0.5f, baseCenter.z)
        emitBox3D(
            center = bodyCenter,
            sizeX = width,
            sizeY = height,
            sizeZ = depth,
            yawRad = yawRad,
            baseColor = wallColor,
            topColor = trimColor,
            depthBias = depthBias
        )
        // Cornice parapet trim
        emitBox3D(
            center = Vec3(baseCenter.x, baseCenter.y + height + 2.2f, baseCenter.z),
            sizeX = width + 3.4f,
            sizeY = 4.4f,
            sizeZ = depth + 3.4f,
            yawRad = yawRad,
            baseColor = trimColor,
            topColor = trimColor,
            depthBias = depthBias - 0.1f
        )
        if (gableRoofColor != null) {
            emitPyramidRoof3D(
                baseCenter = Vec3(baseCenter.x, baseCenter.y + height + 4.4f, baseCenter.z),
                sizeX = width + 5f,
                height = height * 0.28f,
                sizeZ = depth + 5f,
                yawRad = yawRad,
                roofColor = gableRoofColor,
                depthBias = depthBias - 0.2f
            )
        }

        val cosY = cos(yawRad)
        val sinY = sin(yawRad)
        val hx = width * 0.5f
        val hz = depth * 0.5f
        fun localPt(lx: Float, ly: Float, lz: Float) = Vec3(
            baseCenter.x + lx * cosY + lz * sinY,
            baseCenter.y + ly,
            baseCenter.z - lx * sinY + lz * cosY
        )

        val frontNormal = Vec3(sinY, 0f, cosY)
        val rightNormal = Vec3(cosY, 0f, -sinY)
        val camVec = camera.eye - bodyCenter

        // Optional storefront awning on front (+Z) face
        if (awningColor != null) {
            emitBox3D(
                center = localPt(0f, (height * 0.24f).coerceAtLeast(11f), hz + 3.5f),
                sizeX = width * 0.84f,
                sizeY = 3.2f,
                sizeZ = 7.5f,
                yawRad = yawRad,
                baseColor = awningColor,
                topColor = Color.White,
                depthBias = depthBias - 0.35f
            )
        }

        // Window grids on visible faces
        val safeCols = cols.coerceIn(1, 5)
        val safeFloors = floors.coerceIn(1, 7)
        val startFloorY = if (awningColor != null) height * 0.34f else height * 0.14f
        val spanY = (height * 0.90f - startFloorY).coerceAtLeast(6f)
        val winH = (spanY / safeFloors) * 0.56f
        val winW = (width / safeCols) * 0.52f

        val litGlass = Color(0xFFFEF08A)
        val coolGlass = windowColor

        if (frontNormal.dot(camVec) > 0f) {
            val fz = hz + 0.45f
            for (fl in 0 until safeFloors) {
                val wy = startFloorY + (fl + 0.5f) * (spanY / safeFloors)
                for (c in 0 until safeCols) {
                    val wx = -hx * 0.78f + (c + 0.5f) * (width * 0.78f * 2f / safeCols)
                    val isLit = (fl + c * 2) % 4 == 0
                    val argb = shade(if (isLit) litGlass else coolGlass, frontNormal, ambient = if (isLit) 0.82f else 0.62f)
                    emitQuad(
                        localPt(wx - winW * 0.5f, wy + winH * 0.5f, fz),
                        localPt(wx + winW * 0.5f, wy + winH * 0.5f, fz),
                        localPt(wx + winW * 0.5f, wy - winH * 0.5f, fz),
                        localPt(wx - winW * 0.5f, wy - winH * 0.5f, fz),
                        fillArgb = argb,
                        depthBias = depthBias - 0.4f
                    )
                }
            }
        } else {
            val bz = -hz - 0.45f
            val backNormal = Vec3(-sinY, 0f, -cosY)
            for (fl in 0 until safeFloors) {
                val wy = startFloorY + (fl + 0.5f) * (spanY / safeFloors)
                for (c in 0 until safeCols) {
                    val wx = -hx * 0.78f + (c + 0.5f) * (width * 0.78f * 2f / safeCols)
                    val isLit = (fl + c * 3) % 5 == 0
                    val argb = shade(if (isLit) litGlass else coolGlass, backNormal, ambient = if (isLit) 0.80f else 0.58f)
                    emitQuad(
                        localPt(wx + winW * 0.5f, wy + winH * 0.5f, bz),
                        localPt(wx - winW * 0.5f, wy + winH * 0.5f, bz),
                        localPt(wx - winW * 0.5f, wy - winH * 0.5f, bz),
                        localPt(wx + winW * 0.5f, wy - winH * 0.5f, bz),
                        fillArgb = argb,
                        depthBias = depthBias - 0.4f
                    )
                }
            }
        }

        val sideWinW = (depth / safeCols) * 0.48f
        if (rightNormal.dot(camVec) > 0f) {
            val rx = hx + 0.45f
            for (fl in 0 until safeFloors) {
                val wy = startFloorY + (fl + 0.5f) * (spanY / safeFloors)
                for (c in 0 until safeCols) {
                    val wz = -hz * 0.74f + (c + 0.5f) * (depth * 0.74f * 2f / safeCols)
                    val isLit = (fl * 2 + c) % 4 == 1
                    val argb = shade(if (isLit) litGlass else coolGlass, rightNormal, ambient = if (isLit) 0.80f else 0.60f)
                    emitQuad(
                        localPt(rx, wy + winH * 0.5f, wz + sideWinW * 0.5f),
                        localPt(rx, wy + winH * 0.5f, wz - sideWinW * 0.5f),
                        localPt(rx, wy - winH * 0.5f, wz - sideWinW * 0.5f),
                        localPt(rx, wy - winH * 0.5f, wz + sideWinW * 0.5f),
                        fillArgb = argb,
                        depthBias = depthBias - 0.4f
                    )
                }
            }
        } else {
            val lx = -hx - 0.45f
            val leftNormal = Vec3(-cosY, 0f, sinY)
            for (fl in 0 until safeFloors) {
                val wy = startFloorY + (fl + 0.5f) * (spanY / safeFloors)
                for (c in 0 until safeCols) {
                    val wz = -hz * 0.74f + (c + 0.5f) * (depth * 0.74f * 2f / safeCols)
                    val isLit = (fl + c) % 4 == 2
                    val argb = shade(if (isLit) litGlass else coolGlass, leftNormal, ambient = if (isLit) 0.80f else 0.58f)
                    emitQuad(
                        localPt(lx, wy + winH * 0.5f, wz - sideWinW * 0.5f),
                        localPt(lx, wy + winH * 0.5f, wz + sideWinW * 0.5f),
                        localPt(lx, wy - winH * 0.5f, wz + sideWinW * 0.5f),
                        localPt(lx, wy - winH * 0.5f, wz - sideWinW * 0.5f),
                        fillArgb = argb,
                        depthBias = depthBias - 0.4f
                    )
                }
            }
        }
    }

    /**
     * Soft PCF-inspired layered penumbra + core shadow on the terrain/road surface.
     */
    fun emitShadow3D(x: Float, y: Float, z: Float, rx: Float, rz: Float, alpha: Float = 0.22f) {
        val outer = Color(0f, 0f, 0f, (alpha * 0.40f).coerceIn(0.03f, 0.14f)).toArgb()
        val inner = Color(0f, 0f, 0f, (alpha * 0.78f).coerceIn(0.06f, 0.24f)).toArgb()
        val orx = rx * 1.22f
        val orz = rz * 1.22f
        emitQuad(
            Vec3(x - orx * 0.7f, y, z + orz * 0.7f),
            Vec3(x + orx * 0.9f, y, z + orz * 0.7f),
            Vec3(x + orx * 0.9f, y, z - orz * 0.7f),
            Vec3(x - orx * 0.7f, y, z - orz * 0.7f),
            fillArgb = outer,
            depthBias = 3.6f
        )
        emitQuad(
            Vec3(x - rx * 0.55f, y + 0.2f, z + rz * 0.55f),
            Vec3(x + rx * 0.75f, y + 0.2f, z + rz * 0.55f),
            Vec3(x + rx * 0.75f, y + 0.2f, z - rz * 0.55f),
            Vec3(x - rx * 0.55f, y + 0.2f, z - rz * 0.55f),
            fillArgb = inner,
            depthBias = 3.0f
        )
    }

    fun flushToCanvas(
        canvas: android.graphics.Canvas,
        fillPaint: Paint,
        strokePaint: Paint,
        textPaint: Paint
    ) {
        polys.sortWith { a, b -> b.depth.compareTo(a.depth) }
        val path = Path()
        for (i in 0 until polys.size) {
            val p = polys[i]
            if (p.isBloomHalo) {
                val baseAlpha = (p.fillArgb ushr 24) and 0xFF
                val rgb = p.fillArgb and 0x00FFFFFF
                fillPaint.color = ((baseAlpha * 0.28f).toInt().coerceIn(0, 255) shl 24) or rgb
                canvas.drawCircle(p.x0, p.y0, p.haloRadius, fillPaint)
                fillPaint.color = ((baseAlpha * 0.55f).toInt().coerceIn(0, 255) shl 24) or rgb
                canvas.drawCircle(p.x0, p.y0, p.haloRadius * 0.62f, fillPaint)
                fillPaint.color = (baseAlpha shl 24) or rgb
                canvas.drawCircle(p.x0, p.y0, p.haloRadius * 0.30f, fillPaint)
                continue
            }
            if (p.fillArgb != 0 || p.strokeArgb != 0) {
                path.rewind()
                path.moveTo(p.x0, p.y0)
                path.lineTo(p.x1, p.y1)
                path.lineTo(p.x2, p.y2)
                if (p.isQuad) {
                    path.lineTo(p.x3, p.y3)
                }
                path.close()
                if (p.fillArgb != 0) {
                    fillPaint.color = p.fillArgb
                    canvas.drawPath(path, fillPaint)
                }
                if (p.strokeArgb != 0 && p.strokeWidth > 0f) {
                    strokePaint.color = p.strokeArgb
                    strokePaint.strokeWidth = p.strokeWidth
                    canvas.drawPath(path, strokePaint)
                }
            }
            if (p.label != null && p.labelSize >= 7f) {
                textPaint.color = p.labelArgb
                textPaint.textSize = p.labelSize
                canvas.drawText(p.label, p.labelX, p.labelY + p.labelSize * 0.34f, textPaint)
            }
        }
    }
}
