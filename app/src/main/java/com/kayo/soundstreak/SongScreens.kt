package com.kayo.soundstreak

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class Song(val id: Long, val title: String, val text: String)

/** Songs Kayo pasted in. Kept in a file on the phone; the app ships no lyrics of its own. */
class SongStore(context: Context) {
    private val file = File(context.filesDir, "songs.json")

    fun load(): List<Song> {
        if (!file.exists()) return emptyList()
        val a = JSONArray(file.readText())
        return (0 until a.length()).map { a.getJSONObject(it).let { o -> Song(o.getLong("id"), o.getString("title"), o.getString("text")) } }
    }

    fun save(songs: List<Song>) {
        val a = JSONArray()
        songs.forEach { a.put(JSONObject().put("id", it.id).put("title", it.title).put("text", it.text)) }
        val tmp = File(file.parentFile, "songs.json.tmp")
        tmp.writeText(a.toString())
        tmp.renameTo(file)
    }
}

/** The dictionary loads once, off the main thread, the first time Songs opens. */
object Dicts {
    @Volatile private var dict: Dict? = null
    suspend fun get(context: Context): Dict = dict ?: withContext(Dispatchers.IO) { Dict.load(context.applicationContext) }.also { dict = it }
}

@Composable
fun SongsScreen(lookUp: (String) -> Unit, conjugate: (String) -> Unit) {
    val context = LocalContext.current
    val store = remember { SongStore(context) }
    val songs = remember { mutableStateListOf<Song>().apply { addAll(store.load()) } }
    var openId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editId by rememberSaveable { mutableStateOf<Long?>(null) } // 0 = a new song
    val dict by produceState<Dict?>(null) { value = Dicts.get(context) }

    fun put(song: Song) {
        val i = songs.indexOfFirst { it.id == song.id }
        if (i >= 0) songs[i] = song else songs.add(song)
        store.save(songs)
    }

    val editing = editId
    val open = songs.firstOrNull { it.id == openId }
    when {
        editing != null -> EditSong(
            song = songs.firstOrNull { it.id == editing },
            onSave = { t, x ->
                val song = Song(if (editing == 0L) System.currentTimeMillis() else editing, t, x)
                put(song); editId = null; openId = song.id
            },
            onDelete = { songs.removeAll { it.id == editing }; store.save(songs); editId = null; openId = null },
            onCancel = { editId = null },
        )
        open != null -> SongReader(open, dict, lookUp, conjugate, onBack = { openId = null }, onEdit = { editId = open.id })
        else -> SongList(songs, onOpen = { openId = it }, onAdd = { editId = 0L })
    }
}

@Composable
private fun SongList(songs: List<Song>, onOpen: (Long) -> Unit, onAdd: () -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Para("Paste in a song's lyrics from anywhere. The app splits them into words and puts the reading over each kanji. Tap any word for its meaning, and for a conjugated word, which form it is and what it came from.", Muted, 14)
                Para("Everything works offline: the dictionary is on the phone.", Muted, 14)
                Button(onClick = onAdd) { Text("Add a song") }
            }
        }
        items(songs, key = { it.id }) { s ->
            Panel(Modifier.clickable { onOpen(s.id) }) {
                Text(s.title.ifBlank { "Untitled" }, color = Ink, fontSize = 18.sp)
                Text(s.text.lineSequence().firstOrNull { it.isNotBlank() }?.take(40) ?: "", color = Muted, fontSize = 13.sp)
            }
        }
        item {
            Text("Dictionary: JMdict, by the Electronic Dictionary Research and Development Group (CC BY-SA 4.0). Common words only, so rare or poetic words may show without a reading.",
                color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 12.dp))
        }
    }
}

