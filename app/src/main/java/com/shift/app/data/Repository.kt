package com.shift.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore by preferencesDataStore(name = "shift_store")

class Repository(private val context: Context) {
    private val key = stringPreferencesKey("state")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val state: Flow<PersistedState> = context.dataStore.data.map { prefs -> decode(prefs[key]) }

    private fun decode(raw: String?): PersistedState =
        raw?.let { runCatching { json.decodeFromString<PersistedState>(it) }.getOrNull() } ?: PersistedState()

    suspend fun update(transform: (PersistedState) -> PersistedState) {
        context.dataStore.edit { prefs ->
            val cur = decode(prefs[key])
            prefs[key] = json.encodeToString(transform(cur))
        }
    }
}
