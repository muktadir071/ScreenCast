package com.example.screencast

import android.Manifest
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import android.app.Activity
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

val BgDark       = Color(0xFF090909)
val BgCard       = Color(0x0DFFFFFF)
val BgCardBorder = Color(0x14FFFFFF)
val RedAccent    = Color(0xFFDC1414)
val RedDim       = Color(0x33DC1414)
val RedGlow      = Color(0x1ADC1414)
val WhitePrimary = Color(0xFFFFFFFF)
val WhiteSecond  = Color(0xB3FFFFFF)
val WhiteDim     = Color(0x4DFFFFFF)
val WhiteHint    = Color(0x1AFFFFFF)
val GreenOn      = Color(0xFF00E676)
val GreenDim     = Color(0x3300E676)

class MainActivity : ComponentActivity() {

    private var isCasting by mutableStateOf(false)
    private var statusMessage by mutableStateOf("Waiting for PC")
    private var isConnected by mutableStateOf(false)

    private val projectionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        android.util.Log.d("SCS", "Launcher result: ${result.resultCode}")
        android.util.Log.d("SCS", "Launcher data null: ${result.data == null}")

        if (result.resultCode == Activity.RESULT_OK
            && result.data != null
        ) {
            val code = result.resultCode
            val projectionData = result.data!!

            android.util.Log.d("SCS", "Starting service with code: $code")

            val serviceIntent = Intent(
                this,
                ScreenCastService::class.java
            )
            serviceIntent.putExtra(
                ScreenCastService.EXTRA_RESULT_CODE, code
            )
            serviceIntent.putExtra(
                ScreenCastService.EXTRA_DATA, projectionData
            )

            android.util.Log.d("SCS", "Intent extras set")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }

            android.util.Log.d("SCS", "Service started")

            isCasting = true
            statusMessage = "Waiting for PC"
        } else {
            android.util.Log.e("SCS",
                "Permission denied! Code: ${result.resultCode}"
            )
            isCasting = false
            statusMessage = "Waiting for PC"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Dark splash screen — no white flash
        window.statusBarColor = android.graphics.Color.parseColor("#080808")
        window.navigationBarColor = android.graphics.Color.parseColor("#080808")

        // Request notification permission for Android 13+
        // Without this notifications are blocked by default
        if (Build.VERSION.SDK_INT >= 33) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    1001
                )
            }
        }

        setContent {
            ScreenCastUI(
                isCasting = isCasting,
                statusMessage = statusMessage,
                isConnected = isConnected,
                onToggleCast = { handleCastToggle() }
            )
        }
    }
    private fun handleCastToggle() {
        if (isCasting) {
            stopService(Intent(this, ScreenCastService::class.java))
            isCasting = false
            isConnected = false
            statusMessage = "Waiting for PC"
        } else {
            val pm = getSystemService(MEDIA_PROJECTION_SERVICE)
                    as MediaProjectionManager
            projectionLauncher.launch(pm.createScreenCaptureIntent())
        }
    }

    }


@Composable
fun ScreenCastUI(
    isCasting: Boolean,
    statusMessage: String,
    isConnected: Boolean,
    onToggleCast: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        MatrixBackground()
        CornerAccents()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(48.dp))
            TitleBar(isCasting)
            Spacer(modifier = Modifier.height(12.dp))
            StatsRow(isCasting)
            Spacer(modifier = Modifier.weight(1f))
            CastButton(isCasting = isCasting, onClick = onToggleCast)
            Spacer(modifier = Modifier.height(36.dp))
            StatusBubble(message = statusMessage, isConnected = isConnected)
            Spacer(modifier = Modifier.weight(1f))
            BottomInfoRow()
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(2.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, RedAccent, Color.Transparent)
                        )
                    )
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun MatrixBackground() {
    Box(modifier = Modifier.fillMaxSize()) {
        repeat(18) { index ->
            MatrixColumn(
                xOffset = (index * 22).dp,
                delay = (index * 300).toLong()
            )
        }
    }
}

