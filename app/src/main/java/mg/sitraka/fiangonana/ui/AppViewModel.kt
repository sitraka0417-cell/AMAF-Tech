package mg.sitraka.fiangonana.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import mg.sitraka.fiangonana.data.Announcement
import mg.sitraka.fiangonana.data.Contact
import mg.sitraka.fiangonana.data.Department
import mg.sitraka.fiangonana.data.Doc
import mg.sitraka.fiangonana.data.Elder
import mg.sitraka.fiangonana.data.MessageItem
import mg.sitraka.fiangonana.data.PendingOp
import mg.sitraka.fiangonana.data.Prefs
import mg.sitraka.fiangonana.data.Repository
import mg.sitraka.fiangonana.data.Urgent
import mg.sitraka.fiangonana.data.toAnnouncement
import mg.sitraka.fiangonana.data.toContact
import mg.sitraka.fiangonana.data.toDepartment
import mg.sitraka.fiangonana.data.toElder
import mg.sitraka.fiangonana.data.toMessage
import mg.sitraka.fiangonana.data.toUrgent

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = Prefs(app)
    private val repo = Repository(prefs)
    private val auth = FirebaseAuth.getInstance()

    private fun <T> Flow<T>.eager(initial: T): StateFlow<T> = stateIn(viewModelScope, SharingStarted.Eagerly, initial)

    // ---------- Réglages ----------
    val theme = prefs.theme.eager("system")
    val textScale = prefs.textScale.eager(1f)
    val userName = prefs.userName.eager("")
    val adminMode = prefs.adminMode.eager(false)

    // ---------- Auth ----------
    private val userFlow: Flow<FirebaseUser?> = callbackFlow {
        val l = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        auth.addAuthStateListener(l)
        awaitClose { auth.removeAuthStateListener(l) }
    }
    private val uid: Flow<String?> = userFlow.map { it?.uid }.distinctUntilChanged()

    val isAdminAccount: StateFlow<Boolean> = userFlow.map { u ->
        if (u == null || u.isAnonymous) {
            false
        } else {
            try {
                val ok = FirebaseFirestore.getInstance().collection("admins").document(u.uid).get().await().exists()
                prefs.setAdminCache(ok)
                ok
            } catch (e: Exception) {
                prefs.adminCache()
            }
        }
    }.eager(false)

    val showAdmin: StateFlow<Boolean> = combine(adminMode, isAdminAccount) { a, b -> a && b }.eager(false)

    // ---------- Données ----------
    private fun listen(col: String): Flow<List<Doc>> =
        uid.flatMapLatest { if (it == null) flowOf(emptyList<Doc>()) else repo.listen(col) }

    val announcements: StateFlow<List<Announcement>> = listen("announcements")
        .map { l -> l.map { it.toAnnouncement() }.sortedWith(compareByDescending<Announcement> { it.date }.thenByDescending { it.createdAt }) }
        .eager(emptyList())
    val urgent: StateFlow<List<Urgent>> = listen("urgent")
        .map { l -> l.map { it.toUrgent() }.sortedByDescending { it.createdAt } }.eager(emptyList())
    val departments: StateFlow<List<Department>> = listen("departments")
        .map { l -> l.map { it.toDepartment() }.sortedBy { it.createdAt } }.eager(emptyList())
    val elders: StateFlow<List<Elder>> = listen("elders")
        .map { l -> l.map { it.toElder() }.sortedWith(compareByDescending<Elder> { it.first }.thenBy { it.createdAt }) }.eager(emptyList())
    val contacts: StateFlow<List<Contact>> = listen("contacts")
        .map { l -> l.map { it.toContact() }.sortedBy { it.createdAt } }.eager(emptyList())
    val scheduleDocs: StateFlow<List<Doc>> = listen("schedule").eager(emptyList())
    val prayerDocs: StateFlow<List<Doc>> = listen("prayer").eager(emptyList())

    val messages: StateFlow<List<MessageItem>> = combine(uid, showAdmin) { u, a -> u != null && a }
        .distinctUntilChanged()
        .flatMapLatest { if (it) repo.listen("messages") else flowOf(emptyList<Doc>()) }
        .map { l -> l.map { it.toMessage() }.sortedByDescending { it.createdAt } }
        .eager(emptyList())

    // Naoty sy Komity: admin ihany
    private val adminGate: Flow<Boolean> = combine(uid, showAdmin) { u, a -> u != null && a }.distinctUntilChanged()
    val notes: StateFlow<List<Doc>> = adminGate
        .flatMapLatest { if (it) repo.listen("notes") else flowOf(emptyList<Doc>()) }
        .map { l -> l.sortedWith(compareByDescending<Doc> { it.str("date") }.thenByDescending { it.long("createdAt") }) }
        .eager(emptyList())
    private val committeesAll: StateFlow<List<Doc>> = adminGate
        .flatMapLatest { if (it) repo.listen("committees") else flowOf(emptyList<Doc>()) }
        .eager(emptyList())
    val committees: StateFlow<List<Doc>> = committeesAll
        .map { l -> l.filter { it.id != "members_list" }.sortedWith(compareByDescending<Doc> { it.str("date") }.thenByDescending { it.long("number") }) }
        .eager(emptyList())
    val committeeMembers: StateFlow<List<String>> = committeesAll
        .map { l -> l.firstOrNull { it.id == "members_list" }?.list("names") ?: emptyList() }
        .eager(emptyList())

    val rotations: StateFlow<Doc?> = uid
        .flatMapLatest { if (it == null) flowOf<Doc?>(null) else repo.listenDoc("settings", "rotations") }.eager(null)
    val members: StateFlow<List<String>> = uid
        .flatMapLatest { if (it == null) flowOf<Doc?>(null) else repo.listenDoc("settings", "members") }
        .map { it?.strList("names") ?: emptyList() }.eager(emptyList())

    // ---------- Badges ----------
    val readAnn = prefs.readAnn.eager(emptySet())
    val readUrg = prefs.readUrg.eager(emptySet())
    val unreadAnn: StateFlow<Int> = combine(announcements, readAnn, showAdmin) { l, r, a ->
        if (a) 0 else l.count { it.id !in r }
    }.eager(0)
    val unreadUrgent: StateFlow<Int> = combine(urgent, readUrg, showAdmin) { l, r, a ->
        if (a) 0 else l.count { it.id !in r }
    }.eager(0)
    val unreadMsg: StateFlow<Int> = messages.map { l -> l.count { !it.read } }.eager(0)

    // ---------- Écritures (avec Retry) ----------
    val pending: StateFlow<List<PendingOp>> = repo.pending.eager(emptyList())
    private val localEvents = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val events: SharedFlow<String> = localEvents

    fun newId(col: String) = repo.newId(col)

    fun save(col: String, id: String, data: Map<String, Any?>, okMessage: String = "Voatahiry") {
        viewModelScope.launch {
            val ok = repo.submit(PendingOp("set", col, id, data))
            localEvents.tryEmit(if (ok) okMessage else "Tsy lasa ny fanovana (tsy misy internet?). Tsindrio hoe «Averina».")
        }
    }

    fun remove(col: String, id: String) {
        viewModelScope.launch {
            val ok = repo.submit(PendingOp("delete", col, id, null))
            localEvents.tryEmit(if (ok) "Voafafa" else "Tsy voafafa (tsy misy internet?). Tsindrio hoe «Averina».")
        }
    }

    fun retry() {
        viewModelScope.launch {
            val ok = repo.retry()
            localEvents.tryEmit(if (ok) "Lasa daholo ny fanovana" else "Mbola tsy mandeha ny internet. Avereno afaka kelikely.")
        }
    }

    fun markAnnRead(ids: Collection<String>) { if (ids.isNotEmpty()) viewModelScope.launch { prefs.addReadAnn(ids) } }
    fun markUrgRead(ids: Collection<String>) { if (ids.isNotEmpty()) viewModelScope.launch { prefs.addReadUrg(ids) } }
    fun markMsgRead(ids: List<String>) { if (ids.isNotEmpty()) repo.markRead("messages", ids) }

    fun setTheme(v: String) { viewModelScope.launch { prefs.setTheme(v) } }
    fun setTextScale(v: Float) { viewModelScope.launch { prefs.setTextScale(v) } }
    fun testReminder() {
        mg.sitraka.fiangonana.work.ReminderAlarms.runNow(getApplication<Application>(), true)
    }

    fun setUserName(v: String) {
        viewModelScope.launch {
            prefs.setUserName(v)
            mg.sitraka.fiangonana.work.ReminderAlarms.runNow(getApplication<Application>())
        }
    }
    fun setAdminMode(v: Boolean) { viewModelScope.launch { prefs.setAdminMode(v) } }

    fun saveMembers(names: List<String>) {
        save("settings", "members", mapOf("names" to names), "Voatahiry ny lisitry ny mpivavaka (${names.size})")
    }

    // ---------- Compte admin ----------
    suspend fun adminLogin(email: String, password: String): String? {
        return try {
            auth.signInWithEmailAndPassword(email.trim(), password).await()
            val u = auth.currentUser ?: return "Tsy tafiditra"
            val isAdmin = FirebaseFirestore.getInstance().collection("admins").document(u.uid).get().await().exists()
            if (!isAdmin) {
                auth.signOut()
                auth.signInAnonymously().await()
                return "Tsy admin ity compte ity."
            }
            prefs.setAdminCache(true)
            prefs.setAdminMode(true)
            null
        } catch (e: Exception) {
            authError(e)
        }
    }

    suspend fun adminLogout() {
        prefs.setAdminMode(false)
        try {
            auth.signOut()
            auth.signInAnonymously().await()
        } catch (_: Exception) {
        }
    }

    suspend fun changePassword(oldPw: String, newPw: String): String? {
        val u = auth.currentUser
        val email = u?.email
        if (u == null || email == null) return "Tsy tafiditra amin'ny compte admin."
        return try {
            u.reauthenticate(EmailAuthProvider.getCredential(email, oldPw)).await()
            u.updatePassword(newPw).await()
            null
        } catch (e: Exception) {
            authError(e)
        }
    }

    suspend fun resetPassword(email: String): String? = try {
        auth.sendPasswordResetEmail(email.trim()).await()
        null
    } catch (e: Exception) {
        authError(e)
    }

    private fun authError(e: Exception): String = when (e) {
        is FirebaseAuthInvalidCredentialsException, is FirebaseAuthInvalidUserException -> "Diso ny email na ny teny miafina."
        is FirebaseNetworkException -> "Tsy misy internet."
        else -> e.localizedMessage ?: "Nisy erreur."
    }

    init {
        // Anonymous sign-in (avereno raha tsy nisy internet)
        viewModelScope.launch {
            while (auth.currentUser == null) {
                try {
                    auth.signInAnonymously().await()
                } catch (e: Exception) {
                    delay(8_000)
                }
            }
        }
        viewModelScope.launch { repo.events.collect { localEvents.emit(it) } }
        // averina ny fanovana tsy lasa teo aloha
        viewModelScope.launch {
            delay(4_000)
            if (pending.value.isNotEmpty()) repo.retry()
        }
    }
}
