package com.shimul.key

object Phonetic {
    private val map = mapOf(
        "kh" to "খ","gh" to "ঘ","ch" to "চ","chh" to "ছ","jh" to "ঝ","th" to "থ","dh" to "ধ","ph" to "ফ","bh" to "ভ","sh" to "শ","ng" to "ং","ny" to "ঞ",
        "k" to "ক","g" to "গ","c" to "চ","j" to "জ","T" to "ট","Th" to "ঠ","D" to "ড","Dh" to "ঢ","N" to "ণ","t" to "ত","d" to "দ","n" to "ন","p" to "প","f" to "ফ","b" to "ব","v" to "ভ","m" to "ম","z" to "য","r" to "র","l" to "ল","s" to "স","h" to "হ","R" to "ড়","y" to "য়","w" to "ও","x" to "ক্স","q" to "ক",
        "aa" to "া","a" to "া","i" to "ি","ii" to "ী","ee" to "ী","u" to "ু","oo" to "ূ","U" to "ূ","e" to "ে","oi" to "ৈ","o" to "ো","ou" to "ৌ","ri" to "ৃ",
        "0" to "০","1" to "১","2" to "২","3" to "৩","4" to "৪","5" to "৫","6" to "৬","7" to "৭","8" to "৮","9" to "৯"
    )
    private val consonants=setOf("ক","খ","গ","ঘ","চ","ছ","জ","ঝ","ট","ঠ","ড","ঢ","ণ","ত","থ","দ","ধ","ন","প","ফ","ব","ভ","ম","য","র","ল","শ","স","হ","ড়")
    fun convert(input:String):String {
        val keys=map.keys.sortedByDescending { it.length }
        val out=StringBuilder(); var i=0; var previousConsonant=false
        while(i<input.length){
            val match=keys.firstOrNull { input.startsWith(it,i) }
            if(match==null){out.append(input[i]);i++;previousConsonant=false;continue}
            val value=map[match]!!
            if(value in listOf("া","ি","ী","ু","ূ","ে","ৈ","ো","ৌ","ৃ") && !previousConsonant) {
                out.append(when(value){"া"->"আ";"ি"->"ই";"ী"->"ঈ";"ু"->"উ";"ূ"->"ঊ";"ে"->"এ";"ৈ"->"ঐ";"ো"->"ও";"ৌ"->"ঔ";else->"ঋ"})
            } else out.append(value)
            previousConsonant=value in consonants
            i+=match.length
        }
        return out.toString()
    }
}
