package com.anthwil.sift.data

import com.anthwil.sift.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Tiny JSON-file store in the app's private storage. Android sandboxes this
 * folder per app, and Android's own backup (end-to-end encrypted when a screen
 * lock is set) carries it to a new phone.
 */
class Store(private val file: File) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val mutex = Mutex()
    private val _state = MutableStateFlow(load())
    val state: StateFlow<AppState> = _state.asStateFlow()

    private fun load(): AppState = runCatching {
        if (file.exists()) json.decodeFromString(AppState.serializer(), file.readText()) else AppState()
    }.getOrDefault(AppState())

    suspend fun update(transform: (AppState) -> AppState) {
        mutex.withLock {
            val next = transform(_state.value)
            withContext(Dispatchers.IO) {
                val tmp = File(file.parentFile, file.name + ".tmp")
                tmp.writeText(json.encodeToString(AppState.serializer(), next))
                if (!tmp.renameTo(file)) {
                    file.writeText(tmp.readText()); tmp.delete()
                }
            }
            _state.value = next
        }
    }

    /** Deletes everything except the cached subscription status. */
    suspend fun deleteAll() = update { AppState(premiumActive = it.premiumActive) }
}

val AppState.isPremium: Boolean
    get() = BuildConfig.UNLOCK_ALL || premiumActive || (BuildConfig.DEBUG && devPremium)

val AppState.allBreaches: List<Breach>
    get() = emails.flatMap { it.breaches }.distinctBy { it.name }
