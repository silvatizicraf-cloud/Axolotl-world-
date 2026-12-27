package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.GameCatalog
import com.example.game.GameUiState
import com.example.game.GameViewModel
import com.example.game.ModalType
import com.example.game.PlazaStallKind
import com.example.ui.theme.AxoCyan
import com.example.ui.theme.AxoGoldBright
import com.example.ui.theme.AxoPink
import com.example.ui.theme.AxoText
import com.example.ui.theme.AxoTextMuted
import com.example.ui.theme.PanelBorderSoft

@Composable
fun TradeWorldOverlay(
    state: GameUiState,
    vm: GameViewModel,
    modifier: Modifier = Modifier,
) {
    val plazaSnapshot by vm.tradeWorldRender.collectAsStateWithLifecycle()
    val tw = state.tradeWorld
    val activeLot = tw.activeAuction

    Box(modifier = modifier.fillMaxSize()) {
        // Fullscreen Pokémon Emerald–style open pixel plaza
        TradeWorldCanvas(
            snapshot = plazaSnapshot,
            modifier = Modifier.fillMaxSize(),
            onTapWorld = vm::onPlazaCanvasTap,
        )

        // Top-left quick zone warp bar so players can explore or jump straight to Auctions / Stalls / Trades
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlazaQuickWarpChip("🫧 Acuarios", "warp_tanks") { vm.warpPlazaZone("tanks") }
            PlazaQuickWarpChip("🛍️ Tiendas", "warp_shops") { vm.warpPlazaZone("shops") }
            PlazaQuickWarpChip("🤝 Cambios", "warp_trades") { vm.warpPlazaZone("trades") }
            PlazaQuickWarpChip("🔨 Subasta", "warp_auction") { vm.warpPlazaZone("auction") }
            PlazaQuickWarpChip("🎨 Avatar", "warp_wardrobe") { vm.warpPlazaZone("wardrobe") }
        }

        // Top-right live auction pill (always tappable!)
        if (activeLot != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 52.dp, end = 8.dp)
                    .minimumInteractiveComponentSize()
                    .shadow(4.dp, RoundedCornerShape(12.dp))
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xE64C1D95), Color(0xE67E22CE))))
                    .border(2.dp, AxoGoldBright, RoundedCornerShape(12.dp))
                    .clickable { vm.openPlazaAuction("live") }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("plaza_auction_ticker"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("🔨", fontSize = 15.sp)
                Column {
                    Text(
                        text = "${activeLot.title} · ${activeLot.timeLeftSec}s",
                        style = MaterialTheme.typography.labelSmall,
                        color = AxoGoldBright,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                    )
                    Text(
                        text = "Puja: ${activeLot.currentBid} 🪙 (${activeLot.highestBidder})",
                        fontSize = 10.sp,
                        color = Color.White,
                        maxLines = 1,
                    )
                }
            }
        }

        // Bottom-left translucent Pokémon Emerald D-Pad for smooth 4-way movement
        PokemonDpad(
            onDirection = vm::setPlazaDpad,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 12.dp, bottom = 12.dp),
        )

        // Bottom-right glowing Action button ("A") whenever near a stall or NPC
        val stall = tw.nearbyStall
        val npc = tw.nearbyNpc
        val actionLabel = when {
            stall != null -> "${stall.icon} ${stall.shortLabel}"
            npc != null -> "💬 ${npc.name}"
            else -> "👆 Toca"
        }
        val actionEnabled = stall != null || npc != null
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 14.dp, bottom = 18.dp)
                .shadow(6.dp, RoundedCornerShape(999.dp))
                .clip(RoundedCornerShape(999.dp))
                .background(
                    if (actionEnabled) {
                        Brush.verticalGradient(listOf(Color(0xFFFFA8D3), Color(0xFFDB2777)))
                    } else {
                        Brush.verticalGradient(listOf(Color(0xAA3B2F63), Color(0xAA251B42)))
                    }
                )
                .border(2.5.dp, if (actionEnabled) AxoGoldBright else Color(0x88FFFFFF), RoundedCornerShape(999.dp))
                .clickable(enabled = actionEnabled) { vm.interactPlazaContext() }
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("plaza_action_button"),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (actionEnabled) Color(0xFFFFF7ED) else Color(0x44FFFFFF)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "A",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = if (actionEnabled) Color(0xFF9D174D) else Color.White,
                    )
                }
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun PlazaQuickWarpChip(label: String, tag: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .shadow(3.dp, RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xE01F143D))
            .border(1.5.dp, Color(0xFFA78BFA), RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(tag),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun PokemonDpad(
    onDirection: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.size(144.dp)) {
        DpadArrowButton(
            label = "▲",
            desc = "Caminar arriba",
            dx = 0f, dy = -1f,
            onDirection = onDirection,
            modifier = Modifier.align(Alignment.TopCenter),
        )
        DpadArrowButton(
            label = "▼",
            desc = "Caminar abajo",
            dx = 0f, dy = 1f,
            onDirection = onDirection,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
        DpadArrowButton(
            label = "◀",
            desc = "Caminar izquierda",
            dx = -1f, dy = 0f,
            onDirection = onDirection,
            modifier = Modifier.align(Alignment.CenterStart),
        )
        DpadArrowButton(
            label = "▶",
            desc = "Caminar derecha",
            dx = 1f, dy = 0f,
            onDirection = onDirection,
            modifier = Modifier.align(Alignment.CenterEnd),
        )
        // Subtle center hub
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(28.dp)
                .clip(CircleShape)
                .background(Color(0x991E1438))
                .border(1.5.dp, Color(0x66FFFFFF), CircleShape),
        )
    }
}

