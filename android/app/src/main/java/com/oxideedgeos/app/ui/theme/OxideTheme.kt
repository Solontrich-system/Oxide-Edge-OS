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
        bg = Color(0xFF0C0F13),
        panel = Color(0xFF191D22),
        panelAlt = Color(0xFF242A30),
        accent = Color(0xFFDA7736),
        muted = Color(0xFF9DA3A9),
        selected = Color(0xFF4A2D1D),
        border = Color(0xFF5C3B27)
    )
)
