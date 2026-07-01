package com.kochbananenchips.getreadydeck.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kochbananenchips.getreadydeck.theme.*

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    borderColor: Color = TranslucentCardBorder,
    borderWidth: Dp = 1.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(TranslucentCardBg)
            .border(borderWidth, borderColor, shape)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun NeonBorderCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    borderWidth: Dp = 2.dp,
    activeColorStart: Color = NeonCyan,
    activeColorEnd: Color = NeonMagenta,
    content: @Composable BoxScope.() -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition()
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    val gradient = Brush.linearGradient(
        colors = listOf(activeColorStart, activeColorEnd, activeColorStart),
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(TranslucentCardBg)
            .border(borderWidth, gradient, shape)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun NeonButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    borderColorStart: Color = NeonCyan,
    borderColorEnd: Color = NeonBlue
) {
    val shape = RoundedCornerShape(16.dp)
    val gradient = if (enabled) {
        Brush.linearGradient(colors = listOf(borderColorStart, borderColorEnd))
    } else {
        Brush.linearGradient(colors = listOf(TranslucentCardBorder, TranslucentCardBorder))
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(if (enabled) Color.White.copy(alpha = 0.04f) else Color.Transparent)
            .border(1.5.dp, gradient, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (enabled) TextPrimary else TextSecondary,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )
    }
}

@Composable
fun SelectionChip(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCorrect: Boolean? = null
) {
    val shape = RoundedCornerShape(14.dp)
    val borderColor = when {
        isCorrect == true -> CorrectGreen
        isCorrect == false -> IncorrectRed
        isSelected -> NeonCyan
        else -> TranslucentCardBorder
    }
    
    val bg = when {
        isCorrect == true -> CorrectGreenBg
        isCorrect == false -> IncorrectRedBg
        isSelected -> NeonCyan.copy(alpha = 0.1f)
        else -> TranslucentCardBg
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(1.5.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 18.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = text,
            color = if (isSelected || isCorrect != null) TextPrimary else TextSecondary,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            fontSize = 14.sp
        )
    }
}

@Composable
fun StudyProgressBar(
    progress: Float,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(Color.White.copy(alpha = 0.1f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(animatedProgress)
                .clip(RoundedCornerShape(5.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(NeonCyan, NeonBlue)
                    )
                )
        )
    }
}
