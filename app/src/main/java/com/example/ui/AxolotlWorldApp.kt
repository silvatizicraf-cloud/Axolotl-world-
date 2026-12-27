package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.AppMode
import com.example.game.GameCatalog
import com.example.game.GameUiState
import com.example.game.GameViewModel
import com.example.game.ModalType
import com.example.game.ToolType
import com.example.ui.theme.AxoCyan
import com.example.ui.theme.AxoGoldBright
import com.example.ui.theme.AxoPink
import com.example.ui.theme.AxoPinkLight
import com.example.ui.theme.AxoRed
import com.example.ui.theme.AxoText
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.OceanBgDeep
import com.example.ui.theme.PanelHeaderBottom
import com.example.ui.theme.PanelHeaderTop
import com.example.ui.theme.ToolbarBg
import com.example.ui.theme.WoodBorder
import com.example.ui.theme.WoodBottom
import com.example.ui.theme.WoodText
import com.example.ui.theme.WoodTop
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AxolotlWorldApp(vm: GameViewModel) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val renderSnapshot by vm.renderState.collectAsStateWithLifecycle()

    BackHandler(enabled = state.modal != ModalType.NONE || state.mode != AppMode.MENU) {
        when {
            state.modal != ModalType.NONE -> vm.closeModal()
            state.mode == AppMode.TRADE_WORLD -> vm.backToMenu()
            state.mode == AppMode.EXPLORE || state.mode == AppMode.VISIT -> vm.exitSubModes()
            state.mode == AppMode.TANK -> vm.backToMenu()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OceanBgDeep)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top HUD only when inside the aquarium, explore, or visit
            if (state.mode != AppMode.MENU) {
                GameHudBar(state, vm)
            }

            // Live underwater Aquarium / Menu / Explore / Visit viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color(0xFF0D1F45)),
            ) {
                if (state.mode == AppMode.TRADE_WORLD) {
                    TradeWorldOverlay(
                        state = state,
                        vm = vm,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    AquariumCanvas(
                        snapshot = renderSnapshot,
                        modifier = Modifier.fillMaxSize(),
                        onPointerDown = vm::onCanvasDown,
                        onPointerMove = vm::onCanvasMove,
                        onPointerUp = vm::onCanvasUp,
                    )
                }

                // Toast feedback pill
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.toast != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xF215102E))
                            .border(2.dp, AxoPink, RoundedCornerShape(999.dp))
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = state.toast.orEmpty(),
                            style = MaterialTheme.typography.labelLarge,
                            color = AxoText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Notification popup
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.notifPopup != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 48.dp, end = 10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 240.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFF312561), Color(0xFF582475))))
                            .border(2.dp, AxoGoldBright, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = state.notifPopup.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = AxoText,
                        )
                    }
                }

                // Toxic dirt 7-min warning banner OR needs-medicine hint
                if (state.mode == AppMode.TANK) {
                    val anySick = state.axolotls.any { it.sick || it.health < 75f }
                    if (state.toxicSecondsRemaining > 0) {
                        val mm = state.toxicSecondsRemaining / 60
                        val ss = (state.toxicSecondsRemaining % 60).toString().padStart(2, '0')
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xEB7F1D1D))
                                .border(2.dp, Color(0xFFFCA5A5), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = "☣️ ¡Limpiar suciedad! $mm:$ss",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                            )
                        }
                    } else if (anySick && state.dirtCount == 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xEB1E3A8A))
                                .border(2.dp, Color(0xFF93C5FD), RoundedCornerShape(10.dp))
                                .clickable { vm.selectTool(ToolType.MEDICINE) }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = "💊 ¡Dales medicina! (${state.medicineBag} en bolsa)",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                            )
                        }
                    }
                }

                // Explore banner
                if (state.mode == AppMode.EXPLORE) {
                    val regionName = GameCatalog.getRegion(state.exploreRegionId).name
                    FloatingModeBanner(
                        text = "🛸 $regionName · Tesoros: ${state.exploreTreasureCount}",
                        onBack = { vm.backToMenu() },
                        backLabel = "Menú",
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                    )
                }

                // Visit banner
                if (state.mode == AppMode.VISIT) {
                    FloatingModeBanner(
                        text = "🏡 Acuario de ${state.visitFriend?.name.orEmpty()}",
                        onBack = { vm.exitSubModes() },
                        backLabel = "Volver",
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                    )
                }

                // Egg bag pills (bottom-left in tank)
                if (state.mode == AppMode.TANK && state.eggBag.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        state.eggBag.forEachIndexed { idx, eid ->
                            val et = GameCatalog.getEgg(eid)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(Brush.verticalGradient(listOf(Color(0xFFFFF1F8), Color(0xFFFFD6EA))))
                                    .border(2.dp, Color(0xFF963872), RoundedCornerShape(11.dp))
                                    .clickable { vm.placeEgg(idx) }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                            ) {
                                Text(
                                    text = "${et.icon} Colocar ${et.name}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF591C43),
                                    fontWeight = FontWeight.Black,
                                )
                            }
                        }
                    }
                }

                // Food bag selector pills (bottom-right when Feed tool active)
                if (state.mode == AppMode.TANK && state.tool == ToolType.FEED) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        GameCatalog.FOODS.forEach { fd ->
                            val cnt = if (fd.id == "worm") -1 else (state.foodBag[fd.id] ?: 0)
                            if (fd.id != "worm" && cnt <= 0) return@forEach
                            val active = state.activeFood == fd.id
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) AxoPink else Color(0xE015102E))
                                    .border(2.dp, if (active) Color.White else Color(0xFF6C5CE7), RoundedCornerShape(10.dp))
                                    .clickable { vm.selectActiveFood(fd.id) }
                                    .padding(horizontal = 9.dp, vertical = 6.dp),
                            ) {
                                val countLabel = if (cnt < 0) "∞" else cnt.toString()
                                Text(
                                    text = "${fd.icon} ${fd.name} ($countLabel)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }

                // Medicine stock pill (bottom-right when Medicine tool active)
                if (state.mode == AppMode.TANK && state.tool == ToolType.MEDICINE) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xEB14532D))
                            .border(2.dp, Color(0xFF86EFAC), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = if (state.medicineBag > 0) {
                                "💊 Stock: ${state.medicineBag} · Toca un ajolote"
                            } else {
                                "💊 Sin stock · Ve a Menú → Tienda (120 🪙)"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                // Main Menu overlay matching reference image layout
                if (state.mode == AppMode.MENU) {
                    TitleOverlay(state, vm)
                }
            }

            // Focused aquarium care toolbar ONLY inside TANK (all other places are accessed from Main Menu!)
            if (state.mode == AppMode.TANK) {
                ToolBar(state.tool, vm::selectTool)
            }
        }

        // Modals
        CoreModalsHost(state, vm)
        SocialModalsHost(state, vm)
        PlazaModalsHost(state, vm)
    }
}

