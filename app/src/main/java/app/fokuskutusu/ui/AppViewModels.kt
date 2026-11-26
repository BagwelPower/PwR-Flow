package app.fokuskutusu.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import app.fokuskutusu.AppContainer
import app.fokuskutusu.FokusApp

@Composable
fun appContainer(): AppContainer = (LocalContext.current.applicationContext as FokusApp).container
