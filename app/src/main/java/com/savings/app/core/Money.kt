package com.savings.app.core

import java.math.BigDecimal
import java.util.Locale

/** Amounts are stored in minor units (poisha) to avoid floating-point drift. */
fun formatMoney(minor: Long): String {
    val taka = String.format(Locale.US, "%,d", minor / 100)
    val poisha = minor % 100
    return if (poisha == 0L) "৳$taka" else "৳$taka.${poisha.toString().padStart(2, '0')}"
}

/** Parses a taka amount such as "50" or "12.50" into poisha. Null if it isn't a valid amount. */
fun parseTaka(text: String): Long? {
    val clean = text.trim()
    if (!Regex("""\d{1,12}(\.\d{1,2})?""").matches(clean)) return null
    return BigDecimal(clean).movePointRight(2).longValueExact()
}
