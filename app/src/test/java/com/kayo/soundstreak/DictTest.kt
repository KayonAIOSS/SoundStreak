package com.kayo.soundstreak

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.io.File

class DictTest {
    private val dict = File("src/main/assets/dict.tsv").bufferedReader().useLines { Dict.parse(it) }

    private fun words(line: String) = dict.tokenize(line).filter { it.hit != null }.map { it.text + "=" + it.hit!!.base }

    private fun rubyOf(line: String) = dict.tokenize(line).joinToString("") { t ->
        t.ruby.joinToString("") { (x, r) -> if (r == null) x else "$x($r)" }
    }

    @Test fun conjugatedVerbsGoBackToDictionaryForm() {
        assertEquals("食べる", dict.lookup("食べさせられた")!!.base)
        assertEquals("書く", dict.lookup("書かなかった")!!.base)
        assertEquals("行く", dict.lookup("行った")!!.base)
        assertEquals("来る", dict.lookup("来ない")!!.base)
        assertEquals("する", dict.lookup("しない")!!.base)
        assertEquals("高い", dict.lookup("高くて")!!.base)
        assertEquals("見る", dict.lookup("見てる")!!.base)
        assertEquals("忘れる", dict.lookup("忘れちゃった")!!.base)
    }

    @Test fun splitsASentence() {
        assertEquals(listOf("昨日=昨日", "友達=友達", "と=と", "映画=映画", "を=を", "見=見る", "に=に", "行きました=行く"),
            words("昨日友達と映画を見に行きました"))
    }

    @Test fun setPhrasesDontSwallowSentences() {
        assertEquals(listOf("今日=今日", "は=は", "雨=雨", "が=が", "降って=降る"), words("今日は雨が降って"))
        assertEquals(listOf("今日=今日", "は=は", "とても=とても"), words("今日はとても"))
        assertEquals("降(ふ)って", rubyOf("降って"))
    }

    @Test fun readingsSitOverTheKanjiOnly() {
        assertEquals("食(た)べた", rubyOf("食べた"))
        assertEquals("昨日(きのう)", rubyOf("昨日"))
        assertEquals("思(おも)い出(だ)した", rubyOf("思い出した"))
    }

    @Test fun katakanaAndKanaWordsAreFound() {
        assertNotNull(dict.lookup("カルテ"))
        assertNotNull(dict.lookup("ありがとう"))
    }
}
