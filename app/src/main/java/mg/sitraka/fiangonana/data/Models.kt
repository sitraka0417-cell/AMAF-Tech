package mg.sitraka.fiangonana.data

typealias Data = Map<String, Any?>

/** Document Firestore générique */
data class Doc(val id: String, val data: Data) {
    fun str(k: String): String = (data[k] as? String).orEmpty()
    fun bool(k: String): Boolean = data[k] as? Boolean ?: false
    fun long(k: String): Long = (data[k] as? Number)?.toLong() ?: 0L
    fun strList(k: String): List<String> = (data[k] as? List<*>)?.filterIsInstance<String>() ?: emptyList()

    /** Lisitra anarana : manaiky lisitra (vaovao) na string tokana (taloha) */
    fun list(k: String): List<String> = when (val v = data[k]) {
        is List<*> -> v.filterIsInstance<String>().map { it.trim() }.filter { it.isNotEmpty() }
        is String -> if (v.isBlank()) emptyList() else listOf(v.trim())
        else -> emptyList()
    }
}

data class Role(val role: String, val names: List<String>)
data class Other(val program: String, val persons: List<String>)

private fun namesOf(m: Map<*, *>, listKey: String, oldKey: String): List<String> {
    val l = (m[listKey] as? List<*>)?.filterIsInstance<String>()?.map { it.trim() }?.filter { it.isNotEmpty() }
    if (!l.isNullOrEmpty()) return l
    val s = (m[oldKey] as? String)?.trim().orEmpty()
    return if (s.isEmpty()) emptyList() else listOf(s)
}

fun Doc.roles(): List<Role> =
    (data["roles"] as? List<*>)?.mapNotNull { e ->
        (e as? Map<*, *>)?.let { m -> Role(m["role"]?.toString().orEmpty(), namesOf(m, "names", "name")) }
    } ?: emptyList()

fun Doc.others(): List<Other> =
    (data["others"] as? List<*>)?.mapNotNull { e ->
        (e as? Map<*, *>)?.let { m -> Other(m["program"]?.toString().orEmpty(), namesOf(m, "persons", "person")) }
    } ?: emptyList()

data class Announcement(
    val id: String, val date: String, val from: String,
    val deptType: String, val deptName: String, val content: String, val createdAt: Long
)

data class Urgent(val id: String, val reason: String, val content: String, val createdAt: Long)
data class Department(val id: String, val name: String, val roles: List<Role>, val createdAt: Long)
data class Elder(val id: String, val name: String, val depts: List<String>, val first: Boolean, val createdAt: Long)
data class Contact(
    val id: String, val role: String, val name: String, val phone: String, val whatsapp: String,
    val email: String, val fbName: String, val fbLink: String, val createdAt: Long
)
data class MessageItem(val id: String, val sender: String, val content: String, val read: Boolean, val createdAt: Long)

fun Doc.toAnnouncement() = Announcement(id, str("date"), str("from"), str("deptType"), str("deptName"), str("content"), long("createdAt"))
fun Doc.toUrgent() = Urgent(id, str("reason"), str("content"), long("createdAt"))
fun Doc.toDepartment() = Department(id, str("name"), roles(), long("createdAt"))
fun Doc.toElder() = Elder(id, str("name"), list("depts").ifEmpty { list("dept") }, bool("first"), long("createdAt"))
fun Doc.toContact() = Contact(id, str("role"), str("name"), str("phone"), str("whatsapp"), str("email"), str("fbName"), str("fbLink"), long("createdAt"))
fun Doc.toMessage() = MessageItem(id, str("sender"), str("content"), bool("read"), long("createdAt"))
