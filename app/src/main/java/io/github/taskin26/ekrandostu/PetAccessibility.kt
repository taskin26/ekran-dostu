package io.github.taskin26.ekrandostu

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.ImageView

/**
 * Erişilebilirlik hizmeti: yalnızca çizim için kullanılır, ekrandaki hiçbir şeyi okumaz.
 * 1) Durum çubuğunda pilin üstünde oturan karakter.
 * 2) Ekrandaki karakterleri bu katmana taşıyarak kilit ekranında da görünmelerini sağlar.
 */
class PetAccessibility : AccessibilityService() {

    companion object {
        @Volatile var instance: PetAccessibility? = null
            private set

        fun isOn() = instance != null
    }

    lateinit var wm: WindowManager
        private set

    private val handler = Handler(Looper.getMainLooper())
    private var buddy: ImageView? = null
    private var buddyLp: WindowManager.LayoutParams? = null
    private var buddyFrames: Frames? = null
    private var buddyKey = ""
    private var level = 50
    private var charging = false
    private var tick = 0

    private val battery = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            val l = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val s = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            if (l >= 0 && s > 0) level = l * 100 / s
            val st = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            charging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL
        }
    }

    private val loop = object : Runnable {
        override fun run() {
            animateBuddy()
            handler.postDelayed(this, 200)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        instance = this
        registerReceiver(battery, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        refresh()
        handler.post(loop)
        // ekrandaki karakterler bu katmana geçsin
        if (Prefs.active(this).isNotEmpty()) runCatching { PetService.send(this, PetService.ACTION_REFRESH) }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onUnbind(intent: Intent?): Boolean {
        shutdown()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        shutdown()
        super.onDestroy()
    }

    private fun shutdown() {
        if (instance == null) return
        instance = null
        handler.removeCallbacks(loop)
        removeBuddy()
        runCatching { unregisterReceiver(battery) }
        if (Prefs.active(this).isNotEmpty()) runCatching { PetService.send(this, PetService.ACTION_REFRESH) }
    }

    private fun dp(v: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics)

    private fun statusBarHeight(): Int {
        val id = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id > 0) resources.getDimensionPixelSize(id) else dp(24f).toInt()
    }

    /** Ayarlar değişince çağrılır. */
    fun refresh() {
        if (!Prefs.batteryBuddy(this)) { removeBuddy(); return }
        val id = Prefs.batteryChar(this).takeIf { Characters.exists(this, it) }
            ?: Prefs.active(this).firstOrNull() ?: "b:pamuk"
        val sb = statusBarHeight()
        val size = (sb * Prefs.batterySize(this) / 100f).toInt().coerceAtLeast(16)
        val key = "$id@$size"
        if (key != buddyKey || buddy == null) {
            removeBuddy()
            val f = Characters.load(this, id, size) ?: return
            buddyFrames = f
            buddyKey = key
            val v = ImageView(this).apply { scaleType = ImageView.ScaleType.FIT_XY }
            val lp = WindowManager.LayoutParams(
                f.w, f.h,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or Gravity.END
                if (Build.VERSION.SDK_INT >= 28) {
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
            buddy = v; buddyLp = lp
            place()
            v.setImageBitmap(f.get(11))
            runCatching { wm.addView(v, lp) }.onFailure { buddy = null }
        } else {
            place()
            runCatching { wm.updateViewLayout(buddy, buddyLp) }
        }
    }

    private fun place() {
        val f = buddyFrames ?: return
        val lp = buddyLp ?: return
        val sb = statusBarHeight()
        lp.x = dp(Prefs.batteryX(this).toFloat()).toInt()
        // karakterin oturduğu yer durum çubuğunun altı; dikey kaydırma ayarı ile
        lp.y = sb - f.floorBottom + dp(Prefs.batteryY(this).toFloat()).toInt()
    }

    private fun removeBuddy() {
        buddy?.let { runCatching { wm.removeView(it) } }
        buddy = null; buddyLp = null; buddyKey = ""
    }

    private fun animateBuddy() {
        val v = buddy ?: return
        val f = buddyFrames ?: return
        tick++
        val n = when {
            charging && level >= 100 -> if ((tick / 3) % 2 == 0) 22 else 19
            charging -> if ((tick / 2) % 2 == 0) 22 else 1          // şarjda sevinçle zıplar
            level <= 15 -> 21                                       // pil azalınca yatar
            (tick % 40) in 30..34 -> 1                              // arada bir kalkar
            else -> 11                                              // oturur
        }
        v.setImageBitmap(f.get(n))
        // nefes alıyormuş gibi hafif esneme
        v.pivotX = f.w / 2f; v.pivotY = f.h.toFloat()
        v.scaleY = 1f + (if (n == 11) 0.02f * kotlin.math.sin(tick * 0.5f) else 0f)
    }
}
