package app.luckysyndrome.ui.event

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.luckysyndrome.AppContainer
import app.luckysyndrome.data.db.LedgerEntryEntity
import app.luckysyndrome.data.db.OccurrenceEntity
import app.luckysyndrome.data.settings.UserSettings
import app.luckysyndrome.design.Art
import app.luckysyndrome.engine.Category
import app.luckysyndrome.engine.Money
import app.luckysyndrome.engine.Patron
import app.luckysyndrome.engine.Rarity
import app.luckysyndrome.engine.RewardType
import app.luckysyndrome.ui.components.GoldButton
import app.luckysyndrome.ui.components.Icon48
import app.luckysyndrome.ui.components.OutlineButton
import app.luckysyndrome.ui.components.PatronAvatar
import app.luckysyndrome.ui.components.RarityBadge
import app.luckysyndrome.ui.components.formatDate
import app.luckysyndrome.ui.components.keepNamesTogether
import app.luckysyndrome.ui.components.formatTime
import app.luckysyndrome.ui.components.rarityOf
import app.luckysyndrome.ui.components.spokenAmount
import app.luckysyndrome.ui.theme.LocalMotion
import app.luckysyndrome.ui.theme.LocalTheme
import app.luckysyndrome.ui.theme.LuckyFonts
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class EventState(
    val occurrence: OccurrenceEntity,
    val ledger: List<LedgerEntryEntity>,
    val patron: Patron?,
    val settings: UserSettings,
)

class EventViewModel(private val c: AppContainer, occurrenceId: String) : ViewModel() {
    private val dao = c.database.fortuneDao()

    val state: StateFlow<EventState?> = combine(
        dao.observeOccurrence(occurrenceId).filterNotNull().map { occ -> occ to dao.ledgerFor(occ.occurrenceId) },
        flow { emit(c.content.catalog()) },
        c.settings.settings,
    ) { (occ, ledger), catalog, settings ->
        EventState(occ, ledger, catalog.patron(occ.patronId), settings)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        // Opening (or re-opening) only marks the story read; rewards were committed when it was granted.
        viewModelScope.launch { c.fortune.markRead(occurrenceId) }
    }

    fun playCue(rarity: Rarity, category: Category) = c.sound.play(Art.cue(rarity, category))
}

@Composable
fun EventScreen(container: AppContainer, occurrenceId: String, ceremony: Boolean, onClose: () -> Unit) {
    val vm: EventViewModel = viewModel(
        key = occurrenceId,
        factory = viewModelFactory { initializer { EventViewModel(container, occurrenceId) } },
    )
    val state by vm.state.collectAsStateWithLifecycle()
    val s = state ?: return
    val occ = s.occurrence
    val theme = LocalTheme.current
    val p = theme.palette
    val motion = LocalMotion.current
    val rarity = rarityOf(occ.rarity)
    val category = Category.entries.firstOrNull { it.name == occ.category } ?: Category.MESSAGE
    val view = LocalView.current

    // rememberSaveable: rotating the phone must not restart the fanfare.
    var playKey by rememberSaveable { mutableIntStateOf(0) }
    var mode by rememberSaveable { mutableIntStateOf(if (ceremony) 0 else 1) }
    var skipKey by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(ceremony) }

    Column(
        Modifier
            .fillMaxSize()
            .background(p.background)
            .verticalScroll(rememberScrollState()),
    ) {
        Box(Modifier.fillMaxWidth().height(320.dp)) {
            CeremonyScene(
                background = theme.art,
                asset = Art.category(category),
                rarity = rarity,
                mode = if (mode == 0) RevealMode.CEREMONY else RevealMode.CROSSFADE,
                motion = motion,
                playKey = playKey,
                skipKey = skipKey,
                onStart = {
                    if (s.settings.soundEnabled) vm.playCue(rarity, category)
                    if (s.settings.hapticsEnabled) {
                        val effect = when {
                            rarity.isCeremonial && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> HapticFeedbackConstants.CONFIRM
                            rarity >= Rarity.RARE -> HapticFeedbackConstants.CONTEXT_CLICK
                            else -> HapticFeedbackConstants.CLOCK_TICK
                        }
                        view.performHapticFeedback(effect)
                    }
                },
                onFinished = { playing = false },
                modifier = Modifier.fillMaxSize(),
            )
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (playing) {
                    SmallRoundButton("ข้าม", "ข้ามพิธี") { skipKey++; playing = false }
                } else {
                    Spacer(Modifier.size(48.dp))
                }
                SmallRoundButton("✕", "ปิด", onClose)
            }
        }

        Column(Modifier.padding(horizontal = 24.dp).navigationBarsPadding()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RarityBadge(rarity)
                Spacer(Modifier.width(8.dp))
                Text(category.thai, style = MaterialTheme.typography.labelSmall, color = p.muted)
            }
            Text(
                keepNamesTogether(occ.title, listOfNotNull(s.patron?.name)),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(top = 12.dp).semantics { heading() },
            )
            Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                PatronAvatar(s.patron, 44)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(s.patron?.name ?: "สำนักสวรรค์", style = MaterialTheme.typography.bodyLarge)
                    Text(s.patron?.epithet ?: "ผู้ส่งข่าวดี", style = MaterialTheme.typography.labelSmall, color = p.muted)
                }
            }
            Text(occ.body, style = MaterialTheme.typography.bodyLarge, color = p.text.copy(alpha = 0.92f))

            RewardBlock(occ, s.ledger)

            Text(
                "บันทึกลงท้องพระคลังแล้ว ${formatDate(occ.occurredAtUtc, s.settings.zone)} ${formatTime(occ.occurredAtUtc, s.settings.zone)} น. · " +
                    "เปิดซ้ำหรือชมพิธีอีกครั้งไม่เพิ่มรางวัล",
                style = MaterialTheme.typography.labelSmall,
                color = p.muted,
                modifier = Modifier.padding(vertical = 16.dp),
            )
            OutlineButton("ชมพิธีอีกครั้ง", onClick = { mode = 0; playing = true; playKey++ }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            GoldButton("กลับสู่สวรรค์", onClick = onClose)
            s.patron?.fictionNote?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = p.muted, modifier = Modifier.padding(vertical = 20.dp))
            }
        }
    }
}

