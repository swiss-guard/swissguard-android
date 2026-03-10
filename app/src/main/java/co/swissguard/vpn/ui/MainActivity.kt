package co.swissguard.vpn.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import co.swissguard.vpn.data.ApiService
import co.swissguard.vpn.data.VPNServer
import kotlinx.coroutines.launch

val SwissRed = Color(0xFFDC1F26)
val DarkBg = Color(0xFF0F1117)
val DarkSurface = Color(0xFF18181B)
val DarkBorder = Color(0xFF27272A)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val api = ApiService()

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                var isLoggedIn by remember { mutableStateOf(false) }

                if (isLoggedIn) {
                    ServerListScreen(api) { isLoggedIn = false }
                } else {
                    LoginScreen(api) { isLoggedIn = true }
                }
            }
        }
    }
}

@Composable
fun LoginScreen(api: ApiService, onLogin: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier.fillMaxSize().background(DarkBg),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp).widthIn(max = 400.dp)
        ) {
            // Logo
            Box(
                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)).background(SwissRed),
                contentAlignment = Alignment.Center
            ) {
                Text("+", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text("SwissGuard VPN", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("Swiss-grade privacy protection", color = Color.Gray, fontSize = 14.sp)

            Spacer(modifier = Modifier.height(28.dp))

            OutlinedTextField(
                value = email, onValueChange = { email = it },
                label = { Text("Email") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = password, onValueChange = { password = it },
                label = { Text("Password") },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            error?.let {
                Text(it, color = Color.Red, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    loading = true; error = null
                    scope.launch {
                        try {
                            api.login(email, password)
                            onLogin()
                        } catch (e: Exception) {
                            error = e.message
                        }
                        loading = false
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SwissRed),
                enabled = email.isNotEmpty() && password.isNotEmpty() && !loading
            ) {
                if (loading) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                else Text("Sign In", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun ServerListScreen(api: ApiService, onLogout: () -> Unit) {
    var servers by remember { mutableStateOf<List<VPNServer>>(emptyList()) }
    var selected by remember { mutableStateOf<VPNServer?>(null) }
    var connected by remember { mutableStateOf(false) }
    var connectedServer by remember { mutableStateOf<VPNServer?>(null) }
    var connecting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        try { servers = api.getServers() } catch (e: Exception) { error = e.message }
    }

    Column(modifier = Modifier.fillMaxSize().background(DarkBg)) {
        // Top bar
        Row(
            modifier = Modifier.fillMaxWidth().background(DarkSurface).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("SwissGuard", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier.size(10.dp).clip(CircleShape)
                    .background(if (connected) Color.Green else Color.Gray)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                if (connecting) "Connecting..." else if (connected) "Connected" else "Disconnected",
                color = Color.Gray, fontSize = 13.sp
            )
        }

        // Connect button
        Button(
            onClick = {
                scope.launch {
                    if (connected) {
                        connected = false; connectedServer = null
                    } else {
                        selected?.let { server ->
                            connecting = true; error = null
                            try {
                                val result = api.connect(server.id, "Android-${android.os.Build.MODEL}")
                                // Apply WireGuard config here via VpnTunnelService
                                connected = true; connectedServer = server
                            } catch (e: Exception) { error = e.message }
                            connecting = false
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().padding(16.dp).height(50.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (connected) DarkSurface else SwissRed
            ),
            enabled = (selected != null || connected) && !connecting
        ) {
            Text(
                when {
                    connecting -> "Connecting..."
                    connected -> "Disconnect"
                    selected != null -> "Connect to ${selected!!.name}"
                    else -> "Select a Server"
                },
                fontWeight = FontWeight.SemiBold,
                color = if (connected) Color.Red else Color.White
            )
        }

        error?.let {
            Text(it, color = Color.Red, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp))
        }

        // Server list
        val grouped = servers.groupBy { it.continent }.toSortedMap()
        LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            grouped.forEach { (continent, srvs) ->
                item {
                    Text(
                        continent.uppercase(), color = Color.Gray, fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp,
                        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
                    )
                }
                items(srvs) { server ->
                    val isSel = selected?.id == server.id
                    val isConn = connectedServer?.id == server.id

                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isConn) Color.Green.copy(alpha = 0.08f)
                                else if (isSel) SwissRed.copy(alpha = 0.1f)
                                else Color.Transparent
                            )
                            .clickable { selected = server }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(server.flag, fontSize = 22.sp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(server.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                            Text("${server.city}, ${server.country}", color = Color.Gray, fontSize = 12.sp)
                        }
                        LinearProgressIndicator(
                            progress = { server.loadPercentage / 100f },
                            modifier = Modifier.width(40.dp).height(3.dp),
                            color = when {
                                server.loadPercentage < 40 -> Color.Green
                                server.loadPercentage < 70 -> Color.Yellow
                                else -> Color.Red
                            },
                            trackColor = DarkBorder
                        )
                    }
                }
            }
        }
    }
}
