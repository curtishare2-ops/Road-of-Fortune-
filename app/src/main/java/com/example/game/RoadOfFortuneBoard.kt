package com.example.game

import com.example.model.BoardTile
import com.example.model.CareerOption
import com.example.model.HouseOption
import com.example.model.LifeEventCard
import com.example.model.LifeStage
import com.example.model.PathChoice
import com.example.model.TileType

object RoadOfFortuneBoard {

    const val START_TILE = 0
    const val COLLEGE_START_TILE = 1
    const val COLLEGE_END_TILE = 10
    const val CAREER_START_TILE = 11
    const val CAREER_END_TILE = 18
    const val MERGE_TILE = 19
    const val RETIREMENT_TILE = 63

    val collegeCareers: List<CareerOption> = listOf(
        CareerOption("Neurosurgeon", 125_000, true, "MD"),
        CareerOption("AI Architect", 115_000, true, "Tech"),
        CareerOption("Aerospace Engineer", 105_000, true, "STEM"),
        CareerOption("Corporate Counsel", 100_000, true, "Law"),
        CareerOption("Creative Director", 90_000, true, "Design"),
        CareerOption("Marine Biologist", 85_000, true, "Science")
    )

    val tradeCareers: List<CareerOption> = listOf(
        CareerOption("Executive Chef", 75_000, false, "Food"),
        CareerOption("Fire Captain", 72_000, false, "Hero"),
        CareerOption("Pro Racer", 80_000, false, "Sport"),
        CareerOption("Touring Musician", 65_000, false, "Arts"),
        CareerOption("Sales Lead", 78_000, false, "Biz"),
        CareerOption("Master Carpenter", 70_000, false, "Craft")
    )

    val houseOptions: List<HouseOption> = listOf(
        HouseOption(
            name = "Starter Condo",
            cost = 90_000,
            resaleValue = 115_000,
            tagline = "Cozy city loft with rooftop garden"
        ),
        HouseOption(
            name = "Suburban Home",
            cost = 180_000,
            resaleValue = 230_000,
            tagline = "Sunny yard, picket fence & double garage"
        ),
        HouseOption(
            name = "Luxury Villa",
            cost = 320_000,
            resaleValue = 430_000,
            tagline = "Infinity pool, palm courtyard & ocean view"
        )
    )

    val lifeEventCards: List<LifeEventCard> = listOf(
        LifeEventCard("Viral Pet Video!", "Your pup learned to skateboard. Collect ad revenue!", 25_000),
        LifeEventCard("Emergency Root Canal", "Ouch! Emergency dental spa trip required.", -10_000),
        LifeEventCard("Food Truck Pop-Up Hits Big", "Your weekend taco stand sold out! Collect profits.", 30_000),
        LifeEventCard("Surprise Tax Refund", "Your accountant found hidden credits!", 18_000),
        LifeEventCard("Dropped Phone in Pool", "Splashdown! Upgrade to a waterproof phone.", -4_000),
        LifeEventCard("Won Local Bake-Off", "Blue ribbon sourdough! Collect prize money.", 12_000),
        LifeEventCard("Roof Leak Repair", "Stormy weather calls for shiny new shingles.", -15_000),
        LifeEventCard("Indie Game Goes Gold", "Side project topped the charts!", 40_000),
        LifeEventCard("Speeding Ticket", "Forgot to ease off the turbo pedal.", -5_000),
        LifeEventCard("Vintage Comic Find", "Found a mint #1 issue in the attic!", 22_000),
        LifeEventCard("Fancy Wedding Gift", "Splurged on a crystal espresso machine for friends.", -6_000),
        LifeEventCard("Solar Panel Rebate", "Clean energy savings pay off big!", 16_000),
        LifeEventCard("Car Tune-Up", "Fresh tires and glossy wax job.", -7_000),
        LifeEventCard("Game Show Winner!", "Nailed the bonus lightning round!", 35_000),
        LifeEventCard("Concert VIP Tickets", "Front row seats—totally worth it!", -8_000),
        LifeEventCard("Stock Dividend Surge", "Patient investing pays a juicy bonus!", 28_000),
        LifeEventCard("Gourmet Coffee Habit", "A year of oat-milk cortados adds up.", -3_000),
        LifeEventCard("Best Neighbor Award", "Community block party prize!", 10_000),
        LifeEventCard("Weekend Ski Trip", "Fresh powder and hot cocoa lodges.", -9_000),
        LifeEventCard("Startup Exit Bonus", "Early shares finally vested!", 50_000),
        LifeEventCard("Lost Luggage Fee", "Had to buy a whole vacation wardrobe.", -6_000),
        LifeEventCard("Patent Royalty Check", "Your kitchen gadget is a hit!", 24_000),
        LifeEventCard("Garage Band Reunion", "Sold out the local amphitheater!", 15_000),
        LifeEventCard("Home Gym Upgrade", "New smart bike and kettlebells.", -5_000)
    )

