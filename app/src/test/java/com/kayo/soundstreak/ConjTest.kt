package com.kayo.soundstreak

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ConjTest {
    private fun v(kanji: String) = VERBS.first { it.kanji == kanji }
    private fun k(verb: String, f: Form) = Conj.of(v(verb), f).kanji
    private fun kana(verb: String, f: Form) = Conj.of(v(verb), f).kana

    @Test fun godanStems() {
        assertEquals("書きます", k("書く", Form.POLITE))
        assertEquals("かきます", kana("書く", Form.POLITE))
        assertEquals("書かない", k("書く", Form.NEG))
        assertEquals("書けば", k("書く", Form.BA))
        assertEquals("書ける", k("書く", Form.POTENTIAL))
        assertEquals("書かれる", k("書く", Form.PASSIVE))
        assertEquals("書かせる", k("書く", Form.CAUSATIVE))
        assertEquals("書こう", k("書く", Form.VOLITIONAL))
        assertEquals("書け", k("書く", Form.IMPERATIVE))
        assertEquals("書きたい", k("書く", Form.WANT))
        assertEquals("書きたくない", k("書く", Form.NOT_WANT))
        assertEquals("書かなかった", k("書く", Form.PAST_NEG))
        assertEquals("話さない", k("話す", Form.NEG))
        assertEquals("待たない", k("待つ", Form.NEG))
        assertEquals("待とう", k("待つ", Form.VOLITIONAL))
        assertEquals("死なない", k("死ぬ", Form.NEG))
        assertEquals("飲める", k("飲む", Form.POTENTIAL))
        assertEquals("買わない", k("買う", Form.NEG))
        assertEquals("買おう", k("買う", Form.VOLITIONAL))
        assertEquals("買える", k("買う", Form.POTENTIAL))
        assertEquals("帰らない", k("帰る", Form.NEG))
        assertEquals("帰ります", k("帰る", Form.POLITE))
    }

    @Test fun teTa() {
        assertEquals("書いて", k("書く", Form.TE))
        assertEquals("書いた", k("書く", Form.TA))
        assertEquals("書いている", k("書く", Form.TEIRU))
        assertEquals("書いたら", k("書く", Form.TARA))
        assertEquals("行って", k("行く", Form.TE))
        assertEquals("行った", k("行く", Form.TA))
        assertEquals("聞いて", k("聞く", Form.TE))
        assertEquals("泳いで", k("泳ぐ", Form.TE))
        assertEquals("泳いだ", k("泳ぐ", Form.TA))
        assertEquals("話して", k("話す", Form.TE))
        assertEquals("話した", k("話す", Form.TA))
        assertEquals("待って", k("待つ", Form.TE))
        assertEquals("死んで", k("死ぬ", Form.TE))
        assertEquals("死んだ", k("死ぬ", Form.TA))
        assertEquals("遊んで", k("遊ぶ", Form.TE))
        assertEquals("飲んだ", k("飲む", Form.TA))
        assertEquals("飲んだら", k("飲む", Form.TARA))
        assertEquals("買って", k("買う", Form.TE))
        assertEquals("帰って", k("帰る", Form.TE))
        assertEquals("食べて", k("食べる", Form.TE))
        assertEquals("食べた", k("食べる", Form.TA))
    }

    @Test fun ichidan() {
        assertEquals("食べない", k("食べる", Form.NEG))
        assertEquals("食べます", k("食べる", Form.POLITE))
        assertEquals("食べられる", k("食べる", Form.POTENTIAL))
        assertEquals("食べさせる", k("食べる", Form.CAUSATIVE))
        assertEquals("食べよう", k("食べる", Form.VOLITIONAL))
        assertEquals("食べろ", k("食べる", Form.IMPERATIVE))
        assertEquals("食べれば", k("食べる", Form.BA))
        assertEquals("見たい", k("見る", Form.WANT))
        assertEquals("みたい", kana("見る", Form.WANT))
    }

    @Test fun irregular() {
        assertEquals("しない", k("する", Form.NEG))
        assertEquals("して", k("する", Form.TE))
        assertEquals("できる", k("する", Form.POTENTIAL))
        assertEquals("すれば", k("する", Form.BA))
        assertEquals("しろ", k("する", Form.IMPERATIVE))
        assertEquals("勉強して", k("勉強する", Form.TE))
        assertEquals("べんきょうしたい", kana("勉強する", Form.WANT))
        assertEquals("来ない", k("来る", Form.NEG))
        assertEquals("こない", kana("来る", Form.NEG))
        assertEquals("きます", kana("来る", Form.POLITE))
        assertEquals("きて", kana("来る", Form.TE))
        assertEquals("きた", kana("来る", Form.TA))
        assertEquals("くれば", kana("来る", Form.BA))
        assertEquals("こい", kana("来る", Form.IMPERATIVE))
        assertEquals("こよう", kana("来る", Form.VOLITIONAL))
        assertEquals("こられる", kana("来る", Form.POTENTIAL))
    }

    @Test fun mistakesNeverIncludeTheAnswer() {
        for (verb in VERBS) for (f in Form.entries) {
            val right = Conj.of(verb, f)
            assertFalse("${verb.kanji} $f", right in Conj.mistakes(verb, f))
        }
    }

    @Test fun everyVerbConjugates() {
        for (verb in VERBS) for (f in Form.entries) Conj.of(verb, f)
    }
}
