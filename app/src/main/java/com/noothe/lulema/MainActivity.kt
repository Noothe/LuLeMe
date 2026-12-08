package com.noothe.lulema

import android.os.Bundle
import android.graphics.BitmapFactory
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()
        setContent { LuLeMaTheme { JournalApp() } }
    }
}

private val Light = lightColorScheme(primary = Color(0xFF285641), onPrimary = Color.White, primaryContainer = Color(0xFFDCE9D8), onPrimaryContainer = Color(0xFF173D2C), secondary = Color(0xFF566650), secondaryContainer = Color(0xFFE0E9DA), background = Color(0xFFF5F8F3), surface = Color(0xFFF5F8F3), surfaceVariant = Color(0xFFE0E7DB))
private val Dark = darkColorScheme(primary = Color(0xFFACD1B6), onPrimary = Color(0xFF123823), primaryContainer = Color(0xFF284F3B), onPrimaryContainer = Color(0xFFD3ECDD), secondary = Color(0xFFBCCBB5), secondaryContainer = Color(0xFF394B38), background = Color(0xFF111A14), surface = Color(0xFF111A14), surfaceVariant = Color(0xFF39483D))
@Composable private fun LuLeMaTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun JournalApp(vm: JournalViewModel = viewModel()) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var pendingId by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteId by rememberSaveable { mutableStateOf<String?>(null) }
    var clearDialog by rememberSaveable { mutableStateOf(false) }
    val labels = listOf("记录", "统计", "我的")
    val icons = listOf(Icons.Filled.Home, Icons.Filled.DateRange, Icons.Filled.Person)
    Scaffold(
        topBar = { CenterAlignedTopAppBar(title = { Text(if (tab == 0) "鹿了吗" else if (tab == 1) "记录统计" else "个人中心", fontWeight = FontWeight.SemiBold) }, navigationIcon = { if (tab == 0) Image(painterResource(R.drawable.deer_mark), null, Modifier.padding(start = 10.dp).size(44.dp)) }) },
        bottomBar = { NavigationBar { labels.forEachIndexed { index, label -> NavigationBarItem(selected = tab == index, onClick = { tab = index }, icon = { Icon(icons[index], contentDescription = null) }, label = { Text(label) }) } } }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            val content = Modifier.widthIn(max = 600.dp).fillMaxWidth()
            when (tab) {
                0 -> HomePage(content, vm, onAdd = { pendingId = vm.add() }, onEdit = { pendingId = it }, onDelete = { deleteId = it })
                1 -> StatsPage(content, vm.entries, vm.profile)
                2 -> ProfilePage(content, vm, onClear = { clearDialog = true })
            }
        }
    }
    pendingId?.let { id -> vm.entries.firstOrNull { it.id == id }?.let { entry ->
        key(id) { ReflectionDialog(entry, onDismiss = { pendingId = null }, onSave = { mood, note -> if (vm.update(id, mood, note)) pendingId = null }) }
    } }
    deleteId?.let { id -> AlertDialog(onDismissRequest = { deleteId = null }, title = { Text("删除这次记录？") }, text = { Text("本次记录及其感受将永久删除。") }, confirmButton = { TextButton(onClick = { if (vm.delete(id)) deleteId = null }) { Text("删除") } }, dismissButton = { TextButton(onClick = { deleteId = null }) { Text("取消") } }) }
    if (clearDialog) AlertDialog(onDismissRequest = { clearDialog = false }, title = { Text("清除全部记录？") }, text = { Text("所有次数和感受将被永久删除，头像、用户名和目标保留。") }, confirmButton = { TextButton(onClick = { if (vm.clear()) clearDialog = false }) { Text("清除全部") } }, dismissButton = { TextButton(onClick = { clearDialog = false }) { Text("取消") } })
    vm.error?.let { message -> AlertDialog(onDismissRequest = vm::dismissError, title = { Text("提示") }, text = { Text(message) }, confirmButton = { TextButton(onClick = vm::dismissError) { Text("确定") } }) }
}

