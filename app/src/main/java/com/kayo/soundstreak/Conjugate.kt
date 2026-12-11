package com.kayo.soundstreak

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Puts a reading over each kanji run of a written form: 来なかった + こなかった → 来(こ)なかった. */
fun alignRuby(text: String, reading: String): List<Pair<String, String?>> {
    if (text.none(::isKanji)) return listOf(text to null)
    val runs = mutableListOf<String>()
    for (ch in text) if (runs.isNotEmpty() && isKanji(runs.last().last()) == isKanji(ch)) runs[runs.size - 1] += ch else runs.add(ch.toString())
    val pattern = runs.joinToString("") { if (isKanji(it[0])) "(.+?)" else Regex.escape(toHiragana(it)) }
    val m = Regex("^$pattern$").find(toHiragana(reading)) ?: return listOf(text to reading)
    var g = 1
    return runs.map { if (isKanji(it[0])) it to m.groupValues[g++] else it to null }
}

enum class Kind(val label: String) {
    GODAN("godan verb (う-verb)"),
    ICHIDAN("ichidan verb (る-verb)"),
    SURU("する verb"),
    KURU("来る, irregular"),
    I_ADJ("い-adjective"),
    NA_ADJ("な-adjective"),
    NOUN("noun"),
}

/** One way to read what was typed: a dictionary word and how it conjugates. */
class Choice(val entry: DictEntry, val word: Word, val kind: Kind)

/** One line of the table: the form's name, the form itself, and how it was built. */
class ConjRow(val label: String, val english: String, val word: Word, val how: String)

/** What the search box found: the readings to choose from, and a note when a conjugated form was typed. */
class Found(val choices: List<Choice>, val typed: String?)

/**
 * Conjugates any dictionary word. The rules are the ones the Verbs and Adjectives sections teach
 * ([Conj], [AdjConj]); the dictionary only says which rules a word follows.
 */
object Conjugator {

    fun find(dict: Dict, input: String): Found {
        val text = input.trim().replace(" ", "").replace("　", "")
        if (text.isEmpty()) return Found(emptyList(), null)
        val out = mutableListOf<Choice>()
        var typed: String? = null
        // 勉強する: a noun that takes する.
        if (text.length > 2 && text.endsWith("する")) {
            val head = text.dropLast(2)
            for (e in dict.entriesFor(head).filter { "vs" in it.tags }) out += choice(e, head, Kind.SURU, plusSuru = true)
        }
        var entries = dict.entriesFor(text)
        var form = text
        if (entries.isEmpty() && out.isEmpty()) {
            // Maybe a conjugated form: 甘やかさない → 甘やかす.
            val hit = dict.lookup(text)
            if (hit != null) {
                entries = hit.entries
                form = hit.base
                if (hit.steps.isNotEmpty()) {
                    val shown = hit.steps.reversed().let { st -> st.filterIndexed { i, x -> !(x == "て-form" && st.getOrNull(i + 1)?.contains("→") == true) } }
                    typed = "$text is ${hit.base} + ${shown.joinToString(" + ")}"
                }
            }
        }
        // Typed in kana, several words can match (はなす: 放す, 離す, 話す). The dictionary has no word
        // frequencies, so the one with the most senses, usually the everyday one, goes first.
        if (form.none(::isKanji)) entries = entries.sortedByDescending { it.meaning.split(" / ").size }
        for (e in entries) {
            val t = e.tags
            when {
                "v1" in t || "v1-s" in t -> out += choice(e, form, Kind.ICHIDAN)
                "vk" in t -> out += choice(e, form, Kind.KURU)
                "vs-i" in t || "vs-s" in t -> out += choice(e, form, Kind.SURU)
                t.any { it.startsWith("v5") } -> out += choice(e, form, Kind.GODAN)
                "adj-i" in t || "adj-ix" in t -> out += choice(e, form, Kind.I_ADJ)
            }
            if ("adj-na" in t) out += choice(e, form, Kind.NA_ADJ)
            if ("vs" in t && out.none { it.entry === e && it.kind == Kind.SURU }) out += choice(e, form, Kind.SURU, plusSuru = true)
            if (out.none { it.entry === e }) out += choice(e, form, Kind.NOUN)
        }
        return Found(out.distinctBy { it.word.kanji + it.kind }.take(8), typed)
    }

