package com.voidtoolkit

import android.app.Application
import com.voidtoolkit.scope.ScopeManager

class VoidApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ScopeManager.init(this)
    }
}
