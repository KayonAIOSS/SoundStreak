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

    // Pasted lyrics. These are my own example lines, not lyrics.
    private fun lyric(line: String) = dict.readLine(line).joinToString("") { t ->
        if (t.note) "<${t.text}>" else t.ruby.joinToString("") { (x, r) -> if (r.isNullOrEmpty()) x else "$x($r)" }
    }

    @Test fun bracketReadingsGoOverTheKanji() {
        assertEquals("本気(まじ)で行(い)く", lyric("本気(マジ)で行く"))
        assertEquals("運命(さだめ)だよ", lyric("運命（さだめ）だよ"))
        assertEquals("食(た)べた", lyric("食(た)べた"))
        assertEquals("黎明(れいめい)の朝(あさ)", lyric("黎明(れいめい)の朝"))
        val t = dict.readLine("本気(マジ)で").first()
        assertEquals("本気", t.hit!!.base)
        assertEquals("まじ", t.sung)
    }

    @Test fun singerTagsBecomeNotes() {
        assertEquals("<【麻衣】>今日(きょう)は", lyric("【麻衣】今日は"))
        assertEquals("<Mai:>今日(きょう)は", lyric("Mai: 今日は"))
        assertEquals("<[Chorus]>", lyric("[Chorus]"))
    }

    @Test fun backingVocalsInBracketsAreStillWords() {
        val ws = dict.readLine("(ずっと)待ってる").filter { it.hit != null }.map { it.hit!!.base }
        assertEquals(listOf("ずっと", "待つ"), ws)
        assert(dict.readLine("Hello world").none { it.hit != null })
    }
}
