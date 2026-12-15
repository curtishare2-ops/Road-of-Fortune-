package com.example.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties

enum class CarColor(
    val displayName: String,
    val primaryColor: Color,
    val accentColor: Color,
    val darkShade: Color
) {
    RED("Ruby Racer", Color(0xFFEF4444), Color(0xFFFCA5A5), Color(0xFFB91C1C)),
    BLUE("Sky Cruiser", Color(0xFF2563EB), Color(0xFF93C5FD), Color(0xFF1D4ED8)),
    YELLOW("Sunburst", Color(0xFFFACC15), Color(0xFFFEF08A), Color(0xFFCA8A04)),
    GREEN("Emerald GT", Color(0xFF10B981), Color(0xFF6EE7B7), Color(0xFF047857)),
    PURPLE("Violet Dash", Color(0xFF8B5CF6), Color(0xFFC4B5FD), Color(0xFF6D28D9)),
    ORANGE("Tangerine", Color(0xFFF97316), Color(0xFFFDBA74), Color(0xFFC2410C));

    companion object {
        fun fromRaw(raw: String?): CarColor =
            entries.firstOrNull { it.name == raw } ?: RED
    }
}

enum class DriverGender(val displayName: String) {
    MALE("Male"),
    FEMALE("Female");

    companion object {
        fun fromRaw(raw: String?): DriverGender =
            entries.firstOrNull { it.name == raw } ?: FEMALE
    }
}

enum class HairStyle(val displayName: String, val hairColor: Color) {
    CLASSIC("Classic", Color(0xFF3E2723)),
    CURLY("Curly", Color(0xFF795548)),
    BOB("Golden", Color(0xFFD97706)),
    SPIKY("Midnight", Color(0xFF1E293B));

    companion object {
        fun fromRaw(raw: String?): HairStyle =
            entries.firstOrNull { it.name == raw } ?: CLASSIC
    }
}

enum class SkinTone(val displayName: String, val toneColor: Color) {
    LIGHT("Peach", Color(0xFFFDE2C8)),
    WARM("Honey", Color(0xFFE8B48A)),
    TAN("Caramel", Color(0xFFC68652)),
    DEEP("Espresso", Color(0xFF7B4B2A));

    companion object {
        fun fromRaw(raw: String?): SkinTone =
            entries.firstOrNull { it.name == raw } ?: WARM
    }
}

enum class BotPersonality(val displayName: String, val tagline: String) {
    NONE("Human", "You are in control"),
    RISK_TAKER("Risk-Taker", "Chases luxury estates & stock bets"),
    SAFE_SAVER("Safe Saver", "Protects cash & avoids extra debt"),
    CAREER_CLIMBER("Career Climber", "Always picks college & top promotions");

