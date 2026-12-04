package com.noma.filemanager.util

import android.net.Uri
import com.noma.filemanager.model.EntryKind
import com.noma.filemanager.model.FileType
import com.noma.filemanager.model.SortField
import com.noma.filemanager.model.SortOrder
import com.noma.filemanager.model.SortSpec
import com.noma.filemanager.model.StorageEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito

class SortingTest {

    private fun uri(): Uri = Mockito.mock(Uri::class.java)

    private fun entry(
        name: String,
        kind: EntryKind = EntryKind.FILE,
        size: Long? = null,
        date: Long? = null,
        fileType: FileType = FileType.OTHER,
    ): StorageEntry = StorageEntry(
        uri = uri(),
        name = name,
        kind = kind,
        size = size,
        lastModified = date,
        mimeType = null,
        fileType = fileType,
    )

    private fun names(entries: List<StorageEntry>): List<String> = entries.map { it.name }

    @Test
    fun `pastas sempre antes de arquivos nos dois sentidos`() {
        val entries = listOf(
            entry("zeta.txt"),
            entry("alfabeto", kind = EntryKind.DIRECTORY),
            entry("arquivo.txt"),
            entry("materiais", kind = EntryKind.DIRECTORY),
        )
        val asc = names(sortEntries(entries, SortSpec(SortField.NAME, SortOrder.ASC)))
        assertEquals(listOf("alfabeto", "materiais", "arquivo.txt", "zeta.txt"), asc)

        val desc = names(sortEntries(entries, SortSpec(SortField.NAME, SortOrder.DESC)))
        assertEquals(listOf("materiais", "alfabeto", "zeta.txt", "arquivo.txt"), desc)
    }

    @Test
    fun `nome ignora maiusculas e usa ordem pt-BR`() {
        val entries = listOf(entry("banana"), entry("Abacaxi"), entry("cajá"))
        val asc = names(sortEntries(entries, SortSpec(SortField.NAME, SortOrder.ASC)))
        assertEquals(listOf("Abacaxi", "banana", "cajá"), asc)

        val desc = names(sortEntries(entries, SortSpec(SortField.NAME, SortOrder.DESC)))
        assertEquals(listOf("cajá", "banana", "Abacaxi"), desc)
    }

    @Test
    fun `datas desconhecidas ficam por ultimo nas duas direcoes`() {
        val entries = listOf(
            entry("antigo.txt", date = 1000L),
            entry("semdata.txt", date = null),
            entry("recente.txt", date = 3000L),
        )
        val asc = names(sortEntries(entries, SortSpec(SortField.DATE, SortOrder.ASC)))
        assertEquals(listOf("antigo.txt", "recente.txt", "semdata.txt"), asc)

        val desc = names(sortEntries(entries, SortSpec(SortField.DATE, SortOrder.DESC)))
        assertEquals(listOf("recente.txt", "antigo.txt", "semdata.txt"), desc)
    }

    @Test
    fun `tamanhos desconhecidos ficam por ultimo nas duas direcoes`() {
        val entries = listOf(
            entry("grande.bin", size = 9000L),
            entry("tamanho.txt", size = 10L),
            entry("pequeno.bin", size = null),
        )
        val asc = names(sortEntries(entries, SortSpec(SortField.SIZE, SortOrder.ASC)))
        assertEquals(listOf("tamanho.txt", "grande.bin", "pequeno.bin"), asc)

        val desc = names(sortEntries(entries, SortSpec(SortField.SIZE, SortOrder.DESC)))
        assertEquals(listOf("grande.bin", "tamanho.txt", "pequeno.bin"), desc)
    }

    @Test
    fun `ordenacao por tipo segue a precedencia definida`() {
        val entries = listOf(
            entry("foto.jpg", fileType = FileType.IMAGE),
            entry("texto.txt", fileType = FileType.TEXT),
            entry("zip.zip", fileType = FileType.ARCHIVE),
            entry("pasta", kind = EntryKind.DIRECTORY, fileType = FileType.DIRECTORY),
            entry("algo.x", fileType = FileType.OTHER),
        )
        val asc = names(sortEntries(entries, SortSpec(SortField.TYPE, SortOrder.ASC)))
        assertEquals(
            listOf("pasta", "texto.txt", "foto.jpg", "zip.zip", "algo.x"),
            asc,
        )
    }

    @Test
    fun `desempate por nome mesmo com valores iguais`() {
        val entries = listOf(
            entry("b.txt", size = 10L),
            entry("a.txt", size = 10L),
            entry("c.txt", size = 10L),
        )
        val asc = names(sortEntries(entries, SortSpec(SortField.SIZE, SortOrder.ASC)))
        assertEquals(listOf("a.txt", "b.txt", "c.txt"), asc)
    }

    @Test
    fun `lista vazia continua vazia`() {
        assertTrue(sortEntries(emptyList(), SortSpec()).isEmpty())
    }
}
