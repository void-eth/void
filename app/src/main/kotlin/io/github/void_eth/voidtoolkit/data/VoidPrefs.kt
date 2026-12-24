package io.github.void_eth.voidtoolkit.data

import android.content.Context
import android.content.SharedPreferences

/** How the installed-apps list is filtered. */
enum class AppFilter { USER_APPS, SYSTEM_APPS, ALL_APPS }

/** How the installed-apps list is ordered. */
enum class SortOrder { INSTALL_DESC, INSTALL_ASC, NAME }

/** Which app color mode follows the liquid tab selection. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** User settings persisted in SharedPreferences. */
class VoidPrefs(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    var filter: AppFilter
        get() = runCatching { AppFilter.valueOf(prefs.getString(KEY_FILTER, null) ?: "") }
            .getOrDefault(AppFilter.USER_APPS)
        set(value) = prefs.edit().putString(KEY_FILTER, value.name).apply()

    var sortOrder: SortOrder
        get() = runCatching { SortOrder.valueOf(prefs.getString(KEY_SORT, null) ?: "") }
            .getOrDefault(SortOrder.INSTALL_DESC)
        set(value) = prefs.edit().putString(KEY_SORT, value.name).apply()

    var themeMode: ThemeMode
        get() = runCatching { ThemeMode.valueOf(prefs.getString(KEY_THEME, null) ?: "") }
            .getOrDefault(ThemeMode.SYSTEM)
        set(value) = prefs.edit().putString(KEY_THEME, value.name).apply()

    private companion object {
        const val NAME = "void_settings"
        const val KEY_FILTER = "app_filter"
        const val KEY_SORT = "sort_order"
        const val KEY_THEME = "theme_mode"
    }
}
