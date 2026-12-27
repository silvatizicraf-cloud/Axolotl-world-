package com.example.ui

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.GameCatalog
import com.example.game.GameUiState
import com.example.game.GameViewModel
import com.example.game.ModalType
import com.example.game.TradeSlotItem
import com.example.ui.theme.AxoCyan
import com.example.ui.theme.AxoGoldBright
import com.example.ui.theme.AxoGreen
import com.example.ui.theme.AxoPinkLight
import com.example.ui.theme.AxoText
import com.example.ui.theme.AxoTextMuted
import com.example.ui.theme.ChatBg
import com.example.ui.theme.ChatHeader
import com.example.ui.theme.ChatMeBubble
import com.example.ui.theme.ChatSendGreen
import com.example.ui.theme.ChatStickerDrawer
import com.example.ui.theme.ChatThemBubble
import com.example.ui.theme.PanelBorderSoft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.rememberCoroutineScope
import java.io.File

@Composable
fun SocialModalsHost(
    state: GameUiState,
    vm: GameViewModel,
) {
    when (state.modal) {
        ModalType.FRIENDS -> FriendsModal(state, vm)
        ModalType.CHAT -> FriendChatModal(state, vm)
        ModalType.TRADE_FRIEND -> FriendTradeModal(state, vm)
        ModalType.TRADE_STOCK -> TradeStockModal(state, vm)
        else -> Unit
    }
}

