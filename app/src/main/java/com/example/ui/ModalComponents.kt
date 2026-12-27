package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.game.GameCatalog
import com.example.ui.theme.AxoBlue
import com.example.ui.theme.AxoCyan
import com.example.ui.theme.AxoGold
import com.example.ui.theme.AxoGreen
import com.example.ui.theme.AxoGreenDeep
import com.example.ui.theme.AxoPink
import com.example.ui.theme.AxoPinkDeep
import com.example.ui.theme.AxoRed
import com.example.ui.theme.AxoText
import com.example.ui.theme.BambooBg
import com.example.ui.theme.BambooBorder
import com.example.ui.theme.BambooCard
import com.example.ui.theme.BambooHeader
import com.example.ui.theme.BambooText
import com.example.ui.theme.PanelBorder
import com.example.ui.theme.PanelBorderSoft
import com.example.ui.theme.PanelCardBg
import com.example.ui.theme.PanelDark
import com.example.ui.theme.PanelHeaderTop
import com.example.ui.theme.parseHexColor

@Composable
fun AxoModalDialog(
    title: String,
    bamboo: Boolean = false,
    scrollable: Boolean = true,
    titleLeadingIcon: (@Composable () -> Unit)? = null,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val bgColor = if (bamboo) BambooBg else PanelDark
    val borderColor = if (bamboo) BambooBorder else PanelBorder
    val headerBg = if (bamboo) BambooHeader else PanelHeaderTop
    val headerTextColor = if (bamboo) Color(0xFFFFF6E5) else AxoGold
    val dividerColor = if (bamboo) BambooBorder else PanelBorderSoft

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            val isLandscape = maxWidth > maxHeight
            val widthFraction = if (isLandscape) 0.88f else 0.96f
            val maxDialogHeight = (maxHeight * 0.94f).coerceAtMost(680.dp)
            Surface(
                modifier = Modifier
                    .fillMaxWidth(widthFraction)
                    .heightIn(max = maxDialogHeight)
                    .border(4.dp, borderColor, RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                color = bgColor,
                shadowElevation = 18.dp,
            ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(headerBg)
                        .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (titleLeadingIcon != null) {
                            titleLeadingIcon()
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = headerTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("modal_close_button"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(AxoRed)
                                .border(2.dp, Color(0xFF7F1D1D), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Cerrar ventana",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(dividerColor),
                )
                val bodyMod = if (scrollable) {
                    Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .padding(10.dp)
                }
                Column(
                    modifier = bodyMod,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    content = content,
                )
            }
        }
        }
    }
}

@Composable
fun AxoCard(
    bamboo: Boolean = false,
    locked: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val bg = when {
        bamboo && locked -> Color(0xFFA86B3A)
        bamboo -> BambooCard
        else -> PanelCardBg
    }
    val border = if (bamboo) BambooBorder else PanelBorderSoft
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(if (bamboo) 2.5.dp else 1.5.dp, border),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
            content = content,
        )
    }
}

enum class AxoBtnStyle { BLUE, PINK, GREEN, PURPLE, DANGER }

@Composable
fun AxoActionButton(
    text: String,
    style: AxoBtnStyle = AxoBtnStyle.BLUE,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val (bg, contentCol, borderCol) = when (style) {
        AxoBtnStyle.BLUE -> Triple(AxoCyan, Color(0xFF071936), AxoBlue)
        AxoBtnStyle.PINK -> Triple(AxoPink, Color.White, Color(0xFF831843))
        AxoBtnStyle.GREEN -> Triple(AxoGreen, Color(0xFF052E16), AxoGreenDeep)
        AxoBtnStyle.PURPLE -> Triple(Color(0xFF4F4096), Color.White, Color(0xFF8A78E6))
        AxoBtnStyle.DANGER -> Triple(AxoRed, Color.White, Color(0xFF7F1D1D))
    }
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(11.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = bg,
            contentColor = contentCol,
            disabledContainerColor = bg.copy(alpha = 0.42f),
            disabledContentColor = contentCol.copy(alpha = 0.65f),
        ),
        border = BorderStroke(2.dp, borderCol.copy(alpha = if (enabled) 1f else 0.45f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun AxoTabPill(
    text: String,
    selected: Boolean,
    bamboo: Boolean = false,
    onClick: () -> Unit,
) {
    val bg = when {
        bamboo && selected -> Color(0xFFF59E0B)
        bamboo -> Color(0xFF9B5E34)
        selected -> AxoPink
        else -> Color(0xFF352969)
    }
    val fg = when {
        bamboo && selected -> Color(0xFF2D1600)
        else -> AxoText
    }
    val border = when {
        bamboo -> Color(0xFF593116)
        selected -> Color(0xFFFFE3F1)
        else -> PanelBorderSoft
    }
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(2.dp, border, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            color = fg,
            maxLines = 1,
        )
    }
}

@Composable
fun RarityBadge(rarity: String) {
    val isExclusive = rarity.startsWith("Exclusivo")
    val isLegend = rarity.startsWith("Legendario")
    val bgBrush = if (isExclusive) {
        Brush.horizontalGradient(listOf(Color(0xFFF59E0B), Color(0xFFEC4899)))
    } else {
        val c = parseHexColor(GameCatalog.rarityBadgeColorHex(rarity))
        Brush.horizontalGradient(listOf(c, c))
    }
    val fg = if (isLegend) Color(0xFF2D1600) else Color.White
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(bgBrush)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(
            text = rarity.uppercase(),
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            color = fg,
            maxLines = 1,
        )
    }
}

@Composable
fun EmojiSwatch(
    emoji: String,
    bgColor: Color,
    size: Dp = 48.dp,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(2.dp, Color(0x4D000000), RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = emoji, fontSize = 22.sp)
    }
}

@Composable
fun StatBarRow(
    label: String,
    value: Float,
    barColors: List<Color> = listOf(Color(0xFFFF7EB8), AxoCyan),
) {
    val pct = value.coerceIn(0f, 100f)
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = "$label (${pct.toInt()}%)",
            style = MaterialTheme.typography.labelLarge,
            color = AxoText,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(11.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(Color(0xFF120D26))
                .border(1.5.dp, Color(0xFF4E3F96), RoundedCornerShape(99.dp)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(pct / 100f)
                    .height(11.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(Brush.horizontalGradient(barColors)),
            )
        }
    }
}
