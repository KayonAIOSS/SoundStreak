package com.kayo.soundstreak

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

internal val cardShape = RoundedCornerShape(14.dp)

@Composable
internal fun Panel(modifier: Modifier = Modifier, border: Color = Line, content: @Composable () -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = cardShape,
        color = Card,
        border = BorderStroke(1.dp, border),
    ) { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { content() } }
}

@Composable
internal fun Para(text: String, color: Color = Ink, size: Int = 15) =
    Text(text, color = color, fontSize = size.sp, lineHeight = (size * 1.45).sp)

@Composable
internal fun Heading(text: String) =
    Text(text, color = Accent, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)

// ---------------------------------------------------------------- The rule

@Composable
fun RuleScreen() {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Para("Learn a rule, not a list. No daily streaks: open it whenever you feel like it.", Muted, 14)

        Panel {
            Heading("Two parts, one job each")
            Para("Most kanji are two parts glued together: one part hints at the meaning, and the other gives the sound.")
            Text("青 セイ  →  清 晴 精 静 請  →  all セイ", color = Ink, fontSize = 20.sp, modifier = Modifier.padding(vertical = 6.dp))
            Para("The sound part stays the same; the meaning part changes. 氵 water → 清 \"pure\", 日 sun → 晴 \"clear weather\", 米 rice → 精 \"refined\".")
            Para("Know one family and you can read kanji you've never seen. In the other direction, 氵 + 青 means \"something about water, pronounced セイ\".")
        }

        Panel {
            Heading("Two kinds of reading")
            Para("Most kanji have two kinds of reading:")
            Para("音読み on'yomi (the \"sound reading\"): the Chinese-derived pronunciation. Mostly used when the kanji sits inside a compound word of two or more kanji. Dictionaries write it in katakana.")
            Para("訓読み kun'yomi (the \"meaning reading\"): the native Japanese word that the kanji was borrowed to write. Mostly used when the kanji stands alone or is followed by hiragana. Dictionaries write it in hiragana.")
            Text("青  on: セイ   kun: あお", color = Ink, fontSize = 18.sp, modifier = Modifier.padding(top = 4.dp))
            Para("青 あお / 青い あおい = blue (alone)  ·  青年 せいねん = young person (compound)", Muted, 14)
            Text("赤  on: セキ   kun: あか", color = Ink, fontSize = 18.sp, modifier = Modifier.padding(top = 4.dp))
            Para("赤 あか / 赤い あかい = red (alone)  ·  赤道 せきどう = the equator (compound)", Muted, 14)
            Para("Rule of thumb: alone or with a hiragana tail → kun; inside a compound → on. It's a strong habit, not a law; some words break it.")
            Para("Sound parts predict the on'yomi only. The kun'yomi is a separate Japanese word, so nothing in the kanji's shape predicts it.")
        }

        Panel {
            Heading("The small print")
            Para("Sounds drift a little over time. Expect voicing (ホ→ボ, カ→ガ, シ→ジ) and small vowel changes. Those count as close.")
            Para("Some families split into two or more consistent sounds. Learn each branch as a second rule.")
            Para("A few members just break the rule. They're marked so you know not to trust the guess there.")
        }

        Panel {
            Heading("Colours")
            Legend(Fit.SAME, "same as the family sound")
            Legend(Fit.CLOSE, "close (voiced or shifted)")
            Legend(Fit.BRANCH, "branch (a second regular sound)")
            Legend(Fit.ODD, "odd one out")
        }

        Panel {
            Heading("How to use it")
            Para("Skim a few families, then go to Guess. It shows a kanji, you find the sound part and guess. Mark a family \"got it\" once it feels obvious; the next unmarked one gets an outline, so coming back after weeks costs nothing.")
            Para("Tap any kanji to look it up in Jisho. Every reading here was checked against KANJIDIC, the kanji dictionary Jisho's kanji pages use.")
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun Legend(fit: Fit, text: String) = Row(verticalAlignment = Alignment.CenterVertically) {
    Surface(Modifier.size(10.dp), shape = CircleShape, color = fit.color()) {}
    Spacer(Modifier.width(10.dp))
    Text(text, color = Ink, fontSize = 15.sp)
}

// ---------------------------------------------------------------- Families

@Composable
private fun FamilyBody(f: Family, lookUp: (String) -> Unit) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            f.base,
            color = Ink,
            fontSize = if (f.baseIsText) 15.sp else 40.sp,
            modifier = if (f.baseIsText) Modifier else Modifier.clickable { lookUp(f.base) },
        )
        Spacer(Modifier.width(10.dp))
        Text(f.sound, color = Accent, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.width(8.dp))
        Text(f.meaning, color = Muted, fontSize = 14.sp, modifier = Modifier.padding(bottom = 2.dp))
    }
    if (f.note.isNotEmpty()) Text(f.note, color = Muted, fontSize = 13.sp)
    Spacer(Modifier.height(2.dp))
    f.members.forEach { m ->
        Row(
            Modifier.fillMaxWidth().clickable { lookUp(m.kanji) }.padding(vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(m.kanji, color = Ink, fontSize = 24.sp, modifier = Modifier.width(36.dp))
            Text(m.reading, color = m.fit.color(), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(64.dp))
            Text(m.meaning, color = Muted, fontSize = 14.sp)
        }
    }
}

