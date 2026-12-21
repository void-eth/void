package com.voidtoolkit.ui

import android.app.Application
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
import com.voidtoolkit.data.VoidPrefs
import com.voidtoolkit.scope.ScopeManager
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class VoidViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = AppRepository(app)
    private val prefs = VoidPrefs(app)

    var query by mutableStateOf("")
        private set
    var filter by mutableStateOf(prefs.filter)
        private set
    var sortOrder by mutableStateOf(prefs.sortOrder)
        private set
    var isLoading by mutableStateOf(true)
        private set

    private var allApps by mutableStateOf<List<AppInfo>>(emptyList())

    val scope: StateFlow<Set<String>> = ScopeManager.scope

    val userAppCount: Int by derivedStateOf {
        allApps.count { !it.isSystem }
    }

    val visibleApps: List<AppInfo> by derivedStateOf {
        AppRepository.apply(allApps, filter, sortOrder, query)
    }

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            isLoading = true
            allApps = repo.load(forceReload = true)
            isLoading = false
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

    fun onAppTapped(info: AppInfo) {
        ScopeManager.onAppTapped(info.packageName, info.label)
    }
}