@Composable
private fun DpadArrowButton(
    label: String,
    desc: String,
    dx: Float,
    dy: Float,
    onDirection: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .size(50.dp)
            .semantics { contentDescription = desc }
            .clip(RoundedCornerShape(14.dp))
            .background(if (pressed) Color(0xDDE34D95) else Color(0xA61E1438))
            .border(2.dp, if (pressed) AxoGoldBright else Color(0x99E2D9F3), RoundedCornerShape(14.dp))
            .pointerInput(dx, dy) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        onDirection(dx, dy)
                        try {
                            tryAwaitRelease()
                        } finally {
                            pressed = false
                            onDirection(0f, 0f)
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 18.sp, color = Color.White, fontWeight = FontWeight.Black)
    }
}

@Composable
fun PlazaModalsHost(state: GameUiState, vm: GameViewModel) {
    when (state.modal) {
        ModalType.PLAZA_STALL -> PlazaStallModal(state, vm)
        ModalType.PLAZA_AUCTION -> PlazaAuctionModal(state, vm)
        ModalType.PLAZA_WARDROBE -> PlazaWardrobeModal(state, vm)
        ModalType.PLAZA_NPC -> PlazaNpcModal(state, vm)
        else -> Unit
    }
}

@Composable
private fun PlazaStallModal(state: GameUiState, vm: GameViewModel) {
    val tw = state.tradeWorld
    val stall = vm.tradeWorld.stalls.find { it.id == tw.activeStallId }
    if (stall == null) {
        vm.closeModal()
        return
    }
    AxoModalDialog(
        title = "${stall.icon} ${stall.name}",
        onDismiss = { vm.closeModal() },
    ) {
        Text(
            text = "Atiende ${stall.ownerName} · ${stall.desc}",
            style = MaterialTheme.typography.bodySmall,
            color = AxoTextMuted,
        )
        Text(
            text = "🪙 Tus monedas: ${state.coins} · 💊 Medicina: ${state.medicineBag}",
            style = MaterialTheme.typography.labelMedium,
            color = AxoGoldBright,
            fontWeight = FontWeight.Bold,
        )

        if (stall.kind == PlazaStallKind.TRADE_BOOTH) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Ofertas activas", style = MaterialTheme.typography.titleSmall, color = AxoText)
                AxoActionButton(text = "🔄 Renovar", style = AxoBtnStyle.BLUE, onClick = vm::refreshPlazaTrades)
            }
            val offers = if (stall.id == "stall_trade_1") tw.tradeOffers.filter { it.traderName == "Mateo" }
            else tw.tradeOffers.filter { it.traderName == "Camila" }
            offers.forEach { offer ->
                val haveIt = state.axolotls.any { it.speciesId == offer.wantSpeciesId }
                AxoCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AxolotlFaceIcon(speciesId = offer.wantSpeciesId, size = 28.dp)
                            Text("Das: ${offer.wantName}", style = MaterialTheme.typography.labelSmall, color = if (haveIt) Color(0xFF86EFAC) else Color(0xFFFCA5A5))
                        }
                        Text("⇄", fontSize = 20.sp, color = AxoGoldBright, fontWeight = FontWeight.Black)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AxolotlFaceIcon(speciesId = offer.giveSpeciesId, size = 28.dp)
                            Text("Recibes: ${offer.giveName}", style = MaterialTheme.typography.labelSmall, color = AxoCyan)
                        }
                    }
                    if (offer.bonusCoins > 0) {
                        Text("🎁 Bonus: +${offer.bonusCoins} 🪙", style = MaterialTheme.typography.labelSmall, color = AxoGoldBright)
                    }
                    AxoActionButton(
                        text = if (offer.completed) "✅ Cambiado" else if (haveIt) "Intercambiar ahora" else "Te falta ${offer.wantName}",
                        style = if (offer.completed) AxoBtnStyle.GREEN else if (haveIt) AxoBtnStyle.PINK else AxoBtnStyle.BLUE,
                        enabled = !offer.completed && haveIt,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { vm.acceptPlazaTrade(offer.id) },
                    )
                }
            }
        } else {
            ChunkedGrid(tw.stallOffers, columns = 2) { offer ->
                AxoCard(modifier = Modifier.fillMaxWidth()) {
                    if (offer.kind == "axolotl") {
                        AxolotlPortrait(speciesId = offer.refId, size = 46.dp)
                    } else {
                        Text(offer.icon, fontSize = 26.sp)
                    }
                    Text(offer.title, style = MaterialTheme.typography.labelLarge, color = AxoText, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(offer.subtitle, style = MaterialTheme.typography.labelSmall, color = AxoTextMuted, textAlign = TextAlign.Center, maxLines = 2)
                    AxoActionButton(
                        text = "🪙 ${offer.cost}",
                        style = AxoBtnStyle.GREEN,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { vm.buyPlazaOffer(offer) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PlazaAuctionModal(state: GameUiState, vm: GameViewModel) {
    val tw = state.tradeWorld
    val lot = tw.activeAuction
    var sellPrice by remember { mutableIntStateOf(350) }

    AxoModalDialog(
        title = "🔨 Subasta en Vivo",
        onDismiss = { vm.closeModal() },
    ) {
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AxoTabPill("En vivo", tw.auctionModalTab == "live") { vm.setPlazaAuctionTab("live") }
            AxoTabPill("Subastar lo mío", tw.auctionModalTab == "sell") { vm.setPlazaAuctionTab("sell") }
        }

        if (tw.auctionModalTab == "live" && lot != null) {
            val frac = (lot.timeLeftSec.toFloat() / lot.totalTimeSec.coerceAtLeast(1)).coerceIn(0f, 1f)
            AxoCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (lot.itemKind == "axolotl") {
                        AxolotlPortrait(speciesId = lot.refId, size = 56.dp)
                    } else {
                        Text(if (lot.itemKind == "egg") "🌟" else "🗿", fontSize = 38.sp)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(lot.title, style = MaterialTheme.typography.titleSmall, color = AxoText, fontWeight = FontWeight.Black)
                        RarityBadge(lot.rarity)
                        Text("Vendedor: ${lot.sellerName}", style = MaterialTheme.typography.labelSmall, color = AxoTextMuted)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Puja actual: ${lot.currentBid} 🪙", style = MaterialTheme.typography.titleMedium, color = AxoGoldBright, fontWeight = FontWeight.Black)
                    Text("⏱ ${lot.timeLeftSec}s", style = MaterialTheme.typography.titleSmall, color = if (lot.timeLeftSec <= 10) Color(0xFFFCA5A5) else AxoCyan)
                }
                LinearProgressIndicator(
                    progress = { frac },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(99.dp)),
                    color = if (lot.isPlayerHighest) Color(0xFF4ADE80) else AxoPink,
                    trackColor = Color(0xFF1F1638),
                )
                Text(
                    text = if (lot.isPlayerHighest) "🏆 ¡Vas ganando! (${lot.highestBidder})" else "Líder: ${lot.highestBidder}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (lot.isPlayerHighest) Color(0xFF86EFAC) else AxoText,
                    fontWeight = FontWeight.Bold,
                )
                if (!lot.isPlayerLot) {
                    Text("Tus monedas: ${state.coins} 🪙", style = MaterialTheme.typography.labelSmall, color = AxoTextMuted)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AxoActionButton("+50 🪙", AxoBtnStyle.BLUE, modifier = Modifier.weight(1f)) { vm.bidOnPlazaAuction(50) }
                        AxoActionButton("+150 🪙", AxoBtnStyle.PINK, modifier = Modifier.weight(1f)) { vm.bidOnPlazaAuction(150) }
                        AxoActionButton("+400 🪙", AxoBtnStyle.GREEN, modifier = Modifier.weight(1f)) { vm.bidOnPlazaAuction(400) }
                    }
                } else {
                    Text("¡Los visitantes de la plaza están pujando por tu ajolote!", style = MaterialTheme.typography.labelSmall, color = AxoGoldBright, textAlign = TextAlign.Center)
                }
            }

            if (lot.bidLog.isNotEmpty()) {
                AxoCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Historial de pujas", style = MaterialTheme.typography.labelLarge, color = AxoCyan)
                    lot.bidLog.take(5).forEach { entry ->
                        Text(
                            text = "• ${entry.bidder}: ${entry.amount} 🪙",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (entry.isPlayer) Color(0xFF86EFAC) else AxoText,
                        )
                    }
                }
            }
            if (tw.auctionHistory.isNotEmpty()) {
                AxoCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Últimas subastas cerradas", style = MaterialTheme.typography.labelLarge, color = AxoGoldBright)
                    tw.auctionHistory.take(4).forEach { line ->
                        Text(line, style = MaterialTheme.typography.labelSmall, color = AxoTextMuted)
                    }
                }
            }
        } else {
            Text("Elige un precio de salida y pon uno de tus ajolotes en el escenario:", style = MaterialTheme.typography.bodySmall, color = AxoTextMuted)
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(250, 450, 700, 1000).forEach { p ->
                    AxoTabPill("$p 🪙", sellPrice == p) { sellPrice = p }
                }
            }
            ChunkedGrid(state.axolotls, columns = 2) { pet ->
                AxoCard(modifier = Modifier.fillMaxWidth()) {
                    AxolotlPortrait(speciesId = pet.speciesId, accessoryId = pet.accessory, size = 48.dp)
                    Text("${pet.nickname} · Nv.${pet.level}", style = MaterialTheme.typography.labelLarge, color = AxoText, maxLines = 1)
                    AxoActionButton(
                        text = "Subastar ($sellPrice 🪙)",
                        style = AxoBtnStyle.PINK,
                        enabled = state.axolotls.size > 1,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { vm.startPlayerAuction(pet.uid, sellPrice) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PlazaWardrobeModal(state: GameUiState, vm: GameViewModel) {
    val cur = state.tradeWorld.avatar
    var hair by remember { mutableStateOf(cur.hairHex) }
    var outfit by remember { mutableStateOf(cur.outfitHex) }
    var skin by remember { mutableStateOf(cur.skinHex) }
    var hat by remember { mutableStateOf(cur.hatKind) }
    var petSp by remember { mutableStateOf(state.avatarSp) }

    val hairPalette = listOf("#5CE1E6", "#FF7EB6", "#C084FC", "#FDE047", "#4ADE80", "#FB923C", "#3B82F6", "#1E293B")
    val outfitPalette = listOf("#FF8FC0", "#60A5FA", "#C4B5FD", "#4ADE80", "#FDE047", "#FB7185", "#14B8A6", "#F8FAFC")
    val skinPalette = listOf("#FFE0C4", "#F5CBA7", "#E5B48C", "#C68642")
    val hats = listOf("none" to "Sin", "bow" to "🎀", "crown" to "👑", "glasses" to "🕶️", "frog" to "🐸")

    AxoModalDialog(
        title = "🎨 Personalizar Avatar",
        onDismiss = { vm.closeModal() },
    ) {
        // Live mini preview of avatar with companion axolotl on head
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF3A2B6E), Color(0xFF201842))))
                .border(2.dp, PanelBorderSoft, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(84.dp)) {
                val cx = size.width / 2f
                val cy = size.height * 0.72f
                val hc = Color(android.graphics.Color.parseColor(hair))
                val oc = Color(android.graphics.Color.parseColor(outfit))
                val sc = Color(android.graphics.Color.parseColor(skin))
                val sp = GameCatalog.getSp(petSp)
                // Outfit
                drawRoundRect(oc, Offset(cx - 16f, cy - 18f), Size(32f, 24f), CornerRadius(8f, 8f))
                drawRoundRect(Color(0xFF2B1B3D), Offset(cx - 16f, cy - 18f), Size(32f, 24f), CornerRadius(8f, 8f), style = Stroke(2.5f))
                // Hair & Head
                drawOval(hc, Offset(cx - 22f, cy - 46f), Size(44f, 34f))
                drawOval(sc, Offset(cx - 15f, cy - 39f), Size(30f, 25f))
                drawArc(hc, 180f, 180f, true, Offset(cx - 19f, cy - 46f), Size(38f, 24f))
                drawCircle(Color(0xFF1E1030), 2.5f, Offset(cx - 6f, cy - 26f))
                drawCircle(Color(0xFF1E1030), 2.5f, Offset(cx + 6f, cy - 26f))
                // Optional hat
                if (hat == "crown") {
                    val p = Path().apply {
                        moveTo(cx - 11f, cy - 44f)
                        lineTo(cx - 13f, cy - 55f)
                        lineTo(cx - 5f, cy - 49f)
                        lineTo(cx, cy - 57f)
                        lineTo(cx + 5f, cy - 49f)
                        lineTo(cx + 13f, cy - 55f)
                        lineTo(cx + 11f, cy - 44f)
                        close()
                    }
                    drawPath(p, Color(0xFFFDE047))
                }
                // Mini axolotl riding on head!
                val py = cy - 54f
                val pc = Color(android.graphics.Color.parseColor(sp.bodyHex))
                val pg = Color(android.graphics.Color.parseColor(sp.gillsHex))
                drawLine(pg, Offset(cx - 12f, py), Offset(cx - 20f, py - 4f), strokeWidth = 5f)
                drawLine(pg, Offset(cx + 12f, py), Offset(cx + 20f, py - 4f), strokeWidth = 5f)
                drawOval(pc, Offset(cx - 15f, py - 9f), Size(30f, 18f))
                drawCircle(Color(0xFF1E1030), 2f, Offset(cx - 5f, py - 1f))
                drawCircle(Color(0xFF1E1030), 2f, Offset(cx + 5f, py - 1f))
            }
        }

        ColorRowPicker("Pelo", hairPalette, hair) { hair = it }
        ColorRowPicker("Ropa", outfitPalette, outfit) { outfit = it }
        ColorRowPicker("Piel", skinPalette, skin) { skin = it }

        Text("Accesorio", style = MaterialTheme.typography.labelLarge, color = AxoText)
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            hats.forEach { (id, label) ->
                AxoTabPill(label, hat == id) { hat = id }
            }
        }

        Text("Ajolote en tu cabeza", style = MaterialTheme.typography.labelLarge, color = AxoText)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            state.discovered.distinct().forEach { spId ->
                val selected = petSp == spId
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) Color(0xFF7C3AED) else Color(0xFF1C1438))
                        .border(2.dp, if (selected) AxoGoldBright else PanelBorderSoft, RoundedCornerShape(10.dp))
                        .clickable { petSp = spId }
                        .padding(6.dp),
                ) {
                    AxolotlFaceIcon(speciesId = spId, size = 26.dp)
                }
            }
        }

        AxoActionButton(
            text = "Guardar Avatar",
            style = AxoBtnStyle.PINK,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                vm.updatePlazaAvatar(hair, outfit, skin, hat, petSp)
                vm.closeModal()
            },
        )
    }
}

