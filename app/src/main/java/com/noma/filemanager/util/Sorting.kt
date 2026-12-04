package com.noma.filemanager.util

import com.noma.filemanager.model.SortField
import com.noma.filemanager.model.SortOrder
import com.noma.filemanager.model.SortSpec
import com.noma.filemanager.model.StorageEntry
import java.text.Collator
import java.util.Locale

private val collator: Collator = Collator.getInstance(Locale("pt", "BR")).apply {
    strength = Collator.PRIMARY
}

private val nameComparator: Comparator<StorageEntry> =
    compareBy(collator) { entry: StorageEntry -> entry.name }

/**
 * Ordena as entradas conforme [spec], com as regras do noma:
 * - pastas sempre antes de arquivos (em ambas as direções);
 * - nomes em ordem alfabética pt-BR, sem diferenciar maiúsculas;
 * - datas e tamanhos desconhecidos (null) sempre por último;
 * - desempate sempre pelo nome.
 */
fun sortEntries(entries: List<StorageEntry>, spec: SortSpec): List<StorageEntry> {
    val descending = spec.order == SortOrder.DESC
    val directoriesFirst: Comparator<StorageEntry> =
        compareBy { entry -> if (entry.isDirectory) 0 else 1 }

    val ordered: Comparator<StorageEntry> = when (spec.field) {
        SortField.NAME ->
            if (descending) nameComparator.reversed() else nameComparator

        SortField.TYPE -> {
            val byType = compareBy<StorageEntry> { entry -> fileTypeRank(entry.fileType) }
            if (descending) byType.reversed() else byType
        }

        SortField.DATE -> {
            val byDate = Comparator<StorageEntry> { a, b ->
                (a.lastModified ?: 0L).compareTo(b.lastModified ?: 0L)
            }
            if (descending) Comparator.nullsLast(byDate.reversed())
            else Comparator.nullsLast(byDate)
        }

        SortField.SIZE -> {
            val bySize = Comparator<StorageEntry> { a, b ->
                (a.size ?: 0L).compareTo(b.size ?: 0L)
            }
            if (descending) Comparator.nullsLast(bySize.reversed())
            else Comparator.nullsLast(bySize)
        }
    }

    return entries.sortedWith(directoriesFirst.then(ordered).then(nameComparator))
}
