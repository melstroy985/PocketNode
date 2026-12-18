package app.pocketnode

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import app.pocketnode.data.Accounts
import app.pocketnode.ui.HomeScreen
import app.pocketnode.ui.LoginScreen
import app.pocketnode.ui.PocketTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PocketTheme {
                val ctx = LocalContext.current
                var user by remember { mutableStateOf(Accounts.current(ctx)) }
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Crossfade(targetState = user, label = "auth", modifier = Modifier.safeDrawingPadding()) { u ->
                        if (u == null) {
                            LoginScreen { user = it }
                        } else {
                            HomeScreen(u) {
                                Accounts.logout(ctx)
                                user = null
                            }
                        }
                    }
                }
            }
        }
    }
}
