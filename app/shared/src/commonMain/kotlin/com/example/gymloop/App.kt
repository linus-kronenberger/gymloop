package com.example.gymloop

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.gymloop.ui.GymLoopScreen
import com.example.gymloop.ui.theme.DesignStyle
import com.example.gymloop.ui.theme.GymLoopTheme
import com.example.gymloop.ui.theme.defaultDesignStyle

@Composable
@Preview
fun App(designStyle: DesignStyle = defaultDesignStyle()) {
    GymLoopTheme(designStyle = designStyle) {
        GymLoopScreen()
    }
}
