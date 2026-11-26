package app.fokuskutusu

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import app.fokuskutusu.ui.navigation.FokusRoot
import app.fokuskutusu.ui.theme.FokusTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FokusTheme {
                FokusRoot()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Finish an overdue session or re-attach the service to a running one.
        val controller = (application as FokusApp).container.timerController
        lifecycleScope.launch { controller.restore() }
    }
}
