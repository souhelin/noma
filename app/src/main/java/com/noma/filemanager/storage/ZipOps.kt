package com.noma.filemanager.storage

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.noma.filemanager.model.StorageEntry
import com.noma.filemanager.util.requireSafeEntryName
import com.noma.filemanager.util.uniqueName
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Progresso de uma operação de ZIP. [bytesTotal] = null quando desconhecido (extração). */
data class ZipProgress(
    val bytesDone: Long,
    val bytesTotal: Long?,
    val entriesDone: Int,
)

/**
 * Cria um ZIP na pasta de destino com os itens selecionados.
 * Protege contra colisão de nome (gera "nome (1).zip"), reporta progresso em bytes
 * e remove o arquivo parcial se a operação for cancelada/falhar.
 * Retorna o Uri do ZIP criado.
 */
suspend fun createZip(
    context: Context,
    treeUri: Uri,
    destParentDocumentId: String,
    baseName: String,
    sources: List<StorageEntry>,
    onProgress: (ZipProgress) -> Unit,
): Uri = withContext(Dispatchers.IO) {
    // 1) Coleta a lista de arquivos com caminhos relativos e soma os tamanhos.
    data class FileToWrite(val zipPath: String, val entry: StorageEntry)

    val files = ArrayList<FileToWrite>()
    suspend fun collect(entry: StorageEntry, prefix: String) {
        if (entry.isDirectory) {
            val children = StorageAccess.loadChildren(
                context,
                treeUri,
                DocumentsContract.getDocumentId(entry.uri),
                showHidden = true,
            )
            for (child in children) {
                collect(child, "$prefix${entry.name}/")
            }
        } else {
            files.add(FileToWrite(prefix + entry.name, entry))
        }
    }
    for (source in sources) {
        ensureActive()
        collect(source, "")
    }
    val totalBytes = files.sumOf { it.entry.size ?: 0L }

    // 2) Nome livre de colisão com ".zip".
    val existing = StorageAccess.loadChildren(
        context, treeUri, destParentDocumentId, showHidden = true,
    ).mapTo(HashSet()) { it.name }
    val zipName = uniqueName(existing, if (baseName.endsWith(".zip")) baseName else "$baseName.zip")

    // 3) Cria o arquivo e grava.
    val destUri = try {
        DocumentsContract.createDocument(
            context.contentResolver,
            DocumentsContract.buildDocumentUriUsingTree(treeUri, destParentDocumentId),
            "application/zip",
            zipName,
        ) ?: throw SafException("Não foi possível criar o ZIP.")
    } catch (e: SecurityException) {
        throw SafException("Sem permissão para criar arquivos aqui.", e)
    }

    var bytesDone = 0L
    var entriesDone = 0
    try {
        val output = context.contentResolver.openOutputStream(destUri, "w")
            ?: throw SafException("Não foi possível escrever o ZIP.")
        ZipOutputStream(BufferedOutputStream(output)).use { zip ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            for (file in files) {
                ensureActive()
                zip.putNextEntry(ZipEntry(file.zipPath))
                val input = context.contentResolver.openInputStream(file.entry.uri)
                    ?: throw SafException("Não foi possível ler “${file.entry.name}”.")
                input.use { ins ->
                    while (true) {
                        ensureActive()
                        val read = ins.read(buffer)
                        if (read < 0) break
                        zip.write(buffer, 0, read)
                        bytesDone += read
                    }
                }
                zip.closeEntry()
                entriesDone++
                onProgress(ZipProgress(bytesDone, totalBytes, entriesDone))
            }
        }
    } catch (e: CancellationException) {
        // Cancelado pelo usuário: remove o ZIP parcial para não deixar lixo.
        runCatching {
            DocumentsContract.deleteDocument(context.contentResolver, destUri)
        }
        throw e
    } catch (e: SafException) {
        runCatching {
            DocumentsContract.deleteDocument(context.contentResolver, destUri)
        }
        throw e
    } catch (e: IOException) {
        runCatching {
            DocumentsContract.deleteDocument(context.contentResolver, destUri)
        }
        throw SafException("Falha ao escrever o ZIP.", e)
    }
    onProgress(ZipProgress(bytesDone, totalBytes, entriesDone))
    destUri
}

/**
 * Extrai um ZIP para a pasta de destino, com proteção zip-slip (rejeita caminhos
 * fora do destino), progresso e cancelamento cooperativo.
 * Retorna a quantidade de arquivos extraídos.
 */
