package com.kayo.soundstreak

import android.content.Context

/** Word types the conjugation rules care about (a bit mask). */
object WT {
    const val V1 = 1      // ichidan: 食べる
    const val V5 = 2      // godan: 書く
    const val VK = 4      // 来る
    const val VS = 8      // する
    const val ADJ = 16    // i-adjective, and anything that ends like one (ない, たい)
    const val END = 32    // a form that ends a word (past, て-form...)
    const val TE = 64     // a bare て-form left by てる / ちゃう
    const val ANY = -1

    fun of(tags: List<String>): Int {
        var m = 0
        for (t in tags) m = m or when {
            t == "v1" || t == "v1-s" -> V1
            t == "vk" -> VK
            t == "vs-i" || t == "vs-s" || t == "vz" -> VS
            t == "adj-i" || t == "adj-ix" -> ADJ
            t.startsWith("v5") -> V5
            else -> 0
        }
        return m
    }
}

class DictEntry(
    val kanji: List<Pair<String, String>>, // form to its reading
    val kana: List<String>,
    val types: Int,
    val usuallyKana: Boolean,
    val meaning: String,
    /** JMdict part-of-speech tags kept by tools/build_dict.py: v5k, v1, adj-i, adj-na, vs... */
    val tags: Set<String> = emptySet(),
) {
    fun readingOf(form: String): String = kanji.firstOrNull { it.first == form }?.second ?: kana.first()
    val headword: String get() = kanji.firstOrNull()?.first ?: kana.first()
}

/** A word found in the text: what was written, the dictionary form it came from, and how it got there. */
class Hit(val surface: String, val base: String, val steps: List<String>, val entries: List<DictEntry>, val weak: Boolean = false) {
    val entry get() = entries.first()
}

/**
 * One piece of a line: plain text, or a word with a reading over each kanji run.
 * [sung] is a reading the lyrics gave in brackets, like 本気(マジ); [note] marks a tag like 【麻衣】 that isn't sung.
 */
class Token(val text: String, val hit: Hit?, val ruby: List<Pair<String, String?>>, val sung: String? = null, val note: Boolean = false)

fun isKanji(c: Char) = c in '一'..'鿿' || c in '㐀'..'䶿' || c == '々' || c == 'ヶ'
fun isKana(c: Char) = c in '぀'..'ヿ' || c == 'ー'
fun toHiragana(s: String) = buildString {
    for (c in s) append(if (c in 'ァ'..'ヶ') c - 0x60 else c)
}

/** Undoes conjugation, step by step, the way a learner would: 食べさせられた → 食べさせられる → 食べさせる → 食べる. */
object Deinflect {
    private class Rule(val from: String, val to: String, val inM: Int, val outM: Int, val name: String)

