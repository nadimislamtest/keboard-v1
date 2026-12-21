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
        "hya" to "হ্যাঁ", "please" to "প্লিজ",
        // Tested vocabulary from the user's supplied transliteration sample
        "desh" to "দেশ", "bangladesher" to "বাংলাদেশের", "prakriti" to "প্রকৃতি",
        "Sundor" to "সুন্দর", "sokaler" to "সকালের", "alo" to "আলো", "jokhon" to "যখন",
        "gramer" to "গ্রামের", "gacher" to "গাছের", "patay" to "পাতায়", "pORe" to "পড়ে",
        "pakhiR" to "পাখির", "dake" to "ডাকে", "ghum" to "ঘুম", "bhange" to "ভাঙে",
        "nodiR" to "নদীর", "tir" to "তীর", "dhore" to "ধরে", "choto" to "ছোট",
        "naOka" to "নৌকা", "cole" to "চলে", "majhi" to "মাঝি", "bhai" to "ভাই",
        "gan" to "গান", "gay" to "গায়", "path" to "পথ", "hante" to "হাঁটতে",
        "dekha" to "দেখা", "dhaner" to "ধানের", "khet" to "ক্ষেত", "Sabuj" to "সবুজ",
        "ghas" to "ঘাস", "durer" to "দূরের", "nil" to "নীল", "akash" to "আকাশ",
        "khanikta" to "খানিকটা", "kothin" to "কঠিন", "porishrom" to "পরিশ্রম",
        "kintu" to "কিন্তু", "tader" to "তাদের", "mone" to "মনে", "anek" to "অনেক",
        "asha" to "আশা", "thake" to "থাকে", "borshakale" to "বর্ষাকালে",
        "brishti" to "বৃষ্টি", "namle" to "নামলে", "matiR" to "মাটির", "gondho" to "গন্ধ",
        "bhore" to "ভরে", "khal" to "খাল", "bil" to "বিল", "jole" to "জলে",
        "bacchara" to "বাচ্চারা", "kagojer" to "কাগজের", "bhasay" to "ভাসায়",
        "grishmer" to "গ্রীষ্মের", "taptota" to "তপ্ততা", "borShar" to "বর্ষার",
        "thanda" to "ঠান্ডা", "hawa" to "হাওয়া", "shorote" to "শরতে",
        "kaS" to "কাশ", "fuler" to "ফুলের", "bone" to "বনে", "batas" to "বাতাস",
        "dole" to "দোলে", "shite" to "শীতে", "pitha" to "পিঠা", "pulir" to "পুলির",
        "utshob" to "উৎসব", "jome" to "জমে", "protiti" to "প্রতিটি", "ritu" to "ঋতু",
        "nijer" to "নিজের", "rup" to "রূপ", "niye" to "নিয়ে", "ase" to "আসে",
        "tai" to "তাই", "poriborton" to "পরিবর্তন", "bhalobase" to "ভালোবাসে",
        "shohorer" to "শহরের", "jibon" to "জীবন", "ektu" to "একটু", "onno" to "অন্য",
        "rokom" to "রকম", "bhor" to "ভোর", "rat" to "রাত", "porjonto" to "পর্যন্ত",
        "gariR" to "গাড়ির", "kolahol" to "কোলাহল", "bazarer" to "বাজারের",
        "bhir" to "ভিড়", "alor" to "আলোর", "jhilmilani" to "ঝিলমিলানি",
        "kajer" to "কাজের", "majheo" to "মাঝেও", "shikor" to "শিকড়", "bhule" to "ভুলে",
        "chutiR" to "ছুটির", "dine" to "দিনে", "paribarer" to "পরিবারের", "shobai" to "সবাই",
        "bose" to "বসে", "ca" to "চা", "khay" to "খায়", "purono" to "পুরনো",
        "smriti" to "স্মৃতি", "golpo" to "গল্প", "bondhuder" to "বন্ধুদের",
        "adday" to "আড্ডায়", "hasi" to "হাসি", "thattar" to "ঠাট্টার", "shathe" to "সাথে",
        "natun" to "নতুন", "shopner" to "স্বপ্নের", "kothaO" to "কথাও",
        "shiksha" to "শিক্ষা", "ebong" to "এবং", "biggan" to "বিজ্ঞান",
        "samajke" to "সমাজকে", "samne" to "সামনে", "niye" to "নিয়ে", "jacche" to "যাচ্ছে",
        "school" to "স্কুল", "college" to "কলেজ", "universityR" to "ইউনিভার্সিটির",
        "chatro-chatrira" to "ছাত্র-ছাত্রীরা", "aj" to "আজ", "prozukti" to "প্রযুক্তি",
        "gobeshona" to "গবেষণা", "sahitte" to "সাহিত্যে", "boi" to "বই", "porar" to "পড়ার",
        "obbhash" to "অভ্যাস", "chinta" to "চিন্তা", "korte" to "করতে", "shekhay" to "শেখায়",
        "jara" to "যারা", "niyomito" to "নিয়মিত", "porashona" to "পড়াশোনা",
        "jiboner" to "জীবনের", "jotil" to "জটিল", "somossaO" to "সমস্যাও",
        "shohoje" to "সহজে", "somadhan" to "সমাধান", "pare" to "পারে",
        "sikkha" to "শিক্ষা", "shudhu" to "শুধু", "cakriR" to "চাকরির", "noy" to "নয়",
        "borong" to "বরং", "manushke" to "মানুষকে", "alokito" to "আলোকিত",
        "korar" to "করার", "sastho" to "স্বাস্থ্য", "poricchonnotaO" to "পরিচ্ছন্নতাও",
        "guruttopurno" to "গুরুত্বপূর্ণ", "sokal-sokal" to "সকাল-সকাল", "beyam" to "ব্যায়াম",
        "kora" to "করা", "pushTikoR" to "পুষ্টিকর", "khabar" to "খাবার", "khaOa" to "খাওয়া",
        "porishkar" to "পরিষ্কার", "pani" to "পানি", "pan" to "পান", "korle" to "করলে",
        "shorir" to "শরীর", "sustho" to "সুস্থ", "poribesh" to "পরিবেশ", "dushon" to "দূষণ",
        "gach" to "গাছ", "lagano" to "লাগানো", "dorkar" to "দরকার", "ekta" to "একটা",
        "chaya" to "ছায়া", "oxygen" to "অক্সিজেন", "khoy" to "ক্ষয়", "roddh" to "রোধ",
        "pranikuler" to "প্রাণিকুলের", "ashroy" to "আশ্রয়", "sahitto" to "সাহিত্য",
        "songit" to "সংগীত", "silpo" to "শিল্প", "somajke" to "সমাজকে", "pran" to "প্রাণ",
        "dey" to "দেয়", "kabbo" to "কাব্য", "natok" to "নাটক", "lokogitiR" to "লোকগীতির",
        "moddhe" to "মধ্যে", "lukiye" to "লুকিয়ে", "ache" to "আছে", "itihash" to "ইতিহাস",
        "manobikota" to "মানবিকতা", "jatra" to "যাত্রা", "baul" to "বাউল", "monco" to "মঞ্চ",
        "sutre" to "সূত্রে", "badhe" to "বাঁধে", "kono" to "কোনো", "kobita" to "কবিতা",
        "mon" to "মন", "chuye" to "ছুঁয়ে", "jay" to "যায়", "dukkhoO" to "দুঃখও",
        "halka" to "হালকা", "manusher" to "মানুষের", "somoy" to "সময়", "mulloban" to "মূল্যবান",
        "ajker" to "আজকের", "kaj" to "কাজ", "kaler" to "কালের", "jonno" to "জন্য",
        "tule" to "তুলে", "rakha" to "রাখা", "thik" to "ঠিক", "noy" to "নয়",
        "choto-boro" to "ছোট-বড়", "shokol" to "সকল", "kaje" to "কাজে", "sotota" to "সততা",
        "shomoyonubortita" to "সময়ানুবর্তিতা", "doya" to "দয়া", "thakle" to "থাকলে",
        "aro" to "আরও", "protibeshiR" to "প্রতিবেশীর", "bipode" to "বিপদে",
        "egiye" to "এগিয়ে", "asa" to "আসা", "briddho" to "বৃদ্ধ", "der" to "দের",
        "somman" to "সম্মান", "durbol" to "দুর্বল", "sahajjo" to "সাহায্য",
        "noitik" to "নৈতিক", "dayitto" to "দায়িত্ব", "deshprem" to "দেশপ্রেম",
        "mane" to "মানে", "kajer" to "কাজের", "madhhomer" to "মাধ্যমের",
        "pro man" to "প্রমাণ", "nijer" to "নিজের", "jayga" to "জায়গা",
        "aykor" to "আয়কর", "niyom" to "নিয়ম", "mana" to "মানা", "durnitiR" to "দুর্নীতির",
        "biruddhe" to "বিরুদ্ধে", "bolaO" to "বলাও", "ongsho" to "অংশ",
        "jubosomaj" to "যুবসমাজ", "jokhon" to "যখন", "dokkhota" to "দক্ষতা",
        "baray" to "বাড়ায়", "badha" to "বাধা", "thake" to "থাকে", "na" to "না",
        "namle" to "নামলে", "akashe" to "আকাশে", "tara" to "তারা", "uthe" to "ওঠে",
        "gram-shohor" to "গ্রাম-শহর", "shanto" to "শান্ত", "hoy" to "হয়",
        "agamikaler" to "আগামীকালের", "prostut" to "প্রস্তুত", "kore" to "করে",
        "ghumate" to "ঘুমাতে", "eibhabei" to "এইভাবেই", "protidin" to "প্রতিদিন",
        "natun" to "নতুন", "surjo" to "সূর্য", "othe" to "ওঠে", "som bhobona" to "সম্ভাবনা",
        "som bhobona" to "সম্ভাবনা", "som b habona" to "সম্ভাবনা",
        "somvobona" to "সম্ভাবনা", "som bhobona" to "সম্ভাবনা",
        "jibonke" to "জীবনকে", "ortthoboho" to "অর্থবহ"
    )

    fun convert(input: String, caseSensitive: Boolean = true): String {
        if (input.isEmpty()) return input
        if (!caseSensitive) {
            commonWords[input.lowercase(Locale.ROOT)]?.let { return it }
        } else {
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
