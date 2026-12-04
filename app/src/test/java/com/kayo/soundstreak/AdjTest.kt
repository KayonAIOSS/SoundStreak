package com.kayo.soundstreak

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class AdjTest {
    private fun k(adj: String, f: AForm) = AdjConj.of(ADJECTIVES.first { it.kanji == adj }, f).kanji

    @Test fun iAdjectives() {
        assertEquals("高いです", k("高い", AForm.POLITE))
        assertEquals("高くない", k("高い", AForm.NEG))
        assertEquals("高かった", k("高い", AForm.PAST))
        assertEquals("高くなかった", k("高い", AForm.PAST_NEG))
        assertEquals("高くないです", k("高い", AForm.POLITE_NEG))
        assertEquals("高かったです", k("高い", AForm.POLITE_PAST))
        assertEquals("高くて", k("高い", AForm.TE))
        assertEquals("高く", k("高い", AForm.ADVERB))
        assertEquals("高そう", k("高い", AForm.SOU))
        assertEquals("高ければ", k("高い", AForm.BA))
        assertEquals("高かったら", k("高い", AForm.TARA))
        assertEquals("面白くない", k("面白い", AForm.NEG))
    }

    @Test fun ii() {
        assertEquals("いいです", k("いい", AForm.POLITE))
        assertEquals("よくない", k("いい", AForm.NEG))
        assertEquals("よかった", k("いい", AForm.PAST))
        assertEquals("よくて", k("いい", AForm.TE))
        assertEquals("よさそう", k("いい", AForm.SOU))
        assertEquals("よければ", k("いい", AForm.BA))
        assertEquals("かっこよくない", k("かっこいい", AForm.NEG))
        assertEquals("かっこよかった", k("かっこいい", AForm.PAST))
    }

    @Test fun naAdjectives() {
        assertEquals("静かです", k("静か", AForm.POLITE))
        assertEquals("静かじゃない", k("静か", AForm.NEG))
        assertEquals("静かだった", k("静か", AForm.PAST))
        assertEquals("静かじゃなかった", k("静か", AForm.PAST_NEG))
        assertEquals("静かでした", k("静か", AForm.POLITE_PAST))
        assertEquals("静かな〜", k("静か", AForm.NOUN_MOD))
        assertEquals("静かで", k("静か", AForm.TE))
        assertEquals("静かに", k("静か", AForm.ADVERB))
        assertEquals("静かなら", k("静か", AForm.BA))
        assertEquals("嫌いじゃない", k("嫌い", AForm.NEG))
        assertEquals("きれいだった", k("きれい", AForm.PAST))
    }

    @Test fun mistakes() {
        val takai = ADJECTIVES.first { it.kanji == "高い" }
        assert(Word("高いでした", "たかいでした") in AdjConj.mistakes(takai, AForm.POLITE_PAST))
        val kirei = ADJECTIVES.first { it.kanji == "きれい" }
        assert(Word("きれくない", "きれくない") in AdjConj.mistakes(kirei, AForm.NEG))
        for (a in ADJECTIVES) for (f in AForm.entries) assertFalse("${a.kanji} $f", AdjConj.of(a, f) in AdjConj.mistakes(a, f))
    }
}
