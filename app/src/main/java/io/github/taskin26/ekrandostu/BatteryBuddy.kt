package io.github.taskin26.ekrandostu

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
import android.widget.ImageView
import kotlin.math.sin

/**
 * Pil karakteri. İki biçimde çalışır:
 * - onBar = true (erişilebilirlik katmanı): durum çubuğunun içinde, pilin yanında oturur.
 * - onBar = false (normal ekran üstü katman): durum çubuğunun altından, pilin altında sarkar.
 */
class BatteryBuddy(private val ctx: Context, private val wm: WindowManager, private val type: Int, private val onBar: Boolean) {

    private val handler = Handler(Looper.getMainLooper())
    private var view: ImageView? = null
    private var lp: WindowManager.LayoutParams? = null
    private var frames: Frames? = null
    private var key = ""
    private var level = 50
    private var charging = false
    private var tick = 0
    private var running = false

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
            if (!running) return
            animate()
            handler.postDelayed(this, 200)
        }
    }

    fun start() {
        if (running) return
        running = true
        runCatching { ctx.registerReceiver(battery, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) }
        refresh()
        handler.post(loop)
    }

    fun stop() {
        running = false
        handler.removeCallbacks(loop)
        runCatching { ctx.unregisterReceiver(battery) }
        removeView()
    }

    /** Ekran kapalıyken animasyonu durdurur (pencere kalır). */
    fun pause(p: Boolean) {
        handler.removeCallbacks(loop)
        if (!p && running) handler.post(loop)
    }

    private fun dp(v: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, ctx.resources.displayMetrics)

    private fun statusBarHeight(): Int {
        val r = ctx.resources
        val id = r.getIdentifier("status_bar_height", "dimen", "android")
        return if (id > 0) r.getDimensionPixelSize(id) else dp(24f).toInt()
    }

    fun refresh() {
        if (!Prefs.batteryBuddy(ctx)) { removeView(); return }
        val id = Prefs.batteryChar(ctx).takeIf { it.isNotEmpty() && Characters.exists(ctx, it) }
            ?: Prefs.active(ctx).firstOrNull() ?: "b:pamuk"
        val sb = statusBarHeight()
        val size = (sb * Prefs.batterySize(ctx) / 100f).toInt().coerceAtLeast(16)
        val k = "$id@$size"
        if (k != key || view == null) {
            removeView()
            val f = Characters.load(ctx, id, size) ?: return
            frames = f; key = k
            val v = ImageView(ctx).apply { scaleType = ImageView.ScaleType.FIT_XY }
            val p = WindowManager.LayoutParams(
                f.w, f.h, type,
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
            view = v; lp = p
            place()
            v.setImageBitmap(f.get(if (onBar) 11 else 23))
            if (runCatching { wm.addView(v, p) }.isFailure) { view = null; lp = null; key = "" }
        } else {
            place()
            runCatching { wm.updateViewLayout(view, lp) }
        }
    }

    private fun place() {
        val f = frames ?: return
        val p = lp ?: return
        val sb = statusBarHeight()
        p.x = dp(Prefs.batteryX(ctx).toFloat()).toInt()
        val dy = dp(Prefs.batteryY(ctx).toFloat()).toInt()
        p.y = if (onBar) {
            sb - f.floorBottom + dy                 // durum çubuğunun içinde oturur
        } else {
            sb - f.ceilTop + dy                     // durum çubuğunun alt kenarından sarkar
        }
    }

    private fun removeView() {
        view?.let { runCatching { wm.removeView(it) } }
        view = null; lp = null; key = ""
    }

    private fun animate() {
        val v = view ?: return
        val f = frames ?: return
        tick++
        val n = if (onBar) when {
            charging && level >= 100 -> if ((tick / 3) % 2 == 0) 22 else 19
            charging -> if ((tick / 2) % 2 == 0) 22 else 1
            level <= 15 -> 21
            (tick % 40) in 30..34 -> 1
            else -> 11
        } else when {
            charging -> intArrayOf(25, 23, 24, 23)[(tick / 2) % 4]   // şarjda neşeyle sallanır
            level <= 15 -> 5                                         // pil azalınca sarkıp kalır
            (tick % 50) in 40..47 -> intArrayOf(24, 23, 25, 23)[(tick / 2) % 4]
            else -> 23
        }
        v.setImageBitmap(f.get(n))
        if (onBar) {
            v.pivotX = f.w / 2f; v.pivotY = f.h.toFloat()
            v.rotation = 0f
            v.scaleY = 1f + (if (n == 11) 0.02f * sin(tick * 0.5f) else 0f)
        } else {
            // tepeden asılı: hafif sarkaç
            v.pivotX = f.w / 2f; v.pivotY = f.ceilTop.toFloat()
            v.rotation = if (level <= 15) 0f else sin(tick * 0.25f) * (if (charging) 8f else 3f)
        }
    }
}
