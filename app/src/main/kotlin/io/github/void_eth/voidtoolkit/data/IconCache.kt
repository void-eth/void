package io.github.void_eth.voidtoolkit.data

import android.content.pm.PackageManager
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Loads app icons off the main thread at the size they are drawn, and keeps a
 * bounded number in memory. Rows scrolled back into view hit the cache.
 */
object IconCache {

    private val cache = object : LruCache<String, ImageBitmap>(
        (Runtime.getRuntime().maxMemory() / 16).toInt(),
    ) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            value.width * value.height * 4
    }

    fun peek(packageName: String, sizePx: Int): ImageBitmap? = cache.get(key(packageName, sizePx))

    suspend fun load(pm: PackageManager, packageName: String, sizePx: Int): ImageBitmap? {
        peek(packageName, sizePx)?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                pm.getApplicationIcon(packageName).toBitmap(sizePx, sizePx).asImageBitmap()
            }.getOrNull()?.also { cache.put(key(packageName, sizePx), it) }
        }
    }

    private fun key(packageName: String, sizePx: Int) = "$packageName@$sizePx"
}
