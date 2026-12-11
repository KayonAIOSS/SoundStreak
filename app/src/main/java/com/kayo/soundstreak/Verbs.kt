package com.kayo.soundstreak

/**
 * Verb conjugation by rule. Every form is generated from a stem plus an ending,
 * so nothing here is a hand-written table of answers.
 */
enum class VType { GODAN, ICHIDAN, SURU, KURU }

data class Verb(
    val kanji: String,
    val reading: String,
    val meaning: String,
    val type: VType,
    val note: String = "",
    /** Conjugates like 行く (て-form って) whatever its spelling: いく, 逝く. */
    val likeIku: Boolean = false,
)

/** A word written with kanji, plus its reading in kana. */
data class Word(val kanji: String, val kana: String) {
    operator fun plus(tail: String) = Word(kanji + tail, kana + tail)
    val label get() = if (kanji == kana) kana else "$kanji（$kana）"
}

/** In learning order: the forms most people meet first come first. */
enum class Form(val label: String, val english: String, val use: String) {
    // The five most charts show, one per stem: ない (a), ます (i), dictionary (u), potential (e), let's (o).
    NEG("ない", "not", "Plain \"don't\". Casual speech, and inside longer sentences even when the end is polite."),
    POLITE("ます", "polite", "Polite present or future. The default with strangers, shops, teachers."),
    POTENTIAL("can", "can do (potential)", "\"Can do\". What you can do usually takes が: ピアノが弾ける, \"can play piano\"."),
    VOLITIONAL("う / よう", "let's / I'll", "\"Let's ___\" to others, or \"I'll ___\" to yourself. With と思う: \"I'm thinking of ___ing\"."),
    WANT("たい", "want to", "\"I want to ___\", about yourself. It conjugates like an い-adjective (たくない, たかった)."),
    TE("て", "and / please (te-form)", "Joins actions (\"and then\"), makes requests (てください), and builds other forms (ている, てもいい)."),
    TA("た", "did (past)", "Plain past. Also goes before nouns: 昨日撮った写真, \"the photo I took yesterday\"."),
    POLITE_NEG("ません", "polite, not", "Polite \"don't\"."),
    POLITE_PAST("ました", "polite, did", "Polite past."),
    TEIRU("ている", "is doing", "An action going on now (雨が降っている, it's raining), or a state that stays after it happened (結婚している, is married)."),
    TARA("たら", "if / when (after)", "\"If / once ___ happens, then…\". The most general \"if\"; also \"when I did X, Y happened\"."),
    NOT_WANT("たくない", "don't want to", "\"Don't want to ___\". たい is an い-adjective, so it says no the way い-adjectives do."),
    PAST_NEG("なかった", "didn't", "Plain \"didn't\"."),
    WHILE("ながら", "while doing", "One person doing two things at once: 歩きながら電話する, \"talk on the phone while walking\"."),
    BA("ば", "if", "\"If ___\" as a condition. Common in advice: 頼めばいい, \"you should just ask\"."),
    PASSIVE("passive", "is done (to someone)", "\"Gets ___ed\". Also the annoyed passive: 雨に降られた, \"I got rained on\"."),
    CAUSATIVE("causative", "make / let someone do", "\"Make or let someone ___\". 休ませてください, \"please let me rest\"."),
    IMPERATIVE("command", "do it! (blunt)", "A blunt order. Rude in normal talk; you hear it in anime, sports, signs and anger. Normal requests use てください."),
}


private val ROWS = mapOf(
    'う' to "わいうえお", 'く' to "かきくけこ", 'ぐ' to "がぎぐげご", 'す' to "さしすせそ", 'つ' to "たちつてと",
    'ぬ' to "なにぬねの", 'ぶ' to "ばびぶべぼ", 'む' to "まみむめも", 'る' to "らりるれろ",
)
private const val VOWELS = "aiueo"

object Conj {
    fun dictionary(v: Verb) = Word(v.kanji, v.reading)

    /** Godan: swap the last kana for the one in the given vowel row. Ichidan: drop る (same stem everywhere). */
    fun stem(v: Verb, vowel: Char): Word = when (v.type) {
        VType.GODAN -> {
            val k = ROWS.getValue(v.kanji.last())[VOWELS.indexOf(vowel)]
            Word(v.kanji.dropLast(1) + k, v.reading.dropLast(1) + k)
        }
        else -> Word(v.kanji.dropLast(1), v.reading.dropLast(1))
    }

