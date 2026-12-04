package com.noma.filemanager.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ptBr: Locale = Locale("pt", "BR")

private val SIZE_UNITS = arrayOf("B", "KB", "MB", "GB", "TB", "PB")

/**
 * Formata bytes no padrão pt-BR: "0 B", "900 B", "1,5 MB", "12,4 GB".
 * Retorna "—" quando o tamanho é desconhecido (null/negativo).
 */
fun formatSize(bytes: Long?): String {
    if (bytes == null || bytes < 0) return "—"
    if (bytes < 1024) return "$bytes B"
    var value = bytes.toDouble()
    var unit = 0
    while (value >= 1024 && unit < SIZE_UNITS.size - 1) {
        value /= 1024
        unit++
    }
    val pattern = when {
        value >= 100 -> "0"
        value >= 10 -> "0.#"
        else -> "0.##"
    }
    val formatter = DecimalFormat(pattern, DecimalFormatSymbols(ptBr))
    return "${formatter.format(value)} ${SIZE_UNITS[unit]}"
}

/** Formata data/hora no padrão brasileiro: "04/12/2026 10:30". */
fun formatDate(millis: Long?): String {
    if (millis == null || millis <= 0) return "—"
    return SimpleDateFormat("dd/MM/yyyy HH:mm", ptBr).format(Date(millis))
}

/** Rótulo de contagem de itens em pt-BR. */
fun formatItemCount(count: Int): String = if (count == 1) "1 item" else "$count itens"

/** Percentual de uso entre 0f e 1f (evita divisão por zero). */
fun usedFraction(totalBytes: Long?, freeBytes: Long?): Float? {
    if (totalBytes == null || totalBytes <= 0 || freeBytes == null || freeBytes < 0) return null
    val used = (totalBytes - freeBytes).coerceIn(0L, totalBytes)
    return used.toFloat() / totalBytes.toFloat()
}
