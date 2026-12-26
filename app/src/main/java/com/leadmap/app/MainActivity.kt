package com.leadmap.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.leadmap.app.navigation.LeadMapAppShell
import com.leadmap.app.presentation.MainViewModel
import com.leadmap.app.ui.theme.LeadMapTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val mainViewModel: MainViewModel = hiltViewModel()
            val config by mainViewModel.config.collectAsState()
            val savedLeadsCount by mainViewModel.savedLeadsCount.collectAsState()
            val windowSizeClass = calculateWindowSizeClass(this)
            val isExpanded = windowSizeClass.widthSizeClass >= WindowWidthSizeClass.Medium

            LeadMapTheme(
                darkThemeOverride = config.darkThemeOverride,
                dynamicColor = config.dynamicColorEnabled
            ) {
                LeadMapAppShell(
                    isExpanded = isExpanded,
                    savedLeadsCount = savedLeadsCount
                )
            }
        }
    }
}