@Composable
private fun TitleOverlay(state: GameUiState, vm: GameViewModel) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        val isLandscape = maxWidth > maxHeight || maxHeight < 500.dp
        if (isLandscape) {
            LandscapeTitleLayout(state, vm)
        } else {
            PortraitTitleLayout(state, vm)
        }
    }
}

@Composable
private fun LandscapeTitleLayout(state: GameUiState, vm: GameViewModel) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top Row: Welcome wooden sign | Compact Crowned Logo + ribbon | 3 icon buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            WelcomeWoodSign(state, vm, compact = true)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    CrownBadge(modifier = Modifier.size(width = 28.dp, height = 18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    GillWingGraphic(isRight = false, modifier = Modifier.size(width = 18.dp, height = 22.dp))
                    Text(
                        text = "Axolotl ",
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        lineHeight = 26.sp,
                        color = Color(0xFFFFA6D2),
                        style = MaterialTheme.typography.titleLarge.copy(
                            shadow = Shadow(color = Color(0xFF591B52), offset = Offset(0f, 3f), blurRadius = 4f),
                        ),
                    )
                    Text(
                        text = "World",
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        lineHeight = 26.sp,
                        color = Color(0xFFB3E5FF),
                        style = MaterialTheme.typography.titleLarge.copy(
                            shadow = Shadow(color = Color(0xFF28286B), offset = Offset(0f, 3f), blurRadius = 4f),
                        ),
                    )
                    GillWingGraphic(isRight = true, modifier = Modifier.size(width = 18.dp, height = 22.dp))
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFFFDF2FA))
                        .border(1.5.dp, Color(0xFF6B285C), RoundedCornerShape(999.dp))
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "Cuida · Colecciona · Explora · Juega Juntos",
                        fontSize = 10.sp,
                        color = Color(0xFF5B1F4E),
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TopSquareVectorIcon(Icons.Filled.Settings, "Ajustes", "menu_top_settings") {
                    vm.openModal(ModalType.SETTINGS)
                }
                TopSquareVectorIcon(Icons.Filled.Group, "Amigos", "menu_top_friends") {
                    vm.openModal(ModalType.FRIENDS)
                }
                TopSquareVectorIcon(Icons.AutoMirrored.Filled.MenuBook, "Axopedia", "menu_top_axopedia") {
                    vm.openModal(ModalType.AXOPEDIA)
                }
            }
        }

        // Bottom Row: Festival card (left) | Compact 2-column menu stack (center) | Wood sign (right)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            FestivalBannerCard(vm)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
                    .widthIn(max = 370.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                MenuPillButton(
                    text = "⭐   ▶ Jugar   ⭐",
                    top = Color(0xFFFF90C4),
                    bottom = Color(0xFFE34D95),
                    isPlay = true,
                    compact = true,
                    tag = "play_button",
                    onClick = vm::enterGame,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MenuPillButton(
                        text = "🐾 Mi Cuenta",
                        top = Color(0xFFC2AEFF),
                        bottom = Color(0xFF8C72E8),
                        compact = true,
                        modifier = Modifier.weight(1f),
                        tag = "menu_account_button",
                        onClick = { vm.openModal(ModalType.PROFILE) },
                    )
                    MenuPillButton(
                        text = "🛍️ Tienda",
                        top = Color(0xFF91DFFF),
                        bottom = Color(0xFF4CA5E8),
                        compact = true,
                        modifier = Modifier.weight(1f),
                        tag = "menu_shop_button",
                        onClick = { vm.openModal(ModalType.SHOP) },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MenuPillButton(
                        text = "🏆 Eventos",
                        top = Color(0xFF8CEBC1),
                        bottom = Color(0xFF3FB888),
                        compact = true,
                        modifier = Modifier.weight(1f),
                        tag = "menu_events_button",
                        onClick = { vm.openModal(ModalType.EVENTS) },
                    )
                    MenuPillButton(
                        text = "⚙️ Ajustes",
                        top = Color(0xFFBBA3FF),
                        bottom = Color(0xFF886DE0),
                        compact = true,
                        modifier = Modifier.weight(1f),
                        tag = "menu_settings_button",
                        onClick = { vm.openModal(ModalType.SETTINGS) },
                    )
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MenuMiniShortcut(label = "Explorar", emoji = "🛸", tag = "menu_explore_shortcut") {
                        vm.openModal(ModalType.EXPLORE_MAP)
                    }
                    MenuMiniShortcut(label = "Intercambiar", emoji = "🏛️", tag = "menu_stock_shortcut") {
                        vm.enterTradeWorld()
                    }
                    MenuMiniShortcut(label = "Hábitat", emoji = "🏡", tag = "menu_decor_shortcut") {
                        vm.openModal(ModalType.DECOR)
                    }
                    MenuMiniShortcut(
                        label = "Ajolotes",
                        leadingIcon = { AxolotlFaceIcon(speciesId = state.avatarSp, size = 16.dp) },
                        tag = "menu_pets_shortcut",
                    ) {
                        vm.openModal(ModalType.MY_PETS)
                    }
                }
            }

            BottomRightWoodSign()
        }
    }
}

