package com.sleeptrack.app

import android.app.*
import android.content.*
import android.os.*
import android.app.usage.UsageStatsManager
import android.app.usage.UsageEvents
import android.content.pm.ServiceInfo

class TrackingService : Service() {
    private val handler=Handler(Looper.getMainLooper())
    private val prefs by lazy { getSharedPreferences("sleeptrack", MODE_PRIVATE) }
    private var wasScreenOff=true
    private var lastInteractive=0L
    private val poll=object:Runnable {
        override fun run() {
            if(!prefs.getBoolean("tracking",false)) { stopSelf(); return }
            val now=System.currentTimeMillis()
            val usm=getSystemService(USAGE_STATS_SERVICE) as UsageStatsManager
            val events=usm.queryEvents(now-30_000,now)
            val event=UsageEvents.Event()
            while(events.hasNextEvent()) {
                events.getNextEvent(event)
                when(event.eventType) {
                    UsageEvents.Event.SCREEN_INTERACTIVE -> {
                        if(wasScreenOff) {
                            prefs.edit().putInt("wakeCount",prefs.getInt("wakeCount",0)+1)
                                .putLong("lastPhoneUse",event.timeStamp).apply()
                        }
                        wasScreenOff=false; lastInteractive=event.timeStamp
                    }
                    UsageEvents.Event.SCREEN_NON_INTERACTIVE -> wasScreenOff=true
                }
            }
            handler.postDelayed(this,15_000)
        }
    }
    override fun onCreate() {
        super.onCreate()
        val channel="sleeptrack_tracking"
        if(Build.VERSION.SDK_INT>=26) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(channel,"Sleep tracking",NotificationManager.IMPORTANCE_LOW))
        }
        val notification=Notification.Builder(this,channel)
            .setContentTitle("SleepTrack работает")
            .setContentText("Ночное отслеживание включено")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setOngoing(true).build()
        if(Build.VERSION.SDK_INT>=34) startForeground(11,notification,ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(11,notification)
        handler.post(poll)
    }
    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int)=START_STICKY
    override fun onDestroy(){ handler.removeCallbacks(poll); super.onDestroy() }
    override fun onBind(intent:Intent?)=null
}
