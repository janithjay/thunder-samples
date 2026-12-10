// Copyright 2026 The ThunderID Authors
// SPDX-License-Identifier: Apache-2.0

package dev.thunderid.myaccount.layout

/**
 * The layout My Account shows: its tabs, in order, and the sections in each. It comes from the application's My
 * Account configuration in the Console, served with the flow metadata as `myAccount.tabs`, the same layout the web
 * My Account renders. Without one, the app shows [DEFAULT_TABS].
 */

enum class SectionType(
    val wire: String,
) {
    HOME_PERSONAL_INFO("home.personalInfo"),
    HOME_SECURITY_CHECKUP("home.securityCheckup"),
    HOME_DEVICES("home.devices"),
    HOME_APPS("home.apps"),
    PROFILE("profile"),
    CREDENTIAL("credential"),
    PASSKEYS("passkeys"),
    SESSIONS("sessions"),
    WIDGET("widget"),
    ;

    companion object {
        fun fromWire(value: String?): SectionType? = entries.firstOrNull { it.wire == value }
    }
}

enum class BlockType { HEADING, TEXT, IMAGE, BUTTON }

/** A block of a widget. Its text is `sections.<section id>.<block id>` in the application's translations. */
data class WidgetBlock(
    val id: String,
    val type: BlockType,
    val url: String? = null,
) {
    /** An image or a button is shown only with an https address, as on the web. */
    val renderable: Boolean get() = type == BlockType.HEADING || type == BlockType.TEXT || url.orEmpty().startsWith("https://")
}

data class AccountSection(
    val id: String,
    val type: SectionType,
    val attribute: String? = null,
    val blocks: List<WidgetBlock> = emptyList(),
)

data class AccountTab(
    val id: String,
    val sections: List<AccountSection>,
    val custom: Boolean = false,
    val icon: String? = null,
    val iconUrl: String? = null,
)

val BUILT_IN_TABS = setOf("home", "personal", "security", "devices")

val DEFAULT_TABS: List<AccountTab> =
    listOf(
        AccountTab(
            id = "home",
            sections =
                listOf(
                    AccountSection("personal-summary", SectionType.HOME_PERSONAL_INFO),
                    AccountSection("security-checkup", SectionType.HOME_SECURITY_CHECKUP),
                    AccountSection("devices-summary", SectionType.HOME_DEVICES),
                ),
        ),
        AccountTab("personal", listOf(AccountSection("profile", SectionType.PROFILE))),
        AccountTab(
            "security",
            listOf(
                AccountSection("password", SectionType.CREDENTIAL, attribute = "password"),
                AccountSection("passkeys", SectionType.PASSKEYS),
            ),
        ),
        AccountTab("devices", listOf(AccountSection("sessions", SectionType.SESSIONS))),
    )

/** The section types this app renders. The home apps summary needs an operation the Android SDK does not have yet. */
private val NATIVE_SECTIONS = SectionType.entries.toSet() - SectionType.HOME_APPS

@Suppress("UNCHECKED_CAST")
private fun blockFrom(value: Any?): WidgetBlock? {
    val map = value as? Map<String, Any?> ?: return null
    val id = map["id"] as? String ?: return null
    val type = BlockType.entries.firstOrNull { it.name.equals(map["type"] as? String, ignoreCase = true) } ?: return null
    return WidgetBlock(id, type, map["url"] as? String)
}

@Suppress("UNCHECKED_CAST")
private fun sectionFrom(value: Any?): AccountSection? {
    val map = value as? Map<String, Any?> ?: return null
    if (map["hidden"] == true) return null
    val id = map["id"] as? String ?: return null
    val type = SectionType.fromWire(map["type"] as? String)?.takeIf { it in NATIVE_SECTIONS } ?: return null
    val blocks = (map["blocks"] as? List<Any?>).orEmpty().mapNotNull(::blockFrom)
    if (type == SectionType.WIDGET && blocks.none { it.renderable }) return null
    return AccountSection(id, type, map["attribute"] as? String, blocks)
}

/**
 * The tabs to show, in order: the configured ones that are not hidden, with their sections that are not hidden and
 * this app can render, and without tabs left empty. Without a configuration, or with one that shows nothing, the
 * default tabs.
 */
@Suppress("UNCHECKED_CAST")
fun tabsFromMeta(meta: Map<String, Any?>?): List<AccountTab> {
    val configured = ((meta?.get("myAccount") as? Map<String, Any?>)?.get("tabs") as? List<Any?>).orEmpty()
    val tabs =
        configured.mapNotNull { value ->
            val map = value as? Map<String, Any?> ?: return@mapNotNull null
            if (map["hidden"] == true) return@mapNotNull null
            val id = map["id"] as? String ?: return@mapNotNull null
            val sections = (map["sections"] as? List<Any?>).orEmpty().mapNotNull(::sectionFrom)
            if (sections.isEmpty()) return@mapNotNull null
            AccountTab(
                id = id,
                sections = sections,
                custom = map["custom"] == true || id !in BUILT_IN_TABS,
                icon = map["icon"] as? String,
                iconUrl = (map["iconUrl"] as? String)?.takeIf { it.startsWith("https://") },
            )
        }
    return tabs.ifEmpty { DEFAULT_TABS }
}