@Composable
private fun PortraitTitleLayout(state: GameUiState, vm: GameViewModel) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top Row: Tilted welcome wooden sign (left) + 3 square purple icon buttons (right)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            WelcomeWoodSign(state, vm, compact = false)

            // Right: 3 square purple glossy icon buttons matching reference image (Settings, Friends, Axopedia)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                TopSquareVectorIcon(Icons.Filled.Settings, "Ajustes", "menu_top_settings") {
                    vm.openModal(ModalType.SETTINGS)
                }
                TopSquareVectorIcon(Icons.Filled.Group, "Amigos", "menu_top_friends") {
                    vm.openModal(ModalType.FRIENDS)
                }
                TopSquareVectorIcon(Icons.AutoMirrored.Filled.MenuBook, "Axopedia", "menu_top_axopedia") {
                    vm.openModal(ModalType.AXOPEDIA)
                }
            }
        }

        // Center: Crowned "Axolotl World" logo with pink gill wings + subtitle ribbon + stacked glossy buttons
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // Crown + Logo with axolotl gill wings
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CrownBadge(modifier = Modifier.size(width = 40.dp, height = 24.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    GillWingGraphic(isRight = false, modifier = Modifier.size(width = 28.dp, height = 34.dp))
                    Text(
                        text = "Axolotl",
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 42.sp,
                        lineHeight = 40.sp,
                        color = Color(0xFFFFA6D2),
                        style = MaterialTheme.typography.displayLarge.copy(
                            shadow = Shadow(color = Color(0xFF591B52), offset = Offset(0f, 5f), blurRadius = 6f),
                        ),
                    )
                    GillWingGraphic(isRight = true, modifier = Modifier.size(width = 28.dp, height = 34.dp))
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("🌿", fontSize = 18.sp)
                    Text(
                        text = "World",
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 36.sp,
                        lineHeight = 34.sp,
                        color = Color(0xFFB3E5FF),
                        style = MaterialTheme.typography.displayMedium.copy(
                            shadow = Shadow(color = Color(0xFF28286B), offset = Offset(0f, 5f), blurRadius = 6f),
                        ),
                    )
                    Text("⭐", fontSize = 16.sp)
                }
            }

            // Subtitle cream ribbon
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFFFDF2FA))
                    .border(2.dp, Color(0xFF6B285C), RoundedCornerShape(999.dp))
                    .padding(horizontal = 14.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "Cuida · Colecciona · Explora · Juega Juntos",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF5B1F4E),
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 5 main stacked glossy buttons exactly matching reference image
            Column(
                modifier = Modifier
                    .widthIn(max = 268.dp)
                    .fillMaxWidth(0.76f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MenuPillButton(
                    text = "⭐   ▶ Jugar   ⭐",
                    top = Color(0xFFFF90C4),
                    bottom = Color(0xFFE34D95),
                    isPlay = true,
                    tag = "play_button",
                    onClick = vm::enterGame,
                )
                MenuPillButton(
                    text = "🐾  Mi Cuenta",
                    top = Color(0xFFC2AEFF),
                    bottom = Color(0xFF8C72E8),
                    tag = "menu_account_button",
                    onClick = { vm.openModal(ModalType.PROFILE) },
                )
                MenuPillButton(
                    text = "🛍️  Tienda",
                    top = Color(0xFF91DFFF),
                    bottom = Color(0xFF4CA5E8),
                    tag = "menu_shop_button",
                    onClick = { vm.openModal(ModalType.SHOP) },
                )
                MenuPillButton(
                    text = "🏆  Eventos",
                    top = Color(0xFF8CEBC1),
                    bottom = Color(0xFF3FB888),
                    tag = "menu_events_button",
                    onClick = { vm.openModal(ModalType.EVENTS) },
                )
                MenuPillButton(
                    text = "⚙️  Ajustes",
                    top = Color(0xFFBBA3FF),
                    bottom = Color(0xFF886DE0),
                    tag = "menu_settings_button",
                    onClick = { vm.openModal(ModalType.SETTINGS) },
                )
            }

            Spacer(modifier = Modifier.height(3.dp))

            // Compact quick-access dock for remaining non-aquarium destinations (Explorar, Intercambiar, Hábitat, Mis Ajolotes)
            Row(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .widthIn(max = 360.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MenuMiniShortcut(label = "Explorar", emoji = "🛸", tag = "menu_explore_shortcut") {
                    vm.openModal(ModalType.EXPLORE_MAP)
                }
                MenuMiniShortcut(label = "Intercambiar", emoji = "🏛️", tag = "menu_stock_shortcut") {
                    vm.enterTradeWorld()
                }
                MenuMiniShortcut(label = "Hábitat", emoji = "🏡", tag = "menu_decor_shortcut") {
                    vm.openModal(ModalType.DECOR)
                }
                MenuMiniShortcut(
                    label = "Ajolotes",
                    leadingIcon = { AxolotlFaceIcon(speciesId = state.avatarSp, size = 18.dp) },
                    tag = "menu_pets_shortcut",
                ) {
                    vm.openModal(ModalType.MY_PETS)
                }
            }
        }

        // Bottom Row: Festival special event card (left) + wooden sign (right)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            FestivalBannerCard(vm)
            BottomRightWoodSign()
        }
    }
}