    /** The て ending a godan verb takes, from its last kana. */
    fun godanTe(v: Verb): String = when (v.kanji.last()) {
        'う', 'つ', 'る' -> "って"
        'む', 'ぶ', 'ぬ' -> "んで"
        'く' -> if (v.kanji == "行く" || v.likeIku) "って" else "いて"
        'ぐ' -> "いで"
        'す' -> "して"
        else -> error("not a godan ending")
    }

    fun te(v: Verb): Word = when (v.type) {
        VType.GODAN -> Word(v.kanji.dropLast(1), v.reading.dropLast(1)) + godanTe(v)
        VType.ICHIDAN -> stem(v, 'i') + "て"
        VType.SURU -> suruPrefix(v) + "して"
        VType.KURU -> Word("来て", "きて")
    }

    fun ta(v: Verb): Word {
        val t = te(v)
        val swap = { s: String -> s.dropLast(1) + (if (s.last() == 'で') "だ" else "た") }
        return Word(swap(t.kanji), swap(t.kana))
    }

    private fun suruPrefix(v: Verb) = Word(v.kanji.removeSuffix("する"), v.reading.removeSuffix("する"))

    /** 来る keeps its kanji while the kana under it changes: 来ない（こない）, 来ます（きます）. */
    private fun kuru(head: String, rest: String) = Word("来$rest", head + rest)

    fun of(v: Verb, f: Form): Word = when (v.type) {
        VType.SURU -> suruPrefix(v) + when (f) {
            Form.POLITE -> "します"; Form.POLITE_NEG -> "しません"; Form.POLITE_PAST -> "しました"
            Form.NEG -> "しない"; Form.PAST_NEG -> "しなかった"
            Form.TE -> "して"; Form.TA -> "した"; Form.TEIRU -> "している"; Form.TARA -> "したら"
            Form.WANT -> "したい"; Form.NOT_WANT -> "したくない"; Form.WHILE -> "しながら"
            Form.BA -> "すれば"; Form.POTENTIAL -> "できる"; Form.PASSIVE -> "される"
            Form.CAUSATIVE -> "させる"; Form.VOLITIONAL -> "しよう"; Form.IMPERATIVE -> "しろ"
        }
        VType.KURU -> when (f) {
            Form.POLITE -> kuru("き", "ます"); Form.POLITE_NEG -> kuru("き", "ません"); Form.POLITE_PAST -> kuru("き", "ました")
            Form.NEG -> kuru("こ", "ない"); Form.PAST_NEG -> kuru("こ", "なかった")
            Form.TE -> kuru("き", "て"); Form.TA -> kuru("き", "た"); Form.TEIRU -> kuru("き", "ている"); Form.TARA -> kuru("き", "たら")
            Form.WANT -> kuru("き", "たい"); Form.NOT_WANT -> kuru("き", "たくない"); Form.WHILE -> kuru("き", "ながら")
            Form.BA -> kuru("く", "れば"); Form.POTENTIAL -> kuru("こ", "られる"); Form.PASSIVE -> kuru("こ", "られる")
            Form.CAUSATIVE -> kuru("こ", "させる"); Form.VOLITIONAL -> kuru("こ", "よう"); Form.IMPERATIVE -> kuru("こ", "い")
        }
        VType.GODAN -> when (f) {
            Form.POLITE -> stem(v, 'i') + "ます"; Form.POLITE_NEG -> stem(v, 'i') + "ません"; Form.POLITE_PAST -> stem(v, 'i') + "ました"
            Form.NEG -> stem(v, 'a') + "ない"; Form.PAST_NEG -> stem(v, 'a') + "なかった"
            Form.TE -> te(v); Form.TA -> ta(v); Form.TEIRU -> te(v) + "いる"; Form.TARA -> ta(v) + "ら"
            Form.WANT -> stem(v, 'i') + "たい"; Form.NOT_WANT -> stem(v, 'i') + "たくない"; Form.WHILE -> stem(v, 'i') + "ながら"
            Form.BA -> stem(v, 'e') + "ば"; Form.POTENTIAL -> stem(v, 'e') + "る"; Form.PASSIVE -> stem(v, 'a') + "れる"
            Form.CAUSATIVE -> stem(v, 'a') + "せる"; Form.VOLITIONAL -> stem(v, 'o') + "う"; Form.IMPERATIVE -> stem(v, 'e')
        }
        VType.ICHIDAN -> stem(v, 'i') + when (f) {
            Form.POLITE -> "ます"; Form.POLITE_NEG -> "ません"; Form.POLITE_PAST -> "ました"
            Form.NEG -> "ない"; Form.PAST_NEG -> "なかった"
            Form.TE -> "て"; Form.TA -> "た"; Form.TEIRU -> "ている"; Form.TARA -> "たら"
            Form.WANT -> "たい"; Form.NOT_WANT -> "たくない"; Form.WHILE -> "ながら"
            Form.BA -> "れば"; Form.POTENTIAL -> "られる"; Form.PASSIVE -> "られる"
            Form.CAUSATIVE -> "させる"; Form.VOLITIONAL -> "よう"; Form.IMPERATIVE -> "ろ"
        }
    }

