package com.shimul.key

import android.content.SharedPreferences
import java.util.Locale
import kotlin.math.abs

object Lexicon {
    private val words = """
a about above accept account across action actually add after again against age ago agree air all allow almost alone along already also always am among an and another answer any anyone anything appear are area around as ask at away back bad be because become been before begin being believe best better between big both boy bring build business but buy by call came can cannot care case change child city class clear close come common company complete computer could country create day deal dear decide did different do does doing done down each early easy education else end enough even ever every example experience eye face fact family far fast feel few find first follow for form found free friend from full fun future game get girl give go good great group grow had hand happen happy hard has have he head health hear help her here high him his history home hope hour house how however i idea if important in inside interest into is it its job just keep kind know language last late later learn leave left less let life light like line list little live long look lot love low made make man many map market may me mean meet member might mile mind minute miss mobile money month more morning most mother move much music must my name near need never new next night no not note now number of off often old on once one only open or order other our out over own page part people person phone place plan play please point possible power present problem product program provide put question quick quite read real reason receive record right room run said same say school second see seem service set she should show side simple since small so some something sound speak start state stay still stop story student study such sure system take talk team tell than thank that the their them then there these they thing think this those though thought three through time to today together too top try turn two type under understand until up use used useful user using usual very video voice wait walk want was watch way we well went were what when where whether which while who why will win with without word work world would write year yes yet you your yourself
able absolutely access accurate active actually add advanced advice afternoon allow answer anyone anything app apply area around audio available awesome basic beautiful become beginner best better black bluetooth book browser button camera careful change choose clipboard cloud code color comfortable command comment communicate community compact compare complete compose confidence connect control convert copy correct correction custom customize data default delete device dictionary different digital download each edit email emoji enable english enough enter error example excellent exercise experience explore family feature feedback file final find first fit fix focus folder follow font format free frequent fresh friend from function future gesture give google grammar great green group guide handle happy hard header height help history home hot how idea improve input install instant international internet issue item keyboard key language large learn left length letter library light line list live local lock long look machine make manual map maximum memory message microphone minimal mode modern more most move name natural need network new next nice night no notification number offline old one online open option output package page panel paragraph paste personal phone phonetic phrase picture place platform play please predictive prefer premium press previous privacy process profile progress pronounce provide punctuation quick quiet quote read recognition recognize record reliable replace reply request result right rule run save screen search select service setting shape share shift shortcut show sign simple smart smooth software sound source space speech spell spelling start status storage suggestion support switch system text theme thing think time title toggle tool touch translate type typing ui understand update useful user value verify version voice vowel wait want web welcome widget window word work workflow world write writing
""".trimIndent().lowercase(Locale.ROOT).split(Regex("\\s+")).toSet()

    private val fixes = mapOf(
        "teh" to "the", "adn" to "and", "taht" to "that", "thier" to "their",
        "becuase" to "because", "recieve" to "receive", "seperate" to "separate",
        "definately" to "definitely", "woudl" to "would", "yuo" to "you",
        "dont" to "don't", "doesnt" to "doesn't", "isnt" to "isn't",
        "cant" to "can't", "wont" to "won't", "im" to "I'm",
        "ive" to "I've", "youre" to "you're", "theyre" to "they're",
        "didnt" to "didn't", "shouldnt" to "shouldn't", "couldnt" to "couldn't"
    )
    private val nextWords = mapOf(
        "good" to listOf("morning","afternoon","evening","night","luck","job"),
        "how" to listOf("are","is","do","was","much","many"),
        "thank" to listOf("you","you!"),
        "see" to listOf("you","the","if"),
        "i" to listOf("am","will","have","think","want","can"),
        "in" to listOf("the","a","my","this"),
        "on" to listOf("the","my","your","this"),
        "please" to listOf("help","send","let","check"),
        "have" to listOf("a","the","been","to","you"),
        "are" to listOf("you","we","they","there"),
        "what" to listOf("is","are","do","about","happened")
    )

    fun suggest(prefix: String, prefs: SharedPreferences, previousWord: String = ""): List<String> {
        val p = prefix.lowercase(Locale.ROOT)
        if (p.isBlank()) return nextWords[previousWord.lowercase(Locale.ROOT)].orEmpty().take(3)
        val custom = customWords(prefs)
        val exact = (custom + words).asSequence()
            .filter { it.startsWith(p) && it != p }
            .sortedWith(compareBy<String> { frequencyRank[it] ?: 1000 }.thenBy { it.length })
            .take(3).toList()
        if (exact.isNotEmpty()) return exact
        if (p.length < 4) return listOf(prefix)
        val candidates = (custom + words).asSequence()
            .filter { abs(it.length - p.length) <= 1 && it.firstOrNull() == p.firstOrNull() }
            .map { it to distance(p, it) }.filter { it.second == 1 }
            .sortedWith(compareBy<Pair<String,Int>> { frequencyRank[it.first] ?: 1000 }.thenBy { it.first })
            .take(3).map { it.first }.toList()
        return candidates.ifEmpty { listOf(prefix) }
    }

    fun correct(word: String, prefs: SharedPreferences): String {
        val raw = word.trim()
        if (raw.length < 3) return raw
        val lower = raw.lowercase(Locale.ROOT)
        val custom = customWords(prefs)
        if (lower in custom || lower in words) return raw
        fixes[lower]?.let { return preserveCase(raw, it) }
        if (lower.length > 8) return raw
        val candidates = words.asSequence()
            .filter { abs(it.length - lower.length) <= 1 && it.firstOrNull() == lower.firstOrNull() }
            .map { it to distance(lower, it) }
            .filter { it.second == 1 }
            .sortedBy { frequencyRank[it.first] ?: 1000 }
            .take(2).toList()
        if (candidates.size != 1) return raw
        val suggestion = candidates.first().first
        return if ((frequencyRank[suggestion] ?: 1000) < 80) preserveCase(raw, suggestion) else raw
    }

    private fun customWords(prefs: SharedPreferences): Set<String> =
        prefs.getString("dictionary", "").orEmpty()
            .split(",", "\\n", ";").map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotBlank() }.toSet()

    private fun preserveCase(original: String, replacement: String): String =
        if (original.firstOrNull()?.isUpperCase() == true) replacement.replaceFirstChar { it.uppercase() } else replacement

    private fun distance(a: String, b: String): Int {
        if (abs(a.length - b.length) > 1) return 3
        var prev = IntArray(b.length + 1) { it }
        for (i in a.indices) {
            val cur = IntArray(b.length + 1); cur[0] = i + 1
            for (j in b.indices) cur[j + 1] = minOf(cur[j] + 1, prev[j + 1] + 1, prev[j] + if (a[i] == b[j]) 0 else 1)
            prev = cur
        }
        return prev[b.length]
    }

    private val frequencyRank = listOf(
        "the","and","you","that","for","with","this","have","are","your","not","but","was","can","will","from",
        "they","what","when","how","good","about","there","would","their","please","thank","hello","today","people"
    ).withIndex().associate { it.value to it.index }
}
