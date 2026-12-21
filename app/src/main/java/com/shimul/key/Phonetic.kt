package com.shimul.key

import java.util.Locale

object Phonetic {
    private val exact = mapOf(
        "ami" to "আমি", "amra" to "আমরা", "amar" to "আমার", "amake" to "আমাকে",
        "tumi" to "তুমি", "tomar" to "তোমার", "apni" to "আপনি", "apnar" to "আপনার",
        "se" to "সে", "tara" to "তারা", "eta" to "এটা", "ota" to "ওটা",
        "ki" to "কি", "kno" to "কেন", "keno" to "কেন", "kemon" to "কেমন",
        "bhalo" to "ভালো", "valo" to "ভালো", "kharap" to "খারাপ",
        "bangla" to "বাংলা", "bangladesh" to "বাংলাদেশ", "dhaka" to "ঢাকা",
        "amar" to "আমার", "naam" to "নাম", "nam" to "নাম", "hoy" to "হয়",
        "ache" to "আছে", "achi" to "আছি", "aso" to "আসো", "asen" to "আসেন",
        "korbo" to "করব", "koro" to "করো", "koren" to "করেন", "kore" to "করে",
        "kora" to "করা", "korte" to "করতে", "korsi" to "করেছি", "korchi" to "করছি",
        "jacchi" to "যাচ্ছি", "jabo" to "যাব", "hobe" to "হবে", "hoyechhe" to "হয়েছে",
        "dhonnobad" to "ধন্যবাদ", "assalamu" to "আসসালামু", "salam" to "সালাম",
        "shimul" to "শিমুল", "ajke" to "আজকে", "ekhon" to "এখন", "onek" to "অনেক",
        "sob" to "সব", "shob" to "সব", "kisu" to "কিছু", "kichu" to "কিছু",
        "theke" to "থেকে", "sathe" to "সাথে", "jonno" to "জন্য", "ebong" to "এবং",
        "na" to "না", "ha" to "হ্যাঁ", "hya" to "হ্যাঁ", "please" to "প্লিজ"
    )

    private val consonants = mapOf(
        "kh" to "খ", "gh" to "ঘ", "chh" to "ছ", "ch" to "চ", "jh" to "ঝ",
        "th" to "থ", "dh" to "ধ", "ph" to "ফ", "bh" to "ভ", "sh" to "শ",
        "ng" to "ঙ", "ny" to "ঞ", "k" to "ক", "g" to "গ", "j" to "জ",
        "t" to "ত", "d" to "দ", "n" to "ন", "p" to "প", "f" to "ফ",
        "b" to "ব", "v" to "ভ", "m" to "ম", "z" to "য", "r" to "র",
        "l" to "ল", "s" to "স", "h" to "হ", "y" to "য়", "w" to "ও",
        "x" to "ক্স", "q" to "ক", "c" to "চ"
    )
    private val vowels = mapOf(
        "aa" to Pair("আ", "া"), "a" to Pair("আ", "া"),
        "ii" to Pair("ঈ", "ী"), "ee" to Pair("ঈ", "ী"), "i" to Pair("ই", "ি"),
        "uu" to Pair("ঊ", "ূ"), "oo" to Pair("ঊ", "ূ"), "u" to Pair("উ", "ু"),
        "oi" to Pair("ঐ", "ৈ"), "ou" to Pair("ঔ", "ৌ"),
        "e" to Pair("এ", "ে"), "o" to Pair("ও", "ো"), "ri" to Pair("ঋ", "ৃ")
    )
    private val independentVowels = setOf("অ", "আ", "ই", "ঈ", "উ", "ঊ", "এ", "ঐ", "ও", "ঔ", "ঋ")

    fun convert(input: String): String {
        val clean = input.lowercase(Locale.ROOT).trim()
        exact[clean]?.let { return it }
        val keys = (consonants.keys + vowels.keys).sortedByDescending { it.length }
        val out = StringBuilder()
        var i = 0
        var lastWasConsonant = false
        while (i < clean.length) {
            val ch = clean[i]
            if (ch.isWhitespace() || !ch.isLetter()) {
                out.append(ch); i++; lastWasConsonant = false; continue
            }
            val token = keys.firstOrNull { clean.startsWith(it, i) }
            if (token == null) {
                out.append(ch); i++; lastWasConsonant = false; continue
            }
            val vowel = vowels[token]
            if (vowel != null) {
                out.append(if (lastWasConsonant) vowel.second else vowel.first)
                lastWasConsonant = false
            } else {
                if (lastWasConsonant) out.append('্')
                out.append(consonants[token])
                lastWasConsonant = true
            }
            i += token.length
        }
        return out.toString()
    }
}
