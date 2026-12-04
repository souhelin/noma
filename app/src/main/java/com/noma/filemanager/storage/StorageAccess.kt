package com.noma.filemanager.storage

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document.COLUMN_DISPLAY_NAME
import android.provider.DocumentsContract.Document.COLUMN_FLAGS
import android.provider.DocumentsContract.Document.COLUMN_LAST_MODIFIED
import android.provider.DocumentsContract.Document.COLUMN_MIME_TYPE
import android.provider.DocumentsContract.Document.COLUMN_SIZE
import android.provider.DocumentsContract.Document.FLAG_DIR_SUPPORTS_CREATE
import android.provider.DocumentsContract.Document.MIME_TYPE_DIR
import android.webkit.MimeTypeMap
import com.noma.filemanager.model.EntryKind
import com.noma.filemanager.model.StorageEntry
import com.noma.filemanager.util.childDocumentId
import com.noma.filemanager.util.resolveFileType
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Erro de operação SAF com mensagem pronta em pt-BR. */
class SafException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** Volume descoberto no aparelho (raiz de árvore SAF). */
data class DiscoveredVolume(
    val documentId: String,
    val label: String,
    val isPrimary: Boolean,
)

/**
 * Camada de acesso ao Storage Access Framework (SAF).
 * Todas as operações de E/S rodam fora da thread principal (Dispatchers.IO).
 * Não há nenhuma permissão de armazenamento tradicional envolvida.
 */
object StorageAccess {

    const val AUTHORITY = "com.android.externalstorage.documents"

    fun treeUriFor(documentId: String): Uri =
        DocumentsContract.buildTreeDocumentUri(AUTHORITY, documentId)

