package com.ironvault.data.model

import kotlin.math.abs

/**
 * Pure offline, relevance-ranked search engine for decrypted in-memory credentials.
 * Supports multi-word queries, compact punctuation-insensitive matching,
 * custom category names, last-4 card/account matching, and typo tolerance
 * (Damerau-Levenshtein distance) without matching full secret passwords.
 */
object VaultSearchEngine {

    data class SearchResult(
        val credential: DecryptedCredential,
        val score: Int
    )

    fun filterAndRank(
        credentials: List<DecryptedCredential>,
        query: String,
        customCategoryNames: Map<String, String>
    ): List<DecryptedCredential> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return credentials

        val normalizedQuery = normalize(trimmed)
        val compactQuery = compact(trimmed)
        val queryTokens = tokenize(trimmed)
        if (queryTokens.isEmpty()) return credentials

        val results = ArrayList<SearchResult>(credentials.size)
        for (cred in credentials) {
            val score = scoreCredential(cred, normalizedQuery, compactQuery, queryTokens, customCategoryNames)
            if (score > 0) {
                results.add(SearchResult(cred, score))
            }
        }
        return results
            .sortedWith(
                compareByDescending<SearchResult> { it.score }
                    .thenByDescending { it.credential.isFavorite }
                    .thenByDescending { it.credential.updatedAt }
            )
            .map { it.credential }
    }

    private fun scoreCredential(
        cred: DecryptedCredential,
        normQuery: String,
        compactQuery: String,
        queryTokens: List<String>,
        customCategoryNames: Map<String, String>
    ): Int {
        val titleNorm = normalize(cred.payload.title)
        val titleCompact = compact(cred.payload.title)
        val titleWords = tokenize(cred.payload.title)

        val categoryLabel = cred.categoryDisplayName(customCategoryNames)
        val categoryNorm = normalize(categoryLabel)
        val categoryCompact = compact(categoryLabel)
        val categoryWords = tokenize(categoryLabel)

        val publicValues = buildList {
            if (cred.payload.subtitle.isNotBlank()) add(cred.payload.subtitle)
            cred.payload.tags.forEach { tag ->
                if (tag.isNotBlank()) add(tag)
            }
            cred.payload.fields.forEach { f ->
                if (!f.isSecret && f.value.isNotBlank()) {
                    add(f.value)
                } else if (f.isSecret && f.value.isNotBlank() && isLast4Searchable(f)) {
                    val digits = f.value.filter { it.isDigit() }
                    if (digits.length >= 4) add(digits.takeLast(4))
                }
            }
        }
        val publicNorms = publicValues.map(::normalize)
        val publicCompacts = publicValues.map(::compact)
        val publicWords = publicValues.flatMap(::tokenize)

        val fieldLabelsNorm = cred.payload.fields.map { normalize(it.label) }
        val fieldLabelWords = cred.payload.fields.flatMap { tokenize(it.label) }

        val notesNorm = normalize(cred.payload.notes)
        val notesWords = tokenize(cred.payload.notes)

        var totalScore = 0

        // Bonus for full phrase match in title
        when {
            titleNorm == normQuery -> totalScore += 140
            titleCompact == compactQuery && compactQuery.length >= 2 -> totalScore += 120
            titleNorm.startsWith(normQuery) -> totalScore += 90
            titleNorm.contains(normQuery) || (compactQuery.length >= 3 && titleCompact.contains(compactQuery)) -> totalScore += 70
            categoryNorm == normQuery || (compactQuery.length >= 3 && categoryCompact == compactQuery) -> totalScore += 55
        }

        // Every query token must match somewhere (multi-word AND semantics with fuzzy fallback)
        for (token in queryTokens) {
            val tokenCompact = compact(token)
            val tokenScore = scoreSingleToken(
                token = token,
                tokenCompact = tokenCompact,
                titleWords = titleWords,
                titleNorm = titleNorm,
                titleCompact = titleCompact,
                categoryWords = categoryWords,
                categoryNorm = categoryNorm,
                categoryCompact = categoryCompact,
                publicWords = publicWords,
                publicNorms = publicNorms,
                publicCompacts = publicCompacts,
                fieldLabelWords = fieldLabelWords,
                fieldLabelsNorm = fieldLabelsNorm,
                notesWords = notesWords,
                notesNorm = notesNorm
            )
            if (tokenScore == 0) return 0
            totalScore += tokenScore
        }

        return totalScore
    }

    private fun scoreSingleToken(
        token: String,
        tokenCompact: String,
        titleWords: List<String>,
        titleNorm: String,
        titleCompact: String,
        categoryWords: List<String>,
        categoryNorm: String,
        categoryCompact: String,
        publicWords: List<String>,
        publicNorms: List<String>,
        publicCompacts: List<String>,
        fieldLabelWords: List<String>,
        fieldLabelsNorm: List<String>,
        notesWords: List<String>,
        notesNorm: String
    ): Int {
        // 1. Title matches (highest priority)
        if (titleWords.any { it == token }) return 65
        if (titleWords.any { it.startsWith(token) }) return 55
        if (titleNorm.contains(token) || (tokenCompact.length >= 3 && titleCompact.contains(tokenCompact))) return 45

        // 2. Category name matches (built-in & custom)
        if (categoryWords.any { it == token }) return 42
        if (categoryWords.any { it.startsWith(token) }) return 36
        if (categoryNorm.contains(token) || (tokenCompact.length >= 3 && categoryCompact.contains(tokenCompact))) return 32

        // 3. Public identifiers (username, email, bank ID, card/account last 4 digits)
        if (publicWords.any { it == token }) return 38
        if (publicWords.any { it.startsWith(token) }) return 30
        if (publicNorms.any { it.contains(token) } ||
            (tokenCompact.length >= 3 && publicCompacts.any { it.contains(tokenCompact) })
        ) return 26

        // 4. Field labels & encrypted notes
        if (fieldLabelWords.any { it.startsWith(token) } || fieldLabelsNorm.any { it.contains(token) }) return 20
        if (notesWords.any { it.startsWith(token) } || notesNorm.contains(token)) return 18

        // 5. Fuzzy typo tolerance for words of length >= 4
        if (token.length >= 4) {
            val maxEdits = if (token.length >= 7) 2 else 1
            if (hasFuzzyMatch(token, titleWords, maxEdits)) return 24
            if (hasFuzzyMatch(token, categoryWords, maxEdits)) return 18
            if (hasFuzzyMatch(token, publicWords, maxEdits)) return 16
            if (hasFuzzyMatch(token, fieldLabelWords, maxEdits)) return 12
            if (hasFuzzyMatch(token, notesWords, maxEdits)) return 10
        }

        return 0
    }

    private fun isLast4Searchable(field: CredentialField): Boolean =
        field.templateKey == "card_number" ||
                field.templateKey == "account_number" ||
                field.label.lowercase().contains("card") ||
                field.label.lowercase().contains("account")

    private fun hasFuzzyMatch(token: String, candidates: List<String>, maxEdits: Int): Boolean {
        for (word in candidates) {
            if (word.length < 3) continue
            if (abs(word.length - token.length) > maxEdits) continue
            if (damerauLevenshtein(token, word) <= maxEdits) return true
        }
        return false
    }

    private fun normalize(text: String): String =
        text.lowercase().trim().replace(Regex("\\s+"), " ")

    private fun compact(text: String): String =
        text.lowercase().filter { it.isLetterOrDigit() }

    private fun tokenize(text: String): List<String> =
        text.lowercase()
            .split(Regex("[^\\p{L}\\p{N}]+"))
            .filter { it.isNotBlank() }

    /** Optimal string alignment distance (handles insertions, deletions, substitutions, and adjacent swaps). */
    private fun damerauLevenshtein(a: String, b: String): Int {
        if (a == b) return 0
        val n = a.length
        val m = b.length
        val d = Array(n + 1) { IntArray(m + 1) }
        for (i in 0..n) d[i][0] = i
        for (j in 0..m) d[0][j] = j
        for (i in 1..n) {
            for (j in 1..m) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var best = minOf(
                    d[i - 1][j] + 1,
                    d[i][j - 1] + 1,
                    d[i - 1][j - 1] + cost
                )
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    best = minOf(best, d[i - 2][j - 2] + 1)
                }
                d[i][j] = best
            }
        }
        return d[n][m]
    }
}
