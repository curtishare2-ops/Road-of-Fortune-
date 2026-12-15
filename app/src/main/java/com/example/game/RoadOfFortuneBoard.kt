package com.example.game

import com.example.model.BoardTile
import com.example.model.CareerOption
import com.example.model.HouseOption
import com.example.model.HousingTier
import com.example.model.LifeEventCard
import com.example.model.LifeStage
import com.example.model.PathChoice
import com.example.model.TileType
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

data class RouteSample(
    val x: Float,
    val y: Float,
    val z: Float,
    val yawRad: Float
)

object RoadOfFortuneBoard {

    const val START_TILE = 0
    const val COLLEGE_START_TILE = 1
    const val COLLEGE_END_TILE = 36
    const val CAREER_START_TILE = 37
    const val CAREER_END_TILE = 60
    const val MERGE_TILE = 61
    const val RETIREMENT_TILE = 489

    const val WORLD_HALF_EXTENT = 1350f
    const val COLLEGE_STUDENT_LOAN = 50_000
    const val BANK_LOAN_INCREMENT = 50_000

    // --- Rebalanced Classic Game of Life Economy ---

    val collegeCareers: List<CareerOption> = listOf(
        CareerOption("Doctor / Surgeon", 115_000, requiresCollege = true, badge = "MD"),
        CareerOption("Neurosurgeon", 120_000, requiresCollege = true, badge = "MD+"),
        CareerOption("Lawyer", 90_000, requiresCollege = true, badge = "JD"),
        CareerOption("Software Engineer", 80_000, requiresCollege = true, badge = "TECH"),
        CareerOption("Accountant", 70_000, requiresCollege = true, badge = "CPA"),
        CareerOption("Teacher", 50_000, requiresCollege = true, badge = "EDU")
    )

    val tradeCareers: List<CareerOption> = listOf(
        CareerOption("Athlete / Entertainer", 80_000, requiresCollege = false, badge = "STAR", highTaxVolatility = true),
        CareerOption("Salesperson", 60_000, requiresCollege = false, badge = "BIZ"),
        CareerOption("Police Officer", 55_000, requiresCollege = false, badge = "HERO"),
        CareerOption("Mechanic / Technician", 50_000, requiresCollege = false, badge = "TECH"),
        CareerOption("Artist", 40_000, requiresCollege = false, badge = "ARTS")
    )

    val starterHouses: List<HouseOption> = listOf(
        HouseOption(
            name = "Cozy Studio Condo",
            cost = 80_000,
            resaleValue = 100_000,
            tagline = "Bright starter loft near the plaza",
            tier = HousingTier.STARTER
        ),
        HouseOption(
            name = "Bungalow Cottage",
            cost = 110_000,
            resaleValue = 135_000,
            tagline = "White picket fence & sunny porch",
            tier = HousingTier.STARTER
        ),
        HouseOption(
            name = "Townhouse Loft",
            cost = 140_000,
            resaleValue = 175_000,
            tagline = "Two-story brick townhome",
            tier = HousingTier.STARTER
        )
    )

    val familyHouses: List<HouseOption> = listOf(
        HouseOption(
            name = "Suburban Colonial",
            cost = 180_000,
            resaleValue = 230_000,
            tagline = "Spacious lawn & double garage",
            tier = HousingTier.FAMILY
        ),
        HouseOption(
            name = "Ranch Residence",
            cost = 230_000,
            resaleValue = 290_000,
            tagline = "Family Valley hillside retreat",
            tier = HousingTier.FAMILY
        ),
        HouseOption(
            name = "Brick Tudor Home",
            cost = 280_000,
            resaleValue = 355_000,
            tagline = "Four bedrooms & sunlit sunroom",
            tier = HousingTier.FAMILY
        )
    )

    val luxuryHouses: List<HouseOption> = listOf(
        HouseOption(
            name = "Oceanview Villa",
            cost = 350_000,
            resaleValue = 450_000,
            tagline = "Infinity pool & coastal terrace",
            tier = HousingTier.LUXURY
        ),
        HouseOption(
            name = "Hilltop Manor",
            cost = 425_000,
            resaleValue = 550_000,
            tagline = "Grand courtyard & palm drive",
            tier = HousingTier.LUXURY
        ),
        HouseOption(
            name = "Beverly Grand Estate",
            cost = 500_000,
            resaleValue = 660_000,
            tagline = "Landmark estate overlooking the bay",
            tier = HousingTier.LUXURY
        )
    )

