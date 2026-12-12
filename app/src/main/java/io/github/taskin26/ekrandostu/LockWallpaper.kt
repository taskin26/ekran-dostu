package io.github.taskin26.ekrandostu

import android.app.KeyguardManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Shader
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.util.TypedValue
import android.view.SurfaceHolder
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * Hareketli duvar kâğıdı: kilit ekranında karakterleri duvar kâğıdının üstünde gezdirir.
 * Kilit açıkken yalnızca arka plan resmini gösterir (orada ekran üstü karakterler var).
 */
class LockWallpaper : WallpaperService() {

    override fun onCreateEngine(): Engine = PetEngine()

    inner class PetEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private var visible = false
        private var w = 0
        private var h = 0
        private val pets = mutableListOf<WPet>()
        private var petsKey = ""
        private var bg: Bitmap? = null
        private var bgStamp = -1L
        private val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        private val km by lazy { getSystemService(KeyguardManager::class.java) }

        private val loop = object : Runnable {
            override fun run() {
                if (!visible) return
                val moving = drawFrame()
                handler.postDelayed(this, if (moving) 40L else 600L)
            }
        }

        override fun onVisibilityChanged(v: Boolean) {
            if (v && !visible && km.isKeyguardLocked) lockIndex++   // her kilit ekranı açılışında sıradaki resim
            visible = v
            handler.removeCallbacks(loop)
            if (v) handler.post(loop)
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            w = width; h = height
            bgStamp = -1L
            drawFrame()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            visible = false
            handler.removeCallbacks(loop)
            super.onSurfaceDestroyed(holder)
        }

        override fun onDestroy() {
            handler.removeCallbacks(loop)
            super.onDestroy()
        }

        private fun ground() = h * 0.93f

