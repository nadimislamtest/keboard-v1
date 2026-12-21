package com.shimul.key

/**
 * Kotlin implementation of the original jsAvroPhonetic parser.
 * It scans left-to-right and evaluates Avro's prefix/suffix context rules;
 * applying dictionary replacements globally is not equivalent and corrupts
 * many words (especially vowels, r/rr, O/OI/OU and conjuncts).
 */
object Phonetic {
    fun convert(input: String, caseSensitive: Boolean = true): String {
        if (input.isEmpty()) return input
        val fixed = fixString(input, caseSensitive)
        val out = StringBuilder(fixed.length + 8)
        var cur = 0
        while (cur < fixed.length) {
            val start = cur
            var matched = false
            for (pattern in BornoAvroPatterns.patterns) {
                val end = start + pattern.find.length
                if (end > fixed.length || !fixed.regionMatches(start, pattern.find, 0, pattern.find.length, false)) continue
                var selected: String? = null
                for (rule in pattern.rules) {
                    if (matchesRule(rule, fixed, start, end)) {
                        selected = rule.replace
                        break
                    }
                }
                out.append(selected ?: pattern.replace)
                cur = end
                matched = true
                break
            }
            if (!matched) {
                out.append(fixed[cur])
                cur++
            }
        }
        return out.toString()
    }

    private fun fixString(input: String, caseSensitive: Boolean): String {
        val out = StringBuilder(input.length)
        for (ch in input) {
            val lower = ch.lowercaseChar()
            out.append(if (caseSensitive && BornoAvroPatterns.caseSensitive.indexOf(lower) >= 0) ch else lower)
        }
        return out.toString()
    }

    private fun matchesRule(rule: AvroRule, input: String, start: Int, end: Int): Boolean {
        for (match in rule.matches) {
            val negative = match.scope.startsWith("!")
            val scope = if (negative) match.scope.substring(1) else match.scope
            val prefix = match.type == "prefix"
            val checkAt = if (prefix) start - 1 else end
            val ch = if (checkAt in input.indices) input[checkAt] else '\u0000'
            val accepted = when (scope) {
                "punctuation" -> {
                    val boundary = (prefix && checkAt < 0) || (!prefix && checkAt >= input.length)
                    (boundary || isPunctuation(ch)) xor negative
                }
                "vowel" -> {
                    val inRange = if (prefix) checkAt >= 0 else checkAt < input.length
                    (inRange && isVowel(ch)) xor negative
                }
                "consonant" -> {
                    val inRange = if (prefix) checkAt >= 0 else checkAt < input.length
                    (inRange && isConsonant(ch)) xor negative
                }
                "exact" -> {
                    val from = if (prefix) start - match.value.length else end
                    val to = if (prefix) start else end + match.value.length
                    val exact = from >= 0 && to < input.length && input.substring(from, to) == match.value
                    exact xor negative
                }
                else -> true
            }
            if (!accepted) return false
        }
        return true
    }

    private fun isVowel(ch: Char): Boolean = BornoAvroPatterns.vowels.indexOf(ch.lowercaseChar()) >= 0
    private fun isConsonant(ch: Char): Boolean = BornoAvroPatterns.consonants.indexOf(ch.lowercaseChar()) >= 0
    private fun isPunctuation(ch: Char): Boolean = !isVowel(ch) && !isConsonant(ch)
}
