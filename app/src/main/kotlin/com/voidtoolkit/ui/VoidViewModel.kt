package com.voidtoolkit.ui

import android.app.Application
import android.os.SystemClock
import android.util.Log
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.voidtoolkit.data.AppFilter
import com.voidtoolkit.data.AppInfo
import com.voidtoolkit.data.AppRepository
import com.voidtoolkit.data.SortOrder
import com.voidtoolkit.data.ThemeMode
import com.voidtoolkit.data.VoidPrefs
import com.voidtoolkit.scope.ScopeManager
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class VoidViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = AppRepository(app)
    private val prefs = VoidPrefs(app)

    var query by mutableStateOf("")
        private set
    var filter by mutableStateOf(prefs.filter)
        private set
    var sortOrder by mutableStateOf(prefs.sortOrder)
        private set
    var themeMode by mutableStateOf(prefs.themeMode)
        private set
    var isLoading by mutableStateOf(true)
        private set
    var isRefreshing by mutableStateOf(false)
        private set

    private var refreshInProgress = false
    private var allApps by mutableStateOf<List<AppInfo>>(emptyList())

    val scope: StateFlow<Set<String>> = ScopeManager.scope

    val filterAppCount: Int by derivedStateOf {
        when (filter) {
            AppFilter.USER_APPS -> allApps.count { !it.isSystem }
            AppFilter.SYSTEM_APPS -> allApps.count { it.isSystem }
            AppFilter.ALL_APPS -> allApps.size
        }
    }

    val visibleApps: List<AppInfo> by derivedStateOf {
        AppRepository.apply(allApps, filter, sortOrder, query)
    }

    init {
        loadApps(initial = true)
    }

    fun refresh() {
        loadApps(initial = false)
    }

    private fun loadApps(initial: Boolean) {
        if (refreshInProgress) return
        refreshInProgress = true

        viewModelScope.launch {
            val startedAt = SystemClock.elapsedRealtime()
            if (initial) isLoading = true else isRefreshing = true
            try {
                allApps = repo.load(forceReload = true)
            } catch (error: Exception) {
                Log.e(TAG, "Failed to load installed apps", error)
            } finally {
                withContext(NonCancellable) {
                    if (!initial) {
                        val elapsed = SystemClock.elapsedRealtime() - startedAt
                        delay((MIN_REFRESH_VISIBLE_MS - elapsed).coerceAtLeast(0L))
                    }
                    isLoading = false
                    isRefreshing = false
                    refreshInProgress = false
                }
            }
        }
    }

    fun onQuery(value: String) {
        query = value
    }

    fun updateFilter(value: AppFilter) {
        filter = value
        prefs.filter = value
    }

    fun updateSort(value: SortOrder) {
        sortOrder = value
        prefs.sortOrder = value
    }

    fun updateTheme(value: ThemeMode) {
        themeMode = value
        prefs.themeMode = value
    }

    fun onAppTapped(info: AppInfo) {
        ScopeManager.onAppTapped(info.packageName, info.label)
    }

    private companion object {
        const val TAG = "VoidViewModel"
        const val MIN_REFRESH_VISIBLE_MS = 650L
    }
}