    val tiles: List<BoardTile> = buildBoardTiles()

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

    private fun buildBoardTiles(): List<BoardTile> {
        val list = ArrayList<BoardTile>(64)

        // 0: Start Junction
        list += BoardTile(
            index = 0,
            title = "Start Junction",
            subtitle = "College or Career?",
            type = TileType.START,
            stage = LifeStage.START_FORK,
            normX = 0.24f,
            normY = 0.92f
        )

        // 1..10: College Branch (left scenic loop curving up to merge at 19)
        val collegeCoords = listOf(
            0.13f to 0.89f, // 1
            0.09f to 0.84f, // 2
            0.10f to 0.78f, // 3
            0.14f to 0.73f, // 4
            0.19f to 0.69f, // 5
            0.25f to 0.66f, // 6
            0.31f to 0.64f, // 7
            0.36f to 0.63f, // 8
            0.41f to 0.62f, // 9
            0.46f to 0.61f  // 10 STOP: Graduation & Degree Career
        )
        val collegeNames = listOf(
            "Campus Move-In" to "Meet dorm mates",
            "All-Nighter Coffee" to "Draw Event",
            "Dean's Honor Roll" to "Bonus scholarship",
            "Campus Hackathon" to "Draw Event",
            "Spring Break Roadtrip" to "Draw Event",
            "Research Lab Gig" to "Draw Event",
            "Senior Thesis" to "Draw Event",
            "Alumni Mixer" to "Draw Event",
            "Finals Week" to "Almost there!",
            "Graduation Day!" to "Pick Degree Career"
        )
        for (i in 0 until 10) {
            val idx = 1 + i
            val type = if (idx == COLLEGE_END_TILE) TileType.STOP_CAREER else TileType.LIFE_EVENT
            list += BoardTile(
                index = idx,
                title = collegeNames[i].first,
                subtitle = collegeNames[i].second,
                type = type,
                stage = LifeStage.START_FORK,
                normX = collegeCoords[i].first,
                normY = collegeCoords[i].second,
                nextTile = if (idx == COLLEGE_END_TILE) MERGE_TILE else idx + 1
            )
        }

        // 11..18: Career Fast-Track Branch (right loop curving up to merge at 19)
        val careerCoords = listOf(
            0.36f to 0.92f, // 11
            0.48f to 0.91f, // 12 STOP: Pick Career
            0.60f to 0.88f, // 13 Payday
            0.70f to 0.84f, // 14 Event
            0.73f to 0.78f, // 15 Event
            0.69f to 0.72f, // 16 Payday
            0.62f to 0.67f, // 17 Event
            0.55f to 0.63f  // 18 Event -> merges to 19
        )
        val careerSpecs = listOf(
            Triple("Job Fair", "First steps!", TileType.LIFE_EVENT),
            Triple("First Career!", "Pick Career Card", TileType.STOP_CAREER),
            Triple("First Payday!", "Collect Salary", TileType.PAYDAY),
            Triple("Side Hustle", "Draw Event", TileType.LIFE_EVENT),
            Triple("Team Outing", "Draw Event", TileType.LIFE_EVENT),
            Triple("Payday!", "Collect Salary", TileType.PAYDAY),
            Triple("Big Presentation", "Draw Event", TileType.LIFE_EVENT),
            Triple("Highway Merge", "Draw Event", TileType.LIFE_EVENT)
        )
        for (i in 0 until 8) {
            val idx = 11 + i
            list += BoardTile(
                index = idx,
                title = careerSpecs[i].first,
                subtitle = careerSpecs[i].second,
                type = careerSpecs[i].third,
                stage = LifeStage.EARLY_CAREER,
                normX = careerCoords[i].first,
                normY = careerCoords[i].second,
                nextTile = if (idx == CAREER_END_TILE) MERGE_TILE else idx + 1
            )
        }

        // 19..63: Main Winding Highway to Retirement Estates
        val mainCoords = listOf(
            0.49f to 0.57f, // 19 Merge Payday
            0.56f to 0.55f, // 20
            0.64f to 0.54f, // 21
            0.72f to 0.54f, // 22 Payday
            0.80f to 0.55f, // 23
            0.87f to 0.54f, // 24
            0.90f to 0.49f, // 25
            0.88f to 0.44f, // 26 STOP: Wedding Bell Chapel
            0.82f to 0.41f, // 27 Payday
            0.74f to 0.41f, // 28
            0.66f to 0.42f, // 29
            0.58f to 0.43f, // 30
            0.50f to 0.43f, // 31 Payday
            0.42f to 0.42f, // 32
            0.34f to 0.41f, // 33 STOP: Dream Real Estate (Buy House)
            0.26f to 0.41f, // 34
            0.18f to 0.42f, // 35 Payday
            0.12f to 0.40f, // 36
            0.10f to 0.35f, // 37
            0.13f to 0.30f, // 38
            0.20f to 0.28f, // 39 Payday
            0.28f to 0.28f, // 40 STOP: Stork & Pet Park (Family Spin)
            0.36f to 0.29f, // 41
            0.44f to 0.30f, // 42
            0.52f to 0.30f, // 43 Payday
            0.60f to 0.29f, // 44
            0.68f to 0.28f, // 45
            0.76f to 0.27f, // 46
            0.84f to 0.25f, // 47 Payday
            0.89f to 0.21f, // 48
            0.87f to 0.16f, // 49
            0.80f to 0.14f, // 50
            0.72f to 0.14f, // 51 Payday
            0.64f to 0.15f, // 52
            0.56f to 0.16f, // 53
            0.48f to 0.16f, // 54
            0.40f to 0.15f, // 55 Payday
            0.32f to 0.14f, // 56
            0.24f to 0.13f, // 57
            0.18f to 0.10f, // 58
            0.23f to 0.06f, // 59 Payday
            0.31f to 0.05f, // 60
            0.39f to 0.06f, // 61
            0.46f to 0.06f, // 62
            0.54f to 0.07f  // 63 RETIREMENT ESTATES
        )

        for (offset in mainCoords.indices) {
            val idx = MERGE_TILE + offset
            val stage = when {
                idx <= 25 -> LifeStage.EARLY_CAREER
                idx <= 45 -> LifeStage.FAMILY_AND_HOME
                idx < RETIREMENT_TILE -> LifeStage.MID_LIFE_WINDFALLS
                else -> LifeStage.RETIREMENT
            }
            val (title, subtitle, type) = when (idx) {
                19 -> Triple("Career Merge Payday", "Collect Salary", TileType.PAYDAY)
                22 -> Triple("Payday!", "Collect Salary", TileType.PAYDAY)
                26 -> Triple("Wedding Chapel", "Get Married!", TileType.STOP_MARRIAGE)
                27 -> Triple("Honeymoon Payday", "Collect Salary", TileType.PAYDAY)
                31 -> Triple("Payday!", "Collect Salary", TileType.PAYDAY)
                33 -> Triple("Dream Real Estate", "Buy a House!", TileType.STOP_HOUSE)
                35 -> Triple("Payday!", "Collect Salary", TileType.PAYDAY)
                39 -> Triple("Payday!", "Collect Salary", TileType.PAYDAY)
                40 -> Triple("Family & Pet Park", "Spin for Family!", TileType.STOP_FAMILY)
                43 -> Triple("Payday!", "Collect Salary", TileType.PAYDAY)
                47 -> Triple("Mid-Life Payday", "Collect Salary", TileType.PAYDAY)
                51 -> Triple("Payday!", "Collect Salary", TileType.PAYDAY)
                55 -> Triple("Windfall Payday", "Collect Salary", TileType.PAYDAY)
                59 -> Triple("Golden Payday", "Collect Salary", TileType.PAYDAY)
                63 -> Triple("Retirement Estates", "Final Destination!", TileType.RETIREMENT)
                else -> {
                    val flavor = when (idx % 5) {
                        0 -> "Sunny Boulevard"
                        1 -> "Lucky Clover Lane"
                        2 -> "Fortune Plaza"
                        3 -> "Breezy Overlook"
                        else -> "Rainbow Crossing"
                    }
                    Triple(flavor, "Draw Life Event", TileType.LIFE_EVENT)
                }
            }
            list += BoardTile(
                index = idx,
                title = title,
                subtitle = subtitle,
                type = type,
                stage = stage,
                normX = mainCoords[offset].first,
                normY = mainCoords[offset].second,
                nextTile = if (idx == RETIREMENT_TILE) null else idx + 1
            )
        }

        return list
    }
}