suspend fun extractZip(
    context: Context,
    treeUri: Uri,
    destParentDocumentId: String,
    zip: StorageEntry,
    onProgress: (ZipProgress) -> Unit,
): Int = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    val input = resolver.openInputStream(zip.uri)
        ?: throw SafException("Não foi possível abrir o ZIP.")

    // Cache de filhos por diretório (docId → nome → uri) para evitar consultas repetidas.
    val childrenCache = HashMap<String, MutableMap<String, Uri>>()
    fun childrenOf(dirDocumentId: String): MutableMap<String, Uri> =
        childrenCache.getOrPut(dirDocumentId) {
            val map = HashMap<String, Uri>()
            try {
                resolver.query(
                    DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, dirDocumentId),
                    arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                    null, null, null,
                )?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(
                        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    )
                    while (cursor.moveToNext()) {
                        val name = if (nameIndex >= 0) cursor.getString(nameIndex) else null
                        if (!name.isNullOrEmpty()) {
                            map[name] = DocumentsContract.buildDocumentUriUsingTree(
                                treeUri,
                                if (dirDocumentId.endsWith(":")) dirDocumentId + name
                                else "$dirDocumentId/$name",
                            )
                        }
                    }
                }
            } catch (_: Exception) {
                // mapa vazio: tentará criar os itens
            }
            map
        }

    var filesDone = 0
    var bytesDone = 0L
    var lastReport = 0L
    var extracted = 0

    ZipInputStream(BufferedInputStream(input)).use { zip ->
        while (true) {
            ensureActive()
            val entry = zip.nextEntry ?: break
            try {
                requireSafeEntryName(entry.name)
            } catch (e: Exception) {
                throw SafException("ZIP bloqueado por segurança: ${e.message}", e)
            }
            val normalized = entry.name.replace('\\', '/').trimStart('/')
            val segments = normalized.split('/').filter { it.isNotEmpty() }
            if (segments.isEmpty()) {
                zip.closeEntry()
                continue
            }

            // Caminha/cria os diretórios intermediários.
            var currentDirId = destParentDocumentId
            for (i in 0 until segments.lastIndex) {
                ensureActive()
                val dirName = segments[i]
                val existing = childrenOf(currentDirId)[dirName]
                currentDirId = if (existing != null) {
                    DocumentsContract.getDocumentId(existing)
                } else {
                    val created = DocumentsContract.createDocument(
                        resolver,
                        DocumentsContract.buildDocumentUriUsingTree(treeUri, currentDirId),
                        DocumentsContract.Document.MIME_TYPE_DIR,
                        dirName,
                    ) ?: throw SafException("Não foi possível criar a pasta “$dirName”.")
                    val createdId = DocumentsContract.getDocumentId(created)
                    childrenOf(currentDirId)[dirName] = created
                    createdId
                }
            }

            val fileName = segments.last()
            if (entry.isDirectory) {
                val existing = childrenOf(currentDirId)[fileName]
                if (existing == null) {
                    DocumentsContract.createDocument(
                        resolver,
                        DocumentsContract.buildDocumentUriUsingTree(treeUri, currentDirId),
                        DocumentsContract.Document.MIME_TYPE_DIR,
                        fileName,
                    )?.let { childrenOf(currentDirId)[fileName] = it }
                }
                zip.closeEntry()
                continue
            }

            // Arquivo: cria ou sobrescreve.
            val existingFile = childrenOf(currentDirId)[fileName]
            val targetUri = existingFile ?: run {
                val mime = StorageAccess.guessMime(fileName)
                DocumentsContract.createDocument(
                    resolver,
                    DocumentsContract.buildDocumentUriUsingTree(treeUri, currentDirId),
                    mime,
                    fileName,
                ) ?: throw SafException("Não foi possível criar “$fileName”.")
            }
            val output = resolver.openOutputStream(targetUri, "w")
                ?: throw SafException("Não foi possível escrever “$fileName”.")
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            output.use { outs ->
                while (true) {
                    ensureActive()
                    val read = zip.read(buffer)
                    if (read < 0) break
                    outs.write(buffer, 0, read)
                    bytesDone += read
                    if (bytesDone - lastReport >= 256 * 1024) {
                        lastReport = bytesDone
                        onProgress(ZipProgress(bytesDone, null, filesDone))
                    }
                }
                outs.flush()
            }
            zip.closeEntry()
            filesDone++
            extracted++
            onProgress(ZipProgress(bytesDone, null, filesDone))
        }
    }
    onProgress(ZipProgress(bytesDone, null, filesDone))
    extracted
}
