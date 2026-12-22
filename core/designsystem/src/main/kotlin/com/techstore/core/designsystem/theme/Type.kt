package com.techstore.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.techstore.core.designsystem.R

/** La única letra (docs/04). Su licencia va en `assets/licencias`. */
internal val Barlow =
    FontFamily(
        Font(R.font.barlow_regular, FontWeight.Normal),
        Font(R.font.barlow_medium, FontWeight.Medium),
        Font(R.font.barlow_semibold, FontWeight.SemiBold),
    )

private val TitleLine = 1.2.em
private val TextLine = 1.4.em

private val Title =
    TextStyle(
        fontFamily = Barlow,
        fontWeight = FontWeight.SemiBold,
        lineHeight = TitleLine,
        // Reparte parejo un título de dos líneas
        lineBreak = LineBreak.Heading,
    )
private val Body = TextStyle(fontFamily = Barlow, fontWeight = FontWeight.Normal, lineHeight = TextLine)

/** Tamaños de las pantallas del celular en `prototipos-v2/app`. */
internal val TechstoreTypography =
    Typography(
        displayLarge = Title.copy(fontSize = 38.sp),
        displayMedium = Title.copy(fontSize = 38.sp),
        displaySmall = Title.copy(fontSize = 38.sp),
        headlineLarge = Title.copy(fontSize = 34.sp),
        headlineMedium = Title.copy(fontSize = 30.sp),
        headlineSmall = Title.copy(fontSize = 26.sp),
        titleLarge = Title.copy(fontSize = 26.sp),
        titleMedium = Title.copy(fontSize = 20.sp),
        titleSmall = Title.copy(fontSize = 18.sp),
        bodyLarge = Body.copy(fontSize = 20.sp),
        bodyMedium = Body.copy(fontSize = 18.sp),
        bodySmall = Body.copy(fontSize = 16.sp),
        labelLarge = Title.copy(fontSize = 20.sp),
        labelMedium = Title.copy(fontSize = 17.sp),
        labelSmall = Title.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
    )
