package com.example.cardvault

import java.time.YearMonth
import java.time.temporal.ChronoUnit

internal enum class CardAlert(val label: String) {
    EXPIRED("Expired"), CURRENT("Expires this month"), SOON("Expires soon")
}

private val expiryPattern = Regex("""([0-9]{1,2})\s*[/\-]\s*([0-9]{2}|[0-9]{4})""")
private val compactExpiry = Regex("""([0-9]{2})([0-9]{2}|[0-9]{4})""")

internal fun expiryMonth(expiry: String): YearMonth? {
    val input = expiry.trim()
    val (month, year) = (expiryPattern.matchEntire(input) ?: compactExpiry.matchEntire(input))
        ?.destructured ?: return null
    if (month.toInt() !in 1..12) return null
    val fullYear = if (year.length == 2) 2000 + year.toInt() else year.toInt()
    if (fullYear !in 1900..2199) return null
    return YearMonth.of(fullYear, month.toInt())
}

// Schedule only the next review. No credentials or per-card identifiers leave the vault.
internal fun nextReview(expiries: List<YearMonth>, now: YearMonth): YearMonth? =
    expiries.asSequence().flatMap { sequenceOf(it.minusMonths(2), it.minusMonths(1), it) }
        .filter { it > now }.minOrNull()

internal fun cardAlert(expiry: String, now: YearMonth = YearMonth.now()): CardAlert? {
    val end = expiryMonth(expiry) ?: return null
    val remaining = ChronoUnit.MONTHS.between(now, end)
    return when {
        remaining < 0 -> CardAlert.EXPIRED
        remaining == 0L -> CardAlert.CURRENT
        remaining <= 2 -> CardAlert.SOON
        else -> null
    }
}

// A short or incomplete number must never become fully visible in the wallet.
internal fun visibleSuffix(number: String): String =
    number.filter(Char::isDigit).takeIf { it.length > 4 }?.takeLast(4).orEmpty()

// Never use a masked credential, note or arbitrary custom value as a search index.
internal fun VaultStore.Entry.matchesQuery(query: String): Boolean {
    if (query.isEmpty() || title.contains(query, true)) return true
    return when (kind) {
        "Password" -> username.contains(query, true)
        "Card", "Bank" -> {
            val number = if (kind == "Bank") customFields["Account number"].orEmpty().ifBlank { cardNumber } else cardNumber
            visibleSuffix(number).contains(query) ||
                (kind == "Card" && cardholderName.contains(query, true))
        }
        else -> customFields.keys.any { it.contains(query, true) }
    }
}

// Publish only after the encrypted write succeeds. Keep the list identity used by the UI.
internal fun VaultStore.Session.commitEntries(
    updated: List<VaultStore.Entry>,
    persist: (List<VaultStore.Entry>) -> Unit
) {
    persist(updated)
    entries.clear()
    entries.addAll(updated)
}
