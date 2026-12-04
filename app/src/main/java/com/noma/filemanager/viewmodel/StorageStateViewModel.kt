package com.noma.filemanager.viewmodel

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.noma.filemanager.data.SettingsRepository
import com.noma.filemanager.model.EntryKind
import com.noma.filemanager.model.Settings
import com.noma.filemanager.model.SortSpec
import com.noma.filemanager.model.StorageEntry
import com.noma.filemanager.model.StorageInfo
import com.noma.filemanager.model.StorageVolumeEntry
import com.noma.filemanager.model.TreeEntry
import com.noma.filemanager.model.ViewMode
import com.noma.filemanager.storage.SafException
import com.noma.filemanager.storage.StorageAccess
import com.noma.filemanager.storage.ZipProgress
import com.noma.filemanager.storage.createZip
import com.noma.filemanager.storage.extractZip
import com.noma.filemanager.util.formatItemCount
import com.noma.filemanager.util.formatSize
import com.noma.filemanager.util.sortEntries
import com.noma.filemanager.util.uniqueName
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado de uma pasta na pilha de navegação. */
data class DirState(
    val nav: TreeEntry,
    val entries: List<StorageEntry> = emptyList(),
    val selected: Set<Uri> = emptySet(),
    val loading: Boolean = true,
    val error: String? = null,
    val storage: StorageInfo? = null,
    val sort: SortSpec = SortSpec(),
    val viewMode: ViewMode = ViewMode.LIST,
    val searchActive: Boolean = false,
    val searchQuery: String = "",
)

enum class ClipboardKind { COPY, MOVE }

/** Itens "copiados"/"cortados" aguardando colagem em outra pasta. */
data class ClipboardState(
    val kind: ClipboardKind,
    val items: List<StorageEntry>,
    val sourceLabel: String,
    val sourceTree: Uri,
)

/** Conflito de nome ao colar: usuário escolhe o que fazer. */
data class ConflictState(
    val kind: ClipboardKind,
    val items: List<StorageEntry>,
    val dest: TreeEntry,
    val conflictingNames: List<String>,
    val sourceTree: Uri,
)

enum class ConflictPolicy { REPLACE, KEEP_BOTH, CANCEL }

/** Confirmação pendente (exclusão). */
data class ConfirmState(
    val message: String,
    val confirmLabel: String,
    val action: ConfirmAction,
)

sealed interface ConfirmAction {
    data class DeleteItems(val items: List<StorageEntry>) : ConfirmAction
}

/** Estado de uma operação em andamento (com progresso e cancelamento). */
data class OpState(
    val label: String,
    val progress: Float? = null,
    val detail: String? = null,
)

/** Eventos one-shot (mensagens e navegação). */
sealed interface UiEvent {
    data class ShowMessage(val text: String) : UiEvent
    data object OpenBrowse : UiEvent
    data object GoHome : UiEvent
}

/** Estado global da UI. */
data class UiState(
    val initialized: Boolean = false,
    val settings: Settings = Settings(),
    val roots: List<StorageVolumeEntry> = emptyList(),
    val grantedFolders: List<StorageVolumeEntry> = emptyList(),
    val rootStorage: Map<String, StorageInfo> = emptyMap(),
    val lastLocation: TreeEntry? = null,
    val dirs: List<DirState> = emptyList(),
    val clipboard: ClipboardState? = null,
    val op: OpState? = null,
    val conflict: ConflictState? = null,
    val confirm: ConfirmState? = null,
)

/**
 * ViewModel central do noma: descobre volumes, mantém a pilha de navegação,
 * executa operações SAF/ZIP em segundo plano e expõe o estado da UI.
 */
class StorageStateViewModel(application: Application) : AndroidViewModel(application) {

    private val context: Context = application
    private val repo = SettingsRepository(application)

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events: Flow<UiEvent> = _events.receiveAsFlow()

    private var opJob: Job? = null

    init {
        viewModelScope.launch {
            repo.settings.collect { settings ->
                val previous = _state.value.settings
                _state.update { it.copy(settings = settings) }
                if (previous.showHidden != settings.showHidden && _state.value.dirs.isNotEmpty()) {
                    refreshAll()
                }
            }
        }
        viewModelScope.launch { initialize() }
    }

    // ---------------------------------------------------------------- inicialização

    private suspend fun initialize() {
        refreshCatalog()
        _state.update { it.copy(initialized = true) }
    }