@Composable
private fun WelcomeWoodSign(state: GameUiState, vm: GameViewModel, compact: Boolean) {
    Box(
        modifier = Modifier
            .rotate(-4f)
            .minimumInteractiveComponentSize()
            .shadow(5.dp, RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFD6925A), Color(0xFF9F6034))))
            .border(2.5.dp, Color(0xFF532C12), RoundedCornerShape(10.dp))
            .clickable { vm.openModal(ModalType.PROFILE) }
            .padding(horizontal = if (compact) 8.dp else 11.dp, vertical = if (compact) 5.dp else 7.dp)
            .testTag("menu_welcome_sign"),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "¡Bienvenido a\nAxolotl World!",
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (compact) 10.sp else 12.sp,
                lineHeight = if (compact) 11.sp else 14.sp,
                color = Color(0xFFFFF8E8),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelLarge.copy(
                    shadow = Shadow(Color(0x883D1F0B), Offset(0f, 1.5f), 2f),
                ),
            )
            if (!compact) {
                Text(
                    text = "${state.accountName} · ${state.friendCode}",
                    fontSize = 9.sp,
                    color = Color(0xFFFFE5B8),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun FestivalBannerCard(vm: GameViewModel) {
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .shadow(4.dp, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF6B3DB8), Color(0xFF9F53DB))))
            .border(2.5.dp, Color(0xFFE9D5FF), RoundedCornerShape(12.dp))
            .clickable { vm.openModal(ModalType.EVENTS) }
            .padding(horizontal = 9.dp, vertical = 6.dp)
            .testTag("menu_festival_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text("🎁", fontSize = 18.sp)
        Column {
            Text(
                "¡Evento Especial!",
                style = MaterialTheme.typography.labelSmall,
                color = AxoGoldBright,
                fontWeight = FontWeight.Black,
            )
            Text(
                "¡Festival Acuático!",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                fontWeight = FontWeight.Black,
            )
            Text(
                "¡Participa ahora! ▶",
                fontSize = 9.sp,
                color = Color(0xFFFDE68A),
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun BottomRightWoodSign() {
    Box(
        modifier = Modifier
            .widthIn(max = 136.dp)
            .shadow(4.dp, RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .background(Brush.verticalGradient(listOf(WoodTop, WoodBottom)))
            .border(2.5.dp, WoodBorder, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Text(
            text = "Un mundo lleno\nde ajolotes\nte espera... ♥",
            style = MaterialTheme.typography.labelSmall,
            color = WoodText,
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 12.sp,
        )
    }
}

@Composable
private fun CrownBadge(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.1f, h * 0.9f)
            lineTo(w * 0.05f, h * 0.28f)
            lineTo(w * 0.30f, h * 0.56f)
            lineTo(w * 0.50f, h * 0.10f)
            lineTo(w * 0.70f, h * 0.56f)
            lineTo(w * 0.95f, h * 0.28f)
            lineTo(w * 0.90f, h * 0.9f)
            close()
        }
        drawPath(path, color = Color(0xFFFFD166))
        drawPath(path, color = Color(0xFF92400E), style = Stroke(2.2f, join = StrokeJoin.Round))
        drawCircle(Color(0xFFFF5E9A), radius = h * 0.12f, center = Offset(w * 0.5f, h * 0.65f))
        drawCircle(Color(0xFF67E8F9), radius = h * 0.09f, center = Offset(w * 0.27f, h * 0.70f))
        drawCircle(Color(0xFF67E8F9), radius = h * 0.09f, center = Offset(w * 0.73f, h * 0.70f))
    }
}

@Composable
private fun GillWingGraphic(isRight: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sx = if (isRight) 1f else -1f
        val startX = if (isRight) w * 0.08f else w * 0.92f
        val angles = listOf(-0.45f, 0f, 0.45f)
        angles.forEach { dy ->
            val endX = startX + sx * w * 0.78f
            val endY = h * (0.5f + dy * 0.78f)
            drawLine(
                color = Color(0xFF591B52),
                start = Offset(startX, h * 0.5f + dy * h * 0.2f),
                end = Offset(endX, endY),
                strokeWidth = 9.5f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = Color(0xFFFF6FAE),
                start = Offset(startX, h * 0.5f + dy * h * 0.2f),
                end = Offset(endX, endY),
                strokeWidth = 6.0f,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun TopSquareVectorIcon(
    icon: ImageVector,
    desc: String,
    tag: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .semantics { contentDescription = desc }
            .clickable(onClick = onClick)
            .size(38.dp)
            .shadow(3.dp, RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFC4B0FF), Color(0xFF7D62DB))))
            .border(2.2.dp, Color(0xFF2B1D59), RoundedCornerShape(10.dp))
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(21.dp),
        )
    }
}

