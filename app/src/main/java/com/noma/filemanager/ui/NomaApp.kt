package com.noma.filemanager.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsState
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.noma.filemanager.ui.components.ConfirmTextDialog
import com.noma.filemanager.ui.components.ConflictDialog
import com.noma.filemanager.ui.components.OpProgressDialog
import com.noma.filemanager.viewmodel.ConflictPolicy
import com.noma.filemanager.viewmodel.StorageStateViewModel
import com.noma.filemanager.viewmodel.UiEvent

/**
 * Navegação raiz do noma: home → browse → settings, com snackbar global e
 * diálogos de operação/conflito/confirmação acima de qualquer rota.
 */
@Composable
fun NomaApp(vm: StorageStateViewModel) {
    val state by vm.state.collectAsState()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    // Eventos one-shot (mensagens e navegação).
    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.text)
                UiEvent.OpenBrowse -> {
                    val route = navController.currentBackStackEntry?.destination?.route
                    if (route != "browse") {
                        navController.navigate("browse") { launchSingleTop = true }
                    }
                }
                UiEvent.GoHome -> {
                    navController.popBackStack("home", false)
                }
            }
        }
    }

    // A pilha de pastas é a fonte da verdade da rota.
    LaunchedEffect(state.dirs.size) {
        val route = navController.currentBackStackEntry?.destination?.route
        when {
            state.dirs.isNotEmpty() && route != "browse" -> {
                navController.navigate("browse") { launchSingleTop = true }
            }
            state.dirs.isEmpty() && route == "browse" -> {
                navController.popBackStack("home", false)
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.fillMaxSize(),
        ) {
            composable("home") {
                HomeScreen(
                    vm = vm,
                    onOpenSettings = { navController.navigate("settings") },
                )
            }
            composable("browse") {
                BrowseScreen(
                    vm = vm,
                    onOpenSettings = { navController.navigate("settings") },
                )
            }
            composable("settings") {
                SettingsScreen(
                    vm = vm,
                    onBack = { navController.popBackStack() },
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )

        // Diálogos globais: operação em andamento, confirmação e conflito.
        val op = state.op
        if (op != null) {
            OpProgressDialog(op = op, onCancel = vm::cancelOp)
        }

        state.confirm?.let { confirm ->
            ConfirmTextDialog(
                message = confirm.message,
                confirmLabel = confirm.confirmLabel,
                onConfirm = vm::confirmConfirmed,
                onDismiss = vm::dismissConfirm,
            )
        }

        state.conflict?.let { conflict ->
            ConflictDialog(
                conflict = conflict,
                onReplace = { vm.resolveConflict(ConflictPolicy.REPLACE) },
                onKeepBoth = { vm.resolveConflict(ConflictPolicy.KEEP_BOTH) },
                onCancel = { vm.resolveConflict(ConflictPolicy.CANCEL) },
            )
        }
    }
}
