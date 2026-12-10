// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.myaccount.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import dev.thunderid.compose.LocalThunderID
import dev.thunderid.compose.components.presentation.user.ActiveSessions
import dev.thunderid.compose.components.presentation.user.ChangeCredential
import dev.thunderid.compose.components.presentation.user.Passkeys
import dev.thunderid.compose.components.presentation.user.UserAvatar
import dev.thunderid.compose.components.presentation.user.UserProfile
import dev.thunderid.myaccount.LocalAccountMeta
import dev.thunderid.myaccount.R
import dev.thunderid.myaccount.layout.AccountSection
import dev.thunderid.myaccount.layout.AccountTab
import dev.thunderid.myaccount.layout.BlockType
import dev.thunderid.myaccount.layout.SectionType

/**
 * One section of a tab, as its type in the Console's layout says. The SDK's account components draw their own
 * labeled groups; the app's own sections draw the same kind, with [SectionHeader] and [ListGroup].
 */
@Composable
fun Section(
    section: AccountSection,
    tabs: List<AccountTab>,
    onOpenTab: (String) -> Unit,
    notify: (String) -> Unit,
) {
    // A home row opens its tab only when the layout shows that tab.
    val link: (String) -> (() -> Unit)? = { id -> if (tabs.any { it.id == id }) ({ onOpenTab(id) }) else null }
    when (section.type) {
        SectionType.HOME_PERSONAL_INFO -> PersonalSummary(link("personal"))
        SectionType.HOME_SECURITY_CHECKUP -> SecuritySummary(link("security"))
        SectionType.HOME_DEVICES -> ActiveSessions(limit = 3)
        SectionType.HOME_APPS -> Unit
        SectionType.PROFILE -> {
            val saved = stringResource(R.string.profile_saved)
            UserProfile(onSaved = { notify(saved) })
        }
        SectionType.CREDENTIAL -> Credential(section.attribute ?: "password", notify)
        SectionType.PASSKEYS -> Passkeys(title = tr("security.passkeys.title", R.string.passkeys_title))
        SectionType.SESSIONS -> ActiveSessions()
        SectionType.WIDGET -> Widget(section)
    }
}

@Composable
private fun PersonalSummary(onOpen: (() -> Unit)?) {
    val user = LocalThunderID.current.user
    Column {
        SectionHeader(tr("home.personal.title", R.string.home_personal_title))
        ListGroup {
            NavRow(
                title = user?.shownName().orEmpty(),
                supporting = user?.email ?: stringResource(R.string.home_personal_detail),
                leading = { UserAvatar(size = 40.dp) },
                onClick = onOpen,
            )
        }
    }
}

@Composable
private fun SecuritySummary(onOpen: (() -> Unit)?) {
    Column {
        SectionHeader(tr("home.checkup.title", R.string.home_security_title))
        ListGroup {
            NavRow(
                title = stringResource(R.string.password_title),
                supporting = stringResource(R.string.home_password_detail),
                icon = Icons.Outlined.Lock,
                onClick = onOpen,
            )
            GroupDivider()
            NavRow(
                title = stringResource(R.string.passkeys_title),
                supporting = stringResource(R.string.home_passkeys_detail),
                icon = Icons.Outlined.Fingerprint,
                onClick = onOpen,
            )
        }
    }
}

@Composable
private fun Credential(
    attribute: String,
    notify: (String) -> Unit,
) {
    val name = if (attribute == "password") stringResource(R.string.password_title) else attribute
    val changed = stringResource(R.string.credential_changed, name.lowercase())
    Column {
        SectionHeader(if (attribute == "password") name else stringResource(R.string.credential_title, attribute))
        ChangeCredential(attribute = attribute, onSuccess = { notify(changed) })
    }
}

/** A widget built in the Console from headings, text, images and buttons. */
@Composable
private fun Widget(section: AccountSection) {
    val meta = LocalAccountMeta.current
    val uriHandler = LocalUriHandler.current
    ListGroup {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    section.blocks.filter { it.renderable }.forEach { block ->
                        val text = meta.text("sections.${section.id}.${block.id}").orEmpty()
                        when (block.type) {
                            BlockType.HEADING -> Text(text, style = MaterialTheme.typography.titleMedium)
                            BlockType.TEXT ->
                                Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            BlockType.IMAGE ->
                                SubcomposeAsyncImage(
                                    model = block.url,
                                    contentDescription = text.ifEmpty { null },
                                    contentScale = ContentScale.FillWidth,
                                    modifier = Modifier.fillMaxWidth(),
                                    error = {
                                        Text(
                                            stringResource(R.string.widget_image_unavailable),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    },
                                )
                            BlockType.BUTTON ->
                                FilledTonalButton(onClick = { block.url?.let(uriHandler::openUri) }) {
                                    Text(text.ifEmpty { stringResource(R.string.widget_open) })
                                }
                        }
                    }
                }
    }
}
