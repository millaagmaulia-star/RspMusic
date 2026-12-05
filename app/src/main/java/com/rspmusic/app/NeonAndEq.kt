package com.rspmusic.app

import android.content.Context
import android.graphics.BlurMaskFilter
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.widget.Toast
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

@Composable
fun EqualizerDialog(
    equalizer: Equalizer?,
    bassBoost: BassBoost?,
    bandLevels: List<Float>,
    bassStrength: Float,
    onUpdateBass: (Float) -> Unit,
    onUpdateBand: (Int, Float) -> Unit,
    onLoadAll: (Float, List<Float>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("rsp_eq_prefs", Context.MODE_PRIVATE) }
    val freqLabels = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF141417)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("DSP Equalizer & Subwoofer", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.height(12.dp))
                Text("Subwoofer Bass Boost: ${(bassStrength * 100).toInt()}%", color = Color(0xFFFF1744), fontSize = 13.sp)
                Slider(
                    value = bassStrength,
                    onValueChange = { value ->
                        onUpdateBass(value)
                        try { bassBoost?.setStrength((value * 1000).toInt().toShort()) } catch (e: Exception) { }
                    },
                    colors = SliderDefaults.colors(thumbColor = Color(0xFFFF1744), activeTrackColor = Color(0xFFFF1744))
                )
                bandLevels.forEachIndexed { index, level ->
                    Text("${freqLabels[index]}: ${(level * 15).toInt()} dB", color = Color.LightGray, fontSize = 12.sp)
                    Slider(
                        value = level,
                        valueRange = -1f..1f,
                        onValueChange = { newVal ->
                            onUpdateBand(index, newVal)
                            try { equalizer?.setBandLevel(index.toShort(), (newVal * 1500).toInt().toShort()) } catch (e: Exception) { }
                        },
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color(0xFFFF1744))
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            prefs.edit().putFloat("bass", bassStrength).putString("bands", bandLevels.joinToString(",")).apply()
                            Toast.makeText(context, "Preset Tersimpan!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Simpan", color = Color(0xFFFF1744), fontSize = 12.sp) }

                    OutlinedButton(
                        onClick = {
                            val b = prefs.getFloat("bass", 0f)
                            val saved = prefs.getString("bands", null)?.split(",")?.mapNotNull { it.toFloatOrNull() }
                            val validBands = if (saved != null && saved.size == 5) saved else listOf(0f, 0f, 0f, 0f, 0f)
                            onLoadAll(b, validBands)
                            try {
                                bassBoost?.setStrength((b * 1000).toInt().toShort())
                                validBands.forEachIndexed { idx, v -> equalizer?.setBandLevel(idx.toShort(), (v * 1500).toInt().toShort()) }
                            } catch (e: Exception) { }
                            Toast.makeText(context, "Preset Dimuat!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Muat", color = Color.White, fontSize = 12.sp) }

                    TextButton(onClick = onDismiss) { Text("Tutup", color = Color(0xFFFF1744)) }
                }
            }
        }
    }
}

@Composable
fun NeonFlexBorder() {
    val infiniteTransition = rememberInfiniteTransition(label = "neon_pulse")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(animation = tween(1200, easing = FastOutSlowInEasing), repeatMode = RepeatMode.Reverse),
        label = "glow_alpha"
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        val strokeWidth = 4.dp.toPx()
        val inset = strokeWidth / 2
        val cornerRadius = 28.dp.toPx()
        drawIntoCanvas { canvas ->
            val paint = Paint().asFrameworkPaint().apply {
                isAntiAlias = true
                style = android.graphics.Paint.Style.STROKE
                this.strokeWidth = 14.dp.toPx()
                color = Color(0xFFFF1744).copy(alpha = glowAlpha).toArgb()
                maskFilter = BlurMaskFilter(24f, BlurMaskFilter.Blur.NORMAL)
            }
            canvas.nativeCanvas.drawRoundRect(inset, inset, size.width - inset, size.height - inset, cornerRadius, cornerRadius, paint)
        }
        drawRoundRect(
            color = Color(0xFFFF5252),
            topLeft = Offset(inset, inset),
            size = Size(size.width - strokeWidth, size.height - strokeWidth),
            cornerRadius = CornerRadius(cornerRadius, cornerRadius),
            style = Stroke(width = strokeWidth)
        )
    }
}