@Composable
private fun MenuPillButton(
    text: String,
    top: Color,
    bottom: Color,
    isPlay: Boolean = false,
    compact: Boolean = false,
    modifier: Modifier = Modifier.fillMaxWidth(),
    tag: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .shadow(4.dp, RoundedCornerShape(13.dp))
            .clip(RoundedCornerShape(13.dp))
            .background(Brush.verticalGradient(listOf(top, bottom)))
            .border(2.2.dp, Color(0xFF2E1B54), RoundedCornerShape(13.dp))
            .clickable(onClick = onClick)
            .padding(
                vertical = when {
                    compact && isPlay -> 7.dp
                    compact -> 5.dp
                    isPlay -> 11.dp
                    else -> 7.dp
                },
                horizontal = if (compact) 8.dp else 12.dp,
            )
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        // Subtle glossy highlight strip along top
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth(0.9f)
                .height(3.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(Color(0x55FFFFFF)),
        )
        Text(
            text = text,
            fontFamily = FredokaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = when {
                compact && isPlay -> 17.sp
                compact -> 13.sp
                isPlay -> 20.sp
                else -> 15.sp
            },
            color = Color.White,
            style = MaterialTheme.typography.titleMedium.copy(
                shadow = Shadow(color = Color(0x88000000), offset = Offset(0f, 2f), blurRadius = 2f),
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun MenuMiniShortcut(
    label: String,
    emoji: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    tag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xDD25194D))
            .border(1.8.dp, Color(0xFF9E8CF7), RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        when {
            leadingIcon != null -> leadingIcon()
            emoji != null -> Text(emoji, fontSize = 14.sp)
        }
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
private fun GameHudBar(state: GameUiState, vm: GameViewModel) {
    val zoneLabel = when (state.mode) {
        AppMode.VISIT -> state.visitFriend?.name ?: "Visitando"
        AppMode.EXPLORE -> GameCatalog.getRegion(state.exploreRegionId).name
        AppMode.TRADE_WORLD -> "Plaza Abierta"
        else -> "Pueblo Burbuja"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(PanelHeaderTop, PanelHeaderBottom)))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Prominent Menú button so players clearly return to the menu to access Tienda, Explorar, Axopedia, etc.
        Row(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFFFF7EB8), Color(0xFFDB488E))))
                .border(1.5.dp, Color(0xFFFFE3F1), RoundedCornerShape(10.dp))
                .clickable { vm.backToMenu() }
                .padding(horizontal = 9.dp, vertical = 6.dp)
                .testTag("hud_menu_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Home,
                contentDescription = "Menú principal",
                tint = Color.White,
                modifier = Modifier.size(16.dp),
            )
            Text("Menú", style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.Black)
        }

        HudBadge(zoneLabel)
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0xA60A0C20))
                .border(1.dp, AxoCyan.copy(alpha = 0.4f), RoundedCornerShape(999.dp))
                .clickable { vm.openModal(ModalType.MY_PETS) }
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            AxolotlFaceIcon(speciesId = state.avatarSp, size = 15.dp)
            Text("${state.axolotls.size}/${state.capacity}", style = MaterialTheme.typography.labelMedium, color = AxoCyan, maxLines = 1)
        }
        CurrencyPill("🪙 ${state.coins}")
        CurrencyPill("💎 ${state.crystals}")
        CurrencyPill(if (state.filterLevel > 0) "🫧 Filtro Nv.${state.filterLevel}" else "🫧 Sin filtro")
        CurrencyPill("💊 ${state.medicineBag}")

        Box {
            MiniHudButton("🔔", "Notificaciones") { vm.openModal(ModalType.NOTIFS) }
            if (state.unreadCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(AxoRed)
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                ) {
                    Text(state.unreadCount.toString(), fontSize = 9.sp, color = Color.White, fontWeight = FontWeight.Black)
                }
            }
        }
        MiniHudButton(if (state.musicOn) "🎵" else "🔇", "Música", badgeText = if (state.musicOn) "On" else "Off") {
            vm.toggleMusic()
        }
        MiniHudButton(if (state.sfxOn) "🔊" else "🔕", "Sonidos") { vm.toggleSfx() }
    }
}

