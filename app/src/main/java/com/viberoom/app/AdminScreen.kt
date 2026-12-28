package com.viberoom.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController

@Composable
fun AdminScreen(nav: NavHostController) {
    var selectedIndex by remember { mutableStateOf(-1) }
    var amount by remember { mutableStateOf("") }
    var allowedRooms by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        val session = AppStore.session ?: return@LaunchedEffect
        Thread {
            val result = ApiClient.users(session)
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                result.onSuccess { users ->
                    AppStore.users.clear()
                    AppStore.users.addAll(users)
                }
            }
        }.start()
    }

    Column(
        Modifier.fillMaxSize().background(Color(0xFF0B0B12)).padding(16.dp)
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text("Admin Panel", fontSize = 25.sp, fontWeight = FontWeight.Bold)
            TextButton(onClick = { nav.popBackStack() }) { Text("← Ana sayfa") }
        }
        Spacer(Modifier.height(10.dp))
        Card(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF171722)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(Modifier.fillMaxWidth().padding(16.dp), Arrangement.SpaceBetween) {
                AdminStat("Kullanıcı", AppStore.users.size.toString())
                AdminStat("Canlı oda", AppStore.rooms.count { true }.toString())
                AdminStat("Dağıtılan", "0")
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("Jeton dağıtımı", fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AppStore.users.indices.toList()) { index ->
                val user = AppStore.users[index]
                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = if (selectedIndex == index) Color(0xFF30284B) else Color(0xFF171722))
                ) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Column {
                            Text(user.name, fontWeight = FontWeight.Bold)
                            Text(if (user.isAdmin) "Admin" else "Üye", color = Color(0xFFAAA6B7), fontSize = 12.sp)
                        }
                        Text(
                            "${user.tokens} jeton",
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center
                        )
                        RadioButton(selected = selectedIndex == index, onClick = { selectedIndex = index })
                    }
                }
            }
        }
        OutlinedTextField(
            value = amount,
            onValueChange = { amount = it.filter(Char::isDigit) },
            label = { Text("Jeton miktarı") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                val value = amount.toIntOrNull() ?: 0
                val session = AppStore.session
                if (selectedIndex >= 0 && value > 0 && session != null) {
                    val user = AppStore.users[selectedIndex]
                    Thread {
                        val result = ApiClient.grant(session, user.name, value)
                        android.os.Handler(android.os.Looper.getMainLooper()).post {
                            result.onSuccess { updated ->
                                AppStore.users[selectedIndex] = updated
                                amount = ""
                            }
                        }
                    }.start()
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = selectedIndex >= 0
        ) { Text("Kullanıcıya jeton dağıt") }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Column { Text("Yayın izleme izni"); Text("Geçici olarak açık", color = Color(0xFFAAA6B7), fontSize = 12.sp) }
            Switch(checked = allowedRooms, onCheckedChange = { allowedRooms = it })
        }
    }
}

@Composable
fun RowScope.AdminStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Text(label, color = Color(0xFFAAA6B7), fontSize = 12.sp)
    }
}
