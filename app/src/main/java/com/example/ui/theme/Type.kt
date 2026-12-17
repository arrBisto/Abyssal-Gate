package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val CinzelDecorativeFamily = FontFamily(
    Font(R.font.cinzel_decorative, FontWeight.Normal),
    Font(R.font.cinzel_decorative, FontWeight.Bold),
)

val AlegreyaSansFamily = FontFamily(
    Font(R.font.alegreya_sans, FontWeight.Normal),
    Font(R.font.alegreya_sans, FontWeight.Medium),
    Font(R.font.alegreya_sans, FontWeight.Bold),
)

val UnifrakturLogoFamily = FontFamily(
    Font(R.font.unifrakturmaguntia, FontWeight.Normal),
)

val AbyssalTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = UnifrakturLogoFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 44.sp,
        lineHeight = 48.sp,
        letterSpacing = 1.sp,
        color = Bone,
    ),
    headlineLarge = TextStyle(
        fontFamily = CinzelDecorativeFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = 1.2.sp,
        color = AntiqueGold,
    ),
    headlineMedium = TextStyle(
        fontFamily = CinzelDecorativeFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.8.sp,
        color = Bone,
    ),
    titleLarge = TextStyle(
        fontFamily = CinzelDecorativeFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.6.sp,
        color = Bone,
    ),
    titleMedium = TextStyle(
        fontFamily = CinzelDecorativeFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.4.sp,
        color = AntiqueGold,
    ),
    bodyLarge = TextStyle(
        fontFamily = AlegreyaSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        color = Bone,
    ),
    bodyMedium = TextStyle(
        fontFamily = AlegreyaSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = BoneMuted,
    ),
    labelLarge = TextStyle(
        fontFamily = CinzelDecorativeFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.6.sp,
        color = Bone,
    ),
    labelMedium = TextStyle(
        fontFamily = CinzelDecorativeFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp,
        color = BoneMuted,
    ),
)

// Dedicated numeric style using Cinzel Decorative per Section 3
val NumericTextStyle = TextStyle(
    fontFamily = CinzelDecorativeFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 14.sp,
    letterSpacing = 0.5.sp,
    color = Bone,
)