@Composable
private fun HudBadge(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xA60A0C20))
            .border(1.dp, AxoCyan.copy(alpha = 0.4f), RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = AxoCyan, maxLines = 1)
    }
}

@Composable
private fun CurrencyPill(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xB30C0A1C))
            .border(1.5.dp, Color(0x33FFFFFF), RoundedCornerShape(999.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = AxoText, maxLines = 1)
    }
}

@Composable
private fun MiniHudButton(
    emoji: String,
    desc: String,
    badgeText: String? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .semantics { contentDescription = desc }
            .clip(RoundedCornerShape(9.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF4F4096), Color(0xFF352969))))
            .border(1.5.dp, Color(0xFF8A78E6), RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(emoji, fontSize = 14.sp)
        if (badgeText != null) {
            Text(badgeText, style = MaterialTheme.typography.labelSmall, color = Color.White)
        }
    }
}

@Composable
private fun FloatingModeBanner(
    text: String,
    backLabel: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xEB0D122D))
            .border(2.dp, AxoCyan, RoundedCornerShape(12.dp))
            .padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = AxoText)
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF4F4096))
                .border(1.5.dp, Color(0xFF8A78E6), RoundedCornerShape(8.dp))
                .clickable(onClick = onBack)
                .padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Text(backLabel, style = MaterialTheme.typography.labelMedium, color = Color.White)
        }
    }
}