@Composable
private fun RewardBlock(occ: OccurrenceEntity, ledger: List<LedgerEntryEntity>) {
    val p = LocalTheme.current.palette
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 20.dp)
            .clip(RoundedCornerShape(6.dp))
            .border(1.dp, p.cardBorder, RoundedCornerShape(6.dp))
            .background(p.panel)
            .padding(18.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("รางวัลที่ได้รับ", style = MaterialTheme.typography.labelSmall, color = p.muted)
        if (occ.amountMinor > 0) {
            Text(
                "+${Money.format(occ.amountMinor)}",
                fontFamily = LuckyFonts.numerals,
                fontSize = 38.sp,
                color = p.accent,
                modifier = Modifier.padding(top = 6.dp).semantics { contentDescription = "ได้รับ ${spokenAmount(occ.amountMinor)}" },
            )
            Text("บาทจำลอง · ${occ.rewardLabel}", style = MaterialTheme.typography.labelMedium, color = p.muted)
        } else {
            ledger.forEach { line ->
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon48(assetIcon(line.assetType), size = 32)
                    Spacer(Modifier.width(12.dp))
                    Text(line.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    if (line.quantity > 1) Text("× ${line.quantity}", color = p.accent, style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (occ.rewardType == RewardType.STATUS.name) {
                Text(
                    "พรสถานะเริ่มนับเวลาตั้งแต่ได้รับ และไม่เปลี่ยนค่าโชคพื้นฐาน 777",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.muted,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }
    }
}

fun assetIcon(assetType: String): Int = when (assetType) {
    RewardType.PROPERTY.name, RewardType.BUNDLE.name -> app.luckysyndrome.R.drawable.ic_villa
    RewardType.FICTIONAL_STOCK.name -> app.luckysyndrome.R.drawable.ic_stock_certificate
    RewardType.ITEM.name -> app.luckysyndrome.R.drawable.ic_red_envelope
    RewardType.COLLECTIBLE.name -> app.luckysyndrome.R.drawable.ic_fortune_coin
    RewardType.COSMETIC.name -> app.luckysyndrome.R.drawable.ic_lantern
    RewardType.MEMORY.name -> app.luckysyndrome.R.drawable.ic_guardian_seal
    RewardType.STATUS.name -> app.luckysyndrome.R.drawable.ic_blessing_star
    RewardType.STORY.name -> app.luckysyndrome.R.drawable.ic_scroll
    else -> app.luckysyndrome.R.drawable.ic_ingot
}

@Composable
private fun SmallRoundButton(text: String, description: String, onClick: () -> Unit) {
    val p = LocalTheme.current.palette
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color(0xD914100B))
            .border(1.dp, p.cardBorder, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { Text(text, color = p.accent, style = MaterialTheme.typography.labelMedium) }
}
