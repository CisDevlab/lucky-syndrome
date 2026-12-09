package app.luckysyndrome.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.luckysyndrome.AppContainer
import app.luckysyndrome.R
import app.luckysyndrome.data.db.ActiveBuffEntity
import app.luckysyndrome.data.db.OccurrenceEntity
import app.luckysyndrome.data.settings.UserSettings
import app.luckysyndrome.engine.Catalog
import app.luckysyndrome.engine.DailyGift
import app.luckysyndrome.engine.Money
import app.luckysyndrome.engine.Patron
import app.luckysyndrome.engine.Seeds
import app.luckysyndrome.ui.components.BrandSeal
import app.luckysyndrome.ui.components.FortuneRow
import app.luckysyndrome.ui.components.GoldButton
import app.luckysyndrome.ui.components.Icon48
import app.luckysyndrome.ui.components.OrnateCard
import app.luckysyndrome.ui.components.SectionHeading
import app.luckysyndrome.ui.components.formatTime
import app.luckysyndrome.ui.components.spokenAmount
import app.luckysyndrome.ui.theme.HeroLayout
import app.luckysyndrome.ui.theme.LocalTheme
import app.luckysyndrome.ui.theme.LuckyFonts
import app.luckysyndrome.ui.ticker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import kotlin.math.absoluteValue

