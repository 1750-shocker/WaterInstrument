package com.example.waterinstrument

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

class SecondActivity : ComponentActivity() {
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
                ){
                    Text(
                        text = "Second Screen",
                        color = Color.White
                    )
                    AndroidView(
                        modifier = Modifier.size(260.dp),
                        factory = { context ->
                            MyWaterInstrumentView(context)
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
                            Text(text = "Third")
                        }
                    }
                    Spacer(modifier = Modifier.height(32.dp))
                    Text(
                        text = "作者原版",
                        color = Color.White
                    )
                    AndroidView(
                        modifier = Modifier.size(260.dp),
                        factory = { context ->
                            TemperatureView(context)
                        },
                        update = { view ->
                            view.setTemperature(temperature)
                        }
                    )
                }

            }
        }
    }
}