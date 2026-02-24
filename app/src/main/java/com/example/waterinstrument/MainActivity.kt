package com.example.waterinstrument

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.waterinstrument.WaterTemperatureView
import android.content.Intent
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val maxTemperature = 100f
            var temperature by remember { mutableFloatStateOf(65f) }
            val context = LocalContext.current

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF101020)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    Text(
                        text = "View 版本",
                        color = Color.White
                    )
                    AndroidView(
                        modifier = Modifier.size(260.dp),
                        factory = { context ->
                            WaterTemperatureView(context)
                        },
                        update = { view ->
                            view.setTemperature(temperature)
                        }
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Slider(
                            modifier = Modifier.weight(1f),
                            value = temperature,
                            onValueChange = { value ->
                                temperature = value
                            },
                            valueRange = 0f..maxTemperature
                        )
                        Button(
                            onClick = {
                                context.startActivity(
                                    Intent(context, SecondActivity::class.java)
                                )
                            }
                        ) {
                            Text(text = "Second")
                        }
                    }
                    Spacer(modifier = Modifier.height(32.dp))
                    Text(
                        text = "Compose 版本",
                        color = Color.White
                    )
                    WaterTemperatureGauge(
                        modifier = Modifier.size(260.dp),
                        temperature = temperature,
                        maxTemperature = maxTemperature
                    )
                }
            }
        }
    }
}

@Composable
fun WaterTemperatureGauge(
    modifier: Modifier = Modifier,
    temperature: Float,
    maxTemperature: Float = 100f
) {
    val clampedTemp = temperature.coerceIn(0f, maxTemperature)
    val infiniteTransition = rememberInfiniteTransition(label = "wave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing)
        ),
        label = "phase"
    )
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val width = size.width
            val height = size.height
            val radius = min(width, height) / 2f
            val cx = size.width / 2f
            val cy = size.height / 2f

            val circleStrokeWidth = radius * 0.04f
            drawCircle(
                color = Color.White.copy(alpha = 0.33f),
                radius = radius - circleStrokeWidth / 2f,
                center = Offset(cx, cy),
                style = Stroke(width = circleStrokeWidth)
            )

            val outerR = radius - circleStrokeWidth
            val innerLong = outerR - radius * 0.1f
            val innerShort = outerR - radius * 0.06f
            val total = 60
            for (i in 0 until total) {
                val angleRad = ((360f / total) * i - 90f) * (PI.toFloat() / 180f)
                val isMajor = i % 5 == 0
                val inner = if (isMajor) innerLong else innerShort
                val cosA = cos(angleRad)
                val sinA = sin(angleRad)
                val start = Offset(
                    x = cx + inner * cosA,
                    y = cy + inner * sinA
                )
                val end = Offset(
                    x = cx + outerR * cosA,
                    y = cy + outerR * sinA
                )
                drawLine(
                    color = Color.White,
                    start = start,
                    end = end,
                    strokeWidth = if (isMajor) radius * 0.015f else radius * 0.01f
                )
            }

            val circlePath = Path().apply {
                addOval(
                    Rect(
                        Offset(cx - radius, cy - radius),
                        Size(radius * 2f, radius * 2f)
                    )
                )
            }

            val levelRatio = clampedTemp / maxTemperature
            val baseY = cy + radius - height * levelRatio
            val amplitude = height * 0.03f
            val waveLength = width / 1.5f

            val wavePath = Path().apply {
                moveTo(0f, height)
                var x = 0f
                while (x <= width) {
                    val omega = 2 * PI.toFloat() / waveLength
                    val y = (baseY + amplitude * sin(omega * x + phase)).toFloat()
                    lineTo(x, y)
                    x += 4f
                }
                lineTo(width, height)
                close()
            }

            clipPath(circlePath) {
                drawPath(
                    path = wavePath,
                    color = Color(0x8848B3FF)
                )
            }
        }

        Text(
            text = "${clampedTemp.toInt()}°C",
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White
        )
    }
}

@Preview(showBackground = true)
@Composable
fun WaterTemperatureGaugePreview() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF101020)),
        contentAlignment = Alignment.Center
    ) {
        WaterTemperatureGauge(
            modifier = Modifier.size(260.dp),
            temperature = 50f,
            maxTemperature = 100f
        )
    }
}