    private val rules: List<Rule> = buildList {
        fun r(from: String, to: String, inM: Int, outM: Int, name: String) = add(Rule(from, to, inM, outM, name))
        val endish = WT.END or WT.TE

        // Godan: dictionary ending, then its あ い え お stems and its て / た forms.
        val godan = listOf(
            listOf("う", "わ", "い", "え", "お", "って", "った"),
            listOf("く", "か", "き", "け", "こ", "いて", "いた"),
            listOf("ぐ", "が", "ぎ", "げ", "ご", "いで", "いだ"),
            listOf("す", "さ", "し", "せ", "そ", "して", "した"),
            listOf("つ", "た", "ち", "て", "と", "って", "った"),
            listOf("ぬ", "な", "に", "ね", "の", "んで", "んだ"),
            listOf("ぶ", "ば", "び", "べ", "ぼ", "んで", "んだ"),
            listOf("む", "ま", "み", "め", "も", "んで", "んだ"),
            listOf("る", "ら", "り", "れ", "ろ", "って", "った"),
        )
        // 行く is the one godan verb whose て / た forms break the pattern. It goes first so that
        // 行った reads as "went" (いった) before 行う (おこなった, "carried out").
        val godanAll = listOf(listOf("く", "か", "き", "け", "こ", "って", "った")) + godan
        for ((i, g) in godanAll.withIndex()) {
            val (u, a, ii, e, o, te, ta) = g
            val v = WT.V5
            if (i > 0) {
                r(a + "ない", u, WT.ADJ, v, "negative (ない)")
                r(a + "ず", u, WT.END, v, "negative (ず)")
                r(a + "れる", u, WT.V1, v, "passive (れる)")
                r(a + "せる", u, WT.V1, v, "causative (せる)")
                r(a + "される", u, WT.V1, v, "causative-passive (される)")
                r(ii + "たい", u, WT.ADJ, v, "want to (たい)")
                for (m in masu) r(ii + m.first, u, WT.END, v, m.second)
                r(ii + "ながら", u, WT.END, v, "while (ながら)")
                r(ii, u, WT.END, v, "stem (as in ます, に行く, compounds)")
                r(ii + "そう", u, WT.END, v, "looks like (そう)")
                r(e + "る", u, WT.V1, v, "can (potential)")
                r(e + "ば", u, WT.END, v, "if (ば)")
                r(e, u, WT.END, v, "command")
                r(o + "う", u, WT.END, v, "let's / I'll (volitional)")
            }
            r(te, u, endish, v, "て-form")
            r(ta, u, WT.END, v, "past (た)")
            r(ta + "ら", u, WT.END, v, "if / when (たら)")
            r(ta + "り", u, WT.END, v, "doing things like (たり)")
            r(te + "も", u, WT.END, v, "even if (ても)")
        }

        // Ichidan, and kanji-written 来る (来た, 来ない look the same).
        val one = WT.V1 or WT.VK
        r("ない", "る", WT.ADJ, one, "negative (ない)")
        r("ず", "る", WT.END, one, "negative (ず)")
        r("た", "る", WT.END, one, "past (た)")
        r("たら", "る", WT.END, one, "if / when (たら)")
        r("たり", "る", WT.END, one, "doing things like (たり)")
        r("て", "る", endish, one, "て-form")
        r("ても", "る", WT.END, one, "even if (ても)")
        r("たい", "る", WT.ADJ, one, "want to (たい)")
        for (m in masu) r(m.first, "る", WT.END, one, m.second)
        r("ながら", "る", WT.END, one, "while (ながら)")
        r("そう", "る", WT.END, one, "looks like (そう)")
        r("よう", "る", WT.END, one, "let's / I'll (volitional)")
        r("られる", "る", WT.V1, one, "passive or can (られる)")
        r("れる", "る", WT.V1, one, "can (casual potential)")
        r("させる", "る", WT.V1, one, "causative (させる)")
        r("れば", "る", WT.END, one, "if (ば)")
        r("ろ", "る", WT.END, one, "command")
        r("", "る", WT.END, one, "stem (as in ます, に行く, compounds)")

        // する
        val s = WT.VS
        for ((from, name) in listOf(
            "した" to "past (た)", "して" to "て-form", "したら" to "if / when (たら)", "しても" to "even if (ても)",
            "しよう" to "let's / I'll (volitional)", "すれば" to "if (ば)", "しろ" to "command", "せず" to "negative (ず)",
            "しながら" to "while (ながら)", "したり" to "doing things like (たり)",
        )) r(from, "する", if (from == "して") endish else WT.END, s, name)
        r("しない", "する", WT.ADJ, s, "negative (ない)")
        r("したい", "する", WT.ADJ, s, "want to (たい)")
        r("される", "する", WT.V1, s, "passive (される)")
        r("させる", "する", WT.V1, s, "causative (させる)")
        for (m in masu) r("し" + m.first, "する", WT.END, s, m.second)

        // くる in kana
        val k = WT.VK
        for ((from, name) in listOf(
            "きた" to "past (た)", "きて" to "て-form", "きたら" to "if / when (たら)", "こよう" to "let's / I'll (volitional)",
            "くれば" to "if (ば)", "こい" to "command",
        )) r(from, "くる", if (from == "きて") endish else WT.END, k, name)
        r("こない", "くる", WT.ADJ, k, "negative (ない)")
        r("きたい", "くる", WT.ADJ, k, "want to (たい)")
        r("こられる", "くる", WT.V1, k, "passive or can (られる)")
        r("こさせる", "くる", WT.V1, k, "causative (させる)")
        for (m in masu) r("き" + m.first, "くる", WT.END, k, m.second)

        // i-adjectives (and ない / たい, which end like them)
        val a = WT.ADJ
        r("く", "い", WT.END, a, "adverb (く)")
        r("くて", "い", WT.END, a, "て-form (くて)")
        r("かった", "い", WT.END, a, "past (かった)")
        r("かったら", "い", WT.END, a, "if / when (たら)")
        r("くない", "い", WT.ADJ, a, "negative (くない)")
        r("ければ", "い", WT.END, a, "if (ければ)")
        r("くても", "い", WT.END, a, "even if (ても)")
        r("さ", "い", WT.END, a, "noun (さ: -ness)")
        r("そう", "い", WT.END, a, "looks (そう)")

        // Casual contractions that leave a bare て-form behind.
        r("てる", "て", WT.V1, WT.TE, "ている → てる (is ~ing)")
        r("でる", "で", WT.V1, WT.TE, "でいる → でる (is ~ing)")
        r("ちゃう", "て", WT.V5, WT.TE, "てしまう → ちゃう (ends up / completely)")
        r("じゃう", "で", WT.V5, WT.TE, "でしまう → じゃう (ends up / completely)")
        r("とく", "て", WT.V5, WT.TE, "ておく → とく (in advance)")
    }.sortedByDescending { it.from.length }

