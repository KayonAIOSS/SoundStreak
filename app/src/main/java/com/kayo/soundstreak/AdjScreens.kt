package com.kayo.soundstreak

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
private fun PairRow(form: String, i: String, na: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(form, color = Muted, fontSize = 14.sp, modifier = Modifier.width(78.dp))
        Text(i, color = Ink, fontSize = 17.sp, modifier = Modifier.weight(1f))
        Text(na, color = Ink, fontSize = 17.sp, modifier = Modifier.weight(1f))
    }
}

// ---------------------------------------------------------------- Rule

@Composable
fun AdjRuleScreen() {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Para("Two kinds of adjective, two rules. Know which kind it is and every form follows.", Muted, 14)
        Panel {
            Heading("い-adjectives conjugate themselves")
            Para("Drop the final い and add the ending:")
            Text("高い → 高 + くない / かった / くて / く / ければ", color = Ink, fontSize = 17.sp)
            Para("く is the hub: くない (not), くて (and), く (-ly), くなかった (wasn't). The past is かった.")
            Para("Only the plain い form takes です: 高いです. The past is 高かったです, never 高いでした. That's the classic mistake.", FitClose, 14)
        }
        Panel {
            Heading("な-adjectives act like nouns")
            Para("They never change. Everything goes on だ / です after them, exactly as with a noun:")
            Text("静か + です / じゃない / だった / でした", color = Ink, fontSize = 17.sp)
            Para("Before a noun they take な, which is where the name comes from: 静かな部屋 = a quiet room.")
        }
        Panel {
            Heading("Side by side")
            PairRow("", "高い (high)", "静か (quiet)")
            PairRow("not", "高くない", "静かじゃない")
            PairRow("was", "高かった", "静かだった")
            PairRow("wasn't", "高くなかった", "静かじゃなかった")
            PairRow("polite", "高いです", "静かです")
            PairRow("pol. past", "高かったです", "静かでした")
            PairRow("+ noun", "高い山", "静かな部屋")
            PairRow("and…", "高くて", "静かで")
            PairRow("-ly", "高く", "静かに")
            PairRow("if", "高ければ", "静かなら")
            PairRow("looks", "高そう", "静かそう")
        }
        Panel {
            Heading("You already know half of this")
            Para("ない and たい forms are い-adjectives too, so they follow the い rule:")
            Text("書かない → 書かなかった, 書かなくて", color = Ink, fontSize = 17.sp)
            Text("書きたい → 書きたくない, 書きたかった", color = Ink, fontSize = 17.sp)
        }
        Panel {
            Heading("Traps")
            Para("いい is irregular: every form except いい itself uses よ. よくない, よかった, よくて, よければ, and よさそう (with an extra さ). Words ending in いい do the same: かっこいい → かっこよかった.")
            Para("Some な-adjectives end in an い sound: きれい, 嫌い, 有名. They're still な: きれいじゃない, never きれくない.")
        }
        Spacer(Modifier.height(8.dp))
    }
}

// ---------------------------------------------------------------- Forms

