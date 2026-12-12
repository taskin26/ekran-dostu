package io.github.taskin26.ekrandostu

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.RectF
import android.graphics.Typeface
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
    private var badgeW = 0            // yüzde etiketinin genişliği (0: etiket yok)
    private var out: Bitmap? = null   // karakter + etiket birleşik görüntü
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
    }
    private val pill = Paint(Paint.ANTI_ALIAS_FLAG)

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
        val label = Prefs.batteryLabel(ctx)
        val k = "$id@$size@$label"
        if (k != key || view == null) {
            removeView()
            val f = Characters.load(ctx, id, size) ?: return
            frames = f; key = k
            text.textSize = sb * 0.62f
            badgeW = if (label) (text.measureText("%100⚡") + sb * 0.9f).toInt() else 0
            out = Bitmap.createBitmap(f.w + badgeW, f.h, Bitmap.Config.ARGB_8888)
            val v = ImageView(ctx).apply { scaleType = ImageView.ScaleType.FIT_XY }
            val p = WindowManager.LayoutParams(
                f.w + badgeW, f.h, type,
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
            v.alpha = Prefs.batteryAlpha(ctx) / 100f
            compose(if (onBar) 11 else 23)
            if (runCatching { wm.addView(v, p) }.isFailure) { view = null; lp = null; key = "" }
        } else {
            place()
            view?.alpha = Prefs.batteryAlpha(ctx) / 100f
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
        compose(n)
        if (onBar) {
            v.pivotX = badgeW + f.w / 2f; v.pivotY = f.h.toFloat()
            v.rotation = 0f
            v.scaleY = 1f + (if (n == 11) 0.02f * sin(tick * 0.5f) else 0f)
        } else {
            // tepeden asılı: hafif sarkaç
            v.pivotX = badgeW + f.w / 2f; v.pivotY = f.ceilTop.toFloat()
            // etiket varken pencere dönmesin (yazı eğilmesin); sallanma yalnız etiketsizken
            v.rotation = if (badgeW > 0 || level <= 15) 0f else sin(tick * 0.25f) * (if (charging) 8f else 3f)
        }
    }

    /** Kareyi ve pil yüzdesi etiketini tek görüntüde birleştirir. */
    private fun compose(n: Int) {
        val v = view ?: return
        val f = frames ?: return
        val b = out ?: return
        val c = Canvas(b)
        c.drawColor(0, PorterDuff.Mode.CLEAR)
        c.drawBitmap(f.get(n), badgeW.toFloat(), 0f, null)
        if (badgeW > 0) {
            val p = lp
            val sb = statusBarHeight()
            // etiketi durum çubuğu hizasına (oturma) ya da hemen altına (sarkma) yerleştir
            val h = sb * 0.82f
            val cy = if (onBar) (sb / 2f - (p?.y ?: 0)) else (f.ceilTop + h * 0.8f)
            val top = cy.coerceIn(h / 2, f.h - h / 2) - h / 2
            val r = RectF(2f, top, badgeW - 4f, top + h)
            pill.color = when {
                charging -> Color.rgb(46, 160, 90)
                level <= 15 -> Color.rgb(220, 60, 60)
                else -> Color.argb(215, 40, 40, 48)
            }
            c.drawRoundRect(r, h / 2, h / 2, pill)
            val label = "%" + level + if (charging) "⚡" else ""
            c.drawText(label, r.centerX(), r.centerY() - (text.descent() + text.ascent()) / 2, text)
        }
        v.setImageBitmap(b)
        v.invalidate()
    }
}
