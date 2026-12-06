package com.kayo.soundstreak

/**
 * Adjective conjugation by rule.
 * い-adjectives conjugate themselves: drop い, add く… or かった.
 * な-adjectives behave like nouns: everything goes on だ / です after them.
 */
enum class AType { I, NA, II }

data class Adj(
    val kanji: String,
    val reading: String,
    val meaning: String,
    val type: AType,
    val note: String = "",
)

/** In learning order. */
enum class AForm(val label: String, val english: String, val use: String) {
    POLITE("です", "is (polite)", "Polite \"is ___\". This です ends the sentence; nothing polite goes after it."),
    NEG("not", "isn't", "Plain \"isn't ___\"."),
    PAST("past", "was", "Plain \"was ___\"."),
    PAST_NEG("past not", "wasn't", "Plain \"wasn't ___\"."),
    POLITE_NEG("polite not", "isn't (polite)", "Polite \"isn't ___\". The です on the end is the politeness itself, so there's never a second です."),
    POLITE_PAST("polite past", "was (polite)", "Polite \"was ___\"."),
    NOUN_MOD("before a noun", "a ___ thing", "Describing a noun directly: 長い髪, 素敵な部屋."),
    TE("て", "and… (joins to the next part)", "Joins descriptions: 広くて明るい, \"spacious and bright\". Also gives a reason: 眠くて…, \"I'm sleepy, so…\"."),
    ADVERB("adverb", "___-ly", "How something is done (早く走る, 上手に話す), and before なる, \"become\": 暗くなる."),
    SOU("そう", "looks ___", "\"Looks ___\" when you're guessing from appearance: おいしそう. Not for things you see at a glance, like pretty or cute."),
    TARA("たら", "if / when it's ___", "\"If / when it's ___\". The general \"if\"."),
    BA("ば / なら", "if it's ___", "\"If it's ___\". With な-adjectives this is なら."),
}

object AdjConj {
    /** The part before the ending. いい borrows its old form よい, so its stem is よ. */
    private fun stem(a: Adj): Word = when (a.type) {
        AType.II -> Word(a.kanji.dropLast(2) + "よ", a.reading.dropLast(2) + "よ")
        else -> Word(a.kanji.dropLast(1), a.reading.dropLast(1))
    }

    private fun base(a: Adj) = Word(a.kanji, a.reading)

    fun of(a: Adj, f: AForm): Word = when (a.type) {
        AType.I, AType.II -> when (f) {
            AForm.POLITE -> base(a) + "です"
            AForm.NEG -> stem(a) + "くない"
            AForm.PAST -> stem(a) + "かった"
            AForm.PAST_NEG -> stem(a) + "くなかった"
            AForm.POLITE_NEG -> stem(a) + "くないです"
            AForm.POLITE_PAST -> stem(a) + "かったです"
            AForm.NOUN_MOD -> base(a) + "〜"
            AForm.TE -> stem(a) + "くて"
            AForm.ADVERB -> stem(a) + "く"
            AForm.SOU -> stem(a) + (if (a.type == AType.II) "さそう" else "そう")
            AForm.TARA -> stem(a) + "かったら"
            AForm.BA -> stem(a) + "ければ"
        }
        AType.NA -> base(a) + when (f) {
            AForm.POLITE -> "です"
            AForm.NEG -> "じゃない"
            AForm.PAST -> "だった"
            AForm.PAST_NEG -> "じゃなかった"
            AForm.POLITE_NEG -> "じゃないです"
            AForm.POLITE_PAST -> "でした"
            AForm.NOUN_MOD -> "な〜"
            AForm.TE -> "で"
            AForm.ADVERB -> "に"
            AForm.SOU -> "そう"
            AForm.TARA -> "だったら"
            AForm.BA -> "なら"
        }
    }