@Composable
private fun FriendsModal(state: GameUiState, vm: GameViewModel) {
    var codeInput by remember { mutableStateOf("") }
    AxoModalDialog(
        title = "👥 Amigos Online (${state.friendCode})",
        onDismiss = { vm.closeModal() },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = codeInput,
                onValueChange = { codeInput = it },
                placeholder = { Text("Código amigo (AXO-1001)", color = AxoTextMuted) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = axoFieldColors(),
            )
            AxoActionButton(
                text = "+ Agregar",
                style = AxoBtnStyle.GREEN,
                onClick = {
                    vm.addFriend(codeInput)
                    codeInput = ""
                },
            )
        }
        ChunkedGrid(state.friends, columns = 2) { fr ->
            AxoCard(modifier = Modifier.fillMaxWidth()) {
                AxolotlPortrait(speciesId = fr.avatarSp, size = 52.dp)
                Text(fr.name, style = MaterialTheme.typography.titleSmall, color = AxoText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("🟢 En línea · ${fr.code}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF6EE7B7))
                AxoActionButton(
                    text = "🏡 Visitar",
                    style = AxoBtnStyle.BLUE,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { vm.visitFriendTank(fr.code) },
                )
                AxoActionButton(
                    text = "💬 Chat IA",
                    style = AxoBtnStyle.GREEN,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { vm.openFriendChat(fr.code) },
                )
                AxoActionButton(
                    text = "🤝 Trade (8)",
                    style = AxoBtnStyle.PINK,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { vm.openFriendTrade(fr.code) },
                )
            }
        }
    }
}

@Composable
private fun FriendChatModal(state: GameUiState, vm: GameViewModel) {
    val friend = state.friends.find { it.code == state.selectedFriendCode } ?: state.friends.firstOrNull()
    if (friend == null) {
        vm.closeModal()
        return
    }
    var draft by remember { mutableStateOf("") }
    var showStickers by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val persisted = withContext(Dispatchers.IO) {
                    try {
                        val dir = File(context.filesDir, "chat_images").apply { mkdirs() }
                        val outFile = File(dir, "img_${System.currentTimeMillis()}.jpg")
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            outFile.outputStream().use { output -> input.copyTo(output) }
                        }
                        if (outFile.exists() && outFile.length() > 0L) Uri.fromFile(outFile).toString() else uri.toString()
                    } catch (_: Exception) {
                        uri.toString()
                    }
                }
                vm.sendChatMessage(friend.code, "", persisted)
            }
        }
    }

    LaunchedEffect(friend.chat.size, state.chatTypingFriendCode, state.chatStreamingText) {
        val total = friend.chat.size + (if (state.chatTypingFriendCode == friend.code) 1 else 0)
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    AxoModalDialog(
        title = "💬 Chat con ${friend.name}",
        scrollable = false,
        onDismiss = { vm.closeModal() },
    ) {
        if (state.chatError != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF5C1A24))
                    .border(1.dp, Color(0xFFFCA5A5), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "⚠️ ${state.chatError}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { vm.dismissChatError() }) {
                    Text("OK", color = AxoGoldBright)
                }
            }
        } else if (state.isLiveAi) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF173A32))
                    .border(1.dp, AxoGreen.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(
                    text = "✨ Chat en vivo impulsado por Gemini",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFA7F3D0),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ChatBg)
                .border(2.dp, Color(0xFF233138), RoundedCornerShape(12.dp)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ChatHeader)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (state.chatTypingFriendCode == friend.code) "${friend.name} · escribiendo..." else "${friend.name} · 🟢 En línea",
                    style = MaterialTheme.typography.labelLarge,
                    color = AxoText,
                )
                Text(friend.code, style = MaterialTheme.typography.labelSmall, color = Color(0xFF94A3B8))
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp)
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(friend.chat) { msg ->
                    val isMe = msg.who == "me"
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = if (isMe) Alignment.CenterEnd else Alignment.CenterStart,
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 240.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isMe) ChatMeBubble else ChatThemBubble)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            if (msg.imageUri != null) {
                                ChatPickedImage(msg.imageUri)
                            }
                            if (msg.text.isNotBlank()) {
                                Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            }
                            Text(
                                text = msg.time,
                                fontSize = 9.sp,
                                color = Color(0xB3FFFFFF),
                                modifier = Modifier.align(Alignment.End),
                            )
                        }
                    }
                }
                if (state.chatTypingFriendCode == friend.code) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Column(
                                modifier = Modifier
                                    .widthIn(max = 240.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ChatThemBubble)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = state.chatStreamingText.ifEmpty { "..." },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }

            if (showStickers) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ChatStickerDrawer)
                        .horizontalScroll(rememberScrollState())
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    GameCatalog.CHAT_STICKERS.forEach { st ->
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF2B2254))
                                .clickable {
                                    vm.sendChatMessage(friend.code, st)
                                    showStickers = false
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(st, fontSize = 18.sp)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ChatHeader)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { showStickers = !showStickers }) {
                    Icon(
                        imageVector = Icons.Filled.SentimentSatisfiedAlt,
                        contentDescription = "Stickers",
                        tint = AxoPinkLight,
                    )
                }
                IconButton(onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) {
                    Icon(
                        imageVector = Icons.Filled.Image,
                        contentDescription = "Enviar imagen",
                        tint = AxoCyan,
                    )
                }
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Escribe un mensaje...", color = Color(0xFF94A3B8), fontSize = 13.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = axoFieldColors(),
                )
                Spacer(modifier = Modifier.size(4.dp))
                IconButton(
                    onClick = {
                        vm.sendChatMessage(friend.code, draft)
                        draft = ""
                    },
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ChatSendGreen),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Enviar mensaje",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatPickedImage(uriString: String) {
    val context = LocalContext.current
    var bitmap by remember(uriString) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(uriString) {
        bitmap = withContext(Dispatchers.IO) {
            try {
                val uri = Uri.parse(uriString)
                if (uri.scheme == "file" && uri.path != null) {
                    BitmapFactory.decodeFile(uri.path)?.asImageBitmap()
                } else {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)?.asImageBitmap()
                    }
                }
            } catch (_: Exception) {
                null
            }
        }
    }
    bitmap?.let { bmp ->
        Image(
            bitmap = bmp,
            contentDescription = "Imagen enviada",
            modifier = Modifier
                .size(140.dp)
                .clip(RoundedCornerShape(8.dp))
                .padding(bottom = 4.dp),
            contentScale = ContentScale.Crop,
        )
    } ?: Text("🖼️ Imagen adjunta", style = MaterialTheme.typography.labelMedium, color = AxoCyan)
}

