package com.devicecare.app.ui

import android.app.Application
import android.os.Environment
import android.os.StatFs
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.devicecare.app.core.Perms
import com.devicecare.app.core.Prefs
import com.devicecare.app.engine.JunkType
import com.devicecare.app.perf.Boost
import com.devicecare.app.perf.BoostResult
import com.devicecare.app.storage.AppSize
import com.devicecare.app.storage.AppStorage
import com.devicecare.app.storage.Cleaner
import com.devicecare.app.storage.DeleteResult
import com.devicecare.app.storage.FileScanner
import com.devicecare.app.storage.FoundFile
import kotlinx.coroutines.launch

enum class Phase { IDLE, SCANNING, READY, DELETING, DONE }

/** Shared engine behind the "full clean" and "temp / deleted files" screens. */
class JunkViewModel(app: Application, val want: List<JunkType>, private val withCaches: Boolean) : AndroidViewModel(app) {
    private val prefs = Prefs(app)

    var phase by mutableStateOf(Phase.IDLE)
    var seen by mutableIntStateOf(0)
    var items by mutableStateOf<List<FoundFile>>(emptyList())
    var selected by mutableStateOf<Set<String>>(emptySet())
    var result by mutableStateOf<DeleteResult?>(null)
    var deleteProgress by mutableFloatStateOf(0f)
    var secure by mutableStateOf(prefs.secureDelete)
    var caches by mutableStateOf<List<AppSize>>(emptyList())
    var boosting by mutableStateOf(false)
    var boostResult by mutableStateOf<BoostResult?>(null)
    var ownCache by mutableStateOf(Cleaner.ownCacheSize(app))
    var ownCacheFreed by mutableStateOf<Long?>(null)

    var storageTotal by mutableStateOf(0L)
    var storageFree by mutableStateOf(0L)

    init {
        val st = StatFs(Environment.getDataDirectory().path)
        storageTotal = st.totalBytes
        storageFree = st.availableBytes
    }

    fun changeSecure(v: Boolean) {
        secure = v
        prefs.secureDelete = v
    }

    fun scan() {
        if (phase == Phase.SCANNING || phase == Phase.DELETING) return
        com.devicecare.app.engine.JunkClassifier.largeBytes = com.devicecare.app.game.FocusConfig(prefs).largeMb * 1024L * 1024L
        phase = Phase.SCANNING
        result = null
        viewModelScope.launch {
            val r = FileScanner.scan(want.toSet()) { seen = it }
            items = r.items
            selected = r.items.filter { it.type.preselect }.map { it.path }.toSet()
            if (withCaches && Perms.usageGranted(getApplication())) {
                caches = AppStorage.sizes(getApplication()).sortedByDescending { it.cache }.take(12)
            }
            phase = Phase.READY
        }
    }

    fun toggle(path: String) {
        selected = if (path in selected) selected - path else selected + path
    }

    fun toggleType(type: JunkType, on: Boolean) {
        val paths = items.filter { it.type == type }.map { it.path }
        selected = if (on) selected + paths else selected - paths.toSet()
    }

    fun selectedItems(): List<FoundFile> = items.filter { it.path in selected }

    fun deleteSelected() {
        val todo = selectedItems()
        if (todo.isEmpty() || phase == Phase.DELETING) return
        phase = Phase.DELETING
        deleteProgress = 0f
        viewModelScope.launch {
            val r = Cleaner.delete(getApplication(), todo, secure) { d, t -> deleteProgress = if (t == 0) 1f else d.toFloat() / t }
            result = r
            val gone = todo.map { it.path }.toSet() - r.failed.toSet()
            items = items.filter { it.path !in gone }
            selected = selected - gone
            storageFree = StatFs(Environment.getDataDirectory().path).availableBytes
            phase = Phase.DONE
        }
    }

    fun boost() {
        if (boosting) return
        boosting = true
        viewModelScope.launch {
            boostResult = Boost.killBackground(getApplication())
            boosting = false
        }
    }

    fun clearOwnCache() {
        viewModelScope.launch {
            ownCacheFreed = Cleaner.clearOwnCache(getApplication())
            ownCache = Cleaner.ownCacheSize(getApplication())
        }
    }

    class Factory(private val app: Application, private val want: List<JunkType>, private val withCaches: Boolean) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = JunkViewModel(app, want, withCaches) as T
    }
}