    private val masu: List<Pair<String, String>> get() = listOf(
        "ます" to "polite (ます)", "ました" to "polite past (ました)", "ません" to "polite negative (ません)",
        "ませんでした" to "polite negative past", "ましょう" to "let's (ましょう)", "なさい" to "polite command (なさい)",
    )

    private const val ICHIDAN_STEM_END = "いきぎしじちぢにひびぴみりえけげせぜてでねへべぺめれ"

    /** Every form this text could have come from, with the mask of what it must be and the steps taken. */
    fun candidates(text: String): List<Triple<String, Int, List<String>>> {
        val out = mutableListOf(Triple(text, WT.ANY, emptyList<String>()))
        var i = 0
        while (i < out.size && out.size < 200) {
            val (form, mask, steps) = out[i++]
            if (steps.size >= 5) continue
            for (rule in rules) {
                if ((mask and rule.inM) == 0 || !form.endsWith(rule.from) || form.length == rule.from.length && rule.to != "する" && rule.to != "くる") continue
                // An ichidan stem ends in a kanji or an い / え-row kana (見, 食べ, 起き).
                if (rule.from.isEmpty() && !(isKanji(form.last()) || form.last() in ICHIDAN_STEM_END)) continue
                val next = form.dropLast(rule.from.length) + rule.to
                if (next.isEmpty()) continue
                out.add(Triple(next, rule.outM, steps + rule.name))
            }
        }
        return out
    }
}

class Dict private constructor(private val entries: List<DictEntry>, private val index: Map<String, IntArray>) {

    /** The longest dictionary word at the start of [text], conjugated or not. */
    fun lookup(text: String): Hit? {
        val hasKanji = text.any(::isKanji)
        var fallback: Hit? = null
        for (cand in Deinflect.candidates(text)) {
            val (form, mask, steps) = cand
            val keys = if (hasKanji) listOf(form) else listOf(form, toHiragana(form)).distinct()
            val found = keys.flatMap { key -> index[key]?.map { entries[it] } ?: emptyList() }.distinct()
                .filter { mask == WT.ANY || (it.types and mask) != 0 }
                .filter { !hasKanji || it.kanji.any { k -> k.first == form } }
            if (found.isEmpty()) continue
            // A kanji spelling that's the word's main one (降る as ふる) before a variant (降る as くだる).
            if (hasKanji) return Hit(text, form, steps, found.sortedBy { e -> e.kanji.indexOfFirst { it.first == form } }.take(4))
            // Kana text: words usually written in kana come first. A word normally written in kanji
            // (しない as 竹刀) only counts if no kana-written reading fits (しない as する + ない).
            val ranked = found.sortedBy { if (it.usuallyKana || it.kanji.isEmpty()) 0 else 1 }
            val hit = Hit(text, form, steps, ranked.take(4))
            if (ranked.first().usuallyKana || ranked.first().kanji.isEmpty()) return hit
            if (fallback == null) fallback = Hit(text, form, steps, ranked.take(4), weak = true)
        }
        return fallback
    }

