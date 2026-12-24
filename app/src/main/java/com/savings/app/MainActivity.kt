package com.savings.app

import com.savings.app.domain.AppFont
import android.graphics.Color
import android.os.Bundle
import androidx.activity.*
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.savings.app.designsystem.*
import kotlinx.coroutines.launch
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.savings.app.domain.ColorTheme
import com.savings.app.domain.ThemeMode
import com.savings.app.navigation.AppNavigation
import com.savings.app.presentation.AppViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: AppViewModel = viewModel(factory = AppViewModel.Factory)
            val prefs by vm.preferences.collectAsStateWithLifecycle()
            val dark = when (prefs?.theme) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                else -> isSystemInDarkTheme()
            }
            LaunchedEffect(dark) {
                val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(bars, bars)
            }
            val app = applicationContext as SavingsApp
            val blocked by app.restoreBlocked.collectAsStateWithLifecycle()
            val scope = rememberCoroutineScope()
            UVaultTheme(dark, prefs?.colorTheme ?: ColorTheme.OCEAN, prefs?.font ?: AppFont.DEFAULT) {
                if (!blocked) AppNavigation(prefs, vm)
                else Surface(Modifier.fillMaxSize()) {
                    Box(Modifier.safeDrawingPadding()) {
                        Screen("Restore not finished", "UVault") {
                            Muted("UVault couldn’t recover your previous data yet. Free some storage and try again. Don’t clear the app’s data or uninstall it.")
                            PrimaryButton("Try again", { scope.launch { app.recoverRestore() } })
                        }
                    }
                }
            }
        }
    }
}
