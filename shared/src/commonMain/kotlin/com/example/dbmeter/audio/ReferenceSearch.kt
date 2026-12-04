package com.example.dbmeter.audio

import kotlin.math.min

/**
 * Розумний офлайн-пошук моделі навушників: порядок слів неважливий, допускаються
 * неповні слова й одруківки. Нічого не вигадує — лише ранжує записи, які вже є в довіднику.
 */
object ReferenceSearch {
    fun normalize(text: String): String {
        val builder = StringBuilder()
        var lastWasSpace = true
        for (ch in text.lowercase()) {
            if (ch.isLetterOrDigit()) {
                builder.append(ch)
                lastWasSpace = false
            } else if (!lastWasSpace) {
                builder.append(' ')
                lastWasSpace = true
            }
        }
        return builder.toString().trim()
    }

    fun tokens(text: String): List<String> {
        val normalized = normalize(text)
        return if (normalized.isEmpty()) emptyList() else normalized.split(' ')
    }

    fun editDistance(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var previous = IntArray(b.length + 1) { it }
        var current = IntArray(b.length + 1)
        for (i in 1..a.length) {
            current[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                current[j] = min(min(current[j - 1] + 1, previous[j] + 1), previous[j - 1] + cost)
            }
            val swap = previous
            previous = current
            current = swap
        }
        return previous[b.length]
    }

    private fun tokenScore(query: String, candidateTokens: List<String>): Double {
        var best = 0.0
        for (candidate in candidateTokens) {
            val score = when {
                candidate == query -> 1.0
                query.length >= 2 && candidate.startsWith(query) -> 0.85
                query.length == 1 && query[0].isDigit() && candidate.startsWith(query) -> 0.6 // "2" ↔ "2nd"
                query.length >= 3 && candidate.contains(query) -> 0.6
                query.length >= 4 &&
                        editDistance(query, candidate) <= (if (query.length >= 7) 2 else 1) -> 0.7
                else -> 0.0
            }
            if (score > best) best = score
        }
        return best
    }

    private fun entryScore(
        queryTokens: List<String>,
        queryNormalized: String,
        spec: ReferenceHeadphoneSpec
    ): Double {
        var best = 0.0
        for (candidate in listOf(spec.name) + spec.aliases) {
            val candidateNormalized = normalize(candidate)
            val candidateTokens = tokens(candidate)
            if (candidateTokens.isEmpty()) continue

            // Кожне слово запиту має знайтись: так не пропонуємо схожу, але іншу модель
            var sum = 0.0
            var allMatched = true
            for (token in queryTokens) {
                val score = tokenScore(token, candidateTokens)
                if (score == 0.0) {
                    allMatched = false
                    break
                }
                sum += score
            }
            if (!allMatched) continue

            var score = sum / queryTokens.size
            when {
                candidateNormalized == queryNormalized -> score += 0.5
                candidateNormalized.startsWith(queryNormalized) -> score += 0.2
                candidateNormalized.contains(queryNormalized) -> score += 0.1
            }
            // Менше "зайвих" слів у назві — трохи вищий пріоритет
            score -= 0.01 * maxOf(0, candidateTokens.size - queryTokens.size)
            if (score > best) best = score
        }
        return best
    }

    fun search(
        entries: List<ReferenceHeadphoneSpec>,
        query: String,
        limit: Int = 8
    ): List<ReferenceHeadphoneSpec> {
        val queryTokens = tokens(query)
        if (queryTokens.isEmpty()) return emptyList()
        val queryNormalized = queryTokens.joinToString(" ")
        return entries
            .map { it to entryScore(queryTokens, queryNormalized, it) }
            .filter { it.second > 0.0 }
            .sortedWith(
                compareByDescending<Pair<ReferenceHeadphoneSpec, Double>> { it.second }
                    .thenBy { it.first.name }
            )
            .take(limit)
            .map { it.first }
    }
}