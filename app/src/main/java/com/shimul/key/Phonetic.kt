package com.shimul.key

/**
 * Bengali phonetic conversion using the Avro dictionary rules supplied in
 * borno-avrodict.json. The whole active word is reprocessed on each keystroke,
 * so digraphs and conjuncts can be corrected as the user continues typing.
 */
object Phonetic {
    fun convert(input: String, caseSensitive: Boolean = true): String {
        if (input.isEmpty()) return input
        var result = input
        // Avro rules are ordered longest-first to prevent shorter patterns
        // from consuming the beginning of a longer phonetic sequence.
        for ((find, replacement) in BornoAvroPatterns.rules) {
            if (find.isEmpty()) continue
            val flags = if (caseSensitive) setOf<RegexOption>() else setOf(RegexOption.IGNORE_CASE)
            result = Regex(Regex.escape(find), flags).replace(result) { replacement }
        }
        return result
    }
}