    /** The spelling to show: the one typed if it has kanji, else the word's usual kanji spelling (話す for はなす). */
    private fun choice(e: DictEntry, form: String, kind: Kind, plusSuru: Boolean = false): Choice {
        val hasKanji = form.any(::isKanji)
        val word = when {
            hasKanji -> Word(form, e.readingOf(form))
            e.kanji.isNotEmpty() && !e.usuallyKana -> Word(e.headword, e.readingOf(e.headword))
            else -> Word(form, toHiragana(form))
        }
        return Choice(e, if (plusSuru) word + "する" else word, kind)
    }

    fun rows(c: Choice): List<ConjRow> = when (c.kind) {
        Kind.GODAN, Kind.ICHIDAN, Kind.SURU, Kind.KURU -> verbRows(c)
        Kind.I_ADJ -> {
            val ii = c.word.kana.endsWith("いい")
            val a = Adj(c.word.kanji, c.word.kana, "", if (ii) AType.II else AType.I)
            AForm.entries.map { f -> ConjRow(f.label, f.english, AdjConj.of(a, f), AdjConj.explain(a, f)) }
        }
        Kind.NA_ADJ -> {
            val a = Adj(c.word.kanji, c.word.kana, "", AType.NA)
            AForm.entries.map { f -> ConjRow(f.label, f.english, AdjConj.of(a, f), AdjConj.explain(a, f)) }
        }
        Kind.NOUN -> {
            // A noun doesn't change; だ after it does, the same way as after a な-adjective.
            val a = Adj(c.word.kanji, c.word.kana, "", AType.NA)
            val skip = setOf(AForm.NOUN_MOD, AForm.ADVERB, AForm.SOU)
            AForm.entries.filter { it !in skip }.map { f -> ConjRow(f.label, f.english, AdjConj.of(a, f), AdjConj.explain(a, f).replace("な-adjective + です, like a noun", "noun + です")) } +
                ConjRow("before a noun", "a ___ thing", Word(c.word.kanji, c.word.kana) + "の〜", "a noun takes の before another noun: 日本の歌")
        }
    }

    private fun verbRows(c: Choice): List<ConjRow> {
        val t = c.entry.tags
        val type = when (c.kind) {
            Kind.GODAN -> VType.GODAN; Kind.ICHIDAN -> VType.ICHIDAN; Kind.KURU -> VType.KURU; else -> VType.SURU
        }
        val v = Verb(c.word.kanji, c.word.kana, "", type, likeIku = "v5k-s" in t)
        val head = Word(c.word.kanji.dropLast(1), c.word.kana.dropLast(1)) // the word without its last kana
        val out = mutableListOf<ConjRow>()
        for (f in Form.entries) {
            var w = Conj.of(v, f)
            var how = Conj.explain(v, f)
            when {
                // ある: "not" is just ない.
                "v5r-i" in t && (f == Form.NEG || f == Form.PAST_NEG) -> {
                    w = if (f == Form.NEG) Word("ない", "ない") else Word("なかった", "なかった")
                    how = "ある is irregular here: its \"not\" is simply ない"
                }
                // いらっしゃる, くださる, おっしゃる: the ます-stem ends in い.
                "v5aru" in t && f in setOf(Form.POLITE, Form.POLITE_NEG, Form.POLITE_PAST, Form.IMPERATIVE) -> {
                    w = head + ("い" + if (f == Form.IMPERATIVE) "" else f.label)
                    how = "polite verbs like くださる use い, not り: ${head.kanji}い" + if (f == Form.IMPERATIVE) " is the (polite) command" else ""
                }
                // 問う: て-form 問うて.
                "v5u-s" in t && f in setOf(Form.TE, Form.TA, Form.TEIRU, Form.TARA) -> {
                    w = Word(c.word.kanji, c.word.kana) + when (f) { Form.TE -> "て"; Form.TA -> "た"; Form.TEIRU -> "ている"; else -> "たら" }
                    how = "old-style verb: keeps う before て/た"
                }
                // 愛する: also takes さ for "not", passive and causative.
                "vs-s" in t && f in setOf(Form.NEG, Form.PAST_NEG, Form.POTENTIAL) -> {
                    val stem = Word(c.word.kanji.removeSuffix("する"), c.word.kana.removeSuffix("する"))
                    w = stem + when (f) { Form.NEG -> "さない"; Form.PAST_NEG -> "さなかった"; else -> "せる" }
                    how = "one-kanji する verbs (愛する) use さ / せ here, like a す-verb"
                }
            }
            out += ConjRow(f.label, f.english, w, how)
            if (f == Form.NEG) out += ConjRow("ないで", "please don't / without ~ing", w + "で",
                "ない form + で. Add ください for \"please don't\": ${w.kanji}でください")
            if (f == Form.TE) out += ConjRow("てください", "please do", w + "ください", "て-form + ください")
        }
        return out
    }
}

