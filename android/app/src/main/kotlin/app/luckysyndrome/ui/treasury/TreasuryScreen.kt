package app.luckysyndrome.ui.treasury

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import app.luckysyndrome.data.db.ActiveBuffEntity
import app.luckysyndrome.data.db.AssetRow
import app.luckysyndrome.engine.Money
import app.luckysyndrome.engine.RewardType
import app.luckysyndrome.ui.components.Icon48
import app.luckysyndrome.ui.components.PageTitle
import app.luckysyndrome.ui.components.SectionHeading
import app.luckysyndrome.ui.components.spokenAmount
import app.luckysyndrome.ui.event.assetIcon
import app.luckysyndrome.ui.theme.LocalTheme
import app.luckysyndrome.ui.theme.LuckyFonts
import app.luckysyndrome.ui.ticker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.Instant

data class TreasuryState(
    val balanceMinor: Long,
    val incomeTodayMinor: Long,
    val assets: List<AssetRow>,
    val buffs: List<ActiveBuffEntity>,
    val now: Instant,
)

@OptIn(ExperimentalCoroutinesApi::class)
class TreasuryViewModel(c: AppContainer) : ViewModel() {
    private val dao = c.database.fortuneDao()
    val state: StateFlow<TreasuryState?> = combine(c.settings.settings, ticker(30_000)) { s, now -> s to now }
        .flatMapLatest { (s, now) ->
            combine(
                dao.observeBalanceMinor(),
                dao.observeIncomeOn(s.schedule().logicalDate(now).toString()),
                dao.observeAssets(),
                dao.observeActiveBuffs(now.toEpochMilli()),
            ) { balance, income, assets, buffs -> TreasuryState(balance, income, assets, buffs, now) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

/** Groups shown in the treasury, in display order. Currency is the balance panel, status lives with buffs. */
private val assetGroups = listOf(
    "อสังหาและมรดก" to setOf(RewardType.PROPERTY.name, RewardType.BUNDLE.name),
    "หุ้นสมมติ" to setOf(RewardType.FICTIONAL_STOCK.name),
    "ของขวัญและของสะสม" to setOf(RewardType.ITEM.name, RewardType.COLLECTIBLE.name, RewardType.COSMETIC.name),
    "ความทรงจำและบทเรื่องราว" to setOf(RewardType.MEMORY.name, RewardType.STORY.name),
)

@Composable
fun TreasuryScreen(container: AppContainer, onOpenEvent: (String) -> Unit) {
    val vm: TreasuryViewModel = viewModel(factory = viewModelFactory { initializer { TreasuryViewModel(container) } })
    val state by vm.state.collectAsStateWithLifecycle()
    val s = state ?: return
    val p = LocalTheme.current.palette

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp),
    ) {
        PageTitle("ท้องพระคลัง", "เงินจำลองแยกจากทรัพย์สินและของสะสม ทุกรายการบอกที่มา ไม่มีราคาประเมินตลาดจริง")
        Column(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp)
                .clip(RoundedCornerShape(6.dp))
                .border(1.dp, p.cardBorder, RoundedCornerShape(6.dp))
                .background(Brush.linearGradient(listOf(p.cardStart, p.cardEnd)))
                .padding(vertical = 26.dp, horizontal = 20.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = "ยอดทรัพย์จำลองทั้งหมด ${spokenAmount(s.balanceMinor)}, วันนี้ได้รับ ${spokenAmount(s.incomeTodayMinor)}"
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("ยอดทรัพย์จำลองทั้งหมด", style = MaterialTheme.typography.labelMedium, color = p.muted)
            Text(Money.format(s.balanceMinor), fontFamily = LuckyFonts.numerals, fontSize = 36.sp, color = p.accent, textAlign = TextAlign.Center)
            Text("บาทจำลอง · วันนี้ +${Money.format(s.incomeTodayMinor)}", style = MaterialTheme.typography.labelSmall, color = p.muted)
        }

        if (s.buffs.isNotEmpty()) {
            SectionHeading("พรสถานะที่ยังทำงาน")
            s.buffs.forEach { buff ->
                val minutes = ((buff.expiresAtUtc - s.now.toEpochMilli()) / 60_000).coerceAtLeast(0)
                AssetLine(
                    icon = assetIcon(RewardType.STATUS.name),
                    title = buff.label,
                    subtitle = "เหลือ ${minutes / 60} ชม. ${minutes % 60} นาที · รับซ้ำจะต่อเวลา ไม่ซ้อนพลัง",
                    onClick = { onOpenEvent(buff.occurrenceId) },
                )
            }
        }

        if (s.assets.isEmpty()) {
            Text(
                "ยังไม่มีทรัพย์สินหรือของสะสม เรื่องเล่าประจำวันจะนำมรดก บ้าน หุ้นสมมติ และของที่ระลึกมาเก็บไว้ที่นี่",
                style = MaterialTheme.typography.bodyMedium,
                color = p.muted,
                modifier = Modifier.padding(vertical = 24.dp),
            )
        }
        assetGroups.forEach { (title, types) ->
            val rows = s.assets.filter { it.assetType in types }
            if (rows.isNotEmpty()) {
                SectionHeading("$title · ${rows.size}")
                rows.forEach { row ->
                    AssetLine(
                        icon = assetIcon(row.assetType),
                        title = row.label,
                        subtitle = if (row.quantity > 1) "จำนวน ${row.quantity}" else "แตะเพื่ออ่านที่มา",
                        onClick = { onOpenEvent(row.occurrenceId) },
                    )
                }
            }
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun AssetLine(icon: Int, title: String, subtitle: String, onClick: () -> Unit) {
    val p = LocalTheme.current.palette
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(p.panel)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
    ) {
        Icon48(icon, size = 36)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = p.muted)
        }
        Text("›", color = p.accent, style = MaterialTheme.typography.titleMedium)
    }
}
