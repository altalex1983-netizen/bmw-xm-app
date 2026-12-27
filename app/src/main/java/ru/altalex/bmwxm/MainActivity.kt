package ru.altalex.bmwxm

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Night = Color(0xFF101114)
private val Panel = Color(0xFF1B1D22)
private val Orange = Color(0xFFFF6A1A)
private val Muted = Color(0xFF9A9DA5)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { BMWXMApp() }
    }
}

@Composable
fun BMWXMApp() {
    var selectedTab by remember { mutableIntStateOf(0) }
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Orange,
            background = Night,
            surface = Panel,
            onBackground = Color.White,
            onSurface = Color.White
        )
    ) {
        Scaffold(
            containerColor = Night,
            bottomBar = {
                NavigationBar(containerColor = Panel, contentColor = Color.White) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.DirectionsCar, contentDescription = "Авто") },
                        label = { Text("Авто") },
                        colors = navColors()
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.PhotoLibrary, contentDescription = "Галерея") },
                        label = { Text("Галерея") },
                        colors = navColors()
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.Tune, contentDescription = "Параметры") },
                        label = { Text("Параметры") },
                        colors = navColors()
                    )
                }
            }
        ) { padding ->
            when (selectedTab) {
                0 -> GarageScreen(Modifier.padding(padding))
                1 -> GalleryScreen(Modifier.padding(padding))
                else -> SpecsScreen(Modifier.padding(padding))
            }
        }
    }
}

@Composable
private fun navColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = Orange,
    selectedTextColor = Orange,
    indicatorColor = Orange.copy(alpha = 0.14f),
    unselectedIconColor = Muted,
    unselectedTextColor = Muted
)

@Composable
fun GarageScreen(modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("BMW XM GARAGE", color = Orange, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("Твой автомобиль", fontSize = 27.sp, fontWeight = FontWeight.Bold)
            }
            Box(Modifier.size(42.dp).clip(CircleShape).background(Orange.copy(alpha = .14f)), contentAlignment = Alignment.Center) {
                Text("XM", color = Orange, fontWeight = FontWeight.Black)
            }
        }
        HeroCarCard()
        Text("БЫСТРЫЙ ДОСТУП", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickTile("Модель", "BMW XM", Modifier.weight(1f))
            QuickTile("Поколение", "G09", Modifier.weight(1f))
        }
        QuickTile("Твой проект", "Оранжевый кузов · карбоновый обвес", Modifier.fillMaxWidth())
        Text("Добро пожаловать в гараж. Здесь соберём всё о твоём BMW XM.", color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
    }
}

@Composable
fun HeroCarCard() {
    Box(
        Modifier.fillMaxWidth().height(238.dp).clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF3B2117), Color(0xFF1C1D22), Color(0xFF111216))))
            .border(1.dp, Color.White.copy(alpha = .08f), RoundedCornerShape(26.dp))
            .padding(20.dp)
    ) {
        Column(Modifier.align(Alignment.TopStart)) {
            Text("THE POWER OF", color = Color.LightGray, fontSize = 10.sp, letterSpacing = 2.sp)
            Text("HYBRID M", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
        }
        // Stylized placeholder silhouette until the owner's actual car photo is added.
        Box(Modifier.align(Alignment.Center).fillMaxWidth().height(92.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxWidth(.82f).height(42.dp).clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(Color(0xFF8F3519), Orange, Color(0xFFB8441B)))))
            Box(Modifier.offset(x = (-65).dp, y = 23.dp).size(43.dp).clip(CircleShape).background(Color(0xFF111216)).border(5.dp, Color(0xFF777A80), CircleShape))
            Box(Modifier.offset(x = 65.dp, y = 23.dp).size(43.dp).clip(CircleShape).background(Color(0xFF111216)).border(5.dp, Color(0xFF777A80), CircleShape))
        }
        Column(Modifier.align(Alignment.BottomStart)) {
            Text("BMW XM", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Black)
            Text("Оранжевый проект · Renegade carbon style", color = Color(0xFFD4D4D4), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text("01", Modifier.align(Alignment.BottomEnd), color = Orange, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun QuickTile(title: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(18.dp)).background(Panel).border(1.dp, Color.White.copy(alpha = .06f), RoundedCornerShape(18.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(title, color = Muted, fontSize = 11.sp)
        Text(value, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun GalleryScreen(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Галерея", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("Место для фотографий твоего BMW XM.", color = Muted)
        Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(22.dp)).background(Panel), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = Orange, modifier = Modifier.size(42.dp))
                Text("Галерея пока пустая", fontWeight = FontWeight.SemiBold)
                Text("Следующим шагом добавим твои фото машины", color = Muted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun SpecsScreen(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Параметры", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("BMW XM · G09", color = Orange, fontWeight = FontWeight.SemiBold)
        SpecRow("Тип", "Plug-in hybrid SUV")
        SpecRow("Силовая установка", "V8 + электромотор")
        SpecRow("Привод", "M xDrive")
        SpecRow("Кузов проекта", "Оранжевый")
        SpecRow("Аэродинамика", "Карбоновый обвес")
        Text("Данные указаны как базовая информация о модели. Точную комплектацию твоего автомобиля добавим отдельно.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
    }
}

@Composable
fun SpecRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(Panel).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Muted, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}
