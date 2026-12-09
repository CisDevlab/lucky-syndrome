package app.luckysyndrome.engine

import java.time.Duration
import kotlin.random.Random

/** One row for the reward ledger. `(occurrenceId, index)` is unique in storage. */
data class LedgerLine(
    val index: Int,
    val type: RewardType,
    val label: String,
    /** Satang for currency lines; null for assets. */
    val amountMinor: Long?,
    val quantity: Long,
)

data class BuffGrant(
    val templateId: String,
    val label: String,
    val duration: Duration,
    val stackPolicy: String,
)

/** A template with every variable resolved. Persist this snapshot; never re-render an occurrence later. */
data class RenderedEvent(
    val template: EventTemplate,
    val sender: String?,
    val title: String,
    val body: String,
    val rewardLabel: String,
    val notificationTitle: String,
    val notificationBody: String,
    val lines: List<LedgerLine>,
    val buff: BuffGrant?,
) {
    val amountMinor: Long get() = lines.fold(0L) { acc, line -> Money.add(acc, line.amountMinor ?: 0L) }
}

object EventRenderer {
    private const val SENDER_TOKEN = "{sender}"

    fun render(template: EventTemplate, random: Random): RenderedEvent {
        val texts = listOf(template.title, template.body, template.notification.title, template.notification.body) +
            listOfNotNull(template.reward.label)
        val sender = if (texts.any { SENDER_TOKEN in it }) fictionalSender(random) else null
        fun fill(text: String) = if (sender == null) text else text.replace(SENDER_TOKEN, sender)

        val rewardLabel = fill(template.reward.label ?: template.title)
        return RenderedEvent(
            template = template,
            sender = sender,
            title = fill(template.title),
            body = fill(template.body),
            rewardLabel = rewardLabel,
            notificationTitle = NotificationText.sanitize(fill(template.notification.title)),
            notificationBody = NotificationText.sanitize(fill(template.notification.body)),
            lines = ledgerLines(template.reward, rewardLabel),
            buff = template.reward.takeIf { it.type == RewardType.STATUS }?.let {
                BuffGrant(
                    templateId = template.id,
                    label = rewardLabel,
                    duration = Duration.ofHours((it.durationHours ?: 0).toLong()),
                    stackPolicy = it.stackPolicy ?: "refresh-expiry-no-magnitude-stack",
                )
            },
        )
    }

    /** "XX" + four digits. A made-up masked sender; never a real account number. */
    fun fictionalSender(random: Random): String = "XX" + random.nextInt(0, 10_000).toString().padStart(4, '0')

    fun ledgerLines(reward: RewardSpec, label: String): List<LedgerLine> = when {
        reward.type == RewardType.CURRENCY -> listOf(
            LedgerLine(0, RewardType.CURRENCY, label, Money.toMinor(reward.amount ?: 0, reward.unit), 1),
        )
        reward.type == RewardType.BUNDLE && reward.items.isNotEmpty() -> reward.items.mapIndexed { i, item ->
            LedgerLine(i, item.type, item.label, null, item.quantity)
        }
        else -> listOf(LedgerLine(0, reward.type, label, null, 1))
    }
}

/** Push copy rule confirmed 2026-12-09: notifications say "บาท" and never "บาทจำลอง" / "เหตุการณ์จำลอง". */
object NotificationText {
    val FORBIDDEN = listOf("บาทจำลอง", "เหตุการณ์จำลอง")

    fun sanitize(text: String): String = text
        .replace("บาทจำลอง", "บาท")
        .replace(Regex("""\s*•?\s*เหตุการณ์จำลอง"""), "")
        .trim()
}
