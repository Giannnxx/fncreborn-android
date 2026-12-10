package io.github.fncreborn.android

import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import io.github.fncreborn.android.ui.controls.ControlsScreen
import io.github.fncreborn.android.ui.controls.ControlsViewModel
import io.github.fncreborn.android.ui.env.EnvVarsScreen
import io.github.fncreborn.android.ui.env.EnvVarsViewModel
import io.github.fncreborn.android.ui.launcher.LauncherScreen
import io.github.fncreborn.android.ui.launcher.LauncherViewModel
import io.github.fncreborn.android.ui.navigation.ControlsRoute
import io.github.fncreborn.android.ui.navigation.EnvVarsRoute
import io.github.fncreborn.android.ui.navigation.LauncherRoute
import io.github.fncreborn.android.ui.navigation.TouchEditorRoute
import io.github.fncreborn.android.ui.theme.FncRebornTheme
import io.github.fncreborn.android.ui.touch.TouchEditorScreen
import io.github.fncreborn.android.ui.touch.TouchEditorViewModel

class MainActivity : ComponentActivity() {
    private val launcherViewModel: LauncherViewModel by viewModels()
    private val controlsViewModel: ControlsViewModel by viewModels()
    private val envVarsViewModel: EnvVarsViewModel by viewModels()
    private val touchEditorViewModel: TouchEditorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        val originalCallback = window.callback
        if (originalCallback != null) {
            window.callback = object : Window.Callback by originalCallback {
                override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                    if (controlsViewModel.handleKeyEvent(event)) {
                        return true
                    }
                    return originalCallback.dispatchKeyEvent(event)
                }

                override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
                    if (controlsViewModel.handleGenericMotionEvent(event)) {
                        return true
                    }
                    return originalCallback.dispatchGenericMotionEvent(event)
                }
            }
        }

        setContent {
            FncRebornTheme {
                val navController = rememberNavController()
                NavHost(
                    navController = navController,
                    startDestination = LauncherRoute
                ) {
                    composable<LauncherRoute> {
                        LauncherScreen(
                            viewModel = launcherViewModel,
                            onOpenControls = {
                                navController.navigate(ControlsRoute)
                            },
                            onOpenTouchEditor = {
                                navController.navigate(TouchEditorRoute)
                            },
                            onOpenEnvVars = {
                                navController.navigate(EnvVarsRoute)
                            }
                        )
                    }
                    composable<ControlsRoute> {
                        ControlsScreen(
                            viewModel = controlsViewModel,
                            onDone = {
                                navController.popBackStack()
                            }
                        )
                    }
                    composable<EnvVarsRoute> {
                        EnvVarsScreen(
                            viewModel = envVarsViewModel,
                            onDone = {
                                navController.popBackStack()
                            }
                        )
                    }
                    composable<TouchEditorRoute> {
                        TouchEditorScreen(
                            viewModel = touchEditorViewModel,
                            onDone = {
                                navController.popBackStack()
                            }
                        )
                    }
                }
            }
        }
    }
}
