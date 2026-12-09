package app.luckysyndrome.ui.log

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.luckysyndrome.AppContainer
import app.luckysyndrome.data.db.OccurrenceEntity
import app.luckysyndrome.data.settings.UserSettings
import app.luckysyndrome.engine.Catalog
import app.luckysyndrome.engine.Category
import app.luckysyndrome.engine.Rarity
import app.luckysyndrome.ui.components.Chip
import app.luckysyndrome.ui.components.FortuneRow
import app.luckysyndrome.ui.components.PageTitle
import app.luckysyndrome.ui.components.formatDate
import app.luckysyndrome.ui.theme.LocalTheme
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

data class LogData(val all: List<OccurrenceEntity>, val catalog: Catalog, val settings: UserSettings)

class LogViewModel(c: AppContainer) : ViewModel() {
    val state: StateFlow<LogData?> = combine(
        c.database.fortuneDao().observeAll(),
        flow { emit(c.content.catalog()) },
        c.settings.settings,
    ) { all, catalog, settings -> LogData(all, catalog, settings) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

private enum class KindFilter(val thai: String, val categories: Set<Category>?) {
    ALL("ทั้งหมด", null),
    MONEY("เงินเข้า", setOf(Category.MONEY)),
    STORY("เรื่องเล่า", Category.entries.toSet() - setOf(Category.MONEY, Category.BUFF, Category.PROTECTION)),
    BLESSING("พร", setOf(Category.BUFF, Category.PROTECTION)),
}

@Composable
fun LogScreen(container: AppContainer, onOpenEvent: (String) -> Unit) {
    val vm: LogViewModel = viewModel(factory = viewModelFactory { initializer { LogViewModel(container) } })
    val state by vm.state.collectAsStateWithLifecycle()
    val s = state ?: return
    val p = LocalTheme.current.palette
    var query by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableStateOf(KindFilter.ALL) }
    var rarity by rememberSaveable { mutableStateOf<Rarity?>(null) }
    var patronId by rememberSaveable { mutableStateOf<String?>(null) }

    val q = query.trim()
    val filtered = s.all.filter { occ ->
        (kind.categories == null || Category.entries.firstOrNull { it.name == occ.category } in kind.categories!!) &&
            (rarity == null || occ.rarity == rarity!!.name) &&
            (patronId == null || occ.patronId == patronId) &&
            (q.isEmpty() || listOf(occ.title, occ.body, occ.rewardLabel, s.catalog.patron(occ.patronId)?.name.orEmpty())
                .any { it.contains(q, ignoreCase = true) })
    }
    val zone = s.settings.zone

    LazyColumn(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp)) {
        item {
            PageTitle("พงศาวดาร", "ทุกข่าวดีที่มาถึงเรียงตามเวลา เปิดเรื่องเก่าและชมพิธีซ้ำได้โดยไม่ได้รับรางวัลซ้ำ")
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("ค้นหาเรื่อง เทพ หรือรางวัล") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = p.accent, unfocusedBorderColor = p.line, cursorColor = p.accent),
            )
            FilterRow { KindFilter.entries.forEach { Chip(it.thai, kind == it, { kind = it }) } }
            FilterRow {
                Chip("ทุกระดับ", rarity == null, { rarity = null })
                Rarity.entries.forEach { r -> Chip(r.thai, rarity == r, { rarity = if (rarity == r) null else r }) }
            }
            FilterRow {
                Chip("ทุกองค์", patronId == null, { patronId = null })
                s.catalog.patrons.forEach { pt -> Chip(pt.name, patronId == pt.id, { patronId = if (patronId == pt.id) null else pt.id }) }
            }
            Text("${filtered.size} รายการ", style = MaterialTheme.typography.labelSmall, color = p.muted, modifier = Modifier.padding(top = 8.dp))
        }
        if (filtered.isEmpty()) {
            item {
                Text(
                    if (s.all.isEmpty()) "พงศาวดารยังว่าง ข่าวดีแรกกำลังเดินทางมา" else "ไม่พบเรื่องที่ตรงกับการค้นหา",
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.muted,
                    modifier = Modifier.padding(vertical = 40.dp),
                )
            }
        }
        var lastDate: String? = null
        filtered.forEach { occ ->
            if (occ.logicalDate != lastDate) {
                lastDate = occ.logicalDate
                item(key = "date-${occ.logicalDate}") {
                    Text(formatDate(occ.plannedAtUtc, zone), style = MaterialTheme.typography.labelMedium, color = p.accent, modifier = Modifier.padding(top = 18.dp))
                }
            }
            item(key = occ.occurrenceId) {
                FortuneRow(occ, s.catalog.patron(occ.patronId), zone, onClick = { onOpenEvent(occ.occurrenceId) })
            }
        }
    }
}

@Composable
private fun FilterRow(content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}