    fun documentUri(treeUri: Uri, documentId: String): Uri =
        DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)

    fun childUri(treeUri: Uri, parentDocumentId: String, name: String): Uri =
        documentUri(treeUri, childDocumentId(parentDocumentId, name))

    fun documentIdOf(uri: Uri): String = DocumentsContract.getDocumentId(uri)

    fun treeDocumentIdOf(treeUri: Uri): String = DocumentsContract.getTreeDocumentId(treeUri)

    /** Confirma que o provedor de documentos está disponível (sempre em aparelhos Android). */
    fun isSafAvailable(context: Context): Boolean =
        context.packageManager.resolveContentProvider(AUTHORITY, 0) != null

    /** Persiste a permissão concedida pelo seletor de pastas do sistema. */
    fun takePersistablePermission(context: Context, treeUri: Uri) {
        try {
            context.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        } catch (e: SecurityException) {
            throw SafException("Não foi possível guardar o acesso à pasta.", e)
        }
    }

    /** Árvores com permissão persistida (além das raízes de volume, que têm URI própria). */
    fun persistedTrees(context: Context): List<Uri> =
        context.contentResolver.persistedUriPermissions
            .filter { it.isReadPermission }
            .map { it.uri }

    fun hasPersistedTree(context: Context, treeUri: Uri): Boolean =
        persistedTrees(context).contains(treeUri)

    /**
     * Lê as entradas de uma pasta via SAF.
     * [parentDocumentId] usa o formato do externalstorage ("primary:", "primary:Download", …).
     */
    suspend fun loadChildren(
        context: Context,
        treeUri: Uri,
        parentDocumentId: String,
        showHidden: Boolean,
    ): List<StorageEntry> = withContext(Dispatchers.IO) {
        val childrenUri =
            DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocumentId)
        val projection = arrayOf(
            COLUMN_DISPLAY_NAME,
            COLUMN_SIZE,
            COLUMN_LAST_MODIFIED,
            COLUMN_MIME_TYPE,
            COLUMN_FLAGS,
        )
        val result = ArrayList<StorageEntry>(64)
        try {
            val cursor = context.contentResolver.query(childrenUri, projection, null, null, null)
                ?: throw SafException("Não foi possível ler esta pasta.")
            cursor.use {
                val nameIndex = it.getColumnIndex(COLUMN_DISPLAY_NAME)
                val sizeIndex = it.getColumnIndex(COLUMN_SIZE)
                val dateIndex = it.getColumnIndex(COLUMN_LAST_MODIFIED)
                val mimeIndex = it.getColumnIndex(COLUMN_MIME_TYPE)
                val flagsIndex = it.getColumnIndex(COLUMN_FLAGS)
                if (nameIndex < 0) throw SafException("Formato de pasta não suportado.")
                while (it.moveToNext()) {
                    val name = it.getString(nameIndex) ?: continue
                    if (!showHidden && name.startsWith(".")) continue
                    val mime = if (mimeIndex >= 0) it.getString(mimeIndex) else null
                    val flags = if (flagsIndex >= 0) it.getInt(flagsIndex) else 0
                    val isDirectory = mime == MIME_TYPE_DIR ||
                        (flags and FLAG_DIR_SUPPORTS_CREATE != 0 && mime.isNullOrEmpty())
                    val size = if (isDirectory || sizeIndex < 0) null
                    else it.getLong(sizeIndex).takeIf { value -> value >= 0 }
                    val lastModified = if (dateIndex < 0) null
                    else it.getLong(dateIndex).takeIf { value -> value > 0 }
                    val kind = if (isDirectory) EntryKind.DIRECTORY else EntryKind.FILE
                    result.add(
                        StorageEntry(
                            uri = childUri(treeUri, parentDocumentId, name),
                            name = name,
                            kind = kind,
                            size = size,
                            lastModified = lastModified,
                            mimeType = mime,
                            fileType = resolveFileType(name, mime, isDirectory),
                        ),
                    )
                }
            }
        } catch (e: SecurityException) {
            throw SafException("Sem permissão para ler esta pasta.", e)
        } catch (e: IllegalArgumentException) {
            throw SafException("Pasta inválida ou inacessível.", e)
        }
        result
    }

    /** Verifica se já existe uma entrada com [name] em [parentDocumentId]. */
    suspend fun childExists(
        context: Context,
        treeUri: Uri,
        parentDocumentId: String,
        name: String,
    ): Boolean = withContext(Dispatchers.IO) {
        val uri = childUri(treeUri, parentDocumentId, name)
        try {
            context.contentResolver.query(
                uri,
                arrayOf(COLUMN_DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { it.moveToFirst() } == true
        } catch (_: Exception) {
            false
        }
    }

    /** Cria uma pasta. Lança [SafException] se o nome já existir ou a operação falhar. */
    suspend fun createDirectory(
        context: Context,
        treeUri: Uri,
        parentDocumentId: String,
        name: String,
    ): Uri = withContext(Dispatchers.IO) {
        if (childExists(context, treeUri, parentDocumentId, name)) {
            throw SafException("Já existe uma pasta chamada “$name” aqui.")
        }
        val parentUri = documentUri(treeUri, parentDocumentId)
        try {
            DocumentsContract.createDocument(
                context.contentResolver,
                parentUri,
                MIME_TYPE_DIR,
                name,
            ) ?: throw SafException("Não foi possível criar a pasta.")
        } catch (e: SecurityException) {
            throw SafException("Sem permissão para criar pastas aqui.", e)
        } catch (e: IllegalArgumentException) {
            throw SafException("Nome de pasta inválido.", e)
        }
    }

    /** Cria um arquivo de texto com o conteúdo indicado. */
    suspend fun createTextFile(
        context: Context,
        treeUri: Uri,
        parentDocumentId: String,
        name: String,
        content: String,
    ): Uri = withContext(Dispatchers.IO) {
        if (childExists(context, treeUri, parentDocumentId, name)) {
            throw SafException("Já existe um arquivo chamado “$name” aqui.")
        }
        val parentUri = documentUri(treeUri, parentDocumentId)
        val uri = try {
            DocumentsContract.createDocument(
                context.contentResolver,
                parentUri,
                "text/plain",
                name,
            ) ?: throw SafException("Não foi possível criar o arquivo.")
        } catch (e: SecurityException) {
            throw SafException("Sem permissão para criar arquivos aqui.", e)
        }
        try {
            val output = context.contentResolver.openOutputStream(uri, "w")
                ?: throw SafException("Não foi possível escrever o arquivo.")
            output.use { it.write(content.toByteArray(Charsets.UTF_8)) }
        } catch (e: IOException) {
            throw SafException("Falha ao gravar o conteúdo.", e)
        }
        uri
    }

    /** Renomeia uma entrada. */
    suspend fun rename(
        context: Context,
        treeUri: Uri,
        documentId: String,
        newName: String,
    ): Uri = withContext(Dispatchers.IO) {
        try {
            DocumentsContract.renameDocument(
                context.contentResolver,
                documentUri(treeUri, documentId),
                newName,
            ) ?: throw SafException("Não foi possível renomear.")
        } catch (e: SecurityException) {
            throw SafException("Sem permissão para renomear.", e)
        } catch (e: IllegalArgumentException) {
            throw SafException("Nome inválido.", e)
        } catch (e: java.io.FileNotFoundException) {
            throw SafException("Item não encontrado.", e)
        }
    }

    /** Exclui uma entrada (arquivo ou pasta, com todo o conteúdo). */
    suspend fun delete(
        context: Context,
        treeUri: Uri,
        documentId: String,
    ) = withContext(Dispatchers.IO) {
        try {
            val ok = DocumentsContract.deleteDocument(
                context.contentResolver,
                documentUri(treeUri, documentId),
            )
            if (!ok) throw SafException("Não foi possível excluir.")
        } catch (e: SecurityException) {
            throw SafException("Sem permissão para excluir.", e)
        } catch (e: java.io.FileNotFoundException) {
            throw SafException("Item não encontrado.", e)
        }
    }

    /** Copia os bytes de [from] para [to] (criando/truncando o destino). */
    private fun copyStream(context: Context, from: Uri, to: Uri): Long {
        val input = context.contentResolver.openInputStream(from)
            ?: throw SafException("Não foi possível ler o arquivo de origem.")
        val output = context.contentResolver.openOutputStream(to, "w")
            ?: throw SafException("Não foi possível escrever o destino.")
        var total = 0L
        input.use { ins ->
            output.use { outs ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                while (true) {
                    val read = ins.read(buffer)
                    if (read < 0) break
                    outs.write(buffer, 0, read)
                    total += read
                }
                outs.flush()
            }
        }
        return total
    }

    /**
     * Copia [source] (arquivo ou pasta inteira) para dentro de [destParentDocumentId],
     * reportando bytes copiados via [onBytes]. Pastas são recriadas com todo o conteúdo.
     */
    suspend fun copyEntry(
        context: Context,
        treeUri: Uri,
        source: StorageEntry,
        destParentDocumentId: String,
        onBytes: (Long) -> Unit,
        targetName: String? = null,
    ): Unit = withContext(Dispatchers.IO) {
        copyEntryInternal(context, treeUri, source, destParentDocumentId, onBytes, targetName)
    }

    private suspend fun copyEntryInternal(
        context: Context,
        treeUri: Uri,
        source: StorageEntry,
        destParentDocumentId: String,
        onBytes: (Long) -> Unit,
        targetName: String?,
    ) {
        val destName = targetName ?: source.name
        if (!source.isDirectory) {
            val exists = childExists(context, treeUri, destParentDocumentId, destName)
            val destUri = if (exists) {
                childUri(treeUri, destParentDocumentId, destName)
            } else {
                DocumentsContract.createDocument(
                    context.contentResolver,
                    documentUri(treeUri, destParentDocumentId),
                    source.mimeType ?: guessMime(destName),
                    destName,
                ) ?: throw SafException("Não foi possível criar “$destName”.")
            }
            onBytes(copyStream(context, source.uri, destUri))
        } else {
            val exists = childExists(context, treeUri, destParentDocumentId, destName)
            val destDirUri = if (exists) {
                childUri(treeUri, destParentDocumentId, destName)
            } else {
                DocumentsContract.createDocument(
                    context.contentResolver,
                    documentUri(treeUri, destParentDocumentId),
                    MIME_TYPE_DIR,
                    destName,
                ) ?: throw SafException("Não foi possível criar a pasta “$destName”.")
            }
            val destDirId = documentIdOf(destDirUri)
            val sourceId = documentIdOf(source.uri)
            // Copia incluindo ocultos: uma cópia de pasta deve ser completa.
            val children = loadChildren(context, treeUri, sourceId, showHidden = true)
            for (child in children) {
                copyEntryInternal(context, treeUri, child, destDirId, onBytes, targetName = null)
            }
        }
    }

    /**
     * Move [source] para dentro de [destParentDocumentId] usando a operação nativa do
     * provedor; se o provedor não suportar, faz cópia + exclusão.
     */
    suspend fun moveEntry(
        context: Context,
        treeUri: Uri,
        source: StorageEntry,
        destParentDocumentId: String,
        onBytes: (Long) -> Unit,
    ): Unit = withContext(Dispatchers.IO) {
        val sourceParent = source.documentParentId()
        val targetUri = try {
            DocumentsContract.moveDocument(
                context.contentResolver,
                source.uri,
                documentUri(treeUri, sourceParent),
                documentUri(treeUri, destParentDocumentId),
            )
        } catch (_: UnsupportedOperationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: java.io.FileNotFoundException) {
            null
        }
        if (targetUri == null) {
            copyEntryInternal(
                context, treeUri, source, destParentDocumentId, onBytes, targetName = null,
            )
            delete(context, treeUri, documentIdOf(source.uri))
        }
    }

    private fun StorageEntry.documentParentId(): String {
        val id = documentIdOf(uri)
        val index = id.lastIndexOf('/')
        return if (index <= 0) id.substringBefore(':') + ":" else id.substring(0, index)
    }

    /** Caminho real no sistema de arquivos para um documentId do externalstorage (ou null). */
    fun pathFromDocumentId(documentId: String): String? {
        if (documentId.endsWith(":")) {
            val id = documentId.removeSuffix(":")
            return when (id) {
                "", "primary" -> Environment.getExternalStorageDirectory().absolutePath
                else -> "/storage/$id"
            }
        }
        if (documentId.startsWith("primary:")) {
            val rest = documentId.removePrefix("primary:")
            return Environment.getExternalStorageDirectory().absolutePath +
                (if (rest.isEmpty()) "" else "/$rest")
        }
        val volumeId = documentId.substringBefore(':', missingDelimiterValue = "")
        if (volumeId.isNotEmpty() && volumeId != documentId && '/' !in volumeId) {
            val rest = documentId.substringAfter(':')
            return "/storage/$volumeId" + (if (rest.isEmpty()) "" else "/$rest")
        }
        return null
    }

    /**
     * Espaço livre/total do volume que contém [documentId].
     * Usa StatFs apenas quando o caminho existe no sistema de arquivos;
     * caso contrário retorna (null, null) — informação desconhecida, sem mentira.
     */
    suspend fun queryCapacity(
        context: Context,
        documentId: String,
    ): Pair<Long?, Long?> = withContext(Dispatchers.IO) {
        val path = pathFromDocumentId(documentId) ?: return@withContext null to null
        val dir = File(path)
        if (!dir.isDirectory) return@withContext null to null
        try {
            val stat = StatFs(path)
            val total = stat.blockCountLong.toLong() * stat.blockSizeLong
            val free = stat.availableBlocksLong.toLong() * stat.blockSizeLong
            total to free
        } catch (_: Exception) {
            null to null
        }
    }

    /** Rótulo de uma árvore concedida: nome da pasta escolhida pelo usuário. */
    suspend fun resolveTreeLabel(context: Context, treeUri: Uri): String =
        withContext(Dispatchers.IO) {
            val rootDocumentId = try {
                treeDocumentIdOf(treeUri)
            } catch (_: Exception) {
                return@withContext "Pasta"
            }
            try {
                context.contentResolver.query(
                    documentUri(treeUri, rootDocumentId),
                    arrayOf(COLUMN_DISPLAY_NAME),
                    null, null, null,
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        cursor.getString(0)?.takeIf { name -> name.isNotBlank() }
                    } else {
                        null
                    }
                }?.let { return@withContext it }
            } catch (_: Exception) {
                // cai para o fallback abaixo
            }
            if (rootDocumentId.endsWith(":")) {
                val id = rootDocumentId.removeSuffix(":")
                when (id) {
                    "", "primary" -> "Armazenamento interno"
                    else -> id
                }
            } else {
                rootDocumentId.substringAfterLast('/').substringAfterLast(':')
                    .takeIf { it.isNotBlank() } ?: "Pasta"
            }
        }

    /** Descobre os volumes de armazenamento acessíveis via SAF. */
    fun discoverVolumes(context: Context): List<DiscoveredVolume> {
        val appDirs = context.getExternalFilesDirs(null)?.filterNotNull().orEmpty()
        if (appDirs.isEmpty()) return emptyList()
        val storageManager = context.getSystemService(android.os.storage.StorageManager::class.java)
        val secondaryDescriptions = storageManager?.storageVolumes
            ?.filter { !it.isPrimary }
            .orEmpty()
        val result = ArrayList<DiscoveredVolume>(appDirs.size)
        appDirs.forEachIndexed { index, file ->
            if (index == 0) {
                if (result.none { it.isPrimary }) {
                    result.add(DiscoveredVolume("primary:", "Armazenamento interno", true))
                }
                return@forEachIndexed
            }
            val parts = file.absolutePath.split('/')
            val volumeId = parts.getOrNull(2) ?: return@forEachIndexed
            val documentId = "$volumeId:"
            if (result.any { it.documentId == documentId }) return@forEachIndexed
            val label = secondaryDescriptions.getOrNull(index - 1)?.getDescription(context)
                ?: "Armazenamento externo"
            result.add(DiscoveredVolume(documentId, label, false))
        }
        return result
    }

    /** MIME a partir do nome do arquivo (para criação no SAF). */
    fun guessMime(name: String): String {
        val ext = name.substringAfterLast('.', missingDelimiterValue = "")
            .lowercase(java.util.Locale.ROOT)
        if (ext.isEmpty() || ext == name.lowercase(java.util.Locale.ROOT)) return "*/*"
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
    }

    /** Intent de abertura (ACTION_VIEW) de um arquivo. */
    fun viewIntent(uri: Uri, mimeType: String?): Intent =
        Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType?.takeIf { it.isNotBlank() && it != "*/*" } ?: "*/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
}
