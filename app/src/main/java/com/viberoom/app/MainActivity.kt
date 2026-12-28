package com.viberoom.app

import android.Manifest
import android.annotation.SuppressLint
import android.os.Bundle
import android.provider.Settings
import android.content.Context
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

data class User(
    val name: String,
    val isAdmin: Boolean = false,
    var tokens: Int = 0,
    var diamonds: Int = 0
)

data class LiveRoom(
    val title: String,
    val host: String,
    val viewers: Int,
    val roomName: String,
    val category: String
)

object AppStore {
    var currentUser by mutableStateOf<User?>(null)
    var session: String? = null
    val users = mutableStateListOf<User>()
    val rooms = mutableStateListOf<LiveRoom>()
}

class MainActivity : ComponentActivity() {
    private val permissions = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        permissions.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
        setContent {
            VibeRoomTheme {
                val nav = rememberNavController()
                NavHost(navController = nav, startDestination = "login") {
                    composable("login") { LoginScreen(nav, this@MainActivity) }
                    composable("home") { HomeScreen(nav) }
                    composable("profile") { ProfileScreen(nav) }
                    composable("live/{room}") { back ->
                        val roomName = back.arguments?.getString("room") ?: ""
                        LiveRoomScreen(nav, roomName)
                    }
                    composable("admin") {
                        if (AppStore.currentUser?.isAdmin == true) {
                            AdminScreen(nav)
                        } else {
                            LaunchedEffect(Unit) { nav.navigate("home") { popUpTo("home") { inclusive = false } } }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VibeRoomTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFFBFA6FF),
            background = Color(0xFF0B0B12),
            surface = Color(0xFF171722),
            onPrimary = Color(0xFF170D2F)
        ),
        content = content
    )
}

@Composable
fun LoginScreen(nav: NavHostController, context: Context) {
    var name by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var register by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF17112B), Color(0xFF0B0B12))))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("VibeRoom", fontSize = 38.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD8CAFF))
        Text("Canlı odalarda buluş", color = Color(0xFFAAA6B7), modifier = Modifier.padding(bottom = 32.dp))
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Kullanıcı adı") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Şifre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                error = ""
                Thread {
                    val deviceId = Settings.Secure.getString(
                        context.contentResolver,
                        Settings.Secure.ANDROID_ID
                    )
                    val result = ApiClient.authenticate(name.trim(), password, register, deviceId)
                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                        result.fold(
                            onSuccess = { authenticated ->
                                AppStore.session = authenticated.session
                                AppStore.currentUser = authenticated.user
                                nav.navigate("home") { popUpTo("login") { inclusive = true } }
                            },
                            onFailure = { error = it.message ?: "Giriş başarısız" }
                        )
                    }
                }.start()
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(16.dp)
        ) { Text("Giriş yap") }
        TextButton(onClick = { register = !register }) {
            Text(if (register) "Zaten hesabım var" else "Yeni hesap oluştur")
        }
        if (error.isNotBlank()) Text(error, color = Color(0xFFFF8A9A))
    }
}

@Composable
fun HomeScreen(nav: NavHostController) {
    LaunchedEffect(Unit) {
        Thread {
            val result = ApiClient.rooms()
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                result.onSuccess { rooms ->
                    AppStore.rooms.clear()
                    AppStore.rooms.addAll(rooms)
                }
            }
        }.start()
    }
    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF171722)) {
                NavigationBarItem(selected = true, onClick = {}, icon = { Text("⌂") }, label = { Text("Keşfet") })
                NavigationBarItem(selected = false, onClick = { nav.navigate("live/create") }, icon = { Text("●") }, label = { Text("Yayın aç") })
                if (AppStore.currentUser?.isAdmin == true) {
                    NavigationBarItem(selected = false, onClick = { nav.navigate("admin") }, icon = { Text("⚙") }, label = { Text("Admin") })
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(Color(0xFF0B0B12))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Column {
                        Text("VibeRoom", fontSize = 26.sp, fontWeight = FontWeight.Bold)
                        Text("Şu an canlı odalar", color = Color(0xFFAAA6B7))
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF7C3AED),
                        modifier = Modifier.size(44.dp).clickable { nav.navigate("profile") }
                    ) {
                        Box(contentAlignment = Alignment.Center) { Text("E", color = Color.White, fontWeight = FontWeight.Bold) }
                    }
                }
            }
            items(AppStore.rooms) { room ->
                RoomCard(room) { nav.navigate("live/${room.roomName}") }
            }
        }
    }
}

@Composable
fun RoomCard(room: LiveRoom, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().height(128.dp).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF171722)),
        shape = RoundedCornerShape(18.dp)
    ) {
        Box(Modifier.fillMaxSize().padding(16.dp)) {
            Column(Modifier.align(Alignment.TopStart)) {
                Surface(color = Color(0xFFE54B68), shape = RoundedCornerShape(8.dp)) {
                    Text("CANLI", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
                Spacer(Modifier.height(10.dp))
                Text(room.title, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                Text("${room.host} · ${room.category}", color = Color(0xFFAAA6B7), fontSize = 13.sp)
            }
            Text("◉ ${room.viewers}", Modifier.align(Alignment.BottomEnd), color = Color(0xFFD8CAFF))
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LiveRoomScreen(nav: NavHostController, roomName: String) {
    Column(Modifier.fillMaxSize().background(Color.Black)) {
        Row(Modifier.fillMaxWidth().padding(12.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            TextButton(onClick = { nav.popBackStack() }) { Text("← Geri", color = Color.White) }
            Text(if (roomName == "create") "Yayın Aç" else "Canlı Yayın", color = Color.White, fontWeight = FontWeight.Bold)
            Text("•••", color = Color.White)
        }
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    isFocusable = true
                    webChromeClient = object : WebChromeClient() {
                        override fun onPermissionRequest(request: PermissionRequest) {
                            request.grant(request.resources)
                        }
                    }
                    webViewClient = WebViewClient()
                    loadUrl("file:///android_asset/live.html")
                    addJavascriptInterface(LiveKitBridge(roomName, if (roomName == "create") "publish" else "subscribe"), "VibeRoom")
                }
            }
        )
    }
}