@Composable
private fun ToolBar(activeTool: ToolType, onSelect: (ToolType) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ToolbarBg)
            .border(width = 1.5.dp, color = Color(0xFF443582))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ToolType.entries.forEach { t ->
            val active = activeTool == t
            val bg = when {
                active && t.isNaughty -> Brush.verticalGradient(listOf(Color(0xFFFB7185), Color(0xFFBE123C)))
                active && t == ToolType.MEDICINE -> Brush.verticalGradient(listOf(Color(0xFF4ADE80), Color(0xFF15803D)))
                active -> Brush.verticalGradient(listOf(Color(0xFFFF7EB8), Color(0xFFD9488D)))
                else -> Brush.verticalGradient(listOf(Color(0xFF3C3170), Color(0xFF2B2254)))
            }
            val border = when {
                active && t.isNaughty -> Color(0xFFFECDD3)
                active && t == ToolType.MEDICINE -> Color(0xFFBBF7D0)
                active -> Color(0xFFFFE3F1)
                else -> Color(0xFF5F4FB3)
            }
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(bg)
                    .border(2.dp, border, RoundedCornerShape(10.dp))
                    .clickable { onSelect(t) }
                    .padding(horizontal = 10.dp, vertical = 7.dp)
                    .testTag("tool_${t.name.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(t.icon, fontSize = 14.sp)
                Text(t.label, style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1)
            }
        }
    }
}
