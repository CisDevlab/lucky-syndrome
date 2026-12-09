package app.luckysyndrome.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.luckysyndrome.R
import app.luckysyndrome.data.settings.MotionLevel
import app.luckysyndrome.data.settings.ThemeId
import app.luckysyndrome.design.Art

/** Colours lifted from preview/styles.css and design/tokens.json, one palette per finalist. */
@Immutable
data class LuckyPalette(
    val background: Color,
    val panel: Color,
    val accent: Color,
    val text: Color = Color(0xFFFFF2D5),
    val muted: Color,
    val line: Color,
    val cardStart: Color,
    val cardEnd: Color,
    val cardBorder: Color,
    val button: List<Color>,
    val onButton: Color,
    val number: Color,
    val chosen: Color,
    val highlight: Color,
)

enum class HeroLayout { IMPERIAL, JADE, HARBOUR }
enum class CeremonyStyle { DOORS, LOTUS, TRACE }

@Immutable
data class ThemeSpec(
    val id: ThemeId,
    val thaiName: String,
    val englishName: String,
    val tagline: String,
    val palette: LuckyPalette,
    val hero: HeroLayout,
    val ceremony: CeremonyStyle,
    /** design/tokens.json motionMs.*Legendary */
    val legendaryMs: Int,
    @DrawableRes val art: Int,
    val giftHeadline: String,
    val giftButton: String,
)

object Themes {
    val imperial = ThemeSpec(
        id = ThemeId.IMPERIAL,
        thaiName = "พระราชโองการมหาโชค",
        englishName = "Imperial Fortune",
        tagline = "ประตูวังเปิดออก ราชโองการทองถูกส่งถึงมือคุณ",
        palette = LuckyPalette(
            background = Color(0xFF15100C),
            panel = Color(0xFF241A12),
            accent = Color(0xFFE9C77D),
            muted = Color(0xFFB5A88E),
            line = Color(0x33E9C77D),
            cardStart = Color(0xFF4A2420),
            cardEnd = Color(0xFF281910),
            cardBorder = Color(0x66B68C4D),
            button = listOf(Color(0xFFC9A45C), Color(0xFFF4DC9A), Color(0xFFC9A45C)),
            onButton = Color(0xFF2A1B0D),
            number = Color(0xFFFFDC8D),
            chosen = Color(0xFFEAD2A5),
            highlight = Color(0xFFF8D78B),
        ),
        hero = HeroLayout.IMPERIAL,
        ceremony = CeremonyStyle.DOORS,
        legendaryMs = 1600,
        art = Art.hero(ThemeId.IMPERIAL),
        giftHeadline = "สวรรค์จ่าหน้าถึงคุณ",
        giftButton = "เปิดรับพรจากสวรรค์",
    )

    val jade = ThemeSpec(
        id = ThemeId.JADE,
        thaiName = "ท้องพระคลังบัวหยก",
        englishName = "Jade Lotus Treasury",
        tagline = "กลีบบัวหยกเปิดท้องพระคลัง แสงทองอ่อนโยน รายการทรัพย์ชัดเจน",
        palette = LuckyPalette(
            background = Color(0xFF081D19),
            panel = Color(0xFF102E26),
            accent = Color(0xFFD8E7B6),
            muted = Color(0xFFB4CCB3),
            line = Color(0x33C8DFA1),
            cardStart = Color(0xFF23553D),
            cardEnd = Color(0xFF112D25),
            cardBorder = Color(0x66A7B97B),
            button = listOf(Color(0xFFA7B97B), Color(0xFFE9E8BA), Color(0xFFA7B97B)),
            onButton = Color(0xFF13261C),
            number = Color(0xFFE8E7BD),
            chosen = Color(0xFFD9E8C4),
            highlight = Color(0xFFF1EBC0),
        ),
        hero = HeroLayout.JADE,
        ceremony = CeremonyStyle.LOTUS,
        legendaryMs = 1800,
        art = Art.hero(ThemeId.JADE),
        giftHeadline = "ท้องพระคลังเปิดให้คุณ",
        giftButton = "เปิดรับพรจากสวรรค์",
    )