    /**
     * Splits a line into words, choosing the split with the fewest words (は|とても, not はと|て|も),
     * with readings over the kanji.
     */
    fun tokenize(line: String): List<Token> {
        val n = line.length
        val inf = Int.MAX_VALUE / 2
        val cost = IntArray(n + 1) { inf }
        val from = IntArray(n + 1)
        val via = arrayOfNulls<Hit>(n + 1)
        cost[0] = 0
        for (i in 0 until n) {
            if (cost[i] >= inf) continue
            val c = line[i]
            // Not a word: costs a lot, so any real word beats it. Spaces and punctuation cost nothing.
            val skip = if (isKanji(c) || isKana(c)) 30 else 0
            if (cost[i] + skip < cost[i + 1]) { cost[i + 1] = cost[i] + skip; from[i + 1] = i; via[i + 1] = null }
            if (!isKanji(c) && !isKana(c)) continue
            for (len in 1..minOf(MAX_LEN, n - i)) {
                val piece = line.substring(i, i + len)
                if (!piece.all { isKanji(it) || isKana(it) }) break
                val hit = lookup(piece) ?: continue
                // Ties go to the longer word, which is reached later in this loop.
                val step = if (hit.weak) 15 else 10
                if (cost[i] + step <= cost[i + len]) { cost[i + len] = cost[i] + step; from[i + len] = i; via[i + len] = hit }
            }
        }
        val out = ArrayDeque<Token>()
        var j = n
        val plain = StringBuilder()
        fun flush() { if (plain.isNotEmpty()) { val t = plain.reverse().toString(); out.addFirst(Token(t, null, listOf(t to null))); plain.clear() } }
        while (j > 0) {
            val hit = via[j]
            if (hit == null) plain.append(line[j - 1]) else { flush(); out.addFirst(Token(hit.surface, hit, ruby(hit))) }
            j = from[j]
        }
        flush()
        return out.toList()
    }

    /**
     * Reads one line of pasted lyrics. On top of [tokenize]:
     *  - a reading in brackets right after kanji, 本気(マジ) or 運命（さだめ）or 心《こころ》, goes over those kanji
     *    and is dropped from the text, so lyrics sites' furigana and Kayo's own fixes both work;
     *  - 【...】 and [...] (singer names, "Chorus") and a "Name:" at the start of the line become notes, not words.
     */
    fun readLine(line: String): List<Token> {
        val out = mutableListOf<Token>()
        val buf = StringBuilder()
        val sung = mutableListOf<Triple<Int, Int, String>>() // start, end in buf, reading
        fun flush() {
            if (buf.isEmpty()) return
            out += withSung(tokenize(buf.toString()), sung)
            buf.clear(); sung.clear()
        }
        fun note(t: String) { flush(); out += Token(t, null, listOf(t to null), note = true) }
        var i = 0
        LABEL.find(line)?.let { note(it.groupValues[1]); i = it.range.last + 1 }
        while (i < line.length) {
            val c = line[i]
            val close = READING[c] ?: NOTE[c]
            val j = if (close != null) line.indexOf(close, i + 1) else -1
            if (j > i) {
                val inner = line.substring(i + 1, j)
                var start = buf.length
                while (start > 0 && isKanji(buf[start - 1])) start--
                if (c in READING && inner.isNotEmpty() && inner.length <= 16 && inner.all(::isKana) && start < buf.length) {
                    sung += Triple(start, buf.length, toHiragana(inner)); i = j + 1; continue
                }
                if (c in NOTE) { note(line.substring(i, j + 1)); i = j + 1; continue }
            }
            buf.append(c); i++
        }
        flush()
        return out
    }

