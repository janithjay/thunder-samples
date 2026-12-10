// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.myaccount

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import dev.thunderid.compose.LocalThunderID
import dev.thunderid.myaccount.brand.Brand
import dev.thunderid.myaccount.brand.BrandStore
import dev.thunderid.myaccount.brand.brandFromMeta
import dev.thunderid.myaccount.layout.AccountTab
import dev.thunderid.myaccount.layout.DEFAULT_TABS
import dev.thunderid.myaccount.layout.tabsFromMeta

/**
 * What the My Account application's settings in the Console decide for the app, from its flow metadata: the brand, the tabs,
 * and the text set on the server. Every start fetches it again, so a change made in the Console shows the next time the
 * app opens, without a new build.
 */
@Stable
class AccountMeta(
    initialBrand: Brand,
) {
    var brand by mutableStateOf(initialBrand)
        private set
    var tabs by mutableStateOf(DEFAULT_TABS)
        private set
    /** Whether the metadata has arrived or failed to, so the account screens no longer wait for it. */
    var settled by mutableStateOf(false)
        internal set
    private var translations: Map<String, String> = emptyMap()

    /** Text the server sets for [key] in the application's `myaccount` translations, as the web My Account reads it. */
    fun text(key: String): String? = translations[key]?.takeIf { it.isNotBlank() }

    @Suppress("UNCHECKED_CAST")
    internal fun apply(meta: Map<String, Any?>) {
        brandFromMeta(meta)?.let { brand = it }
        tabs = tabsFromMeta(meta)
        val i18n = meta["i18n"] as? Map<String, Any?>
        val namespaces = i18n?.get("translations") as? Map<String, Any?>
        translations = (namespaces?.get("myaccount") as? Map<String, Any?>).orEmpty().mapNotNull { (key, value) ->
            (value as? String)?.let { key to it }
        }.toMap()
        settled = true
    }
}

private const val DEFAULT_LANGUAGE = "en-US"

val LocalAccountMeta =staticCompositionLocalOf<AccountMeta> { error("AccountMeta is not provided") }

/**
 * Remembers the app's [AccountMeta], starting from the cached or built-in brand, and fetches the flow metadata once
 * the SDK is ready. A failed fetch keeps what the app already shows.
 */
@Composable
fun rememberAccountMeta(builtInBrand: Brand): AccountMeta {
    val context = LocalContext.current
    val store = remember { BrandStore(context.applicationContext) }
    val meta = remember { AccountMeta(store.read() ?: builtInBrand) }
    val thunderID = LocalThunderID.current
    LaunchedEffect(thunderID.isInitialized) {
        if (!thunderID.isInitialized) return@LaunchedEffect
        val appId = BuildConfig.THUNDERID_MY_ACCOUNT_APPLICATION_ID
        val language = java.util.Locale.getDefault().toLanguageTag()
        // The device's language first; a server without it may refuse it, so then the default language.
        runCatching { thunderID.client.getFlowMeta(appId, language) }
            .recoverCatching { error -> if (language != DEFAULT_LANGUAGE) thunderID.client.getFlowMeta(appId, DEFAULT_LANGUAGE) else throw error }
            .onSuccess { response ->
                meta.apply(response)
                store.save(meta.brand)
            }.onFailure { meta.settled = true }
    }
    return meta
}