@Composable
private fun EditSong(song: Song?, onSave: (String, String) -> Unit, onDelete: () -> Unit, onCancel: () -> Unit) {
    BackHandler(onBack = onCancel)
    var title by rememberSaveable { mutableStateOf(song?.title ?: "") }
    var text by rememberSaveable { mutableStateOf(song?.text ?: "") }
    val colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Accent, unfocusedBorderColor = Line, cursorColor = Accent,
        focusedTextColor = Ink, unfocusedTextColor = Ink,
    )
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true,
            modifier = Modifier.fillMaxWidth(), colors = colors)
        OutlinedTextField(text, { text = it }, label = { Text("Lyrics (paste here)") },
            modifier = Modifier.fillMaxWidth().heightIn(min = 260.dp), colors = colors)
        Para("Pasting from a lyrics site works as is: readings in brackets after kanji, like 本気(マジ), go over the kanji, and singer tags like 【name】 or \"name:\" are dimmed. Rōmaji and English lines are dimmed too.", Muted, 13)
        Para("To fix a wrong reading, type the sung one in brackets right after the kanji. To split two words the app joined, put a space between them.", Muted, 13)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { onSave(title.trim(), text.trimEnd()) }, enabled = text.isNotBlank()) { Text("Save") }
            OutlinedButton(onClick = onCancel, border = BorderStroke(1.dp, Line)) { Text("Cancel", color = Muted) }
            if (song != null) OutlinedButton(onClick = onDelete, border = BorderStroke(1.dp, FitOdd)) { Text("Delete", color = FitOdd) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SongReader(song: Song, dict: Dict?, lookUp: (String) -> Unit, conjugate: (String) -> Unit, onBack: () -> Unit, onEdit: () -> Unit) {
    BackHandler(onBack = onBack)
    var furigana by rememberSaveable { mutableStateOf(true) }
    var picked by remember { mutableStateOf<Token?>(null) }
    val lines by produceState<List<List<Token>>?>(null, song.text, dict) {
        val d = dict ?: return@produceState
        value = withContext(Dispatchers.Default) { song.text.lines().map { d.readLine(it) } }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 220.dp),
        ) {
            item {
                Column(Modifier.padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(song.title.ifBlank { "Untitled" }, color = Ink, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = onBack, border = BorderStroke(1.dp, Line)) { Text("← Songs", color = Muted) }
                        FilterChip(selected = furigana, onClick = { furigana = !furigana }, label = { Text("Readings") }, colors = chipColors())
                        OutlinedButton(onClick = onEdit, border = BorderStroke(1.dp, Line)) { Text("Edit", color = Muted) }
                    }
                    if (lines == null) Para("Splitting into words…", Muted, 14)
                }
            }
            itemsIndexed(lines ?: emptyList()) { _, line ->
                if (line.isEmpty() || line.all { it.text.isBlank() }) Spacer(Modifier.height(18.dp))
                else FlowRow(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    line.forEach { t -> TokenView(t, furigana, t === picked) { picked = t } }
                }
            }
        }
        WordPanel(picked, lookUp, conjugate) { picked = null }
    }
}

@Composable
private fun TokenView(t: Token, furigana: Boolean, selected: Boolean, onTap: () -> Unit) {
    val hit = t.hit
    // Notes (【麻衣】) and lines in rōmaji or English are dimmed: there's nothing to read there.
    val dim = t.note || (hit == null && t.text.none { isKanji(it) || isKana(it) })
    val mod = if (hit == null) Modifier else Modifier
        .clickable(onClick = onTap)
        .background(if (selected) AccentDeep else Card, RoundedCornerShape(6.dp))
    Row(mod.padding(horizontal = 2.dp), verticalAlignment = Alignment.Bottom) {
        t.ruby.forEach { (text, ruby) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (furigana) Text(ruby ?: "", color = Accent, fontSize = 11.sp, lineHeight = 13.sp)
                Text(text, color = if (dim) Muted else Ink, fontSize = if (t.note) 15.sp else 22.sp, lineHeight = 30.sp)
            }
        }
    }
    if (hit != null) Spacer(Modifier.width(3.dp))
}

/** Slides up from the bottom with a tapped word's reading, form and meanings. */
@Composable
private fun WordPanel(token: Token?, lookUp: (String) -> Unit, conjugate: (String) -> Unit, close: () -> Unit) {
    val hit = token?.hit
    var last by remember { mutableStateOf<Token?>(null) }
    if (hit != null) last = token
    val h = last?.hit
    val sung = last?.sung
    AnimatedVisibility(hit != null, enter = fadeIn(), exit = fadeOut()) {
        Box(Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { close() })
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(hit != null && h != null, enter = slideInVertically { it }, exit = slideOutVertically { it }) {
            if (h == null) return@AnimatedVisibility
            Surface(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                color = Card,
                border = BorderStroke(1.dp, Line),
                shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
            ) {
                Column(
                    Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(h.surface, color = Ink, fontSize = 34.sp)
                        Spacer(Modifier.width(12.dp))
                        val reading = h.entry.readingOf(h.base)
                        if (reading != h.base) Text(reading, color = Accent, fontSize = 18.sp)
                    }
                    if (sung != null && sung != toHiragana(h.entry.readingOf(h.base)).take(sung.length)) {
                        Para("Sung as $sung here. The dictionary reading is ${h.entry.readingOf(h.base)}.", FitClose, 14)
                    }
                    if (h.steps.isNotEmpty()) {
                        Para("Dictionary form: ${h.base}", Ink, 15)
                        // "て-form" right before a contraction like ちゃう is part of it, not a step of its own.
                        val shown = h.steps.reversed().let { st -> st.filterIndexed { i, x -> !(x == "て-form" && st.getOrNull(i + 1)?.contains("→") == true) } }
                        Para("Form: " + shown.joinToString(" + "), FitClose, 14)
                    }
                    h.entries.forEachIndexed { i, e ->
                        Column {
                            val head = e.headword + (e.kanji.firstOrNull()?.let { "  " + it.second } ?: "")
                            if (h.entries.size > 1) Text(if (i == 0) head else "or: $head", color = if (i == 0) Accent else Muted, fontSize = 14.sp)
                            Para(e.meaning, if (i == 0) Ink else Muted, if (i == 0) 15 else 13)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { conjugate(h.base) }, border = BorderStroke(1.dp, Line)) { Text("All forms", color = Accent) }
                        OutlinedButton(onClick = { lookUp(h.base) }, border = BorderStroke(1.dp, Line)) { Text("Jisho", color = Accent) }
                        OutlinedButton(onClick = close, border = BorderStroke(1.dp, Line)) { Text("Close", color = Muted) }
                    }
                }
            }
        }
    }
}