    /** Redescobre volumes, acessos concedidos, espaço e última localização. */
    private suspend fun refreshCatalog() {
        val roots = StorageAccess.discoverVolumes(context).map { volume ->
            StorageVolumeEntry(
                treeUri = StorageAccess.treeUriFor(volume.documentId),
                documentId = volume.documentId,
                name = volume.label,
                isPrimary = volume.isPrimary,
            )
        }
        val storage = roots.mapNotNull { root ->
            val (total, free) = StorageAccess.queryCapacity(context, root.documentId)
            if (total == null && free == null) null
            else root.treeUri.toString() to StorageInfo(root.name, total, free)
        }.toMap()
        val granted = StorageAccess.persistedTrees(context)
            .filter { tree -> roots.none { it.treeUri == tree } }
            .mapNotNull { tree ->
                runCatching {
                    val docId = StorageAccess.treeDocumentIdOf(tree)
                    val label = StorageAccess.resolveTreeLabel(context, tree)
                    StorageVolumeEntry(tree, docId, label, false)
                }.getOrNull()
            }
        val last = repo.readLastLocation()?.let { (tree, docId) ->
            if (StorageAccess.hasPersistedTree(context, tree)) {
                val label = roots.firstOrNull { it.treeUri == tree }?.name
                    ?: runCatching { StorageAccess.resolveTreeLabel(context, tree) }
                        .getOrDefault("Pasta")
                TreeEntry(tree, docId, label)
            } else {
                null
            }
        }
        _state.update {
            it.copy(
                roots = roots,
                grantedFolders = granted,
                rootStorage = storage,
                lastLocation = last,
            )
        }
    }

    /** Recarrega o catálogo (após conceder permissão via seletor). */
    fun refreshCatalogPublic() {
        viewModelScope.launch { refreshCatalog() }
    }

    // ---------------------------------------------------------------- navegação

    private fun currentDir(): DirState? = _state.value.dirs.lastOrNull()

    private fun topIndex(): Int = _state.value.dirs.lastIndex

    private fun updateDir(index: Int, transform: (DirState) -> DirState) {
        _state.update { state ->
            if (index !in state.dirs.indices) return@update state
            state.copy(
                dirs = state.dirs.mapIndexed { i, dir -> if (i == index) transform(dir) else dir },
            )
        }
    }

    /** Abre uma raiz de volume na pilha. */
    fun openVolume(entry: StorageVolumeEntry) {
        pushDir(TreeEntry(entry.treeUri, entry.documentId, entry.name, parent = null))
    }

    /** Abre uma pasta concedida (árvore escolhida pelo usuário). */
    fun openGrantedFolder(entry: StorageVolumeEntry) {
        pushDir(TreeEntry(entry.treeUri, entry.documentId, entry.name, parent = null))
    }

    /** Abre a última localização registrada. */
    fun openLastLocation() {
        val last = _state.value.lastLocation ?: return
        pushDir(last)
    }

    /** Chama o seletor de pastas do sistema — resultado tratado em [onTreePicked]. */
    fun onTreePicked(treeUri: Uri) {
        viewModelScope.launch {
            try {
                StorageAccess.takePersistablePermission(context, treeUri)
                val rootDocId = StorageAccess.treeDocumentIdOf(treeUri)
                val label = StorageAccess.resolveTreeLabel(context, treeUri)
                refreshCatalog()
                pushDir(TreeEntry(treeUri, rootDocId, label, parent = null))
                showMessage("Acesso concedido: $label")
            } catch (e: Exception) {
                showMessage(e.message ?: "Não foi possível usar esta pasta.")
            }
        }
    }

    private fun pushDir(nav: TreeEntry) {
        val sameAsTop = _state.value.dirs.lastOrNull()?.nav?.uri == nav.uri
        if (sameAsTop) {
            refreshTop()
            return
        }
        val sort = repo.readDirSort(nav.treeUri, nav.documentId)
            ?: _state.value.settings.defaultSort
        val dir = DirState(nav = nav, sort = sort)
        _state.update { it.copy(dirs = it.dirs + dir) }
        _events.trySend(UiEvent.OpenBrowse)
        viewModelScope.launch { repo.writeLastLocation(nav.treeUri, nav.documentId) }
        refreshTop()
    }

    /** Voltar: sai da pasta atual; na raiz do volume volta para a tela inicial. */
    fun goBack() {
        val dirs = _state.value.dirs
        if (dirs.isEmpty()) return
        val remaining = dirs.dropLast(1)
        _state.update { it.copy(dirs = remaining) }
        if (remaining.isEmpty()) {
            _events.trySend(UiEvent.GoHome)
        }
    }

