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
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
private fun Mono(text: String, color: Color = Ink, size: Int = 18) =
    Text(text, color = color, fontSize = size.sp, lineHeight = (size * 1.4).sp)

@Composable
private fun RuleRow(left: String, right: String, example: String = "") {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(left, color = Ink, fontSize = 18.sp, modifier = Modifier.width(96.dp))
        Text(right, color = Accent, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(92.dp))
        Text(example, color = Muted, fontSize = 15.sp)
    }
}

@Composable
private fun BuiltRow(ending: String, english: String, example: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(ending, color = Accent, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(140.dp))
        Column {
            Text(example, color = Ink, fontSize = 17.sp)
            Text(english, color = Muted, fontSize = 14.sp)
        }
    }
}

// ---------------------------------------------------------------- Stems

@Composable
fun StemsScreen() {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Para("Almost every form is a stem plus an ending. Learn which ending goes on which stem, and the forms build themselves.", Muted, 14)
        Panel {
            Heading("Why \"five-step\" and \"one-step\"")
            Para("A godan (五段, five-step) verb has five stems, one for each vowel row of the kana chart. Swap the last kana along its column:")
            Mono("書く:  か  き  く  け  こ", size = 20)
            Mono("話す:  さ  し  す  せ  そ", size = 20)
            Mono("買う:  わ  い  う  え  お", size = 20)
            Para("う-verbs use わ instead of あ (買わない, never 買あない).", Muted, 14)
            Para("An ichidan (一段, one-step) verb has one stem: drop る. 食べる → 食べ, every time. It just takes slightly different endings.")
        }
        StemCard("a-stem", "書か", "食べ", listOf("ない  not", "なかった  didn't", "れる / られる  passive", "せる / させる  make / let"))
        StemCard("i-stem", "書き", "食べ", listOf("ます / ません / ました  polite", "たい  want to", "ながら  while", "(the ます form minus ます)"))
        StemCard("u (dictionary)", "書く", "食べる", listOf("the plain form itself"))
        StemCard("e-stem", "書け", "食べ", listOf("ば / れば  if", "る / られる  can (potential)", "the bare e-stem / ろ  command"))
        StemCard("o-stem", "書こ", "食べ", listOf("う / よう  let's (volitional)"))
        Panel {
            Heading("たい is a stack of two rules")
            Para("i-stem + たい = want to: 書きたい, 食べたい, したい, 来たい（きたい）.")
            Para("Then たい behaves like an い-adjective and takes the same endings (see Adjectives):")
            Mono("書きたくない        don't want to", size = 16)
            Mono("書きたかった        wanted to", size = 16)
            Mono("書きたくなかった  didn't want to", size = 16)
        }
        Panel {
            Heading("Godan or ichidan?")
            Para("Ichidan verbs always end in -iる or -eる (食べる, 見る). Anything else (く, す, む, う…) is godan.")
            Para("But some -iる/-eる verbs are godan anyway: 帰る, 走る, 入る, 知る, 切る, 要る… If you know the ます form, it tells you: ichidan drops る (食べます), godan uses the i-row (帰ります).")
        }
        Panel {
            Heading("The two irregulars")
            Para("する: し / さ / す / せ.  しない, します, される, させる, すれば, しよう, しろ; \"can\" is できる.")
            Para("来る keeps its kanji; the kana under it changes: こ (来ない, 来られる, 来させる, 来よう, 来い), き (来ます, 来て, 来た, 来たい), く (来る, 来れば).")
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun StemCard(name: String, godan: String, ichidan: String, uses: List<String>) = Panel {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(name, color = Accent, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(130.dp))
        Text("$godan  ·  $ichidan", color = Ink, fontSize = 20.sp)
    }
    uses.forEach { Para("→ $it", Ink, 15) }
}

// ---------------------------------------------------------------- て / た

@Composable
fun TeTaScreen() {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Para("て and た follow exactly the same rule; た is just て with the last kana swapped (て→た, で→だ). Learn one, get both.", Muted, 14)
        Panel {
            Heading("Godan: the last kana decides")
            RuleRow("う つ る", "って", "買って  待って  帰って")
            RuleRow("む ぶ ぬ", "んで", "飲んで  遊んで  死んで")
            RuleRow("く", "いて", "書いて  聞いて")
            RuleRow("ぐ", "いで", "泳いで  急いで")
            RuleRow("す", "して", "話して  貸して")
        }
        Panel {
            Heading("Two shortcuts")
            Para("で or て? The ending is で exactly when the verb ends in a voiced or nasal sound: ぐ, む, ぶ, ぬ. Everything else gets て.")
            Para("The kana before it groups the same way: う/つ/る → っ, む/ぶ/ぬ → ん, く/ぐ → い, す → し.")
        }
        Panel {
            Heading("Everything else")
            RuleRow("ichidan", "る → て", "食べて  見て")
            RuleRow("する", "して", "勉強して")
            RuleRow("来る", "来て", "（きて）")
            RuleRow("行く", "行って", "the only godan exception")
        }
        Panel {
            Heading("Built on て / た")
            BuiltRow("ている", "is doing", "書いている")
            BuiltRow("てください", "please do", "書いてください")
            BuiltRow("てもいい", "may do", "書いてもいい")
            BuiltRow("ても", "even if", "書いても")
            BuiltRow("たら", "if / when", "書いたら")
            BuiltRow("たり", "doing things like", "書いたり")
            BuiltRow("たことがある", "have done", "書いたことがある")
        }
        Spacer(Modifier.height(8.dp))
    }
}

