package io.github.taskin26.ekrandostu

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.Point
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.WindowInsets
import android.view.WindowManager

/** Karakterleri ekranda yaşatan servis. */
class PetService : Service(), PetHost {

    companion object {
        const val ACTION_ADD = "ekle"
        const val ACTION_CLEAR = "temizle"
        const val ACTION_REFRESH = "yenile"
        const val ACTION_BUDDY = "pil"
        const val EXTRA_CHAR = "karakter"
        const val MAX_PETS = 12
        const val NOTE_A11Y = 2
        private const val CHANNEL = "ekran"
        private const val TICK_MS = 40L

        /** Erişilebilirlik kapalıyken pil karakteri bu serviste yaşar. */
        fun buddyWanted(ctx: Context) = Prefs.batteryBuddy(ctx) && !PetAccessibility.isOn() &&
            android.provider.Settings.canDrawOverlays(ctx)

        fun send(ctx: Context, action: String, charId: String? = null) {
            val i = Intent(ctx, PetService::class.java).setAction(action)
            if (charId != null) i.putExtra(EXTRA_CHAR, charId)
            if (action == ACTION_CLEAR && Prefs.active(ctx).isEmpty() && !buddyWanted(ctx)) {
                ctx.stopService(Intent(ctx, PetService::class.java))
                return
            }
            ctx.startForegroundService(i)
        }
    }

    private lateinit var wm: WindowManager
    private val handler = Handler(Looper.getMainLooper())
    private val pets = mutableListOf<Pet>()
    private val cache = HashMap<String, Frames>()
    private var running = false
    private var buddy: BatteryBuddy? = null
    private var ticks = 0

    override var area = Area(1080, 0, 2000)
        private set
    override var climbEnabled = true
        private set
    override var ceilingEnabled = true
        private set

    private val loop = object : Runnable {
        override fun run() {
            if (!running) return
            if (++ticks % 25 == 0) area = measure()
            for (p in pets.toList()) p.tick()
            handler.postDelayed(this, TICK_MS)
        }
    }