@Composable private fun HomePage(modifier: Modifier, vm: JournalViewModel, onAdd: () -> Unit, onEdit: (String) -> Unit, onDelete: (String) -> Unit) {
    val now = LocalDate.now()
    val today = filterEntries(vm.entries, Period.DAY, now).size
    val month = filterEntries(vm.entries, Period.MONTH, now).size
    LazyColumn(modifier, contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(24.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${now.monthValue}月${now.dayOfMonth}日 · 今日记录", style = MaterialTheme.typography.labelLarge)
                    Text("$today", style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Bold)
                    Text("次", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(6.dp))
                    Button(onClick = onAdd, enabled = !vm.readOnly, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Icon(Icons.Filled.Add, null); Spacer(Modifier.width(8.dp)); Text("记录一次") }
                    Text("记录后可选填感受，也可以跳过。", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) { MetricCard("本月", "$month 次", Modifier.weight(1f)); MetricCard("累计", "${vm.entries.size} 次", Modifier.weight(1f)) } }
        item { Text("历史记录", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
        if (vm.entries.isEmpty()) item { OutlinedCard(Modifier.fillMaxWidth()) { Text("还没有记录。按自己的需要开始即可。", Modifier.padding(18.dp), style = MaterialTheme.typography.bodyMedium) } }
        items(vm.entries, key = { it.id }) { e -> EntryCard(e, vm.readOnly, onEdit, onDelete) }
    }
}

@Composable private fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    OutlinedCard(modifier) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { Text(label, style = MaterialTheme.typography.labelLarge); Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold) } }
}

