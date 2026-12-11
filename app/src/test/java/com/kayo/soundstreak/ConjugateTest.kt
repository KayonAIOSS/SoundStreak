package com.kayo.soundstreak

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ConjugateTest {
    private val dict = File("src/main/assets/dict.tsv").bufferedReader().useLines { Dict.parse(it) }

    private fun first(q: String) = Conjugator.find(dict, q).choices.first()
    private fun form(q: String, label: String) = Conjugator.rows(first(q)).first { it.label == label }.word.kanji

    @Test fun godanVerbs() {
        assertEquals(Kind.GODAN, first("甘やかす").kind)
        assertEquals("甘やかさない", form("甘やかす", "ない"))
        assertEquals("甘やかさないで", form("甘やかす", "ないで"))
        assertEquals("言えた", Conjugator.rows(first("言う")).first { it.label == "can" }.word.kanji.dropLast(1) + "た")
        assertEquals("行って", form("行く", "て"))
        assertEquals("ない", form("ある", "ない"))
    }

    @Test fun kanaInputGetsItsKanjiSpellingAndReading() {
        val c = first("はなす")
        assertEquals("話す", c.word.kanji)
        assertEquals("はなす", c.word.kana)
        assertTrue(Conjugator.find(dict, "はなす").choices.size > 1) // 話す, 離す, 放す
    }

    @Test fun otherKinds() {
        assertEquals("しないで", form("する", "ないで"))
        assertEquals(Kind.SURU, first("勉強する").kind)
        assertEquals("勉強しない", form("勉強する", "ない"))
        assertEquals(Kind.NA_ADJ, first("好き").kind)
        assertEquals("好きじゃない", form("好き", "not"))
        assertEquals("高くない", form("高い", "not"))
        assertEquals("来なかった", form("来る", "なかった"))
    }

    @Test fun conjugatedInputFindsTheDictionaryForm() {
        val f = Conjugator.find(dict, "甘やかさない")
        assertEquals("甘やかす", f.choices.first().word.kanji)
        assertTrue(f.typed!!.startsWith("甘やかさない is 甘やかす"))
    }

    @Test fun readingsAlign() {
        assertEquals(listOf("来" to "こ", "なかった" to null), alignRuby("来なかった", "こなかった"))
        assertEquals(listOf("勉強" to "べんきょう", "しない" to null), alignRuby("勉強しない", "べんきょうしない"))
    }
}