// ---------------------------------------------------------------- Screen

/** Text with its reading in small letters over each kanji run. */
@Composable
internal fun RubyText(pieces: List<Pair<String, String?>>, furigana: Boolean, size: Int = 22) {
    Row(verticalAlignment = Alignment.Bottom) {
        pieces.forEach { (text, ruby) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (furigana) Text(ruby ?: "", color = Accent, fontSize = (size / 2).sp, lineHeight = (size / 2 + 2).sp)
                Text(text, color = Ink, fontSize = size.sp, lineHeight = (size * 1.35).sp)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConjugateScreen(lookUp: (String) -> Unit, query: String, onQuery: (String) -> Unit) {
    val context = LocalContext.current
    val dict by produceState<Dict?>(null) { value = Dicts.get(context) }
    var pick by rememberSaveable { mutableIntStateOf(0) }
    var furigana by rememberSaveable { mutableStateOf(true) }
    val found = remember(dict, query) { dict?.let { Conjugator.find(it, query) } }
    val chosen = found?.choices?.getOrNull(pick) ?: found?.choices?.firstOrNull()
    val rows = remember(chosen) { chosen?.let { Conjugator.rows(it) } ?: emptyList() }
    val colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Accent, unfocusedBorderColor = Line, cursorColor = Accent,
        focusedTextColor = Ink, unfocusedTextColor = Ink,
    )

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Para("Type any verb or adjective, in kanji or kana, and see every form at once with readings. A conjugated form works too: type 甘やかさない and it finds 甘やかす.", Muted, 14)
                OutlinedTextField(query, { onQuery(it); pick = 0 }, label = { Text("Verb, adjective or noun") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(), colors = colors)
                FilterChip(selected = furigana, onClick = { furigana = !furigana }, label = { Text("Readings") }, colors = chipColors())
                when {
                    dict == null -> Para("Loading the dictionary…", Muted, 14)
                    query.isNotBlank() && found?.choices.isNullOrEmpty() ->
                        Para("Not found. The dictionary has common words only. Try the dictionary form (話す, not 話した), or check the spelling.", Muted, 14)
                }
                found?.typed?.let { Para(it, FitClose, 14) }
                val choices = found?.choices ?: emptyList()
                if (choices.size > 1) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    choices.forEachIndexed { i, c ->
                        FilterChip(selected = c === chosen, onClick = { pick = i }, colors = chipColors(), label = {
                            Text("${c.word.kanji}${if (c.word.kanji != c.word.kana) "（${c.word.kana}）" else ""} · ${c.kind.label}")
                        })
                    }
                }
            }
        }
        if (chosen != null) {
            item {
                Panel(border = Accent) {
                    RubyText(alignRuby(chosen.word.kanji, chosen.word.kana), furigana, 34)
                    Para(chosen.kind.label, FitClose, 14)
                    Para(chosen.entry.meaning, Ink, 14)
                    OutlinedButton(onClick = { lookUp(chosen.word.kanji) }, border = BorderStroke(1.dp, Line)) { Text("Look up in Jisho", color = Accent) }
                }
            }
            items(rows) { r ->
                Panel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(r.label, color = Accent, fontSize = 14.sp, modifier = Modifier.padding(end = 8.dp))
                        Text(r.english, color = Muted, fontSize = 13.sp)
                    }
                    RubyText(alignRuby(r.word.kanji, r.word.kana), furigana)
                    Para(r.how, Muted, 12)
                }
            }
        }
    }
}
