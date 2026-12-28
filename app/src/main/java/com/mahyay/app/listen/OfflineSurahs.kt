package com.mahyay.app.listen

import android.content.Context
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.ContentMetadata
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import com.mahyay.shared.ui.OfflineAudio
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * السور المنزّلة: في ملفات التطبيق (لا في المخبأ الذي يمسحه النظام)، ولا يُحذف منها شيء إلا بطلب المستخدم.
 * التشغيل يقرأ منها أولاً ثم من الشبكة، ولا يكتب فيها: التنزيل وحده يكتب.
 */
@OptIn(UnstableApi::class)
class OfflineSurahs private constructor(context: Context) : OfflineAudio {
    private val cache = SimpleCache(File(context.filesDir, "quran-audio"), NoOpCacheEvictor(), StandaloneDatabaseProvider(context))
    private val upstream = DefaultDataSource.Factory(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val running = ConcurrentHashMap.newKeySet<String>()
    private val _saved = MutableStateFlow<Map<String, Float>>(emptyMap())
    override val saved: StateFlow<Map<String, Float>> = _saved

    /** للمشغّل: قراءة فقط من المحفوظ. */
    val playback: CacheDataSource.Factory = CacheDataSource.Factory()
        .setCache(cache)
        .setUpstreamDataSourceFactory(upstream)
        .setCacheWriteDataSinkFactory(null)
        .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

    private fun complete(url: String): Boolean {
        val length = ContentMetadata.getContentLength(cache.getContentMetadata(url))
        return length > 0 && cache.isCached(url, 0, length)
    }

    override fun check(urls: List<String>) {
        scope.launch {
            val done = urls.filter { it !in running && complete(it) }
            _saved.update { it + done.associateWith { 1f } }
        }
    }

    override fun download(url: String) {
        if (!running.add(url)) return
        _saved.update { it + (url to 0f) }
        scope.launch {
            try {
                val source = CacheDataSource.Factory().setCache(cache).setUpstreamDataSourceFactory(upstream).createDataSource()
                CacheWriter(source, DataSpec(url.toUri()), null) { length, cached, _ ->
                    if (length > 0) _saved.update { it + (url to (cached.toFloat() / length).coerceAtMost(0.99f)) }
                }.cache()
                running.remove(url)
                _saved.update { if (complete(url)) it + (url to 1f) else it - url }
            } catch (e: Exception) {
                // انقطع الإنترنت: يعود الزر «تنزيل»، وما نزل يبقى فيُكمل من حيث توقف.
                running.remove(url)
                _saved.update { it - url }
            }
        }
    }

    override fun delete(url: String) {
        scope.launch {
            cache.removeResource(url)
            _saved.update { it - url }
        }
    }

    companion object {
        @Volatile private var instance: OfflineSurahs? = null

        /** نسخة واحدة في العملية: SimpleCache لا يسمح بفتح المجلد مرتين. */
        fun get(context: Context): OfflineSurahs =
            instance ?: synchronized(this) { instance ?: OfflineSurahs(context.applicationContext).also { instance = it } }
    }
}