@Composable
private fun FriendTradeModal(state: GameUiState, vm: GameViewModel) {
    val friend = state.friends.find { it.code == state.selectedFriendCode } ?: state.friends.firstOrNull()
    if (friend == null) {
        vm.closeModal()
        return
    }
    val myOffer = remember(friend.code) { mutableStateListOf<TradeSlotItem>() }
    val theirOffer = remember(friend.code) {
        val list = mutableStateListOf<TradeSlotItem>()
        friend.pets.take(2).forEach { p ->
            list.add(TradeSlotItem("axolotl", p.speciesId, p.nickname, petData = p))
        }
        friend.decors.take(2).forEach { d ->
            list.add(TradeSlotItem("decor", d, GameCatalog.getDecor(d).name))
        }
        friend.themes.firstOrNull { it != "pastel" }?.let { t ->
            list.add(TradeSlotItem("theme", t, GameCatalog.getTheme(t).name))
        }
        list
    }
    var inspected by remember { mutableStateOf<TradeSlotItem?>(null) }
    var inspectIsMine by remember { mutableStateOf(false) }
    var showAddMenu by remember { mutableStateOf(false) }
    var confirmDialog by remember { mutableStateOf(false) }

    val availableToAdd = remember(state.axolotls, state.unlockedDecor, state.unlockedThemes, myOffer.size) {
        val items = mutableListOf<TradeSlotItem>()
        state.axolotls.forEachIndexed { idx, a ->
            if (myOffer.none { it.kind == "axolotl" && it.petIndex == idx }) {
                items.add(TradeSlotItem("axolotl", a.speciesId, a.nickname, petIndex = idx, petData = a))
            }
        }
        state.unlockedDecor.forEach { id ->
            if (myOffer.none { it.kind == "decor" && it.id == id }) {
                items.add(TradeSlotItem("decor", id, GameCatalog.getDecor(id).name))
            }
        }
        state.unlockedThemes.filter { it != "pastel" }.forEach { id ->
            if (myOffer.none { it.kind == "theme" && it.id == id }) {
                items.add(TradeSlotItem("theme", id, GameCatalog.getTheme(id).name))
            }
        }
        items
    }

    AxoModalDialog(
        title = "🤝 Intercambio con ${friend.name} (Máx 8 c/u)",
        onDismiss = { vm.closeModal() },
    ) {
        Text(
            "💡 Toca cualquier objeto para ver rareza, precio, huevo, accesorio y stats.",
            style = MaterialTheme.typography.labelMedium,
            color = AxoGoldBright,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AxoCard(modifier = Modifier.weight(1f)) {
                Text("Tu Oferta (${myOffer.size}/8)", style = MaterialTheme.typography.labelLarge, color = AxoCyan)
                TradeGrid8(myOffer) { item ->
                    inspected = item
                    inspectIsMine = true
                }
            }
            AxoCard(modifier = Modifier.weight(1f)) {
                Text("${friend.name} (${theirOffer.size}/8)", style = MaterialTheme.typography.labelLarge, color = AxoPinkLight, maxLines = 1, overflow = TextOverflow.Ellipsis)
                TradeGrid8(theirOffer) { item ->
                    inspected = item
                    inspectIsMine = false
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth()) {
            AxoActionButton(
                text = "+ Agregar objeto a tu oferta",
                style = AxoBtnStyle.BLUE,
                enabled = myOffer.size < 8 && availableToAdd.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
                onClick = { showAddMenu = true },
            )
            DropdownMenu(expanded = showAddMenu, onDismissRequest = { showAddMenu = false }) {
                availableToAdd.forEach { candidate ->
                    DropdownMenuItem(
                        leadingIcon = {
                            if (candidate.kind == "axolotl") {
                                AxolotlFaceIcon(speciesId = candidate.petData?.speciesId ?: candidate.id, size = 20.dp)
                            } else {
                                Text(if (candidate.kind == "decor") "🪴" else "🌊", fontSize = 16.sp)
                            }
                        },
                        text = { Text(candidate.label) },
                        onClick = {
                            if (myOffer.size < 8) myOffer.add(candidate)
                            showAddMenu = false
                        },
                    )
                }
            }
        }

        AxoActionButton(
            text = "✅ Confirmar Intercambio",
            style = AxoBtnStyle.GREEN,
            modifier = Modifier.fillMaxWidth(),
            onClick = { confirmDialog = true },
        )
    }

    inspected?.let { it ->
        val details = buildTradeItemInfo(it)
        AlertDialog(
            onDismissRequest = { inspected = null },
            title = { Text(it.label) },
            text = { Text(details) },
            confirmButton = {
                TextButton(onClick = { inspected = null }) { Text("Cerrar") }
            },
            dismissButton = {
                if (inspectIsMine) {
                    TextButton(onClick = {
                        myOffer.remove(it)
                        inspected = null
                    }) { Text("Quitar", color = Color(0xFFEF4444)) }
                }
            },
        )
    }

    if (confirmDialog) {
        AlertDialog(
            onDismissRequest = { confirmDialog = false },
            title = { Text("¿Confirmar intercambio?") },
            text = { Text("Vas a intercambiar ${myOffer.size} objeto(s) con ${friend.name}.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDialog = false
                    vm.confirmFriendTrade(friend.code, myOffer.toList(), theirOffer.toList())
                }) { Text("Confirmar", color = AxoGreen) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDialog = false }) { Text("Cancelar") }
            },
        )
    }
}

