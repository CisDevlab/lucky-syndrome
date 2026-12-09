package app.luckysyndrome.ui.patrons

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.luckysyndrome.AppContainer
import app.luckysyndrome.engine.Patron
import app.luckysyndrome.ui.components.PageTitle
import app.luckysyndrome.ui.components.PatronAvatar
import app.luckysyndrome.ui.theme.LocalTheme
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

data class PatronsState(val patrons: List<Pair<Patron, Int>>)

class PatronsViewModel(c: AppContainer) : ViewModel() {
    val state: StateFlow<PatronsState?> = combine(
        flow { emit(c.content.catalog()) },
        c.database.fortuneDao().observePatronCounts(),
    ) { catalog, counts ->
        val byId = counts.associate { it.patronId to it.count }
        PatronsState(catalog.patrons.map { it to (byId[it.id] ?: 0) })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
fun PatronsScreen(container: AppContainer) {
    val vm: PatronsViewModel = viewModel(factory = viewModelFactory { initializer { PatronsViewModel(container) } })
    val state by vm.state.collectAsStateWithLifecycle()
    val s = state ?: return
    val p = LocalTheme.current.palette

    LazyColumn(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp)) {
        item {
            PageTitle(
                "ผู้คุ้มครอง",
                "เทพอุปถัมภ์ 10 องค์ แรงบันดาลใจจากวัฒนธรรมจีน–ไทย ความสัมพันธ์เพิ่มจากเรื่องที่ได้รับ ไม่ใช่การซื้อ",
            )
            Spacer(Modifier.height(8.dp))
        }
        items(s.patrons, key = { it.first.id }) { (patron, count) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 18.dp).semantics(mergeDescendants = true) { }) {
                PatronAvatar(patron, 52)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(patron.name, style = MaterialTheme.typography.titleMedium)
                    val official = listOfNotNull(patron.chineseName, patron.canonicalName, patron.alsoKnownAs).joinToString(" · ")
                    if (official.isNotBlank()) Text(official, style = MaterialTheme.typography.labelSmall, color = p.muted)
                    Text(patron.epithet, style = MaterialTheme.typography.labelMedium, color = p.accent)
                    Text(patron.domain, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                    if (patron.aliases.isNotEmpty()) {
                        Text(
                            "ชื่อเรียกอื่น: ${patron.aliases.joinToString()}" + (patron.aliasNote?.let { " — $it" } ?: ""),
                            style = MaterialTheme.typography.labelSmall,
                            color = p.muted,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    Text(patron.fictionNote, style = MaterialTheme.typography.labelSmall, color = p.muted, modifier = Modifier.padding(top = 4.dp))
                    Text(
                        if (count == 0) "ยังไม่มีเรื่องร่วมกัน" else "ความสัมพันธ์ · $count เรื่อง",
                        style = MaterialTheme.typography.labelMedium,
                        color = p.accent,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
            HorizontalDivider(color = p.line)
        }
        item {
            Text(
                "บทสนทนาและการมอบพรเป็นเรื่องแต่งในเกม ไม่ใช่คำกล่าวหรือบริการของศาสนสถาน",
                style = MaterialTheme.typography.labelSmall,
                color = p.muted,
                modifier = Modifier.padding(vertical = 24.dp),
            )
        }
    }
}
