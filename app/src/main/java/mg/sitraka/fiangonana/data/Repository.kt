package mg.sitraka.fiangonana.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import mg.sitraka.fiangonana.util.Json
import org.json.JSONArray
import org.json.JSONObject

/** Fanovana miandry ny fandefasana (offline / erreur) */
data class PendingOp(val op: String, val col: String, val id: String, val data: Data?)

class Repository(private val prefs: Prefs) {
    private val db get() = FirebaseFirestore.getInstance()
    private val lock = Mutex()

    val events = MutableSharedFlow<String>(extraBufferCapacity = 8)

    fun listen(col: String): Flow<List<Doc>> = callbackFlow {
        val reg = db.collection(col).addSnapshotListener { snap, _ ->
            if (snap != null) trySend(snap.documents.map { Doc(it.id, it.data ?: emptyMap<String, Any?>()) })
        }
        awaitClose { reg.remove() }
    }

    fun listenDoc(col: String, id: String): Flow<Doc?> = callbackFlow {
        val reg = db.collection(col).document(id).addSnapshotListener { snap, _ ->
            if (snap != null) trySend(if (snap.exists()) Doc(snap.id, snap.data ?: emptyMap<String, Any?>()) else null)
        }
        awaitClose { reg.remove() }
    }

    fun newId(col: String): String = db.collection(col).document().id

    val pending: Flow<List<PendingOp>> = prefs.pending.map { parse(it) }

    suspend fun submit(op: PendingOp): Boolean = lock.withLock {
        val list = parse(prefs.pendingNow()).filterNot { it.col == op.col && it.id == op.id } + op
        prefs.setPending(serialize(list))
        flush()
    }

    suspend fun retry(): Boolean = lock.withLock { flush() }

    private suspend fun flush(): Boolean {
        var ok = true
        for (op in parse(prefs.pendingNow())) {
            var success = false
            var drop = false
            try {
                withTimeout(12_000) {
                    val ref = db.collection(op.col).document(op.id)
                    if (op.op == "delete") ref.delete().await() else ref.set(op.data ?: emptyMap<String, Any?>()).await()
                }
                success = true
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    // Hafatra efa lasa (retry) na tsy manana alalana : tsy azo averina intsony
                    drop = true
                    if (op.col != "messages") events.tryEmit("Tsy manana alalana handefa ity fanovana ity (hamarino ny compte admin).")
                }
            } catch (e: Exception) {
                // timeout / tsy misy internet
            }
            if (success || drop) removePending(op) else ok = false
        }
        return ok
    }

    private suspend fun removePending(op: PendingOp) {
        val list = parse(prefs.pendingNow()).filterNot { it.col == op.col && it.id == op.id }
        prefs.setPending(serialize(list))
    }

    fun markRead(col: String, ids: List<String>) {
        ids.forEach { id ->
            try { db.collection(col).document(id).update("read", true) } catch (_: Exception) {}
        }
    }

    companion object {
        fun serialize(list: List<PendingOp>): String {
            val arr = JSONArray()
            list.forEach {
                val o = JSONObject()
                o.put("op", it.op); o.put("col", it.col); o.put("id", it.id)
                o.put("data", Json.toJson(it.data))
                arr.put(o)
            }
            return arr.toString()
        }

        @Suppress("UNCHECKED_CAST")
        fun parse(json: String): List<PendingOp> = try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val d = Json.fromJson(o.opt("data")) as? Map<String, Any?>
                PendingOp(o.getString("op"), o.getString("col"), o.getString("id"), d)
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