    /** Puts the bracket readings over the kanji they belong to, splitting a piece of text where needed. */
    private fun withSung(tokens: List<Token>, sung: List<Triple<Int, Int, String>>): List<Token> {
        if (sung.isEmpty()) return tokens
        var pos = 0
        return tokens.map { t ->
            val tStart = pos
            pos += t.text.length
            val mine = sung.filter { it.first < pos && it.second > tStart }
            if (mine.isEmpty()) return@map t
            var p = tStart
            val ruby = t.ruby.flatMap { (text, reading) ->
                val ps = p
                p += text.length
                // Cut the piece wherever a bracket reading starts or ends inside it.
                val cuts = (listOf(ps, p) + mine.flatMap { listOf(it.first, it.second) }.filter { it in ps + 1 until p }).distinct().sorted()
                if (cuts.size == 2 && mine.none { it.first < p && it.second > ps }) return@flatMap listOf(text to reading)
                cuts.zipWithNext().map { (a, b) ->
                    val s = mine.firstOrNull { it.first <= a && it.second >= b }
                    // The reading goes over the first piece it covers; later pieces it covers get none.
                    text.substring(a - ps, b - ps) to when {
                        s == null -> if (a == ps && b == p) reading else null
                        a == s.first -> s.third
                        else -> ""
                    }
                }
            }
            Token(t.text, t.hit, ruby, mine.joinToString("・") { it.third })
        }
    }

    /** Every entry whose spelling is exactly [form], in kanji or kana. */
    fun entriesFor(form: String): List<DictEntry> =
        (listOf(form, toHiragana(form)).distinct().flatMap { index[it]?.map { i -> entries[i] } ?: emptyList() }).distinct()

    /** Puts the reading over each kanji run: 食べた → 食(た)べた. */
    private fun ruby(hit: Hit): List<Pair<String, String?>> {
        val s = hit.surface
        if (!s.any(::isKanji)) return listOf(s to null)
        val reading = hit.entry.readingOf(hit.base)
        val b = hit.base
        var p = 0
        while (p < s.length && p < b.length && s[p] == b[p]) p++
        val bTail = b.substring(p)
        val stemReading = if (reading.endsWith(toHiragana(bTail))) reading.dropLast(bTail.length) else reading
        val head = s.substring(0, p)
        val tail = s.substring(p)
        val runs = mutableListOf<String>()
        for (ch in head) if (runs.isNotEmpty() && isKanji(runs.last().last()) == isKanji(ch)) runs[runs.size - 1] += ch else runs.add(ch.toString())
        val pattern = runs.joinToString("") { if (isKanji(it[0])) "(.+?)" else Regex.escape(toHiragana(it)) }
        val m = Regex("^$pattern$").find(toHiragana(stemReading))
        val pieces = if (m == null) listOf(head to stemReading) else {
            var g = 1
            runs.map { if (isKanji(it[0])) it to m.groupValues[g++] else it to null }
        }
        return if (tail.isEmpty()) pieces else pieces + (tail to null)
    }

    companion object {
        private const val MAX_LEN = 12
        private val READING = mapOf('(' to ')', '（' to '）', '《' to '》')
        private val NOTE = mapOf('【' to '】', '[' to ']', '［' to '］', '〔' to '〕')
        /** "麻衣:" or "Mai：" at the start of a line: who sings it. */
        private val LABEL = Regex("""^\s*([^\s:：()（）]{1,12}[:：])\s*""")

        fun load(context: Context): Dict = context.assets.open("dict.tsv").bufferedReader().useLines { parse(it) }

        fun parse(lines: Sequence<String>): Dict {
            val entries = ArrayList<DictEntry>(23000)
            val index = HashMap<String, MutableList<Int>>(70000)
            run {
                for (line in lines) {
                    if (line.isBlank()) continue
                    val f = line.split('\t')
                    val kanji = if (f[0].isEmpty()) emptyList() else f[0].split('|').map { it.substringBefore('=') to it.substringAfter('=') }
                    val kana = f[1].split('|')
                    val tags = if (f[2].isEmpty()) emptyList() else f[2].split(',')
                    val id = entries.size
                    entries.add(DictEntry(kanji, kana, WT.of(tags), "uk" in tags, f.getOrElse(3) { "" }, tags.toSet()))
                    for (k in kanji) index.getOrPut(k.first) { mutableListOf() }.add(id)
                    for (k in kana) {
                        index.getOrPut(k) { mutableListOf() }.add(id)
                        val h = toHiragana(k)
                        if (h != k) index.getOrPut(h) { mutableListOf() }.add(id)
                    }
                }
            }
            return Dict(entries, index.mapValues { it.value.distinct().toIntArray() })
        }
    }
}

private operator fun <T> List<T>.component6() = this[5]
private operator fun <T> List<T>.component7() = this[6]
