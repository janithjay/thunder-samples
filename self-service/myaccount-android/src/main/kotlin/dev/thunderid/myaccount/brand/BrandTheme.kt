// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.myaccount.brand

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import dev.thunderid.myaccount.BuildConfig

/** The colors the app was built with, from brand.properties, for what the brand from the server leaves unset. */
private fun builtIn(dark: Boolean): BrandPalette =
    BrandPalette(
        primary = parseCssColor(if (dark) BuildConfig.BRAND_PRIMARY_DARK else BuildConfig.BRAND_PRIMARY),
        background = parseCssColor(if (dark) BuildConfig.BRAND_BACKGROUND_DARK else BuildConfig.BRAND_BACKGROUND),
    )

/** Black or white, whichever reads on [color]. */
private fun contentOn(color: Color): Color = if (color.luminance() > 0.5f) Color(0xFF1F1F1F) else Color.White

/** A tint of [color] on [base], for the containers Material derives from a primary color. */
private fun tint(
    color: Color,
    base: Color,
    amount: Float,
): Color = color.copy(alpha = amount).compositeOver(base)

private fun colorScheme(
    brand: BrandPalette,
    dark: Boolean,
): ColorScheme {
    val fallback = builtIn(dark)
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val primary = brand.primary ?: fallback.primary ?: base.primary
    val background = brand.background ?: fallback.background ?: base.background
    val surface = brand.surface ?: background
    val text = (brand.text ?: contentOn(background)).copy(alpha = 1f).compositeOver(background)
    val textSecondary = brand.textSecondary?.compositeOver(background) ?: text.copy(alpha = 0.7f).compositeOver(background)
    val primaryContainer = tint(primary, surface, if (dark) 0.3f else 0.12f)
    return base.copy(
        primary = primary,
        onPrimary = brand.onPrimary ?: contentOn(primary),
        primaryContainer = primaryContainer,
        onPrimaryContainer = text,
        secondary = primary,
        onSecondary = brand.onPrimary ?: contentOn(primary),
        secondaryContainer = primaryContainer,
        onSecondaryContainer = text,
        background = background,
        onBackground = text,
        surface = surface,
        onSurface = text,
        surfaceVariant = tint(text, surface, 0.06f),
        onSurfaceVariant = textSecondary,
        surfaceContainer = tint(text, surface, 0.04f),
        surfaceContainerHigh = tint(text, surface, 0.06f),
        surfaceContainerLow = tint(text, surface, 0.02f),
        outline = text.copy(alpha = 0.38f).compositeOver(surface),
        outlineVariant = text.copy(alpha = 0.12f).compositeOver(surface),
        error = brand.error ?: base.error,
    )
}

/**
 * The brand as a Material theme: the application's colors for the device's color scheme, and its corner radius.
 * Components from the ThunderID SDK read the same MaterialTheme, so the sign-in form and the account screens match.
 */
@Composable
fun BrandTheme(
    brand: Brand,
    content: @Composable () -> Unit,
) {
    val dark = isSystemInDarkTheme()
    val radius = (brand.cornerRadius ?: 12).coerceIn(0, 28)
    MaterialTheme(
        colorScheme = colorScheme(if (dark) brand.dark else brand.light, dark),
        shapes =
            Shapes(
                extraSmall = RoundedCornerShape((radius / 3).dp),
                small = RoundedCornerShape((radius / 2).dp),
                medium = RoundedCornerShape((radius * 2 / 3).dp),
                large = RoundedCornerShape(radius.dp),
                extraLarge = RoundedCornerShape((radius + 4).dp),
            ),
        content = content,
    )
}