    val houseOptions: List<HouseOption> = starterHouses + familyHouses + luxuryHouses

    fun housesForTile(tileIndex: Int): List<HouseOption> = when {
        tileIndex < 220 -> starterHouses
        tileIndex < 355 -> familyHouses
        else -> luxuryHouses
    }

    fun housingTierLabel(tileIndex: Int): String = when {
        tileIndex < 220 -> "Starter Homes ($80K–$140K)"
        tileIndex < 355 -> "Family Homes ($180K–$280K)"
        else -> "Luxury Estates ($350K–$500K)"
    }

    // Life Events scaled strictly to $5,000 - $35,000
    val lifeEventCards: List<LifeEventCard> = listOf(
        LifeEventCard("Viral Pet Video!", "Your pup skateboarded into stardom!", 20_000),
        LifeEventCard("Emergency Root Canal", "Ouch! Quick dental rescue.", -10_000),
        LifeEventCard("Weekend Food Truck", "Sold out artisan tacos at the park!", 25_000),
        LifeEventCard("Surprise Tax Refund", "Your CPA uncovered hidden deductions!", 15_000),
        LifeEventCard("Pool Splashdown", "Dropped phone in the pool—replacement needed.", -5_000),
        LifeEventCard("Bake-Off Champion", "Won the Golden Whisk trophy!", 12_000),
        LifeEventCard("Storm Roof Repair", "Replaced weathered shingles.", -15_000),
        LifeEventCard("Indie App Hit", "Weekend app topped the store charts!", 35_000),
        LifeEventCard("Speeding Ticket", "Forgot to ease off in the suburbs.", -5_000),
        LifeEventCard("Attic Comic Find", "Mint-condition #1 collector issue!", 18_000),
        LifeEventCard("Wedding Gift Splurge", "Bought friends a crystal espresso bar.", -6_000),
        LifeEventCard("Solar Rebate Check", "Clean rooftop energy pays back!", 15_000),
        LifeEventCard("Car Tune-Up", "Fresh tires, alignment & wax job.", -7_000),
        LifeEventCard("Game Show Spin!", "Nailed the lightning bonus round!", 30_000),
        LifeEventCard("Front-Row Concert", "VIP passes for the big tour!", -8_000),
        LifeEventCard("Dividend Payout", "Quarterly portfolio surge!", 22_000),
        LifeEventCard("Gourmet Coffee Year", "Artisan oat-milk lattes added up.", -5_000),
        LifeEventCard("Best Neighbor Award", "Block party community prize!", 10_000),
        LifeEventCard("Mountain Ski Trip", "Cozy lodge weekend & lift passes.", -10_000),
        LifeEventCard("Patent Royalty", "Your kitchen gadget is everywhere!", 28_000),
        LifeEventCard("Lost Luggage Fee", "Emergency vacation wardrobe.", -6_000),
        LifeEventCard("Garage Band Reunion", "Sold out the waterfront amphitheater!", 15_000),
        LifeEventCard("Home Gym Setup", "New smart bike & dumbbells.", -8_000),
        LifeEventCard("Charity Auction Win", "Resold rare vintage poster!", 24_000),
        LifeEventCard("Car Insurance Deductible", "Minor fender-bender downtown.", -12_000),
        LifeEventCard("Freelance Consulting", "Weekend design sprint paid off!", 16_000)
    )

    // --- 3D World Terrain & River Height Functions (Shared by Board & 3D Renderer) ---

    fun riverCenterZ(x: Float): Float = -430f + 135f * sin(x * 0.0024f)

    fun isInRiver(x: Float, z: Float): Boolean {
        val rz = riverCenterZ(x)
        return kotlin.math.abs(z - rz) < 95f
    }

    fun isInOceanBay(x: Float, z: Float): Boolean {
        return z < -1230f || (x > 1220f && z < -450f)
    }

