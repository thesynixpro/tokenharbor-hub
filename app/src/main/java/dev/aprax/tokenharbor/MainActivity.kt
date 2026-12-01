package dev.aprax.tokenharbor

import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext

private val Bg = Color(0xFF07111F)
private val Panel = Color(0xFF101E30)
private val Panel2 = Color(0xFF14263B)
private val Mint = Color(0xFF59D6B1)
private val Soft = Color(0xFF9EB1C7)
private val Red = Color(0xFFFF6B75)

class MainActivity : ComponentActivity() {
    private val viewModel: HarborViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Mint,
                background = Bg,
                surface = Panel,
                onBackground = Color.White,
                onSurface = Color.White
            )) {
                Surface(modifier = Modifier.fillMaxSize(), color = Bg) {
                    DashboardScreen(viewModel)
                }
            }
        }
    }
}

@Composable
private fun DashboardScreen(viewModel: HarborViewModel) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(R.drawable.token_harbor_logo),
                contentDescription = "Token Harbor logo",
                modifier = Modifier.size(58.dp),
                contentScale = ContentScale.Fit
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("TOKEN HARBOR", color = Mint, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("Manager", color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.ExtraBold)
                Text("Termux server control panel", color = Soft, fontSize = 13.sp)
            }
            StatusPill(running = state.running, connected = state.connected)
        }

        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("SERVER CONTROL", color = Soft, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = viewModel::start,
                        enabled = !state.busy,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = Mint, contentColor = Bg)
                    ) { Text("START", fontWeight = FontWeight.Bold) }
                    OutlinedButton(onClick = viewModel::restart, enabled = !state.busy, modifier = Modifier.weight(1f)) {
                        Text("RESTART")
                    }
                    OutlinedButton(
                        onClick = viewModel::stop,
                        enabled = !state.busy,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Red)
                    ) { Text("STOP") }
                }
                Text(state.message, color = if (state.connected) Soft else Red, fontSize = 12.sp, fontWeight = if (state.connected) FontWeight.Normal else FontWeight.Medium)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            MetricCard("SERVER", if (state.running) "RUNNING" else "STOPPED", if (state.running) Mint else Red, Modifier.weight(1f))
            MetricCard("KEYS LOADED", state.keysLoaded?.toString() ?: "—", Color.White, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            MetricCard("PROCESS ID", state.pid?.toString() ?: "—", Color.White, Modifier.weight(1f))
            MetricCard("UPTIME", formatUptime(state.uptimeSeconds), Color.White, Modifier.weight(1f))
        }

        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("KEY STATUS", color = Soft, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                Text(
                    state.keysLoaded?.let { "$it key(s) loaded — server log থেকে শনাক্ত" } ?: "এখনো key count পাওয়া যায়নি",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text("বর্তমান server log-এ key count উল্লেখ থাকলেই এখানে সংখ্যা দেখাবে।", color = Soft, fontSize = 11.sp)
            }
        }

        if (!state.lastError.isNullOrBlank()) {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF3A1B29)), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Text("LAST ERROR", color = Red, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(state.lastError!!, color = Color.White, fontSize = 12.sp)
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("LIVE TERMINAL", color = Soft, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        Text("সর্বশেষ ${state.logs.size}টি log", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Box(Modifier.size(8.dp).background(if (state.connected) Mint else Red, CircleShape))
                }
                Spacer(Modifier.height(10.dp))
                if (state.logs.isEmpty()) {
                    Text(
                        "এখানে server output ও error দেখা যাবে। প্রথমবার চালুর পর log আসতে কয়েক সেকেন্ড লাগতে পারে।",
                        color = Soft,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 18.dp)
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth().height(330.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        state.logs.takeLast(80).forEach { item -> LogRow(item) }
                    }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = Panel2), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("FIRST-TIME SETUP", color = Mint, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text("১. Termux-এ manager install script একবার চালান এবং ~/.termux/termux.properties-এ allow-external-apps = true আছে নিশ্চিত করুন।", color = Soft, fontSize = 12.sp)
                Text("২. Android Settings → Apps → Token Harbor Manager → Permissions → Additional permissions থেকে ‘Run commands in Termux environment’ Allow করুন।", color = Soft, fontSize = 12.sp)
                Text("৩. Termux-এ Node.js এবং ~/tokenharbor-rotator/server.cjs থাকতে হবে।", color = Soft, fontSize = 12.sp)
                OutlinedButton(
                    onClick = {
                        val settingsIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.parse("package:${context.packageName}")
                        }
                        runCatching { context.startActivity(settingsIntent) }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("OPEN APP PERMISSIONS")
                }
                Text("অ্যাপটি localhost (127.0.0.1)-এর মাধ্যমে শুধু নিজের ফোনে থাকা manager-এর সঙ্গে যোগাযোগ করে।", color = Soft, fontSize = 11.sp)
            }
        }
        Text("Token Harbor Manager • v1.0.1", color = Color(0xFF61758D), fontSize = 10.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun StatusPill(running: Boolean, connected: Boolean) {
    val color = if (running) Mint else if (connected) Color(0xFFFFC66D) else Red
    val label = if (running) "ONLINE" else if (connected) "IDLE" else "OFFLINE"
    Row(
        modifier = Modifier.background(color.copy(alpha = 0.13f), RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(7.dp).background(color, CircleShape))
        Spacer(Modifier.width(7.dp))
        Text(label, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun MetricCard(title: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = Soft, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text(value, color = valueColor, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun LogRow(item: HarborLog) {
    val color = when (item.level.uppercase()) {
        "ERROR" -> Red
        "WARN", "WARNING" -> Color(0xFFFFC66D)
        "SUCCESS" -> Mint
        else -> Color(0xFFB7C8DA)
    }
    Column {
        Row(verticalAlignment = Alignment.Top) {
            Text(item.time.takeLast(8), color = Color(0xFF71869E), fontSize = 10.sp)
            Spacer(Modifier.width(7.dp))
            Text(item.level.uppercase(), color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Text(item.message, color = Color(0xFFE0EAF5), fontSize = 11.sp, lineHeight = 16.sp)
    }
}

private fun formatUptime(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) "${h}h ${m}m" else if (m > 0) "${m}m ${s}s" else "${s}s"
}
