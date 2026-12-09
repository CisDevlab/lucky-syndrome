package app.luckysyndrome.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.luckysyndrome.R
import app.luckysyndrome.data.db.OccurrenceEntity
import app.luckysyndrome.design.Art
import app.luckysyndrome.engine.Money
import app.luckysyndrome.engine.Patron
import app.luckysyndrome.engine.Rarity
import app.luckysyndrome.ui.theme.LocalTheme
import app.luckysyndrome.ui.theme.LuckyFonts
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val TH = Locale.forLanguageTag("th-TH")
private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")
private val dateFormat = DateTimeFormatter.ofPattern("EEEE d MMMM", TH)

fun formatTime(epochMs: Long, zone: ZoneId): String = timeFormat.format(Instant.ofEpochMilli(epochMs).atZone(zone))
fun formatDate(epochMs: Long, zone: ZoneId): String = dateFormat.format(Instant.ofEpochMilli(epochMs).atZone(zone))

/** Spoken amounts always say "บาทจำลอง" so TalkBack never implies real money. */
fun spokenAmount(minor: Long) = "${Money.format(minor)} บาทจำลอง"

/**
 * Thai has no spaces, and transliterated names such as "ไฉ่ซิงเอี๊ยะ" are not in the line-break dictionary,
 * so Android may split them mid-word. Joining their grapheme clusters with WORD JOINER (U+2060) keeps each
 * name on one line without breaking tone-mark attachment (joiners go only between whole clusters).
 */
fun keepNamesTogether(text: String, names: List<String>): String = names.fold(text) { acc, name ->
    if (name.isBlank() || name !in acc) return@fold acc
    val it = java.text.BreakIterator.getCharacterInstance()
    it.setText(name)
    val clusters = buildList {
        var start = it.first()
        var end = it.next()
        while (end != java.text.BreakIterator.DONE) { add(name.substring(start, end)); start = end; end = it.next() }
    }
    acc.replace(name, clusters.joinToString("\u2060"))
}

fun rarityOf(name: String) = Rarity.entries.firstOrNull { it.name == name } ?: Rarity.COMMON

@Composable
fun GoldButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, trailing: String = "✧") {
    val p = LocalTheme.current.palette
    val brush = if (enabled) Brush.linearGradient(p.button) else Brush.linearGradient(listOf(p.panel, p.panel))
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(brush)
            .border(1.dp, if (enabled) Color(0x66FFF8E0) else p.line, RoundedCornerShape(4.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) p.onButton else p.muted,
        )
        Text(trailing, color = if (enabled) p.onButton else p.muted, modifier = Modifier.clearAndSetSemantics { })
    }
}

@Composable
fun OutlineButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalTheme.current.palette
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(4.dp))
            .border(1.dp, p.cardBorder, RoundedCornerShape(4.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = p.accent)
    }
}

@Composable
fun Icon48(@DrawableRes res: Int, modifier: Modifier = Modifier, size: Int = 40) {
    Image(painterResource(res), contentDescription = null, modifier = modifier.size(size.dp))
}

@Composable
fun RarityBadge(rarity: Rarity, modifier: Modifier = Modifier) {
    val p = LocalTheme.current.palette
    Text(
        "ระดับ${rarity.thai}",
        modifier = modifier
            .border(1.dp, p.cardBorder, RoundedCornerShape(2.dp))
            .background(p.accent.copy(alpha = 0.10f), RoundedCornerShape(2.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        style = MaterialTheme.typography.labelSmall,
        color = p.accent,
    )
}

@Composable
fun SectionHeading(title: String, modifier: Modifier = Modifier, action: String? = null, onAction: (() -> Unit)? = null) {
    val p = LocalTheme.current.palette
    Row(modifier.fillMaxWidth().padding(top = 24.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).semantics { heading() })
        if (action != null && onAction != null) {
            Text(
                "$action ↗",
                color = p.accent,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
fun PageTitle(title: String, intro: String?, modifier: Modifier = Modifier) {
    val p = LocalTheme.current.palette
    Column(modifier.padding(top = 12.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
        if (intro != null) {
            Spacer(Modifier.height(4.dp))
            Text(intro, style = MaterialTheme.typography.bodyMedium, color = p.muted)
        }
    }
}

/** A row in "โชคที่เดินทางมาถึง" and the chronicle. */
@Composable
fun FortuneRow(occ: OccurrenceEntity, patron: Patron?, zone: ZoneId, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalTheme.current.palette
    val value = if (occ.amountMinor > 0) "+${Money.format(occ.amountMinor)}" else null
    val description = buildString {
        append(occ.title)
        append(", ")
        append(patron?.name ?: "")
        append(", เวลา ")
        append(formatTime(occ.plannedAtUtc, zone))
        if (value != null) append(", ได้รับ ${spokenAmount(occ.amountMinor)}") else append(", ${occ.rewardLabel}")
        if (occ.readAtUtc == null) append(", ยังไม่ได้อ่าน")
    }
    Column(modifier) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .semantics(mergeDescendants = true) { contentDescription = description }
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(p.accent.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) { Icon48(Art.category(occ.category), size = 32) }
                if (occ.readAtUtc == null) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(p.highlight).align(Alignment.TopEnd))
                }
            }
            Column(Modifier.weight(1f)) {
                Text(keepNamesTogether(occ.title, listOfNotNull(patron?.name)), style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    "${patron?.name ?: "สำนักสวรรค์"} · ${formatTime(occ.plannedAtUtc, zone)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.muted,
                )
            }
            if (value != null) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(value, fontFamily = LuckyFonts.numerals, fontSize = 17.sp, color = p.accent)
                    Text("บาทจำลอง", style = MaterialTheme.typography.labelSmall, color = p.muted)
                }
            } else {
                Text(
                    occ.rewardLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = p.accent,
                    textAlign = TextAlign.End,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(110.dp),
                )
            }
        }
        HorizontalDivider(color = p.line)
    }
}

/** Ornamented card used for the daily gift and other highlights. */
@Composable
fun OrnateCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val p = LocalTheme.current.palette
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(4.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, p.cardBorder),
    ) {
        Box(Modifier.background(Brush.linearGradient(listOf(p.cardStart, p.cardEnd))).padding(18.dp)) {
            Text("◆", color = p.accent.copy(alpha = 0.7f), fontSize = 7.sp, modifier = Modifier.align(Alignment.TopStart).clearAndSetSemantics { })
            Text("◆", color = p.accent.copy(alpha = 0.7f), fontSize = 7.sp, modifier = Modifier.align(Alignment.TopEnd).clearAndSetSemantics { })
            content()
        }
    }
}

@Composable
fun PatronAvatar(patron: Patron?, size: Int = 46) {
    val p = LocalTheme.current.palette
    Box(
        Modifier.size(size.dp).clip(CircleShape).border(1.dp, p.line, CircleShape).padding(6.dp),
        contentAlignment = Alignment.Center,
    ) { Icon48(Art.patronSymbol(patron?.symbol ?: ""), size = size - 12) }
}

@Composable
fun BrandSeal(size: Int = 36, modifier: Modifier = Modifier) {
    Image(painterResource(R.drawable.ic_brand_seal), contentDescription = null, modifier = modifier.size(size.dp))
}

@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalTheme.current.palette
    Text(
        text,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .border(1.dp, if (selected) p.accent else p.line, RoundedCornerShape(24.dp))
            .background(if (selected) p.accent.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { if (selected) contentDescription = "$text เลือกอยู่" }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        style = MaterialTheme.typography.labelMedium,
        color = if (selected) p.accent else p.text,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
    )
}
