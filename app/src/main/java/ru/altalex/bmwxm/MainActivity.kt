package ru.altalex.bmwxm

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZoneId

private val Night = Color(0xFF101114)
private val Panel = Color(0xFF1B1D22)
private val Orange = Color(0xFFFF6A1A)
private val Muted = Color(0xFF9A9DA5)
private const val PREFS = "bmw_xm_garage"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { BMWXMApp() }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: "BMW XM"
        val body = intent.getStringExtra("body") ?: "Напоминание по автомобилю"
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(NotificationChannel("bmw_reminders", "BMW XM напоминания", NotificationManager.IMPORTANCE_DEFAULT))
        val notification = if (Build.VERSION.SDK_INT >= 26) android.app.Notification.Builder(context, "bmw_reminders") else android.app.Notification.Builder(context)
        manager.notify((title + body).hashCode(), notification.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(title).setContentText(body).setAutoCancel(true).build())
    }
}

private data class GarageEntry(val id: String, val title: String, val date: String, val detail: String, val amount: String)
private data class Reminder(val id: Int, val title: String, val date: String)

@Composable
fun BMWXMApp() {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var photos by remember { mutableStateOf(loadStrings(context, "photos")) }
    var cover by remember { mutableStateOf(prefs(context).getString("cover", null)) }
    var morePage by remember { mutableStateOf("menu") }
    MaterialTheme(colorScheme = darkColorScheme(primary = Orange, background = Night, surface = Panel, onBackground = Color.White, onSurface = Color.White)) {
        Scaffold(containerColor = Night, bottomBar = {
            NavigationBar(containerColor = Panel) {
                val labels = listOf("Авто", "Фото", "Сервис", "Музыка", "Ещё")
                val icons = listOf(Icons.Default.DirectionsCar, Icons.Default.PhotoLibrary, Icons.Default.Build, Icons.Default.MusicNote, Icons.Default.GridView)
                labels.forEachIndexed { index, label ->
                    NavigationBarItem(selected = tab == index, onClick = { tab = index }, icon = { Icon(icons[index], null) }, label = { Text(label, fontSize = 10.sp) }, colors = navColors())
                }
            }
        }) { padding ->
            when (tab) {
                0 -> GarageScreen(Modifier.padding(padding), photos, cover, onGallery = { tab = 1 }, onReminders = { tab = 4; morePage = "reminders" })
                1 -> GalleryScreen(Modifier.padding(padding), photos, cover,
                    onAdd = { added -> photos = (photos + added).distinct(); saveStrings(context, "photos", photos) },
                    onDelete = { uri -> photos = photos.filterNot { it == uri }; saveStrings(context, "photos", photos); if (cover == uri) { cover = photos.firstOrNull(); prefs(context).edit().putString("cover", cover).apply() } },
                    onCover = { uri -> cover = uri; prefs(context).edit().putString("cover", uri).apply() })
                2 -> RecordsScreen(Modifier.padding(padding), "service")
                3 -> MusicScreen(Modifier.padding(padding))
                else -> MoreScreen(Modifier.padding(padding), morePage, onPage = { morePage = it })
            }
        }
    }
}

private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
private fun loadStrings(context: Context, key: String): List<String> = prefs(context).getStringSet(key, emptySet()).orEmpty().toList()
private fun saveStrings(context: Context, key: String, values: List<String>) { prefs(context).edit().putStringSet(key, values.toSet()).apply() }
private fun loadEntries(context: Context, key: String): List<GarageEntry> {
    val array = JSONArray(prefs(context).getString(key, "[]"))
    return (0 until array.length()).mapNotNull { i ->
        val o = array.optJSONObject(i) ?: return@mapNotNull null
        GarageEntry(o.optString("id"), o.optString("title"), o.optString("date"), o.optString("detail"), o.optString("amount"))
    }
}
private fun saveEntries(context: Context, key: String, entries: List<GarageEntry>) {
    val array = JSONArray()
    entries.forEach { e -> array.put(JSONObject().put("id", e.id).put("title", e.title).put("date", e.date).put("detail", e.detail).put("amount", e.amount)) }
    prefs(context).edit().putString(key, array.toString()).apply()
}
private fun loadReminders(context: Context): List<Reminder> {
    val array = JSONArray(prefs(context).getString("reminders", "[]"))
    return (0 until array.length()).mapNotNull { i ->
        val o = array.optJSONObject(i) ?: return@mapNotNull null
        Reminder(o.optInt("id"), o.optString("title"), o.optString("date"))
    }.sortedBy { it.date }
}
private fun saveReminders(context: Context, items: List<Reminder>) {
    val array = JSONArray()
    items.forEach { array.put(JSONObject().put("id", it.id).put("title", it.title).put("date", it.date)) }
    prefs(context).edit().putString("reminders", array.toString()).apply()
}
private fun scheduleReminder(context: Context, reminder: Reminder) {
    try {
        val time = LocalDate.parse(reminder.date).atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (time <= System.currentTimeMillis()) return
        val intent = Intent(context, ReminderReceiver::class.java).putExtra("title", "BMW XM: " + reminder.title).putExtra("body", "Запланировано на " + reminder.date)
        val pi = PendingIntent.getBroadcast(context, reminder.id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pi)
    } catch (_: Exception) { }
}

