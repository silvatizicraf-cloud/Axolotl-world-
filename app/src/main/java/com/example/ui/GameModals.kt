package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.GameCatalog
import com.example.game.GameUiState
import com.example.game.GameViewModel
import com.example.game.ModalType
import com.example.ui.theme.AxoCyan
import com.example.ui.theme.AxoGold
import com.example.ui.theme.AxoGoldBright
import com.example.ui.theme.AxoText
import com.example.ui.theme.AxoTextMuted
import com.example.ui.theme.BambooText
import com.example.ui.theme.PanelBorderSoft
import com.example.ui.theme.parseHexColor

@Composable
fun CoreModalsHost(
    state: GameUiState,
    vm: GameViewModel,
) {
    when (state.modal) {
        ModalType.PROFILE -> ProfileModal(state, vm)
        ModalType.AXOPEDIA -> AxopediaModal(state, vm)
        ModalType.PET_SHEET -> PetSheetModal(state, vm)
        ModalType.SHOP -> ShopModal(state, vm)
        ModalType.DECOR -> DecorModal(state, vm)
        ModalType.EXPLORE_MAP -> ExploreMapModal(vm)
        ModalType.MY_PETS -> MyPetsModal(state, vm)
        ModalType.NOTIFS -> NotifsModal(state, vm)
        ModalType.EVENTS -> EventsModal(vm)
        ModalType.SETTINGS -> SettingsModal(state, vm)
        else -> Unit
    }
}

@Composable
private fun ProfileModal(state: GameUiState, vm: GameViewModel) {
    var newAccName by remember { mutableStateOf("") }
    var deleteIdxPending by remember { mutableStateOf<Int?>(null) }

    AxoModalDialog(
        title = "👤 Perfil y Cuentas (${state.accounts.size}/3)",
        onDismiss = { vm.closeModal() },
    ) {
        AxoCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AxolotlPortrait(speciesId = state.avatarSp, size = 54.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(state.accountName, style = MaterialTheme.typography.titleMedium, color = AxoText)
                    Text("Código Amigo: ${state.friendCode}", style = MaterialTheme.typography.labelLarge, color = AxoGold)
                }
            }
            Text("Elige tu avatar:", style = MaterialTheme.typography.labelMedium, color = AxoTextMuted)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                state.discovered.take(12).forEach { spId ->
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                width = if (state.avatarSp == spId) 2.5.dp else 1.dp,
                                color = if (state.avatarSp == spId) AxoGold else Color.Transparent,
                                shape = RoundedCornerShape(10.dp),
                            )
                            .clickable { vm.setAvatar(spId) }
                            .padding(2.dp),
                    ) {
                        AxolotlPortrait(speciesId = spId, size = 40.dp)
                    }
                }
            }
        }

        Text("Cuentas locales (Máx 3):", style = MaterialTheme.typography.titleSmall, color = AxoCyan)
        state.accounts.forEachIndexed { idx, acc ->
            AxoCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(acc.name, style = MaterialTheme.typography.titleSmall, color = AxoText)
                            if (idx == state.activeIdx) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(Color(0xFF0A0C20))
                                        .border(1.dp, AxoCyan, RoundedCornerShape(99.dp))
                                        .padding(horizontal = 6.dp, vertical = 1.dp),
                                ) {
                                    Text("Activa", fontSize = 9.sp, color = AxoCyan, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(acc.friendCode, style = MaterialTheme.typography.labelMedium, color = AxoTextMuted)
                            Text("·", style = MaterialTheme.typography.labelMedium, color = AxoTextMuted)
                            AxolotlFaceIcon(speciesId = acc.avatarSp, size = 14.dp)
                            Text("${acc.axolotls.size} · 🪙 ${acc.coins.toInt()}", style = MaterialTheme.typography.labelMedium, color = AxoTextMuted)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AxoActionButton(
                            text = "Usar",
                            style = AxoBtnStyle.PURPLE,
                            onClick = { vm.switchAccount(idx) },
                        )
                        AxoActionButton(
                            text = "🗑️",
                            style = AxoBtnStyle.DANGER,
                            onClick = { deleteIdxPending = idx },
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = newAccName,
                onValueChange = { newAccName = it },
                placeholder = { Text("Nombre nueva cuenta...", color = AxoTextMuted) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = axoFieldColors(),
            )
            AxoActionButton(
                text = "+ Crear",
                style = AxoBtnStyle.GREEN,
                onClick = {
                    vm.createAccount(newAccName)
                    newAccName = ""
                },
            )
        }
    }

    deleteIdxPending?.let { idx ->
        val name = state.accounts.getOrNull(idx)?.name ?: "esta cuenta"
        AlertDialog(
            onDismissRequest = { deleteIdxPending = null },
            title = { Text("¿Borrar $name?") },
            text = { Text("Se eliminarán los ajolotes y monedas de esta cuenta local.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteAccount(idx)
                    deleteIdxPending = null
                }) { Text("Borrar", color = Color(0xFFEF4444)) }
            },
            dismissButton = {
                TextButton(onClick = { deleteIdxPending = null }) { Text("Cancelar") }
            },
        )
    }
}

