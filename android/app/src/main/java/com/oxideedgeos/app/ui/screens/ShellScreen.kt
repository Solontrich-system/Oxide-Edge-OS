package com.oxideedgeos.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import java.io.File

@Composable
fun ShellScreen(theme: OxideTheme) {
    PlaceholderScreen(theme, "OXIDE SHELL", "Internal command workspace", "The Android command interface is not connected yet.", listOf("CogFS command bridge", "Command history", "Directory navigation"))
}