@Composable
private fun navColors() = NavigationBarItemDefaults.colors(selectedIconColor = Orange, selectedTextColor = Orange, indicatorColor = Orange.copy(alpha = .14f), unselectedIconColor = Muted, unselectedTextColor = Muted)

@Composable
fun GarageScreen(modifier: Modifier, photos: List<String>, cover: String?, onGallery: () -> Unit, onReminders: () -> Unit) {
    val context = LocalContext.current
    val reminders = remember { mutableStateOf(loadReminders(context)) }
    val heroUri = cover ?: photos.firstOrNull()
    val hero = remember(heroUri) {
        try { heroUri?.let { context.contentResolver.openInputStream(Uri.parse(it))?.use { stream -> BitmapFactory.decodeStream(stream)?.asImageBitmap() } } }
        catch (_: Exception) { null }
    }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("BMW XM GARAGE", color = Orange, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("Твой автомобиль", fontSize = 27.sp, fontWeight = FontWeight.Bold)
            }
            Box(Modifier.size(48.dp).clip(CircleShape).background(Orange.copy(alpha = .16f)), contentAlignment = Alignment.Center) { Text("XM", color = Orange, fontWeight = FontWeight.Black) }
        }
        Box(Modifier.fillMaxWidth().height(245.dp).clip(RoundedCornerShape(24.dp)).background(Brush.linearGradient(listOf(Color(0xFF542817), Color(0xFF242027), Color(0xFF111216))))) {
            if (hero != null) Image(hero, "Твоя BMW XM", Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .82f)), startY = 100f)))
            Column(Modifier.align(Alignment.BottomStart).padding(18.dp)) {
                Text("BMW XM", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black)
                Text("Оранжевый проект · Renegade carbon", color = Color.White, fontSize = 12.sp)
                Text("А019АА777", color = Orange, fontWeight = FontWeight.Bold)
            }
            if (hero == null) Text("Добавь фото своей XM в разделе «Фото»", color = Color.White, modifier = Modifier.align(Alignment.Center).padding(20.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickTile("Модель", "BMW XM", Modifier.weight(1f))
            QuickTile("Поколение", "G09", Modifier.weight(1f))
            QuickTile("Фото", photos.size.toString(), Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Panel).clickable(onClick = onGallery).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.PhotoLibrary, null, tint = Orange); Spacer(Modifier.width(10.dp))
            Text("Открыть фотогалерею", Modifier.weight(1f), fontWeight = FontWeight.SemiBold); Icon(Icons.Default.ChevronRight, null, tint = Muted)
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Panel).clickable(onClick = onReminders).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.NotificationsActive, null, tint = Orange); Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) { Text("Напоминания", fontWeight = FontWeight.SemiBold); Text(reminders.value.size.toString() + " запланировано", color = Muted, fontSize = 12.sp) }
            Icon(Icons.Default.ChevronRight, null, tint = Muted)
        }
        Text("Гараж, обслуживание, расходы, музыка и поездки — всё в одном приложении.", color = Muted, fontSize = 13.sp)
    }
}