    /** One line saying how the form was built, e.g. "i-stem 書き + たい". */
    fun explain(v: Verb, f: Form): String {
        if (v.type == VType.SURU || v.type == VType.KURU) {
            return when (v.type) {
                VType.SURU -> "する is irregular: し / さ / す / せ, plus できる for \"can\"."
                else -> "来る is irregular: its kana under 来 is こ (ない, られる, させる, よう, い), き (ます, て, た, たい) or く (る, れば)."
            }
        }
        val i = stem(v, 'i').kanji
        val stemOf = { c: Char ->
            "$c-stem ${stem(v, c).kanji}" + (if (c == 'a' && v.kanji.last() == 'う') " (う-verbs use わ, not あ)" else "")
        }
        return when (f) {
            Form.POLITE, Form.POLITE_NEG, Form.POLITE_PAST, Form.WANT, Form.NOT_WANT, Form.WHILE ->
                if (v.type == VType.GODAN) "${stemOf('i')} + ${f.label}" else "stem $i + ${f.label}"
            Form.NEG, Form.PAST_NEG ->
                if (v.type == VType.GODAN) "${stemOf('a')} + ${f.label}" else "stem $i + ${f.label}"
            Form.TE, Form.TA, Form.TEIRU, Form.TARA -> teRule(v) +
                when (f) { Form.TEIRU -> ", then + いる"; Form.TARA -> ", then + ら"; else -> "" }
            Form.BA -> if (v.type == VType.GODAN) "${stemOf('e')} + ば" else "stem $i + れば"
            Form.POTENTIAL -> if (v.type == VType.GODAN) "${stemOf('e')} + る" else "stem $i + られる"
            Form.PASSIVE -> if (v.type == VType.GODAN) "${stemOf('a')} + れる" else "stem $i + られる"
            Form.CAUSATIVE -> if (v.type == VType.GODAN) "${stemOf('a')} + せる" else "stem $i + させる"
            Form.VOLITIONAL -> if (v.type == VType.GODAN) "${stemOf('o')} + う" else "stem $i + よう"
            Form.IMPERATIVE -> if (v.type == VType.GODAN) "the e-stem on its own: ${stem(v, 'e').kanji}" else "stem $i + ろ"
        }
    }

    fun teRule(v: Verb): String = when (v.type) {
        VType.ICHIDAN -> "ichidan: drop る, add て/た"
        VType.SURU -> "する → して / した"
        VType.KURU -> "来る → 来て（きて）/ 来た（きた）"
        VType.GODAN -> if (v.kanji == "行く" || v.likeIku) "行く is the one exception: 行って / 行った" else when (v.kanji.last()) {
            'う', 'つ', 'る' -> "ends in う/つ/る → って / った"
            'む', 'ぶ', 'ぬ' -> "ends in む/ぶ/ぬ → んで / んだ"
            'く' -> "ends in く → いて / いた"
            'ぐ' -> "ends in ぐ → いで / いだ"
            else -> "ends in す → して / した"
        }
    }

