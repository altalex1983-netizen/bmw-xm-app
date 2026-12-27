package ru.altalex.bmwxm

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.graphics.BitmapFactory
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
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
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var photos by remember { mutableStateOf(loadPhotos(context)) }
    MaterialTheme(colorScheme = darkColorScheme(primary = Orange, background = Night, surface = Panel, onBackground = Color.White, onSurface = Color.White)) {
        Scaffold(
            containerColor = Night,
            bottomBar = {
                NavigationBar(containerColor = Panel, contentColor = Color.White) {
                    NavigationBarItem(selectedTab == 0, { selectedTab = 0 }, icon = { Icon(Icons.Default.DirectionsCar, null) }, label = { Text("Авто") }, colors = navColors())
                    NavigationBarItem(selectedTab == 1, { selectedTab = 1 }, icon = { Icon(Icons.Default.PhotoLibrary, null) }, label = { Text("Фото") }, colors = navColors())
                    NavigationBarItem(selectedTab == 2, { selectedTab = 2 }, icon = { Icon(Icons.Default.Route, null) }, label = { Text("Маршрут") }, colors = navColors())
                    NavigationBarItem(selectedTab == 3, { selectedTab = 3 }, icon = { Icon(Icons.Default.Tune, null) }, label = { Text("Данные") }, colors = navColors())
                }
            }
        ) { padding ->
            when (selectedTab) {
                0 -> GarageScreen(Modifier.padding(padding), photos.size) { selectedTab = 1 }
                1 -> GalleryScreen(Modifier.padding(padding), photos, onAdd = { selected -> photos = (photos + selected).distinct(); savePhotos(context, photos) }, onDelete = { uri -> photos = photos.filterNot { it == uri }; savePhotos(context, photos) })
                2 -> RouteScreen(Modifier.padding(padding))
                else -> SpecsScreen(Modifier.padding(padding))
            }
        }
    }
}

private fun loadPhotos(context: Context): List<String> =
    context.getSharedPreferences("bmw_xm_garage", Context.MODE_PRIVATE).getStringSet("photos", emptySet()).orEmpty().toList()

private fun savePhotos(context: Context, photos: List<String>) {
    context.getSharedPreferences("bmw_xm_garage", Context.MODE_PRIVATE).edit().putStringSet("photos", photos.toSet()).apply()
}

@Composable
private fun navColors() = NavigationBarItemDefaults.colors(selectedIconColor = Orange, selectedTextColor = Orange, indicatorColor = Orange.copy(alpha = .14f), unselectedIconColor = Muted, unselectedTextColor = Muted)

@Composable
fun GarageScreen(modifier: Modifier = Modifier, photoCount: Int, openGallery: () -> Unit) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("BMW XM GARAGE", color = Orange, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("Твой автомобиль", fontSize = 27.sp, fontWeight = FontWeight.Bold)
            }
            Box(Modifier.size(46.dp).clip(CircleShape).background(Orange.copy(alpha = .14f)), contentAlignment = Alignment.Center) { Text("XM", color = Orange, fontWeight = FontWeight.Black) }
        }
        Box(Modifier.fillMaxWidth().height(225.dp).clip(RoundedCornerShape(26.dp)).background(Brush.linearGradient(listOf(Color(0xFF542817), Color(0xFF242027), Color(0xFF111216)))).padding(20.dp)) {
            Column(Modifier.align(Alignment.TopStart)) {
                Text("THE POWER OF", color = Color.LightGray, fontSize = 10.sp, letterSpacing = 2.sp)
                Text("HYBRID M", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
            }
            Column(Modifier.align(Alignment.BottomStart)) {
                Text("BMW XM", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
                Text("Оранжевый проект · Renegade carbon", color = Color(0xFFD4D4D4), fontSize = 12.sp)
                Text("А019АА777", color = Orange, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
        Text("ТВОЙ ГАРАЖ", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickTile("Модель", "BMW XM", Modifier.weight(1f))
            QuickTile("Поколение", "G09", Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Panel).clickable(onClick = openGallery).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.PhotoLibrary, null, tint = Orange, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Фотографии автомобиля", fontWeight = FontWeight.SemiBold)
                Text("$photoCount фото в галерее", color = Muted, fontSize = 12.sp)
            }
            Icon(Icons.Default.ArrowOutward, null, tint = Muted)
        }
        Text("Добавляй фотографии, открывай маршрут и храни информацию о своей XM в одном месте.", color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
    }
}

@Composable
fun QuickTile(title: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(Panel).border(1.dp, Color.White.copy(alpha = .06f), RoundedCornerShape(18.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(title, color = Muted, fontSize = 11.sp)
        Text(value, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun GalleryScreen(modifier: Modifier = Modifier, photos: List<String>, onAdd: (List<String>) -> Unit, onDelete: (String) -> Unit) {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(20)) { uris ->
        val accepted = uris.map { uri ->
            try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) { }
            uri.toString()
        }
        if (accepted.isNotEmpty()) onAdd(accepted)
    }
    Column(modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Галерея", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text("${photos.size} фотографий BMW XM", color = Muted, fontSize = 13.sp)
            }
            Button(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Color.Black), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Default.Add, null)
                Spacer(Modifier.width(5.dp))
                Text("Добавить", fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(18.dp))
        if (photos.isEmpty()) {
            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp)).background(Panel), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.FolderOpen, null, tint = Orange, modifier = Modifier.size(48.dp))
                    Text("Пока нет фотографий", fontWeight = FontWeight.SemiBold)
                    Text("Нажми «Добавить» и выбери фото\nиз галереи телефона", color = Muted, fontSize = 12.sp)
                }
            }
        } else {
            LazyVerticalGrid(columns = GridCells.Fixed(2), contentPadding = PaddingValues(bottom = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(photos, key = { it }) { uri -> PhotoTile(uri, onDelete = { onDelete(uri) }) }
            }
        }
    }
}

