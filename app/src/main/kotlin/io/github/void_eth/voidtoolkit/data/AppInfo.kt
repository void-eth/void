package io.github.void_eth.voidtoolkit.data

/** One installed application the list can show. Icons load on demand. */
data class AppInfo(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
    val firstInstallTime: Long,
) {
    // Precomputed so sorting by name does not allocate on every comparison.
    val sortName: String = label.lowercase()
}
