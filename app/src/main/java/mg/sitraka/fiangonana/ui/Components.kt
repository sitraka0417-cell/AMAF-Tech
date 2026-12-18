@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package mg.sitraka.fiangonana.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

// ---------------------------------------------------------------- 3D cards
@Composable
fun Card3D(
    modifier: Modifier = Modifier,
    colors: List<Color>,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.95f else 1f, label = "scale")
    val tilt by animateFloatAsState(if (pressed) 7f else 0f, label = "tilt")
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationX = tilt
                cameraDistance = 14f * density
            }
            .shadow(14.dp, shape, ambientColor = colors.last(), spotColor = colors.last())
            .clip(shape)
            .background(Brush.linearGradient(colors))
            .border(1.2.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.6f), Color.Transparent)), shape)
            .clickable(interactionSource = source, indication = null, onClick = onClick)
    ) {
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = 0.24f),
                        0.5f to Color.Transparent,
                        1.0f to Color.Transparent
                    )
                )
        )
        content()
    }
}

/** Carte menu mamirapiratra miaraka amin'ny onja volamena sy chevron (araka ny maquette) */
@Composable
fun MenuCard(
    title: String, icon: ImageVector, colors: List<Color>, badge: Int,
    modifier: Modifier = Modifier, onClick: () -> Unit
) {
    Card3D(modifier, colors, onClick) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val fill = Path().apply {
                moveTo(0f, h * 0.78f)
                cubicTo(w * 0.30f, h * 1.02f, w * 0.62f, h * 0.60f, w, h * 0.80f)
                lineTo(w, h); lineTo(0f, h); close()
            }
            drawPath(fill, Brush.horizontalGradient(listOf(Color(0x33FFFFFF), Color(0x11FFFFFF))))
            val gold = Path().apply {
                moveTo(0f, h * 0.80f)
                cubicTo(w * 0.30f, h * 1.04f, w * 0.62f, h * 0.62f, w, h * 0.82f)
            }
            drawPath(gold, Brush.horizontalGradient(listOf(Pal.Gold, Pal.GoldLight, Pal.Gold)), style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
        }
        Column(Modifier.fillMaxSize().padding(start = 14.dp, end = 12.dp, top = 12.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(34.dp))
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier.size(26.dp).background(Color.White.copy(alpha = 0.28f), CircleShape),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Filled.KeyboardArrowRight, null, tint = Color.White, modifier = Modifier.size(19.dp)) }
            }
            Spacer(Modifier.weight(1f))
            Text(
                title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                lineHeight = 19.sp, maxLines = 2
            )
        }
        CountBadge(badge, Modifier.align(Alignment.TopEnd).padding(top = 2.dp, end = 40.dp))
    }
}

@Composable
fun CountBadge(count: Int, modifier: Modifier = Modifier) {
    if (count <= 0) return
    Box(
        modifier
            .defaultMinSize(minWidth = 24.dp, minHeight = 24.dp)
            .background(Color(0xFFE5242B), CircleShape)
            .border(2.dp, Color.White, CircleShape)
            .padding(horizontal = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            if (count > 99) "99+" else count.toString(),
            color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun NewPill() {
    Text(
        "Vaovao", color = Color(0xFF3A2A00), fontSize = 12.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier
            .background(Brush.horizontalGradient(listOf(Pal.GoldLight, Pal.Gold)), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 3.dp)
    )
}

/** Carte pro: glossy, tsipika volamena eo ankavia, aloka malefaka */
@Composable
fun ItemCard(
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val dark = isDark()
    val shape = RoundedCornerShape(24.dp)
    val base = if (dark) listOf(Color(0xFF1C2C5A), Color(0xFF14213F)) else listOf(Color.White, Color(0xFFE9F1FF))
    val hi = if (dark) listOf(Color(0xFF4A3A12), Color(0xFF2B2310)) else listOf(Color(0xFFFFF6D8), Color(0xFFFFE8A6))
    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Box(
        modifier
            .fillMaxWidth()
            .shadow(10.dp, shape, ambientColor = Pal.Navy, spotColor = Pal.Navy)
            .clip(shape)
            .background(Brush.verticalGradient(if (highlight) hi else base))
            .border(
                1.dp,
                Brush.verticalGradient(listOf(Color.White.copy(alpha = if (dark) 0.22f else 0.95f), Color(0x22FFFFFF))),
                shape
            )
            .then(clickMod)
    ) {
        Box(Modifier.matchParentSize()) {
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .width(5.dp)
                    .background(Brush.verticalGradient(listOf(Pal.GoldLight, Pal.Gold, Pal.GoldLight)))
            )
        }
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            Column(Modifier.padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 16.dp), content = content)
        }
    }
}