// ---------------------------------------------------------------- Forms

/** Tap to mark a form as known (it joins the Build quiz) or as new. */
@Composable
internal fun KnowChip(known: Boolean, onClick: () -> Unit) = FilterChip(
    selected = known,
    onClick = onClick,
    label = { Text(if (known) "✓ know it" else "new", fontSize = 13.sp) },
    colors = chipColors(),
)

@Composable
fun FormsScreen(known: Set<Form>, toggle: (Form) -> Unit) {
    // Known forms first, then the rest in learning order. The order is fixed while you're here,
    // so marking a form doesn't make the list jump under your finger.
    val order = remember { Form.entries.sortedBy { it !in known } }
    var picked by rememberSaveable { mutableIntStateOf(0) }
    val v = VERBS[picked]
    val chips = rememberLazyListState()
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            LazyRow(state = chips, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(VERBS) { i, verb ->
                    FilterChip(
                        selected = i == picked,
                        onClick = { picked = i },
                        label = { Text(verb.kanji, fontSize = 16.sp) },
                        colors = chipColors(),
                    )
                }
            }
        }
        item {
            Panel(border = Accent) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(v.kanji, color = Ink, fontSize = 30.sp)
                    Spacer(Modifier.width(10.dp))
                    Text(v.reading, color = Accent, fontSize = 18.sp)
                    Spacer(Modifier.width(10.dp))
                    Text(v.meaning, color = Muted, fontSize = 15.sp)
                }
                Text(
                    when (v.type) {
                        VType.GODAN -> "godan (five-step)"; VType.ICHIDAN -> "ichidan (one-step)"
                        VType.SURU -> "irregular: する"; VType.KURU -> "irregular: 来る"
                    },
                    color = Muted, fontSize = 14.sp,
                )
                if (v.note.isNotEmpty()) Para(v.note, FitClose, 14)
            }
        }
        item {
            Para("Forms you know come first. Mark one \"know it\" when it feels easy. Build asks about every form; the ones marked new come with a hint.", Muted, 13)
        }
        items(order) { f ->
            val w = Conj.of(v, f)
            Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(f.label, color = Accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(100.dp))
                    Text(f.english, color = Muted, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    KnowChip(f in known) { toggle(f) }
                }
                Text(w.kanji, color = Ink, fontSize = 22.sp)
                if (w.kanji != w.kana) Text(w.kana, color = Muted, fontSize = 14.sp)
                Text(Conj.explain(v, f), color = Muted, fontSize = 13.sp)
                Text(f.use, color = FitClose, fontSize = 13.sp)
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

// ---------------------------------------------------------------- Build

class VerbQuizState {
    var teOnly by mutableStateOf(false)
    var onlyKnown by mutableStateOf(false)
    var verb by mutableStateOf<Verb?>(null)
    var form by mutableStateOf(Form.POLITE)
    var options by mutableStateOf<List<Word>>(emptyList())
    var picked by mutableStateOf<Word?>(null)
    var right by mutableIntStateOf(0)
    var total by mutableIntStateOf(0)

    fun next(known: Set<Form>) {
        val forms = when {
            teOnly -> listOf(Form.TE, Form.TA, Form.TEIRU, Form.TARA)
            onlyKnown && known.isNotEmpty() -> known.toList()
            else -> Form.entries.toList()
        }
        var v: Verb
        var f: Form
        do {
            v = VERBS.random(); f = forms.random()
        } while (v == verb && f == form && (forms.size > 1 || VERBS.size > 1))
        val answer = Conj.of(v, f)
        val opts = linkedSetOf(answer)
        Conj.mistakes(v, f).take(2).forEach { opts += it }
        for (other in Form.entries.shuffled()) {
            if (opts.size >= 4) break
            opts += Conj.of(v, other)
        }
        verb = v; form = f; options = opts.toList().shuffled(); picked = null
    }
}

@Composable
fun BuildScreen(st: VerbQuizState, known: Set<Form>) {
    if (st.verb == null) st.next(known)
    val v = st.verb ?: return
    val answer = Conj.of(v, st.form)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = st.teOnly, onClick = { st.teOnly = !st.teOnly; st.next(known) },
                label = { Text("Only て / た") }, colors = chipColors())
            FilterChip(selected = st.onlyKnown, onClick = { st.onlyKnown = !st.onlyKnown; st.next(known) },
                label = { Text("Only ones I know") }, colors = chipColors())
        }
        Row(verticalAlignment = Alignment.Bottom) {
            Text(v.kanji, color = Ink, fontSize = 48.sp)
            Spacer(Modifier.width(12.dp))
            Text(v.reading, color = Muted, fontSize = 18.sp, modifier = Modifier.padding(bottom = 8.dp))
        }
        Para("\"${v.meaning}\"  +  ${st.form.english}", Ink, 17)
        // The ending stays hidden until you answer; otherwise it gives the answer away.
        Text(if (st.picked == null) "?" else st.form.label, color = Accent, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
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
                Para(Conj.explain(v, st.form), Ink, 15)
                Para(st.form.use, Muted, 14)
                if (v.note.isNotEmpty()) Para(v.note, FitClose, 14)
            }
        }
        Text("${st.right} / ${st.total} this visit", color = Muted, fontSize = 13.sp)
        Button(onClick = { st.next(known) }, colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Black)) {
            Text("Next →", fontSize = 16.sp)
        }
        Spacer(Modifier.height(8.dp))
    }
}