        private fun syncPets() {
            val ctx = this@LockWallpaper
            val ids = Prefs.active(ctx).ifEmpty { listOf("b:pamuk") }.take(6)
            val size = Prefs.size(ctx)
            val key = ids.joinToString("|") + "@" + size
            if (key == petsKey) return
            petsKey = key
            pets.clear()
            val px = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, size.toFloat(), resources.displayMetrics).toInt()
            val cache = HashMap<String, Frames>()
            for (id in ids) {
                val f = cache[id] ?: Characters.load(ctx, id, px)?.also { cache[id] = it } ?: continue
                pets += WPet(f, w)
            }
        }

        private var lockIndex = 0
        private var shownPath = ""

        /** Ana ekran: ana.jpg; kilit ekranı: kilit_*.jpg sırayla (her kilitlenişte bir sonraki). */
        private fun bgFiles(locked: Boolean): List<File> {
            val dir = File(filesDir, "duvar")
            val old = File(filesDir, "duvar.jpg")
            val home = File(dir, "ana.jpg")
            val locks = dir.listFiles { f -> f.name.startsWith("kilit_") }?.sortedBy { it.name }.orEmpty()
            val homeList = listOf(home, old).filter { it.exists() }
            return if (locked) locks.ifEmpty { homeList } else homeList.ifEmpty { locks }
        }

        private fun loadBg() {
            if (w == 0) return
            val locked = km.isKeyguardLocked
            val files = bgFiles(locked)
            val file = if (files.isEmpty()) null else files[if (locked) lockIndex % files.size else 0]
            val key = file?.let { it.path + it.lastModified() } ?: ""
            if (key == shownPath && bgStamp != -1L) return
            shownPath = key; bgStamp = 0L
            bg?.recycle()
            bg = file?.let { f -> runCatching { BitmapFactory.decodeFile(f.path) }.getOrNull() }
        }

        private fun drawBg(c: Canvas) {
            loadBg()
            val b = bg
            if (b != null) {
                // ortadan kırparak ekranı doldur
                val s = max(w.toFloat() / b.width, h.toFloat() / b.height)
                val sw = (w / s).toInt(); val sh = (h / s).toInt()
                val sx = (b.width - sw) / 2; val sy = (b.height - sh) / 2
                c.drawBitmap(b, Rect(sx, sy, sx + sw, sy + sh), Rect(0, 0, w, h), paint)
            } else {
                val p = Paint()
                p.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), 0xFF1B1D3A.toInt(), 0xFF4A2B5E.toInt(), Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
            }
        }

        /** Bir kare çizer; karakterler hareket ediyorsa true. */
        private fun drawFrame(): Boolean {
            if (w == 0 || h == 0) return false
            val holder = surfaceHolder
            val c = runCatching { holder.lockCanvas() }.getOrNull() ?: return false
            var moving = false
            try {
                drawBg(c)
                val ctx = this@LockWallpaper
                // erişilebilirlik katmanı kilit ekranında zaten gerçek karakterleri gösteriyorsa ikinci kopya çizme
                val a11yOnLock = PetAccessibility.isOn() && Prefs.a11yPets(ctx) && Prefs.active(ctx).isNotEmpty()
                val show = Prefs.lockPets(ctx) && km.isKeyguardLocked && !a11yOnLock
                if (show) {
                    syncPets()
                    val g = ground()
                    for (p in pets) { p.tick(w); p.draw(c, paint, g) }
                    moving = pets.isNotEmpty()
                }
            } finally {
                runCatching { holder.unlockCanvasAndPost(c) }
            }
            return moving
        }
    }

    /** Duvar kâğıdındaki sade karakter: yürür, durur, oturur, uzanır, zıplar. */
    class WPet(private val f: Frames, width: Int) {
        private enum class S { STAND, WALK, SIT, SPRAWL, JUMP }
        private val rnd = Random(System.nanoTime())
        private val k = f.h / 128f
        private var x = rnd.nextInt(f.w, max(f.w + 1, width - f.w)).toFloat()
        private var dir = if (rnd.nextBoolean()) 1 else -1
        private var s = S.STAND
        private var t = 0
        private var dur = rnd.nextInt(20, 80)
        private var lift = 0f
        private var vy = 0f

        private fun go(n: S, d: Int) { s = n; t = 0; dur = d }

        fun tick(width: Int) {
            t++
            when (s) {
                S.WALK -> {
                    x += dir * 2f * k
                    val left = x - f.w / 2f + f.floorLeft
                    val right = x + f.w / 2f - f.floorLeft
                    if (dir < 0 && left <= 0) dir = 1
                    if (dir > 0 && right >= width) dir = -1
                }
                S.JUMP -> {
                    vy -= 1f * k; lift += vy
                    if (lift <= 0f) { lift = 0f; go(S.STAND, rnd.nextInt(15, 40)) }
                }
                else -> {}
            }
            if (s != S.JUMP && t >= dur) {
                val r = rnd.nextFloat()
                when {
                    r < 0.45f -> { if (rnd.nextFloat() < 0.3f) dir = -dir; go(S.WALK, rnd.nextInt(60, 250)) }
                    r < 0.65f -> go(S.STAND, rnd.nextInt(25, 100))
                    r < 0.82f -> go(S.SIT, rnd.nextInt(100, 300))
                    r < 0.93f -> go(S.SPRAWL, rnd.nextInt(80, 250))
                    else -> { vy = 13f * k; lift = 0.01f; go(S.JUMP, Int.MAX_VALUE) }
                }
            }
        }

        fun draw(c: Canvas, paint: Paint, ground: Float) {
            var bob = 0f
            val n = if (f.image) {
                if (s == S.WALK) bob = abs(sin(t * 0.45f)) * f.h * 0.05f
                when (s) { S.SIT -> 11; S.SPRAWL -> 21; else -> 1 }
            } else when (s) {
                S.STAND -> 1
                S.WALK -> f.walk?.let { it[(t / 6) % it.size] } ?: intArrayOf(1, 2, 1, 3)[(t / 6) % 4]
                S.SIT -> 11
                S.SPRAWL -> 21
                S.JUMP -> if (vy > 0) 22 else 4
            }
            val bmp = f.get(n)
            val left = x - f.w / 2f
            val top = ground - f.floorBottom - lift - bob
            c.save()
            if (dir > 0) c.scale(-1f, 1f, x, 0f)
            c.drawBitmap(bmp, left, top, paint)
            c.restore()
        }
    }
}
