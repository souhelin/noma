package com.noma.filemanager.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsState
import com.noma.filemanager.model.FileType
import com.noma.filemanager.model.SortSpec
import com.noma.filemanager.model.StorageEntry
import com.noma.filemanager.model.ViewMode
import com.noma.filemanager.ui.components.ConfirmTextDialog
import com.noma.filemanager.ui.components.FileInfoDialog
import com.noma.filemanager.ui.components.FolderInfoDialog
import com.noma.filemanager.ui.components.SortDialog
import com.noma.filemanager.ui.components.TextPromptDialog
import com.noma.filemanager.ui.icons.AppIcons
import com.noma.filemanager.util.displayName
import com.noma.filemanager.util.formatItemCount
import com.noma.filemanager.util.formatSize
import com.noma.filemanager.util.formatDate
import com.noma.filemanager.util.fileTypeLabel
import com.noma.filemanager.viewmodel.ClipboardKind
import com.noma.filemanager.viewmodel.ConflictPolicy
import com.noma.filemanager.viewmodel.DirState
import com.noma.filemanager.viewmodel.StorageStateViewModel
import java.util.Locale

/** Pedidos de entrada de texto exibidos como diálogo sobre a lista. */
private sealed interface PromptRequest {
    val title: String
    val label: String
    val initial: String
    val confirmText: String

    data object NewFolder : PromptRequest {
        override val title: String = "Nova pasta"
        override val label: String = "Nome da pasta"
        override val initial: String = ""
        override val confirmText: String = "Criar"
    }

    data object NewFile : PromptRequest {
        override val title: String = "Novo arquivo de texto"
        override val label: String = "Nome do arquivo"
        override val initial: String = ""
        override val confirmText: String = "Criar"
    }

    data class Rename(val entry: StorageEntry) : PromptRequest {
        override val title: String = "Renomear"
        override val label: String = "Novo nome"
        override val initial: String = entry.name
        override val confirmText: String = "Renomear"
    }

    data class ZipName(val defaultName: String) : PromptRequest {
        override val title: String = "Criar arquivo ZIP"
        override val label: String = "Nome do ZIP"
        override val initial: String = defaultName
        override val confirmText: String = "Criar ZIP"
    }
}

