package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Deep playful ocean palette from Axolotl World
val OceanBgDeep = Color(0xFF090A17)
val OceanBgTop = Color(0xFF1F2559)
val PanelDark = Color(0xFF241C4A)
val PanelHeaderTop = Color(0xFF3C2E78)
val PanelHeaderBottom = Color(0xFF261D4F)
val PanelCardBg = Color(0xFF1B1538)
val PanelBorder = Color(0xFF8B78FF)
val PanelBorderSoft = Color(0xFF5C48B5)
val ToolbarBg = Color(0xFF1C153A)

val AxoPink = Color(0xFFFF6FAE)
val AxoPinkLight = Color(0xFFFF8DC4)
val AxoPinkDeep = Color(0xFFE11D74)
val AxoCyan = Color(0xFF67E8F9)
val AxoBlue = Color(0xFF3B82F6)
val AxoBlueLight = Color(0xFF86D7FF)
val AxoPurple = Color(0xFFBBA3FF)
val AxoPurpleDeep = Color(0xFF8B6FE6)
val AxoGold = Color(0xFFFFD166)
val AxoGoldBright = Color(0xFFFDE047)
val AxoGreen = Color(0xFF34D399)
val AxoGreenDeep = Color(0xFF059669)
val AxoRed = Color(0xFFEF4444)
val AxoRoseDark = Color(0xFFBE123C)
val AxoText = Color(0xFFFFF9FD)
val AxoTextMuted = Color(0xFFCBD5E1)

// Bamboo Axopedia palette
val BambooBg = Color(0xFFDFA26C)
val BambooHeader = Color(0xFFB8743E)
val BambooBorder = Color(0xFF78441E)
val BambooCard = Color(0xFFCB8951)
val BambooCardLocked = Color(0xFFA86B3A)
val BambooText = Color(0xFF3F210D)

// Wood sign palette
val WoodTop = Color(0xFFC78350)
val WoodBottom = Color(0xFF9B5E34)
val WoodBorder = Color(0xFF593116)
val WoodText = Color(0xFFFFF5E1)

// Chat palette
val ChatBg = Color(0xFF0B141A)
val ChatHeader = Color(0xFF202C33)
val ChatMeBubble = Color(0xFF005C4B)
val ChatThemBubble = Color(0xFF202C33)
val ChatSendGreen = Color(0xFF00A884)
val ChatStickerDrawer = Color(0xFF111B21)

fun parseHexColor(hex: String, fallback: Color = AxoPink): Color {
    return try {
        val clean = hex.trim().removePrefix("#")
        when (clean.length) {
            3 -> {
                val r = clean[0].toString().repeat(2)
                val g = clean[1].toString().repeat(2)
                val b = clean[2].toString().repeat(2)
                Color(android.graphics.Color.parseColor("#$r$g$b"))
            }
            6, 8 -> Color(android.graphics.Color.parseColor("#$clean"))
            else -> fallback
        }
    } catch (_: IllegalArgumentException) {
        fallback
    }
}
