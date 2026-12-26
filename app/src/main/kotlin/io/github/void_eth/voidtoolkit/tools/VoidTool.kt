package io.github.void_eth.voidtoolkit.tools

/**
 * Tools a user can switch on per app. The app writes the enabled ids to the
 * framework's remote preferences (one string set per package) and the module
 * reads them inside the hooked app, then runs the matching hooks.
 */
enum class VoidTool(val id: String, val title: String, val description: String) {
    TLS(
        "flutter_tls",
        "Flutter TLS",
        "Bypass certificate checks inside Flutter apps",
    ),
    DEV(
        "hide_dev_options",
        "Hide Dev Options",
        "Report developer mode and ADB as off",
    ),
    SSL(
        "ssl_unpinning",
        "SSL Unpinning",
        "Defeat SSL pinning across many libraries",
    ),
    VPN(
        "hide_vpn",
        "Hide VPN",
        "Hide the active VPN from the app",
    ),
    PAIRIP(
        "pairip_bypass",
        "PairIP Bypass",
        "Neutralize Play PairIP checks and block its exits",
    );

    companion object {
        /** Remote preferences group shared by the app and the module. */
        const val PREFS_GROUP = "tools"

        /** Enabled tools in their display order. */
        fun fromIds(ids: Collection<String>): List<VoidTool> = entries.filter { it.id in ids }
    }
}
