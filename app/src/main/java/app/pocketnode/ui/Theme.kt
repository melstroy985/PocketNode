package app.pocketnode.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Scheme = darkColorScheme(
    background = Color(0xFF0B0B0D),
    surface = Color(0xFF141417),
    surfaceVariant = Color(0xFF1E1E23),
    primary = Color(0xFF4ADE80),
    onPrimary = Color(0xFF04210F),
    onBackground = Color(0xFFECECF1),
    onSurface = Color(0xFFECECF1),
    onSurfaceVariant = Color(0xFF8E8E99),
    error = Color(0xFFF87171),
)

@Composable
fun PocketTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}