    companion object {
        fun fromRaw(raw: String?): BotPersonality =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class PathChoice {
    UNDECIDED,
    COLLEGE,
    CAREER;

    companion object {
        fun fromRaw(raw: String?): PathChoice =
            entries.firstOrNull { it.name == raw } ?: UNDECIDED
    }
}

enum class GameMap(
    val displayName: String,
    val subtitle: String,
    val unlocked: Boolean,
    val badgeText: String,
    val accentColorHex: Long
) {
    HAMILTON_OH(
        displayName = "Hamilton, Ohio",
        subtitle = "Butler County Courthouse • Great Miami River • High St. Strip",
        unlocked = true,
        badgeText = "ACTIVE MAP",
        accentColorHex = 0xFF2563EB
    ),
    NEW_YORK(
        displayName = "New York Skyline",
        subtitle = "Midtown avenues, Central Park & suspension bridge",
        unlocked = false,
        badgeText = "COMING SOON",
        accentColorHex = 0xFF0EA5E9
    ),
    TOKYO_METRO(
        displayName = "Tokyo Metro",
        subtitle = "Neon crossings, shrine gardens & harbor towers",
        unlocked = false,
        badgeText = "COMING SOON",
        accentColorHex = 0xFFEC4899
    ),
    COASTAL_RESORT(
        displayName = "Coastal Resort",
        subtitle = "Oceanfront boardwalk, marinas & palm estates",
        unlocked = false,
        badgeText = "COMING SOON",
        accentColorHex = 0xFF10B981
    );

    companion object {
        fun fromRaw(raw: String?): GameMap =
            entries.firstOrNull { it.name == raw } ?: HAMILTON_OH
    }
}

enum class LifeStage(val label: String) {
    COLLEGE_DISTRICT("West Side & Miami"),
    STARTER_SUBURBS("Highland Suburbs"),
    DOWNTOWN_CAREER("Courthouse & High St."),
    FAMILY_VALLEY("Great Miami Valley"),
    COASTLINE_STRIP("Hamilton Plaza Strip"),
    GOLDEN_YEARS("Lindenwald Estates")
}

enum class TileType(val badge: String) {
    START("START"),
    PAYDAY("PAYDAY"),
    LIFE_EVENT("EVENT"),
    TAXES_DUE("TAXES"),
    STOCK_INVEST("STOCK"),
    NIGHT_SCHOOL("SCHOOL"),
    STOP_CAREER("CAREER"),
    STOP_MARRIAGE("WEDDING"),
    STOP_HOUSE("HOUSE"),
    STOP_FAMILY("FAMILY"),
    RETIREMENT("RETIRE")
}

enum class HousingTier {
    STARTER,
    FAMILY,
    LUXURY
}

data class BoardTile(
    val index: Int,
    val title: String,
    val subtitle: String,
    val type: TileType,
    val stage: LifeStage,
    val worldX: Float,
    val worldY: Float,
    val worldZ: Float,
    val yawRad: Float = 0f,
    val normX: Float = 0.5f,
    val normY: Float = 0.5f,
    val nextTile: Int? = null
)

data class CareerOption(
    val title: String,
    val salary: Int,
    val requiresCollege: Boolean,
    val badge: String,
    val highTaxVolatility: Boolean = false
)

data class HouseOption(
    val name: String,
    val cost: Int,
    val resaleValue: Int,
    val tagline: String,
    val tier: HousingTier = HousingTier.STARTER
)

data class LifeEventCard(
    val title: String,
    val description: String,
    val cashDelta: Int
) {
    val isGood: Boolean get() = cashDelta >= 0
}

@Keep
@IgnoreExtraProperties
data class PlayerState(
    val id: String = "",
    val name: String = "Player",
    val bot: Boolean = false,
    val botPersonality: String = BotPersonality.NONE.name,
    val carColor: String = CarColor.RED.name,
    val driverGender: String = DriverGender.FEMALE.name,
    val hairStyle: String = HairStyle.CLASSIC.name,
    val skinTone: String = SkinTone.WARM.name,
    val tileIndex: Int = 0,
    val pathChoice: String = PathChoice.UNDECIDED.name,
    val cash: Int = 20000,
    val salary: Int = 0,
    val careerTitle: String = "Unemployed",
    val houseName: String = "",
    val houseValue: Int = 0,
    val loanDebt: Int = 0,
    val married: Boolean = false,
    val kidsCount: Int = 0,
    val hasPet: Boolean = false,
    val petType: String = "DOG",
    val finished: Boolean = false,
    val finishOrder: Int = 0,
    val seatIndex: Int = 0
) {
    val carColorEnum: CarColor get() = CarColor.fromRaw(carColor)
    val driverGenderEnum: DriverGender get() = DriverGender.fromRaw(driverGender)
    val hairStyleEnum: HairStyle get() = HairStyle.fromRaw(hairStyle)
    val skinToneEnum: SkinTone get() = SkinTone.fromRaw(skinTone)
    val personalityEnum: BotPersonality get() = BotPersonality.fromRaw(botPersonality)
    val pathChoiceEnum: PathChoice get() = PathChoice.fromRaw(pathChoice)

    val familyCount: Int
        get() = 1 + (if (married) 1 else 0) + kidsCount + (if (hasPet) 1 else 0)

    val familyLifeBonus: Int
        get() = (if (married) 20000 else 0) + (kidsCount * 25000) + (if (hasPet) 10000 else 0)

    val totalNetWorth: Int
        get() = cash + houseValue + familyLifeBonus - loanDebt

    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "id" to id,
        "name" to name.take(30),
        "bot" to bot,
        "botPersonality" to botPersonality,
        "carColor" to carColor,
        "driverGender" to driverGender,
        "hairStyle" to hairStyle,
        "skinTone" to skinTone,
        "tileIndex" to tileIndex.toLong(),
        "pathChoice" to pathChoice,
        "cash" to cash.toLong(),
        "salary" to salary.toLong(),
        "careerTitle" to careerTitle,
        "houseName" to houseName,
        "houseValue" to houseValue.toLong(),
        "loanDebt" to loanDebt.toLong(),
        "married" to married,
        "kidsCount" to kidsCount.toLong(),
        "hasPet" to hasPet,
        "petType" to petType,
        "finished" to finished,
        "finishOrder" to finishOrder.toLong(),
        "seatIndex" to seatIndex.toLong()
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): PlayerState {
            return PlayerState(
                id = map["id"] as? String ?: "",
                name = map["name"] as? String ?: "Player",
                bot = map["bot"] as? Boolean ?: false,
                botPersonality = map["botPersonality"] as? String ?: BotPersonality.NONE.name,
                carColor = map["carColor"] as? String ?: CarColor.RED.name,
                driverGender = map["driverGender"] as? String ?: DriverGender.FEMALE.name,
                hairStyle = map["hairStyle"] as? String ?: HairStyle.CLASSIC.name,
                skinTone = map["skinTone"] as? String ?: SkinTone.WARM.name,
                tileIndex = (map["tileIndex"] as? Number)?.toInt() ?: 0,
                pathChoice = map["pathChoice"] as? String ?: PathChoice.UNDECIDED.name,
                cash = (map["cash"] as? Number)?.toInt() ?: 20000,
                salary = (map["salary"] as? Number)?.toInt() ?: 0,
                careerTitle = map["careerTitle"] as? String ?: "Unemployed",
                houseName = map["houseName"] as? String ?: "",
                houseValue = (map["houseValue"] as? Number)?.toInt() ?: 0,
                loanDebt = (map["loanDebt"] as? Number)?.toInt() ?: 0,
                married = map["married"] as? Boolean ?: false,
                kidsCount = (map["kidsCount"] as? Number)?.toInt() ?: 0,
                hasPet = map["hasPet"] as? Boolean ?: false,
                petType = map["petType"] as? String ?: "DOG",
                finished = map["finished"] as? Boolean ?: false,
                finishOrder = (map["finishOrder"] as? Number)?.toInt() ?: 0,
                seatIndex = (map["seatIndex"] as? Number)?.toInt() ?: 0
            )
        }
    }
}

