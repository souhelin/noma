package com.noma.filemanager.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.flow.StateFlow

/**
 * Observa um [StateFlow] mantendo o valor em estado do Compose.
 *
 * Substituto local de `androidx.lifecycle.compose.collectAsState`: o módulo
 * lifecycle-runtime-compose não expôs a classe no toolchain do AGP 9 neste
 * projeto, então o noma mantém esta versão própria (mesma semântica).
 */
@Composable
fun <T> StateFlow<T>.collectAsState(): State<T> {
    val state = remember(this) { mutableStateOf(value) }
    LaunchedEffect(this) {
        collect { state.value = it }
    }
    return state
}