    /** Navega até o índice da pilha (breadcrumb). */
    fun popTo(index: Int) {
        if (index < 0) return
        val dirs = _state.value.dirs
        if (index >= dirs.lastIndex) return
        _state.update { it.copy(dirs = dirs.take(index + 1)) }
        refreshTop()
    }

    /** Volta para a tela inicial limpando a pilha. */
    fun goHome() {
        _state.update { it.copy(dirs = emptyList()) }
        _events.trySend(UiEvent.GoHome)
    }

    /** Abre uma entrada da pasta atual: pastas entram na pilha, arquivos abrem no app padrão. */
    fun openChild(entry: StorageEntry) {
        if (!entry.isDirectory) {
            openFile(entry)
            return
        }
        val parent = currentDir()?.nav ?: return
        val childDocumentId = com.noma.filemanager.util.childDocumentId(
            parent.documentId,
            entry.name,
        )
        pushDir(TreeEntry(parent.treeUri, childDocumentId, entry.name, parent))
    }

    fun refreshTop() {
        val index = topIndex()
        if (index >= 0) refresh(index)
    }

    fun refreshAll() {
        for (index in _state.value.dirs.indices) refresh(index)
    }

    private fun refresh(index: Int) {
        viewModelScope.launch { loadInto(index) }
    }

    /** Recarrega a pasta [index] (blocking para chamadas dentro de operações). */
    private suspend fun loadInto(index: Int) {
        val dir = _state.value.dirs.getOrNull(index) ?: return
        updateDir(index) { it.copy(loading = true, error = null) }
        try {
            val entries = StorageAccess.loadChildren(
                context,
                dir.nav.treeUri,
                dir.nav.documentId,
                showHidden = _state.value.settings.showHidden,
            )
            val sorted = sortEntries(entries, dir.sort)
            val (total, free) = StorageAccess.queryCapacity(context, dir.nav.documentId)
            val storage = if (total == null && free == null) {
                null
            } else {
                StorageInfo(dir.nav.label, total, free)
            }
            updateDir(index) {
                it.copy(entries = sorted, loading = false, error = null, storage = storage)
            }
        } catch (e: CancellationException) {
            updateDir(index) { it.copy(loading = false) }
            throw e
        } catch (e: Exception) {
            updateDir(index) {
                it.copy(loading = false, error = e.message ?: "Não foi possível ler a pasta.")
            }
        }
    }

    // ---------------------------------------------------------------- seleção e busca

    fun toggleSelect(entry: StorageEntry) {
        val index = topIndex()
        updateDir(index) { dir ->
            val selected = dir.selected.toMutableSet()
            if (!selected.add(entry.uri)) selected.remove(entry.uri)
            dir.copy(selected = selected)
        }
    }

    fun selectAll(items: List<StorageEntry>) {
        val index = topIndex()
        updateDir(index) { dir -> dir.copy(selected = items.map { it.uri }.toSet()) }
    }

    fun clearSelection() {
        val index = topIndex()
        updateDir(index) { it.copy(selected = emptySet()) }
    }

    fun setSearchActive(active: Boolean) {
        val index = topIndex()
        updateDir(index) {
            it.copy(searchActive = active, searchQuery = if (active) it.searchQuery else "")
        }
    }

    fun setQuery(query: String) {
        val index = topIndex()
        updateDir(index) { it.copy(searchQuery = query) }
    }

    fun setViewMode(mode: ViewMode) {
        val index = topIndex()
        updateDir(index) { it.copy(viewMode = mode) }
    }

    fun applySort(spec: SortSpec) {
        val index = topIndex()
        val dir = currentDir() ?: return
        updateDir(index) { current ->
            current.copy(sort = spec, entries = sortEntries(current.entries, spec))
        }
        viewModelScope.launch {
            repo.writeDirSort(dir.nav.treeUri, dir.nav.documentId, spec)
        }
    }

    // ---------------------------------------------------------------- ações de arquivo

    fun createFolder(name: String) {
        val dir = currentDir() ?: return
        runOp("Criando pasta") {
            StorageAccess.createDirectory(
                context, dir.nav.treeUri, dir.nav.documentId, name,
            )
            loadInto(topIndex())
            "Pasta criada"
        }
    }

