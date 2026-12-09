package com.mamatha.noscrollai

import android.app.*
import android.app.usage.UsageStats
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*
import java.util.*

class ReliableMonitoringService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var monitoringJob: Job? = null

    // Distracting apps to monitor
    private val distractingApps = setOf(
        "com.instagram.android",
        "com.facebook.katana",
        "com.twitter.android",
        "com.zhiliaoapp.musically", // TikTok
        "com.snapchat.android",
        "com.whatsapp",
        "com.google.android.youtube", // YouTube
        "com.reddit.frontpage",
        "com.pinterest",
        "com.linkedin.android",
        "com.spotify.music",
        "com.netflix.mediaclient",
        "com.amazon.avod.thirdpartyclient",
        "com.disney.disneyplus",
        "com.roblox.client",
        "com.supercell.clashofclans",
        "com.king.candycrushsaga",
        "com.pubg.imobile",
        "com.garena.game.freefire"
    )

    private var currentDistractingApp: String = ""
    private var distractionStartTime = 0L
    private var isInDistractionMode = false
    private var lastNotificationTime = 0L
    private var interventionTriggered = false
    private var lastAppPackage = ""
    private var activeFocusTask: FocusTaskInfo? = null

    private val DISTRACTION_THRESHOLD = 3 * 60 * 1000L // 3 minutes
    private val NOTIFICATION_COOLDOWN = 30 * 1000L // 30 seconds
    private val APP_CHECK_INTERVAL = 5000L // Check every 5 seconds

    // Data class to store active focus task info
    data class FocusTaskInfo(
        val startHour: Int,
        val startMinute: Int,
        val endHour: Int,
        val endMinute: Int,
        val title: String
    )

    // FIRE MOTIVATIONAL QUOTES - These will hit their heart! 🔥
    private val motivationalQuotes = listOf(
        "🔥 STOP SCROLLING YOUR DREAMS AWAY! Your future self is begging you to focus RIGHT NOW!",
        "💪 Champions train when nobody's watching. Are you a champion or just another scroller?",
        "⚡ Every second you waste is a second your competition gets ahead. FOCUS UP!",
        "🚀 Your goals don't care about your excuses. Put the phone down and GRIND!",
        "💎 Diamonds are made under pressure, not while scrolling. Pressure makes champions!",
        "🏆 Winners focus on winning. Losers focus on winners. Which one are you?",
        "🔥 Your future millionaire self is watching you right now. Don't disappoint them!",
        "⚡ Every scroll is a vote for who you DON'T want to become. Vote for greatness instead!",
        "💪 Pain of discipline weighs ounces. Pain of regret weighs TONS. Choose wisely!",
        "🚀 You didn't come this far to only come this far. FINISH WHAT YOU STARTED!",
        "🔥 Comfort zone is where dreams go to DIE. Break free and DOMINATE!",
        "💎 Success is calling but you're too busy scrolling to answer. PICK UP THE PHONE!",
        "⚡ Your competition is working while you're scrolling. Don't give them the advantage!",
        "🏆 Legends aren't born from scrolling. They're forged through focused action!",
        "💪 Stop being the person you were yesterday. Become the person you're meant to be!",
        "🚀 Your dreams are tired of waiting. Give them the attention they deserve!",
        "🔥 Every time you resist distraction, you level up. Every scroll levels you DOWN!",
        "💎 The difference between ordinary and extraordinary is focus. Choose EXTRAORDINARY!",
        "⚡ You can scroll for 10 minutes or build your empire for 10 minutes. CHOOSE!",
        "🏆 Your goals are lonely. They're waiting for you to show up and make them reality!",
        "💪 Beast mode isn't activated by scrolling. Turn off the app and turn on the BEAST!",
        "🚀 Stop consuming other people's success and start creating your own!",
        "🔥 Your phone addiction is funding someone else's dreams. Fund YOURS instead!",
        "💎 Every master was once a disaster who refused to give up. Don't give up now!",
        "⚡ The world doesn't need another scroller. It needs YOUR unique greatness!"
    )

    companion object {
        const val NOTIFICATION_ID = 1001
        const val CHANNEL_ID = "focus_monitoring_channel"
        const val REMINDER_CHANNEL_ID = "focus_reminder_channel"
        const val ACTION_STOP_MONITORING = "stop_monitoring"
        const val ACTION_START_MONITORING = "start_monitoring"
        const val EXTRA_TASK_INFO = "task_info"
        private const val TAG = "ReliableMonitoringService"

        var isMonitoring = false
            private set
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        Log.d(TAG, "🚀 Monitoring Service created")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "📱 Service start command received with action: ${intent?.action}")

        when (intent?.action) {
            ACTION_STOP_MONITORING -> {
                stopMonitoring()
                return START_NOT_STICKY
            }
            ACTION_START_MONITORING -> {
                // Get task info from intent
                val taskTitle = intent.getStringExtra("task_title") ?: "Focus Task"
                val startHour = intent.getIntExtra("start_hour", 9)
                val startMinute = intent.getIntExtra("start_minute", 0)
                val endHour = intent.getIntExtra("end_hour", 10)
                val endMinute = intent.getIntExtra("end_minute", 0)

                activeFocusTask = FocusTaskInfo(startHour, startMinute, endHour, endMinute, taskTitle)
                startMonitoring()
            }
            else -> {
                startMonitoring()
            }
        }

        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startMonitoring() {
        if (isMonitoring) {
            Log.d(TAG, "⚠️ Already monitoring")
            return
        }

        Log.d(TAG, "🔥 STARTING FOCUS SESSION MONITORING")
        isMonitoring = true

        val notification = createForegroundNotification()
        startForeground(NOTIFICATION_ID, notification)

        // Reset tracking variables
        currentDistractingApp = ""
        distractionStartTime = 0L
        isInDistractionMode = false
        lastNotificationTime = 0L
        interventionTriggered = false
        lastAppPackage = ""

        // Send immediate confirmation
        sendWorkingNotification(
            "🎯 Focus Session Started!",
            "NoScroll AI is now protecting your focus time. Stay strong! 💪"
        )

        // Start monitoring loop
        monitoringJob = serviceScope.launch {
            while (isActive && isMonitoring) {
                try {
                    if (isWithinFocusTime()) {
                        checkCurrentApp()
                        checkDistractionDuration()
                    }
                    delay(APP_CHECK_INTERVAL)
                } catch (e: Exception) {
                    Log.e(TAG, "❌ Error in monitoring loop", e)
                    delay(APP_CHECK_INTERVAL)
                }
            }
        }

        Log.d(TAG, "✅ Monitoring started successfully")
    }

    private fun isWithinFocusTime(): Boolean {
        activeFocusTask?.let { task ->
            val calendar = Calendar.getInstance()
            val currentHour = calendar.get(Calendar.HOUR_OF_DAY)
            val currentMinute = calendar.get(Calendar.MINUTE)
            val currentTimeMinutes = currentHour * 60 + currentMinute
            val startTimeMinutes = task.startHour * 60 + task.startMinute
            val endTimeMinutes = task.endHour * 60 + task.endMinute

            val isInTimeRange = currentTimeMinutes in startTimeMinutes..endTimeMinutes

            if (!isInTimeRange) {
                Log.d(TAG, "⏰ Outside focus time: Current ${currentHour}:${String.format("%02d", currentMinute)}, Focus ${task.startHour}:${String.format("%02d", task.startMinute)}-${task.endHour}:${String.format("%02d", task.endMinute)}")
            }

            return isInTimeRange
        }
        return true // Default to monitoring if no task info
    }

    private fun stopMonitoring() {
        Log.d(TAG, "🛑 Stopping monitoring")
        isMonitoring = false
        monitoringJob?.cancel()

        sendWorkingNotification(
            "🎉 Focus Session Ended",
            "Great job staying focused! Your future self thanks you! 🙌"
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    private suspend fun checkCurrentApp() {
        withContext(Dispatchers.IO) {
            try {
                val currentApp = getCurrentForegroundApp()
                if (currentApp != null && currentApp != lastAppPackage) {
                    Log.d(TAG, "📱 App changed to: $currentApp")
                    lastAppPackage = currentApp
                    handleAppChange(currentApp)
                }
            } catch (e: Exception) {
                Log.e(TAG, "❌ Error checking current app", e)
            }
        }
    }

    private fun getCurrentForegroundApp(): String? {
        return try {
            val usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val currentTime = System.currentTimeMillis()
            val stats = usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                currentTime - 60000, // Last minute
                currentTime
            )

            val sortedStats = stats.sortedByDescending { it.lastTimeUsed }
            val recentApp = sortedStats.firstOrNull {
                it.lastTimeUsed > currentTime - 10000 && // Within last 10 seconds
                        it.totalTimeInForeground > 0
            }

            recentApp?.packageName
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error getting foreground app", e)
            null
        }
    }

    private fun handleAppChange(packageName: String) {
        if (distractingApps.contains(packageName)) {
            Log.d(TAG, "🚨 DISTRACTION DETECTED: ${getAppName(packageName)}")
            startDistraction(packageName)
        } else {
            Log.d(TAG, "✅ Productive app: $packageName")
            endDistraction()
        }
    }

    private fun startDistraction(packageName: String) {
        val appName = getAppName(packageName)

        if (!isInDistractionMode) {
            isInDistractionMode = true
            currentDistractingApp = appName
            distractionStartTime = System.currentTimeMillis()
            interventionTriggered = false
            lastNotificationTime = 0L

            Log.d(TAG, "⏰ Started distraction timer for $appName")

            sendWorkingNotification(
                "🚨 DISTRACTION ALERT!",
                "You're using $appName during focus time. Get back to greatness! 💪"
            )
            lastNotificationTime = System.currentTimeMillis()
        } else if (currentDistractingApp != appName) {
            currentDistractingApp = appName
            Log.d(TAG, "🔄 Switched to different distracting app: $appName")
        }
    }

    private fun endDistraction() {
        if (isInDistractionMode) {
            val distractionDuration = System.currentTimeMillis() - distractionStartTime
            Log.d(TAG, "🎉 Distraction ended after ${distractionDuration / 1000} seconds")

            isInDistractionMode = false
            currentDistractingApp = ""
            distractionStartTime = 0L
            interventionTriggered = false

            sendWorkingNotification(
                "🎉 WELCOME BACK CHAMPION!",
                "You're back on track! Keep that focus momentum going! 🚀"
            )
        }
    }

    private suspend fun checkDistractionDuration() {
        if (isInDistractionMode) {
            val currentTime = System.currentTimeMillis()
            val distractionDuration = currentTime - distractionStartTime
            val durationSeconds = distractionDuration / 1000

            Log.d(TAG, "⏱️ Distraction duration: ${durationSeconds} seconds")

            if (distractionDuration >= DISTRACTION_THRESHOLD && !interventionTriggered) {
                Log.d(TAG, "🔥 3-MINUTE THRESHOLD REACHED - TRIGGERING INTERVENTION")
                interventionTriggered = true

                // Trigger intervention immediately on main thread
                withContext(Dispatchers.Main) {
                    triggerIntervention(currentDistractingApp)
                }
            } else if (!interventionTriggered) {
                val timeSinceLastNotification = currentTime - lastNotificationTime
                if (timeSinceLastNotification >= NOTIFICATION_COOLDOWN) {
                    Log.d(TAG, "📢 Sending periodic reminder")
                    val quote = motivationalQuotes.random()
                    sendWorkingNotification(
                        "💪 STAY STRONG CHAMPION!",
                        "${durationSeconds}s on $currentDistractingApp. $quote"
                    )
                    lastNotificationTime = currentTime
                }
            }
        }
    }

    private fun triggerIntervention(appName: String) {
        Log.d(TAG, "🚨 TRIGGERING AUTOMATIC INTERVENTION for $appName")

        // Send intervention notification first
        val quote = motivationalQuotes.random()
        sendWorkingNotification(
            "⚠️ FOCUS BREAK NEEDED!",
            "3 minutes on $appName! $quote Time to refocus and dominate! 🔥"
        )

        // Start intervention activity immediately with flags to ensure it appears
        try {
            val intent = Intent(this, InterventionActivity::class.java).apply {
                putExtra("distracted_app", appName)
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP or
                            Intent.FLAG_ACTIVITY_BROUGHT_TO_FRONT or
                            Intent.FLAG_ACTIVITY_NO_ANIMATION
                )
            }
            startActivity(intent)
            Log.d(TAG, "✅ Intervention activity launched successfully")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Failed to start intervention activity", e)

            // Fallback: Send a more aggressive notification
            sendUrgentInterventionNotification(appName)
        }
    }

    private fun sendUrgentInterventionNotification(appName: String) {
        try {
            val intent = Intent(this, InterventionActivity::class.java).apply {
                putExtra("distracted_app", appName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }

            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }

            val pendingIntent = PendingIntent.getActivity(this, 0, intent, flags)

            val notification = NotificationCompat.Builder(this, REMINDER_CHANNEL_ID)
                .setContentTitle("🚨 INTERVENTION NEEDED!")
                .setContentText("TAP NOW to break your distraction cycle!")
                .setStyle(NotificationCompat.BigTextStyle()
                    .bigText("You've been on $appName for 3+ minutes! Your goals are waiting. TAP TO REFOCUS NOW! 🔥"))
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setFullScreenIntent(pendingIntent, true)
                .setVibrate(longArrayOf(0, 1000, 500, 1000, 500, 1000))
                .setSound(Settings.System.DEFAULT_ALARM_ALERT_URI)
                .build()

            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.notify(9999, notification)

            Log.d(TAG, "🚨 Urgent intervention notification sent")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Failed to send urgent intervention notification", e)
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val monitoringChannel = NotificationChannel(
                CHANNEL_ID,
                "Focus Session Monitoring",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Background monitoring notifications"
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }

            val reminderChannel = NotificationChannel(
                REMINDER_CHANNEL_ID,
                "NoScroll AI Focus Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Focus reminders and intervention alerts"
                setShowBadge(true)
                enableVibration(true)
                enableLights(true)
                setSound(Settings.System.DEFAULT_NOTIFICATION_URI, null)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setBypassDnd(true)
            }

            notificationManager.createNotificationChannel(monitoringChannel)
            notificationManager.createNotificationChannel(reminderChannel)
        }
    }

    private fun createForegroundNotification(): Notification {
        val taskName = activeFocusTask?.title ?: "Focus Session"
        val timeRange = activeFocusTask?.let {
            "${String.format("%02d:%02d", it.startHour, it.startMinute)}-${String.format("%02d:%02d", it.endHour, it.endMinute)}"
        } ?: "Active"

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("🎯 $taskName")
            .setContentText("NoScroll AI protecting your focus: $timeRange")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun sendWorkingNotification(title: String, message: String) {
        try {
            val notificationId = (2000..8999).random()

            val notification = NotificationCompat.Builder(this, REMINDER_CHANNEL_ID)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setVibrate(longArrayOf(0, 500, 200, 500))
                .setSound(Settings.System.DEFAULT_NOTIFICATION_URI)
                .build()

            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.notify(notificationId, notification)

            Log.d(TAG, "✅ Notification sent: $title")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Failed to send notification", e)
        }
    }

    private fun getAppName(packageName: String): String {
        return when (packageName) {
            "com.instagram.android" -> "Instagram"
            "com.facebook.katana" -> "Facebook"
            "com.twitter.android" -> "Twitter"
            "com.zhiliaoapp.musically" -> "TikTok"
            "com.snapchat.android" -> "Snapchat"
            "com.whatsapp" -> "WhatsApp"
            "com.google.android.youtube" -> "YouTube"
            "com.reddit.frontpage" -> "Reddit"
            "com.pinterest" -> "Pinterest"
            "com.linkedin.android" -> "LinkedIn"
            "com.spotify.music" -> "Spotify"
            "com.netflix.mediaclient" -> "Netflix"
            "com.amazon.avod.thirdpartyclient" -> "Prime Video"
            "com.disney.disneyplus" -> "Disney+"
            "com.roblox.client" -> "Roblox"
            "com.supercell.clashofclans" -> "Clash of Clans"
            "com.king.candycrushsaga" -> "Candy Crush"
            "com.pubg.imobile" -> "PUBG"
            "com.garena.game.freefire" -> "Free Fire"
            else -> {
                try {
                    val pm = packageManager
                    val appInfo = pm.getApplicationInfo(packageName, 0)
                    pm.getApplicationLabel(appInfo).toString()
                } catch (e: Exception) {
                    packageName.substringAfterLast('.').replaceFirstChar {
                        if (it.isLowerCase()) it.titlecase() else it.toString()
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "💀 Service destroyed")
        stopMonitoring()
        serviceScope.cancel()
    }
}