@Composable private fun EntryCard(e: Entry, readOnly: Boolean, onEdit: (String) -> Unit, onDelete: (String) -> Unit) {
    val stamp = Instant.ofEpochMilli(e.time).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm"))
    OutlinedCard(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(stamp, style = MaterialTheme.typography.titleSmall)
                Text(e.mood.ifBlank { "未填写感受" }, style = MaterialTheme.typography.bodyMedium)
                if (e.note.isNotBlank()) Text(e.note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { onEdit(e.id) }, enabled = !readOnly) { Icon(Icons.Filled.Edit, "编辑感受") }
            IconButton(onClick = { onDelete(e.id) }, enabled = !readOnly) { Icon(Icons.Filled.Delete, "删除记录") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable private fun ReflectionDialog(e: Entry, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var mood by rememberSaveable { mutableStateOf(e.mood) }
    var note by rememberSaveable { mutableStateOf(e.note) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("记录一下鹿后感") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("此刻感觉如何？选填，不影响次数记录。")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("放松", "愉悦", "平静", "疲惫", "焦虑", "其他").forEach { item -> FilterChip(selected = mood == item, onClick = { mood = if (mood == item) "" else item }, label = { Text(item) }) } }
            OutlinedTextField(value = note, onValueChange = { if (it.length <= 500) note = it }, label = { Text("想记录的话（可选）") }, supportingText = { Text("${note.length}/500") }, minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth())
        }
    }, confirmButton = { TextButton(onClick = { onSave(mood, note) }) { Text("保存感受") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("跳过") } })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun StatsPage(modifier: Modifier, entries: List<Entry>, profile: Profile) {
    var periodName by rememberSaveable { mutableStateOf(Period.MONTH.name) }
    var dateString by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    val period = Period.valueOf(periodName)
    val date = LocalDate.parse(dateString)
    val now = LocalDate.now()
    fun shift(n: Long): LocalDate = when (period) { Period.DAY -> date.plusDays(n); Period.MONTH -> date.plusMonths(n); Period.YEAR -> date.plusYears(n) }
    fun label(d: LocalDate) = d.format(DateTimeFormatter.ofPattern(when (period) { Period.DAY -> "yyyy年M月d日"; Period.MONTH -> "yyyy年M月"; Period.YEAR -> "yyyy年" }))
    val count = filterEntries(entries, period, date).size
    val complete = when (period) { Period.DAY -> date.isBefore(now); Period.MONTH -> date.withDayOfMonth(1).isBefore(now.withDayOfMonth(1)); Period.YEAR -> date.year < now.year }
    val previous = if (complete) filterEntries(entries, period, shift(-1)).size else null
    val series = buckets(entries, period, date)
    val max = series.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
    val nextEnabled = when (period) { Period.DAY -> date.isBefore(now); Period.MONTH -> date.withDayOfMonth(1).isBefore(now.withDayOfMonth(1)); Period.YEAR -> date.year < now.year }
    LazyColumn(modifier, contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) { Period.entries.forEachIndexed { i, p -> SegmentedButton(selected = period == p, onClick = { periodName = p.name }, shape = SegmentedButtonDefaults.itemShape(i, Period.entries.size)) { Text(p.title) } } } }
        item { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { IconButton(onClick = { dateString = shift(-1).toString() }) { Icon(Icons.Filled.ArrowBack, "上一${period.title}") }; TextButton(onClick = { dateString = now.toString() }) { Text(label(date), style = MaterialTheme.typography.titleMedium) }; IconButton(enabled = nextEnabled, onClick = { dateString = shift(1).toString() }) { Icon(Icons.Filled.ArrowForward, "下一${period.title}") } } }
        item { Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) { Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Text("所选时段 · 记录次数"); Text("$count 次", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold); if (previous != null) Text("上一完整时段：$previous 次"); if (period == Period.MONTH && profile.monthlyLimit > 0) { Text("自设月上限：${profile.monthlyLimit} 次"); LinearProgressIndicator(progress = { (count.toFloat() / profile.monthlyLimit).coerceIn(0f,1f) }, modifier = Modifier.fillMaxWidth()) } } } }
        item { OutlinedCard(Modifier.fillMaxWidth()) { Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Text("针对性评价", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold); Text(feedback(count, previous, period, profile.monthlyLimit)); Text("基于记录次数的固定语句，不是健康诊断。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } } }
        item { Text(when (period) { Period.DAY -> "分时记录（每4小时）"; Period.MONTH -> "每日记录"; Period.YEAR -> "每月记录" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
        items(series) { bucket -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { Text(bucket.label, modifier = Modifier.width(82.dp), style = MaterialTheme.typography.bodySmall); LinearProgressIndicator(progress = { bucket.count.toFloat()/max }, modifier = Modifier.weight(1f).height(10.dp)); Text("${bucket.count}次", modifier = Modifier.width(52.dp), style = MaterialTheme.typography.bodyMedium) } }
    }
}

@Composable private fun ProfilePage(modifier: Modifier, vm: JournalViewModel, onClear: () -> Unit) {
    val profile = vm.profile
    var name by rememberSaveable(profile.name) { mutableStateOf(profile.name) }
    var goal by rememberSaveable(profile.monthlyLimit) { mutableStateOf(if (profile.monthlyLimit == 0) "" else profile.monthlyLimit.toString()) }
    var saved by rememberSaveable { mutableStateOf(false) }
    val image = remember(profile.avatarVersion) { if (profile.avatarVersion == 0L) null else BitmapFactory.decodeFile(vm.avatarFile.absolutePath)?.asImageBitmap() }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let(vm::changeAvatar) }
    val valid = goal.isBlank() || (goal.toIntOrNull()?.let { it in 0..999 } == true)
    LazyColumn(modifier, contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(24.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) { Box(Modifier.size(96.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) { if (image != null) Image(image, "头像", Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else Image(painterResource(R.drawable.deer_mark), "默认头像", Modifier.size(88.dp)) }; Text(profile.name, style = MaterialTheme.typography.titleLarge); Row { TextButton(enabled = !vm.readOnly, onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text("更换头像") }; if (image != null) TextButton(enabled = !vm.readOnly, onClick = vm::resetAvatar) { Text("恢复默认") } } } } }
        item { Text("个人设置", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
        item { OutlinedTextField(value = name, onValueChange = { if (it.length <= 30) { name = it; saved = false } }, label = { Text("用户名") }, singleLine = true, enabled = !vm.readOnly, modifier = Modifier.fillMaxWidth()) }
        item { OutlinedTextField(value = goal, onValueChange = { if (it.length <= 3 && it.all(Char::isDigit)) { goal = it; saved = false } }, label = { Text("每月次数上限（可选）") }, supportingText = { Text("留空或设为 0 表示不设目标，最多 999 次。") }, isError = !valid, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, enabled = !vm.readOnly, modifier = Modifier.fillMaxWidth()) }
        item { Button(onClick = { saved = vm.updateProfile(name, goal.toIntOrNull() ?: 0) }, enabled = valid && !vm.readOnly, modifier = Modifier.fillMaxWidth()) { Text(if (saved) "已保存" else "保存设置") } }
        item { HorizontalDivider(); Spacer(Modifier.height(12.dp)); Text("隐私与数据", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
        item { Text("记录和头像仅保存在本设备的应用私有目录，不上传、无广告、无需联网。应用已启用截屏保护并关闭系统备份。卸载或清除应用数据后无法恢复记录。", style = MaterialTheme.typography.bodyMedium) }
        item { OutlinedButton(onClick = onClear, enabled = vm.entries.isNotEmpty() && !vm.readOnly, modifier = Modifier.fillMaxWidth()) { Text("清除全部记录", color = MaterialTheme.colorScheme.error) } }
        item { Text("鹿了吗 · 1.0.0", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}
