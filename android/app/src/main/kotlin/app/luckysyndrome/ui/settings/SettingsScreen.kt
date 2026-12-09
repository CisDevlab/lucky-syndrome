package app.luckysyndrome.ui.settings

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.luckysyndrome.AppContainer
import app.luckysyndrome.BuildConfig
import app.luckysyndrome.data.Channels
import app.luckysyndrome.data.settings.MotionLevel
import app.luckysyndrome.data.settings.RhythmPreset
import app.luckysyndrome.data.settings.UserSettings
import app.luckysyndrome.engine.ScheduleSettings
import app.luckysyndrome.ui.components.Chip
import app.luckysyndrome.ui.components.OutlineButton
import app.luckysyndrome.ui.components.PageTitle
import app.luckysyndrome.ui.components.SectionHeading
import app.luckysyndrome.ui.theme.LocalTheme
import app.luckysyndrome.ui.theme.Themes
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.ZoneId

class SettingsViewModel(private val c: AppContainer) : ViewModel() {
    val settings: StateFlow<UserSettings?> = c.settings.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun update(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch {
            val before = c.settings.current()
            c.settings.update(transform)
            if (c.settings.current().scheduleKey() != before.scheduleKey()) {
                // Only future, unmaterialised slots change; granted rewards and history stay as they are.
                c.fortune.replanFuture()
                c.cycle.run("settings")
            }
        }
    }

    fun sendTest() = viewModelScope.launch { c.notifier.postTest(c.settings.current()) }

    fun debugNextNow() = viewModelScope.launch {
        if (c.fortune.debugPullNextSlotToNow()) c.cycle.run("debug")
    }

    fun permissionChanged() = viewModelScope.launch { c.cycle.run("permission") }
}

