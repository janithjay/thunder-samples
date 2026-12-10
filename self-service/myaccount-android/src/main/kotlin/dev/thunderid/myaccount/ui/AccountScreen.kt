// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.myaccount.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.TopAppBarState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import dev.thunderid.android.User
import dev.thunderid.compose.LocalThunderID
import dev.thunderid.compose.components.presentation.user.UserAvatar
import dev.thunderid.myaccount.LocalAccountMeta
import dev.thunderid.myaccount.R
import dev.thunderid.myaccount.layout.AccountTab
import kotlinx.coroutines.launch

// The bottom bar holds this many tabs; with more, they move to a scrolling row under the top bar.
private const val MAX_BOTTOM_TABS = 5
private const val TAB_FADE_MS = 180

private val BUILT_IN_LABELS = mapOf("home" to R.string.tab_home, "personal" to R.string.tab_personal, "security" to R.string.tab_security, "devices" to R.string.tab_devices)
private val TITLES = mapOf("personal" to R.string.title_personal, "security" to R.string.title_security, "devices" to R.string.title_devices)
private val SUBTITLES = mapOf("personal" to R.string.subtitle_personal, "security" to R.string.subtitle_security, "devices" to R.string.subtitle_devices)

/** A tab's icon: outlined, and filled while the tab is selected, as Android's navigation bars draw them. */
private fun tabIcon(
    tab: AccountTab,
    selected: Boolean,
): ImageVector =
    when (if (tab.custom) tab.icon else tab.id) {
        "home" -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
        "personal" -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
        "security" -> if (selected) Icons.Filled.Lock else Icons.Outlined.Lock
        "devices" -> if (selected) Icons.Filled.Devices else Icons.Outlined.Devices
        "help" -> Icons.AutoMirrored.Outlined.HelpOutline
        "link" -> Icons.Outlined.Link
        "star" -> Icons.Outlined.StarOutline
        "settings" -> Icons.Outlined.Settings
        "bell" -> Icons.Outlined.Notifications
        else -> Icons.Outlined.Info
    }

@Composable
fun tabLabel(tab: AccountTab): String {
    val meta = LocalAccountMeta.current
    return meta.text("tabs.${tab.id}") ?: BUILT_IN_LABELS[tab.id]?.let { stringResource(it) } ?: tab.id
}

@Composable
private fun TabIcon(
    tab: AccountTab,
    selected: Boolean,
) {
    if (tab.iconUrl != null) {
        AsyncImage(model = tab.iconUrl, contentDescription = null, modifier = Modifier.size(24.dp))
    } else {
        Icon(tabIcon(tab, selected), contentDescription = null)
    }
}

/** The user's name as the account shows it. */
fun User.shownName(): String? {
    val given = this["given_name"] as? String ?: givenName
    val family = this["family_name"] as? String ?: familyName
    val full = listOfNotNull(given, family).joinToString(" ").takeIf { it.isNotBlank() }
    return displayName ?: (this["name"] as? String) ?: full ?: username ?: email
}

