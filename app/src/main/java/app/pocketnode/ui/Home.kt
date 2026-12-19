package app.pocketnode.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import app.pocketnode.Screen
import app.pocketnode.core.Termux
import app.pocketnode.service.NodeService
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Главный экран: кнопка включения узла, консоль, установка и диагностика.
 * Сами серверы (Minecraft, сайт, боты) запускаются и настраиваются в Termux.
 */
@Composable
fun HomeScreen(user: String, onOpen: (Screen) -> Unit, onLogout: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var nodeOn by remember { mutableStateOf(NodeService.active) }
    var termuxOk by remember { mutableStateOf(Termux.installed(ctx)) }
    var permOk by remember { mutableStateOf(Termux.permissionGranted(ctx)) }
    var showSetup by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }

    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        permOk = Termux.permissionGranted(ctx)
    }
    LaunchedEffect(Unit) {
        permissions.launch(arrayOf(Termux.PERMISSION, Manifest.permission.POST_NOTIFICATIONS))
    }

    // Лёгкая проверка состояния, только пока экран на виду. В фоне приложение ничего не опрашивает.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                termuxOk = Termux.installed(ctx)
                permOk = Termux.permissionGranted(ctx)
                nodeOn = NodeService.active
                delay(3000)
            }
        }
    }

    fun setNode(on: Boolean) {
        nodeOn = on
        NodeService.active = on
        val i = Intent(ctx, NodeService::class.java)
        if (on) ctx.startForegroundService(i) else ctx.startService(i.setAction(NodeService.ACTION_STOP))
        if (on) {
            notice = "Включаю…"
            scope.launch {
                val r = Termux.exec(ctx, "up", timeoutMs = 90_000)
                notice = r.display()
                if (!r.ok) {
                    nodeOn = false
                    NodeService.active = false
                    ctx.startService(Intent(ctx, NodeService::class.java).setAction(NodeService.ACTION_STOP))
                }
            }
        } else {
            notice = null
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
                    if (on) "Узел включён" else "Узел выключен",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                "Держит Termux активным, чтобы Android не усыпил серверы",
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        AnimatedVisibility(!termuxOk) {
            InfoCard(
                "Termux не найден",
                "Установи Termux с GitHub или F-Droid (версия из Google Play устарела), затем нажми «Установка»."
            )
        }
        AnimatedVisibility(termuxOk && !permOk) {
            Column {
                InfoCard(
                    "Нет разрешения на команды Termux",
                    "Открой настройки приложения → Разрешения → «Запуск команд Termux» (на Xiaomi/Poco иногда в «Другие разрешения»)."
                )
                OutlinedButton(
                    onClick = {
                        ctx.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                ) { Text("Открыть настройки приложения") }
            }
        }

        notice?.let { text ->
            val url = findLoginUrl(text)
            NoticeCard(
                text = text,
                onDismiss = { notice = null },
                actionLabel = if (url != null) "Открыть ссылку входа" else null,
                onAction = if (url != null) ({
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }) else null
            )
        }

        SectionLabel("Termux")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NavCard("Консоль", "логи, команды, терминал", Modifier.weight(1f)) { onOpen(Screen.CONSOLE) }
            NavCard("Открыть Termux", "полный терминал", Modifier.weight(1f)) { Termux.launch(ctx) }
        }

        SectionLabel("Друг")
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(18.dp)) {
                Text("Адрес для подключения", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("100.x.x.x:25565", fontSize = 20.sp, fontFamily = FontFamily.Monospace)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Вместо 100.x.x.x подставь адрес телефона из приложения Tailscale. Другу нужен Tailscale и доступ к твоему телефону: нажми Share на этом устройстве.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { showSetup = true }, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f)) {
                Text("Установка")
            }
            OutlinedButton(
                onClick = {
                    notice = "Проверяю…"
                    scope.launch { notice = Termux.exec(ctx, "doctor", timeoutMs = 30_000).display() }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f)
            ) { Text("Диагностика") }
            OutlinedButton(
                onClick = {
                    ctx.startActivity(
                        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f)
            ) { Text("Не засыпать") }
        }
        Text(
            "«Не засыпать»: найди Termux в списке и выбери «Не оптимизировать». Серверы держит Termux, а не это приложение.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 32.dp)
        )
    }

    if (showSetup) {
        val clipboard = LocalClipboardManager.current
        AlertDialog(
            onDismissRequest = { showSetup = false },
            title = { Text("Первая установка") },
            text = {
                Column {
                    Text("1. Открой Termux и вставь эту команду (ставит Java, Node, Python и скрипт pn).", fontSize = 13.sp)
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
                    Text("2. Потом запускай серверы в Termux командами pn (список: bash ~/pocketnode/pn).", fontSize = 13.sp)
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

@Composable
private fun InfoCard(title: String, body: String) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth().padding(top = 20.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(body, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
