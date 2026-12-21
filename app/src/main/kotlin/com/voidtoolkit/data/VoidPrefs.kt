package com.voidtoolkit.data

import android.content.Context
import android.content.SharedPreferences

/** How the installed-apps list is filtered. */
enum class AppFilter { USER_APPS, SYSTEM_APPS, ALL_APPS }

/** How the installed-apps list is ordered. */
enum class SortOrder { INSTALL_DESC, INSTALL_ASC, NAME }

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

    private companion object {
        const val NAME = "void_settings"
        const val KEY_FILTER = "app_filter"
        const val KEY_SORT = "sort_order"
    }
}