/**
 * The signed-in account: the tabs the Console configures, in a bottom navigation bar, each under its own top app
 * bar. Back returns to the first tab before it leaves the app, as Android apps with a navigation bar do.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountScreen() {
    val meta = LocalAccountMeta.current
    val tabs = meta.tabs
    var selectedId by rememberSaveable { mutableStateOf(tabs.first().id) }
    val selected = tabs.firstOrNull { it.id == selectedId } ?: tabs.first()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val notify: (String) -> Unit = { message -> scope.launch { snackbar.showSnackbar(message) } }
    val bottomTabs = tabs.size in 2..MAX_BOTTOM_TABS
    var accountSheet by remember { mutableStateOf(false) }

    BackHandler(enabled = selected != tabs.first()) { selectedId = tabs.first().id }

    // A tab opens at its top, with its top app bar expanded.
    val barState = remember(selected.id) { TopAppBarState(-Float.MAX_VALUE, 0f, 0f) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(barState)

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            Column {
                AccountTopBar(selected, isHome = selected == tabs.first(), scrollBehavior) { accountSheet = true }
                if (!bottomTabs && tabs.size > 1) {
                    ScrollableTabRow(selectedTabIndex = tabs.indexOf(selected), containerColor = MaterialTheme.colorScheme.background, edgePadding = 16.dp) {
                        tabs.forEach { tab ->
                            Tab(
                                selected = tab == selected,
                                onClick = { selectedId = tab.id },
                                text = { Text(tabLabel(tab)) },
                                icon = { TabIcon(tab, tab == selected) },
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (bottomTabs) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = tab == selected,
                            onClick = { selectedId = tab.id },
                            icon = { TabIcon(tab, tab == selected) },
                            label = { Text(tabLabel(tab), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer),
                        )
                    }
                }
            }
        },
    ) { padding ->
        AnimatedContent(
            targetState = selected,
            transitionSpec = { fadeIn(tween(TAB_FADE_MS)) togetherWith fadeOut(tween(TAB_FADE_MS)) },
            label = "tab",
            modifier = Modifier.padding(padding),
        ) { tab ->
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 8.dp),
            ) {
                TabIntro(tab, isHome = tab == tabs.first())
                tab.sections.forEach { section ->
                    Section(section = section, tabs = tabs, onOpenTab = { selectedId = it }, notify = notify)
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (accountSheet) AccountSheet(onDismiss = { accountSheet = false })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountTopBar(
    tab: AccountTab,
    isHome: Boolean,
    scrollBehavior: TopAppBarScrollBehavior,
    onAccount: () -> Unit,
) {
    val meta = LocalAccountMeta.current
    val accountLabel = stringResource(R.string.account_menu)
    val actions: @Composable () -> Unit = {
        IconButton(onClick = onAccount, modifier = Modifier.semantics { contentDescription = accountLabel }) {
            UserAvatar(size = 32.dp)
        }
    }
    val colors =
        TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        )
    if (isHome) {
        // The first tab is the app's own screen: it carries the brand.
        TopAppBar(
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BrandLogo(size = 32.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(meta.brand.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            },
            actions = { actions() },
            colors = colors,
            scrollBehavior = scrollBehavior,
        )
    } else {
        val title = meta.text("${tab.id}.title") ?: TITLES[tab.id]?.let { stringResource(it) } ?: tabLabel(tab)
        LargeTopAppBar(
            title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            actions = { actions() },
            colors = colors,
            scrollBehavior = scrollBehavior,
        )
    }
}

/** The line under a tab's title, or on the first tab the user's greeting. */
@Composable
private fun TabIntro(
    tab: AccountTab,
    isHome: Boolean,
) {
    val meta = LocalAccountMeta.current
    if (isHome) {
        val name = LocalThunderID.current.user?.shownName()
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            UserAvatar(size = 80.dp)
            Spacer(Modifier.height(16.dp))
            Text(
                if (name != null) stringResource(R.string.home_greeting, name) else tabLabel(tab),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Text(
                tr("home.subtitle", R.string.home_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        return
    }
    val subtitle = meta.text("${tab.id}.subtitle") ?: SUBTITLES[tab.id]?.let { stringResource(it) } ?: return
    Text(
        subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
    )
}

/** Who is signed in, and signing out: the sheet the avatar in the top app bar opens. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountSheet(onDismiss: () -> Unit) {
    val thunderID = LocalThunderID.current
    val user = thunderID.user
    val scope = rememberCoroutineScope()
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state) {
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            UserAvatar(size = 72.dp)
            Spacer(Modifier.height(12.dp))
            Text(user?.shownName().orEmpty(), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            user?.email?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(24.dp))
            OutlinedButton(
                onClick = {
                    scope.launch {
                        state.hide()
                        onDismiss()
                        runCatching { thunderID.client.signOut() }
                        thunderID.refresh()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(tr("nav.signOut", R.string.sign_out))
            }
        }
    }
}
