package app.fokuskutusu

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.fokuskutusu.ui.navigation.FokusRoot
import app.fokuskutusu.ui.theme.FokusTheme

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
}