@Composable
fun QuickTile(title: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(Panel).border(1.dp, Color.White.copy(alpha = .06f), RoundedCornerShape(16.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, color = Muted, fontSize = 11.sp); Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun GalleryScreen(modifier: Modifier, photos: List<String>, cover: String?, onAdd: (List<String>) -> Unit, onDelete: (String) -> Unit, onCover: (String) -> Unit) {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(30)) { uris ->
        val selected = uris.map { uri -> try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) { }; uri.toString() }
        if (selected.isNotEmpty()) onAdd(selected)
    }
    Column(modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text("Фотографии", fontSize = 26.sp, fontWeight = FontWeight.Bold); Text(photos.size.toString() + " фото", color = Muted, fontSize = 12.sp) }
            Button(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Color.Black)) { Icon(Icons.Default.Add, null); Text("Добавить") }
        }
        Spacer(Modifier.height(14.dp))
        if (photos.isEmpty()) Box(Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)).background(Panel), contentAlignment = Alignment.Center) { Text("Нажми «Добавить» и выбери фото XM", color = Muted) }
        else LazyVerticalGrid(columns = GridCells.Fixed(2), contentPadding = PaddingValues(bottom = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            gridItems(photos, key = { it }) { uri ->
                val bitmap = remember(uri) { try { context.contentResolver.openInputStream(Uri.parse(uri))?.use { BitmapFactory.decodeStream(it)?.asImageBitmap() } } catch (_: Exception) { null } }
                Column(Modifier.clip(RoundedCornerShape(15.dp)).background(Panel)) {
                    Box(Modifier.fillMaxWidth().height(150.dp)) {
                        if (bitmap != null) Image(bitmap, "Фото BMW XM", Modifier.fillMaxSize())
                        IconButton(onClick = { onDelete(uri) }, modifier = Modifier.align(Alignment.TopEnd).background(Color.Black.copy(alpha = .6f), CircleShape)) { Icon(Icons.Default.Delete, "Удалить", tint = Color.White) }
                    }
                    Text(if (uri == cover) "Главное фото" else "На главный экран", color = if (uri == cover) Orange else Color.White, fontSize = 11.sp, modifier = Modifier.fillMaxWidth().clickable { onCover(uri) }.padding(9.dp))
                }
            }
        }
    }
}

@Composable
fun RecordsScreen(modifier: Modifier, kind: String) {
    val context = LocalContext.current
    val key = if (kind == "service") "service_entries" else "expense_entries"
    var entries by remember { mutableStateOf(loadEntries(context, key)) }
    var title by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var detail by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    val service = kind == "service"
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(if (service) "Обслуживание" else "Расходы", fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text(if (service) "История работ и ТО твоей BMW XM" else "Учёт затрат на автомобиль", color = Muted, fontSize = 13.sp)
        OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text(if (service) "Работа / обслуживание" else "На что потрачено") }, singleLine = true)
        OutlinedTextField(date, { date = it }, Modifier.fillMaxWidth(), label = { Text("Дата (ГГГГ-ММ-ДД)") }, singleLine = true)
        OutlinedTextField(detail, { detail = it }, Modifier.fillMaxWidth(), label = { Text(if (service) "Пробег, км / комментарий" else "Комментарий / пробег") }, singleLine = true)
        OutlinedTextField(amount, { amount = it }, Modifier.fillMaxWidth(), label = { Text("Сумма, ₽ (если есть)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
        Button(onClick = {
            if (title.isNotBlank()) {
                entries = listOf(GarageEntry(System.currentTimeMillis().toString(), title.trim(), date.trim(), detail.trim(), amount.trim())) + entries
                saveEntries(context, key, entries); title = ""; detail = ""; amount = ""
            }
        }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Color.Black)) { Icon(Icons.Default.Add, null); Text(if (service) "Добавить запись ТО" else "Добавить расход") }
        if (!service) {
            val total = entries.sumOf { it.amount.replace(",", ".").toDoubleOrNull() ?: 0.0 }
            Text("Всего учтено: " + "%.2f".format(total) + " ₽", color = Orange, fontWeight = FontWeight.Bold)
        }
        HorizontalDivider(color = Panel)
        if (entries.isEmpty()) Text(if (service) "Записей пока нет. Добавь первое обслуживание." else "Расходов пока нет. Добавь первую покупку или заправку.", color = Muted)
        entries.forEach { entry ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(Panel).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(entry.title, fontWeight = FontWeight.SemiBold)
                    Text(entry.date + " · " + entry.detail, color = Muted, fontSize = 12.sp)
                    if (entry.amount.isNotBlank()) Text(entry.amount + " ₽", color = Orange, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = { entries = entries.filterNot { it.id == entry.id }; saveEntries(context, key, entries) }) { Icon(Icons.Default.Delete, "Удалить", tint = Muted) }
            }
        }
    }
}

