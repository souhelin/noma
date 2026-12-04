package com.noma.filemanager.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.noma.filemanager.model.SortOrder
import com.noma.filemanager.model.ThemeOption
import com.noma.filemanager.ui.components.AboutDialog
import com.noma.filemanager.ui.components.SortDialog
import com.noma.filemanager.ui.icons.AppIcons
import com.noma.filemanager.viewmodel.StorageStateViewModel
import androidx.lifecycle.compose.collectAsState

/**
 * Configurações: tema, cores dinâmicas, ocultos, extensões, confirmação de
 * exclusão, ordenação padrão e sobre.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    vm: StorageStateViewModel,
    onBack: () -> Unit,
) {
    val state by vm.state.collectAsState()
    val settings = state.settings
    var showSortDialog by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Configurações") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(AppIcons.ArrowBack, contentDescription = "Voltar")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "appearance") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Aparência", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.padding(8.dp))
                        ThemeOption.entries.forEach { option ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .selectable(
                                        selected = settings.theme == option,
                                        role = Role.RadioButton,
                                    ) {
                                        vm.updateSettings { it.copy(theme = option) }
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = settings.theme == option,
                                    onClick = null,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    when (option) {
                                        ThemeOption.SYSTEM -> "Seguir o sistema"
                                        ThemeOption.LIGHT -> "Claro"
                                        ThemeOption.DARK -> "Escuro"
                                    },
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            }
                        }
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        SettingsSwitch(
                            title = "Cores dinâmicas",
                            description = "Usa o Material You do aparelho (Android 12+)",
                            checked = settings.dynamicColor,
                            onCheckedChange = { checked ->
                                vm.updateSettings { it.copy(dynamicColor = checked) }
                            },
                        )
                    }
                }
            }

            item(key = "files") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Arquivos", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.padding(8.dp))
                        SettingsSwitch(
                            title = "Exibir arquivos ocultos",
                            description = "Mostra itens que começam com ponto (.)",
                            checked = settings.showHidden,
                            onCheckedChange = { checked ->
                                vm.updateSettings { it.copy(showHidden = checked) }
                            },
                        )
                        SettingsSwitch(
                            title = "Mostrar extensão dos arquivos",
                            description = "Ex.: “documento.txt” em vez de “documento”",
                            checked = settings.showExtensions,
                            onCheckedChange = { checked ->
                                vm.updateSettings { it.copy(showExtensions = checked) }
                            },
                        )
                        SettingsSwitch(
                            title = "Confirmar antes de excluir",
                            description = "Pede confirmação em toda exclusão",
                            checked = settings.confirmDelete,
                            onCheckedChange = { checked ->
                                vm.updateSettings { it.copy(confirmDelete = checked) }
                            },
                        )
                    }
                }
            }

            item(key = "sort") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showSortDialog = true },
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(AppIcons.Sort, contentDescription = null)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Ordenação padrão",
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                "${fieldName(settings.defaultSort.field)} · " +
                                    orderName(settings.defaultSort.order)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(AppIcons.ArrowDropDown, contentDescription = null)
                    }
                }
            }

            item(key = "about") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showAbout = true },
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(AppIcons.Info, contentDescription = null)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Sobre o noma", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Offline · sem anúncios · versão 1.0.0",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(AppIcons.ArrowDropDown, contentDescription = null)
                    }
                }
            }

            item(key = "limits") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                AppIcons.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Limitações conhecidas", style = MaterialTheme.typography.titleSmall)
                        }
                        Spacer(Modifier.padding(6.dp))
                        Text(
                            "• Android/data e Android/obb: bloqueados pelo Android para apps " +
                                "de terceiros — o noma não promete acesso a essas pastas.\n" +
                            "• O acesso usa o Armazenamento de Acesso Seguro (SAF): pastas " +
                                "adicionadas permanecem acessíveis mesmo após reiniciar o aparelho.\n" +
                            "• O noma não tem permissão de internet: tudo acontece localmente.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item(key = "spacer") { Spacer(Modifier.padding(4.dp)) }
        }
    }

    if (showSortDialog) {
        SortDialog(
            current = settings.defaultSort,
            onApply = { spec ->
                vm.updateSettings { it.copy(defaultSort = spec) }
                showSortDialog = false
            },
            onDismiss = { showSortDialog = false },
        )
    }

    if (showAbout) {
        AboutDialog(onDismiss = { showAbout = false })
    }
}

@Composable
private fun SettingsSwitch(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun fieldName(field: com.noma.filemanager.model.SortField): String =
    when (field) {
        com.noma.filemanager.model.SortField.NAME -> "Nome"
        com.noma.filemanager.model.SortField.DATE -> "Data"
        com.noma.filemanager.model.SortField.SIZE -> "Tamanho"
        com.noma.filemanager.model.SortField.TYPE -> "Tipo"
    }

private fun orderName(order: SortOrder): String = when (order) {
    SortOrder.ASC -> "crescente"
    SortOrder.DESC -> "decrescente"
}
