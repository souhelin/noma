package com.noma.filemanager.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatsTest {

    @Test
    fun `bytes inteiros`() {
        assertEquals("0 B", formatSize(0))
        assertEquals("900 B", formatSize(900))
        assertEquals("1023 B", formatSize(1023))
    }

    @Test
    fun `multiplos de 1024 com vírgula decimal`() {
        assertEquals("1 KB", formatSize(1024))
        assertEquals("1,5 KB", formatSize(1536))
        assertEquals("5 MB", formatSize(5L * 1024 * 1024))
        assertEquals("2 GB", formatSize(2L * 1024 * 1024 * 1024))
    }

    @Test
    fun `tamanho desconhecido`() {
        assertEquals("—", formatSize(null))
        assertEquals("—", formatSize(-1))
    }

    @Test
    fun `datas desconhecidas`() {
        assertEquals("—", formatDate(null))
        assertEquals("—", formatDate(0))
    }

    @Test
    fun `contagem de itens em português`() {
        assertEquals("1 item", formatItemCount(1))
        assertEquals("0 itens", formatItemCount(0))
        assertEquals("12 itens", formatItemCount(12))
    }

    @Test
    fun `fração de uso válida e segura`() {
        assertEquals(0.5f, usedFraction(2048L, 1024L)!!, 0.0001f)
        assertEquals(0f, usedFraction(2048L, 2048L)!!, 0.0001f)
        assertEquals(1f, usedFraction(2048L, 0L)!!, 0.0001f)
        assertNull(usedFraction(null, 100L))
        assertNull(usedFraction(0L, 100L))
        assertNull(usedFraction(100L, null))
    }

    @Test
    fun `formatSize cobre unidades maiores`() {
        assertTrue(formatSize(1024L * 1024 * 1024 * 1024)!!.endsWith("TB"))
        assertTrue(formatSize(5L)!!.endsWith("B"))
    }
}
