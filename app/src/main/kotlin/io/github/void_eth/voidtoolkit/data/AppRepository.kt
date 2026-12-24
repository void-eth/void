package io.github.void_eth.voidtoolkit.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads installed apps from the system and applies the current filter + sort. */
class AppRepository(context: Context) {

    private val pm: PackageManager = context.packageManager
    private val self = context.packageName

    suspend fun load(): List<AppInfo> = withContext(Dispatchers.IO) {
        pm.getInstalledPackages(0).mapNotNull { pkg ->
            val app = pkg.applicationInfo ?: return@mapNotNull null
            if (pkg.packageName == self) return@mapNotNull null
            AppInfo(
                packageName = pkg.packageName,
                label = runCatching { pm.getApplicationLabel(app).toString() }
                    .getOrDefault(pkg.packageName),
                isSystem = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                    (app.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0,
                firstInstallTime = pkg.firstInstallTime,
            )
        }
    }

    companion object {
        fun apply(
            apps: List<AppInfo>,
            filter: AppFilter,
            sort: SortOrder,
            query: String,
        ): List<AppInfo> {
            val filtered = apps.asSequence()
                .filter { info ->
                    when (filter) {
                        AppFilter.USER_APPS -> !info.isSystem
                        AppFilter.SYSTEM_APPS -> info.isSystem
                        AppFilter.ALL_APPS -> true
                    }
                }
                .filter { info ->
                    query.isBlank() ||
                        info.label.contains(query, ignoreCase = true) ||
                        info.packageName.contains(query, ignoreCase = true)
                }
            val comparator = when (sort) {
                SortOrder.INSTALL_DESC -> compareByDescending<AppInfo> { it.firstInstallTime }
                SortOrder.INSTALL_ASC -> compareBy<AppInfo> { it.firstInstallTime }
                SortOrder.NAME -> compareBy<AppInfo> { it.sortName }
            }
            return filtered.sortedWith(comparator).toList()
        }
    }
}