    fun terrainHeight(x: Float, z: Float): Float {
        if (isInOceanBay(x, z)) return -26f
        val distToRiver = kotlin.math.abs(z - riverCenterZ(x))
        val rollingHill = (
            18f * sin(x * 0.0023f + 0.5f) * cos(z * 0.0021f - 0.3f) +
                14f * cos((x + z) * 0.0017f) +
                16f
            ).coerceAtLeast(4f)
        if (distToRiver < 120f) {
            val t = ((distToRiver - 68f) / 52f).coerceIn(0f, 1f)
            return -22f * (1f - t) + rollingHill * t
        }
        return rollingHill
    }

    fun roadDeckHeight(x: Float, z: Float): Float {
        val distToRiver = kotlin.math.abs(z - riverCenterZ(x))
        val terrain = terrainHeight(x, z)
        return if (distToRiver < 145f) {
            // Smooth bridge arch over the river!
            val archT = 1f - (distToRiver / 145f).coerceIn(0f, 1f)
            max(terrain + 6f, 12f + 26f * archT)
        } else {
            terrain + 6f
        }
    }

    val tiles: List<BoardTile> = build490BoardTiles()

    fun getTile(index: Int): BoardTile = tiles[index.coerceIn(0, RETIREMENT_TILE)]

    fun nextTileIndex(currentIndex: Int, pathChoice: PathChoice): Int {
        return when (currentIndex) {
            START_TILE -> if (pathChoice == PathChoice.COLLEGE) COLLEGE_START_TILE else CAREER_START_TILE
            COLLEGE_END_TILE -> MERGE_TILE
            CAREER_END_TILE -> MERGE_TILE
            RETIREMENT_TILE -> RETIREMENT_TILE
            else -> (currentIndex + 1).coerceAtMost(RETIREMENT_TILE)
        }
    }

    /**
     * Builds the exact ordered sequence of tile indices from [fromTile] to [toTile] along the board graph.
     */
    fun buildTileRoute(fromTile: Int, toTile: Int, pathChoice: PathChoice): List<Int> {
        val start = fromTile.coerceIn(0, RETIREMENT_TILE)
        val end = toTile.coerceIn(0, RETIREMENT_TILE)
        if (start == end) return listOf(start)

        // If moving forward along the directed graph, step via nextTileIndex
        val route = ArrayList<Int>(32)
        route += start
        var cur = start
        var guard = 0
        while (cur != end && guard < 500) {
            val next = nextTileIndex(cur, pathChoice)
            if (next == cur) break
            route += next
            cur = next
            guard++
        }
        if (cur == end) return route

        // Fallback if a state jump occurred (e.g., teleport/rejoin): jump directly cleanly
        return listOf(start, end)
    }

    /**
     * Smooth 3D Catmull-Rom spline sampling along [route] at continuous [progress] in 0..(route.size - 1).
     */
    fun sampleRouteTransform(route: List<Int>, progress: Float): RouteSample {
        if (route.isEmpty()) {
            val t = getTile(0)
            return RouteSample(t.worldX, t.worldY, t.worldZ, t.yawRad)
        }
        if (route.size == 1) {
            val t = getTile(route[0])
            return RouteSample(t.worldX, t.worldY, t.worldZ, t.yawRad)
        }

        val maxIdx = route.lastIndex
        val clamped = progress.coerceIn(0f, maxIdx.toFloat())
        val seg = floor(clamped).toInt().coerceIn(0, maxIdx - 1)
        val frac = (clamped - seg).coerceIn(0f, 1f)

        val p0 = getTile(route[(seg - 1).coerceAtLeast(0)])
        val p1 = getTile(route[seg])
        val p2 = getTile(route[(seg + 1).coerceAtMost(maxIdx)])
        val p3 = getTile(route[(seg + 2).coerceAtMost(maxIdx)])

        fun catmull(a: Float, b: Float, c: Float, d: Float, t: Float): Float {
            val t2 = t * t
            val t3 = t2 * t
            return 0.5f * (
                (2f * b) +
                    (-a + c) * t +
                    (2f * a - 5f * b + 4f * c - d) * t2 +
                    (-a + 3f * b - 3f * c + d) * t3
                )
        }

        fun catmullDeriv(a: Float, b: Float, c: Float, d: Float, t: Float): Float {
            val t2 = t * t
            return 0.5f * (
                (-a + c) +
                    2f * (2f * a - 5f * b + 4f * c - d) * t +
                    3f * (-a + 3f * b - 3f * c + d) * t2
                )
        }

        val x = catmull(p0.worldX, p1.worldX, p2.worldX, p3.worldX, frac)
        val z = catmull(p0.worldZ, p1.worldZ, p2.worldZ, p3.worldZ, frac)
        val y = catmull(p0.worldY, p1.worldY, p2.worldY, p3.worldY, frac)
        val dx = catmullDeriv(p0.worldX, p1.worldX, p2.worldX, p3.worldX, frac)
        val dz = catmullDeriv(p0.worldZ, p1.worldZ, p2.worldZ, p3.worldZ, frac)
        val yaw = if (dx * dx + dz * dz > 1e-4f) {
            atan2(dx.toDouble(), dz.toDouble()).toFloat()
        } else {
            p2.yawRad
        }
        return RouteSample(x, y, z, yaw)
    }