@Composable
fun MatrixColumn(
    xOffset: androidx.compose.ui.unit.Dp,
    delay: Long
) {
    val infiniteTransition = rememberInfiniteTransition(label = "m$delay")
    val offsetY by infiniteTransition.animateFloat(
        initialValue = -300f,
        targetValue = 2000f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = (4000 + delay % 5000).toInt(),
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "y$delay"
    )
    val chars = "01アイウエカキサシタチナ"
    Text(
        text = chars.map { it }.shuffled().take(8).joinToString("\n"),
        modifier = Modifier
            .offset(x = xOffset, y = offsetY.dp)
            .width(20.dp),
        color = RedAccent.copy(alpha = 0.07f),
        fontSize = 9.sp,
        fontFamily = FontFamily.Monospace,
        lineHeight = 14.sp
    )
}

@Composable
fun CornerAccents() {
    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.align(Alignment.TopStart).padding(16.dp).size(20.dp)
            .border(1.5.dp, RedAccent.copy(alpha = 0.6f), RoundedCornerShape(topStart = 4.dp)))
        Box(modifier = Modifier.align(Alignment.TopEnd).padding(16.dp).size(20.dp)
            .border(1.5.dp, RedAccent.copy(alpha = 0.6f), RoundedCornerShape(topEnd = 4.dp)))
        Box(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp).size(20.dp)
            .border(1.5.dp, RedAccent.copy(alpha = 0.6f), RoundedCornerShape(bottomStart = 4.dp)))
        Box(modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).size(20.dp)
            .border(1.5.dp, RedAccent.copy(alpha = 0.6f), RoundedCornerShape(bottomEnd = 4.dp)))
    }
}

@Composable
fun TitleBar(isCasting: Boolean) {
    val infiniteTransition = rememberInfiniteTransition(label = "dot")
    val dotAlpha by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 0.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000), repeatMode = RepeatMode.Reverse
        ), label = "da"
    )
    Row(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(BgCard)
            .border(0.5.dp, BgCardBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row {
            Text("SCREEN", color = WhitePrimary, fontSize = 15.sp,
                fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace,
                letterSpacing = 2.sp)
            Text("CAST", color = RedAccent, fontSize = 15.sp,
                fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace,
                letterSpacing = 2.sp)
        }
        Row(verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (isCasting) "LIVE" else "IDLE", color = WhiteDim,
                fontSize = 9.sp, fontFamily = FontFamily.Monospace, letterSpacing = 1.sp)
            Box(modifier = Modifier.size(7.dp).background(
                color = if (isCasting) GreenOn.copy(alpha = dotAlpha)
                else RedAccent.copy(alpha = dotAlpha),
                shape = RoundedCornerShape(50)
            ))
        }
    }
}

@Composable
fun StatsRow(isCasting: Boolean) {
    Row(modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatChip("PORT", "5555", Modifier.weight(1f))
        StatChip("PROTO", "USB", Modifier.weight(1f))
        StatChip("FPS", if (isCasting) "30" else "--", Modifier.weight(1f))
        StatChip("PING", if (isCasting) "~35ms" else "--", Modifier.weight(1f))
    }
}

@Composable
fun StatChip(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(10.dp)).background(BgCard)
            .border(0.5.dp, BgCardBorder, RoundedCornerShape(10.dp))
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = WhiteDim, fontSize = 8.sp,
            fontFamily = FontFamily.Monospace, letterSpacing = 1.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, color = RedAccent, fontSize = 11.sp,
            fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
    }
}

@Composable
fun CastButton(isCasting: Boolean, onClick: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "rings")
    val outerRotation by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing)), label = "or")
    val innerRotation by infiniteTransition.animateFloat(
        initialValue = 360f, targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(5000, easing = LinearEasing)), label = "ir")
    val glowScale by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000), repeatMode = RepeatMode.Reverse), label = "gs")

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(160.dp)) {
        Box(modifier = Modifier.size(155.dp).rotate(outerRotation)
            .border(1.dp, RedAccent.copy(alpha = 0.25f), RoundedCornerShape(36.dp)))
        Box(modifier = Modifier.size(138.dp).rotate(innerRotation)
            .border(0.5.dp, RedAccent.copy(alpha = 0.4f), RoundedCornerShape(32.dp)))
        Box(modifier = Modifier.size(122.dp).scale(glowScale)
            .background(RedGlow, RoundedCornerShape(28.dp)))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(100.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.linearGradient(
                        if (isCasting)
                            listOf(Color(0xFF00C853), Color(0xFF00963E))
                        else
                            listOf(Color(0xFFDC1414), Color(0xFFA00A0A))
                    )
                )
                .border(0.5.dp, WhitePrimary.copy(alpha = 0.15f), RoundedCornerShape(24.dp))
                .clickable { onClick() }
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (isCasting) "⬛" else "▶", fontSize = 24.sp, color = WhitePrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    if (isCasting) "STOP" else "START",
                    color = WhitePrimary.copy(alpha = 0.95f),
                    fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace, letterSpacing = 1.5.sp
                )
            }
        }
    }
}

