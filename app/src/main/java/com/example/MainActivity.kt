package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.ui.GameViewModel
import com.example.ui.TigreDaSorteScreen
import com.example.ui.components.TigreSplashScreen
import com.example.ui.theme.TigreDaSorteTheme

class MainActivity : ComponentActivity() {
    private val gameViewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            TigreDaSorteTheme {
                var showSplash by rememberSaveable { mutableStateOf(true) }
                var splashDismissRequested by rememberSaveable { mutableStateOf(false) }

                Box(modifier = Modifier.fillMaxSize()) {
                    TigreDaSorteScreen(
                        viewModel = gameViewModel,
                        showBannerAd = !showSplash,
                        onExitApp = { finish() },
                        onAdRequired = {
                            val app = application as? TigreDaSorteApp
                            if (app != null) {
                                app.showAppOpenAd(this@MainActivity) {
                                    gameViewModel.adShown()
                                }
                            }
                        },
                        onWatchRewardedAd = {
                            gameViewModel.watchRewardedAdForCredits(this@MainActivity)
                        }
                    )

                    AnimatedVisibility(
                        visible = showSplash,
                        exit = fadeOut(animationSpec = tween(durationMillis = 380)) +
                            scaleOut(targetScale = 1.05f, animationSpec = tween(durationMillis = 380)),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        TigreSplashScreen(
                            onFinished = {
                                if (!splashDismissRequested) {
                                    splashDismissRequested = true
                                    val app = application as? TigreDaSorteApp
                                    if (app != null) {
                                        app.onInitialSplashFinished(this@MainActivity) {
                                            showSplash = false
                                        }
                                    } else {
                                        showSplash = false
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        gameViewModel.onAppForegrounded()
    }

    override fun onPause() {
        gameViewModel.onAppBackgrounded()
        super.onPause()
    }
}
