package com.example.game

enum class FacingDir { DOWN, UP, LEFT, RIGHT }

enum class PlazaStallKind {
    SHOP_EGGS,
    SHOP_CARE,
    SHOP_DECOR,
    TRADE_BOOTH,
    AUCTION_STAGE,
    WARDROBE,
    GLOBAL_STOCK,
    TANK_DOOR,
}

data class AvatarAppearance(
    val hairHex: String = "#5CE1E6",
    val outfitHex: String = "#FF8FC0",
    val skinHex: String = "#FFE0C4",
    val hatKind: String = "none", // none, bow, crown, glasses, frog
)

data class PlazaStall(
    val id: String,
    val name: String,
    val shortLabel: String,
    val icon: String,
    val kind: PlazaStallKind,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val awningHex1: String,
    val awningHex2: String,
    val ownerName: String,
    val desc: String,
    val interactX: Float = x + w / 2f,
    val interactY: Float = y + h + 16f,
    val solid: Boolean = true,
)

data class PlazaObstacle(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
)

data class PlazaTankDisplay(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val woodFrame: Boolean,
    val speciesIds: List<String>,
)

data class PlazaNpc(
    val id: String,
    val name: String,
    val role: String,
    var x: Float,
    var y: Float,
    val homeX: Float,
    val homeY: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var dir: FacingDir = FacingDir.DOWN,
    var walkPhase: Float = 0f,
    val hairHex: String,
    val outfitHex: String,
    val skinHex: String,
    val hatKind: String = "none",
    val petSpeciesId: String? = null,
    val wanderRadius: Float = 0f,
    var waitTimer: Float = 1.5f,
    val greetings: List<String>,
    var bubbleText: String? = null,
    var bubbleTimer: Float = 0f,
    val stallId: String? = null,
    val isAuctioneer: Boolean = false,
)

data class PlazaBuyOffer(
    val id: String,
    val kind: String, // "egg", "food", "medicine", "decor", "acc", "axolotl"
    val refId: String,
    val title: String,
    val subtitle: String,
    val icon: String,
    val cost: Int,
    val qty: Int = 1,
)

data class PlazaTradeOffer(
    val id: String,
    val traderName: String,
    val giveSpeciesId: String,
    val giveName: String,
    val wantSpeciesId: String,
    val wantName: String,
    val bonusCoins: Int = 0,
    var completed: Boolean = false,
)

data class AuctionBidEntry(
    val bidder: String,
    val amount: Int,
    val isPlayer: Boolean = false,
)

data class AuctionLot(
    val id: Long,
    val itemKind: String, // "axolotl", "egg", "decor"
    val refId: String,
    val title: String,
    val rarity: String,
    val sellerName: String,
    var currentBid: Int,
    val minIncrement: Int,
    var highestBidder: String,
    var isPlayerHighest: Boolean = false,
    var timeLeftSec: Int = 45,
    val totalTimeSec: Int = 45,
    val isPlayerLot: Boolean = false,
    val playerPetUid: Long? = null,
    var active: Boolean = true,
    val bidLog: MutableList<AuctionBidEntry> = mutableListOf(),
)

data class TradeWorldUiState(
    val nearbyStall: PlazaStall? = null,
    val nearbyNpc: PlazaNpc? = null,
    val activeStallId: String? = null,
    val activeNpcId: String? = null,
    val activeAuction: AuctionLot? = null,
    val auctionHistory: List<String> = emptyList(),
    val stallOffers: List<PlazaBuyOffer> = emptyList(),
    val tradeOffers: List<PlazaTradeOffer> = emptyList(),
    val avatar: AvatarAppearance = AvatarAppearance(),
    val auctionModalTab: String = "live", // "live" or "sell"
)

data class TradeWorldSnapshot(
    val tick: Int = 0,
    val playerX: Float = 310f,
    val playerY: Float = 178f,
    val playerDir: FacingDir = FacingDir.DOWN,
    val playerWalkPhase: Float = 0f,
    val playerMoving: Boolean = false,
    val playerName: String = "Tú",
    val playerPetSpeciesId: String = "lulu",
    val avatar: AvatarAppearance = AvatarAppearance(),
    val npcs: List<PlazaNpc> = emptyList(),
    val stalls: List<PlazaStall> = emptyList(),
    val tanks: List<PlazaTankDisplay> = emptyList(),
    val nearbyStallId: String? = null,
    val nearbyNpcId: String? = null,
    val activeAuctionBid: Int = 0,
    val activeAuctionSec: Int = 0,
    val activeAuctionTitle: String = "",
    val activeAuctionBidder: String = "",
    val worldW: Float = TradeWorldController.WORLD_W,
    val worldH: Float = TradeWorldController.WORLD_H,
)