    private fun build490BoardTiles(): List<BoardTile> {
        val list = ArrayList<BoardTile>(490)

        // 0: Start Junction
        val startX = -760f
        val startZ = 980f

        // 1..36: College District Loop (36 tiles around University Campus)
        val collegeWaypoints = listOf(
            -760f to 980f,
            -980f to 960f,
            -1160f to 780f,
            -1180f to 520f,
            -1040f to 310f,
            -780f to 270f,
            -560f to 390f,
            -420f to 520f
        )
        val collegePts = samplePolylineEqually(collegeWaypoints, 37).drop(1) // 36 points

        // 37..60: Career Fast-Track (24 tiles around Starter Plaza)
        val careerWaypoints = listOf(
            -760f to 980f,
            -500f to 1050f,
            -220f to 1010f,
            -130f to 800f,
            -260f to 620f,
            -400f to 530f
        )
        val careerPts = samplePolylineEqually(careerWaypoints, 25).drop(1) // 24 points

        // 61..489: Main Winding 6-Zone Multi-Stage Highway (429 tiles)
        val mainWaypoints = listOf(
            // Merge into Starter Suburbs (61..145)
            -380f to 490f,
            -140f to 440f,
            120f to 520f,
            340f to 720f,
            160f to 940f,
            380f to 1080f,
            720f to 1040f,
            960f to 860f,
            1060f to 600f,
            // Downtown Career Zone (146..245)
            1020f to 320f,
            760f to 220f,
            460f to 320f,
            240f to 210f,
            120f to 20f,
            360f to -110f,
            740f to -80f,
            1060f to 20f,
            1160f to -180f,
            // Cross Stone Arch Bridge #1 into Family Valley (246..340)
            920f to -280f,
            600f to -240f,
            460f to -340f, // crosses river
            260f to -180f,
            -60f to -60f,
            -380f to -160f,
            -700f to -60f,
            -980f to -180f,
            -1140f to -380f,
            // Cross Red Suspension Bridge #2 into Coastline Strip (341..425)
            -980f to -600f, // crosses river
            -1120f to -840f,
            -840f to -1020f,
            -480f to -860f,
            -140f to -1040f,
            240f to -860f,
            600f to -1040f,
            960f to -980f,
            // Golden Years Ridge & Grand Finale (426..489)
            1140f to -760f,
            960f to -580f,
            640f to -640f,
            300f to -680f,
            -20f to -740f,
            -260f to -1120f,
            160f to -1160f,
            560f to -1140f,
            880f to -1060f
        )
        val mainPts = samplePolylineEqually(mainWaypoints, 429)

        // Helper for normalized 0..1 coords
        fun norm(v: Float): Float = ((v + WORLD_HALF_EXTENT) / (WORLD_HALF_EXTENT * 2f)).coerceIn(0.02f, 0.98f)

        // Add Start Tile 0
        list += BoardTile(
            index = 0,
            title = "Start Junction",
            subtitle = "College ($50K Loan) or Career?",
            type = TileType.START,
            stage = LifeStage.COLLEGE_DISTRICT,
            worldX = startX,
            worldY = roadDeckHeight(startX, startZ),
            worldZ = startZ,
            yawRad = 0f,
            normX = norm(startX),
            normY = norm(startZ),
            nextTile = null
        )

        // Add College Branch 1..36
        for (i in collegePts.indices) {
            val idx = 1 + i
            val (px, pz) = collegePts[i]
            val nextPt = if (i + 1 < collegePts.size) collegePts[i + 1] else mainPts.first()
            val yaw = atan2((nextPt.first - px).toDouble(), (nextPt.second - pz).toDouble()).toFloat()

            val (type, title, subtitle) = when {
                idx == COLLEGE_END_TILE -> Triple(TileType.STOP_CAREER, "Graduation Day!", "Pick a Degree Career")
                idx == 14 || idx == 28 -> Triple(TileType.PAYDAY, "Campus Stipend", "Pre-grad grant")
                idx == 20 -> Triple(TileType.STOCK_INVEST, "Campus Startup", "Invest or Collect")
                idx == 24 -> Triple(TileType.TAXES_DUE, "Book & Lab Fees", "Campus fees due")
                else -> Triple(TileType.LIFE_EVENT, "Campus Life", "Draw Fortune Card")
            }

            list += BoardTile(
                index = idx,
                title = title,
                subtitle = subtitle,
                type = type,
                stage = LifeStage.COLLEGE_DISTRICT,
                worldX = px,
                worldY = roadDeckHeight(px, pz),
                worldZ = pz,
                yawRad = yaw,
                normX = norm(px),
                normY = norm(pz),
                nextTile = if (idx == COLLEGE_END_TILE) MERGE_TILE else idx + 1
            )
        }

        // Add Career Fast-Track Branch 37..60
        for (i in careerPts.indices) {
            val idx = CAREER_START_TILE + i
            val (px, pz) = careerPts[i]
            val nextPt = if (i + 1 < careerPts.size) careerPts[i + 1] else mainPts.first()
            val yaw = atan2((nextPt.first - px).toDouble(), (nextPt.second - pz).toDouble()).toFloat()

            val (type, title, subtitle) = when (idx) {
                39 -> Triple(TileType.STOP_CAREER, "First Job Fair!", "Pick Career Card")
                46, 58 -> Triple(TileType.PAYDAY, "Payday!", "Collect Career Salary")
                51 -> Triple(TileType.TAXES_DUE, "Payroll Taxes", "Proportional tax")
                54 -> Triple(TileType.STOCK_INVEST, "Index Fund", "Invest or Collect")
                else -> Triple(TileType.LIFE_EVENT, "Early Hustle", "Draw Fortune Card")
            }

            list += BoardTile(
                index = idx,
                title = title,
                subtitle = subtitle,
                type = type,
                stage = LifeStage.COLLEGE_DISTRICT,
                worldX = px,
                worldY = roadDeckHeight(px, pz),
                worldZ = pz,
                yawRad = yaw,
                normX = norm(px),
                normY = norm(pz),
                nextTile = if (idx == CAREER_END_TILE) MERGE_TILE else idx + 1
            )
        }

        // Add Main Highway 61..489
        // Payday every 14 spaces: 61, 75, 89, 103, 117, 131, 145, ... 481
        val paydaySet = (MERGE_TILE until RETIREMENT_TILE step 14).toSet()
        val stockTiles = setOf(82, 112, 166, 194, 224, 254, 286, 334, 362, 404, 434, 462)
        val taxTiles = setOf(98, 138, 180, 210, 240, 278, 320, 350, 398, 446, 474)
        val nightSchoolTiles = setOf(152, 232)

        for (i in mainPts.indices) {
            val idx = MERGE_TILE + i
            val (px, pz) = mainPts[i]
            val nextPt = if (i + 1 < mainPts.size) mainPts[i + 1] else mainPts[i]
            val prevPt = if (i > 0) mainPts[i - 1] else mainPts[i]
            val yaw = atan2((nextPt.first - prevPt.first).toDouble(), (nextPt.second - prevPt.second).toDouble()).toFloat()

            val stage = when {
                idx <= 145 -> LifeStage.STARTER_SUBURBS
                idx <= 245 -> LifeStage.DOWNTOWN_CAREER
                idx <= 340 -> LifeStage.FAMILY_VALLEY
                idx <= 425 -> LifeStage.COASTLINE_STRIP
                else -> LifeStage.GOLDEN_YEARS
            }

            val (type, title, subtitle) = when {
                idx == RETIREMENT_TILE -> Triple(TileType.RETIREMENT, "Lindenwald Estates", "Grand Clubhouse Finish!")
                idx == 94 -> Triple(TileType.STOP_HOUSE, "Highland Suburbs Realty", "Buy Starter Home ($80K–$140K)")
                idx == 126 -> Triple(TileType.STOP_MARRIAGE, "Hamilton Chapel", "Get Married & Gift Spin!")
                idx == 190 -> Triple(TileType.STOP_CAREER, "Courthouse Square Recruiter", "Optional Career Switch")
                idx == 268 -> Triple(TileType.STOP_FAMILY, "Riverfront Family Park", "Spin for Pet, Baby, or Twins!")
                idx == 304 -> Triple(TileType.STOP_HOUSE, "Great Miami Valley Homes", "Upgrade Home ($180K–$280K)")
                idx == 378 -> Triple(TileType.STOP_FAMILY, "Highland Park Family Spin!", "More Backseat Pegs!")
                idx == 392 -> Triple(TileType.STOP_HOUSE, "Lindenwald Manor Realty", "Luxury Villas ($350K–$500K)")
                idx in paydaySet -> Triple(TileType.PAYDAY, "Payday!", "Collect Exact Salary")
                idx in nightSchoolTiles -> Triple(TileType.NIGHT_SCHOOL, "Night School & Promotion", "Earn a Raise or New Career!")
                idx in stockTiles -> Triple(TileType.STOCK_INVEST, "High St. Exchange", "Invest or Collect Dividend")
                idx in taxTiles -> Triple(TileType.TAXES_DUE, "Butler County Taxes Due", "Proportional Tax Deduction")
                else -> {
                    val streetName = when (stage) {
                        LifeStage.STARTER_SUBURBS -> "Highland Ave"
                        LifeStage.DOWNTOWN_CAREER -> "High St. Downtown"
                        LifeStage.FAMILY_VALLEY -> "Main St. Crossing"
                        LifeStage.COASTLINE_STRIP -> "Erie Blvd Strip"
                        else -> "Pleasant Ave"
                    }
                    Triple(TileType.LIFE_EVENT, streetName, "Draw Fortune Card")
                }
            }

            list += BoardTile(
                index = idx,
                title = title,
                subtitle = subtitle,
                type = type,
                stage = stage,
                worldX = px,
                worldY = roadDeckHeight(px, pz),
                worldZ = pz,
                yawRad = yaw,
                normX = norm(px),
                normY = norm(pz),
                nextTile = if (idx == RETIREMENT_TILE) null else idx + 1
            )
        }

        return list
    }