@Composable
fun ReminderScreen(modifier: Modifier) {
    val context = LocalContext.current
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    var reminders by remember { mutableStateOf(loadReminders(context)) }
    var title by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now().plusDays(7).toString()) }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Напоминания", fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("Например: замена масла, страховка, шины или ТО. Уведомление придёт в выбранную дату утром.", color = Muted, fontSize = 13.sp)
        OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("О чём напомнить?") }, singleLine = true)
        OutlinedTextField(date, { date = it }, Modifier.fillMaxWidth(), label = { Text("Дата (ГГГГ-ММ-ДД)") }, singleLine = true)
        Button(onClick = {
            if (title.isNotBlank()) try {
                LocalDate.parse(date)
                val reminder = Reminder((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), title.trim(), date)
                reminders = (reminders + reminder).sortedBy { it.date }; saveReminders(context, reminders); if (Build.VERSION.SDK_INT >= 33) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS); scheduleReminder(context, reminder); title = ""
            } catch (_: Exception) { }
        }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Color.Black)) { Icon(Icons.Default.NotificationsActive, null); Text("Создать напоминание") }
        reminders.forEach { reminder ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(Panel).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Event, null, tint = Orange); Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) { Text(reminder.title, fontWeight = FontWeight.SemiBold); Text(reminder.date, color = Muted, fontSize = 12.sp) }
                IconButton(onClick = { reminders = reminders.filterNot { it.id == reminder.id }; saveReminders(context, reminders) }) { Icon(Icons.Default.Delete, "Удалить", tint = Muted) }
            }
        }
    }
}

@Composable
fun MusicScreen(modifier: Modifier) {
    val context = LocalContext.current
    var tracks by remember { mutableStateOf(loadStrings(context, "music_tracks")) }
    var playlists by remember { mutableStateOf(loadPlaylists(context)) }
    var selectedPlaylist by remember { mutableStateOf("Все треки") }
    var playlistName by remember { mutableStateOf("") }
    var current by remember { mutableStateOf<String?>(null) }
    var playing by remember { mutableStateOf(false) }
    val player = remember { MediaPlayer() }
    DisposableEffect(Unit) { onDispose { try { player.stop(); player.release() } catch (_: Exception) { } } }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        val added = uris.map { uri -> try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) { }; uri.toString() }
        if (added.isNotEmpty()) {
            tracks = (tracks + added).distinct(); saveStrings(context, "music_tracks", tracks)
            if (selectedPlaylist != "Все треки") { playlists = playlists + (selectedPlaylist to (playlists[selectedPlaylist].orEmpty() + added).distinct()); savePlaylists(context, playlists) }
        }
    }
    val visibleTracks = if (selectedPlaylist == "Все треки") tracks else playlists[selectedPlaylist].orEmpty().filter { it in tracks }
    fun play(uri: String) {
        try {
            player.reset(); player.setDataSource(context, Uri.parse(uri))
            player.setOnPreparedListener { it.start(); current = uri; playing = true }
            player.setOnCompletionListener { playing = false }
            player.prepareAsync()
        } catch (_: Exception) { playing = false }
    }
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text("Музыка", fontSize = 27.sp, fontWeight = FontWeight.Bold); Text("Твой плеер в BMW XM", color = Muted, fontSize = 12.sp) }
            Button(onClick = { picker.launch(arrayOf("audio/*")) }, colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Color.Black)) { Icon(Icons.Default.Add, null); Text("Треки") }
        }
        OutlinedTextField(playlistName, { playlistName = it }, Modifier.fillMaxWidth(), label = { Text("Название нового плейлиста") }, singleLine = true)
        Button(onClick = {
            if (playlistName.isNotBlank() && playlistName !in playlists) { playlists = playlists + (playlistName.trim() to emptyList()); savePlaylists(context, playlists); selectedPlaylist = playlistName.trim(); playlistName = "" }
        }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.outlinedButtonColors(contentColor = Orange)) { Icon(Icons.Default.QueueMusic, null); Text("Создать плейлист") }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selectedPlaylist == "Все треки", { selectedPlaylist = "Все треки" }, label = { Text("Все треки") })
            playlists.keys.forEach { name -> FilterChip(selectedPlaylist == name, { selectedPlaylist = name }, label = { Text(name) }) }
        }
        if (visibleTracks.isEmpty()) Text("Пока пусто. Добавь аудиофайлы с телефона — MP3, M4A и другие форматы.", color = Muted)
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(visibleTracks) { uri ->
                val name = Uri.parse(uri).lastPathSegment?.substringAfterLast('/') ?: "Аудиозапись"
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(Panel).clickable { play(uri) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (current == uri && playing) Icons.Default.PauseCircle else Icons.Default.PlayCircle, null, tint = Orange, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.width(10.dp)); Text(name, Modifier.weight(1f), maxLines = 1, fontSize = 12.sp)
                    if (selectedPlaylist != "Все треки") IconButton(onClick = { playlists = playlists + (selectedPlaylist to playlists[selectedPlaylist].orEmpty().filterNot { it == uri }); savePlaylists(context, playlists) }) { Icon(Icons.Default.RemoveCircleOutline, "Убрать из плейлиста", tint = Muted) }
                }
            }
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Panel).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.GraphicEq, null, tint = Orange, modifier = Modifier.size(28.dp)); Spacer(Modifier.width(10.dp))
            Text(current?.let { Uri.parse(it).lastPathSegment?.substringAfterLast('/') ?: "Сейчас играет" } ?: "Ничего не играет", Modifier.weight(1f), maxLines = 1, fontSize = 12.sp)
            IconButton(onClick = { if (playing) { player.pause(); playing = false } else if (current != null) { player.start(); playing = true } }) { Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Orange) }
            IconButton(onClick = { try { player.stop() } catch (_: Exception) { }; playing = false; current = null }) { Icon(Icons.Default.Stop, null, tint = Muted) }
        }
    }
}

