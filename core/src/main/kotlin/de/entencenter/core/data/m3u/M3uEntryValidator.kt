package de.entencenter.core.data.m3u

import de.entencenter.core.data.model.M3uEntry
import java.net.MalformedURLException
import java.net.URL

sealed interface M3uEntryValidationResult {
    data class Valid(val entry: M3uEntry) : M3uEntryValidationResult
    data class Invalid(
        val entry: M3uEntry,
        val reason: String,
        val cause: Throwable? = null
    ) : M3uEntryValidationResult
}

data class M3uValidationResult(
    val validEntries: List<M3uEntry>,
    val invalidEntries: List<M3uEntryValidationResult.Invalid>,
    val duplicateEntries: List<M3uEntry>,
    val allEntries: List<M3uEntry>
) {
    val isValid: Boolean get() = invalidEntries.isEmpty()
    val totalCount: Int get() = allEntries.size
    val validCount: Int get() = validEntries.size
    val invalidCount: Int get() = invalidEntries.size
    val duplicateCount: Int get() = duplicateEntries.size
}

class M3uEntryValidator private constructor(
    private val requireTvgId: Boolean,
    private val requireTvgName: Boolean,
    private val checkDuplicateUrls: Boolean,
    private val checkDuplicateTvgIds: Boolean,
    private val checkDuplicateTvgNames: Boolean,
    private val caseSensitive: Boolean
) {

    companion object {
        fun createDefault(): M3uEntryValidator = M3uEntryValidator(
            requireTvgId = false,
            requireTvgName = false,
            checkDuplicateUrls = true,
            checkDuplicateTvgIds = true,
            checkDuplicateTvgNames = false,
            caseSensitive = false
        )
    }

    fun validate(entries: List<M3uEntry>): M3uValidationResult {
        val valid = mutableListOf<M3uEntry>()
        val invalid = mutableListOf<M3uEntryValidationResult.Invalid>()
        val duplicates = mutableListOf<M3uEntry>()

        val seenUrls = mutableSetOf<String>()
        val seenTvgIds = mutableSetOf<String>()
        val seenTvgNames = mutableSetOf<String>()

        entries.forEach { entry ->
            try {
                val result = validateSingle(entry)
                when (result) {
                    is M3uEntryValidationResult.Valid -> {
                        val e = result.entry
                        val isDuplicate = when {
                            checkDuplicateUrls && !addNormalized(seenUrls, normalize(e.url)) -> true
                            checkDuplicateTvgIds && e.tvgId != null && !addNormalized(seenTvgIds, normalize(e.tvgId)) -> true
                            checkDuplicateTvgNames && e.tvgName != null && !addNormalized(seenTvgNames, normalize(e.tvgName)) -> true
                            else -> false
                        }
                        if (isDuplicate) {
                            duplicates.add(e)
                        } else {
                            valid.add(e)
                        }
                    }
                    is M3uEntryValidationResult.Invalid -> invalid.add(result)
                }
            } catch (e: Exception) {
                invalid.add(
                    M3uEntryValidationResult.Invalid(
                        entry = entry,
                        reason = "Unerwarteter Validierungsfehler: ${e.message ?: e::class.simpleName}",
                        cause = e
                    )
                )
            }
        }

        return M3uValidationResult(
            validEntries = valid.toList(),
            invalidEntries = invalid.toList(),
            duplicateEntries = duplicates.toList(),
            allEntries = entries.toList()
        )
    }

    fun validateSingle(entry: M3uEntry): M3uEntryValidationResult {
        val url = entry.url.trim()
        if (url.isEmpty()) {
            return M3uEntryValidationResult.Invalid(entry, "URL ist leer oder fehlt", null)
        }

        if (!isValidUrlOrPath(url)) {
            return M3uEntryValidationResult.Invalid(entry, "Ungültige URL oder Pfad: $url", null)
        }

        if (requireTvgId && entry.tvgId.isNullOrBlank()) {
            return M3uEntryValidationResult.Invalid(entry, "Pflichtfeld tvg-id fehlt", null)
        }

        if (requireTvgName && entry.tvgName.isNullOrBlank()) {
            return M3uEntryValidationResult.Invalid(entry, "Pflichtfeld tvg-name fehlt", null)
        }

        return M3uEntryValidationResult.Valid(entry)
    }

    private fun addNormalized(set: MutableSet<String>, value: String?): Boolean {
        return if (value == null) false else set.add(normalize(value))
    }

    private fun normalize(value: String): String {
        return if (caseSensitive) value else value.lowercase()
    }

    private fun isValidUrlOrPath(value: String): Boolean {
        return try {
            val url = URL(value)
            url.protocol.isNotEmpty() && (url.host.isNotEmpty() || url.protocol == "file")
        } catch (_: MalformedURLException) {
            value.startsWith("/") || value.startsWith("./") || value.startsWith("../") || value.contains("://")
        }
    }
}
