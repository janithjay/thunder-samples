// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.myaccount.ui

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.thunderid.compose.LocalThunderID
import dev.thunderid.compose.components.presentation.auth.SignIn
import dev.thunderid.myaccount.BuildConfig
import dev.thunderid.myaccount.LocalAccountMeta
import dev.thunderid.myaccount.R

/**
 * Picks the screen. A signed-in user waits for the application's settings, so a tab hidden in the Console never
 * shows for a moment first.
 */
@Composable
fun AppRoot() {
    val thunderID = LocalThunderID.current
    val meta = LocalAccountMeta.current
    when {
        thunderID.error != null && !thunderID.isInitialized -> StartError(thunderID.error.orEmpty())
        !thunderID.isInitialized || thunderID.isLoading -> BrandLoading()
        thunderID.isSignedIn -> if (meta.settled) AccountScreen() else BrandLoading()
        else -> SignInScreen()
    }
}

@Composable
private fun StartError(message: String) {
    val activity = LocalContext.current as? Activity
    CenteredMessage(
        title = stringResource(R.string.error_title),
        detail = if (BuildConfig.DEBUG) "$message\n\n${stringResource(R.string.error_config)}" else message,
    ) {
        Button(onClick = { activity?.recreate() }) { Text(stringResource(R.string.error_retry)) }
    }
}

/** The brand's logo over the application's sign-in flow, which the SDK renders from the server. */
@Composable
private fun SignInScreen() {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .systemBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        // The flow's own heading names the sign-in, so the screen above it carries the logo alone.
        Spacer(Modifier.height(56.dp))
        BrandLogo(size = 72.dp)
        Spacer(Modifier.height(8.dp))
        SignIn(applicationId = BuildConfig.THUNDERID_APPLICATION_ID, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(32.dp))
    }
}