@Composable
fun SettingsScreen(container: AppContainer, onBack: () -> Unit) {
    val vm: SettingsViewModel = viewModel(factory = viewModelFactory { initializer { SettingsViewModel(container) } })
    val state by vm.settings.collectAsStateWithLifecycle()
    val s = state ?: return
    val p = LocalTheme.current.palette
    val context = LocalContext.current
    var permissionTick by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) { permissionTick++; onPauseOrDispose { } }
    val canPost = remember(permissionTick) { container.notifier.canPost() }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        permissionTick++
        vm.permissionChanged()
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "‹ กลับ",
                color = p.accent,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clip(RoundedCornerShape(4.dp)).clickable(role = Role.Button, onClick = onBack).padding(vertical = 14.dp, horizontal = 4.dp),
            )
        }
        PageTitle("จังหวะแห่งโชค", "ธีม ความถี่ ช่วงเงียบ เสียง การเคลื่อนไหว และความเป็นส่วนตัวของการแจ้งเตือน")

        SectionHeading("ธีมของคุณ")
        Themes.all.forEach { t ->
            val selected = s.theme == t.id
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .border(1.dp, if (selected) p.accent else p.line, RoundedCornerShape(4.dp))
                    .clickable(role = Role.RadioButton) { vm.update { it.copy(theme = t.id) } }
                    .semantics(mergeDescendants = true) { }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(painterResource(t.art), null, contentScale = ContentScale.Crop, modifier = Modifier.size(width = 46.dp, height = 64.dp).clip(RoundedCornerShape(2.dp)))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(t.englishName, style = MaterialTheme.typography.labelSmall, color = p.muted)
                    Text(t.thaiName, style = MaterialTheme.typography.bodyLarge)
                    Text(t.tagline, style = MaterialTheme.typography.labelSmall, color = p.muted)
                }
                Text(if (selected) "✓" else "", color = p.accent, style = MaterialTheme.typography.titleMedium)
            }
        }
        Note("สลับธีมได้ทันที ยอดเงิน พร และพงศาวดารเดิมยังอยู่ครบ และไม่สร้างรางวัลใหม่")

        SectionHeading("เงินเข้าต่อวัน")
        ChipRow { ScheduleSettings.MONEY_CHOICES.forEach { n -> Chip("$n ครั้ง", s.moneyPerDay == n, { vm.update { it.copy(moneyPerDay = n) } }) } }
        ToggleRow("เงินเข้า", "แจ้งเงินเข้าท้องพระคลังตามจำนวนที่เลือก", s.moneyEnabled) { v -> vm.update { it.copy(moneyEnabled = v) } }
        ToggleRow("เรื่องเล่าประจำวัน", "มรดก ทรัพย์สิน และบทเรื่องราววันละหนึ่งเรื่อง", s.storyEnabled) { v -> vm.update { it.copy(storyEnabled = v) } }
        ToggleRow("พรประจำวัน", "พรสถานะหรือการคุ้มครองวันละหนึ่งครั้ง", s.blessingEnabled) { v -> vm.update { it.copy(blessingEnabled = v) } }

        SectionHeading("ช่วงรับพร")
        ChipRow { RhythmPreset.entries.forEach { r -> Chip("${r.thai} ${r.windowLabel}", s.rhythm == r, { vm.update { it.copy(rhythm = r) } }) } }
        Note("พักเงียบ ${s.rhythm.quietLabel} · เว้นห่างอย่างน้อย 45 นาที · ถ้าเครื่องหลับนาน จะรวมเป็นสรุปเดียว ไม่ยิงแจ้งเตือนรัว")

        SectionHeading("เขตเวลา")
        val device = ZoneId.systemDefault().id
        ChipRow {
            Chip(ScheduleSettings.DEFAULT_ZONE.id, s.zoneId == ScheduleSettings.DEFAULT_ZONE.id, { vm.update { it.copy(zoneId = ScheduleSettings.DEFAULT_ZONE.id) } })
            if (device != ScheduleSettings.DEFAULT_ZONE.id) Chip("ตามเครื่อง · $device", s.zoneId == device, { vm.update { it.copy(zoneId = device) } })
        }

        SectionHeading("เสียง การสั่น และการเคลื่อนไหว")
        ToggleRow("เสียงพิธีในแอป", "เสียงสังเคราะห์ต้นฉบับ เล่นเมื่อเปิดรับรางวัล", s.soundEnabled) { v -> vm.update { it.copy(soundEnabled = v) } }
        ToggleRow("การสั่นตอบรับ", "สั่นสั้นครั้งเดียวตามระดับรางวัล", s.hapticsEnabled) { v -> vm.update { it.copy(hapticsEnabled = v) } }
        ChipRow { MotionLevel.entries.forEach { m -> Chip(m.thai, s.motion == m, { vm.update { it.copy(motion = m) } }) } }

        SectionHeading("ความเป็นส่วนตัว")
        ToggleRow("แสดงจำนวนเงินบนหน้าจอล็อก", "ปิดไว้: หน้าจอล็อกแสดงเพียง “มีของขวัญใหม่ในเกม”", s.showAmountsOnLockScreen) { v -> vm.update { it.copy(showAmountsOnLockScreen = v) } }

        SectionHeading("การแจ้งเตือน")
        Note(
            if (canPost) "อนุญาตแล้ว · ช่องเงินเข้า ${if (container.notifier.channelEnabled(Channels.MONEY)) "เปิด" else "ปิด"} · " +
                "เรื่องเล่า ${if (container.notifier.channelEnabled(Channels.STORY)) "เปิด" else "ปิด"}"
            else "ยังไม่อนุญาต · ข่าวดียังบันทึกลงพงศาวดารตามปกติ",
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
            if (!canPost && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                OutlineButton("ขออนุญาตแจ้งเตือน", { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) })
            }
            OutlineButton("ตั้งค่าระบบ", {
                context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
            })
            OutlineButton("ส่งแจ้งเตือนทดสอบ", { vm.sendTest() })
            if (BuildConfig.DEBUG) OutlineButton("Debug · ข่าวดีถัดไปตอนนี้", { vm.debugNextNow() })
        }

        SectionHeading("เกี่ยวกับ")
        Note("Lucky Syndrome ${BuildConfig.VERSION_NAME} · เงิน ทรัพย์สิน และเหตุการณ์ทั้งหมดเป็นโลกจำลอง ไม่เกี่ยวกับธนาคาร การโอนเงิน หรือบัญชีจริง ข้อมูลเก็บในเครื่องนี้เท่านั้น")
        Spacer(Modifier.height(40.dp))
    }
}

@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) { content() }
}

@Composable
private fun Note(text: String) {
    Text(text, style = MaterialTheme.typography.labelSmall, color = LocalTheme.current.palette.muted, modifier = Modifier.padding(vertical = 6.dp))
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalTheme.current.palette
    var local by remember(checked) { mutableStateOf(checked) }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) { local = !local; onChange(local) }
            .semantics(mergeDescendants = true) { }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = p.muted)
        }
        Switch(
            checked = local,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(checkedTrackColor = p.accent, checkedThumbColor = p.onButton),
        )
    }
    LaunchedEffect(checked) { local = checked }
}
