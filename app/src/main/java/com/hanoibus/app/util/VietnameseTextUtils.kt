package com.hanoibus.app.util

import java.text.Normalizer
import java.util.Locale

object VietnameseTextUtils {
    private val COMBINING_MARKS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")

    fun normalizeForSearch(input: String): String {
        val decomposed = Normalizer.normalize(input.trim(), Normalizer.Form.NFD)
        return COMBINING_MARKS_REGEX.replace(decomposed, "")
            .replace('đ', 'd')
            .replace('Đ', 'D')
            .lowercase(Locale.ROOT)
            .replace(Regex("\\s+"), " ")
    }

    fun matchesQuery(candidate: String, query: String): Boolean {
        val normalizedQuery = normalizeForSearch(query)
        if (normalizedQuery.isEmpty()) return true
        return normalizeForSearch(candidate).contains(normalizedQuery)
    }
}