    // Ekran kapalıyken pil harcamasın
    private val screen = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            when (i.action) {
                Intent.ACTION_SCREEN_OFF -> { stopLoop(); buddy?.pause(true) }
                Intent.ACTION_SCREEN_ON -> { startLoop(); buddy?.pause(false) }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Ekrandaki karakterler", NotificationManager.IMPORTANCE_LOW))
        val f = IntentFilter().apply { addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_SCREEN_ON) }
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(screen, f, Context.RECEIVER_NOT_EXPORTED) else registerReceiver(screen, f)
        readSettings()
        area = measure()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!foreground()) { stopSelf(); return START_NOT_STICKY }
        if (!Settings.canDrawOverlays(this) && !PetAccessibility.isOn()) { clearAll(); stopSelf(); return START_NOT_STICKY }
        when (intent?.action) {
            ACTION_ADD -> {
                val id = intent.getStringExtra(EXTRA_CHAR)
                if (id != null && pets.size < MAX_PETS) addPet(id)
                saveActive()
            }
            ACTION_CLEAR -> {
                clearAll()
                syncBuddy()
                if (buddy == null) { stopSelf(); return START_NOT_STICKY }
                updateNotification()
                return START_STICKY
            }
            ACTION_BUDDY -> if (pets.isEmpty()) restore()
            ACTION_REFRESH -> {
                readSettings()
                if (pets.isEmpty()) restore() else rebuild()
            }
            // Sistem servisi yeniden başlattıysa eski karakterleri geri getir
            else -> if (pets.isEmpty()) restore()
        }
        syncBuddy()
        if (pets.isEmpty() && buddy == null) { stopSelf(); return START_NOT_STICKY }
        updateNotification()
        startLoop()
        return START_STICKY
    }

    override fun onDestroy() {
        buddy?.stop(); buddy = null
        stopLoop()
        for (p in pets) p.remove()
        pets.clear()
        runCatching { unregisterReceiver(screen) }
        super.onDestroy()
    }

    private fun readSettings() {
        climbEnabled = Prefs.climb(this)
        ceilingEnabled = Prefs.ceiling(this)
    }

    private fun sizePx() = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, Prefs.size(this).toFloat(), resources.displayMetrics
    ).toInt()

    private fun frames(id: String): Frames? {
        val key = "$id@${sizePx()}"
        cache[key]?.let { return it }
        val f = Characters.load(this, id, sizePx()) ?: return null
        cache[key] = f
        return f
    }

    private fun addPet(id: String) {
        val f = frames(id) ?: return
        val a = PetAccessibility.instance
        if (a != null && Prefs.a11yPets(this)) {
            // erişilebilirlik katmanı: kilit ekranında da görünür
            val ok = runCatching { pets += Pet(a, a.wm, id, f, this, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY) }.isSuccess
            if (ok) return
        }
        runCatching { pets += Pet(this, wm, id, f, this) }
    }

    /** Erişilebilirlik daha önce açıktı ama şimdi kapalıysa (Xiaomi kapatmış olabilir) haber ver. */
    private fun checkA11yLost() {
        if (PetAccessibility.isOn() || !Prefs.a11yWasOn(this)) return
        val hasService = runCatching {
            packageManager.getServiceInfo(android.content.ComponentName(this, PetAccessibility::class.java), 0); true
        }.getOrDefault(false)
        if (!hasService) return
        val open = PendingIntent.getActivity(
            this, 3, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val n = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_pati)
            .setContentTitle("Erişilebilirlik izni kapandı")
            .setContentText("Pil karakteri ve kilit ekranı için tekrar açmak üzere dokun.")
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        runCatching { getSystemService(NotificationManager::class.java).notify(NOTE_A11Y, n) }
    }

    private fun syncBuddy() {
        checkA11yLost()
        if (buddyWanted(this)) {
            val b = buddy ?: BatteryBuddy(this, wm, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, onBar = false).also {
                buddy = it; it.start()
            }
            b.refresh()
        } else {
            buddy?.stop(); buddy = null
        }
    }

    private fun restore() {
        for (id in Prefs.active(this)) if (Characters.exists(this, id)) addPet(id)
        saveActive()
    }

    private fun rebuild() {
        val ids = pets.map { it.charId }
        for (p in pets) p.remove()
        pets.clear()
        cache.clear()
        for (id in ids) if (Characters.exists(this, id)) addPet(id)
        saveActive()
    }

    private fun clearAll() {
        for (p in pets) p.remove()
        pets.clear()
        cache.clear()
        saveActive()
    }

    private fun saveActive() = Prefs.setActive(this, pets.map { it.charId })

    private fun startLoop() {
        if (running || pets.isEmpty()) return
        running = true
        handler.post(loop)
    }

    private fun stopLoop() {
        running = false
        handler.removeCallbacks(loop)
    }

    private fun measure(): Area {
        if (Build.VERSION.SDK_INT >= 30) {
            val m = wm.currentWindowMetrics
            val ins = m.windowInsets.getInsetsIgnoringVisibility(
                WindowInsets.Type.navigationBars() or WindowInsets.Type.statusBars()
            )
            val b = m.bounds
            return Area(b.width(), ins.top, b.height() - ins.bottom)
        }
        val p = Point()
        @Suppress("DEPRECATION") val display = wm.defaultDisplay
        display.getRealSize(p)
        fun dimen(name: String): Int {
            val id = resources.getIdentifier(name, "dimen", "android")
            return if (id > 0) resources.getDimensionPixelSize(id) else 0
        }
        return Area(p.x, dimen("status_bar_height"), p.y - dimen("navigation_bar_height"))
    }

    private fun notification(): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val clear = PendingIntent.getService(
            this, 1, Intent(this, PetService::class.java).setAction(ACTION_CLEAR), PendingIntent.FLAG_IMMUTABLE
        )
        val text = when {
            pets.isNotEmpty() -> "Ekranda ${pets.size} karakter geziyor"
            buddy != null -> "Pil karakteri yerinde"
            else -> "Hazırlanıyor"
        }
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_pati)
            .setContentTitle("Ekran Dostu")
            .setContentText(text)
            .setContentIntent(open)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null as android.graphics.drawable.Icon?, "Hepsini kaldır", clear).build())
            .build()
    }

    private fun foreground(): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, notification())
        }
    }.isSuccess

    private fun updateNotification() {
        getSystemService(NotificationManager::class.java).notify(1, notification())
    }
}
