package com.noma.filemanager.util

import com.noma.filemanager.model.FileType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FileTypesTest {

    @Test
    fun `extensao decide o tipo`() {
        assertEquals(FileType.IMAGE, resolveFileType("foto.jpg", null, false))
        assertEquals(FileType.IMAGE, resolveFileType("foto.PNG", null, false))
        assertEquals(FileType.VIDEO, resolveFileType("clip.mkv", null, false))
        assertEquals(FileType.AUDIO, resolveFileType("musica.mp3", null, false))
        assertEquals(FileType.TEXT, resolveFileType("nota.txt", null, false))
        assertEquals(FileType.PDF, resolveFileType("livro.pdf", null, false))
        assertEquals(FileType.ARCHIVE, resolveFileType("backup.zip", null, false))
        assertEquals(FileType.CODE, resolveFileType("Main.kt", null, false))
    }

    @Test
    fun `diretoria sempre e DIRECTORY`() {
        assertEquals(FileType.DIRECTORY, resolveFileType("Fotos", "image/png", true))
        assertEquals(FileType.DIRECTORY, resolveFileType("Fotos", null, true))
    }

    @Test
    fun `mime cobre quando nao ha extensao`() {
        assertEquals(FileType.IMAGE, resolveFileType("semextensao", "image/webp", false))
        assertEquals(FileType.PDF, resolveFileType("semextensao", "application/pdf", false))
        assertEquals(FileType.ARCHIVE, resolveFileType("x", "application/zip", false))
        assertEquals(FileType.OTHER, resolveFileType("x.bin", null, false))
        assertEquals(FileType.OTHER, resolveFileType("semextensao", null, false))
    }

    @Test
    fun `extracao de extensao`() {
        assertEquals("txt", fileExtension("nota.txt"))
        assertEquals("gz", fileExtension("backup.tar.gz"))
        assertNull(fileExtension("semextensao"))
        assertNull(fileExtension(".gitignore"))
        assertNull(fileExtension("final."))
        assertNull(fileExtension("a"))
    }

    @Test
    fun `exibicao de nomes com e sem extensao`() {
        assertEquals("nota.txt", displayName("nota.txt", showExtensions = true, isDirectory = false))
        assertEquals("nota", displayName("nota.txt", showExtensions = false, isDirectory = false))
        assertEquals(
            "Fotos",
            displayName("Fotos", showExtensions = false, isDirectory = true),
        )
        assertEquals(
            ".gitignore",
            displayName(".gitignore", showExtensions = false, isDirectory = false),
        )
        assertEquals("semext", displayName("semext", showExtensions = false, isDirectory = false))
    }

    @Test
    fun `rotulos em portugues`() {
        assertEquals("Imagem", fileTypeLabel(FileType.IMAGE))
        assertEquals("Pasta", fileTypeLabel(FileType.DIRECTORY))
        assertEquals("Arquivo compactado", fileTypeLabel(FileType.ARCHIVE))
        assertEquals("Documento de texto", fileTypeLabel(FileType.TEXT))
    }
}
