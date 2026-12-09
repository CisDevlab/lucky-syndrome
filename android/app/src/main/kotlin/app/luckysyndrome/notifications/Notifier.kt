package app.luckysyndrome.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.luckysyndrome.R
import app.luckysyndrome.data.Channels
import app.luckysyndrome.data.NotificationIds
import app.luckysyndrome.data.db.OccurrenceEntity
import app.luckysyndrome.data.settings.UserSettings
import app.luckysyndrome.design.Art
import app.luckysyndrome.engine.Rarity
import app.luckysyndrome.ui.MainActivity

/**
 * Native notifications. Android owns the tray's look; the cinematic reveal happens in-app after a tap.
 * Push copy never says "บาทจำลอง"/"เหตุการณ์จำลอง" (sanitised when the occurrence was rendered).
 */
class Notifier(private val context: Context) {
    private val manager = NotificationManagerCompat.from(context)

    fun ensureChannels() {
        val system = context.getSystemService(NotificationManager::class.java)
        val channels = listOf(
            channel(Channels.MONEY, "เงินเข้า", "แจ้งเงินเข้าท้องพระคลังตามจังหวะแห่งโชค", NotificationManager.IMPORTANCE_HIGH, R.raw.fortune_chime),
            channel(Channels.STORY, "เรื่องเล่าและเหตุการณ์สำคัญ", "มรดก ทรัพย์สิน และบทเรื่องราวจากเหล่าเทพ", NotificationManager.IMPORTANCE_HIGH, R.raw.treasury_reveal),
            channel(Channels.BLESSING, "พรและสถานะ", "พรสถานะและการคุ้มครองที่เทพอุปถัมภ์มอบให้", NotificationManager.IMPORTANCE_DEFAULT, R.raw.lotus_bell),
            channel(Channels.SUMMARY, "สรุปข่าวดี", "สรุปรายการที่มาถึงระหว่างที่คุณพัก", NotificationManager.IMPORTANCE_DEFAULT, R.raw.lotus_bell),
        )
        system.createNotificationChannels(channels)
    }

    private fun channel(id: String, name: String, description: String, importance: Int, sound: Int) =
        NotificationChannel(id, name, importance).apply {
            this.description = description
            setSound(
                rawUri(sound),
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            enableVibration(true)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
        }

    private fun rawUri(res: Int): Uri =
        Uri.parse("${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/$res")

    fun permissionGranted(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun canPost(): Boolean = permissionGranted() && manager.areNotificationsEnabled()

    fun channelEnabled(channelId: String): Boolean =
        manager.getNotificationChannel(channelId)?.importance != NotificationManager.IMPORTANCE_NONE

    @SuppressLint("MissingPermission") // guarded by canPost()
    fun postOccurrence(occ: OccurrenceEntity, channelId: String, notificationId: Int, settings: UserSettings): Boolean {
        if (!canPost() || !channelEnabled(channelId)) return false
        val rarity = Rarity.entries.firstOrNull { it.name == occ.rarity } ?: Rarity.COMMON
        val title = stripAppPrefix(occ.notificationTitle)
        val builder = base(channelId, settings)
            .setContentTitle(title)
            .setContentText(occ.notificationBody)
            .setWhen(occ.plannedAtUtc)
            .setLargeIcon(bitmap(Art.category(occ.category), 192))
            .setContentIntent(openEvent(occ.occurrenceId, notificationId))
            .addAction(0, "เปิดรายการ", openEvent(occ.occurrenceId, notificationId))
        if (rarity.isCeremonial) {
            builder.setStyle(
                NotificationCompat.BigPictureStyle()
                    .bigPicture(bitmap(Art.hero(settings.theme), 1024))
                    .setSummaryText(occ.notificationBody),
            )
        } else {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(occ.notificationBody))
        }
        manager.notify(notificationId, builder.build())
        return true
    }

    @SuppressLint("MissingPermission")
    fun postSummary(items: List<OccurrenceEntity>, settings: UserSettings): Boolean {
        if (items.isEmpty() || !canPost() || !channelEnabled(Channels.SUMMARY)) return false
        val inbox = NotificationCompat.InboxStyle()
            .setBigContentTitle("ข่าวดีรอคุณอยู่ ${items.size} รายการ")
            .setSummaryText("เปิดพงศาวดารเพื่ออ่านทุกเรื่อง")
        items.takeLast(6).forEach { inbox.addLine("${stripAppPrefix(it.notificationTitle)} · ${it.notificationBody}") }
        val notification = base(Channels.SUMMARY, settings)
            .setContentTitle("ข่าวดีรอคุณอยู่ ${items.size} รายการ")
            .setContentText("เปิดดูพรและทรัพย์สินที่มาถึงระหว่างที่คุณพัก")
            .setNumber(items.size)
            .setStyle(inbox)
            .setContentIntent(openApp(MainActivity.DESTINATION_LOG, NotificationIds.SUMMARY))
            .build()
        manager.notify(NotificationIds.SUMMARY, notification)
        return true
    }

    /** "ปุ่มทดสอบ": shows what news looks like; no ledger entry is created. */
    @SuppressLint("MissingPermission")
    fun postTest(settings: UserSettings): Boolean {
        if (!canPost()) return false
        val notification = base(Channels.MONEY, settings)
            .setContentTitle("ไฉ่ซิงเอี๊ยะส่งของขวัญ")
            .setContentText("รับ 12,000,000 บาท · ตัวอย่างการแจ้งเตือน")
            .setLargeIcon(bitmap(R.drawable.ic_ingot, 192))
            .setContentIntent(openApp(null, NotificationIds.TEST))
            .build()
        manager.notify(NotificationIds.TEST, notification)
        return true
    }

    private fun base(channelId: String, settings: UserSettings): NotificationCompat.Builder {
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_lucky)
            .setColor(0xFFE9C77D.toInt())
            .setShowWhen(true)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setGroup(GROUP)
        if (settings.showAmountsOnLockScreen) {
            builder.setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        } else {
            builder.setVisibility(NotificationCompat.VISIBILITY_PRIVATE).setPublicVersion(
                NotificationCompat.Builder(context, channelId)
                    .setSmallIcon(R.drawable.ic_stat_lucky)
                    .setColor(0xFFE9C77D.toInt())
                    .setContentTitle("Lucky Syndrome")
                    .setContentText(PRIVATE_BODY)
                    .build(),
            )
        }
        return builder
    }

    private fun openEvent(occurrenceId: String, requestCode: Int): PendingIntent =
        PendingIntent.getActivity(
            context,
            requestCode,
            Intent(context, MainActivity::class.java)
                .setAction(Intent.ACTION_VIEW)
                .putExtra(MainActivity.EXTRA_OCCURRENCE_ID, occurrenceId)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun openApp(destination: String?, requestCode: Int): PendingIntent =
        PendingIntent.getActivity(
            context,
            requestCode,
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_DESTINATION, destination)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun bitmap(res: Int, maxPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, res, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxPx) sample *= 2
        return BitmapFactory.decodeResource(context.resources, res, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    /** Android already shows "Lucky Syndrome" in the header, so the catalog's prefix would waste the title line. */
    private fun stripAppPrefix(title: String) = title.removePrefix("Lucky Syndrome · ").ifBlank { title }

    companion object {
        const val GROUP = "lucky.goodnews"
        /** Lock-screen copy from content/notification-patterns.json (privacyBody). */
        const val PRIVATE_BODY = "มีของขวัญใหม่ในเกม"
    }
}