@Composable
fun FamiliesScreen(data: KanjiData, got: Set<String>, toggle: (Family) -> Unit, lookUp: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var hideGot by rememberSaveable { mutableStateOf(false) }
    val next = data.families.firstOrNull { it.base !in got }
    val q = query.trim().lowercase()
    val shown = data.families.filter { f ->
        (!hideGot || f.base !in got) && (q.isEmpty() ||
            (f.base + f.sound + f.meaning + f.members.joinToString(" ") { it.kanji + it.reading + it.meaning })
                .lowercase().contains(q))
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search kanji, reading or meaning", color = Muted) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Accent, unfocusedBorderColor = Line, cursorColor = Accent,
                        focusedTextColor = Ink, unfocusedTextColor = Ink,
                    ),
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val i = shown.indexOfFirst { it.base !in got }
                            if (i >= 0) scope.launch { listState.animateScrollToItem(i + 1) }
                        },
                        border = BorderStroke(1.dp, Line),
                    ) { Text("Next unmarked", color = Accent) }
                    FilterChip(
                        selected = hideGot,
                        onClick = { hideGot = !hideGot },
                        label = { Text("Hide got it") },
                        colors = chipColors(),
                    )
                }
                Text("${got.size} / ${data.families.size} families marked  ·  tap a kanji for Jisho", color = Muted, fontSize = 13.sp)
            }
        }
        items(shown, key = { it.id }) { f ->
            val isGot = f.base in got
            Panel(
                modifier = Modifier,
                border = if (f == next) Accent else Line,
            ) {
                Box(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(end = 78.dp).alpha(if (isGot) 0.55f else 1f)) {
                        FamilyBody(f, lookUp)
                    }
                    GotButton(isGot, { toggle(f) }, Modifier.align(Alignment.TopEnd))
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun GotButton(isGot: Boolean, onClick: () -> Unit, modifier: Modifier) {
    if (isGot) {
        Button(
            onClick = onClick, modifier = modifier,
            colors = ButtonDefaults.buttonColors(containerColor = AccentDeep, contentColor = Accent),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        ) { Text("✓ got it", fontSize = 13.sp) }
    } else {
        OutlinedButton(
            onClick = onClick, modifier = modifier, border = BorderStroke(1.dp, Line),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        ) { Text("got it?", fontSize = 13.sp, color = Muted) }
    }
}

@Composable
internal fun chipColors() = FilterChipDefaults.filterChipColors(
    containerColor = Black, labelColor = Muted,
    selectedContainerColor = AccentDeep, selectedLabelColor = Accent,
)

// ---------------------------------------------------------------- Quiz

internal data class Question(val family: Family, val member: Member, val options: List<String>)

private fun makeQuestion(data: KanjiData, got: Set<String>, onlyGot: Boolean, noBranch: Boolean, previous: Member?): Question? {
    val pool = data.families
        .filter { !onlyGot || got.isEmpty() || it.base in got }
        .flatMap { f -> f.members.filter { it.fit != Fit.ODD && !(noBranch && it.fit == Fit.BRANCH) }.map { f to it } }
    if (pool.isEmpty()) return null
    val candidates = if (pool.size > 1) pool.filter { it.second != previous } else pool
    val (f, m) = candidates.random()
    val opts = linkedSetOf(m.reading)
    if (f.sound != m.reading) opts += f.sound // the family's own sound is the tempting wrong answer
    for (r in data.allReadings.shuffled()) {
        if (opts.size >= 4) break
        opts += r
    }
    return Question(f, m, opts.shuffled())
}

/** Lives above the tabs, so a half-answered question survives a trip to another screen. */
class KanjiQuizState {
    var onlyGot by mutableStateOf(false)
    var noBranch by mutableStateOf(false)
    internal var question by mutableStateOf<Question?>(null)
    var picked by mutableStateOf<String?>(null)
    var right by mutableIntStateOf(0)
    var total by mutableIntStateOf(0)
    var showParts by mutableStateOf(false)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuizScreen(data: KanjiData, got: Set<String>, lookUp: (String) -> Unit, st: KanjiQuizState) {
    fun next() {
        st.question = makeQuestion(data, got, st.onlyGot, st.noBranch, st.question?.member)
        st.picked = null
        st.showParts = false
    }
    if (st.question == null) next()

    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = st.onlyGot, onClick = { st.onlyGot = !st.onlyGot; next() },
                label = { Text("Only families I've marked") }, colors = chipColors())
            FilterChip(selected = st.noBranch, onClick = { st.noBranch = !st.noBranch; next() },
                label = { Text("Skip branches") }, colors = chipColors())
        }
        val q = st.question
        if (q == null) {
            Para("Nothing to ask with these settings.", Muted)
            return@Column
        }
        Text(q.member.kanji, color = Ink, fontSize = 120.sp, modifier = Modifier.clickable { st.showParts = true })
        Para("means \"${q.member.meaning}\". Which part gives the sound?", Muted, 15)
        Text("Tap the kanji to see its parts", color = Muted, fontSize = 12.sp)

        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            q.options.forEach { r ->
                val isRight = r == q.member.reading
                val bg = when {
                    st.picked == null -> Card
                    isRight -> FitSame
                    r == st.picked -> FitOdd
                    else -> Card
                }
                val fg = if (st.picked != null && (isRight || r == st.picked)) Black else Ink
                Surface(
                    shape = RoundedCornerShape(12.dp), color = bg, border = BorderStroke(1.dp, Line),
                    modifier = Modifier.widthIn(min = 130.dp).clickable(enabled = st.picked == null) {
                        st.picked = r; st.total++; if (isRight) st.right++
                    },
                ) { Text(r, color = fg, fontSize = 24.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 12.dp)) }
            }
        }

        if (st.picked != null) {
            val why = when (q.member.fit) {
                Fit.SAME -> "matches the family sound exactly."
                Fit.CLOSE -> "is a close shift of the family sound."
                Fit.BRANCH -> "is one of this family's regular second sounds."
                Fit.ODD -> "breaks the rule."
            }
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(color = Ink)) { append("${q.member.kanji} = sound part ${q.family.base} (${q.family.sound}); ") }
                    withStyle(SpanStyle(color = q.member.fit.color(), fontWeight = FontWeight.SemiBold)) { append(q.member.reading) }
                    withStyle(SpanStyle(color = Ink)) { append(" $why") }
                },
                fontSize = 15.sp, lineHeight = 22.sp, modifier = Modifier.fillMaxWidth(),
            )
            Panel(border = Accent) { FamilyBody(q.family, lookUp) }
        }
        Text("${st.right} / ${st.total} this visit", color = Muted, fontSize = 13.sp)
        Button(
            onClick = { next() },
            colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Black),
        ) { Text("Next →", fontSize = 16.sp) }
        Spacer(Modifier.height(8.dp))
    }
    st.question?.let { q -> PartsDrawer(st.showParts, q.member, { st.showParts = false }, lookUp) }
    }
}

