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
    OxideTheme("Rustio", Color(0xFF0C0F13), Color(0xFF191D22), Color(0xFF242A30), Color(0xFFDA7736), Color(0xFF9DA3A9), Color(0xFF4A2D1D), Color(0xFF5C3B27)),
    OxideTheme("Midnight", Color(0xFF0A101C), Color(0xFF141E30), Color(0xFF1D2B40), Color(0xFF4FA6FF), Color(0xFF91A4BE), Color(0xFF1E3E5B), Color(0xFF304156)),
    OxideTheme("Forest", Color(0xFF0C1412), Color(0xFF17241F), Color(0xFF20372D), Color(0xFF5BBE89), Color(0xFF96AEA0), Color(0xFF1F4433), Color(0xFF345B45)),
    OxideTheme("Violet", Color(0xFF120F19), Color(0xFF201A2B), Color(0xFF2D253B), Color(0xFFAE87EB), Color(0xFFA99EBB), Color(0xFF412E57), Color(0xFF53406B))
)

