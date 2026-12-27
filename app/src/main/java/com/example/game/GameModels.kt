package com.example.game

enum class AppMode { MENU, TANK, EXPLORE, VISIT, TRADE_WORLD }

enum class ToolType(val label: String, val icon: String, val isNaughty: Boolean = false) {
    PET("Acariciar", "🤚"),
    GRAB("Agarrar", "🌀"),
    FEED("Comida", "🪱"),
    BUBBLE("Burbujas", "🫧"),
    CLEAN("Limpiar", "🧽"),
    MEDICINE("Medicina", "💊"),
    INSPECT("Ficha", "📋"),
    POKE("Molestar", "💢", true),
}

enum class ModalType {
    NONE,
    PROFILE,
    FRIENDS,
    CHAT,
    TRADE_FRIEND,
    TRADE_STOCK,
    AXOPEDIA,
    PET_SHEET,
    SHOP,
    DECOR,
    EXPLORE_MAP,
    MY_PETS,
    NOTIFS,
    EVENTS,
    SETTINGS,
    PLAZA_STALL,
    PLAZA_AUCTION,
    PLAZA_WARDROBE,
    PLAZA_NPC,
}

data class Species(
    val id: String,
    val num: String,
    val name: String,
    val variant: String,
    val rarity: String,
    val habitat: String,
    val personality: String,
    val bodyHex: String,
    val bellyHex: String,
    val gillsHex: String,
    val outlineHex: String,
    val eyeHex: String,
    val eggOrigin: String,
    val sparkle: Boolean = false,
    val exclusive: Boolean = false,
    val rainbow: Boolean = false,
)

data class EggType(
    val id: String,
    val name: String,
    val icon: String,
    val cost: Int,
    val hatchTimeSec: Float,
    val colorHex: String,
    val spotHex: String,
    val pool: List<String>,
)

data class FoodType(
    val id: String,
    val name: String,
    val icon: String,
    val mult: Int,
    val cost: Int,
    val pack: Int,
    val colorHex: String,
)

data class TankTheme(
    val id: String,
    val name: String,
    val cost: Int,
    val topHex: String,
    val midHex: String,
    val botHex: String,
    val sandHex: String,
    val sandTopHex: String,
)

data class DecorItem(
    val id: String,
    val name: String,
    val icon: String,
    val cost: Int,
    val shape: String,
    val c1Hex: String,
    val c2Hex: String,
)

data class Accessory(
    val id: String,
    val name: String,
    val icon: String,
    val cost: Int,
    val c1Hex: String,
    val c2Hex: String,
    val kind: String,
)

data class ExploreRegion(
    val id: String,
    val name: String,
    val icon: String,
    val topHex: String,
    val botHex: String,
    val sandHex: String,
    val desc: String,
)

data class PlacedDecor(
    val id: String,
    val x: Float,
    val y: Float,
)

data class PlacedEgg(
    val uid: Long,
    val typeId: String,
    val x: Float,
    val y: Float,
    var progress: Float = 0f,
    val maxTime: Float = 14f,
    var wiggle: Int = 0,
    var warming: Int = 0,
)

data class AxolotlPet(
    val uid: Long,
    val speciesId: String,
    var nickname: String,
    var level: Int = 1,
    var xp: Int = 0,
    var hunger: Float = 88f,
    var energy: Float = 95f,
    var funStat: Float = 86f,
    var friendship: Float = 70f,
    var health: Float = 100f,
    var accessory: String = "none",
    var sick: Boolean = false,
    val memory: String = "Su primer día en Pueblo Burbuja",
    var x: Float = 215f,
    var y: Float = 150f,
    var vx: Float = 0.42f,
    var vy: Float = 0.08f,
    var dir: Int = 1,
    var action: String = "swim",
    var actionTimer: Int = 160,
    var phase: Float = 0f,
    var petHeat: Int = 0,
    var tilt: Float = 0f,
    var squish: Float = 0f,
    var spinAngle: Float = 0f,
    var spinTotal: Float = 0f,
    var blink: Int = 0,
    var moodEmoji: String = "",
)

