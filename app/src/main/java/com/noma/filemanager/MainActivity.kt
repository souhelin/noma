package com.noma.filemanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsState
import com.noma.filemanager.ui.NomaApp
import com.noma.filemanager.ui.theme.NomaTheme
import com.noma.filemanager.viewmodel.StorageStateViewModel

/** Activity única do noma: tela cheia, edge-to-edge, Compose puro. */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val viewModel: StorageStateViewModel by viewModels()
        setContent {
            val state by viewModel.state.collectAsState()
            NomaTheme(settings = state.settings) {
                NomaApp(vm = viewModel)
            }
        }
    }
}
