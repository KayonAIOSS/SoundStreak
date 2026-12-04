package com.kayo.soundstreak

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A cell is "kana romaji"; an empty string is a blank cell. */
private val BASIC = listOf(
    "あ a,い i,う u,え e,お o", "か ka,き ki,く ku,け ke,こ ko", "さ sa,し shi,す su,せ se,そ so",
    "た ta,ち chi,つ tsu,て te,と to", "な na,に ni,ぬ nu,ね ne,の no", "は ha,ひ hi,ふ fu,へ he,ほ ho",
    "ま ma,み mi,む mu,め me,も mo", "や ya,,ゆ yu,,よ yo", "ら ra,り ri,る ru,れ re,ろ ro",
    "わ wa,,,,を wo", "ん n,,,,",
)
private val VOICED = listOf(
    "が ga,ぎ gi,ぐ gu,げ ge,ご go", "ざ za,じ ji,ず zu,ぜ ze,ぞ zo", "だ da,ぢ ji,づ zu,で de,ど do",
    "ば ba,び bi,ぶ bu,べ be,ぼ bo", "ぱ pa,ぴ pi,ぷ pu,ぺ pe,ぽ po",
)
private val COMBOS = listOf(
    "きゃ kya,きゅ kyu,きょ kyo", "しゃ sha,しゅ shu,しょ sho", "ちゃ cha,ちゅ chu,ちょ cho",
    "にゃ nya,にゅ nyu,にょ nyo", "ひゃ hya,ひゅ hyu,ひょ hyo", "みゃ mya,みゅ myu,みょ myo",
    "りゃ rya,りゅ ryu,りょ ryo", "ぎゃ gya,ぎゅ gyu,ぎょ gyo", "じゃ ja,じゅ ju,じょ jo",
    "びゃ bya,びゅ byu,びょ byo", "ぴゃ pya,ぴゅ pyu,ぴょ pyo",
)
private val KATA_EXTRA = listOf(
    "ファ fa,フィ fi,フェ fe,フォ fo", "ティ ti,ディ di,トゥ tu,ドゥ du", "ウィ wi,ウェ we,ウォ wo,ヴ vu",
    "シェ she,ジェ je,チェ che,ツァ tsa",
)

/** Hiragana → katakana is a fixed offset in Unicode, so one table serves both scripts. */
private fun toKata(s: String) = buildString {
    for (c in s) append(if (c in 'ぁ'..'ゖ') c + 0x60 else c)
}

private class Lookalike(val glyphs: String, val lines: List<String>)

private val KATA_LOOKALIKES = listOf(
    Lookalike("シ  ツ", listOf(
        "シ shi: dots stacked down the left side; the long stroke rises from bottom-left to the right.",
        "ツ tsu: dots side by side along the top; the long stroke falls from the top-right down to the left.",
    )),
    Lookalike("ン  ソ", listOf(
        "The same rule with one dot.",
        "ン n: dot on the left; the long stroke rises.",
        "ソ so: dot on top; the long stroke falls.",
    )),
    Lookalike("ノ", listOf("ノ no: one falling stroke and no dot at all.")),
    Lookalike("Rule of thumb", listOf(
        "Dots on the left with a rising stroke: シ, ン (they \"lie down\").",
        "Dots on top with a falling stroke: ツ, ソ (they \"stand up\").",
    )),
    Lookalike("ウ  ワ  フ", listOf(
        "ウ u: a short tick on top, then the ワ shape under it.",
        "ワ wa: a short left side plus the hook, no tick.",
        "フ fu: just the hook; no left side, no tick.",
    )),
    Lookalike("ク  ケ  タ", listOf(
        "ク ku: two strokes, a short one and a hook.",
        "タ ta: ク with an extra short stroke inside.",
        "ケ ke: a short slanted stroke, a flat line running right from it, and a long stroke falling from the middle of that line.",
    )),
    Lookalike("コ  ユ", listOf(
        "コ ko: the bottom line stops at the corner.",
        "ユ yu: the bottom line runs on past the side.",
    )),
    Lookalike("ス  ヌ", listOf("ヌ nu is ス su with one more stroke crossing the long one.")),
)

private val HIRA_LOOKALIKES = listOf(
    Lookalike("ぬ  め", listOf("ぬ nu ends in a small loop; め me doesn't.")),
    Lookalike("ね  れ  わ", listOf(
        "Same left part; the endings differ.",
        "ね ne ends in a loop; れ re ends with an outward kick; わ wa ends in a curve.",
    )),
    Lookalike("る  ろ", listOf("る ru ends in a loop; ろ ro doesn't.")),
    Lookalike("は  ほ", listOf("ほ ho has one more horizontal line at the top of the right side.")),
    Lookalike("さ  ち  き", listOf(
        "さ sa and ち chi bulge in opposite directions: さ's bottom curve bulges left, ち's bulges right.",
        "き ki is さ with a second horizontal line.",
    )),
)

private sealed interface KanaItem
private class Title(val text: String, val note: String = "") : KanaItem
private class GridRow(val cells: List<String>, val columns: Int) : KanaItem
private class Alikes(val list: List<Lookalike>) : KanaItem

private fun rows(src: List<String>, kata: Boolean, columns: Int) =
    src.map { r -> GridRow(r.split(",").map { if (kata) toKata(it) else it }, columns) }

private fun items(kata: Boolean): List<KanaItem> = buildList {
    if (kata) add(Alikes(KATA_LOOKALIKES))
    add(Title("Basic"))
    addAll(rows(BASIC, kata, 5))
    add(Title("゛ and ゜", "゛ voices a sound (k→g, s→z, t→d, h→b); ゜ turns h into p."))
    addAll(rows(VOICED, kata, 5))
    add(Title("Combinations", "An i-row kana plus a small ゃ ゅ ょ."))
    addAll(rows(COMBOS, kata, 3))
    if (kata) {
        add(Title("Katakana only", "For foreign sounds. ー makes a vowel long: コーヒー kōhī."))
        addAll(rows(KATA_EXTRA, false, 4))
    } else {
        add(Title("Small っ", "Doubles the next consonant: きって kitte."))
        add(Alikes(HIRA_LOOKALIKES))
    }
}

@Composable
fun KanaScreen(katakana: Boolean) {
    val list = items(katakana)
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(list) { item ->
            when (item) {
                is Title -> Column(Modifier.padding(top = 10.dp)) {
                    Heading(item.text)
                    if (item.note.isNotEmpty()) Para(item.note, Muted, 14)
                }
                is GridRow -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (i in 0 until item.columns) {
                        val cell = item.cells.getOrElse(i) { "" }
                        KanaCell(cell, Modifier.weight(1f))
                    }
                }
                is Alikes -> Panel(border = Accent) {
                    Heading("Look-alikes")
                    item.list.forEach { a ->
                        Spacer(Modifier.height(4.dp))
                        Text(a.glyphs, color = Ink, fontSize = if (a.glyphs.length > 8) 16.sp else 30.sp)
                        a.lines.forEach { Para(it, Ink, 14) }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun KanaCell(cell: String, modifier: Modifier) {
    if (cell.isBlank()) {
        Spacer(modifier.height(64.dp))
        return
    }
    val (kana, romaji) = cell.split(" ").let { it[0] to it.getOrElse(1) { "" } }
    Surface(modifier = modifier, shape = RoundedCornerShape(10.dp), color = Card, border = BorderStroke(1.dp, Line)) {
        Column(Modifier.padding(vertical = 6.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(kana, color = Ink, fontSize = 26.sp, textAlign = TextAlign.Center)
            Text(romaji, color = Muted, fontSize = 12.sp)
        }
    }
}