/**
 * Slides in from the left and names each part of a kanji. It deliberately doesn't say which part
 * gives the sound and which the meaning: working that out is the quiz.
 */
@Composable
private fun PartsDrawer(open: Boolean, m: Member, close: () -> Unit, lookUp: (String) -> Unit) {
    AnimatedVisibility(open, enter = fadeIn(), exit = fadeOut()) {
        Box(
            Modifier.fillMaxSize().background(Black.copy(alpha = 0.6f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { close() },
        )
    }
    AnimatedVisibility(open, enter = slideInHorizontally { -it }, exit = slideOutHorizontally { -it }) {
        Surface(
            modifier = Modifier.fillMaxHeight().fillMaxWidth(0.72f)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
            color = Card,
            border = BorderStroke(1.dp, Line),
            shape = RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp),
        ) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(m.kanji, color = Ink, fontSize = 64.sp)
                Text("Parts", color = Accent, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                if (m.parts.isEmpty()) Para("No breakdown for this one.", Muted, 14)
                m.parts.forEach { p ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(p.glyph, color = Ink, fontSize = 36.sp, modifier = Modifier.widthIn(min = 52.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(p.name, color = Muted, fontSize = 15.sp)
                    }
                }
                Spacer(Modifier.height(4.dp))
                OutlinedButton(onClick = { lookUp(m.kanji) }, border = BorderStroke(1.dp, Line)) {
                    Text("Look up in Jisho", color = Accent)
                }
                OutlinedButton(onClick = close, border = BorderStroke(1.dp, Line)) { Text("Close", color = Muted) }
            }
        }
    }
}

// ---------------------------------------------------------------- Meaning parts

@Composable
fun PartsScreen(data: KanjiData, lookUp: (String) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(160.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Para("The other half of a kanji: the part that hints at the meaning. These are categories, not stories; you don't need to picture anything.", Muted, 14)
        }
        items(data.meaningParts) { p ->
            Row(
                Modifier.border(1.dp, Line, RoundedCornerShape(10.dp)).padding(horizontal = 12.dp, vertical = 8.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(p.glyph, color = Ink, fontSize = 24.sp, modifier = Modifier.widthIn(min = 40.dp))
                Spacer(Modifier.width(8.dp))
                Text(p.meaning, color = Muted, fontSize = 14.sp)
            }
        }
    }
}

// ---------------------------------------------------------------- Words

/** Kanji working together: common words built from the kanji in the families. Tap one for Jisho. */
@Composable
fun WordsScreen(data: KanjiData, lookUp: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val q = query.trim().lowercase()
    val shown = if (q.isEmpty()) data.compounds
        else data.compounds.filter { (it.word + it.reading + it.meaning).lowercase().contains(q) }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(160.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Para("Kanji in pairs. Inside a word like these, kanji mostly use their sound reading, so the families help here. Tap a word for Jisho.", Muted, 14)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search word, reading or meaning", color = Muted) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Accent, unfocusedBorderColor = Line, cursorColor = Accent,
                        focusedTextColor = Ink, unfocusedTextColor = Ink,
                    ),
                )
                Text("${shown.size} words", color = Muted, fontSize = 13.sp)
            }
        }
        items(shown) { c ->
            Column(
                Modifier.border(1.dp, Line, RoundedCornerShape(10.dp)).clickable { lookUp(c.word) }
                    .padding(horizontal = 12.dp, vertical = 8.dp).fillMaxWidth(),
            ) {
                Text(c.word, color = Ink, fontSize = 24.sp)
                Text(c.reading, color = Accent, fontSize = 14.sp)
                Text(c.meaning, color = Muted, fontSize = 13.sp)
            }
        }
    }
}
