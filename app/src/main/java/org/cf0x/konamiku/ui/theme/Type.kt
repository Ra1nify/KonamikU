package org.cf0x.konamiku.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Monospace tabular style for hex IDm, Konami ID, and Access Code values. */
val MonospaceNumericStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontFeatureSettings = "tnum"
)

/** Builds M3 typography scale differentiating Standard (Normal/Medium) and Expressive (Bold/SemiBold). */
fun getTypography(isExpressive: Boolean): Typography {
    val displayWeight = if (isExpressive) FontWeight.Bold else FontWeight.Normal
    val headlineMajorWeight = if (isExpressive) FontWeight.Bold else FontWeight.Normal
    val headlineMinorWeight = if (isExpressive) FontWeight.SemiBold else FontWeight.Normal
    val titleLargeWeight = if (isExpressive) FontWeight.SemiBold else FontWeight.Normal
    val titleWeight = if (isExpressive) FontWeight.SemiBold else FontWeight.Medium
    val labelMajorWeight = if (isExpressive) FontWeight.SemiBold else FontWeight.Medium

    return Typography(
        displayLarge = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = displayWeight,
            fontSize = 57.sp,
            lineHeight = 64.sp,
            letterSpacing = if (isExpressive) (-0.5).sp else (-0.25).sp
        ),
        displayMedium = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = displayWeight,
            fontSize = 45.sp,
            lineHeight = 52.sp,
            letterSpacing = if (isExpressive) (-0.25).sp else 0.sp
        ),
        displaySmall = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = displayWeight,
            fontSize = 36.sp,
            lineHeight = 44.sp,
            letterSpacing = if (isExpressive) (-0.2).sp else 0.sp
        ),
        headlineLarge = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = headlineMajorWeight,
            fontSize = 32.sp,
            lineHeight = 40.sp,
            letterSpacing = if (isExpressive) (-0.2).sp else 0.sp
        ),
        headlineMedium = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = headlineMajorWeight,
            fontSize = 28.sp,
            lineHeight = 36.sp,
            letterSpacing = if (isExpressive) (-0.2).sp else 0.sp
        ),
        headlineSmall = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = headlineMinorWeight,
            fontSize = 24.sp,
            lineHeight = 32.sp,
            letterSpacing = if (isExpressive) (-0.15).sp else 0.sp
        ),
        titleLarge = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = titleLargeWeight,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            letterSpacing = if (isExpressive) (-0.1).sp else 0.sp
        ),
        titleMedium = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = titleWeight,
            fontSize = 16.sp,
            lineHeight = 24.sp,
            letterSpacing = if (isExpressive) 0.1.sp else 0.15.sp
        ),
        titleSmall = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = titleWeight,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.1.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            lineHeight = 24.sp,
            letterSpacing = if (isExpressive) 0.25.sp else 0.5.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.25.sp
        ),
        bodySmall = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.4.sp
        ),
        labelLarge = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = labelMajorWeight,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.1.sp
        ),
        labelMedium = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = labelMajorWeight,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = if (isExpressive) 0.4.sp else 0.5.sp
        ),
        labelSmall = TextStyle(
            fontFamily = FontFamily.Default,
            fontWeight = labelMajorWeight,
            fontSize = 11.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.5.sp
        )
    )
}