@Composable
fun AdjFormsScreen(known: Set<AForm>, toggle: (AForm) -> Unit) {
    var picked by rememberSaveable { mutableIntStateOf(0) }
    val a = ADJECTIVES[picked]
    val order = remember { AForm.entries.sortedBy { it !in known } }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(ADJECTIVES) { i, adj ->
                    FilterChip(selected = i == picked, onClick = { picked = i },
                        label = { Text(adj.kanji, fontSize = 16.sp) }, colors = chipColors())
                }
            }
        }
        item {
            Panel(border = Accent) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(a.kanji, color = Ink, fontSize = 30.sp)
                    Spacer(Modifier.width(10.dp))
                    if (a.kanji != a.reading) Text(a.reading, color = Accent, fontSize = 18.sp)
                    Spacer(Modifier.width(10.dp))
                    Text(a.meaning, color = Muted, fontSize = 15.sp)
                }
                Text(
                    when (a.type) {
                        AType.I -> "い-adjective"; AType.NA -> "な-adjective"; AType.II -> "い-adjective, irregular (いい)"
                    },
                    color = Muted, fontSize = 14.sp,
                )
                if (a.note.isNotEmpty()) Para(a.note, FitClose, 14)
            }
        }
        item {
            Para("Forms you know come first. Mark one \"know it\" when it feels easy. Build asks about every form; the ones marked new come with a hint.", Muted, 13)
        }
        items(order) { f ->
            val w = AdjConj.of(a, f)
            Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(f.label, color = Accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(110.dp))
                    Text(f.english, color = Muted, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    KnowChip(f in known) { toggle(f) }
                }
                Text(w.kanji, color = Ink, fontSize = 22.sp)
                if (w.kanji != w.kana) Text(w.kana, color = Muted, fontSize = 14.sp)
                Text(AdjConj.explain(a, f), color = Muted, fontSize = 13.sp)
                Text(f.use, color = FitClose, fontSize = 13.sp)
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

// ---------------------------------------------------------------- Build

class AdjQuizState {
    var adj by mutableStateOf<Adj?>(null)
    var onlyKnown by mutableStateOf(false)
    var form by mutableStateOf(AForm.NEG)
    var options by mutableStateOf<List<Word>>(emptyList())
    var picked by mutableStateOf<Word?>(null)
    var right by mutableIntStateOf(0)
    var total by mutableIntStateOf(0)

    fun next(known: Set<AForm>) {
        val forms = if (onlyKnown && known.isNotEmpty()) known.toList() else AForm.entries.toList()
        var a: Adj
        var f: AForm
        do {
            a = ADJECTIVES.random(); f = forms.random()
        } while (a == adj && f == form)
        val answer = AdjConj.of(a, f)
        val opts = linkedSetOf(answer)
        AdjConj.mistakes(a, f).take(2).forEach { opts += it }
        for (other in AForm.entries.shuffled()) {
            if (opts.size >= 4) break
            opts += AdjConj.of(a, other)
        }
        adj = a; form = f; options = opts.toList().shuffled(); picked = null
    }
}

@Composable
fun AdjBuildScreen(st: AdjQuizState, known: Set<AForm>) {
    if (st.adj == null) st.next(known)
    val a = st.adj ?: return
    val answer = AdjConj.of(a, st.form)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FilterChip(selected = st.onlyKnown, onClick = { st.onlyKnown = !st.onlyKnown; st.next(known) },
            label = { Text("Only ones I know") }, colors = chipColors())
        Row(verticalAlignment = Alignment.Bottom) {
            Text(a.kanji, color = Ink, fontSize = 48.sp)
            if (a.kanji != a.reading) {
                Spacer(Modifier.width(12.dp))
                Text(a.reading, color = Muted, fontSize = 18.sp, modifier = Modifier.padding(bottom = 8.dp))
            }
        }
        Para("\"${a.meaning}\"  →  ${st.form.english}", Ink, 17)
        if (st.picked == null && st.form !in known) Panel(border = FitClose) {
            Text("New form", color = FitClose, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Para(st.form.use, Ink, 14)
        }

        st.options.forEach { w ->
            val isRight = w == answer
            val bg = when {
                st.picked == null -> Card
                isRight -> FitSame
                w == st.picked -> FitOdd
                else -> Card
            }
            val fg = if (st.picked != null && (isRight || w == st.picked)) Black else Ink
            Surface(
                shape = RoundedCornerShape(12.dp), color = bg, border = BorderStroke(1.dp, Line),
                modifier = Modifier.fillMaxWidth().clickable(enabled = st.picked == null) {
                    st.picked = w; st.total++; if (isRight) st.right++
                },
            ) {
                Column(Modifier.padding(vertical = 10.dp, horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(w.kanji, color = fg, fontSize = 24.sp)
                    if (w.kanji != w.kana) Text(w.kana, color = fg.copy(alpha = 0.7f), fontSize = 14.sp)
                }
            }
        }

        if (st.picked != null) {
            Panel(border = Accent) {
                Text(answer.label, color = Ink, fontSize = 18.sp)
                Para(AdjConj.explain(a, st.form), Ink, 15)
                Para(st.form.use, Muted, 14)
                if (a.note.isNotEmpty()) Para(a.note, FitClose, 14)
            }
        }
        Text("${st.right} / ${st.total} this visit", color = Muted, fontSize = 13.sp)
        Button(onClick = { st.next(known) }, colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Black)) {
            Text("Next →", fontSize = 16.sp)
        }
        Spacer(Modifier.height(8.dp))
    }
}
