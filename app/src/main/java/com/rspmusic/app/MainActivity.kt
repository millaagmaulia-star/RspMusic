package com.rspmusic.app

import android.graphics.BlurMaskFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RSPmusicApp()
        }
    }
}

@Composable
fun RSPmusicApp() {
    var isNeonOn by remember { mutableStateOf(true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF09090B))
    ) {
        // Konten Utama
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = Color(0xFFFF1744), fontWeight = FontWeight.ExtraBold)) {
                        append("RSP")
                    }
                    withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Light)) {
                        append("music")
                    }
                },
                fontSize = 36.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Tahap 1: Sistem & Neon Flex Siap!",
                color = Color.Gray,
                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.height(32.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isNeonOn) "Lampu Neon: ON" else "Lampu Neon: OFF",
                    color = Color.White,
                    fontWeight = FontWeight.Medium
                )
                Switch(
                    checked = isNeonOn,
                    onCheckedChange = { isNeonOn = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFFFF1744)
                    )
                )
            }
        }

        // Efek Lampu Neon Flex di sekeliling tepi layar
        if (isNeonOn) {
            NeonFlexBorder()
        }
    }
}

@Composable
fun NeonFlexBorder() {
    val infiniteTransition = rememberInfiniteTransition(label = "neon_pulse")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val strokeWidth = 4.dp.toPx()
        val inset = strokeWidth / 2
        val cornerRadius = 28.dp.toPx()

        // Lapisan cahaya pendar (Glow)
        drawIntoCanvas { canvas ->
            val paint = Paint().asFrameworkPaint().apply {
                isAntiAlias = true
                style = android.graphics.Paint.Style.STROKE
                this.strokeWidth = 14.dp.toPx()
                color = Color(0xFFFF1744).copy(alpha = glowAlpha).toArgb()
                maskFilter = BlurMaskFilter(24f, BlurMaskFilter.Blur.NORMAL)
            }
            canvas.nativeCanvas.drawRoundRect(
                inset,
                inset,
                size.width - inset,
                size.height - inset,
                cornerRadius,
                cornerRadius,
                paint
            )
        }

        // Garis inti neon merah terang
        drawRoundRect(
            color = Color(0xFFFF5252),
            topLeft = Offset(inset, inset),
            size = Size(size.width - strokeWidth, size.height - strokeWidth),
            cornerRadius = CornerRadius(cornerRadius, cornerRadius),
            style = Stroke(width = strokeWidth)
        )
    }
}