@Composable
private fun TradeGrid8(items: List<TradeSlotItem>, onClickItem: (TradeSlotItem) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (row in 0 until 2) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (col in 0 until 4) {
                    val idx = row * 4 + col
                    val item = items.getOrNull(idx)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (item != null) Color(0xFF251D4D) else Color(0xFF130F29))
                            .border(
                                width = 1.5.dp,
                                color = if (item != null) AxoCyan else PanelBorderSoft,
                                shape = RoundedCornerShape(8.dp),
                            )
                            .clickable(enabled = item != null) {
                                if (item != null) onClickItem(item)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (item == null) {
                            Text("+", color = AxoTextMuted, fontSize = 14.sp)
                        } else if (item.kind == "axolotl") {
                            AxolotlPortrait(
                                speciesId = item.petData?.speciesId ?: item.id,
                                accessoryId = item.petData?.accessory ?: "none",
                                size = 34.dp,
                            )
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(if (item.kind == "decor") "🪴" else "🌊", fontSize = 14.sp)
                                Text(item.label.take(6), fontSize = 8.sp, color = AxoText, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun buildTradeItemInfo(it: TradeSlotItem): String = when (it.kind) {
    "axolotl" -> {
        val pd = it.petData
        val sp = GameCatalog.getSp(pd?.speciesId ?: it.id)
        val acName = GameCatalog.getAc(pd?.accessory ?: "none").name
        val price = GameCatalog.petTradeValue(sp)
        "AJOLOTE: ${pd?.nickname ?: sp.name}\n" +
            "• Categoría: ${if (sp.exclusive) "Exclusivo" else "Normal"} (${sp.rarity})\n" +
            "• Sale del huevo: ${sp.eggOrigin}\n" +
            "• Lleva puesto: $acName\n" +
            "• Valor estimado: $price 🪙\n" +
            "• Stats: Nv.${pd?.level ?: 1} | Salud ${(pd?.health ?: 100f).toInt()}% | Hambre ${(pd?.hunger ?: 90f).toInt()}% | Estamina ${(pd?.energy ?: 90f).toInt()}% | Diversión ${(pd?.funStat ?: 90f).toInt()}% | Amistad ${(pd?.friendship ?: 80f).toInt()}%"
    }
    "decor" -> {
        val d = GameCatalog.getDecor(it.id)
        "🪴 DECORACIÓN: ${d.name}\n• Rareza: ${if (d.cost >= 1100) "Raro" else "Común"}\n• Precio: ${d.cost} 🪙"
    }
    else -> {
        val t = GameCatalog.getTheme(it.id)
        "🌊 HÁBITAT: ${t.name}\n• Rareza: ${if (t.cost >= 1300) "Épico" else "Poco común"}\n• Precio: ${t.cost} 🪙"
    }
}

@Composable
private fun TradeStockModal(state: GameUiState, vm: GameViewModel) {
    val mm = state.stockTimerSec / 60
    val ss = (state.stockTimerSec % 60).toString().padStart(2, '0')
    var giveExpanded by remember { mutableStateOf(false) }
    var wantExpanded by remember { mutableStateOf(false) }

    val giveOptions = remember(state.axolotls, state.unlockedDecor, state.unlockedThemes) {
        val list = mutableListOf<Triple<String, String, String?>>()
        state.axolotls.forEachIndexed { idx, a -> list.add(Triple("ax:$idx", a.nickname, a.speciesId)) }
        state.unlockedDecor.forEach { d -> list.add(Triple("dc:$d", "🪴 ${GameCatalog.getDecor(d).name}", null)) }
        state.unlockedThemes.filter { it != "pastel" }.forEach { t -> list.add(Triple("th:$t", "🌊 ${GameCatalog.getTheme(t).name}", null)) }
        list
    }
    val wantOptions = remember {
        GameCatalog.SPECIES.filterNot { it.exclusive }.map { Triple(it.id, "${it.name} (${it.rarity})", it.id) }
    }
    var selectedGive by remember(giveOptions) { mutableStateOf(giveOptions.firstOrNull()?.first ?: "") }
    var selectedWant by remember { mutableStateOf(wantOptions.first().first) }

    AxoModalDialog(
        title = "🌍 Stock de Intercambio Online",
        onDismiss = { vm.closeModal() },
    ) {
        AxoActionButton(
            text = "🏛️ Entrar a la Plaza Abierta (Puestos y Subastas)",
            style = AxoBtnStyle.PINK,
            modifier = Modifier.fillMaxWidth(),
            onClick = { vm.enterTradeWorld() },
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF15102E))
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Text(
                text = "⏱️ Próximo reinicio automático: $mm:$ss",
                style = MaterialTheme.typography.labelLarge,
                color = AxoGoldBright,
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AxoTabPill("🌐 Stock Mundial", state.stockTab == "plaza") { vm.setStockTab("plaza") }
            AxoTabPill("📤 Mi Stock (${state.myStock.size})", state.stockTab == "mine") { vm.setStockTab("mine") }
        }

        if (state.stockTab == "plaza") {
            ChunkedGrid(state.stockOffers.mapIndexed { idx, o -> idx to o }, columns = 2) { (idx, o) ->
                AxoCard(modifier = Modifier.fillMaxWidth()) {
                    Text(o.user, style = MaterialTheme.typography.labelMedium, color = Color(0xFF6EE7B7), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (o.gType == "axolotl") {
                        AxolotlPortrait(speciesId = o.gId, size = 48.dp)
                    } else {
                        EmojiSwatch(if (o.gType == "theme") "🌊" else "🪴", Color(0xFF163059))
                    }
                    Text("Da: ${o.gLabel}", style = MaterialTheme.typography.labelMedium, color = AxoText, textAlign = TextAlign.Center)
                    Text("Pide: ${o.wLabel}", style = MaterialTheme.typography.labelSmall, color = AxoGoldBright, textAlign = TextAlign.Center)
                    AxoActionButton(
                        text = "Intercambiar",
                        style = AxoBtnStyle.GREEN,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { vm.acceptStockOffer(idx) },
                    )
                }
            }
        } else {
            AxoCard(modifier = Modifier.fillMaxWidth()) {
                Text("Publicar en el Stock Mundial", style = MaterialTheme.typography.titleSmall, color = AxoText)
                Box(modifier = Modifier.fillMaxWidth()) {
                    val giveLabel = giveOptions.find { it.first == selectedGive }?.second ?: "Seleccionar..."
                    AxoActionButton(
                        text = "Das: $giveLabel",
                        style = AxoBtnStyle.PURPLE,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { giveExpanded = true },
                    )
                    DropdownMenu(expanded = giveExpanded, onDismissRequest = { giveExpanded = false }) {
                        giveOptions.forEach { (key, label, speciesId) ->
                            DropdownMenuItem(
                                leadingIcon = speciesId?.let { spId -> { AxolotlFaceIcon(speciesId = spId, size = 18.dp) } },
                                text = { Text(label) },
                                onClick = {
                                    selectedGive = key
                                    giveExpanded = false
                                },
                            )
                        }
                    }
                }
                Box(modifier = Modifier.fillMaxWidth()) {
                    val wantLabel = wantOptions.find { it.first == selectedWant }?.second ?: "Seleccionar..."
                    AxoActionButton(
                        text = "Pides: $wantLabel",
                        style = AxoBtnStyle.PURPLE,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { wantExpanded = true },
                    )
                    DropdownMenu(expanded = wantExpanded, onDismissRequest = { wantExpanded = false }) {
                        wantOptions.forEach { (key, label, speciesId) ->
                            DropdownMenuItem(
                                leadingIcon = speciesId?.let { spId -> { AxolotlFaceIcon(speciesId = spId, size = 18.dp) } },
                                text = { Text(label) },
                                onClick = {
                                    selectedWant = key
                                    wantExpanded = false
                                },
                            )
                        }
                    }
                }
                AxoActionButton(
                    text = "📤 Poner en Stock",
                    style = AxoBtnStyle.PINK,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { vm.publishToStock(selectedGive, selectedWant) },
                )
            }
            if (state.myStock.isNotEmpty()) {
                ChunkedGrid(state.myStock, columns = 2) { ms ->
                    AxoCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Das: ${ms.giveLabel}", style = MaterialTheme.typography.labelLarge, color = AxoText)
                        Text("Pides: ${GameCatalog.getSp(ms.wantId).name}", style = MaterialTheme.typography.labelSmall, color = AxoGoldBright)
                    }
                }
            }
        }
    }
}