@Composable
fun IconBubble(icon: ImageVector, color: Color = Pal.Royal, size: Int = 46) {
    Box(
        Modifier
            .size(size.dp)
            .shadow(4.dp, CircleShape)
            .background(Brush.verticalGradient(listOf(color.copy(alpha = 0.85f), color)), CircleShape),
        contentAlignment = Alignment.Center
    ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size((size * 0.55f).dp)) }
}

@Composable
fun EmptyState(icon: ImageVector, text: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, null, Modifier.size(72.dp), tint = MaterialTheme.colorScheme.outline)
        Spacer(Modifier.height(12.dp))
        Text(text, color = MaterialTheme.colorScheme.outline, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
fun AdminActions(onEdit: () -> Unit, onDelete: () -> Unit) {
    Row {
        IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, "Hanova", tint = MaterialTheme.colorScheme.primary) }
        IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, "Hamafa", tint = MaterialTheme.colorScheme.error) }
    }
}

@Composable
fun ConfirmDialog(text: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hamafa?") },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = { onConfirm(); onDismiss() }) { Text("Eny, fafao", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Tsia") } }
    )
}

// ---------------------------------------------------------------- Forms
@Composable
fun FullScreenForm(
    title: String,
    onClose: () -> Unit,
    onSave: () -> Unit,
    saveEnabled: Boolean = true,
    saveLabel: String = "Tehirizina",
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            ScreenBackground {
                Column(Modifier.fillMaxSize()) {
                    ProTopBar(
                        title = title,
                        navigation = { IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Hiala", tint = Color.White) } },
                        actions = {
                            Button(onClick = onSave, enabled = saveEnabled, modifier = Modifier.padding(end = 8.dp)) { Text(saveLabel) }
                        }
                    )
                    Column(
                        Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 90.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        content = content
                    )
                }
            }
        }
    }
}

@Composable
fun AppTextField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    OutlinedTextField(
        value = value, onValueChange = onChange,
        label = { Text(label) },
        singleLine = singleLine, minLines = minLines,
        keyboardOptions = keyboardOptions,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp)
    )
}