@Composable
private fun PhotoTile(uri: String, onDelete: () -> Unit) {
    val context = LocalContext.current
    val bitmap = remember(uri) {
        try { context.contentResolver.openInputStream(Uri.parse(uri))?.use { BitmapFactory.decodeStream(it)?.asImageBitmap() } }
        catch (_: Exception) { null }
    }
    Box(Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(16.dp)).background(Panel)) {
        if (bitmap != null) Image(bitmap, contentDescription = "Фото BMW XM", modifier = Modifier.fillMaxSize())
        else Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.PhotoLibrary, null, tint = Muted)
            Text("Фото недоступно", color = Muted, fontSize = 11.sp)
        }
        IconButton(onClick = onDelete, modifier = Modifier.align(Alignment.TopEnd).padding(5.dp).size(34.dp).background(Color.Black.copy(alpha = .65f), CircleShape)) {
            Icon(Icons.Default.Delete, "Удалить фото", tint = Color.White, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun RouteScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var destination by remember { mutableStateOf("") }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Маршрут", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("Построй маршрут и запусти навигацию в установленном навигационном приложении.", color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
        OutlinedTextField(value = destination, onValueChange = { destination = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Куда едем?") }, placeholder = { Text("Адрес или название места") }, singleLine = true, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Orange, focusedLabelColor = Orange, cursorColor = Orange))
        Button(onClick = {
            val uri = Uri.parse("google.navigation:q=" + Uri.encode(destination))
            val intent = Intent(Intent.ACTION_VIEW, uri).setPackage("com.google.android.apps.maps")
            try { context.startActivity(intent) }
            catch (_: Exception) { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/dir/?api=1&destination=" + Uri.encode(destination)))) }
        }, enabled = destination.isNotBlank(), modifier = Modifier.fillMaxWidth().height(54.dp), colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Color.Black), shape = RoundedCornerShape(15.dp)) {
            Icon(Icons.Default.Route, null)
            Spacer(Modifier.width(8.dp))
            Text("Запустить навигацию", fontWeight = FontWeight.Bold)
        }
        OutlinedButton(onClick = {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode("АЗС")))
            context.startActivity(intent)
        }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(15.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = Orange)) {
            Icon(Icons.Default.Map, null)
            Spacer(Modifier.width(8.dp))
            Text("Найти заправки рядом")
        }
        Text("Навигация использует Google Maps, если он установлен. Иначе откроется веб-карта.", color = Muted, fontSize = 12.sp)
    }
}

@Composable
fun SpecsScreen(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Данные автомобиля", fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("BMW XM · G09", color = Orange, fontWeight = FontWeight.SemiBold)
        SpecRow("Госномер", "А019АА777")
        SpecRow("Двигатель", "V8 + электромотор")
        SpecRow("Привод", "M xDrive")
        SpecRow("Цвет проекта", "Оранжевый")
        SpecRow("Обвес", "Карбоновый Renegade")
        Text("Здесь позже можно добавить VIN, комплектацию, обслуживание, расходы и напоминания. Точные данные пока не внесены.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
    }
}

@Composable
fun SpecRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(Panel).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Muted, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}
