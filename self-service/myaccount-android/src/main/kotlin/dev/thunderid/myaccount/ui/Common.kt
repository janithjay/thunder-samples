// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.myaccount.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import dev.thunderid.android.logo.LogoResolver
import dev.thunderid.android.logo.ResolvedLogo
import dev.thunderid.myaccount.LocalAccountMeta
import dev.thunderid.myaccount.R

/** Text the server sets for [key] in the application's translations, or else the app's own string. */
@Composable
fun tr(
    key: String,
    @StringRes fallback: Int,
): String = LocalAccountMeta.current.text(key) ?: stringResource(fallback)

// The grouped lists of the ThunderID SDK's account components: the app's own sections use the same shape, color
// and insets (16dp around a group, its label 4dp further in), so the screens read as one app.
private val GROUP_SHAPE = RoundedCornerShape(20.dp)
private val SECTION_INSET = 16.dp

/** The logo the app was built with, on its launcher background: the same mark as the launcher icon. */
@Composable
private fun BuiltInLogo(size: Dp) {
    Box(
        modifier =
            Modifier
                .size(size)
                .clip(MaterialTheme.shapes.medium)
                .background(colorResource(R.color.brand_launcher_background)),
        contentAlignment = Alignment.Center,
    ) {
        Image(painterResource(R.drawable.brand_logo), contentDescription = null, modifier = Modifier.size(size * 0.7f))
    }
}

/**
 * The application's logo from the Console: an image address, an emoji, or a generated avatar. Until it loads, or
 * when it cannot, the logo the app was built with.
 */
@Composable
fun BrandLogo(
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAccountMeta.current.brand
    val label = brand.name
    val spec = brand.logoUrl
    // An image logo is clipped like an app icon, so a logo drawn on a square never shows its corners.
    val clipped = Modifier.size(size).clip(MaterialTheme.shapes.medium)
    Box(modifier.semantics { contentDescription = label }) {
        when (val logo = spec?.let { LogoResolver.resolve(it, brand.name) }) {
            null -> BuiltInLogo(size)
            is ResolvedLogo.Emoji -> Text(logo.glyph, fontSize = (size.value * 0.8f).sp)
            is ResolvedLogo.Icon -> Image(painterResource(logo.resId), contentDescription = null, modifier = clipped)
            is ResolvedLogo.Avatar -> Image(logo.bitmap.asImageBitmap(), contentDescription = null, modifier = clipped)
            is ResolvedLogo.Url ->
                SubcomposeAsyncImage(
                    model = logo.url,
                    contentDescription = null,
                    modifier = clipped,
                    loading = { BuiltInLogo(size) },
                    error = { BuiltInLogo(size) },
                )
        }
    }
}

/** Shown while the app starts or waits for the server: the brand's logo on its background. */
@Composable
fun BrandLoading() {
    val loading = stringResource(R.string.loading)
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .semantics { contentDescription = loading },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BrandLogo(size = 72.dp)
            Spacer(Modifier.height(28.dp))
            CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
        }
    }
}

/** A section's label above its group, as the SDK's components label theirs. */
@Composable
fun SectionHeader(text: String) {
    Text(
        text.uppercase(),
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.4.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = SECTION_INSET + 4.dp, end = SECTION_INSET, top = SECTION_INSET),
    )
}

/** Rows grouped on one surface. Put a [GroupDivider] between rows. */
@Composable
fun ListGroup(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = GROUP_SHAPE,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier.padding(horizontal = SECTION_INSET, vertical = 8.dp).fillMaxWidth(),
    ) {
        Column { content() }
    }
}

/** The line between two rows of a [ListGroup]. */
@Composable
fun GroupDivider() {
    HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.outlineVariant)
}

/** A tappable row: an icon, a title and a line under it, and a chevron, or [trailing] instead. */
@Composable
fun NavRow(
    title: String,
    icon: ImageVector? = null,
    supporting: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = supporting?.let { { Text(it) } },
        leadingContent =
            leading ?: icon?.let {
                { Icon(it, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
            },
        trailingContent =
            trailing ?: onClick?.let {
                { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
            },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier =
            Modifier
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = 4.dp, vertical = 2.dp),
    )
}

@Composable
fun CenteredMessage(
    title: String,
    detail: String,
    action: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BrandLogo(size = 56.dp)
            Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            action()
        }
    }
}
