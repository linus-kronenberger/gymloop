package com.example.gymloop

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import com.example.gymloop.protein.data.LocalProteinRepository
import com.example.gymloop.protein.presentation.ProteinTrackerStateHolder
import com.example.gymloop.protein.ui.ProteinTrackerScreen

@Composable
@Preview
fun App() {
    MaterialTheme {
        val stateHolder = remember {
            ProteinTrackerStateHolder(repository = LocalProteinRepository())
        }
        ProteinTrackerScreen(stateHolder = stateHolder)
    }
}