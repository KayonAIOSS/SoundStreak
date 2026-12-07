package com.kayo.soundstreak

import android.content.Context
import org.json.JSONObject

enum class Fit { SAME, CLOSE, BRANCH, ODD }

/** A piece of a kanji and its name. */
data class Part(val glyph: String, val name: String)

data class Member(val kanji: String, val reading: String, val meaning: String, val fit: Fit, val parts: List<Part> = emptyList())

/** A word written with two or more kanji. */
data class Compound(val word: String, val reading: String, val meaning: String)

data class Family(
    val id: Int,
    val base: String,
    val sound: String,
    val meaning: String,
    val note: String,
    val members: List<Member>,
) {
    val hasBranches get() = members.any { it.fit == Fit.BRANCH }
    /** A base written as words (no character of its own) rather than one glyph. */
    val baseIsText get() = base.codePointCount(0, base.length) > 1
    private val score get() = members.count { it.fit == Fit.SAME || it.fit == Fit.CLOSE }

    companion object {
        /** Most payoff first: families that follow the rule, biggest first; branchy ones after. */
        val ORDER: Comparator<Family> = compareBy<Family> { it.hasBranches }
            .thenByDescending { it.score }
            .thenBy { it.id }
    }
}

data class MeaningPart(val glyph: String, val meaning: String)

class KanjiData(val families: List<Family>, val meaningParts: List<MeaningPart>, val compounds: List<Compound>) {
    val allReadings: List<String> =
        families.flatMap { f -> listOf(f.sound) + f.members.map { it.reading } }.distinct()

    companion object {
        fun load(context: Context): KanjiData {
            val text = context.assets.open("kanji.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val root = JSONObject(text)
            val fams = root.getJSONArray("families")
            val families = (0 until fams.length()).map { i ->
                val f = fams.getJSONObject(i)
                val ms = f.getJSONArray("members")
                Family(
                    id = i,
                    base = f.getString("base"),
                    sound = f.getString("sound"),
                    meaning = f.getString("meaning"),
                    note = f.getString("note"),
                    members = (0 until ms.length()).map { j ->
                        val m = ms.getJSONObject(j)
                        val ps = m.optJSONArray("p")
                        val parts = if (ps == null) emptyList() else (0 until ps.length()).map { n ->
                            val p = ps.getJSONArray(n); Part(p.getString(0), p.getString(1))
                        }
                        Member(m.getString("k"), m.getString("r"), m.getString("m"), Fit.valueOf(m.getString("f").uppercase()), parts)
                    },
                )
            }.sortedWith(Family.ORDER)
            val parts = root.getJSONArray("meaningParts")
            val meaningParts = (0 until parts.length()).map {
                val p = parts.getJSONObject(it)
                MeaningPart(p.getString("k"), p.getString("m"))
            }
            val cs = root.optJSONArray("compounds")
            val compounds = if (cs == null) emptyList() else (0 until cs.length()).map {
                val c = cs.getJSONObject(it)
                Compound(c.getString("w"), c.getString("r"), c.getString("m"))
            }
            return KanjiData(families, meaningParts, compounds)
        }
    }
}

/** Which families are marked "got it". Kept on the phone only. */
class GotStore(context: Context) {
    private val prefs = context.getSharedPreferences("soundstreak", Context.MODE_PRIVATE)
    fun load(): Set<String> {
        mergeOld(prefs, "got", KEY)
        return prefs.getStringSet(KEY, emptySet())!!.toSet()
    }
    fun save(got: Set<String>) = prefs.edit().putStringSet(KEY, got.toSet()).apply()
    private companion object { const val KEY = "got2" }
}

/**
 * Brings marks made under an old key into its replacement, once. The "got" families and
 * "knownAdjForms" marks were only ever set by taps in the app, so they come back; a 2026-12-06
 * update had moved them to new keys and hid them.
 */
fun mergeOld(prefs: android.content.SharedPreferences, old: String, new: String) {
    val flag = "merged:$old"
    if (prefs.getBoolean(flag, false)) return
    val merged = prefs.getStringSet(new, emptySet())!! + prefs.getStringSet(old, emptySet())!!
    prefs.edit().putStringSet(new, merged.toSet()).putBoolean(flag, true).commit()
}

/** Small string-set settings kept on the phone. */
class Prefs(context: Context) {
    private val prefs = context.getSharedPreferences("soundstreak", Context.MODE_PRIVATE)
    fun names(key: String, default: Set<String>): Set<String> = prefs.getStringSet(key, null)?.toSet() ?: default
    fun mergeOld(old: String, new: String) = mergeOld(prefs, old, new)
    fun save(key: String, names: Set<String>) = prefs.edit().putStringSet(key, names.toSet()).apply()
}
