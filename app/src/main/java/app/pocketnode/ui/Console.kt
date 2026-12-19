package app.pocketnode.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import app.pocketnode.core.Termux
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val TABS = listOf("mc" to "Minecraft", "web" to "Сайт", "bot" to "Бот", "sh" to "Терминал")

/**
 * Консоль. Вкладки mc/web/bot показывают живой лог (обновляется, пока экран открыт).
 * В Minecraft можно отправлять серверные команды (op, whitelist add ...).
 * Вкладка «Терминал» выполняет любые команды оболочки Termux.
 */
@Composable
fun ConsoleScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    var tab by remember { mutableStateOf("mc") }
    var logText by remember { mutableStateOf("") }
    var shellText by remember { mutableStateOf("Терминал Termux. Введи команду, например: ls ~/pocketnode\n") }
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()

    LaunchedEffect(tab, lifecycle) {
        if (tab == "sh") return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val r = Termux.exec(ctx, "log", tab, "150", timeoutMs = 10_000)
                logText = r.display()
                delay(3000)
            }
        }
    }

    val shown = if (tab == "sh") shellText else logText
    LaunchedEffect(shown) {
        delay(60)
        scroll.scrollTo(scroll.maxValue)
    }

    fun submit() {
        val line = input.trim()
        if (line.isEmpty() || busy) return
        input = ""
        busy = true
        scope.launch {
            if (tab == "mc") {
                val r = Termux.exec(ctx, "mc-cmd", line, timeoutMs = 15_000)
                if (!r.ok) logText = logText + "\n" + r.display()
            } else {
                val r = Termux.shell(ctx, line, timeoutMs = 120_000)
                shellText = (shellText + "\n$ " + line + "\n" + r.display() + "\n").takeLast(20_000)
            }
            busy = false
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        ScreenHeader("Консоль", onBack)

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TABS.forEach { (id, title) ->
                FilterChip(selected = tab == id, onClick = { tab = id }, label = { Text(title, fontSize = 12.sp) })
            }
        }
        Spacer(Modifier.height(10.dp))

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF050506))
                .verticalScroll(scroll)
                .padding(12.dp)
        ) {
            Text(
                shown,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = Color(0xFFD4D4D8)
            )
        }

        Spacer(Modifier.height(10.dp))
        if (tab == "web" || tab == "bot") {
            Text(
                "Здесь только лог. Команды: вкладка «Терминал».",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 10.dp)
            )
        } else {
            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    singleLine = true,
                    placeholder = { Text(if (tab == "mc") "op ник  /  whitelist add ник" else "команда Termux") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { submit() }),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Button(onClick = { submit() }, enabled = !busy, shape = RoundedCornerShape(14.dp)) { Text("OK") }
            }
        }
        if (tab == "sh") {
            TextButton(onClick = { Termux.launch(ctx) }, modifier = Modifier.padding(bottom = 8.dp)) {
                Text("Открыть полноценный Termux")
            }
        }
    }
}