    fun createTextFile(name: String) {
        val dir = currentDir() ?: return
        val fileName = if (name.contains('.')) name else "$name.txt"
        runOp("Criando arquivo") {
            StorageAccess.createTextFile(
                context, dir.nav.treeUri, dir.nav.documentId, fileName, "",
            )
            loadInto(topIndex())
            "Arquivo criado"
        }
    }

    fun rename(entry: StorageEntry, newName: String) {
        val dir = currentDir() ?: return
        if (newName.isBlank() || newName == entry.name) return
        runOp("Renomeando") {
            val docId = StorageAccess.documentIdOf(entry.uri)
            StorageAccess.rename(context, dir.nav.treeUri, docId, newName)
            loadInto(topIndex())
            "Renomeado para “$newName”"
        }
    }

    /** Exibe ou não a confirmação de exclusão, conforme as configurações. */
    fun requestDelete(entries: List<StorageEntry>) {
        if (entries.isEmpty()) return
        if (_state.value.settings.confirmDelete) {
            val message = if (entries.size == 1) {
                "Excluir “${entries.first().name}”?" +
                    if (entries.first().kind == EntryKind.DIRECTORY) {
                        " A pasta e todo o seu conteúdo serão excluídos."
                    } else {
                        ""
                    }
            } else {
                "Excluir ${formatItemCount(entries.size)}? Esta ação não pode ser desfeita."
            }
            _state.update {
                it.copy(
                    confirm = ConfirmState(
                        message = message,
                        confirmLabel = "Excluir",
                        action = ConfirmAction.DeleteItems(entries),
                    ),
                )
            }
        } else {
            executeDelete(entries)
        }
    }

    fun dismissConfirm() {
        _state.update { it.copy(confirm = null) }
    }

    fun confirmConfirmed() {
        val confirm = _state.value.confirm ?: return
        _state.update { it.copy(confirm = null) }
        when (val action = confirm.action) {
            is ConfirmAction.DeleteItems -> executeDelete(action.items)
        }
    }

    private fun executeDelete(entries: List<StorageEntry>) {
        val dir = currentDir() ?: return
        runOp("Excluindo") {
            var deleted = 0
            for (entry in entries) {
                ensureActive()
                val docId = StorageAccess.documentIdOf(entry.uri)
                StorageAccess.delete(context, dir.nav.treeUri, docId)
                deleted++
            }
            loadInto(topIndex())
            if (deleted == 1) "1 item excluído" else "$deleted itens excluídos"
        }
    }

