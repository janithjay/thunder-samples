// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.myaccount.brand

import android.content.Context
import androidx.compose.ui.graphics.Color
import org.json.JSONObject

/** The colors of one color scheme, as the application's design theme sets them. Unset ones are null. */
data class BrandPalette(
    val primary: Color? = null,
    val onPrimary: Color? = null,
    val background: Color? = null,
    val surface: Color? = null,
    val text: Color? = null,
    val textSecondary: Color? = null,
    val error: Color? = null,
)

/**
 * How the app looks: the application's name, logo and design theme from the Console, read from the flow metadata.
 * Until the metadata arrives, the brand cached from the last start, or the one the app was built with.
 */
data class Brand(
    val name: String,
    val logoUrl: String? = null,
    val light: BrandPalette = BrandPalette(),
    val dark: BrandPalette = BrandPalette(),
    /** The corner radius of the theme's shape, in dp. */
    val cornerRadius: Int? = null,
    val defaultDark: Boolean? = null,
)

/** Reads a CSS color as the design theme writes it: #rgb, #rrggbb, #rrggbbaa, rgb() or rgba(). */
fun parseCssColor(value: Any?): Color? {
    val text = (value as? String)?.trim() ?: return null
    if (text.startsWith("#")) {
        val hex = text.substring(1)
        val full =
            when (hex.length) {
                3 -> hex.map { "$it$it" }.joinToString("") + "ff"
                6 -> hex + "ff"
                8 -> hex
                else -> return null
            }
        val rgba = full.toLongOrNull(16) ?: return null
        return Color(
            red = ((rgba shr 24) and 0xff).toInt(),
            green = ((rgba shr 16) and 0xff).toInt(),
            blue = ((rgba shr 8) and 0xff).toInt(),
            alpha = (rgba and 0xff).toInt(),
        )
    }
    val match = Regex("""^rgba?\(\s*([\d.]+)[\s,]+([\d.]+)[\s,]+([\d.]+)(?:[\s,/]+([\d.]+%?))?\s*\)$""").find(text)
        ?: return null
    val (r, g, b) = match.destructured
    val alphaText = match.groupValues[4]
    val alpha =
        when {
            alphaText.isEmpty() -> 1f
            alphaText.endsWith("%") -> alphaText.dropLast(1).toFloat() / 100f
            else -> alphaText.toFloat()
        }
    return Color(r.toFloat() / 255f, g.toFloat() / 255f, b.toFloat() / 255f, alpha.coerceIn(0f, 1f))
}

/** Reads a design theme's palette, `design.theme.colorSchemes.<scheme>.palette` in the flow metadata. */
@Suppress("UNCHECKED_CAST")
private fun paletteFrom(scheme: Map<String, Any?>?): BrandPalette {
    val palette = scheme?.get("palette") as? Map<String, Any?> ?: return BrandPalette()
    fun group(name: String) = palette[name] as? Map<String, Any?>
    return BrandPalette(
        primary = parseCssColor(group("primary")?.get("main")),
        onPrimary = parseCssColor(group("primary")?.get("contrastText")),
        background = parseCssColor(group("background")?.get("default")),
        surface = parseCssColor(group("background")?.get("paper")),
        text = parseCssColor(group("text")?.get("primary")),
        textSecondary = parseCssColor(group("text")?.get("secondary")),
        error = parseCssColor(group("error")?.get("main")),
    )
}

/** The brand in the flow metadata, or null when it names no application. */
@Suppress("UNCHECKED_CAST")
fun brandFromMeta(meta: Map<String, Any?>): Brand? {
    val application = meta["application"] as? Map<String, Any?> ?: return null
    val name = (application["name"] as? String)?.takeIf { it.isNotBlank() } ?: return null
    val theme = (meta["design"] as? Map<String, Any?>)?.get("theme") as? Map<String, Any?>
    val schemes = theme?.get("colorSchemes") as? Map<String, Any?>
    val radius = ((theme?.get("shape") as? Map<String, Any?>)?.get("borderRadius") as? Number)?.toInt()
    return Brand(
        name = name,
        logoUrl = (application["logoUrl"] as? String)?.takeIf { it.isNotBlank() },
        light = paletteFrom(schemes?.get("light") as? Map<String, Any?>),
        dark = paletteFrom(schemes?.get("dark") as? Map<String, Any?>),
        cornerRadius = radius,
        defaultDark = (theme?.get("defaultColorScheme") as? String)?.let { it == "dark" },
    )
}

/**
 * Keeps the last brand the server sent, so the next start shows it from the first frame instead of the built-in
 * one. Only what the app draws is kept: no user data.
 */
class BrandStore(
    context: Context,
) {
    private val prefs = context.getSharedPreferences("brand", Context.MODE_PRIVATE)

    fun read(): Brand? =
        runCatching {
            val json = JSONObject(prefs.getString(KEY, null) ?: return null)
            Brand(
                name = json.getString("name"),
                logoUrl = json.optString("logoUrl").takeIf { it.isNotEmpty() },
                light = json.optJSONObject("light").toPalette(),
                dark = json.optJSONObject("dark").toPalette(),
                cornerRadius = if (json.has("cornerRadius")) json.getInt("cornerRadius") else null,
                defaultDark = if (json.has("defaultDark")) json.getBoolean("defaultDark") else null,
            )
        }.getOrNull()

    fun save(brand: Brand) {
        val json =
            JSONObject()
                .put("name", brand.name)
                .put("logoUrl", brand.logoUrl)
                .put("light", brand.light.toJson())
                .put("dark", brand.dark.toJson())
        brand.cornerRadius?.let { json.put("cornerRadius", it) }
        brand.defaultDark?.let { json.put("defaultDark", it) }
        prefs.edit().putString(KEY, json.toString()).apply()
    }

    private fun BrandPalette.toJson(): JSONObject {
        val json = JSONObject()
        fun put(
            key: String,
            color: Color?,
        ) {
            if (color != null) json.put(key, color.value.toString())
        }
        put("primary", primary)
        put("onPrimary", onPrimary)
        put("background", background)
        put("surface", surface)
        put("text", text)
        put("textSecondary", textSecondary)
        put("error", error)
        return json
    }

    private fun JSONObject?.toPalette(): BrandPalette {
        if (this == null) return BrandPalette()
        fun color(key: String): Color? = optString(key).takeIf { it.isNotEmpty() }?.toULongOrNull()?.let { Color(it) }
        return BrandPalette(
            primary = color("primary"),
            onPrimary = color("onPrimary"),
            background = color("background"),
            surface = color("surface"),
            text = color("text"),
            textSecondary = color("textSecondary"),
            error = color("error"),
        )
    }

    private companion object {
        const val KEY = "brand.v1"
    }
}
