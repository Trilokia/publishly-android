package inc.trilokia.publishly.kit.drops

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import inc.trilokia.publishly.kit.KitTheme

/** What the notification needs, kept apart from the file so a restart of the phone can set it again. */
internal data class Reminder(val id: String, val title: String, val start: Long, val startBy: Long?, val link: String?) {
    companion object {
        fun of(drop: Drop) = Reminder(drop.id, drop.title, drop.start, drop.startBy, drop.join ?: drop.claim)
    }
}

/**
 * One notification at the start of a drop, only for someone who tapped its bell. The alarm is an
 * ordinary one ([DropRules.wakeAt]), so no exact-alarm permission is asked for.
 */
internal object DropReminders {
    private const val TAG = "PublishlyKit.Drops"
    private const val CHANNEL = "kit_drops"
    private const val REQUEST = 0x4D50

    @Volatile
    private var declared: Boolean? = null

    /** The app kept the notification permission this module declares. Without it there is no bell. */
    fun supported(context: Context): Boolean = declared ?: runCatching {
        context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions
            .orEmpty().contains(Manifest.permission.POST_NOTIFICATIONS)
    }.getOrDefault(false).also { declared = it }

    /** The app may notify, and the drops' own channel isn't switched off. */
    fun allowed(context: Context): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        val channel = context.getSystemService(NotificationManager::class.java).getNotificationChannel(CHANNEL)
        return channel == null || channel.importance != NotificationManager.IMPORTANCE_NONE
    }

    /**
     * Asks for the notification permission, or opens the app's notification settings when Android
     * would no longer show its question.
     */
    fun ask(activity: Activity, store: DropStore) {
        val permission = Manifest.permission.POST_NOTIFICATIONS
        val androidAsks = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(activity, permission) != PackageManager.PERMISSION_GRANTED &&
            (!store.askedToNotify || ActivityCompat.shouldShowRequestPermissionRationale(activity, permission))
        if (androidAsks) {
            store.askedToNotify = true
            ActivityCompat.requestPermissions(activity, arrayOf(permission), REQUEST)
            return
        }
        val settings = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, activity.packageName)
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", activity.packageName, null))
        }
        if (!DropLinks.start(activity, settings)) Log.w(TAG, "No notification settings on this phone")
    }

    fun set(context: Context, store: DropStore, reminder: Reminder) {
        store.keepReminder(reminder)
        schedule(context, reminder)
    }

    fun cancel(context: Context, store: DropStore, id: String) {
        context.getSystemService(AlarmManager::class.java)?.cancel(alarm(context, id))
        store.dropReminder(id)
    }

    fun schedule(context: Context, reminder: Reminder) {
        context.getSystemService(AlarmManager::class.java)?.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP, DropRules.wakeAt(System.currentTimeMillis(), reminder.start), alarm(context, reminder.id),
        )
    }

    /** After a restart, an update or a force stop Android has forgotten the alarms. */
    fun restore(context: Context, store: DropStore) {
        val now = System.currentTimeMillis()
        store.reminders().forEach {
            // One missed while the phone was off says nothing any more; the app shows the drop itself
            if (it.start <= now) store.dropReminder(it.id) else schedule(context, it)
        }
    }

    /** A drop that moved or was renamed takes its reminder along; one that was called off ends it. */
    fun follow(context: Context, store: DropStore, drops: List<Drop>) {
        val now = System.currentTimeMillis()
        store.reminders().filter { !it.id.startsWith(DropSample.ID) }.forEach { old ->
            val drop = drops.firstOrNull { it.id == old.id }
            when {
                drop == null || DropRules.state(drop, now, null) == DropState.GONE -> cancel(context, store, old.id)
                // Started a moment ago by this newer file: the app is on screen and shows it
                drop.start <= now -> cancel(context, store, old.id)
                Reminder.of(drop) != old -> set(context, store, Reminder.of(drop))
            }
        }
    }

    fun alarm(context: Context, id: String): PendingIntent = PendingIntent.getBroadcast(
        context, 0,
        // The id is in the data, so each drop has an alarm of its own
        Intent(context, DropReminderReceiver::class.java).setAction(DropReminderReceiver.ACTION_START).setData(Uri.fromParts("kitdrop", id, null)),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    @SuppressLint("MissingPermission") // allowed() was asked
    fun post(context: Context, reminder: Reminder) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL, context.getString(R.string.kit_drops_alerts), NotificationManager.IMPORTANCE_HIGH)
                    .apply { description = context.getString(R.string.kit_drops_alerts_help) },
            )
        }
        val now = System.currentTimeMillis()
        // A random time isn't the start itself, so only "any minute" is true
        val text = if (reminder.startBy != null && reminder.startBy > now) {
            context.getString(R.string.kit_drops_notice_any_minute, DropText.clock(context, reminder.startBy))
        } else {
            context.getString(R.string.kit_drops_notice_now)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val packages = context.packageManager
        val app = packages.getLaunchIntentForPackage(context.packageName) ?: packages.getLeanbackLaunchIntentForPackage(context.packageName)
        val builder = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.kit_drops_notification)
            .setColor(KitTheme.colors(context).accent)
            .setContentTitle(reminder.title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
        app?.let { builder.setContentIntent(PendingIntent.getActivity(context, 0, it, flags)) }
        reminder.link?.let { link ->
            val open = PendingIntent.getActivity(context, reminder.id.hashCode(), DropLinks.intent(context, link), flags)
            builder.addAction(0, context.getString(R.string.kit_drops_open_place, DropLinks.name(link)), open)
        }
        NotificationManagerCompat.from(context).notify(reminder.id, REQUEST, builder.build())
    }
}

/** The alarm of a reminder, and the moments Android forgets alarms: a restart and an update. */
class DropReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val store = DropStore(context)
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> DropReminders.restore(context, store)
            ACTION_START -> {
                val reminder = intent.data?.schemeSpecificPart?.let(store::reminder) ?: return
                if (reminder.start - System.currentTimeMillis() > EARLY) {
                    DropReminders.schedule(context, reminder)
                    return
                }
                DropReminders.cancel(context, store, reminder.id)
                // Pro unlocked, or alerts turned off, since the bell was tapped: nothing to say
                val enabled = Drops.current?.checkEnabled() ?: store.enabled
                if (enabled && store.alerts && DropReminders.allowed(context)) DropReminders.post(context, reminder)
            }
        }
    }

    internal companion object {
        const val ACTION_START = "inc.trilokia.publishly.kit.drops.START"

        /** This close to the start, the notification goes out. */
        const val EARLY = 5_000L
    }
}
