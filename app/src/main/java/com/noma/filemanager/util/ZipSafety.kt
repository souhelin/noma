package com.noma.filemanager.util

/** Erro de segurança ao processar entradas de um ZIP (zip-slip). */
class ZipSecurityException(message: String) : Exception(message)

/**
 * Valida o nome de uma entrada de ZIP contra ataques zip-slip
 * (caminhos absolutos, "../", drive letters).
 * Lança [ZipSecurityException] quando o nome é inseguro.
 */
fun requireSafeEntryName(name: String) {
    val normalized = name.replace('\\', '/')
    if (normalized.isBlank()) {
        throw ZipSecurityException("Entrada de ZIP sem nome.")
    }
    if (normalized.startsWith("/")) {
        throw ZipSecurityException("Caminho absoluto dentro do ZIP: $name")
    }
    if (normalized.length >= 2 && normalized[1] == ':') {
        throw ZipSecurityException("Caminho de unidade inválido no ZIP: $name")
    }
    val segments = normalized.split('/')
    if (segments.any { it == ".." }) {
        throw ZipSecurityException("Caminho fora do destino no ZIP: $name")
    }
    if (segments.any { it.isBlank() && segments.lastIndex > 0 }) {
        // "a//b" ou termina com "/": normaliza sem risco, apenas rejeita vazio no início.
        if (segments.first().isBlank()) {
            throw ZipSecurityException("Caminho inválido no ZIP: $name")
        }
    }
}

/** true quando [name] é um caminho inseguro (para testes e checagens rápidas). */
fun isUnsafeEntryName(name: String): Boolean = try {
    requireSafeEntryName(name)
    false
} catch (_: ZipSecurityException) {
    true
}

/** Monta o documentId de um filho dado o documentId do pai (raiz termina com ":"). */
fun childDocumentId(parentDocumentId: String, childName: String): String =
    if (parentDocumentId.endsWith(":")) parentDocumentId + childName
    else "$parentDocumentId/$childName"

/**
 * Gera um nome livre de colisão: "arquivo.txt" → "arquivo (1).txt",
 * "arquivo (1).txt" → "arquivo (2).txt", "pasta" → "pasta (1)".
 * Arquivos ocultos (ponto inicial) são tratados como nome completo.
 */
fun uniqueName(existing: Collection<String>, desired: String): String {
    val names = existing as? Set<String> ?: existing.toSet()
    if (desired !in names) return desired
    val dot = desired.lastIndexOf('.')
    val hasExtension = dot > 0
    val stem = if (hasExtension) desired.substring(0, dot) else desired
    val extension = if (hasExtension) desired.substring(dot) else ""
    var index = 1
    while (true) {
        val candidate = "$stem ($index)$extension"
        if (candidate !in names) return candidate
        index++
    }
}