data class HomeState(
    val settings: UserSettings,
    val catalog: Catalog,
    val balanceMinor: Long,
    val incomeTodayMinor: Long,
    val recent: List<OccurrenceEntity>,
    val buffs: List<ActiveBuffEntity>,
    val nextSlotAt: Long?,
    val giftOccurrenceId: String?,
    val todaysPatron: Patron?,
    val now: Instant,
) {
    val zone: ZoneId get() = settings.zone
}

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(private val c: AppContainer) : ViewModel() {
    private val dao = c.database.fortuneDao()
    private val clock = ticker(30_000)

    private val dayAndSettings = combine(c.settings.settings, clock) { s, now -> s to now }

    val state: StateFlow<HomeState?> = combine(
        dayAndSettings,
        flow { emit(c.content.catalog()) },
        dao.observeBalanceMinor(),
        dao.observeRecent(5),
        dayAndSettings.map { (s, now) -> s.schedule().logicalDate(now).toString() }.distinctUntilChanged().flatMapLatest { date ->
            combine(dao.observeIncomeOn(date), dao.observeDailyClaim(date)) { income, claim -> income to claim?.occurrenceId }
        },
    ) { (s, now), catalog, balance, recent, (income, giftId) ->
        Triple(s, now, catalog) to Quad(balance, recent, income, giftId)
    }.flatMapLatest { (head, rest) ->
        val (s, now, catalog) = head
        combine(dao.observeActiveBuffs(now.toEpochMilli()), dao.observeNextPlannedSlot(now.toEpochMilli())) { buffs, next ->
            val date = s.schedule().logicalDate(now)
            HomeState(
                settings = s,
                catalog = catalog,
                balanceMinor = rest.a,
                incomeTodayMinor = rest.c,
                recent = rest.b,
                buffs = buffs,
                nextSlotAt = next?.scheduledAtUtc,
                giftOccurrenceId = rest.d,
                todaysPatron = catalog.patrons.getOrNull(
                    (Seeds.mix(s.profileSeed, date.toEpochDay()) % catalog.patrons.size).toInt().absoluteValue,
                ),
                now = now,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun claimGift(onClaimed: (String) -> Unit) {
        viewModelScope.launch { onClaimed(c.fortune.claimDailyGift()) }
    }

    private data class Quad(val a: Long, val b: List<OccurrenceEntity>, val c: Long, val d: String?)
}

@Composable
fun HomeScreen(
    container: AppContainer,
    onOpenEvent: (String, Boolean) -> Unit,
    onOpenLog: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val vm: HomeViewModel = viewModel(factory = viewModelFactory { initializer { HomeViewModel(container) } })
    val state by vm.state.collectAsStateWithLifecycle()
    val s = state ?: return
    val theme = LocalTheme.current
    val p = theme.palette

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Hero(s, onOpenSettings)
        Column(Modifier.padding(horizontal = 20.dp)) {
            val patron = s.todaysPatron
            if (patron != null) {
                Text(
                    "✦ วันนี้ ${patron.name} ${patron.epithet} เฝ้ามองคุณด้วยความเมตตา ✦",
                    style = MaterialTheme.typography.labelMedium,
                    color = p.muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
                )
            }
            if (theme.hero == HeroLayout.HARBOUR) HarbourGift(s, onOpenEvent) { vm.claimGift { onOpenEvent(it, true) } }
            else GiftCard(s, onOpenEvent) { vm.claimGift { onOpenEvent(it, true) } }

            if (s.buffs.isNotEmpty()) {
                SectionHeading("พรที่กำลังคุ้มครอง")
                s.buffs.forEach { BuffRow(it, s.now) }
            }

            NextNews(s)

            SectionHeading(
                if (theme.hero == HeroLayout.HARBOUR) "สาส์นที่เดินทางถึงคุณ" else "โชคที่เดินทางมาถึง",
                action = "ดูทั้งหมด",
                onAction = onOpenLog,
            )
            if (s.recent.isEmpty()) {
                Text(
                    "ข่าวดีแรกกำลังเดินทาง เมื่อถึงเวลา เหล่าเทพจะส่งแจ้งเตือนและบันทึกไว้ที่นี่",
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.muted,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            }
            s.recent.forEach { occ ->
                FortuneRow(occ, s.catalog.patron(occ.patronId), s.zone, onClick = { onOpenEvent(occ.occurrenceId, false) })
            }
            Text(
                "ทุกยอดเป็นทรัพย์ในโลกจำลอง ไม่เกี่ยวกับบัญชีธนาคารจริง",
                style = MaterialTheme.typography.labelSmall,
                color = p.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
            )
        }
    }
}

@Composable
private fun Hero(s: HomeState, onOpenSettings: () -> Unit) {
    val theme = LocalTheme.current
    val p = theme.palette
    val heroHeight = when (theme.hero) {
        HeroLayout.IMPERIAL -> 420.dp
        HeroLayout.JADE -> 360.dp
        HeroLayout.HARBOUR -> 390.dp
    }
    val luckSize = when (theme.hero) {
        HeroLayout.IMPERIAL -> 86.sp
        HeroLayout.JADE -> 56.sp
        HeroLayout.HARBOUR -> 66.sp
    }
    Box(Modifier.fillMaxWidth().height(heroHeight)) {
        Image(
            painterResource(theme.art),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color(0xB00D0909),
                    0.25f to Color.Transparent,
                    0.55f to Color.Transparent,
                    1f to p.background,
                ),
            ),
        )
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Lucky Syndrome", fontFamily = LuckyFonts.numerals, fontSize = 22.sp, color = p.accent)
                Text(
                    if (s.settings.nickname.isBlank()) "ระบบมหาโชค · โลกจำลอง" else "ระบบมหาโชคของ ${s.settings.nickname}",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.chosen,
                )
            }
            Column(
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClickLabel = "เปิดธีมและจังหวะแห่งโชค", onClick = onOpenSettings)
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BrandSeal(36)
                Text("ธีม", style = MaterialTheme.typography.labelSmall, color = p.accent)
            }
        }
        val alignLeft = theme.hero == HeroLayout.HARBOUR
        Column(
            Modifier
                .align(if (alignLeft) Alignment.BottomStart else Alignment.BottomCenter)
                .padding(horizontal = 22.dp, vertical = 8.dp)
                .semantics(mergeDescendants = true) { contentDescription = "ระดับมหาโชค 777 โชคลาภไร้ขอบเขต" },
            horizontalAlignment = if (alignLeft) Alignment.Start else Alignment.CenterHorizontally,
        ) {
            Text(
                if (alignLeft) "ระบบสวรรค์เชื่อมต่อแล้ว" else "ชะตาของผู้ถูกเลือก",
                style = MaterialTheme.typography.labelSmall,
                color = p.chosen,
            )
            Text(
                "777",
                style = TextStyle(
                    fontFamily = LuckyFonts.numerals,
                    fontSize = luckSize,
                    lineHeight = luckSize * 1.08f,
                    color = p.number,
                    shadow = Shadow(Color.Black, blurRadius = 30f),
                ),
            )
            Text("ระดับมหาโชค", style = MaterialTheme.typography.labelSmall, color = p.accent)
            Text("— โชคลาภไร้ขอบเขต —", style = MaterialTheme.typography.labelMedium, color = p.chosen)
        }
    }
    if (theme.hero == HeroLayout.JADE) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).semantics(mergeDescendants = true) {
                contentDescription = "ทรัพย์ในท้องพระคลังของคุณ ${spokenAmount(s.balanceMinor)}"
            },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("ทรัพย์ในท้องพระคลังของคุณ", style = MaterialTheme.typography.labelMedium, color = p.muted)
            Text("฿ ${Money.format(s.balanceMinor)}", fontFamily = LuckyFonts.numerals, fontSize = 34.sp, color = p.number)
            Text(
                "วันนี้ +${Money.format(s.incomeTodayMinor)} · ทรัพย์จำลอง",
                style = MaterialTheme.typography.labelSmall,
                color = p.muted,
            )
            HorizontalDivider(color = p.line, modifier = Modifier.padding(top = 16.dp))
        }
    }
}

