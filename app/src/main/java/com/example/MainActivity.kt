package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.designsystem.EtherLinkTheme
import com.example.presentation.EtherLinkViewModel
import com.example.presentation.navigation.EtherLinkAppRoot

class MainActivity : ComponentActivity() {

    private val viewModel: EtherLinkViewModel by lazy {
        val app = application as EtherLinkApp
        ViewModelProvider(
            this,
            EtherLinkViewModel.Factory(app.container)
        )[EtherLinkViewModel::class.java]
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            EtherLinkTheme(darkTheme = prefs.useDarkTheme) {
                EtherLinkAppRoot(viewModel = viewModel)
            }
        }
    }
}
