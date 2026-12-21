package com.shimul.key

import java.util.Locale

/**
 * Independent phonetic transliterator based on the user's supplied key table.
 * Case-sensitive mode preserves uppercase distinctions (I/ঈ, U/ঊ, O/ও, OI/ঐ, OU/ঔ).
 * In case-insensitive mode uppercase input is folded to lowercase.
 * A leading * is the long-press modifier for the special forms in the table.
 */
object Phonetic {
    private val special = mapOf(
        "*t" to "ৎ", "TH" to "ৎ", "ng" to "ং",
        "*l" to "ঃ", "ff" to "ঃ", "HH" to "ঃ",
        "xx" to "ঁ", "A" to "ঁ", "*a" to "ঁ",
        "*g" to "্"
    )

    private val consonants = mapOf(
        "kh" to "খ", "gh" to "ঘ", "ch" to "ছ", "jh" to "ঝ",
        "th" to "থ", "dh" to "ধ", "ph" to "ফ", "bh" to "ভ",
        "sh" to "শ", "Ng" to "ঙ", "NG" to "ঞ", "Sh" to "ষ", "SH" to "ষ",
        "c" to "চ", "j" to "জ",
        "T" to "ট", "Th" to "ঠ", "D" to "ড", "Dh" to "ঢ", "N" to "ণ",
        "R" to "ড়", "Rh" to "ঢ়", "S" to "শ", "Sh" to "ষ",
        "k" to "ক", "g" to "গ", "t" to "ত", "d" to "দ", "n" to "ন",
        "p" to "প", "f" to "ফ", "b" to "ব", "v" to "ভ", "m" to "ম",
        "z" to "য", "r" to "র", "l" to "ল", "s" to "স", "h" to "হ",
        "y" to "য়", "w" to "ও"
    )

    // Pair(first = independent vowel, second = dependent vowel sign).
    private val vowels = mapOf(
        "a" to ("আ" to "া"), "i" to ("ই" to "ি"), "I" to ("ঈ" to "ী"),
        "u" to ("উ" to "ু"), "U" to ("ঊ" to "ূ"), "rri" to ("ঋ" to "ৃ"),
        "e" to ("এ" to "ে"), "OI" to ("ঐ" to "ৈ"),
        "o" to ("ও" to "ো"), "O" to ("ও" to "ো"), "OU" to ("ঔ" to "ৌ")
    )

    private val exact = mapOf(
        "ami" to "আমি", "amra" to "আমরা", "amar" to "আমার", "amake" to "আমাকে",
        "tumi" to "তুমি", "tomar" to "তোমার", "apni" to "আপনি", "apnar" to "আপনার",
        "se" to "সে", "tara" to "তারা", "eta" to "এটা", "ota" to "ওটা",
        "ki" to "কি", "kno" to "কেন", "keno" to "কেন", "kemon" to "কেমন",
        "bhalo" to "ভালো", "valo" to "ভালো", "kharap" to "খারাপ",
        "bangla" to "বাংলা", "bangladesh" to "বাংলাদেশ", "dhaka" to "ঢাকা",
        "naam" to "নাম", "nam" to "নাম", "hoy" to "হয়", "ache" to "আছে",
        "achi" to "আছি", "aso" to "আসো", "asen" to "আসেন", "korbo" to "করব",
        "koro" to "করো", "koren" to "করেন", "kore" to "করে", "kora" to "করা",
        "korte" to "করতে", "korsi" to "করেছি", "korchi" to "করছি",
        "jacchi" to "যাচ্ছি", "jabo" to "যাব", "hobe" to "হবে",
        "hoyechhe" to "হয়েছে", "dhonnobad" to "ধন্যবাদ",
        "assalamu" to "আসসালামু", "salam" to "সালাম", "shimul" to "শিমুল",
        "ajke" to "আজকে", "ekhon" to "এখন", "onek" to "অনেক", "sob" to "সব",
        "shob" to "সব", "kisu" to "কিছু", "kichu" to "কিছু", "theke" to "থেকে",
        "sathe" to "সাথে", "jonno" to "জন্য", "ebong" to "এবং", "na" to "না",
        "ha" to "হ্যাঁ", "hya" to "হ্যাঁ", "please" to "প্লিজ"
    )

    fun convert(input: String, caseSensitive: Boolean = true): String {
        if (input.isEmpty()) return input
        val source = if (caseSensitive) input else input.lowercase(Locale.ROOT)
        val lookupExact = if (caseSensitive) source else source.lowercase(Locale.ROOT)
        exact[lookupExact]?.let { return it }

        val tokenMap = LinkedHashMap<String, String>()
        special.forEach { (k, v) -> tokenMap[k] = v }
        consonants.forEach { (k, v) -> tokenMap[k] = v }
        vowels.forEach { (k, v) -> tokenMap[k] = v.first + "|" + v.second }
        if (!caseSensitive) {
            (consonants + vowels.mapValues { it.value.first + "|" + it.value.second }).forEach { (k, v) ->
                tokenMap.putIfAbsent(k.lowercase(Locale.ROOT), v)
            }
        }
        val tokens = tokenMap.keys.sortedByDescending { it.length }
        val out = StringBuilder()
        var i = 0
        var lastWasConsonant = false
        while (i < source.length) {
            val ch = source[i]
            if (ch.isWhitespace() || !ch.isLetter() && ch != '*') {
                out.append(ch); i++; lastWasConsonant = false; continue
            }
            val token = tokens.firstOrNull { source.startsWith(it, i) }
            if (token == null) {
                out.append(ch); i++; lastWasConsonant = false; continue
            }
            val value = tokenMap[token]!!
            if (value.contains('|')) {
                val parts = value.split('|', limit = 2)
                out.append(if (lastWasConsonant) parts[1] else parts[0])
                lastWasConsonant = false
            } else if (token in special) {
                out.append(value); lastWasConsonant = false
            } else if ((token == "w" || token == "z") && lastWasConsonant) {
                out.append(if (token == "w") "্ব" else "্য")
                lastWasConsonant = false
            } else {
                if (lastWasConsonant) out.append('্')
                out.append(value); lastWasConsonant = true
            }
            i += token.length
        }
        return out.toString()
    }
}