@Composable
private fun GiftCard(s: HomeState, onOpenEvent: (String, Boolean) -> Unit, onClaim: () -> Unit) {
    val theme = LocalTheme.current
    val p = theme.palette
    val gift = s.catalog.event(DailyGift.TEMPLATE_ID) ?: return
    val patron = s.catalog.patron(gift.patronId)
    val amount = Money.toMinor(gift.reward.amount ?: 0, gift.reward.unit)
    OrnateCard {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("ของขวัญประจำวัน", style = MaterialTheme.typography.labelSmall, color = p.accent, modifier = Modifier.weight(1f))
                app.luckysyndrome.ui.components.RarityBadge(gift.rarity)
            }
            Text(theme.giftHeadline, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 10.dp).semantics { heading() })
            Text(
                "${patron?.name ?: "เทพแห่งทรัพย์"} ต้องการมอบของขวัญให้ผู้ครองโชคระดับ 777",
                style = MaterialTheme.typography.bodyMedium,
                color = p.muted,
            )
            Row(
                Modifier.padding(vertical = 12.dp).semantics(mergeDescendants = true) { contentDescription = spokenAmount(amount) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon48(R.drawable.ic_ingot, size = 44)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(Money.format(amount), fontFamily = LuckyFonts.numerals, fontSize = 28.sp, color = p.highlight)
                    Text("บาทจำลอง · ของขวัญจาก${patron?.name ?: "สวรรค์"}", style = MaterialTheme.typography.labelSmall, color = p.muted)
                }
            }
            GiftButton(s, onOpenEvent, onClaim)
        }
    }
}

@Composable
private fun HarbourGift(s: HomeState, onOpenEvent: (String, Boolean) -> Unit, onClaim: () -> Unit) {
    val p = LocalTheme.current.palette
    val gift = s.catalog.event(DailyGift.TEMPLATE_ID) ?: return
    val patron = s.catalog.patron(gift.patronId)
    val amount = Money.toMinor(gift.reward.amount ?: 0, gift.reward.unit)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
        Box(Modifier.size(6.dp).clip(CircleShape).background(Color(0xFFA5D8AA)))
        Spacer(Modifier.width(8.dp))
        Text("สาส์นจากเหล่าเทพกำลังเดินทางมาถึงคุณ", style = MaterialTheme.typography.labelMedium, color = p.muted)
    }
    Row {
        Box(Modifier.width(2.dp).height(250.dp).background(p.highlight))
        Column(Modifier.padding(start = 16.dp)) {
            Text("${patron?.name ?: "สวรรค์"} · ${patron?.epithet ?: ""}", style = MaterialTheme.typography.labelSmall, color = p.accent)
            Text(LocalTheme.current.giftHeadline, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(vertical = 6.dp).semantics { heading() })
            Text("“ผู้มีโชค 777 เอ๋ย ข้าฝากของขวัญไว้ที่ท้องพระคลังของเจ้าแล้ว”", style = MaterialTheme.typography.bodyMedium, color = p.muted)
            Row(
                Modifier.padding(vertical = 12.dp).semantics(mergeDescendants = true) { contentDescription = spokenAmount(amount) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon48(R.drawable.ic_red_envelope, size = 40)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(Money.format(amount), fontFamily = LuckyFonts.numerals, fontSize = 26.sp, color = p.number)
                    Text("บาทจำลอง · ของขวัญประจำวัน", style = MaterialTheme.typography.labelSmall, color = p.muted)
                }
            }
            GiftButton(s, onOpenEvent, onClaim)
        }
    }
}

@Composable
private fun GiftButton(s: HomeState, onOpenEvent: (String, Boolean) -> Unit, onClaim: () -> Unit) {
    val giftId = s.giftOccurrenceId
    if (giftId == null) {
        GoldButton(LocalTheme.current.giftButton, onClick = onClaim)
    } else {
        GoldButton("รับพรวันนี้แล้ว · เปิดดูอีกครั้ง", onClick = { onOpenEvent(giftId, false) }, trailing = "✓")
    }
}

@Composable
private fun BuffRow(buff: ActiveBuffEntity, now: Instant) {
    val p = LocalTheme.current.palette
    val minutes = ((buff.expiresAtUtc - now.toEpochMilli()) / 60_000).coerceAtLeast(0)
    val remaining = if (minutes >= 60) "เหลือ ${minutes / 60} ชม. ${minutes % 60} นาที" else "เหลือ $minutes นาที"
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp).semantics(mergeDescendants = true) { },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon48(R.drawable.ic_blessing_star, size = 32)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(buff.label, style = MaterialTheme.typography.bodyMedium)
            Text("$remaining · ไม่เปลี่ยนค่าโชคพื้นฐาน 777", style = MaterialTheme.typography.labelSmall, color = p.muted)
        }
    }
}

@Composable
private fun NextNews(s: HomeState) {
    val p = LocalTheme.current.palette
    val next = s.nextSlotAt
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 20.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(p.panel)
            .padding(14.dp)
            .semantics(mergeDescendants = true) { },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("✧", color = p.accent, modifier = Modifier.clearAndSetSemantics { })
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                if (next != null) "ข่าวดีถัดไปราว ${formatTime(next, s.zone)} น." else "เหล่าเทพกำลังจัดตารางข่าวดี",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                "ช่วงรับพร ${s.settings.rhythm.windowLabel} · พักเงียบ ${s.settings.rhythm.quietLabel} · เวลาจริงขึ้นกับระบบ Android",
                style = MaterialTheme.typography.labelSmall,
                color = p.muted,
            )
        }
    }
}