@Composable
fun StatusBubble(message: String, isConnected: Boolean) {
    val infiniteTransition = rememberInfiniteTransition(label = "blink")
    val cursorAlpha by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse), label = "ca")

    Row(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(20.dp)).background(BgCard)
            .border(0.5.dp, BgCardBorder, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (isConnected) GreenDim else RedDim)
                .border(0.5.dp,
                    if (isConnected) GreenOn.copy(0.3f) else RedAccent.copy(0.3f),
                    RoundedCornerShape(10.dp))
        ) {
            Text(if (isConnected) "✓" else "◎",
                color = if (isConnected) GreenOn else RedAccent, fontSize = 16.sp)
        }
        Column {
            Text("STATUS", color = WhiteDim, fontSize = 9.sp,
                fontFamily = FontFamily.Monospace, letterSpacing = 1.5.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(message, color = WhiteSecond, fontSize = 15.sp,
                    fontWeight = FontWeight.Medium, letterSpacing = 0.5.sp)
                Text("_", color = RedAccent.copy(alpha = cursorAlpha),
                    fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun BottomInfoRow() {
    var isWireless by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            InfoChip(
                "DEVICE",
                android.os.Build.MODEL.take(8),
                Modifier.weight(1f)
            )
            InfoChip(
                "QUALITY", "1080p",
                Modifier.weight(1f), RedAccent
            )
            InfoChip(
                "MODE",
                if (isWireless) "WiFi" else "WIRE",
                Modifier.weight(1f),
                if (isWireless) GreenOn else WhiteSecond
            )
        }

        // Connection mode toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(BgCard)
                .border(0.5.dp, BgCardBorder, RoundedCornerShape(12.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Wired button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (!isWireless) RedAccent
                        else Color.Transparent
                    )
                    .clickable { isWireless = false }
                    .padding(vertical = 10.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "⚡",
                        fontSize = 14.sp,
                        color = if (!isWireless)
                            WhitePrimary else WhiteDim
                    )
                    Text(
                        "WIRED USB",
                        color = if (!isWireless)
                            WhitePrimary else WhiteDim,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp
                    )
                }
            }

            // Wireless button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (isWireless) GreenOn
                        else Color.Transparent
                    )
                    .clickable { isWireless = true }
                    .padding(vertical = 10.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "◉",
                        fontSize = 14.sp,
                        color = if (isWireless)
                            Color(0xFF003300) else WhiteDim
                    )
                    Text(
                        "WIRELESS",
                        color = if (isWireless)
                            Color(0xFF003300) else WhiteDim,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp
                    )
                }
            }
        }

        // Show WiFi IP when wireless selected
        if (isWireless) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(GreenDim)
                    .border(
                        0.5.dp,
                        GreenOn.copy(0.3f),
                        RoundedCornerShape(10.dp)
                    )
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("◎", color = GreenOn, fontSize = 14.sp)
                Column {
                    Text(
                        "WIRELESS MODE",
                        color = GreenOn,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp
                    )
                    Text(
                        "Connect PC to same WiFi",
                        color = WhiteSecond,
                        fontSize = 12.sp
                    )
                    Text(
                        "PC runs: python receiver.py --wifi",
                        color = WhiteDim,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

@Composable
fun InfoChip(
    label: String, value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = WhiteSecond
) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(12.dp))
            .background(WhiteHint)
            .border(0.5.dp, BgCardBorder, RoundedCornerShape(12.dp))
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = WhiteDim, fontSize = 7.sp,
            fontFamily = FontFamily.Monospace, letterSpacing = 1.sp,
            textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, color = valueColor, fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
    }
}
