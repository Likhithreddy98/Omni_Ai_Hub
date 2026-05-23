package com.omni.llmdashboard.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Uses system-ui (matches the Geist-like sans-serif in NexusAI)
val SystemSans = FontFamily.Default

val OmniTypography = Typography(
    // App wordmark — "OmniLLM"
    displayLarge = TextStyle(
        fontFamily = SystemSans,
        fontWeight = FontWeight.W400,
        fontSize = 30.sp,
        letterSpacing = (-0.03).sp,
        lineHeight = 30.sp
    ),
    displayMedium = TextStyle(
        fontFamily = SystemSans,
        fontWeight = FontWeight.W600,
        fontSize = 26.sp,
        letterSpacing = (-0.02).sp
    ),
    // Section headings
    headlineLarge = TextStyle(
        fontFamily = SystemSans,
        fontWeight = FontWeight.W600,
        fontSize = 20.sp,
        letterSpacing = (-0.02).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = SystemSans,
        fontWeight = FontWeight.W600,
        fontSize = 17.sp,
        letterSpacing = (-0.01).sp
    ),
    // Card / list item titles
    titleLarge = TextStyle(
        fontFamily = SystemSans,
        fontWeight = FontWeight.W600,
        fontSize = 15.sp,
        letterSpacing = (-0.01).sp
    ),
    titleMedium = TextStyle(
        fontFamily = SystemSans,
        fontWeight = FontWeight.W600,
        fontSize = 13.sp,
        letterSpacing = (-0.01).sp
    ),
    titleSmall = TextStyle(
        fontFamily = SystemSans,
        fontWeight = FontWeight.W500,
        fontSize = 12.sp
    ),
    // Body text
    bodyLarge = TextStyle(
        fontFamily = SystemSans,
        fontWeight = FontWeight.W400,
        fontSize = 14.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = SystemSans,
        fontWeight = FontWeight.W400,
        fontSize = 13.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = SystemSans,
        fontWeight = FontWeight.W400,
        fontSize = 11.5.sp,
        lineHeight = 16.sp
    ),
    // Labels / chips / caps
    labelLarge = TextStyle(
        fontFamily = SystemSans,
        fontWeight = FontWeight.W600,
        fontSize = 11.sp,
        letterSpacing = 0.06.sp
    ),
    labelMedium = TextStyle(
        fontFamily = SystemSans,
        fontWeight = FontWeight.W600,
        fontSize = 10.sp,
        letterSpacing = 0.10.sp
    ),
    labelSmall = TextStyle(
        fontFamily = SystemSans,
        fontWeight = FontWeight.W600,
        fontSize = 9.5.sp,
        letterSpacing = 0.14.sp
    ),
)