    val harbour = ThemeSpec(
        id = ThemeId.HARBOUR,
        thaiName = "สวรรค์เกาลูน",
        englishName = "Kowloon Afterglow",
        tagline = "สวรรค์ซ่อนอยู่เหนือแสงเมือง แต่ละสาส์นเดินทางผ่านอ่าว",
        palette = LuckyPalette(
            background = Color(0xFF081C21),
            panel = Color(0xFF102E32),
            accent = Color(0xFFF0C77F),
            muted = Color(0xFFB8C6BD),
            line = Color(0x33F0C77F),
            cardStart = Color(0xFF12343A),
            cardEnd = Color(0xFF0B2328),
            cardBorder = Color(0x66BD6D46),
            button = listOf(Color(0xFFC9A45C), Color(0xFFF4DC9A), Color(0xFFC9A45C)),
            onButton = Color(0xFF2A1B0D),
            number = Color(0xFFFFDC8D),
            chosen = Color(0xFFE5D1AB),
            highlight = Color(0xFFBD6D46),
        ),
        hero = HeroLayout.HARBOUR,
        ceremony = CeremonyStyle.TRACE,
        legendaryMs = 1400,
        art = Art.hero(ThemeId.HARBOUR),
        giftHeadline = "คืนนี้ แสงเมืองเป็นของคุณ",
        giftButton = "เปิดสาส์นจากเทพ",
    )

    val all = listOf(imperial, jade, harbour)
    fun of(id: ThemeId) = all.first { it.id == id }
}

object LuckyFonts {
    val sans = FontFamily(
        Font(R.font.noto_sans_thai_regular, FontWeight.Normal),
        Font(R.font.noto_sans_thai_bold, FontWeight.Bold),
    )
    val serif = FontFamily(Font(R.font.noto_serif_thai_regular, FontWeight.Normal))
    /** tokens.json: production numerals are TBD after the font spike; the system serif stands in. */
    val numerals = FontFamily.Serif
}

val LocalTheme = staticCompositionLocalOf { Themes.imperial }
val LocalMotion = staticCompositionLocalOf { MotionLevel.FULL }

private fun typography(text: Color) = Typography(
    displayLarge = TextStyle(fontFamily = LuckyFonts.numerals, fontSize = 86.sp, lineHeight = 92.sp, color = text),
    headlineMedium = TextStyle(fontFamily = LuckyFonts.serif, fontSize = 26.sp, lineHeight = 40.sp),
    titleLarge = TextStyle(fontFamily = LuckyFonts.serif, fontSize = 22.sp, lineHeight = 34.sp),
    titleMedium = TextStyle(fontFamily = LuckyFonts.sans, fontSize = 17.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold),
    bodyLarge = TextStyle(fontFamily = LuckyFonts.sans, fontSize = 16.sp, lineHeight = 25.sp),
    bodyMedium = TextStyle(fontFamily = LuckyFonts.sans, fontSize = 14.sp, lineHeight = 22.sp),
    labelLarge = TextStyle(fontFamily = LuckyFonts.sans, fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold),
    labelMedium = TextStyle(fontFamily = LuckyFonts.sans, fontSize = 13.sp, lineHeight = 20.sp),
    labelSmall = TextStyle(fontFamily = LuckyFonts.sans, fontSize = 12.sp, lineHeight = 18.sp),
)

@Composable
fun LuckyTheme(spec: ThemeSpec, motion: MotionLevel, content: @Composable () -> Unit) {
    val p = spec.palette
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = p.accent,
            onPrimary = p.onButton,
            secondary = p.highlight,
            background = p.background,
            onBackground = p.text,
            surface = p.panel,
            onSurface = p.text,
            onSurfaceVariant = p.muted,
            outline = p.line,
        ),
        typography = typography(p.text),
    ) {
        CompositionLocalProvider(
            LocalTheme provides spec,
            LocalMotion provides motion,
            LocalContentColor provides p.text,
            content = content,
        )
    }
}
