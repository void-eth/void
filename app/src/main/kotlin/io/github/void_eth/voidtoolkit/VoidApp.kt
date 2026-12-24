package io.github.void_eth.voidtoolkit

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import io.github.void_eth.voidtoolkit.scope.ScopeManager

class VoidApp : Application(), SingletonImageLoader.Factory {
    override fun onCreate() {
        super.onCreate()
        ScopeManager.init(this)
    }

    // Wires the OkHttp network fetcher so Credits avatars load over https.
    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory()) }
            .crossfade(true)
            .build()
}
