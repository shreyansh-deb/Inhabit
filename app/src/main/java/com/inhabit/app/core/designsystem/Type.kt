package com.inhabit.app.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font as GoogleTextFont
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.inhabit.app.R
import com.inhabit.app.data.preferences.AppFont

private val inhabitGoogleFontProvider: GoogleFont.Provider by lazy {
    GoogleFont.Provider(
        providerAuthority = "com.google.android.gms.fonts",
        providerPackage = "com.google.android.gms",
        certificates = R.array.com_google_android_gms_fonts_certs,
    )
}

private val plusJakartaGoogleFont = GoogleFont("Plus Jakarta Sans")
private val outfitGoogleFont = GoogleFont("Outfit")
private val spaceGroteskGoogleFont = GoogleFont("Space Grotesk")

private val plusJakartaFontFamily: FontFamily by lazy {
    FontFamily(
        GoogleTextFont(plusJakartaGoogleFont, inhabitGoogleFontProvider, FontWeight.Normal),
        GoogleTextFont(plusJakartaGoogleFont, inhabitGoogleFontProvider, FontWeight.Medium),
        GoogleTextFont(plusJakartaGoogleFont, inhabitGoogleFontProvider, FontWeight.SemiBold),
        GoogleTextFont(plusJakartaGoogleFont, inhabitGoogleFontProvider, FontWeight.Bold),
        Font(R.font.plus_jakarta_regular, FontWeight.Normal),
        Font(R.font.plus_jakarta_medium, FontWeight.Medium),
        Font(R.font.plus_jakarta_semibold, FontWeight.SemiBold),
        Font(R.font.plus_jakarta_bold, FontWeight.Bold),
    )
}

private val outfitFontFamily: FontFamily by lazy {
    FontFamily(
        GoogleTextFont(outfitGoogleFont, inhabitGoogleFontProvider, FontWeight.Normal),
        GoogleTextFont(outfitGoogleFont, inhabitGoogleFontProvider, FontWeight.Medium),
        GoogleTextFont(outfitGoogleFont, inhabitGoogleFontProvider, FontWeight.SemiBold),
        GoogleTextFont(outfitGoogleFont, inhabitGoogleFontProvider, FontWeight.Bold),
        Font(R.font.outfit_regular, FontWeight.Normal),
        Font(R.font.outfit_medium, FontWeight.Medium),
        Font(R.font.outfit_semibold, FontWeight.SemiBold),
        Font(R.font.outfit_bold, FontWeight.Bold),
    )
}

private val spaceGroteskFontFamily: FontFamily by lazy {
    FontFamily(
        GoogleTextFont(spaceGroteskGoogleFont, inhabitGoogleFontProvider, FontWeight.Normal),
        GoogleTextFont(spaceGroteskGoogleFont, inhabitGoogleFontProvider, FontWeight.Medium),
        GoogleTextFont(spaceGroteskGoogleFont, inhabitGoogleFontProvider, FontWeight.SemiBold),
        GoogleTextFont(spaceGroteskGoogleFont, inhabitGoogleFontProvider, FontWeight.Bold),
        Font(R.font.space_grotesk_regular, FontWeight.Normal),
        Font(R.font.space_grotesk_medium, FontWeight.Medium),
        Font(R.font.space_grotesk_semibold, FontWeight.SemiBold),
        Font(R.font.space_grotesk_bold, FontWeight.Bold),
    )
}

fun fontFamilyFor(appFont: AppFont): FontFamily = when (appFont) {
    AppFont.PLUS_JAKARTA -> plusJakartaFontFamily
    AppFont.OUTFIT -> outfitFontFamily
    AppFont.SPACE_GROTESK -> spaceGroteskFontFamily
    AppFont.SYSTEM -> FontFamily.SansSerif
}

private fun TextUnit.scaled(factor: Float): TextUnit = (this.value * factor).sp

fun inhabitTypography(
    appFont: AppFont = AppFont.PLUS_JAKARTA,
    fontScale: Float = 1.0f,
): Typography {
    val family = fontFamilyFor(appFont)
    val s = fontScale.coerceIn(0.85f, 1.20f)
    return Typography(
        displayLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 40.sp.scaled(s),
            lineHeight = 46.sp.scaled(s),
            letterSpacing = (-0.5).sp,
        ),
        displaySmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 31.sp.scaled(s),
            lineHeight = 37.sp.scaled(s),
            letterSpacing = (-0.45).sp,
        ),
        headlineLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = 27.sp.scaled(s),
            lineHeight = 33.sp.scaled(s),
            letterSpacing = (-0.4).sp,
        ),
        headlineMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp.scaled(s),
            lineHeight = 28.sp.scaled(s),
            letterSpacing = (-0.3).sp,
        ),
        headlineSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 19.sp.scaled(s),
            lineHeight = 25.sp.scaled(s),
            letterSpacing = (-0.2).sp,
        ),
        titleLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp.scaled(s),
            lineHeight = 24.sp.scaled(s),
            letterSpacing = (-0.2).sp,
        ),
        titleMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.5.sp.scaled(s),
            lineHeight = 21.sp.scaled(s),
            letterSpacing = (-0.1).sp,
        ),
        titleSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = 13.5.sp.scaled(s),
            lineHeight = 18.sp.scaled(s),
            letterSpacing = 0.sp,
        ),
        bodyLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp.scaled(s),
            lineHeight = 22.sp.scaled(s),
            letterSpacing = 0.sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 13.5.sp.scaled(s),
            lineHeight = 19.sp.scaled(s),
            letterSpacing = 0.sp,
        ),
        bodySmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp.scaled(s),
            lineHeight = 17.sp.scaled(s),
            letterSpacing = 0.05.sp,
        ),
        labelLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp.scaled(s),
            lineHeight = 18.sp.scaled(s),
            letterSpacing = 0.sp,
        ),
        labelMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = 12.5.sp.scaled(s),
            lineHeight = 16.sp.scaled(s),
            letterSpacing = 0.sp,
        ),
        labelSmall = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp.scaled(s),
            lineHeight = 14.sp.scaled(s),
            letterSpacing = 0.sp,
        ),
    )
}

/**
 * Tabular numeral text style inheriting the active curated UI font family with `tnum`
 * so animated counts, percentages, and timers never jitter horizontally.
 */
fun inhabitTabularMetricStyle(
    fontFamily: FontFamily,
    sizeSp: Float = 14f,
    fontScale: Float = 1.0f,
    weight: FontWeight = FontWeight.SemiBold,
    letterSpacingSp: Float = -0.2f,
): TextStyle = TextStyle(
    fontFamily = fontFamily,
    fontWeight = weight,
    fontSize = (sizeSp * fontScale.coerceIn(0.85f, 1.20f)).sp,
    letterSpacing = letterSpacingSp.sp,
    fontFeatureSettings = "tnum",
)
