package app.luckysyndrome.design

import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import app.luckysyndrome.R
import app.luckysyndrome.data.settings.ThemeId
import app.luckysyndrome.engine.Category
import app.luckysyndrome.engine.Rarity

/** Maps content and themes to drawables generated from `<repo>/assets`. */
object Art {
    @DrawableRes
    fun hero(theme: ThemeId): Int = when (theme) {
        ThemeId.IMPERIAL -> R.drawable.art_imperial_treasury
        ThemeId.JADE -> R.drawable.art_jade_sanctuary
        ThemeId.HARBOUR -> R.drawable.art_fortune_harbour
    }

    @DrawableRes
    fun category(category: Category): Int = when (category) {
        Category.MONEY -> R.drawable.ic_ingot
        Category.INHERITANCE, Category.PROPERTY -> R.drawable.ic_villa
        Category.STOCK -> R.drawable.ic_stock_certificate
        Category.BUFF -> R.drawable.ic_blessing_star
        Category.GIFT -> R.drawable.ic_red_envelope
        Category.COLLECTION -> R.drawable.ic_fortune_coin
        Category.PROTECTION -> R.drawable.ic_guardian_seal
        Category.MEETING -> R.drawable.ic_scroll
        Category.EVERYDAY -> R.drawable.ic_lantern
        Category.MESSAGE -> R.drawable.ic_cloud_ornament
    }

    fun category(name: String): Int = category(Category.entries.firstOrNull { it.name == name } ?: Category.MESSAGE)

    /** Patron `symbol` values from content/patrons.json. */
    @DrawableRes
    fun patronSymbol(symbol: String): Int = when (symbol) {
        "ingot" -> R.drawable.ic_ingot
        "lotus" -> R.drawable.ic_lotus
        "seal" -> R.drawable.ic_guardian_seal
        "house" -> R.drawable.ic_villa
        "wave" -> R.drawable.ic_cloud_ornament
        "book" -> R.drawable.ic_scroll
        "thread" -> R.drawable.ic_red_envelope
        "crown" -> R.drawable.ic_brand_seal
        "gate" -> R.drawable.ic_heavenly_gate
        "peach" -> R.drawable.ic_blessing_star
        else -> R.drawable.ic_blessing_star
    }

    /** In-app ceremony cue; notification channels use the same files. */
    @RawRes
    fun cue(rarity: Rarity, category: Category): Int = when {
        rarity.isCeremonial -> R.raw.treasury_reveal
        category == Category.BUFF || category == Category.PROTECTION -> R.raw.lotus_bell
        else -> R.raw.fortune_chime
    }
}
