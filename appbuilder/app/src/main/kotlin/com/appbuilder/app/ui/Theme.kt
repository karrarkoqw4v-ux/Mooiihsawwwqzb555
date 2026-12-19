package com.appbuilder.app.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable

object C {
    val bg = Color(0xFF0D0221)
    val card = Color(0xFF1C1140)
    val line = Color(0x24FFFFFF)
    val text = Color(0xFFFFFFFF)
    val dim = Color(0xFF9A8EC2)
    val accentStart = Color(0xFF7B2FF7)
    val accentEnd = Color(0xFFF107A3)
    val gradient = Brush.linearGradient(listOf(accentStart, accentEnd))
    val bgGradient = Brush.radialGradient(
        colors = listOf(Color(0xFF2B1055), bg),
        center = Offset(0.3f, 0.1f),
        radius = 1400f
    )
}

/** سلوك على طريقة iOS: ضغطة بسيطة تصغّر الزر قليلاً + اهتزاز خفيف حقيقي، بدلاً من تغيير فوري بلا إحساس. */
@Composable
fun GradientButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, spring(stiffness = Spring.StiffnessMedium), label = "scale")
    Box(
        modifier
            .scale(scale)
            .clip(RoundedCornerShape(16.dp))
            .background(if (enabled) C.gradient else Brush.linearGradient(listOf(C.line, C.line)))
            .clickable(interactionSource = interaction, indication = null, enabled = enabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(vertical = 17.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Color.White, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, fontSize = 16.sp)
    }
}

@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(22.dp))
            .background(C.card)
            .background(Brush.linearGradient(listOf(Color(0x14FFFFFF), Color(0x00FFFFFF))))
    ) { content() }
}
