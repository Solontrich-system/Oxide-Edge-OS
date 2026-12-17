package com.oxideedgeos.app

import androidx.compose.ui.graphics.Color

data class OxideTheme(
    val name: String,
    val bg: Color,
    val panel: Color,
    val panelAlt: Color,
    val accent: Color,
    val muted: Color,
    val selected: Color,
    val border: Color
)

val palettes = listOf(
    OxideTheme(
        name = "Rustio",
        bg = Color(0xFF070B0E),
        panel = Color(0xFF10171C),
        panelAlt = Color(0xFF202A31),
        accent = Color(0xFFE36F2E),
        muted = Color(0xFF9AAFC1),
        selected = Color(0xFF2A1B14),
        border = Color(0xFF26343D)
    )
)