    private fun samplePolylineEqually(waypoints: List<Pair<Float, Float>>, count: Int): List<Pair<Float, Float>> {
        if (waypoints.size < 2 || count <= 1) return List(count) { waypoints.firstOrNull() ?: (0f to 0f) }

        val cumDist = FloatArray(waypoints.size)
        var total = 0f
        for (i in 1 until waypoints.size) {
            val dx = waypoints[i].first - waypoints[i - 1].first
            val dz = waypoints[i].second - waypoints[i - 1].second
            total += hypot(dx, dz)
            cumDist[i] = total
        }

        val result = ArrayList<Pair<Float, Float>>(count)
        var segIdx = 0
        for (k in 0 until count) {
            val targetDist = if (count == 1) 0f else total * k.toFloat() / (count - 1).toFloat()
            while (segIdx < cumDist.size - 2 && cumDist[segIdx + 1] < targetDist) {
                segIdx++
            }
            val segStart = cumDist[segIdx]
            val segEnd = cumDist[segIdx + 1]
            val t = if (segEnd > segStart) ((targetDist - segStart) / (segEnd - segStart)).coerceIn(0f, 1f) else 0f
            val a = waypoints[segIdx]
            val b = waypoints[segIdx + 1]
            result += (a.first + (b.first - a.first) * t) to (a.second + (b.second - a.second) * t)
        }
        return result
    }
}