data class DirtItem(
    val id: Long,
    val kind: String, // "food_waste", "poop", "residue"
    val x: Float,
    val y: Float,
    var age: Int = 0,
)

data class FoodDrop(
    var x: Float,
    var y: Float,
    val vy: Float,
    val mult: Int,
    val colorHex: String,
    val icon: String,
)

data class BubbleParticle(
    var x: Float,
    var y: Float,
    val r: Float,
    val vy: Float,
    var life: Int,
)

data class FloatingEmoji(
    val x: Float,
    var y: Float,
    val vy: Float,
    var life: Int,
    val emoji: String,
    val scale: Float = 1f,
)

data class ExploreTreasure(
    val x: Float,
    val y: Float,
    val kind: String, // "coin", "crystal", "egg", "empty"
    val phase: Float,
)

data class ChatMessage(
    val who: String, // "me" or "them"
    val text: String = "",
    val imageUri: String? = null,
    val time: String = "",
)

data class FriendProfile(
    val code: String,
    var name: String,
    var avatarSp: String,
    var theme: String,
    var placedDecor: MutableList<PlacedDecor>,
    var pets: MutableList<AxolotlPet>,
    var decors: MutableList<String>,
    var themes: MutableList<String>,
    var chat: MutableList<ChatMessage>,
)

data class StockOffer(
    val user: String,
    val wType: String, // "axolotl" or "decor"
    val wId: String,
    val wLabel: String,
    val gType: String, // "axolotl", "decor", "theme"
    val gId: String,
    val gLabel: String,
)

data class MyStockItem(
    val giveLabel: String,
    val wantId: String,
)

data class TradeSlotItem(
    val kind: String, // "axolotl", "decor", "theme"
    val id: String,
    val label: String,
    val petIndex: Int? = null,
    val petData: AxolotlPet? = null,
)

data class AccountSave(
    val id: String,
    var name: String,
    var avatarSp: String,
    val friendCode: String,
    var coins: Float,
    var crystals: Int,
    var capacity: Int,
    var capUpgrades: Int,
    var theme: String,
    val unlockedThemes: MutableList<String>,
    val unlockedDecor: MutableList<String>,
    val placedDecor: MutableList<PlacedDecor>,
    val unlockedAcc: MutableList<String>,
    val discovered: MutableList<String>,
    val eggBag: MutableList<String>,
    val placedEggs: MutableList<PlacedEgg>,
    val foodBag: MutableMap<String, Int>,
    var activeFood: String,
    var notifsEnabled: Boolean,
    val notifications: MutableList<String>,
    val myStock: MutableList<MyStockItem>,
    val friends: MutableList<FriendProfile>,
    val axolotls: MutableList<AxolotlPet>,
    var festivalClaimed: Boolean = false,
    var filterLevel: Int = 0,
    var medicineBag: Int = 0,
    var avatarHairHex: String = "#5CE1E6",
    var avatarOutfitHex: String = "#FF8FC0",
    var avatarSkinHex: String = "#FFE0C4",
    var avatarHatKind: String = "none",
)

data class GameDatabase(
    var activeIdx: Int = 0,
    val accounts: MutableList<AccountSave> = mutableListOf(),
)

data class RenderSnapshot(
    val tick: Int = 0,
    val mode: AppMode = AppMode.MENU,
    val themeId: String = "pastel",
    val exploreRegionId: String? = null,
    val axolotls: List<AxolotlPet> = emptyList(),
    val placedDecor: List<PlacedDecor> = emptyList(),
    val placedEggs: List<PlacedEgg> = emptyList(),
    val dirt: List<DirtItem> = emptyList(),
    val foods: List<FoodDrop> = emptyList(),
    val bubbles: List<BubbleParticle> = emptyList(),
    val emojis: List<FloatingEmoji> = emptyList(),
    val subX: Float = 60f,
    val subY: Float = 130f,
    val subDir: Int = 1,
    val treasures: List<ExploreTreasure> = emptyList(),
    val isPettingHandVisible: Boolean = false,
    val handX: Float = 220f,
    val handY: Float = 130f,
    val handRub: Float = 0f,
    val filterLevel: Int = 0,
)
