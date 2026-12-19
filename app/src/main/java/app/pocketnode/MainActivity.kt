package app.pocketnode

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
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
import app.pocketnode.ui.ConsoleScreen
import app.pocketnode.ui.HomeScreen
import app.pocketnode.ui.LoginScreen
import app.pocketnode.ui.PocketTheme

enum class Screen { HOME, CONSOLE }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PocketTheme {
                val ctx = LocalContext.current
                var user by remember { mutableStateOf(Accounts.current(ctx)) }
                var screen by remember { mutableStateOf(Screen.HOME) }

                BackHandler(enabled = user != null && screen != Screen.HOME) { screen = Screen.HOME }

                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Crossfade(
                        targetState = if (user == null) null else screen,
                        label = "nav",
                        modifier = Modifier.safeDrawingPadding()
                    ) { s ->
                        when (s) {
                            null -> LoginScreen { user = it; screen = Screen.HOME }
                            Screen.HOME -> HomeScreen(
                                user = user.orEmpty(),
                                onOpen = { screen = it },
                                onLogout = {
                                    Accounts.logout(ctx)
                                    user = null
                                }
                            )
                            Screen.CONSOLE -> ConsoleScreen { screen = Screen.HOME }
                        }
                    }
                }
            }
        }
    }
}
