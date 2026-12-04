package com.noma.filemanager.util

import org.junit.Assert.assertEquals
import org.junit.Test

class UniqueNameTest {

    @Test
    fun `nome livre permanece igual`() {
        assertEquals("documento.txt", uniqueName(emptySet(), "documento.txt"))
    }

    @Test
    fun `colisao com extensao ganha sufixo numerico`() {
        assertEquals(
            "documento (1).txt",
            uniqueName(setOf("documento.txt"), "documento.txt"),
        )
    }

    @Test
    fun `colisao repetida avanca o numero`() {
        assertEquals(
            "documento (2).txt",
            uniqueName(setOf("documento.txt", "documento (1).txt"), "documento.txt"),
        )
    }

    @Test
    fun `pasta sem extensao ganha sufixo`() {
        assertEquals("Fotos (1)", uniqueName(setOf("Fotos"), "Fotos"))
    }

    @Test
    fun `arquivo oculto usa o nome completo`() {
        assertEquals(
            ".gitignore (1)",
            uniqueName(setOf(".gitignore"), ".gitignore"),
        )
    }

    @Test
    fun `nome com ponto no meio usa so a ultima extensao`() {
        assertEquals(
            "backup.tar (1).gz",
            uniqueName(setOf("backup.tar.gz"), "backup.tar.gz"),
        )
    }

    @Test
    fun `escolhe o primeiro numero disponivel`() {
        assertEquals(
            "a (3).txt",
            uniqueName(setOf("a.txt", "a (1).txt", "a (2).txt"), "a.txt"),
        )
    }
}