@Composable
private fun AxopediaModal(state: GameUiState, vm: GameViewModel) {
    val list = if (state.axopediaTab == "normal") {
        GameCatalog.SPECIES.filterNot { it.exclusive }
    } else {
        GameCatalog.SPECIES.filter { it.exclusive }
    }
    AxoModalDialog(
        title = "📖 Axopedia — ${state.discovered.size} / ${GameCatalog.SPECIES.size}",
        bamboo = true,
        onDismiss = { vm.closeModal() },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AxoTabPill("Normales (20)", state.axopediaTab == "normal", bamboo = true) { vm.setAxopediaTab("normal") }
            AxoTabPill("⭐ Exclusivos Play Store (12)", state.axopediaTab == "excl", bamboo = true) { vm.setAxopediaTab("excl") }
        }
        ChunkedGrid(items = list, columns = 2) { s ->
            val unlocked = state.discovered.contains(s.id)
            AxoCard(bamboo = true, locked = !unlocked, modifier = Modifier.fillMaxWidth()) {
                Text(s.num, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black, color = BambooText)
                if (unlocked) {
                    AxolotlPortrait(speciesId = s.id, size = 50.dp)
                } else {
                    EmojiSwatch("❓", Color(0xFF754722), size = 50.dp)
                }
                Text(
                    text = if (unlocked) s.name else "???",
                    style = MaterialTheme.typography.titleSmall,
                    color = BambooText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                RarityBadge(s.rarity)
                Text(
                    text = if (unlocked) s.variant else "Bloqueado",
                    style = MaterialTheme.typography.labelSmall,
                    color = BambooText.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun PetSheetModal(state: GameUiState, vm: GameViewModel) {
    val pet = state.axolotls.find { it.uid == state.selectedPetUid } ?: state.axolotls.firstOrNull()
    if (pet == null) {
        vm.closeModal()
        return
    }
    val sp = GameCatalog.getSp(pet.speciesId)
    var renameText by remember(pet.uid) { mutableStateOf(pet.nickname) }

    AxoModalDialog(
        title = "🌸 Ficha de ${pet.nickname}",
        onDismiss = { vm.closeModal() },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AxolotlPortrait(speciesId = pet.speciesId, accessoryId = pet.accessory, size = 64.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "${pet.nickname} · Nv.${pet.level} ${if (pet.sick) "🤢 Intoxicado" else ""}",
                    style = MaterialTheme.typography.titleMedium,
                    color = AxoText,
                )
                Text("${sp.variant} · ${sp.eggOrigin}", style = MaterialTheme.typography.bodyMedium, color = AxoTextMuted)
                Text("${sp.personality} · ${pet.memory}", style = MaterialTheme.typography.labelMedium, color = Color(0xFFA5B4FC))
                RarityBadge(sp.rarity)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = renameText,
                onValueChange = { renameText = it },
                label = { Text("Apodo") },
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = axoFieldColors(),
            )
            AxoActionButton(
                text = "Guardar",
                style = AxoBtnStyle.GREEN,
                onClick = { vm.renamePet(pet.uid, renameText) },
            )
        }

        val healthColors = when {
            pet.health >= 70f -> listOf(Color(0xFF4ADE80), Color(0xFF10B981))
            pet.health >= 40f -> listOf(Color(0xFFFDE047), Color(0xFFF59E0B))
            else -> listOf(Color(0xFFFB7185), Color(0xFFDC2626))
        }
        StatBarRow("❤️ Salud", pet.health, barColors = healthColors)
        StatBarRow("🪱 Hambre", pet.hunger)
        StatBarRow("⚡ Estamina", pet.energy)
        StatBarRow("🫧 Diversión", pet.funStat)
        StatBarRow("🩷 Amistad", pet.friendship)

        AxoCard(modifier = Modifier.fillMaxWidth()) {
            val dirty = state.dirtCount > 0
            val needsCure = pet.sick || pet.health < 99f
            Text(
                text = when {
                    dirty -> "⚠️ Limpia la suciedad del acuario antes de dar medicina."
                    !needsCure -> "💖 ${pet.nickname} está sano y feliz."
                    state.medicineBag > 0 -> "💊 Usa 1 stock de medicina para sanar a ${pet.nickname}."
                    else -> "💊 Sin medicina. Compra en Menú → Tienda (120 🪙 c/u)."
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (dirty) Color(0xFFFCA5A5) else AxoText,
                textAlign = TextAlign.Center,
            )
            AxoActionButton(
                text = "💊 Dar Medicina (Tienes: ${state.medicineBag})",
                style = AxoBtnStyle.GREEN,
                enabled = !dirty && needsCure && state.medicineBag > 0,
                modifier = Modifier.fillMaxWidth(),
                onClick = { vm.useMedicine(pet.uid) },
            )
        }

        Text("Accesorios desbloqueados:", style = MaterialTheme.typography.titleSmall, color = AxoGold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            state.unlockedAcc.forEach { accId ->
                val ac = GameCatalog.getAc(accId)
                AxoTabPill(
                    text = "${ac.icon} ${ac.name}",
                    selected = pet.accessory == accId,
                    onClick = { vm.equipAccessory(pet.uid, accId) },
                )
            }
        }
    }
}

@Composable
private fun ShopModal(state: GameUiState, vm: GameViewModel) {
    AxoModalDialog(
        title = "🛍️ Tienda",
        onDismiss = { vm.closeModal() },
    ) {
        Text("Tus monedas: 🪙 ${state.coins}", style = MaterialTheme.typography.labelLarge, color = AxoGoldBright)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AxoTabPill("💊 Salud/Filtro", state.shopTab == "care") { vm.setShopTab("care") }
            AxoTabPill("🐟 Comidas", state.shopTab == "food") { vm.setShopTab("food") }
            AxoTabPill("🥚 Huevos/Espacio", state.shopTab == "eggs") { vm.setShopTab("eggs") }
            AxoTabPill("🪴 Decor (15)", state.shopTab == "dec") { vm.setShopTab("dec") }
            AxoTabPill("🎀 Accesorios (10)", state.shopTab == "acc") { vm.setShopTab("acc") }
        }

        when (state.shopTab) {
            "care" -> {
                AxoCard(modifier = Modifier.fillMaxWidth()) {
                    EmojiSwatch("💊", Color(0xFF14532D))
                    Text("Medicina (1 stock / 1 ajolote)", style = MaterialTheme.typography.titleSmall, color = AxoText, textAlign = TextAlign.Center)
                    Text(
                        "Vale ${GameCatalog.MEDICINE_COST} 🪙 por 1 stock. Limpia primero la suciedad y luego dásela a tu ajolote para sanarlo al 100%.",
                        style = MaterialTheme.typography.labelSmall,
                        color = AxoTextMuted,
                        textAlign = TextAlign.Center,
                    )
                    Text("En tu bolsa: ${state.medicineBag} stock", style = MaterialTheme.typography.labelMedium, color = Color(0xFF86EFAC), fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AxoActionButton(
                            text = "x1 (${GameCatalog.MEDICINE_COST} 🪙)",
                            style = AxoBtnStyle.GREEN,
                            modifier = Modifier.weight(1f),
                            onClick = { vm.buyMedicine(1) },
                        )
                        AxoActionButton(
                            text = "x3 (${GameCatalog.MEDICINE_COST * 3} 🪙)",
                            style = AxoBtnStyle.BLUE,
                            modifier = Modifier.weight(1f),
                            onClick = { vm.buyMedicine(3) },
                        )
                    }
                }

                val currentLvl = state.filterLevel
                val nextInfo = GameCatalog.filterInfo(currentLvl + 1)
                AxoCard(modifier = Modifier.fillMaxWidth()) {
                    EmojiSwatch("🫧", Color(0xFF0E7490))
                    Text(
                        text = if (currentLvl == 0) "Filtro de Agua (Sin instalar)" else "Filtro de Agua — Nivel $currentLvl / 3",
                        style = MaterialTheme.typography.titleSmall,
                        color = AxoText,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "Solo absorbe agua amarilla (NO limpia restos de comida ni popó) y mejora la salud de tus ajolotes.",
                        style = MaterialTheme.typography.labelSmall,
                        color = AxoGoldBright,
                        textAlign = TextAlign.Center,
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF14102C))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        GameCatalog.FILTER_LEVELS.forEach { lvl ->
                            val reached = currentLvl >= lvl.level
                            Text(
                                text = "${if (reached) "✅" else "🔒"} Nv.${lvl.level}: ${lvl.rateLabel} (${lvl.cost} 🪙)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (reached) Color(0xFF6EE7B7) else AxoTextMuted,
                                fontWeight = if (currentLvl + 1 == lvl.level) FontWeight.Black else FontWeight.Normal,
                            )
                        }
                    }
                    AxoActionButton(
                        text = if (nextInfo == null) "Filtro al Máximo (Nv.3) ✓" else if (currentLvl == 0) "Comprar Filtro Nv.1 (${nextInfo.cost} 🪙)" else "Mejorar a Nv.${nextInfo.level} (${nextInfo.cost} 🪙)",
                        style = if (nextInfo == null) AxoBtnStyle.PURPLE else AxoBtnStyle.PINK,
                        enabled = nextInfo != null,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { vm.buyOrUpgradeFilter() },
                    )
                }
            }
            "food" -> {
                val paidFoods = GameCatalog.FOODS.filter { it.cost > 0 }
                ChunkedGrid(paidFoods, columns = 2) { fd ->
                    AxoCard(modifier = Modifier.fillMaxWidth()) {
                        EmojiSwatch(fd.icon, parseHexColor(fd.colorHex))
                        Text(fd.name, style = MaterialTheme.typography.titleSmall, color = AxoText, textAlign = TextAlign.Center)
                        Text("Pack x${fd.pack} · Tienes: ${state.foodBag[fd.id] ?: 0}", style = MaterialTheme.typography.labelSmall, color = AxoTextMuted)
                        AxoActionButton(
                            text = "Comprar (${fd.cost} 🪙)",
                            style = AxoBtnStyle.PINK,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { vm.buyFood(fd.id) },
                        )
                    }
                }
            }
            "eggs" -> {
                ChunkedGrid(GameCatalog.EGGS, columns = 2) { eg ->
                    AxoCard(modifier = Modifier.fillMaxWidth()) {
                        EmojiSwatch(eg.icon, parseHexColor(eg.colorHex))
                        Text(eg.name, style = MaterialTheme.typography.titleSmall, color = AxoText)
                        Text("Bolsa: ${state.eggBag.size}/4", style = MaterialTheme.typography.labelSmall, color = AxoTextMuted)
                        AxoActionButton(
                            text = "Comprar (${eg.cost} 🪙)",
                            style = AxoBtnStyle.PINK,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { vm.buyEgg(eg.id) },
                        )
                    }
                }
                val upLeft = 6 - state.capUpgrades
                val upCost = 900 + state.capUpgrades * 300
                AxoCard(modifier = Modifier.fillMaxWidth()) {
                    EmojiSwatch("📦", Color(0xFF312561))
                    Text("+1 Espacio Acuario", style = MaterialTheme.typography.titleSmall, color = AxoText)
                    Text("${state.capacity}/12 (+$upLeft disp.)", style = MaterialTheme.typography.labelMedium, color = AxoTextMuted)
                    AxoActionButton(
                        text = if (upLeft <= 0) "Máximo ✓" else "$upCost 🪙",
                        style = AxoBtnStyle.GREEN,
                        enabled = upLeft > 0,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { vm.upgradeCapacity() },
                    )
                }
            }
            "dec" -> {
                ChunkedGrid(GameCatalog.DECORS, columns = 2) { d ->
                    val owned = state.unlockedDecor.contains(d.id)
                    AxoCard(modifier = Modifier.fillMaxWidth()) {
                        EmojiSwatch(d.icon, Color(0xFF26204D))
                        Text(d.name, style = MaterialTheme.typography.titleSmall, color = AxoText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        AxoActionButton(
                            text = if (owned) "Comprado ✓" else "${d.cost} 🪙",
                            style = AxoBtnStyle.BLUE,
                            enabled = !owned,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { vm.buyDecor(d.id) },
                        )
                    }
                }
            }
            "acc" -> {
                val paidAccs = GameCatalog.ACCS.filter { it.cost > 0 }
                ChunkedGrid(paidAccs, columns = 2) { ac ->
                    val owned = state.unlockedAcc.contains(ac.id)
                    AxoCard(modifier = Modifier.fillMaxWidth()) {
                        EmojiSwatch(ac.icon, Color(0xFF26204D))
                        Text(ac.name, style = MaterialTheme.typography.titleSmall, color = AxoText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        AxoActionButton(
                            text = if (owned) "Comprado ✓" else "${ac.cost} 🪙",
                            style = AxoBtnStyle.BLUE,
                            enabled = !owned,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { vm.buyAccessory(ac.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DecorModal(state: GameUiState, vm: GameViewModel) {
    AxoModalDialog(
        title = "🏡 Hábitats (9) y Decoraciones (${state.placedDecor.size}/7)",
        onDismiss = { vm.closeModal() },
    ) {
        Text("🌊 9 Hábitats", style = MaterialTheme.typography.titleSmall, color = AxoGold)
        ChunkedGrid(GameCatalog.THEMES, columns = 2) { t ->
            val unlocked = state.unlockedThemes.contains(t.id)
            val active = state.themeId == t.id
            AxoCard(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.verticalGradient(listOf(parseHexColor(t.topHex), parseHexColor(t.botHex))))
                        .border(2.dp, Color(0x4D000000), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("🌊", fontSize = 22.sp)
                }
                Text(t.name, style = MaterialTheme.typography.titleSmall, color = AxoText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                AxoActionButton(
                    text = when {
                        active -> "Activo ✓"
                        unlocked -> "Usar"
                        else -> "${t.cost} 🪙"
                    },
                    style = if (active) AxoBtnStyle.PINK else AxoBtnStyle.BLUE,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { vm.selectOrBuyTheme(t.id) },
                )
            }
        }

        Spacer(modifier = Modifier.padding(top = 4.dp))
        Text("🪴 Tus Decoraciones (Máx 7 puestas)", style = MaterialTheme.typography.titleSmall, color = AxoCyan)
        val ownedDecors = state.unlockedDecor.mapNotNull { id -> GameCatalog.DECORS.find { it.id == id } }
        ChunkedGrid(ownedDecors, columns = 2) { d ->
            val isPlaced = state.placedDecor.any { it.id == d.id }
            AxoCard(modifier = Modifier.fillMaxWidth()) {
                EmojiSwatch(d.icon, Color(0xFF26204D))
                Text(d.name, style = MaterialTheme.typography.titleSmall, color = AxoText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                AxoActionButton(
                    text = if (isPlaced) "Quitar" else "Poner",
                    style = if (isPlaced) AxoBtnStyle.PINK else AxoBtnStyle.BLUE,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { vm.togglePlacedDecor(d.id) },
                )
            }
        }
    }
}

@Composable
private fun ExploreMapModal(vm: GameViewModel) {
    AxoModalDialog(
        title = "🛸 Mapa del Océano",
        onDismiss = { vm.closeModal() },
    ) {
        Text(
            "Pilota tu submarino tocando o arrastrando en el agua para recoger monedas, cristales y huevos.",
            style = MaterialTheme.typography.bodyMedium,
            color = AxoTextMuted,
        )
        ChunkedGrid(GameCatalog.REGIONS, columns = 2) { r ->
            AxoCard(modifier = Modifier.fillMaxWidth()) {
                EmojiSwatch(r.icon, parseHexColor(r.topHex))
                Text(r.name, style = MaterialTheme.typography.titleSmall, color = AxoText, textAlign = TextAlign.Center)
                Text(r.desc, style = MaterialTheme.typography.labelSmall, color = AxoTextMuted, textAlign = TextAlign.Center)
                AxoActionButton(
                    text = "¡Zarpar!",
                    style = AxoBtnStyle.PINK,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { vm.launchExplore(r.id) },
                )
            }
        }
    }
}

@Composable
private fun MyPetsModal(state: GameUiState, vm: GameViewModel) {
    AxoModalDialog(
        title = "Mis Ajolotes (${state.axolotls.size}/${state.capacity})",
        titleLeadingIcon = { AxolotlFaceIcon(speciesId = state.avatarSp, size = 22.dp) },
        onDismiss = { vm.closeModal() },
    ) {
        ChunkedGrid(state.axolotls, columns = 2) { a ->
            val sp = GameCatalog.getSp(a.speciesId)
            val ac = GameCatalog.getAc(a.accessory)
            AxoCard(modifier = Modifier.fillMaxWidth()) {
                AxolotlPortrait(speciesId = a.speciesId, accessoryId = a.accessory, size = 54.dp)
                Text("${a.nickname} · Nv.${a.level}", style = MaterialTheme.typography.titleSmall, color = AxoText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                RarityBadge(sp.rarity)
                Text(
                    text = "❤️ ${a.health.toInt()}% ${if (a.sick) "🤢" else ""} · ${ac.icon}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (a.health < 60f) Color(0xFFFCA5A5) else Color(0xFF86EFAC),
                    fontWeight = FontWeight.Bold,
                )
                AxoActionButton(
                    text = "Ver Ficha",
                    style = AxoBtnStyle.BLUE,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { vm.openPetSheet(a.uid) },
                )
            }
        }
    }
}

@Composable
private fun NotifsModal(state: GameUiState, vm: GameViewModel) {
    AxoModalDialog(
        title = "🔔 Notificaciones",
        onDismiss = { vm.closeModal() },
    ) {
        AxoActionButton(
            text = if (state.notifsEnabled) "🔔 Activadas" else "🔕 Desactivadas",
            style = if (state.notifsEnabled) AxoBtnStyle.GREEN else AxoBtnStyle.PINK,
            modifier = Modifier.fillMaxWidth(),
            onClick = { vm.toggleNotifs() },
        )
        state.notifications.forEach { n ->
            AxoCard(modifier = Modifier.fillMaxWidth()) {
                Text("• $n", style = MaterialTheme.typography.bodyMedium, color = AxoText, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun EventsModal(vm: GameViewModel) {
    AxoModalDialog(
        title = "🏆 Festival Acuático",
        onDismiss = { vm.closeModal() },
    ) {
        AxoCard(modifier = Modifier.fillMaxWidth()) {
            Text("🎁 ¡Regalo del Festival!", style = MaterialTheme.typography.titleMedium, color = AxoGoldBright)
            Text(
                "Reclama +800 🪙 y 1 Huevo Pastel para incubar en tu acuario.",
                style = MaterialTheme.typography.bodyMedium,
                color = AxoText,
                textAlign = TextAlign.Center,
            )
            AxoActionButton(
                text = "Reclamar premio",
                style = AxoBtnStyle.PINK,
                modifier = Modifier.fillMaxWidth(),
                onClick = { vm.claimFestivalReward() },
            )
        }
    }
}

@Composable
private fun SettingsModal(state: GameUiState, vm: GameViewModel) {
    var confirmReset by remember { mutableStateOf(false) }

    AxoModalDialog(
        title = "⚙️ Ajustes",
        onDismiss = { vm.closeModal() },
    ) {
        AxoActionButton(
            text = if (state.musicOn) "🎵 Pausar Música" else "🎵 Activar Música",
            style = AxoBtnStyle.BLUE,
            modifier = Modifier.fillMaxWidth(),
            onClick = { vm.toggleMusic() },
        )
        AxoActionButton(
            text = if (state.sfxOn) "🔊 Silenciar Sonidos" else "🔇 Activar Sonidos",
            style = AxoBtnStyle.BLUE,
            modifier = Modifier.fillMaxWidth(),
            onClick = { vm.toggleSfx() },
        )
        AxoActionButton(
            text = if (state.notifsEnabled) "🔔 Desactivar Notificaciones" else "🔔 Activar Notificaciones",
            style = AxoBtnStyle.BLUE,
            modifier = Modifier.fillMaxWidth(),
            onClick = { vm.toggleNotifs() },
        )
        AxoActionButton(
            text = "🗑️ Reiniciar esta cuenta",
            style = AxoBtnStyle.PINK,
            modifier = Modifier.fillMaxWidth(),
            onClick = { confirmReset = true },
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("¿Reiniciar cuenta actual?") },
            text = { Text("Volverás a empezar con 950 monedas y Lulú.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    vm.resetCurrentAccount()
                }) { Text("Reiniciar", color = Color(0xFFEF4444)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("Cancelar") }
            },
        )
    }
}

@Composable
fun <T> ChunkedGrid(
    items: List<T>,
    columns: Int,
    itemContent: @Composable (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(columns).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowItems.forEach { item ->
                    Box(modifier = Modifier.weight(1f)) {
                        itemContent(item)
                    }
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun axoFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = AxoText,
    unfocusedTextColor = AxoText,
    focusedContainerColor = Color(0xFF120D26),
    unfocusedContainerColor = Color(0xFF120D26),
    focusedBorderColor = AxoCyan,
    unfocusedBorderColor = PanelBorderSoft,
    cursorColor = AxoCyan,
)
