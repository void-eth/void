package com.voidtoolkit.tools

/**
 * Tools a user can switch on per app. The app writes the enabled ids to
 * LSPosed remote preferences (one string set per package) and the module
 * reads them inside the hooked app.
 *
 * These three are placeholders that only show a toast when the app starts.
 */
enum class VoidTool(val id: String, val title: String, val message: String) {
    HELLO("hello_world", "Hello world", "hello world"),
    WORKING("void_working", "Void is working", "void is working"),
    BYE("bye_world", "Bye world", "bye world");

    companion object {
        /** Remote preferences group shared by the app and the module. */
        const val PREFS_GROUP = "tools"

        /** Enabled tools in their display order. */
        fun fromIds(ids: Collection<String>): List<VoidTool> = entries.filter { it.id in ids }
    }
}
