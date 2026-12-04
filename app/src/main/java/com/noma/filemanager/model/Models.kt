package com.noma.filemanager.model

import android.net.Uri
import android.provider.DocumentsContract

/** Campo usado na ordenação de entradas. */
enum class SortField { NAME, DATE, SIZE, TYPE }

/** Direção da ordenação. */
enum class SortOrder { ASC, DESC }

/** Modo de exibição da lista de arquivos. */
enum class ViewMode { LIST, GRID }

/** Kind da entrada no armazenamento. */
enum class EntryKind { DIRECTORY, FILE }

/** Categoria de arquivo derivada de nome/extensão/MIME. */
enum class FileType { DIRECTORY, TEXT, PDF, IMAGE, VIDEO, AUDIO, ARCHIVE, CODE, OTHER }

/** Especificação de ordenação (campo + direção). */
data class SortSpec(
    val field: SortField = SortField.NAME,
    val order: SortOrder = SortOrder.ASC,
)

/** Tema do app. */
enum class ThemeOption { SYSTEM, LIGHT, DARK }

/** Configurações do usuário (persistidas em SharedPreferences). */
data class Settings(
    val theme: ThemeOption = ThemeOption.SYSTEM,
    val dynamicColor: Boolean = true,
    val showHidden: Boolean = false,
    val confirmDelete: Boolean = true,
    val showExtensions: Boolean = true,
    val defaultSort: SortSpec = SortSpec(),
)

/**
 * Uma entrada (pasta ou arquivo) dentro de um volume/acesso concedido.
 * [size] e [lastModified] podem ser null quando o provedor não expõe o dado.
 */
data class StorageEntry(
    val uri: Uri,
    val name: String,
    val kind: EntryKind,
    val size: Long? = null,
    val lastModified: Long? = null,
    val mimeType: String? = null,
    val fileType: FileType = FileType.OTHER,
) {
    val isDirectory: Boolean get() = kind == EntryKind.DIRECTORY
    val isHidden: Boolean get() = name.startsWith(".")
}

/** Volume de armazenamento exibido na tela inicial. */
data class StorageVolumeEntry(
    val treeUri: Uri,
    val documentId: String,
    val name: String,
    val isPrimary: Boolean,
)

/**
 * Entrada de navegação: uma pasta dentro de uma árvore SAF concedida.
 * [parent] é null apenas na raiz do volume/acesso.
 */
data class TreeEntry(
    val treeUri: Uri,
    val documentId: String,
    val label: String,
    val parent: TreeEntry? = null,
) {
    val uri: Uri
        get() = DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)
}

/** Espaço de um volume. */
data class StorageInfo(
    val label: String,
    val totalBytes: Long?,
    val freeBytes: Long?,
)
