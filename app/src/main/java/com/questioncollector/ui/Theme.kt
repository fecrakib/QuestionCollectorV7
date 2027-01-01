package com.questioncollector.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFF244A86), background = Color(0xFFF7F9FC),
    surface = Color(0xFFF7F9FC), onSurface = Color(0xFF17202E),
)
private val Dark = darkColorScheme(
    primary = Color(0xFFA9C4F5), background = Color(0xFF121822),
    surface = Color(0xFF121822), onSurface = Color(0xFFE6EBF4),
)

@Composable
fun AppTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
