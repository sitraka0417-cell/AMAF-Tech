package mg.sitraka.fiangonana.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mg.sitraka.fiangonana.data.Doc
import mg.sitraka.fiangonana.data.Schedule

@Composable
fun LoginDialog(vm: AppViewModel, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var pw by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Hiditra amin'ny maha-Admin") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    pw, { pw = it }, label = { Text("Teny miafina") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth()
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                info?.let { Text(it, color = MaterialTheme.colorScheme.tertiary) }
                TextButton(onClick = {
                    if (email.isBlank()) { error = "Soraty aloha ny email."; return@TextButton }
                    scope.launch {
                        val r = vm.resetPassword(email)
                        if (r == null) { info = "Nalefa tany amin'ny email ny rohy hanavaozana ny teny miafina."; error = null } else error = r
                    }
                }) { Text("Hadino ny teny miafina?") }
            }
        },
        confirmButton = {
            Button(enabled = !busy && email.isNotBlank() && pw.isNotBlank(), onClick = {
                busy = true; error = null
                scope.launch {
                    val r = vm.adminLogin(email, pw)
                    busy = false
                    if (r == null) onDismiss() else error = r
                }
            }) { Text(if (busy) "Mandeha..." else "Hiditra") }
        },
        dismissButton = { TextButton(onClick = { if (!busy) onDismiss() }) { Text("Aoka") } }
    )
}

@Composable
fun ChangePasswordDialog(vm: AppViewModel, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var old by remember { mutableStateOf("") }
    var new1 by remember { mutableStateOf("") }
    var new2 by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Hanova teny miafina") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val pt = PasswordVisualTransformation()
                OutlinedTextField(old, { old = it }, label = { Text("Teny miafina ankehitriny") }, singleLine = true, visualTransformation = pt, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(new1, { new1 = it }, label = { Text("Teny miafina vaovao") }, singleLine = true, visualTransformation = pt, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(new2, { new2 = it }, label = { Text("Averina ny vaovao") }, singleLine = true, visualTransformation = pt, modifier = Modifier.fillMaxWidth())
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(enabled = !busy && old.isNotBlank() && new1.isNotBlank(), onClick = {
                if (new1.length < 6) { error = "Farafahakeliny 6 ny litera."; return@Button }
                if (new1 != new2) { error = "Tsy mitovy ny teny miafina vaovao."; return@Button }
                busy = true; error = null
                scope.launch {
                    val r = vm.changePassword(old, new1)
                    busy = false
                    if (r == null) onDismiss() else error = r
                }
            }) { Text(if (busy) "Mandeha..." else "Hanova") }
        },
        dismissButton = { TextButton(onClick = { if (!busy) onDismiss() }) { Text("Aoka") } }
    )
}

