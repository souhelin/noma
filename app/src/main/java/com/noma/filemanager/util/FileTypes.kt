package com.noma.filemanager.util

import com.noma.filemanager.model.FileType

private val EXTENSION_TYPES: Map<String, FileType> = buildMap {
    listOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "svg", "heic", "heif", "avif", "tif", "tiff", "ico")
        .forEach { put(it, FileType.IMAGE) }
    listOf("mp4", "mkv", "avi", "mov", "webm", "flv", "wmv", "m4v", "3gp", "mpg", "mpeg")
        .forEach { put(it, FileType.VIDEO) }
    listOf("mp3", "wav", "ogg", "opus", "flac", "aac", "m4a", "wma", "aiff", "mid")
        .forEach { put(it, FileType.AUDIO) }
    listOf("txt", "md", "log", "csv", "rtf", "doc", "docx", "odt", "pages", "epub")
        .forEach { put(it, FileType.TEXT) }
    put("pdf", FileType.PDF)
    listOf(
        "zip", "rar", "7z", "tar", "gz", "tgz", "bz2", "xz", "zst", "jar", "apk", "iso", "cab",
    ).forEach { put(it, FileType.ARCHIVE) }
    listOf(
        "kt", "kts", "java", "py", "js", "ts", "jsx", "tsx", "json", "xml", "html", "htm", "css",
        "scss", "c", "cpp", "h", "hpp", "cs", "go", "rs", "rb", "php", "sh", "bash", "sql", "yml",
        "yaml", "toml", "ini", "gradle", "properties",
    ).forEach { put(it, FileType.CODE) }
}

/** Ordem de precedência dos tipos na ordenação por tipo. */
private val TYPE_ORDER: List<FileType> = listOf(
    FileType.DIRECTORY,
    FileType.TEXT,
    FileType.PDF,
    FileType.IMAGE,
    FileType.VIDEO,
    FileType.AUDIO,
    FileType.ARCHIVE,
    FileType.CODE,
    FileType.OTHER,
)

/** Extrai a extensão em minúsculas (sem o ponto), ou null se não houver. */
fun fileExtension(name: String): String? {
    val dot = name.lastIndexOf('.')
    if (dot <= 0 || dot == name.lastIndex) return null
    return name.substring(dot + 1).lowercase(ptBrLocale)
}

private val ptBrLocale = java.util.Locale("pt", "BR")

/** Categoria do arquivo a partir do nome e do MIME (o nome tem precedência sobre o MIME). */
fun resolveFileType(name: String, mimeType: String?, isDirectory: Boolean): FileType {
    if (isDirectory) return FileType.DIRECTORY
    fileExtension(name)?.let { ext -> EXTENSION_TYPES[ext]?.let { return it } }
    mimeType?.let { mime ->
        val normalized = mime.substringBefore('/').lowercase(ptBrLocale)
        return when (normalized) {
            "image" -> FileType.IMAGE
            "video" -> FileType.VIDEO
            "audio" -> FileType.AUDIO
            "text" -> FileType.TEXT
            "application" -> when {
                mime.equals("application/pdf", ignoreCase = true) -> FileType.PDF
                mime.contains("zip", ignoreCase = true) ||
                    mime.contains("compressed", ignoreCase = true) ||
                    mime.contains("archive", ignoreCase = true) -> FileType.ARCHIVE
                mime.contains("json", ignoreCase = true) ||
                    mime.contains("xml", ignoreCase = true) ||
                    mime.contains("javascript", ignoreCase = true) -> FileType.CODE
                mime.contains("pdf", ignoreCase = true) -> FileType.PDF
                else -> FileType.OTHER
            }
            else -> FileType.OTHER
        }
    }
    return FileType.OTHER
}

/** Rótulo pt-BR do tipo de arquivo. */
fun fileTypeLabel(fileType: FileType): String = when (fileType) {
    FileType.DIRECTORY -> "Pasta"
    FileType.TEXT -> "Documento de texto"
    FileType.PDF -> "PDF"
    FileType.IMAGE -> "Imagem"
    FileType.VIDEO -> "Vídeo"
    FileType.AUDIO -> "Áudio"
    FileType.ARCHIVE -> "Arquivo compactado"
    FileType.CODE -> "Código"
    FileType.OTHER -> "Arquivo"
}

/** Índice de precedência para ordenação por tipo. */
fun fileTypeRank(fileType: FileType): Int {
    val index = TYPE_ORDER.indexOf(fileType)
    return if (index >= 0) index else TYPE_ORDER.size
}

/**
 * Nome exibido do arquivo: remove a extensão quando [showExtensions] é false.
 * Arquivos ocultos como ".gitignore" (ponto inicial) mantêm o nome completo.
 */
fun displayName(name: String, showExtensions: Boolean, isDirectory: Boolean): String {
    if (showExtensions || isDirectory) return name
    val dot = name.lastIndexOf('.')
    if (dot <= 0) return name
    return name.substring(0, dot)
}
