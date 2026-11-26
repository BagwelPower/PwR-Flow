package app.pwrflow.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import app.pwrflow.AppContainer
import app.pwrflow.PwrFlowApp

@Composable
fun appContainer(): AppContainer = (LocalContext.current.applicationContext as PwrFlowApp).container
