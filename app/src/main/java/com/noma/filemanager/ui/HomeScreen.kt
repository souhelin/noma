package com.noma.filemanager.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.noma.filemanager.model.StorageInfo
import com.noma.filemanager.model.StorageVolumeEntry
import com.noma.filemanager.ui.icons.AppIcons
import com.noma.filemanager.util.formatItemCount
import com.noma.filemanager.util.formatSize
import com.noma.filemanager.util.usedFraction
import com.noma.filemanager.viewmodel.StorageStateViewModel

/**
 * Tela inicial: últimos locais, volumes, pastas adicionadas e aviso de limitações.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    vm: StorageStateViewModel,
    onOpenSettings: () -> Unit,
) {
    val state by vm.state.collectAsState()

    val pickTree = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) vm.onTreePicked(uri)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("noma") },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(AppIcons.Settings, contentDescription = "Configurações")
                    }
                },
            )
        },
    ) { padding ->
        if (!state.initialized) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            state.lastLocation?.let { last ->
                item(key = "last") {
                    Card(
                        onClick = { vm.openLastLocation() },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                AppIcons.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Continuar de onde parou",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    last.label,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                            Icon(AppIcons.ArrowDropDown, contentDescription = null)
                        }
                    }
                }
            }

            if (state.roots.isEmpty()) {
                item(key = "noroots") {
                    Text(
                        "Nenhum armazenamento encontrado neste aparelho.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            items(state.roots, key = { it.treeUri.toString() }) { root ->
                StorageCard(
                    entry = root,
                    info = state.rootStorage[root.treeUri.toString()],
                    onClick = { vm.openVolume(root) },
                )
            }

            if (state.grantedFolders.isNotEmpty()) {
                item(key = "granted-header") {
                    Text(
                        "Pastas adicionadas",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                items(state.grantedFolders, key = { it.treeUri.toString() }) { folder ->
                    Card(
                        onClick = { vm.openGrantedFolder(folder) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                AppIcons.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                folder.name,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                            )
                            Icon(AppIcons.ArrowDropDown, contentDescription = null)
                        }
                    }
                }
            }

            item(key = "add") {
                OutlinedButton(
                    onClick = { pickTree.launch(null) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(AppIcons.CreateNewFolder, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Adicionar pasta")
                }
            }

            item(key = "limits") {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            AppIcons.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                "Limitações do Android",
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Spacer(Modifier.size(4.dp))
                            Text(
                                "Por restrições do sistema, o noma não consegue acessar as " +
                                    "pastas Android/data e Android/obb de outros apps. " +
                                    "Arquivos abertos por outros apps só aparecem após você " +
                                    "adicionar a pasta aqui.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item(key = "footer") {
                Text(
                    "noma 1.0.0 · Seus arquivos, em ordem.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun StorageCard(
    entry: StorageVolumeEntry,
    info: StorageInfo?,
    onClick: () -> Unit,
) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    AppIcons.Storage,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(12.dp))
                Text(entry.name, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.size(12.dp))
            val fraction = usedFraction(info?.totalBytes, info?.freeBytes)
            if (fraction != null) {
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    "${formatSize(info?.freeBytes)} livres de ${formatSize(info?.totalBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.size(8.dp))
                Text(
                    "Espaço desconhecido",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