    /** Abre arquivo com o app padrão; pastas são navegadas pela UI. */
    fun openFile(entry: StorageEntry) {
        if (entry.isDirectory) return
        try {
            context.startActivity(
                StorageAccess.viewIntent(entry.uri, entry.mimeType)
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } catch (_: ActivityNotFoundException) {
            showMessage("Nenhum app encontrado para abrir “${entry.name}”.")
        } catch (_: Exception) {
            showMessage("Não foi possível abrir “${entry.name}”.")
        }
    }

    /** Abre o seletor "abrir com" do sistema. */
    fun openWith(entry: StorageEntry) {
        if (entry.isDirectory) return
        try {
            val chooser = android.content.Intent.createChooser(
                StorageAccess.viewIntent(entry.uri, entry.mimeType),
                "Abrir “${entry.name}” com",
            ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (_: Exception) {
            showMessage("Não foi possível abrir “${entry.name}”.")
        }
    }

    // ---------------------------------------------------------------- área de transferência

    fun startClipboard(kind: ClipboardKind) {
        val dir = currentDir() ?: return
        val items = dir.entries.filter { it.uri in dir.selected }
        if (items.isEmpty()) return
        _state.update {
            it.copy(
                clipboard = ClipboardState(kind, items, dir.nav.label, dir.nav.treeUri),
                dirs = it.dirs.mapIndexed { i, d ->
                    if (i == it.dirs.lastIndex) d.copy(selected = emptySet()) else d
                },
            )
        }
        showMessage(
            if (kind == ClipboardKind.COPY) "Copiar ${formatItemCount(items.size)} — navegue até o destino"
            else "Mover ${formatItemCount(items.size)} — navegue até o destino",
        )
    }

    fun cancelClipboard() {
        _state.update { it.copy(clipboard = null) }
    }

    /** Cola os itens na pasta atual (com tratamento de conflito). */
    fun pasteHere() {
        val clipboard = _state.value.clipboard ?: return
        val dest = currentDir() ?: return

        // Mover para a própria pasta de origem: evita excluir o próprio item.
        if (clipboard.kind == ClipboardKind.MOVE &&
            clipboard.sourceTree == dest.nav.treeUri
        ) {
            val allAlreadyHere = clipboard.items.all { item ->
                val id = StorageAccess.documentIdOf(item.uri)
                val parent = if ('/' in id) {
                    id.substringBeforeLast('/')
                } else {
                    id.substringBefore(':') + ":"
                }
                parent == dest.nav.documentId
            }
            if (allAlreadyHere) {
                showMessage("Os itens já estão nesta pasta.")
                return
            }
        }

        val existingNames = dest.entries.mapTo(HashSet()) { it.name }
        val conflicts = clipboard.items.filter { it.name in existingNames }.map { it.name }
        if (conflicts.isEmpty()) {
            executePaste(
                kind = clipboard.kind,
                items = clipboard.items,
                sourceTree = clipboard.sourceTree,
                dest = dest.nav,
                existingNames = existingNames,
                keepBothNames = null,
            )
        } else {
            _state.update {
                it.copy(
                    conflict = ConflictState(
                        kind = clipboard.kind,
                        items = clipboard.items,
                        dest = dest.nav,
                        conflictingNames = conflicts,
                        sourceTree = clipboard.sourceTree,
                    ),
                )
            }
        }
    }

    fun resolveConflict(policy: ConflictPolicy) {
        val conflict = _state.value.conflict ?: return
        _state.update { it.copy(conflict = null) }
        when (policy) {
            ConflictPolicy.CANCEL -> Unit // mantém a área de transferência para tentar em outra pasta
            ConflictPolicy.REPLACE -> {
                val dest = currentDir() ?: return
                val existing = dest.entries.mapTo(HashSet()) { it.name }
                executePaste(
                    kind = conflict.kind,
                    items = conflict.items,
                    sourceTree = conflict.sourceTree,
                    dest = dest.nav,
                    existingNames = existing,
                    keepBothNames = null,
                    replaceExisting = true,
                )
            }
            ConflictPolicy.KEEP_BOTH -> {
                val dest = currentDir() ?: return
                val existing = dest.entries.mapTo(HashSet()) { it.name }
                val renaming = HashMap<Uri, String>()
                for (item in conflict.items) {
                    if (item.name in existing) {
                        val renamed = uniqueName(existing, item.name)
                        existing.add(renamed)
                        renaming[item.uri] = renamed
                    }
                }
                executePaste(
                    kind = conflict.kind,
                    items = conflict.items,
                    sourceTree = conflict.sourceTree,
                    dest = dest.nav,
                    existingNames = existing,
                    keepBothNames = renaming,
                )
            }
        }
    }

    private fun executePaste(
        kind: ClipboardKind,
        items: List<StorageEntry>,
        sourceTree: Uri,
        dest: TreeEntry,
        existingNames: Set<String>,
        keepBothNames: Map<Uri, String>?,
        replaceExisting: Boolean = false,
    ) {
        runOp(if (kind == ClipboardKind.COPY) "Copiando" else "Movendo") { setProgress ->
            val destNames = HashSet<String>(existingNames)
            var processed = 0
            for (item in items) {
                ensureActive()
                var source = item
                var targetName = keepBothNames?.get(item.uri)
                val collision = StorageAccess.childExists(
                    context, dest.treeUri, dest.documentId, source.name,
                )
                if (collision && replaceExisting) {
                    val existingUri = StorageAccess.childUri(
                        dest.treeUri, dest.documentId, source.name,
                    )
                    StorageAccess.delete(
                        context, dest.treeUri, StorageAccess.documentIdOf(existingUri),
                    )
                    targetName = null
                } else if (collision && targetName == null) {
                    // Sem política explícita e já sem conflito no estado atual: usa "manter ambos".
                    targetName = uniqueName(destNames, source.name)
                }
                val finalName = targetName ?: source.name
                destNames.add(finalName)

                when (kind) {
                    ClipboardKind.COPY -> {
                        StorageAccess.copyEntry(
                            context = context,
                            treeUri = dest.treeUri,
                            source = source,
                            destParentDocumentId = dest.documentId,
                            onBytes = { },
                            targetName = if (finalName != source.name) finalName else null,
                        )
                    }
                    ClipboardKind.MOVE -> {
                        if (finalName != source.name) {
                            // "Manter ambos" movendo: renomeia na origem antes do movimento.
                            val sourceDocId = StorageAccess.documentIdOf(source.uri)
                            val renamedUri = StorageAccess.rename(
                                context, sourceTree, sourceDocId, finalName,
                            )
                            source = source.copy(uri = renamedUri, name = finalName)
                        }
                        StorageAccess.moveEntry(
                            context = context,
                            treeUri = dest.treeUri,
                            source = source,
                            destParentDocumentId = dest.documentId,
                            onBytes = { },
                        )
                    }
                }
                processed++
                setProgress(processed.toFloat() / items.size, "$processed de ${items.size}")
            }
            _state.update { it.copy(clipboard = null) }
            loadInto(topIndex())
            val verb = if (kind == ClipboardKind.COPY) "Copiado" else "Movido"
            "$verb: ${formatItemCount(items.size)}"
        }
    }

    // ---------------------------------------------------------------- ZIP

    fun createZipFromSelection(zipBaseName: String) {
        val dir = currentDir() ?: return
        val items = dir.entries.filter { it.uri in dir.selected }
        if (items.isEmpty()) return
        runOp("Criando ZIP") { setProgress ->
            val uri = createZip(
                context = context,
                treeUri = dir.nav.treeUri,
                destParentDocumentId = dir.nav.documentId,
                baseName = zipBaseName,
                sources = items,
                onProgress = { p ->
                    val fraction = if (p.bytesTotal != null && p.bytesTotal > 0) {
                        (p.bytesDone.toFloat() / p.bytesTotal.toFloat()).coerceIn(0f, 1f)
                    } else {
                        null
                    }
                    setProgress(
                        fraction,
                        "${formatSize(p.bytesDone)}" +
                            (p.bytesTotal?.let { " de ${formatSize(it)}" } ?: ""),
                    )
                },
            )
            val actualName = runCatching {
                context.contentResolver.query(
                    uri,
                    arrayOf(android.provider.DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                    null, null, null,
                )?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
            }.getOrNull() ?: zipBaseName
            clearSelection()
            loadInto(topIndex())
            "ZIP criado: “$actualName”"
        }
    }

    fun extractZipEntry(entry: StorageEntry) {
        val dir = currentDir() ?: return
        runOp("Extraindo ZIP") { setProgress ->
            val total = extractZip(
                context = context,
                treeUri = dir.nav.treeUri,
                destParentDocumentId = dir.nav.documentId,
                zip = entry,
                onProgress = { p ->
                    setProgress(
                        null,
                        "${p.entriesDone} ${if (p.entriesDone == 1) "arquivo" else "arquivos"}" +
                            " · ${formatSize(p.bytesDone)}",
                    )
                },
            )
            clearSelection()
            loadInto(topIndex())
            "Extraído: ${formatItemCount(total)}"
        }
    }

    // ---------------------------------------------------------------- operações genéricas

    /**
     * Executa uma operação em segundo plano com estado de progresso,
     * cancelamento cooperativo e mensagens em pt-BR.
     */
    private fun runOp(
        label: String,
        block: suspend CoroutineScope.(
            setProgress: (Float?, String?) -> Unit,
        ) -> String,
    ) {
        if (_state.value.op != null) {
            showMessage("Aguarde: outra operação está em andamento.")
            return
        }
        opJob = viewModelScope.launch {
            _state.update { it.copy(op = OpState(label)) }
            val setProgress: (Float?, String?) -> Unit = { fraction, detail ->
                _state.update { state ->
                    val op = state.op ?: return@update state
                    state.copy(op = op.copy(progress = fraction, detail = detail))
                }
            }
            try {
                val message = block(setProgress)
                _state.update { it.copy(op = null) }
                showMessage(message)
            } catch (e: CancellationException) {
                _state.update { it.copy(op = null) }
                showMessage("Operação cancelada")
            } catch (e: Exception) {
                _state.update { it.copy(op = null) }
                showMessage(e.message ?: "Não foi possível concluir a operação.")
            }
        }
    }

    /** Cancela a operação em andamento. */
    fun cancelOp() {
        opJob?.cancel()
    }

    fun showMessage(text: String) {
        _events.trySend(UiEvent.ShowMessage(text))
    }

    // ---------------------------------------------------------------- configurações

    fun updateSettings(transform: (Settings) -> Settings) {
        viewModelScope.launch {
            val previous = _state.value.settings
            val updated = transform(previous)
            if (updated == previous) return@launch
            repo.write(updated)
            _state.update { it.copy(settings = updated) }
        }
    }
}
