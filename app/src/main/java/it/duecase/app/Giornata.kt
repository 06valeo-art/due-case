package it.duecase.app

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

val IT: Locale = Locale.ITALIAN

fun LocalDate.giornoLungo(): String =
    format(DateTimeFormatter.ofPattern("EEEE d MMMM", IT)).replaceFirstChar { it.uppercase() }

fun LocalDate.giornoBreve(): String = format(DateTimeFormatter.ofPattern("EEE d MMM", IT))

fun LocalDate.meseAnno(): String = format(DateTimeFormatter.ofPattern("MMMM yyyy", IT)).replaceFirstChar { it.uppercase() }

fun DayOfWeek.iniziale(): String = getDisplayName(TextStyle.NARROW, IT).uppercase()

fun euro(cent: Int): String {
    val s = String.format(IT, "%,.2f", cent / 100.0)
    return "$s €"
}

fun parseEuro(t: String): Int? {
    var s = t.trim().replace("€", "").replace(" ", "")
    if (s.contains(",")) s = s.replace(".", "").replace(",", ".")
    val v = s.toDoubleOrNull() ?: return null
    return Math.round(v * 100).toInt()
}

fun minuti(t: String): Int {
    val p = t.split(":")
    return (p.getOrNull(0)?.toIntOrNull() ?: 0) * 60 + (p.getOrNull(1)?.toIntOrNull() ?: 0)
}

fun isOra(t: String) = Regex("^\\d{2}:\\d{2}$").matches(t)

/** Un momento della giornata di un figlio. tipo: A, B, E, X, U (chi), S (scuola), I (impegno). */
data class Tappa(val ora: String, val titolo: String, val sotto: String, val tipo: String, val ordine: Double)

data class Notte(val chi: String, val dove: String, val con: String)
