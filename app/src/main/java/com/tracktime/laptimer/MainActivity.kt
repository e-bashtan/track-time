package com.tracktime.laptimer

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var lapTimer: LapTimer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        lapTimer = LapTimer()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContent {
            TrackTimeTheme {
                LapTimerScreen(
                    lapTimer = lapTimer,
                    onStartOrNext = {
                        if (lapTimer.state.value.isLapRunning) lapTimer.nextLap() else lapTimer.startLap()
                    },
                    onStop = { lapTimer.stopLap() },
                    onReset = { lapTimer.reset() }
                )
            }
        }

        lifecycleScope.launch {
            while (isActive) {
                lapTimer.tick()
                delay(100)
            }
        }
    }
}

@Composable
fun TrackTimeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFFFF5722),
            surface = Color(0xFF121212),
            onSurface = Color.White
        ),
        content = content
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LapTimerScreen(
    lapTimer: LapTimer,
    onStartOrNext: () -> Unit,
    onStop: () -> Unit,
    onReset: () -> Unit
) {
    val state by lapTimer.state.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Текущий круг", color = Color.Gray, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = formatTime(state.currentLapMs),
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 64.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1A2E1A)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Лучший круг", color = Color.Gray, fontSize = 16.sp)
                Text(
                    text = state.bestLapMs?.let { formatTime(it) } ?: "—",
                    color = Color(0xFF4CAF50),
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            if (state.laps.isNotEmpty()) {
                state.laps.reversed().take(20).forEach { lap ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Круг ${lap.lapNumber}", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f), fontSize = 16.sp)
                        Text(
                            text = formatTime(lap.timeMs),
                            color = if (lap.timeMs == state.bestLapMs) Color(0xFF4CAF50) else MaterialTheme.colorScheme.onSurface,
                            fontSize = 16.sp
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            PedalButton(
                text = "СТОП",
                color = Color(0xFFD32F2F),
                onClick = onStop,
                modifier = Modifier.weight(1f)
            )

            StartButton(
                text = if (state.isLapRunning) "Next" else "START",
                onClick = onStartOrNext
            )

            PedalOutlinedButton(
                text = "СБРОС",
                onClick = onReset,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StartButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(150.dp)
            .shadow(10.dp, CircleShape)
            .clip(CircleShape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFECEFF1),
                        Color(0xFF90A4AE),
                        Color(0xFF546E7A)
                    )
                )
            )
            .padding(8.dp)
            .clip(CircleShape)
            .background(Color(0xFFD32F2F))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

private fun createRoundedPedalPath(size: Size): Path {
    val topNarrow = 0.65f
    val topMargin = (1f - topNarrow) / 2f * size.width
    val r = minOf(size.width * 0.12f, size.height * 0.16f)
    return Path().apply {
        moveTo(topMargin + r, 0f)
        lineTo(size.width - topMargin - r, 0f)
        quadraticBezierTo(size.width - topMargin, 0f, size.width - topMargin, r)
        lineTo(size.width, size.height - r)
        quadraticBezierTo(size.width, size.height, size.width - r, size.height)
        lineTo(r, size.height)
        quadraticBezierTo(0f, size.height, 0f, size.height - r)
        lineTo(topMargin, r)
        quadraticBezierTo(topMargin, 0f, topMargin + r, 0f)
        close()
    }
}

private val PedalShape = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) =
        androidx.compose.ui.graphics.Outline.Generic(createRoundedPedalPath(size))
}

@Composable
private fun PedalButton(
    text: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .height(88.dp)
            .clip(PedalShape)
            .shadow(4.dp, PedalShape, clip = true),
        shape = PedalShape,
        colors = ButtonDefaults.buttonColors(containerColor = color),
        contentPadding = PaddingValues(0.dp)
    ) {
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PedalOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .height(88.dp)
            .clip(PedalShape)
            .shadow(3.dp, PedalShape, clip = true),
        shape = PedalShape,
        contentPadding = PaddingValues(0.dp)
    ) {
        Text(text, fontSize = 14.sp)
    }
}

private fun formatTime(ms: Long): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    val millis = (ms % 1000) / 10
    return "%d:%02d.%02d".format(minutes, seconds, millis)
}