@Composable
private fun ColorRowPicker(title: String, colors: List<String>, selected: String, onPick: (String) -> Unit) {
    Text(title, style = MaterialTheme.typography.labelLarge, color = AxoText)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        colors.forEach { hex ->
            val c = Color(android.graphics.Color.parseColor(hex))
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable { onPick(hex) }
                    .padding(4.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(c)
                    .border(
                        width = if (selected == hex) 3.dp else 1.5.dp,
                        color = if (selected == hex) AxoGoldBright else Color.White,
                        shape = CircleShape,
                    ),
            )
        }
    }
}

@Composable
private fun PlazaNpcModal(state: GameUiState, vm: GameViewModel) {
    val npc = vm.tradeWorld.npcs.find { it.id == state.tradeWorld.activeNpcId }
    if (npc == null) {
        vm.closeModal()
        return
    }
    AxoModalDialog(
        title = "${npc.name} · ${npc.role}",
        titleLeadingIcon = {
            if (!npc.petSpeciesId.isNullOrBlank()) AxolotlFaceIcon(speciesId = npc.petSpeciesId, size = 22.dp)
        },
        onDismiss = { vm.closeModal() },
    ) {
        AxoCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "“${npc.greetings.random()}”",
                style = MaterialTheme.typography.bodyLarge,
                color = AxoText,
                textAlign = TextAlign.Center,
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AxoActionButton("🔨 Ir a Subasta", AxoBtnStyle.PINK, modifier = Modifier.weight(1f)) {
                vm.warpPlazaZone("auction")
                vm.openPlazaAuction("live")
            }
            AxoActionButton("🤝 Ver Puestos", AxoBtnStyle.BLUE, modifier = Modifier.weight(1f)) {
                vm.warpPlazaZone("trades")
                vm.closeModal()
            }
        }
    }
}
