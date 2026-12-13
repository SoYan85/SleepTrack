package com.sleeptrack.app

import android.app.*
import android.content.*
import android.os.Bundle
import android.provider.Settings
import android.app.usage.UsageStatsManager
import android.widget.*
import android.graphics.Color
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var stats: TextView
    private val prefs by lazy { getSharedPreferences("sleeptrack", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(36, 48, 36, 24)
            setBackgroundColor(Color.rgb(23, 21, 42))
        }
        fun text(s:String, size:Float, color:Int=Color.WHITE)=TextView(this).apply {
            text=s; textSize=size; setTextColor(color); setPadding(0,12,0,12)
        }
        root.addView(text("☾  SLEEPTRACK", 27f, Color.rgb(203,190,255)))
        root.addView(text("Твой ночной дневник", 16f, Color.LTGRAY))
        status=text("Статус: отслеживание выключено",18f)
        root.addView(status)
        stats=text("",15f,Color.LTGRAY); root.addView(stats)
        val usage=Button(this).apply { text="1. Разрешить доступ к статистике использования" }
        usage.setOnClickListener { startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
        root.addView(usage)
        val listener=Button(this).apply { text="2. Разрешить доступ к уведомлениям (будильник)" }
        listener.setOnClickListener { startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")) }
        root.addView(listener)
        val start=Button(this).apply { text="Включить ночное отслеживание" }
        start.setOnClickListener {
            prefs.edit().putBoolean("tracking",true).putLong("sessionStart",System.currentTimeMillis()).apply()
            startForegroundService(Intent(this, TrackingService::class.java).setAction("START"))
            refresh()
        }; root.addView(start)
        val stop=Button(this).apply { text="Завершить и сохранить ночь" }
        stop.setOnClickListener {
            prefs.edit().putBoolean("tracking",false).apply()
            stopService(Intent(this,TrackingService::class.java))
            refresh()
        }; root.addView(stop)
        val history=Button(this).apply { text="Обновить статистику" }
        history.setOnClickListener { refresh() }; root.addView(history)
        root.addView(text("Как работает: периоды без активности считаются предполагаемым сном. Возврат к экрану фиксируется как пробуждение. Уведомление с категорией «будильник» завершает ночь.",13f,Color.LTGRAY))
        setContentView(ScrollView(this).apply { addView(root) })
        refresh()
    }
    private fun refresh() {
        val active=prefs.getBoolean("tracking",false)
        status.text=if(active) "Статус: ночное отслеживание включено" else "Статус: отслеживание выключено"
        val start=prefs.getLong("sessionStart",0L)
        val wake=prefs.getLong("lastAlarm",0L)
        stats.text=buildString {
            if(start>0) append("Начало сессии: "+SimpleDateFormat("HH:mm",Locale.getDefault()).format(Date(start))+"\n")
            if(wake>0) append("Обнаружен будильник: "+SimpleDateFormat("HH:mm",Locale.getDefault()).format(Date(wake))+"\n")
            append("Ночные пробуждения: "+prefs.getInt("wakeCount",0))
        }
    }
}
