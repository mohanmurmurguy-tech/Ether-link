package com.example.ui.theme

import androidx.compose.runtime.Composable
import com.example.core.designsystem.EtherLinkTheme

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    EtherLinkTheme(darkTheme = darkTheme, content = content)
}
