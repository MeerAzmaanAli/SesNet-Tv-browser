package com.sesbyte.sesnet.data

import com.sesbyte.sesnet.domain.DownloadItem
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Default implementation of [DownloadRepository] persisting metadata via kotlinx.serialization (Section 4.4).
 */
class DefaultDownloadRepository(
    private val downloadsDir: File,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : DownloadRepository {

    private val metaFile = File(downloadsDir, "downloads_meta.json")
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }
    private val _downloads = MutableStateFlow<List<DownloadItem>>(emptyList())
    override val downloads: StateFlow<List<DownloadItem>> = _downloads.asStateFlow()

    init {
        if (!downloadsDir.exists()) {
            downloadsDir.mkdirs()
        }
        loadInitialData()
    }

    private fun loadInitialData() {
        if (!metaFile.exists()) return
        try {
            val list = json.decodeFromString<List<DownloadItem>>(metaFile.readText(Charsets.UTF_8))
            _downloads.value = list.sortedByDescending { it.timestamp }
        } catch (_: Exception) {}
    }

    override suspend fun addOrUpdate(item: DownloadItem): Unit = withContext(ioDispatcher) {
        _downloads.update { currentList ->
            val index = currentList.indexOfFirst { it.id == item.id }
            val updated = if (index >= 0) {
                currentList.toMutableList().apply { set(index, item) }
            } else {
                listOf(item) + currentList
            }
            updated.sortedByDescending { it.timestamp }
        }
        persistToDisk()
    }

    override suspend fun delete(id: String): Boolean = withContext(ioDispatcher) {
        var found = false
        var targetPath: String? = null

        _downloads.update { currentList ->
            val item = currentList.find { it.id == id }
            if (item != null) {
                found = true
                targetPath = item.filePath
                currentList.filterNot { it.id == id }
            } else {
                currentList
            }
        }

        if (found) {
            targetPath?.let { path ->
                try {
                    val file = File(path)
                    if (file.exists()) {
                        file.delete()
                    }
                } catch (_: Exception) {}
            }
            persistToDisk()
        }
        found
    }

    override suspend fun getById(id: String): DownloadItem? {
        return _downloads.value.find { it.id == id }
    }

    private fun persistToDisk() {
        try {
            val text = json.encodeToString(_downloads.value)
            metaFile.writeText(text, Charsets.UTF_8)
        } catch (_: Exception) {}
    }
}
