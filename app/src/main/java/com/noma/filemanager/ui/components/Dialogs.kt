package com.noma.filemanager.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.noma.filemanager.model.SortField
import com.noma.filemanager.model.SortOrder
import com.noma.filemanager.model.SortSpec
import com.noma.filemanager.model.StorageEntry
import com.noma.filemanager.model.StorageInfo
import com.noma.filemanager.util.fileTypeLabel
import com.noma.filemanager.util.formatDate
import com.noma.filemanager.util.formatItemCount
import com.noma.filemanager.util.formatSize
import com.noma.filemanager.util.usedFraction
import com.noma.filemanager.viewmodel.ConflictState
import com.noma.filemanager.viewmodel.OpState

/**
 * Diálogo genérico de entrada de texto (nova pasta, novo arquivo, renomear, nome do ZIP).
 * [errorFor] valida o nome em tempo real e devolve uma mensagem em pt-BR ou null.
 */
@Composable
fun TextPromptDialog(
    title: String,
    label: String,
    initial: String,
    confirmText: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    errorFor: (String) -> String? = { null },
) {
    var value by remember { mutableStateOf(initial) }
    val error = errorFor(value)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(label) },
                singleLine = true,
                isError = error != null,
                supportingText = error?.let { { Text(it) } },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(value.trim()) },
                enabled = value.isNotBlank() && error == null,
            ) { Text(confirmText) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}

/** Confirmação simples (exclusões etc.). */
@Composable
fun ConfirmTextDialog(
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}

/** Conflito de nome ao copiar/mover: substituir, manter ambos ou cancelar. */
@Composable
fun ConflictDialog(
    conflict: ConflictState,
    onReplace: () -> Unit,
    onKeepBoth: () -> Unit,
    onCancel: () -> Unit,
) {
    val preview = conflict.conflictingNames.take(3).joinToString("“, “") { "“$it”" }
    val extra = conflict.conflictingNames.size - 3
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Nome já existe") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (conflict.conflictingNames.size == 1) {
                        "Já existe um item chamado $preview nesta pasta."
                    } else {
                        "${conflict.conflictingNames.size} itens já existem aqui: $preview" +
                            if (extra > 0) " e mais $extra" else ""
                    },
                )
                Text(
                    "O que deseja fazer?",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onReplace) { Text("Substituir") }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onKeepBoth) { Text("Manter ambos") }
                TextButton(onClick = onCancel) { Text("Cancelar") }
            }
        },
    )
}

/** Diálogo de ordenação: campo + direção. */
@Composable
fun SortDialog(
    current: SortSpec,
    onApply: (SortSpec) -> Unit,
    onDismiss: () -> Unit,
) {
    var field by remember { mutableStateOf(current.field) }
    var order by remember { mutableStateOf(current.order) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ordenar por") },
        text = {
            Column(Modifier.selectableGroup()) {
                SortField.entries.forEach { option ->
                    SortRadioRow(
                        selected = field == option,
                        label = when (option) {
                            SortField.NAME -> "Nome"
                            SortField.DATE -> "Data de modificação"
                            SortField.SIZE -> "Tamanho"
                            SortField.TYPE -> "Tipo"
                        },
                        onClick = { field = option },
                    )
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                SortRadioRow(
                    selected = order == SortOrder.ASC,
                    label = "Crescente",
                    onClick = { order = SortOrder.ASC },
                )
                SortRadioRow(
                    selected = order == SortOrder.DESC,
                    label = "Decrescente",
                    onClick = { order = SortOrder.DESC },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(SortSpec(field, order)) }) { Text("Aplicar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}

@Composable
private fun SortRadioRow(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Informações de um arquivo/pasta selecionado. */
@Composable
fun FileInfoDialog(
    entry: StorageEntry,
    pathLabel: String,
    onOpenWith: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(entry.name, maxLines = 2) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                InfoLine("Tipo", fileTypeLabel(entry.fileType))
                InfoLine("Tamanho", formatSize(entry.size))
                InfoLine("Modificado", formatDate(entry.lastModified))
                entry.mimeType?.takeIf { it.isNotBlank() }?.let { InfoLine("Formato", it) }
                InfoLine("Caminho", pathLabel)
            }
        },
        confirmButton = {
            if (onOpenWith != null) {
                TextButton(onClick = onOpenWith) { Text("Abrir com…") }
            } else {
                TextButton(onClick = onDismiss) { Text("Fechar") }
            }
        },
        dismissButton = if (onOpenWith != null) {
            { TextButton(onClick = onDismiss) { Text("Fechar") } }
        } else {
            null
        },
    )
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(84.dp),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
    }
}

/** Informações da pasta atual (contador + espaço). */
@Composable
fun FolderInfoDialog(
    folderName: String,
    itemCount: Int,
    storage: StorageInfo?,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(folderName, maxLines = 2) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                InfoLine("Conteúdo", formatItemCount(itemCount))
                val total = storage?.totalBytes
                val free = storage?.freeBytes
                if (total != null || free != null) {
                    val fraction = usedFraction(total, free)
                    if (fraction != null) {
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    InfoLine(
                        "Espaço livre",
                        buildString {
                            append(formatSize(free))
                            if (total != null) {
                                append(" de ")
                                append(formatSize(total))
                            }
                        },
                    )
                } else {
                    InfoLine("Espaço livre", "Desconhecido")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Fechar") }
        },
    )
}

/** Sobre o noma. */
@Composable
fun AboutDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sobre o noma") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("noma — Seus arquivos, em ordem.", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Gerenciador de arquivos 100% offline: sem internet, sem contas, " +
                        "sem anúncios e sem rastreamento.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    "Acesso aos arquivos pelo Armazenamento de Acesso Seguro (SAF) do " +
                        "Android — sem permissões especiais de armazenamento.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    "Ícones: Material Symbols (Apache-2.0).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "Versão 1.0.0",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Start,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Fechar") }
        },
    )
}

/** Progresso da operação em andamento, com cancelamento. */
@Composable
fun OpProgressDialog(
    op: OpState,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { /* obrigatório: só pelo botão Cancelar */ },
        title = { Text(op.label) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val progress = op.progress
                if (progress != null) {
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                op.detail?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium)
                } ?: Text(
                    "Aguarde…",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onCancel) { Text("Cancelar") }
        },
    )
}
