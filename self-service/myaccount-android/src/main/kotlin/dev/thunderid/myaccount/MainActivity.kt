// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.myaccount

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import coil.Coil
import coil.ImageLoader
import coil.decode.SvgDecoder
import dev.thunderid.android.EncryptedStorageAdapter
import dev.thunderid.android.ThunderIDConfig
import dev.thunderid.android.auth.FederatedAuthSession
import dev.thunderid.compose.ThunderIDProvider
import dev.thunderid.myaccount.brand.Brand
import dev.thunderid.myaccount.brand.BrandTheme
import dev.thunderid.myaccount.ui.AppRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Application logos may be SVG, as the Console's logo picker allows.
        Coil.setImageLoader(ImageLoader.Builder(this).components { add(SvgDecoder.Factory()) }.build())

        val config =
            ThunderIDConfig(
                baseUrl = BuildConfig.THUNDERID_BASE_URL,
                applicationId = BuildConfig.THUNDERID_APPLICATION_ID.takeIf { it.isNotBlank() },
                // The sign-in result is exchanged for tokens as this OAuth client, which needs the token exchange grant.
                clientId = BuildConfig.THUNDERID_CLIENT_ID.takeIf { it.isNotBlank() },
                scopes = listOf("openid", "profile", "email"),
                storage = EncryptedStorageAdapter(this),
            )
        val builtInBrand = Brand(name = getString(R.string.app_name))

        setContent {
            ThunderIDProvider(config = config) {
                val meta = rememberAccountMeta(builtInBrand)
                CompositionLocalProvider(LocalAccountMeta provides meta) {
                    BrandTheme(brand = meta.brand) {
                        // Sets the text color for the brand's background, so text follows light and dark mode.
                        Surface(color = MaterialTheme.colorScheme.background) {
                            AppRoot()
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.data?.let(FederatedAuthSession::onRedirect)
    }

    override fun onResume() {
        super.onResume()
        // A federated sign-in's return arrives in onNewIntent before this, so one still pending means the user
        // closed the browser.
        FederatedAuthSession.cancelIfPending()
    }
}