/** Fisafidianana anarana avy amin'ny lisitry ny admin (karohy) */
@Composable
fun PickerDialog(title: String, options: List<String>, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    var q by remember { mutableStateOf("") }
    val filtered = options.filter { it.contains(q, ignoreCase = true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = q, onValueChange = { q = it }, singleLine = true,
                    label = { Text("Karohy") }, modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.heightIn(max = 320.dp)) {
                    items(filtered) { n ->
                        Text(
                            n,
                            Modifier.fillMaxWidth().clickable { onPick(n) }.padding(vertical = 12.dp, horizontal = 4.dp),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Akatona") } }
    )
}

/** Anarana tokana: soratana na misafidy avy amin'ny lisitra */
@Composable
fun NameField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    members: List<String>,
    modifier: Modifier = Modifier
) {
    var open by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value, onValueChange = onChange,
            label = { Text(label) }, singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            trailingIcon = {
                if (members.isNotEmpty()) {
                    IconButton(onClick = { open = true }) { Icon(Icons.Filled.Search, "Misafidy anarana") }
                }
            }
        )
        val q = value.trim()
        if (q.length >= 2) {
            members.filter { it.contains(q, ignoreCase = true) && !it.equals(q, ignoreCase = true) }.take(4).forEach { s ->
                Text(
                    s,
                    Modifier.fillMaxWidth().clickable { onChange(s) }.padding(horizontal = 14.dp, vertical = 10.dp),
                    color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
    if (open) PickerDialog("Misafidiana anarana", members, { onChange(it); open = false }) { open = false }
}

/** Fanjakana: lisitra anarana + soratra mbola tsy nampidirina */
class MultiState(initial: List<String> = emptyList()) {
    val items = mutableStateListOf<String>().also { it.addAll(initial) }
    var draft by mutableStateOf("")

    fun commit() {
        val d = draft.trim()
        if (d.isNotEmpty() && d !in items) items.add(d)
        draft = ""
    }

    fun all(): List<String> {
        val d = draft.trim()
        return if (d.isNotEmpty() && d !in items) items.toList() + d else items.toList()
    }
}

@Composable
fun rememberMulti(initial: List<String> = emptyList()): MultiState = remember { MultiState(initial) }

/** Fanovana anarana iray: soratana na misafidy avy amin'ny lisitra */
@Composable
fun NameEditDialog(
    title: String, current: String, suggestions: List<String>,
    onSave: (String) -> Unit, onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf(current) }
    val q = text.trim()
    val matches = (if (q.isEmpty()) suggestions else suggestions.filter { it.contains(q, ignoreCase = true) }).take(40)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = text, onValueChange = { text = it }, singleLine = true,
                    label = { Text("Anarana") }, modifier = Modifier.fillMaxWidth()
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

/**
 * Anarana: [single]=true => olona iray ihany (miafina ny fampidirana rehefa misy anarana, misy crayon hanovana);
 * false => maromaro. Azo atao ny misafidy avy amin'ny lisitra na manoratra tanana.
 */
@Composable
fun MultiField(
    label: String,
    state: MultiState,
    suggestions: List<String>,
    modifier: Modifier = Modifier,
    placeholder: String = "Soraty eto ny anarana",
    single: Boolean = false
) {
    var picker by remember { mutableStateOf(false) }
    var editIndex by remember { mutableStateOf(-1) }
    Column(modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        state.items.forEachIndexed { i, v ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
                    .padding(start = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(v, Modifier.weight(1f), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                IconButton(onClick = { editIndex = i }) {
                    Icon(Icons.Filled.Edit, "Hanova", Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = { state.items.removeAt(i) }) {
                    Icon(Icons.Filled.Close, "Esory", Modifier.size(20.dp), tint = MaterialTheme.colorScheme.error)
                }
            }
        }
        if (!(single && state.items.isNotEmpty())) {
            OutlinedTextField(
                value = state.draft, onValueChange = { state.draft = it },
                singleLine = true, placeholder = { Text(placeholder) },
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { state.commit() }),
                trailingIcon = {
                    Row {
                        if (suggestions.isNotEmpty()) {
                            IconButton(onClick = { picker = true }) { Icon(Icons.Filled.Search, "Misafidy avy amin'ny lisitra") }
                        }
                        IconButton(onClick = { state.commit() }, enabled = state.draft.isNotBlank()) { Icon(Icons.Filled.Add, "Ampiana") }
                    }
                }
            )
            val q = state.draft.trim()
            if (q.isNotEmpty()) {
                suggestions.filter { it.contains(q, ignoreCase = true) && it !in state.items }.take(5).forEach { s ->
                    Text(
                        s,
                        Modifier.fillMaxWidth().clickable { state.draft = s; state.commit() }.padding(horizontal = 14.dp, vertical = 10.dp),
                        color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
    if (picker) {
        PickerDialog(label, suggestions, { state.draft = it; state.commit(); picker = false }) { picker = false }
    }
    if (editIndex in state.items.indices) {
        NameEditDialog(label, state.items[editIndex], suggestions, { v ->
            val i = editIndex
            if (i in state.items.indices) {
                if (v.isBlank()) state.items.removeAt(i) else state.items[i] = v
            }
        }) { editIndex = -1 }
    }
}

@Composable
fun SpinnerField(label: String, options: List<String>, selected: String, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = selected, onValueChange = {}, readOnly = true,
            label = { Text(label) },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, null) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )
        Box(Modifier.matchParentSize().clickable { open = true })
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { o ->
                DropdownMenuItem(text = { Text(o) }, onClick = { onSelect(o); open = false })
            }
        }
    }
}

@Composable
fun DateField(label: String, value: String, onChange: (String) -> Unit) {
    var show by remember { mutableStateOf(false) }
    val shown = remember(value) {
        runCatching { mg.sitraka.fiangonana.util.MG.full(LocalDate.parse(value)) }.getOrDefault(value)
    }
    Box(Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = shown, onValueChange = {}, readOnly = true,
            label = { Text(label) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )
        Box(Modifier.matchParentSize().clickable { show = true })
    }
    if (show) {
        val initial = runCatching { LocalDate.parse(value) }.getOrDefault(LocalDate.now())
            .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val state = rememberDatePickerState(initialSelectedDateMillis = initial)
        DatePickerDialog(
            onDismissRequest = { show = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        onChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString())
                    }
                    show = false
                }) { Text("Eny") }
            },
            dismissButton = { TextButton(onClick = { show = false }) { Text("Aoka") } }
        ) { DatePicker(state = state) }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text, modifier = modifier.padding(top = 8.dp),
        style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary
    )
}

@Composable
fun BorderedChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) c.primary else c.surface,
        border = BorderStroke(1.dp, if (selected) Pal.Gold else c.outline),
        shadowElevation = if (selected) 6.dp else 1.dp,
        modifier = Modifier.padding(end = 8.dp)
    ) {
        Text(
            text, Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            color = if (selected) c.onPrimary else c.onSurface, fontWeight = FontWeight.SemiBold
        )
    }
}

/** Icône vrai (WhatsApp, Facebook, Gmail, Téléphone) */
@Composable
fun BrandImage(res: Int, modifier: Modifier = Modifier, size: Int = 40) {
    Image(painterResource(res), null, modifier.size(size.dp))
}

@Composable
fun VSpace(h: Int) = Spacer(Modifier.height(h.dp))

@Composable
fun HSpace(w: Int) = Spacer(Modifier.width(w.dp))
