package app.pocketnode.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.pocketnode.data.NodeItem
import kotlinx.coroutines.delay

/** Большая кнопка питания, как в Tailscale. Анимация-«пульс» работает только пока узел включён. */
@Composable
fun PowerButton(on: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val bg by animateColorAsState(if (on) scheme.primary else scheme.surfaceVariant, tween(450), label = "bg")
    val fg by animateColorAsState(if (on) scheme.onPrimary else scheme.onSurfaceVariant, tween(450), label = "fg")
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.94f else 1f,
        spring(dampingRatio = 0.5f, stiffness = 400f),
        label = "press"
    )

    Box(Modifier.size(220.dp), contentAlignment = Alignment.Center) {
        if (on) PulseRing(scheme.primary)
        Box(
            Modifier
                .size(150.dp)
                .scale(scale)
                .clip(CircleShape)
                .background(bg)
                .clickable(interactionSource = source, indication = null, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.size(56.dp)) {
                val w = size.width * 0.11f
                drawArc(
                    color = fg,
                    startAngle = -50f,
                    sweepAngle = 280f,
                    useCenter = false,
                    topLeft = Offset(w / 2, w / 2),
                    size = Size(size.width - w, size.height - w),
                    style = Stroke(width = w, cap = StrokeCap.Round)
                )
                drawLine(
                    color = fg,
                    start = Offset(size.width / 2, w / 2),
                    end = Offset(size.width / 2, size.height * 0.5f),
                    strokeWidth = w,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun PulseRing(color: Color) {
    val t = rememberInfiniteTransition(label = "pulse")
    val p by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "p"
    )
    Canvas(Modifier.fillMaxSize()) {
        val r = size.minDimension / 2
        drawCircle(color.copy(alpha = 0.28f * (1f - p)), radius = r * (0.68f + 0.32f * p))
    }
}

@Composable
fun StatusDot(running: Boolean, pending: Boolean) {
    val color by animateColorAsState(
        when {
            pending -> Color(0xFFFBBF24)
            running -> MaterialTheme.colorScheme.primary
            else -> Color(0xFF3A3A42)
        },
        tween(300), label = "dot"
    )
    Box(Modifier.size(10.dp).clip(CircleShape).background(color))
}

/** Карточка сервиса. Плавно выезжает при появлении, с задержкой по индексу. */
@Composable
fun ServiceCard(
    index: Int,
    item: NodeItem,
    running: Boolean,
    pendingTarget: Boolean?,
    onToggle: (Boolean) -> Unit,
    onDeploy: (() -> Unit)?,
) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(80L * index)
        shown = true
    }
    val subtitle = when {
        pendingTarget == true -> "запускается…"
        pendingTarget == false -> "останавливается…"
        item.port == 0 -> item.hint
        running -> "работает · порт ${item.port}"
        else -> item.hint
    }

    AnimatedVisibility(
        visible = shown,
        enter = fadeIn(tween(400)) + slideInVertically(tween(400)) { it / 3 }
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)
        ) {
            Row(
                Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusDot(running, pendingTarget != null)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(item.title, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    Text(subtitle, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (onDeploy != null) TextButton(onClick = onDeploy) { Text("Код") }
                Switch(checked = pendingTarget ?: running, onCheckedChange = onToggle)
            }
        }
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        fontSize = 12.sp,
        letterSpacing = 1.2.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 24.dp, bottom = 8.dp, start = 4.dp)
    )
}
