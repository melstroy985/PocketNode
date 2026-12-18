package app.pocketnode.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import app.pocketnode.Config
import app.pocketnode.core.Net
import app.pocketnode.core.Termux
import app.pocketnode.data.NODE_ITEMS
import app.pocketnode.data.NodeItem
import app.pocketnode.service.NodeService
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(user: String, onLogout: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("node", Context.MODE_PRIVATE) }

    var nodeOn by remember { mutableStateOf(NodeService.active) }
    var termuxOk by remember { mutableStateOf(Termux.installed(ctx)) }
    val running = remember {
        mutableStateMapOf<String, Boolean>().apply { put("bot", prefs.getBoolean("run_bot", false)) }
    }
    // id -> (ожидаемое состояние, когда нажали). Нужно, чтобы показывать «запускается…».
    val target = remember { mutableStateMapOf<String, Pair<Boolean, Long>>() }
    var deployFor by remember { mutableStateOf<NodeItem?>(null) }
    var showSetup by remember { mutableStateOf(false) }

    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {}
    LaunchedEffect(Unit) {
        permissions.launch(arrayOf(Termux.PERMISSION, Manifest.permission.POST_NOTIFICATIONS))
    }

    // Опрос портов идёт ТОЛЬКО пока экран на виду (STARTED). В фоне приложение ничего не опрашивает.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            termuxOk = Termux.installed(ctx)
            while (true) {
                nodeOn = NodeService.active
                val now = System.currentTimeMillis()
                for (item in NODE_ITEMS.filter { it.port > 0 }) {
                    val open = Net.isOpen(item.port)
                    running[item.id] = open
                    val t = target[item.id]
                    if (t != null && (t.first == open || now - t.second > 90_000)) target.remove(item.id)
                }
                delay(4000)
            }
        }
    }

    fun setNode(on: Boolean) {
        nodeOn = on
        val i = Intent(ctx, NodeService::class.java)
        if (on) ctx.startForegroundService(i) else ctx.startService(i.setAction(NodeService.ACTION_STOP))
    }

    fun toggle(item: NodeItem, on: Boolean) {
        Termux.run(ctx, if (on) "start" else "stop", item.id)
        if (item.port > 0) {
            target[item.id] = on to System.currentTimeMillis()
        } else {
            running[item.id] = on
            prefs.edit().putBoolean("run_${item.id}", on).apply()
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("PocketNode", fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = onLogout) { Text("$user · выйти") }
        }

        Spacer(Modifier.height(16.dp))
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            PowerButton(on = nodeOn) { setNode(!nodeOn) }
            Crossfade(nodeOn, label = "status") { on ->
                Text(
                    if (on) "Узел в сети" else "Узел выключен",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        AnimatedVisibility(!termuxOk) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("Termux не найден", fontWeight = FontWeight.SemiBold)
                    Text(
                        "Установи Termux из F-Droid или с GitHub (версия из Google Play устарела), затем нажми «Установка».",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        SectionLabel("Сервисы")
        NODE_ITEMS.forEachIndexed { index, item ->
            ServiceCard(
                index = index,
                item = item,
                running = running[item.id] == true,
                pendingTarget = target[item.id]?.first,
                onToggle = { toggle(item, it) },
                onDeploy = if (item.canDeploy) ({ deployFor = item }) else null
            )
        }

        SectionLabel("Друг")
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(18.dp)) {
                Text("Адрес для подключения", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${Config.HOSTNAME}:25565", fontSize = 20.sp, fontFamily = FontFamily.Monospace)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Другу нужен Tailscale и доступ к этому устройству: в admin console Tailscale нажми Share на устройстве ${Config.HOSTNAME}.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = { showSetup = true },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f)
            ) { Text("Установка") }
            OutlinedButton(
                onClick = {
                    ctx.startActivity(
                        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f)
            ) { Text("Не засыпать") }
        }
        Text(
            "«Не засыпать»: найди в списке Termux и выбери «Не оптимизировать». Именно Termux держит серверы, не это приложение.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 32.dp)
        )
    }

    deployFor?.let { item ->
        var url by remember(item) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { deployFor = null },
            title = { Text("Загрузить код: ${item.title}") },
            text = {
                Column {
                    Text(
                        "Ссылка на git-репозиторий. Выполнится git clone (или pull) и перезапуск сервиса.",
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        singleLine = true,
                        placeholder = { Text("https://github.com/user/repo") }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (url.trim().startsWith("https://")) {
                        Termux.run(ctx, "deploy", item.id, url.trim())
                        deployFor = null
                    }
                }) { Text("Загрузить") }
            },
            dismissButton = { TextButton(onClick = { deployFor = null }) { Text("Отмена") } }
        )
    }

    if (showSetup) {
        val clipboard = LocalClipboardManager.current
        AlertDialog(
            onDismissRequest = { showSetup = false },
            title = { Text("Первая установка") },
            text = {
                Column {
                    Text("1. Открой Termux и вставь эту команду (она ставит Java, Node, Python, Tailscale и Paper).", fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Text(
                            Config.SETUP_COMMAND,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("2. Потом вернись сюда и включи узел.", fontSize = 13.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(Config.SETUP_COMMAND))
                    Termux.launch(ctx)
                    showSetup = false
                }) { Text("Скопировать и открыть Termux") }
            },
            dismissButton = { TextButton(onClick = { showSetup = false }) { Text("Закрыть") } }
        )
    }
}
