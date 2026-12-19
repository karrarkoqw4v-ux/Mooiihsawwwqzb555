package com.apkanalyzer.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Black-dashboard palette with a red accent. */
object C {
    val bg = Color(0xFF07080C)
    val card = Color(0xFF121420)
    val card2 = Color(0xFF171A24)
    val line = Color(0x33FFFFFF)
    val text = Color(0xFFF2F3F7)
    val dim = Color(0xFF9AA2B5)
    val red = Color(0xFFFF2A46)
    val green = Color(0xFF2DD4A7)
    val amber = Color(0xFFFFC23D)
}

private val scheme = darkColorScheme(
    primary = C.red,
    background = C.bg,
    surface = C.card,
    onBackground = C.text,
    onSurface = C.text,
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, content = content)
}

@Composable
fun Card(modifier: Modifier = Modifier, color: androidx.compose.ui.graphics.Color = C.card, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        modifier
            .background(color, RoundedCornerShape(18.dp))
            .border(1.dp, C.line, RoundedCornerShape(18.dp))
            .padding(14.dp),
        content = content,
    )
}

@Composable
fun H(text: String, modifier: Modifier = Modifier) =
    Text(text, color = C.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = modifier)

@Composable
fun Dim(text: String, modifier: Modifier = Modifier) =
    Text(text, color = C.dim, fontSize = 12.sp, modifier = modifier)
