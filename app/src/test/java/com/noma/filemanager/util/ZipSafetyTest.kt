package com.noma.filemanager.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ZipSafetyTest {

    @Test
    fun `caminhos simples sao seguros`() {
        requireSafeEntryName("arquivo.txt")
        requireSafeEntryName("pasta/arquivo.txt")
        requireSafeEntryName("a/b/c/foto.jpg")
    }

    @Test
    fun `zip-slip com parenteses e rejeitado`() {
        assertThrows(ZipSecurityException::class.java) {
            requireSafeEntryName("../malicioso.txt")
        }
        assertThrows(ZipSecurityException::class.java) {
            requireSafeEntryName("pasta/../../fora.txt")
        }
        assertThrows(ZipSecurityException::class.java) {
            requireSafeEntryName("a/b/../../../etc/passwd")
        }
    }

    @Test
    fun `caminho absoluto e rejeitado`() {
        assertThrows(ZipSecurityException::class.java) {
            requireSafeEntryName("/etc/passwd")
        }
    }

    @Test
    fun `caminho de drive do windows e rejeitado`() {
        assertThrows(ZipSecurityException::class.java) {
            requireSafeEntryName("C:\\Windows\\system32")
        }
    }

    @Test
    fun `nome vazio e rejeitado`() {
        assertThrows(ZipSecurityException::class.java) { requireSafeEntryName("") }
        assertThrows(ZipSecurityException::class.java) { requireSafeEntryName("   ") }
    }

    @Test
    fun `contra-barras sao normalizadas antes da validacao`() {
        // "a\..\..\b" vira "a/../../b" e deve falhar.
        assertThrows(ZipSecurityException::class.java) {
            requireSafeEntryName("a\\..\\..\\b")
        }
    }

    @Test
    fun `childDocumentId usa dois-pontos na raiz`() {
        assertEquals("primary:DCIM", childDocumentId("primary:", "DCIM"))
        assertEquals("primary:Download/a.txt", childDocumentId("primary:Download", "a.txt"))
        assertEquals("03C1-ABCD:fotos", childDocumentId("03C1-ABCD:", "fotos"))
    }

    @Test
    fun `isUnsafe cobre os casos perigosos`() {
        assertTrue(isUnsafeEntryName("../x"))
        assertTrue(isUnsafeEntryName("/x"))
        assertFalse(isUnsafeEntryName("x/y.txt"))
    }
}