enum class RoomStatus {
    WAITING,
    PLAYING,
    FINISHED;

    companion object {
        fun fromRaw(raw: String?): RoomStatus =
            entries.firstOrNull { it.name == raw } ?: WAITING
    }
}

@Keep
@IgnoreExtraProperties
data class GameRoom(
    val roomCode: String = "",
    val hostId: String = "",
    val status: String = RoomStatus.WAITING.name,
    val selectedMap: String = GameMap.HAMILTON_OH.name,
    val memberUids: List<String> = emptyList(),
    val players: List<PlayerState> = emptyList(),
    val currentTurnIndex: Int = 0,
    val turnNumber: Int = 1,
    val lastSpin: Int = 0,
    val lastActionBanner: String = "",
    val logs: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val statusEnum: RoomStatus get() = RoomStatus.fromRaw(status)
    val selectedMapEnum: GameMap get() = GameMap.fromRaw(selectedMap)

    companion object {
        @Suppress("UNCHECKED_CAST")
        fun fromSnapshotData(roomCode: String, data: Map<String, Any?>, createdAt: Timestamp?, updatedAt: Timestamp?): GameRoom {
            val rawPlayers = data["players"] as? List<Map<String, Any?>> ?: emptyList()
            val rawMembers = (data["memberUids"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            val rawLogs = (data["logs"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            return GameRoom(
                roomCode = data["roomCode"] as? String ?: roomCode,
                hostId = data["hostId"] as? String ?: "",
                status = data["status"] as? String ?: RoomStatus.WAITING.name,
                selectedMap = GameMap.fromRaw(data["selectedMap"] as? String).name,
                memberUids = rawMembers,
                players = rawPlayers.map { PlayerState.fromMap(it) },
                currentTurnIndex = (data["currentTurnIndex"] as? Number)?.toInt() ?: 0,
                turnNumber = (data["turnNumber"] as? Number)?.toInt() ?: 1,
                lastSpin = (data["lastSpin"] as? Number)?.toInt() ?: 0,
                lastActionBanner = data["lastActionBanner"] as? String ?: "",
                logs = rawLogs,
                createdAt = createdAt,
                updatedAt = updatedAt
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class UserStats(
    val userId: String = "",
    val displayName: String = "Player",
    val gamesPlayed: Int = 0,
    val wins: Int = 0,
    val highestNetWorth: Int = 0,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

sealed interface PendingDecision {
    data object ChooseStartPath : PendingDecision
    data class ChooseCareer(val options: List<CareerOption>, val isCollegeDegree: Boolean) : PendingDecision
    data object MarriageStop : PendingDecision
    data class BuyHouseStop(val options: List<HouseOption>, val tierLabel: String) : PendingDecision
    data object FamilySpinStop : PendingDecision
    data class LifeEventReveal(val card: LifeEventCard) : PendingDecision
    data class StockInvestChoice(val stakeCost: Int = 20_000) : PendingDecision
    data class NightSchoolChoice(val tuitionCost: Int = 20_000, val raiseAmount: Int = 20_000) : PendingDecision
}

enum class CutsceneCategory {
    PAYDAY_GOLD,
    TAX_OR_LOAN,
    CAR_REPAIR,
    MEDICAL,
    BUY_HOUSE,
    CAREER_PICK,
    MARRIAGE,
    FAMILY_KID,
    FAMILY_PET,
    STOCK_MARKET,
    NIGHT_SCHOOL,
    LIFE_WINDFALL,
    LIFE_BILL
}

data class EventCutsceneData(
    val id: Long,
    val category: CutsceneCategory,
    val title: String,
    val subtitle: String,
    val cashDelta: Int = 0
)

