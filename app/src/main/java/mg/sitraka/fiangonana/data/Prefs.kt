package mg.sitraka.fiangonana.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.amafStore by preferencesDataStore(name = "amaf_prefs")

class Prefs(context: Context) {
    private val store = context.applicationContext.amafStore

    private object K {
        val THEME = stringPreferencesKey("theme")
        val SCALE = floatPreferencesKey("text_scale")
        val NAME = stringPreferencesKey("user_name")
        val ADMIN_MODE = booleanPreferencesKey("admin_mode")
        val ADMIN_CACHE = booleanPreferencesKey("admin_cache")
        val READ_ANN = stringSetPreferencesKey("read_ann")
        val READ_URG = stringSetPreferencesKey("read_urg")
        val LAST_URG = longPreferencesKey("last_urg")
        val REMINDED = stringSetPreferencesKey("reminded")
        val PENDING = stringPreferencesKey("pending")
    }

    val theme: Flow<String> = store.data.map { it[K.THEME] ?: "system" }
    val textScale: Flow<Float> = store.data.map { it[K.SCALE] ?: 1f }
    val userName: Flow<String> = store.data.map { it[K.NAME] ?: "" }
    val adminMode: Flow<Boolean> = store.data.map { it[K.ADMIN_MODE] ?: false }
    val readAnn: Flow<Set<String>> = store.data.map { it[K.READ_ANN] ?: emptySet() }
    val readUrg: Flow<Set<String>> = store.data.map { it[K.READ_URG] ?: emptySet() }
    val pending: Flow<String> = store.data.map { it[K.PENDING] ?: "[]" }

    suspend fun setTheme(v: String) { store.edit { it[K.THEME] = v } }
    suspend fun setTextScale(v: Float) { store.edit { it[K.SCALE] = v } }
    suspend fun setUserName(v: String) { store.edit { it[K.NAME] = v.trim() } }
    suspend fun setAdminMode(v: Boolean) { store.edit { it[K.ADMIN_MODE] = v } }
    suspend fun setAdminCache(v: Boolean) { store.edit { it[K.ADMIN_CACHE] = v } }
    suspend fun adminCache(): Boolean = store.data.first()[K.ADMIN_CACHE] ?: false
    suspend fun adminModeNow(): Boolean = store.data.first()[K.ADMIN_MODE] ?: false
    suspend fun userNameNow(): String = store.data.first()[K.NAME] ?: ""

    suspend fun addReadAnn(ids: Collection<String>) {
        store.edit { it[K.READ_ANN] = (it[K.READ_ANN] ?: emptySet()) + ids }
    }

    suspend fun addReadUrg(ids: Collection<String>) {
        store.edit { it[K.READ_URG] = (it[K.READ_URG] ?: emptySet()) + ids }
    }

    suspend fun lastUrgent(): Long = store.data.first()[K.LAST_URG] ?: 0L
    suspend fun setLastUrgent(v: Long) { store.edit { it[K.LAST_URG] = v } }

    suspend fun reminded(): Set<String> = store.data.first()[K.REMINDED] ?: emptySet()
    suspend fun addReminded(key: String) {
        store.edit { p ->
            val cur = (p[K.REMINDED] ?: emptySet()).toMutableSet()
            cur.add(key)
            p[K.REMINDED] = cur.toList().takeLast(30).toSet()
        }
    }

    suspend fun pendingNow(): String = store.data.first()[K.PENDING] ?: "[]"
    suspend fun setPending(json: String) { store.edit { it[K.PENDING] = json } }
}
