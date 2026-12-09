package app.luckysyndrome.ui.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.luckysyndrome.AppContainer
import app.luckysyndrome.R
import app.luckysyndrome.data.settings.RhythmPreset
import app.luckysyndrome.engine.ScheduleSettings
import app.luckysyndrome.ui.components.Chip
import app.luckysyndrome.ui.components.GoldButton
import app.luckysyndrome.ui.components.Icon48
import app.luckysyndrome.ui.theme.LocalTheme
import app.luckysyndrome.ui.theme.LuckyFonts
import kotlinx.coroutines.launch
import java.time.Instant

/**
 * ปฐมบท: nickname → rhythm and frequency → in-app notification preview → only then the OS permission prompt.
 * Declining still finishes onboarding; news keeps arriving in the chronicle.
 */
@Composable
fun OnboardingScreen(container: AppContainer) {
    val p = LocalTheme.current.palette
    val focus = LocalFocusManager.current
    var step by rememberSaveable { mutableIntStateOf(0) }
    var nickname by rememberSaveable { mutableStateOf("") }
    var rhythm by rememberSaveable { mutableStateOf(RhythmPreset.STANDARD) }
    var money by rememberSaveable { mutableIntStateOf(6) }

    // App scope: completing onboarding swaps this screen out, which would cancel a composition scope mid-way.
    fun finish() = container.scope.launch {
        val s = container.settings.current()
        container.settings.completeOnboarding(nickname, rhythm, money, s.schedule().logicalDate(Instant.now()))
        container.cycle.run("onboarding")
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { finish() }

    Column(
        Modifier.fillMaxSize().background(p.background).verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding(),
    ) {
        Box(Modifier.fillMaxWidth().height(if (step == 0) 380.dp else 220.dp)) {
            Image(painterResource(LocalTheme.current.art), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x99100D0A), Color.Transparent, p.background))))
            Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("ปฐมบท · ${step + 1}/3", style = MaterialTheme.typography.labelSmall, color = p.chosen)
                if (step == 0) Text("777", fontFamily = LuckyFonts.numerals, fontSize = 80.sp, color = p.number)
            }
        }
        Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
            when (step) {
                0 -> {
                    Text("ระบบมหาโชคเลือกคุณแล้ว", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "คุณได้รับโชคระดับ 777 ตั้งแต่วันแรก เหล่าเทพจะส่งเงิน พร และเรื่องราวในโลกจำลองมาถึงคุณตลอดวัน " +
                            "ทุกยอดเป็นเรื่องแต่ง ไม่เกี่ยวกับธนาคารหรือเงินจริง",
                        style = MaterialTheme.typography.bodyLarge,
                        color = p.muted,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                    OutlinedTextField(
                        value = nickname,
                        onValueChange = { nickname = it.take(24) },
                        label = { Text("ชื่อเล่นที่เหล่าเทพจะเรียกคุณ") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = p.accent, unfocusedBorderColor = p.line, cursorColor = p.accent),
                    )
                    Spacer(Modifier.height(20.dp))
                    GoldButton("รับระบบมหาโชค", { focus.clearFocus(); step = 1 })
                }
                1 -> {
                    Text("จังหวะแห่งโชค", style = MaterialTheme.typography.headlineMedium)
                    Text("เลือกช่วงที่อยากรับข่าวดี นอกช่วงนี้คือเวลาพักเงียบ", style = MaterialTheme.typography.bodyLarge, color = p.muted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 12.dp)) {
                        RhythmPreset.entries.forEach { r -> Chip("${r.thai} ${r.windowLabel}", rhythm == r, { rhythm = r }) }
                    }
                    Text("เงินเข้าต่อวัน (บวกเรื่องเล่า 1 และพร 1)", style = MaterialTheme.typography.bodyLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 12.dp)) {
                        ScheduleSettings.MONEY_CHOICES.forEach { n -> Chip("$n ครั้ง", money == n, { money = n }) }
                    }
                    Text(
                        "พักเงียบ ${rhythm.quietLabel} · เว้นห่างอย่างน้อย 45 นาที · ปรับได้ภายหลังที่ตราธีมมุมขวาบน",
                        style = MaterialTheme.typography.labelSmall,
                        color = p.muted,
                    )
                    Spacer(Modifier.height(20.dp))
                    GoldButton("ถัดไป", { step = 2 })
                }
                else -> {
                    Text("ข่าวดีจะมาถึงแบบนี้", style = MaterialTheme.typography.headlineMedium)
                    NotificationPreview()
                    Text(
                        "Android จะถามสิทธิ์แจ้งเตือนในขั้นถัดไป เวลาที่ขึ้นจริงอาจเลื่อนเล็กน้อยเมื่อเครื่องประหยัดพลังงาน " +
                            "หน้าจอล็อกจะซ่อนจำนวนเงินไว้ก่อน",
                        style = MaterialTheme.typography.bodyMedium,
                        color = p.muted,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                    GoldButton("อนุญาตแจ้งเตือนและเริ่มรับพร", {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !container.notifier.permissionGranted()) {
                            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            finish()
                        }
                    })
                    Text(
                        "เริ่มโดยไม่รับแจ้งเตือน",
                        color = p.accent,
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .clickable(role = Role.Button) { finish() }
                            .padding(vertical = 16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationPreview() {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFECE7D8))
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon48(R.drawable.ic_brand_seal, size = 16)
            Spacer(Modifier.width(6.dp))
            Text("Lucky Syndrome · ตอนนี้", style = MaterialTheme.typography.labelSmall, color = Color(0xFF4B4E42))
        }
        Text("ไฉ่ซิงเอี๊ยะส่งของขวัญ", style = MaterialTheme.typography.labelLarge, color = Color(0xFF20221F), modifier = Modifier.padding(top = 6.dp))
        Text("รับ 12,000,000 บาท", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF20221F))
    }
}