    /**
     * Plausible wrong answers: the same verb read as the wrong class, the wrong て sound,
     * the wrong 来る kana, or a different form.
     */
    fun mistakes(v: Verb, f: Form): List<Word> {
        val out = mutableListOf<Word>()
        val right = of(v, f)
        if (v.kanji.endsWith("る") && (v.type == VType.GODAN || v.type == VType.ICHIDAN)) {
            out += of(v.copy(type = if (v.type == VType.GODAN) VType.ICHIDAN else VType.GODAN), f)
        }
        if (v.type == VType.GODAN && f in setOf(Form.TE, Form.TA, Form.TEIRU, Form.TARA)) {
            val base = Word(v.kanji.dropLast(1), v.reading.dropLast(1))
            for (te in listOf("って", "んで", "いて", "いで", "して")) {
                var w = base + te
                if (f == Form.TA || f == Form.TARA) w = Word(w.kanji.dropLast(1) + (if (te.last() == 'で') "だ" else "た"), w.kana.dropLast(1) + (if (te.last() == 'で') "だ" else "た"))
                if (f == Form.TEIRU) w += "いる"
                if (f == Form.TARA) w += "ら"
                out += w
            }
        }
        if (v.type == VType.KURU) {
            val rest = right.kanji.removePrefix("来")
            for (h in listOf("こ", "き", "く")) out += Word("来$rest", h + rest)
        }
        return out.filter { it != right }.distinct().shuffled()
    }
}

val VERBS = listOf(
    Verb("書く", "かく", "write", VType.GODAN),
    Verb("行く", "いく", "go", VType.GODAN, "Regular except for て/た: 行って, 行った."),
    Verb("聞く", "きく", "hear, ask", VType.GODAN),
    Verb("泳ぐ", "およぐ", "swim", VType.GODAN),
    Verb("急ぐ", "いそぐ", "hurry", VType.GODAN),
    Verb("話す", "はなす", "speak", VType.GODAN),
    Verb("貸す", "かす", "lend", VType.GODAN),
    Verb("待つ", "まつ", "wait", VType.GODAN),
    Verb("持つ", "もつ", "hold", VType.GODAN),
    Verb("死ぬ", "しぬ", "die", VType.GODAN),
    Verb("遊ぶ", "あそぶ", "play", VType.GODAN),
    Verb("呼ぶ", "よぶ", "call", VType.GODAN),
    Verb("飲む", "のむ", "drink", VType.GODAN),
    Verb("読む", "よむ", "read", VType.GODAN),
    Verb("買う", "かう", "buy", VType.GODAN),
    Verb("会う", "あう", "meet", VType.GODAN),
    Verb("使う", "つかう", "use", VType.GODAN),
    Verb("歌う", "うたう", "sing", VType.GODAN),
    Verb("帰る", "かえる", "go home", VType.GODAN, "Looks ichidan (-eru) but is godan: 帰ります, 帰らない."),
    Verb("走る", "はしる", "run", VType.GODAN, "Looks ichidan (-iru) but is godan: 走ります, 走らない."),
    Verb("入る", "はいる", "enter", VType.GODAN, "Looks ichidan (-iru) but is godan: 入ります, 入らない."),
    Verb("知る", "しる", "know", VType.GODAN, "Looks ichidan (-iru) but is godan: 知ります, 知らない."),
    Verb("作る", "つくる", "make", VType.GODAN),
    Verb("食べる", "たべる", "eat", VType.ICHIDAN),
    Verb("見る", "みる", "see", VType.ICHIDAN),
    Verb("起きる", "おきる", "wake up", VType.ICHIDAN),
    Verb("寝る", "ねる", "sleep", VType.ICHIDAN),
    Verb("教える", "おしえる", "teach", VType.ICHIDAN),
    Verb("着る", "きる", "wear", VType.ICHIDAN),
    Verb("出る", "でる", "go out", VType.ICHIDAN),
    Verb("忘れる", "わすれる", "forget", VType.ICHIDAN),
    Verb("開ける", "あける", "open", VType.ICHIDAN),
    Verb("信じる", "しんじる", "believe", VType.ICHIDAN),
    Verb("する", "する", "do", VType.SURU),
    Verb("勉強する", "べんきょうする", "study", VType.SURU),
    Verb("来る", "くる", "come", VType.KURU),
)
