package com.shimul.key

import java.util.Locale

/**
 * Transliteration table follows the user's strict case-sensitive specification.
 * A preceding '*' is an explicit modifier (for example *t, *a and *g).
 */
object Phonetic {
    private val tokens = linkedMapOf(
        // Explicit modifiers and conjuncts
        "*t" to "ৎ", "*l" to "ঃ", "*a" to "ঁ", "*g" to "্",
        "TH" to "ৎ", "HH" to "ঃ", "ff" to "ঃ", "xx" to "ঁ", "A" to "ঁ",
        "kkh" to "ক্ষ", "gg" to "জ্ঞ",

        // Multi-letter consonants (case is significant)
        "kh" to "খ", "gh" to "ঘ", "ch" to "ছ", "jh" to "ঝ",
        "th" to "থ", "dh" to "ধ", "ph" to "ফ", "bh" to "ভ",
        "sh" to "শ", "Ng" to "ঙ", "NG" to "ঞ", "Sh" to "ষ", "SH" to "ষ",
        "Th" to "ঠ", "Dh" to "ঢ", "Rh" to "ঢ়",

        // Vowels: value before | is independent, after | is kar
        "rri" to "ঋ|ৃ", "OI" to "ঐ|ৈ", "OU" to "ঔ|ৌ",
        "I" to "ঈ|ী", "U" to "ঊ|ূ", "O" to "ও|ো",
        "a" to "আ|া", "i" to "ই|ি", "u" to "উ|ু",
        "e" to "এ|ে", "o" to "অ|",

        // Single-letter consonants
        "c" to "চ", "j" to "জ", "T" to "ট", "D" to "ড", "N" to "ণ",
        "R" to "ড়", "S" to "শ",
        "k" to "ক", "g" to "গ", "t" to "ত", "d" to "দ", "n" to "ন",
        "p" to "প", "f" to "ফ", "b" to "ব", "v" to "ভ", "m" to "ম",
        "z" to "য", "r" to "র", "l" to "ল", "s" to "স", "h" to "হ",
        "y" to "য়", "w" to "ব", "ng" to "ং"
    )

    private val commonWords = mapOf(
        "ami" to "আমি", "amra" to "আমরা", "amar" to "আমার", "amader" to "আমাদের",
        "amake" to "আমাকে", "tumi" to "তুমি", "tomar" to "তোমার", "apni" to "আপনি",
        "apnar" to "আপনার", "se" to "সে", "tara" to "তারা", "eta" to "এটা",
        "ota" to "ওটা", "ki" to "কি", "kno" to "কেন", "keno" to "কেন",
        "kemon" to "কেমন", "bhalo" to "ভালো", "valo" to "ভালো", "kharap" to "খারাপ",
        "bangla" to "বাংলা", "bangladesh" to "বাংলাদেশ", "dhaka" to "ঢাকা",
        "naam" to "নাম", "nam" to "নাম", "hoy" to "হয়", "ache" to "আছে",
        "achi" to "আছি", "aso" to "আসো", "asen" to "আসেন", "korbo" to "করব",
        "koro" to "করো", "koren" to "করেন", "kore" to "করে", "kora" to "করা",
        "korte" to "করতে", "korsi" to "করেছি", "korchi" to "করছি",
        "jacchi" to "যাচ্ছি", "jabo" to "যাব", "hobe" to "হবে",
        "hoyechhe" to "হয়েছে", "dhonnobad" to "ধন্যবাদ", "assalamu" to "আসসালামু",
        "salam" to "সালাম", "shimul" to "শিমুল", "ajke" to "আজকে",
        "ekhon" to "এখন", "onek" to "অনেক", "sob" to "সব", "shob" to "সব",
        "kisu" to "কিছু", "kichu" to "কিছু", "theke" to "থেকে", "sathe" to "সাথে",
        "jonno" to "জন্য", "ebong" to "এবং", "na" to "না", "ha" to "হ্যাঁ",
        "hya" to "হ্যাঁ", "please" to "প্লিজ"
    )

    fun convert(input: String, caseSensitive: Boolean = true): String {
        if (input.isEmpty()) return input
        if (!caseSensitive) {
            commonWords[input.lowercase(Locale.ROOT)]?.let { return it }
        } else if (input == input.lowercase(Locale.ROOT)) {
            commonWords[input]?.let { return it }
        }

        val source = if (caseSensitive) input else input.lowercase(Locale.ROOT)
        val map = if (caseSensitive) tokens else buildInsensitiveTokens()
        val ordered = map.keys.sortedByDescending { it.length }
        val out = StringBuilder()
        var i = 0
        var hasConsonant = false

        while (i < source.length) {
            val ch = source[i]
            if (ch.isWhitespace() || (!ch.isLetter() && ch != '*')) {
                out.append(ch)
                i++
                hasConsonant = false
                continue
            }

            val token = ordered.firstOrNull { source.startsWith(it, i) }
            if (token == null) {
                out.append(ch)
                i++
                hasConsonant = false
                continue
            }

            val value = map[token] ?: token
            if ('|' in value) {
                val split = value.split('|', limit = 2)
                out.append(if (hasConsonant) split[1] else split[0])
                hasConsonant = false
            } else if (token == "w" || token == "z") {
                if (hasConsonant) out.append(if (token == "w") "্ব" else "্য")
                else out.append(value)
                hasConsonant = false
            } else if (token == "*g") {
                out.append("্")
                hasConsonant = false
            } else if (token in setOf("*t", "*l", "*a", "TH", "HH", "ff", "xx", "A", "kkh", "gg", "ng")) {
                out.append(value)
                hasConsonant = false
            } else {
                if (hasConsonant) out.append('্')
                out.append(value)
                hasConsonant = true
            }
            i += token.length
        }
        return out.toString()
    }

    private fun buildInsensitiveTokens(): Map<String, String> {
        val result = linkedMapOf<String, String>()
        // Lowercase forms win collisions in insensitive mode; exact case mode remains strict.
        tokens.entries.sortedBy { it.key.any(Char::isUpperCase) }.forEach { (key, value) ->
            result.putIfAbsent(key.lowercase(Locale.ROOT), value)
        }
        return result
    }
}