/** Lisitry ny mpivavaka (fichier .txt, anarana tsirairay isaky ny andalana) */
@Composable
fun MembersDialog(vm: AppViewModel, onDismiss: () -> Unit) {
    val members by vm.members.collectAsState()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    try {
                        ctx.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    } catch (e: Exception) {
                        null
                    }
                }
                if (text == null) {
                    message = "Tsy azo vakiana ilay fichier."
                } else {
                    val names = text.removePrefix("\uFEFF").lines()
                        .map { it.replace(Regex("^\\s*\\d+\\s*[.)\\-:]*\\s*"), "").trim() }
                        .filter { it.isNotEmpty() }
                        .distinct()
                    if (names.isEmpty()) message = "Tsy nahita anarana ao amin'ilay fichier."
                    else {
                        vm.saveMembers(names)
                        message = "Voaray ny anarana ${names.size}."
                    }
                }
            }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Lisitry ny mpivavaka") },
        text = {
            Column {
                Text("Fichier .txt misy anarana iray isaky ny andalana. Hisy amin'ny fisafidianana anarana rehetra ao amin'ny app izany.", fontSize = 14.sp)
                Spacer(Modifier.height(8.dp))
                Text("Anarana voatahiry: ${members.size}", style = MaterialTheme.typography.titleMedium)
                message?.let { Text(it, color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.padding(top = 4.dp)) }
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.heightIn(max = 220.dp)) {
                    items(members.take(200)) { Text("• $it", fontSize = 14.sp) }
                }
                Spacer(Modifier.height(8.dp))
                Button(onClick = { picker.launch(arrayOf("*/*")) }) {
                    Icon(Icons.Filled.UploadFile, null); Spacer(Modifier.width(6.dp)); Text("Misafidy fichier")
                }
                if (members.isNotEmpty()) {
                    TextButton(onClick = { vm.saveMembers(emptyList()); message = "Voafafa ny lisitra." }) {
                        Text("Fafana ny lisitra", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Akatona") } }
    )
}

/** Rotation fixe isaky ny Sabata amin'ny volana (1..5) */
@Composable
fun RotationDialog(vm: AppViewModel, rot: Doc?, members: List<String>, deptNames: List<String>, onDismiss: () -> Unit) {
    val themes = remember { mutableStateListOf<String>().also { l -> for (i in 1..5) l.add(rot?.str("theme_$i").orEmpty().ifBlank { Schedule.DEFAULT_THEMES[i - 1] }) } }
    val depts = remember { List(5) { MultiState(rot?.list("dept_${it + 1}").orEmpty()) } }
    val deacons = remember { List(5) { MultiState(rot?.list("deacon_${it + 1}").orEmpty()) } }
    FullScreenForm(
        title = "Rotation fixe",
        onClose = onDismiss,
        onSave = {
            val m = mutableMapOf<String, Any?>()
            for (i in 1..5) {
                m["theme_$i"] = themes[i - 1].trim()
                m["dept_$i"] = depts[i - 1].all()
                m["deacon_$i"] = deacons[i - 1].all()
            }
            vm.save("settings", "rotations", m, "Voatahiry ny rotation")
            onDismiss()
        }
    ) {
        Text(
            "Ireto no mandeha ho azy ao amin'ny fandaharan'ny Sabata araka ny laharan'ny Sabata amin'ny volana. Rehefa ovainao eto dia miova ho azy ny fandaharana rehetra.",
            fontSize = 14.sp, color = MaterialTheme.colorScheme.outline
        )
        for (i in 1..5) {
            SectionTitle("Sabata faha-$i amin'ny volana")
            AppTextField("Lohahevitra Dimy minitra", themes[i - 1], { themes[i - 1] = it })
            MultiField("Sampana mandray anjara (Sabata hariva)", depts[i - 1], deptNames, placeholder = "Soraty eto ny sampana")
            MultiField("Diakona miasa (afaka maromaro)", deacons[i - 1], members)
        }
    }
}

/** Ny anaran'ny mpampiasa: soratana na misafidy avy amin'ny lisitry ny admin */
@Composable
fun NameDialog(current: String, members: List<String>, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(current) }
    val q = text.trim()
    val matches = (if (q.isEmpty()) members else members.filter { it.contains(q, ignoreCase = true) }).take(40)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ny anarako") },
        text = {
            Column {
                OutlinedTextField(
                    value = text, onValueChange = { text = it }, singleLine = true,
                    label = { Text("Anarana feno") }, modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (members.isEmpty()) "Soraty ny anaranao araka ny voasoratra ao amin'ny fandaharana."
                    else "Safidio ao amin'ny lisitra (tsindrio ny anaranao), na soraty fotsiny raha tsy ao.",
                    fontSize = 13.sp, color = MaterialTheme.colorScheme.outline
                )
                if (matches.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    LazyColumn(Modifier.heightIn(max = 240.dp)) {
                        items(matches) { n ->
                            Text(
                                n,
                                Modifier.fillMaxWidth().clickable { text = n }.padding(vertical = 11.dp, horizontal = 4.dp),
                                fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary
                            )
                            HorizontalDivider()
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = { onSave(text.trim()); onDismiss() }) { Text("Tehirizina") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Aoka") } }
    )
}