    fun explain(a: Adj, f: AForm): String {
        if (a.type == AType.NA) return when (f) {
            AForm.POLITE -> "な-adjective + です, like a noun"
            AForm.NEG -> "+ じゃない (formal: ではない)"
            AForm.PAST -> "+ だった, the past of だ"
            AForm.PAST_NEG -> "+ じゃなかった"
            AForm.POLITE_NEG -> "+ じゃない + です. That です is the polite ending, so the sentence stops there (formal: ではありません)"
            AForm.POLITE_PAST -> "+ でした, the polite past of です"
            AForm.NOUN_MOD -> "+ な before a noun; that's where the name comes from"
            AForm.TE -> "+ で"
            AForm.ADVERB -> "+ に"
            AForm.SOU -> "+ そう"
            AForm.TARA -> "+ だったら"
            AForm.BA -> "+ なら"
        }
        val s = stem(a).kanji
        val drop = if (a.type == AType.II) "いい borrows よい: stem $s" else "drop い: $s"
        return when (f) {
            AForm.POLITE -> "keep い, add です"
            AForm.NEG -> "$drop + くない"
            AForm.PAST -> "$drop + かった (never いでした)"
            AForm.PAST_NEG -> "$drop + くなかった"
            AForm.POLITE_NEG -> "$drop + くない + です. That です is the polite ending, so the sentence stops there (or くありません)"
            AForm.POLITE_PAST -> "$drop + かったです; never ${a.kanji}でした"
            AForm.NOUN_MOD -> "the plain form goes straight before the noun"
            AForm.TE -> "$drop + くて"
            AForm.ADVERB -> "$drop + く"
            AForm.SOU -> if (a.type == AType.II) "いい is special here: よさそう" else "$drop + そう"
            AForm.TARA -> "$drop + かったら"
            AForm.BA -> "$drop + ければ"
        }
    }

    /** Realistic wrong answers: the wrong adjective class, いい treated as regular, or another form. */
    fun mistakes(a: Adj, f: AForm): List<Word> {
        val right = of(a, f)
        val out = mutableListOf<Word>()
        when (a.type) {
            AType.I -> out += of(a.copy(type = AType.NA), f)
            AType.II -> {
                out += of(a.copy(type = AType.I), f) // いくない, いかった…
                out += of(a.copy(type = AType.NA), f)
            }
            AType.NA -> if (a.kanji.endsWith("い")) out += of(a.copy(type = AType.I), f) // きれくない
        }
        if (a.type != AType.NA && f == AForm.POLITE_PAST) out += base(a) + "でした" // 高いでした
        return out.filter { it != right }.distinct().shuffled()
    }
}

val ADJECTIVES = listOf(
    Adj("高い", "たかい", "high, expensive", AType.I),
    Adj("安い", "やすい", "cheap", AType.I),
    Adj("大きい", "おおきい", "big", AType.I),
    Adj("小さい", "ちいさい", "small", AType.I),
    Adj("新しい", "あたらしい", "new", AType.I),
    Adj("古い", "ふるい", "old (things)", AType.I),
    Adj("楽しい", "たのしい", "fun", AType.I),
    Adj("難しい", "むずかしい", "difficult", AType.I),
    Adj("寒い", "さむい", "cold (weather)", AType.I),
    Adj("暑い", "あつい", "hot (weather)", AType.I),
    Adj("可愛い", "かわいい", "cute", AType.I, "かわいそう is a different word, \"pitiful, poor thing\" (可哀想). For \"looks cute\" people just say かわいい."),
    Adj("怖い", "こわい", "scary", AType.I),
    Adj("優しい", "やさしい", "kind, gentle", AType.I),
    Adj("悲しい", "かなしい", "sad", AType.I),
    Adj("面白い", "おもしろい", "interesting, funny", AType.I),
    Adj("いい", "いい", "good", AType.II, "The one irregular い-adjective: everything except いい itself uses よ (よくない, よかった)."),
    Adj("かっこいい", "かっこいい", "cool", AType.II, "Ends in いい, so it follows いい: かっこよくない, かっこよかった."),
    Adj("静か", "しずか", "quiet", AType.NA),
    Adj("好き", "すき", "liked", AType.NA),
    Adj("元気", "げんき", "energetic, well", AType.NA),
    Adj("便利", "べんり", "convenient", AType.NA),
    Adj("大切", "たいせつ", "important, precious", AType.NA),
    Adj("簡単", "かんたん", "easy, simple", AType.NA),
    Adj("変", "へん", "strange", AType.NA),
    Adj("大丈夫", "だいじょうぶ", "okay, all right", AType.NA),
    Adj("暇", "ひま", "free (time)", AType.NA),
    Adj("嫌い", "きらい", "disliked", AType.NA, "Ends in い but is a な-adjective: 嫌いじゃない, never 嫌くない."),
    Adj("きれい", "きれい", "pretty, clean", AType.NA, "Ends in い but is a な-adjective: きれいじゃない, never きれくない. (Usually written in kana; the kanji is 綺麗.)"),
    Adj("有名", "ゆうめい", "famous", AType.NA, "Ends in an い sound (ゆうめい) but is a な-adjective: 有名じゃない."),
)