/**
 * Tela de navegação de arquivos: breadcrumb, lista/grid, seleção múltipla,
 * busca, ordenação e ações (copiar, mover, excluir, ZIP…).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseScreen(
    vm: StorageStateViewModel,
    onOpenSettings: () -> Unit,
) {
    val state by vm.state.collectAsState()
    val dir: DirState = state.dirs.lastOrNull() ?: return
    val context = LocalContext.current

    BackHandler { vm.goBack() }

    var prompt by remember { mutableStateOf<PromptRequest?>(null) }
    var showSortDialog by remember { mutableStateOf(false) }
    var showFolderInfo by remember { mutableStateOf(false) }
    var infoEntry by remember { mutableStateOf<StorageEntry?>(null) }
    var overflowMenu by remember { mutableStateOf(false) }
    var selectionMenu by remember { mutableStateOf(false) }

    val selectionMode = dir.selected.isNotEmpty()
    val clipboard = state.clipboard
    val visibleEntries = remember(dir.entries, dir.searchQuery) {
        val query = dir.searchQuery.trim()
        if (query.isEmpty()) {
            dir.entries
        } else {
            dir.entries.filter { entry ->
                entry.name.contains(query, ignoreCase = true)
            }
        }
    }
    val selectedEntries = remember(dir.entries, dir.selected) {
        dir.entries.filter { it.uri in dir.selected }
    }
    val existingNames = remember(dir.entries) {
        dir.entries.mapTo(HashSet()) { it.name }
    }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(dir.searchActive) {
        if (dir.searchActive) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    Scaffold(
        topBar = {
            when {
                selectionMode -> TopAppBar(
                    title = { Text("${dir.selected.size} selecionados") },
                    navigationIcon = {
                        IconButton(onClick = { vm.clearSelection() }) {
                            Icon(AppIcons.Close, contentDescription = "Limpar seleção")
                        }
                    },
                )

                dir.searchActive -> TopAppBar(
                    title = {
                        OutlinedTextField(
                            value = dir.searchQuery,
                            onValueChange = vm::setQuery,
                            placeholder = { Text("Buscar nesta pasta") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester),
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { vm.setSearchActive(false) }) {
                            Icon(AppIcons.ArrowBack, contentDescription = "Fechar busca")
                        }
                    },
                    actions = {
                        if (dir.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { vm.setQuery("") }) {
                                Icon(AppIcons.Close, contentDescription = "Limpar busca")
                            }
                        }
                    },
                )

                else -> TopAppBar(
                    title = {
                        Column {
                            Text(
                                dir.nav.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                formatItemCount(visibleEntries.size),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { vm.goBack() }) {
                            Icon(AppIcons.ArrowBack, contentDescription = "Voltar")
                        }
                    },
                    actions = {
                        IconButton(onClick = { vm.setSearchActive(true) }) {
                            Icon(AppIcons.Search, contentDescription = "Buscar")
                        }
                        IconButton(onClick = { showSortDialog = true }) {
                            Icon(AppIcons.Sort, contentDescription = "Ordenar")
                        }
                        IconButton(onClick = {
                            vm.setViewMode(
                                if (dir.viewMode == ViewMode.LIST) ViewMode.GRID else ViewMode.LIST,
                            )
                        }) {
                            Icon(
                                if (dir.viewMode == ViewMode.LIST) {
                                    AppIcons.ViewModule
                                } else {
                                    AppIcons.ViewList
                                },
                                contentDescription = if (dir.viewMode == ViewMode.LIST) {
                                    "Exibir em grade"
                                } else {
                                    "Exibir em lista"
                                },
                            )
                        }
                        Box {
                            IconButton(onClick = { overflowMenu = true }) {
                                Icon(AppIcons.MoreVert, contentDescription = "Mais opções")
                            }
                            DropdownMenu(
                                expanded = overflowMenu,
                                onDismissRequest = { overflowMenu = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Selecionar tudo") },
                                    leadingIcon = { Icon(AppIcons.SelectAll, contentDescription = null) },
                                    enabled = visibleEntries.isNotEmpty(),
                                    onClick = {
                                        overflowMenu = false
                                        vm.selectAll(visibleEntries)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Informações da pasta") },
                                    leadingIcon = { Icon(AppIcons.Info, contentDescription = null) },
                                    onClick = {
                                        overflowMenu = false
                                        showFolderInfo = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Atualizar") },
                                    leadingIcon = { Icon(AppIcons.Refresh, contentDescription = null) },
                                    onClick = {
                                        overflowMenu = false
                                        vm.refreshTop()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Configurações") },
                                    leadingIcon = {
                                        Icon(AppIcons.Settings, contentDescription = null)
                                    },
                                    onClick = {
                                        overflowMenu = false
                                        onOpenSettings()
                                    },
                                )
                            }
                        }
                    },
                )
            }
        },
        bottomBar = {
            when {
                selectionMode -> SelectionBar(
                    count = dir.selected.size,
                    onCopy = { vm.startClipboard(ClipboardKind.COPY) },
                    onMove = { vm.startClipboard(ClipboardKind.MOVE) },
                    onDelete = { vm.requestDelete(selectedEntries) },
                    onZip = {
                        val defaultName = if (selectedEntries.size == 1) {
                            val name = selectedEntries.first().name
                            if (name.endsWith(".zip", ignoreCase = true)) name else "$name.zip"
                        } else {
                            "Arquivos.zip"
                        }
                        prompt = PromptRequest.ZipName(defaultName)
                    },
                    menuExpanded = selectionMenu,
                    onMenuExpandedChange = { selectionMenu = it },
                    onRename = {
                        selectionMenu = false
                        selectedEntries.firstOrNull()?.let { prompt = PromptRequest.Rename(it) }
                    },
                    onInfo = {
                        selectionMenu = false
                        selectedEntries.firstOrNull()?.let { infoEntry = it }
                    },
                    onOpenWith = {
                        selectionMenu = false
                        selectedEntries.firstOrNull()?.let(vm::openWith)
                    },
                    canRenameSingle = selectedEntries.size == 1,
                    singleEntry = selectedEntries.firstOrNull(),
                    onExtract = {
                        selectionMenu = false
                        selectedEntries.firstOrNull()?.let(vm::extractZipEntry)
                    },
                )

                clipboard != null -> ClipboardBar(
                    kind = clipboard.kind,
                    count = clipboard.items.size,
                    destination = dir.nav.label,
                    onPaste = vm::pasteHere,
                    onCancel = vm::cancelClipboard,
                )
            }
        },
        floatingActionButton = {
            if (!selectionMode && clipboard == null && state.op == null) {
                var fabMenu by remember { mutableStateOf(false) }
                Box {
                    FloatingActionButton(onClick = { fabMenu = true }) {
                        Icon(AppIcons.NoteAdd, contentDescription = "Criar")
                    }
                    DropdownMenu(expanded = fabMenu, onDismissRequest = { fabMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Nova pasta") },
                            leadingIcon = {
                                Icon(AppIcons.CreateNewFolder, contentDescription = null)
                            },
                            onClick = {
                                fabMenu = false
                                prompt = PromptRequest.NewFolder
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Novo arquivo de texto") },
                            leadingIcon = { Icon(AppIcons.NoteAdd, contentDescription = null) },
                            onClick = {
                                fabMenu = false
                                prompt = PromptRequest.NewFile
                            },
                        )
                    }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (!selectionMode && !dir.searchActive) {
                BreadcrumbRow(
                    labels = state.dirs.map { it.nav.label },
                    onHome = vm::goHome,
                    onCrumb = { index -> vm.popTo(index) },
                )
                dir.storage?.let { storage ->
                    if (storage.freeBytes != null || storage.totalBytes != null) {
                        Text(
                            buildString {
                                append(formatItemCount(visibleEntries.size))
                                if (storage.freeBytes != null) {
                                    append(" · ")
                                    append(formatSize(storage.freeBytes))
                                    append(" livres")
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            when {
                dir.error != null && dir.entries.isEmpty() -> ErrorState(
                    message = dir.error ?: "Erro",
                    onRetry = vm::refreshTop,
                    onBack = vm::goBack,
                )

                dir.loading && dir.entries.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }

                visibleEntries.isEmpty() && dir.searchActive -> EmptyState(
                    icon = AppIcons.Search,
                    message = "Nenhum arquivo corresponde a “${dir.searchQuery}”",
                )

                visibleEntries.isEmpty() -> EmptyState(
                    icon = AppIcons.FolderOpen,
                    message = "Pasta vazia",
                )

                dir.viewMode == ViewMode.LIST -> EntryList(
                    entries = visibleEntries,
                    dir = dir,
                    selectionMode = selectionMode,
                    showExtensions = state.settings.showExtensions,
                    onTap = { entry ->
                        if (selectionMode) vm.toggleSelect(entry) else vm.openChild(entry)
                    },
                    onLongPress = { vm.toggleSelect(it) },
                    onLoadingMore = null,
                )

                else -> EntryGrid(
                    entries = visibleEntries,
                    dir = dir,
                    selectionMode = selectionMode,
                    showExtensions = state.settings.showExtensions,
                    onTap = { entry ->
                        if (selectionMode) vm.toggleSelect(entry) else vm.openChild(entry)
                    },
                    onLongPress = { vm.toggleSelect(it) },
                )
            }
        }
    }

    // ---------------------------------------------------------------- diálogos

    when (val request = prompt) {
        null -> Unit
        PromptRequest.NewFolder -> TextPromptDialog(
            title = request.title,
            label = request.label,
            initial = request.initial,
            confirmText = request.confirmText,
            errorFor = { name ->
                if (name in existingNames) "Já existe “$name” nesta pasta" else null
            },
            onConfirm = { name ->
                prompt = null
                vm.createFolder(name)
            },
            onDismiss = { prompt = null },
        )

        PromptRequest.NewFile -> TextPromptDialog(
            title = request.title,
            label = request.label,
            initial = request.initial,
            confirmText = request.confirmText,
            errorFor = { name ->
                val finalName = if (name.contains('.')) name else "$name.txt"
                if (finalName in existingNames) "Já existe “$finalName” nesta pasta" else null
            },
            onConfirm = { name ->
                prompt = null
                vm.createTextFile(name)
            },
            onDismiss = { prompt = null },
        )

        is PromptRequest.Rename -> TextPromptDialog(
            title = request.title,
            label = request.label,
            initial = request.initial,
            confirmText = request.confirmText,
            errorFor = { name ->
                when {
                    name == request.entry.name -> null
                    name in existingNames -> "Já existe “$name” nesta pasta"
                    else -> null
                }
            },
            onConfirm = { name ->
                prompt = null
                vm.rename(request.entry, name)
            },
            onDismiss = { prompt = null },
        )

        is PromptRequest.ZipName -> TextPromptDialog(
            title = request.title,
            label = request.label,
            initial = request.initial,
            confirmText = request.confirmText,
            onConfirm = { name ->
                prompt = null
                vm.createZipFromSelection(name.removeSuffix(".zip").ifBlank { "Arquivos" })
            },
            onDismiss = { prompt = null },
        )
    }

    if (showSortDialog) {
        SortDialog(
            current = dir.sort,
            onApply = { spec: SortSpec ->
                showSortDialog = false
                vm.applySort(spec)
            },
            onDismiss = { showSortDialog = false },
        )
    }

    if (showFolderInfo) {
        FolderInfoDialog(
            folderName = dir.nav.label,
            itemCount = dir.entries.size,
            storage = dir.storage,
            onDismiss = { showFolderInfo = false },
        )
    }

    infoEntry?.let { entry ->
        val pathLabel = remember(state.dirs, entry) {
            (state.dirs.joinToString(" / ") { it.nav.label } + " / " + entry.name)
        }
        FileInfoDialog(
            entry = entry,
            pathLabel = pathLabel,
            onOpenWith = if (entry.isDirectory) null else {
                {
                    infoEntry = null
                    vm.openWith(entry)
                }
            },
            onDismiss = { infoEntry = null },
        )
    }
}

// ---------------------------------------------------------------- componentes

@Composable
private fun BreadcrumbRow(
    labels: List<String>,
    onHome: () -> Unit,
    onCrumb: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = onHome) {
            Icon(
                AppIcons.Home,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text("Início")
        }
        labels.forEachIndexed { index, label ->
            Text(
                "›",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
            if (index == labels.lastIndex) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 8.dp),
                )
            } else {
                TextButton(onClick = { onCrumb(index) }) {
                    Text(
                        label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
    HorizontalDivider()
}

@Composable
private fun EntryList(
    entries: List<StorageEntry>,
    dir: DirState,
    selectionMode: Boolean,
    showExtensions: Boolean,
    onTap: (StorageEntry) -> Unit,
    onLongPress: (StorageEntry) -> Unit,
    onLoadingMore: (() -> Unit)?,
) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(entries, key = { it.uri }) { entry ->
            val selected = entry.uri in dir.selected
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(entry.uri, selectionMode) {
                        detectTapGestures(
                            onTap = { onTap(entry) },
                            onLongPress = { onLongPress(entry) },
                        )
                    }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    iconFor(entry.fileType),
                    contentDescription = null,
                    tint = iconTint(entry.fileType),
                    modifier = Modifier.size(28.dp),
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        displayName(entry.name, showExtensions, entry.isDirectory),
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        entryLine(entry),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (selectionMode) {
                    Checkbox(
                        checked = selected,
                        onCheckedChange = null,
                    )
                } else if (entry.isDirectory) {
                    Icon(
                        AppIcons.ArrowDropDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.graphicsLayer { rotationZ = -90f },
                    )
                }
            }
        }
        onLoadingMore?.let { item { it() } }
    }
}

@Composable
private fun EntryGrid(
    entries: List<StorageEntry>,
    dir: DirState,
    selectionMode: Boolean,
    showExtensions: Boolean,
    onTap: (StorageEntry) -> Unit,
    onLongPress: (StorageEntry) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 104.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        gridItems(entries, key = { it.uri }) { entry ->
            val selected = entry.uri in dir.selected
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(entry.uri, selectionMode) {
                        detectTapGestures(
                            onTap = { onTap(entry) },
                            onLongPress = { onLongPress(entry) },
                        )
                    }
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box {
                    Icon(
                        iconFor(entry.fileType),
                        contentDescription = null,
                        tint = iconTint(entry.fileType),
                        modifier = Modifier.size(48.dp),
                    )
                    if (selectionMode) {
                        Checkbox(
                            checked = selected,
                            onCheckedChange = null,
                            modifier = Modifier.align(Alignment.TopEnd),
                        )
                    }
                }
                Spacer(Modifier.size(6.dp))
                Text(
                    displayName(entry.name, showExtensions, entry.isDirectory),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun SelectionBar(
    count: Int,
    onCopy: () -> Unit,
    onMove: () -> Unit,
    onDelete: () -> Unit,
    onZip: () -> Unit,
    menuExpanded: Boolean,
    onMenuExpandedChange: (Boolean) -> Unit,
    onRename: () -> Unit,
    onInfo: () -> Unit,
    onOpenWith: () -> Unit,
    canRenameSingle: Boolean,
    singleEntry: StorageEntry?,
    onExtract: () -> Unit,
) {
    Surface(tonalElevation = 3.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "$count",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 8.dp, end = 4.dp),
            )
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onCopy) {
                Icon(AppIcons.ContentCopy, contentDescription = "Copiar")
            }
            IconButton(onClick = onMove) {
                Icon(AppIcons.Move, contentDescription = "Mover")
            }
            IconButton(onClick = onDelete) {
                Icon(AppIcons.Delete, contentDescription = "Excluir")
            }
            IconButton(onClick = onZip) {
                Icon(AppIcons.FolderZip, contentDescription = "Criar ZIP")
            }
            Box {
                IconButton(onClick = { onMenuExpandedChange(true) }) {
                    Icon(AppIcons.MoreVert, contentDescription = "Mais ações")
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { onMenuExpandedChange(false) },
                ) {
                    if (canRenameSingle && singleEntry != null) {
                        DropdownMenuItem(
                            text = { Text("Renomear") },
                            leadingIcon = { Icon(AppIcons.Rename, contentDescription = null) },
                            onClick = onRename,
                        )
                    }
                    if (singleEntry != null && !singleEntry.isDirectory) {
                        DropdownMenuItem(
                            text = { Text("Informações") },
                            leadingIcon = { Icon(AppIcons.Info, contentDescription = null) },
                            onClick = onInfo,
                        )
                        DropdownMenuItem(
                            text = { Text("Abrir com…") },
                            leadingIcon = { Icon(AppIcons.OpenInNew, contentDescription = null) },
                            onClick = onOpenWith,
                        )
                    }
                    if (singleEntry != null && isExtractable(singleEntry)) {
                        DropdownMenuItem(
                            text = { Text("Extrair ZIP aqui") },
                            leadingIcon = { Icon(AppIcons.Unarchive, contentDescription = null) },
                            onClick = onExtract,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClipboardBar(
    kind: ClipboardKind,
    count: Int,
    destination: String,
    onPaste: () -> Unit,
    onCancel: () -> Unit,
) {
    Surface(tonalElevation = 3.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                if (kind == ClipboardKind.COPY) AppIcons.ContentCopy else AppIcons.Move,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "${if (kind == ClipboardKind.COPY) "Copiar" else "Mover"} " +
                        formatItemCount(count),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    "Destino: $destination",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(onClick = onPaste) { Text("Colar") }
            TextButton(onClick = onCancel) { Text("Cancelar") }
        }
    }
}

@Composable
private fun EmptyState(
    icon: ImageVector,
    message: String,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(56.dp),
        )
        Spacer(Modifier.size(16.dp))
        Text(
            message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

@Composable
private fun ErrorState(
    message: String,
    onRetry: () -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            AppIcons.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(56.dp),
        )
        Spacer(Modifier.size(16.dp))
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Spacer(Modifier.size(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onRetry) { Text("Tentar novamente") }
            TextButton(onClick = onBack) { Text("Voltar") }
        }
    }
}

// ---------------------------------------------------------------- utilitários de UI

private fun entryLine(entry: StorageEntry): String = buildString {
    if (!entry.isDirectory) {
        append(formatSize(entry.size))
        append(" · ")
    }
    append(formatDate(entry.lastModified))
}

private fun isExtractable(entry: StorageEntry): Boolean =
    !entry.isDirectory && (
        entry.name.endsWith(".zip", ignoreCase = true) ||
            entry.mimeType?.contains("zip", ignoreCase = true) == true
        )

@Composable
private fun iconFor(fileType: FileType): ImageVector = when (fileType) {
    FileType.DIRECTORY -> AppIcons.Folder
    FileType.IMAGE -> AppIcons.Image
    FileType.VIDEO -> AppIcons.Videocam
    FileType.AUDIO -> AppIcons.MusicNote
    FileType.TEXT -> AppIcons.Description
    FileType.PDF -> AppIcons.PictureAsPdf
    FileType.ARCHIVE -> AppIcons.FolderZip
    FileType.CODE -> AppIcons.Code
    FileType.OTHER -> AppIcons.InsertDriveFile
}

@Composable
private fun iconTint(fileType: FileType): androidx.compose.ui.graphics.Color =
    when (fileType) {
        FileType.DIRECTORY -> MaterialTheme.colorScheme.primary
        FileType.IMAGE -> MaterialTheme.colorScheme.tertiary
        FileType.VIDEO -> MaterialTheme.colorScheme.tertiary
        FileType.AUDIO -> MaterialTheme.colorScheme.secondary
        FileType.PDF -> MaterialTheme.colorScheme.error
        FileType.ARCHIVE -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