private fun loadPlaylists(context: Context): Map<String, List<String>> {
    val json = JSONObject(prefs(context).getString("playlists", "{}"))
    val result = mutableMapOf<String, List<String>>()
    json.keys().forEach { key -> val arr = json.optJSONArray(key) ?: JSONArray(); result[key] = (0 until arr.length()).map { arr.optString(it) } }
    return result
}
private fun savePlaylists(context: Context, playlists: Map<String, List<String>>) {
    val json = JSONObject(); playlists.forEach { (name, tracks) -> json.put(name, JSONArray(tracks)) }
    prefs(context).edit().putString("playlists", json.toString()).apply()
}

@Composable
fun MoreScreen(modifier: Modifier, page: String, onPage: (String) -> Unit) {
    when (page) {
        "routes" -> RouteScreen(modifier)
        "expenses" -> RecordsScreen(modifier, "expense")
        "reminders" -> ReminderScreen(modifier)
        "data" -> SpecsScreen(modifier)
        else -> Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Ещё", fontSize = 27.sp, fontWeight = FontWeight.Bold)
            MoreTile("Маршрут и заправки", "Навигация до адреса, поиск АЗС", Icons.Default.Route) { onPage("routes") }
            MoreTile("Расходы", "Заправки, запчасти, мойка и другое", Icons.Default.Payments) { onPage("expenses") }
            MoreTile("Напоминания", "ТО, страховка, шины и даты", Icons.Default.NotificationsActive) { onPage("reminders") }
            MoreTile("Данные автомобиля", "BMW XM · G09 · Renegade carbon", Icons.Default.DirectionsCar) { onPage("data") }
        }
    }
}
@Composable
private fun MoreTile(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Panel).clickable(onClick = onClick).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = Orange, modifier = Modifier.size(28.dp)); Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) { Text(title, fontWeight = FontWeight.SemiBold); Text(subtitle, color = Muted, fontSize = 12.sp) }
        Icon(Icons.Default.ChevronRight, null, tint = Muted)
    }
}
@Composable
fun RouteScreen(modifier: Modifier) {
    val context = LocalContext.current
    var destination by remember { mutableStateOf("") }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Маршрут", fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("Введи адрес и открой навигацию в Google Maps или браузере.", color = Muted, fontSize = 13.sp)
        OutlinedTextField(destination, { destination = it }, Modifier.fillMaxWidth(), label = { Text("Куда едем?") }, singleLine = true)
        Button(onClick = {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=" + Uri.encode(destination))).setPackage("com.google.android.apps.maps")
            try { context.startActivity(intent) } catch (_: Exception) { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/dir/?api=1&destination=" + Uri.encode(destination)))) }
        }, enabled = destination.isNotBlank(), modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Color.Black)) { Icon(Icons.Default.Navigation, null); Text("Запустить навигацию") }
        OutlinedButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode("АЗС")))) }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.LocalGasStation, null); Text("Найти заправки рядом") }
    }
}
@Composable
fun SpecsScreen(modifier: Modifier) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Данные автомобиля", fontSize = 27.sp, fontWeight = FontWeight.Bold)
        SpecRow("Модель", "BMW XM · G09"); SpecRow("Госномер", "А019АА777")
        SpecRow("Двигатель", "V8 + электромотор"); SpecRow("Привод", "M xDrive")
        SpecRow("Цвет проекта", "Оранжевый"); SpecRow("Обвес", "Карбоновый Renegade")
    }
}
@Composable
fun SpecRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Panel).padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Muted, modifier = Modifier.weight(1f), fontSize = 13.sp); Text(value, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
    }
}
