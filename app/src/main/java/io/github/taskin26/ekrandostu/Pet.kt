package io.github.taskin26.ekrandostu

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.ImageView
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/** Ekranın kullanılabilir alanı (piksel). */
data class Area(val width: Int, val top: Int, val ground: Int)

interface PetHost {
    val area: Area
    val climbEnabled: Boolean
    val ceilingEnabled: Boolean
}

/**
 * Tek bir karakter: kendi küçük penceresi, durumu ve hareketi.
 * Kareler Shimeji numaralandırmasındadır, resimler sola bakar.
 */
@SuppressLint("ClickableViewAccessibility")
class Pet(
    ctx: Context,
    private val wm: WindowManager,
    val charId: String,
    private val f: Frames,
    private val host: PetHost,
    windowType: Int = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
) {

    private enum class S { STAND, WALK, SIT, SPRAWL, CREEP, JUMP, FALL, BOUNCE, DRAG, WALL_HOLD, WALL_CLIMB, CEIL_HOLD, CEIL_WALK }

    private val view = ImageView(ctx).apply { scaleType = ImageView.ScaleType.FIT_XY }
    private val lp = WindowManager.LayoutParams(
        f.w, f.h,
        windowType,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        if (Build.VERSION.SDK_INT >= 28) {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }

    // 128 piksellik standart Shimeji karesine göre ölçek
    private val k = f.h / 128f
    private val rnd = Random(System.nanoTime())

    private var s = S.FALL
    private var t = 0          // durumda geçen tik
    private var dur = 0        // durumun süresi (tik)
    private var dir = if (rnd.nextBoolean()) -1 else 1   // -1 sola, 1 sağa
    private var wx = 0f        // pencerenin sol üst köşesi
    private var wy = 0f
    private var vx = 0f
    private var vy = 0f
    private var shownFrame = -1
    private var shownFlip = false
    private var onRightWall = false
    private var swing = 0f       // tutulunca sarkaç açısı
    private var swingV = 0f

    // sürükleme
    private var downX = 0f; private var downY = 0f
    private var lastX = 0f; private var lastY = 0f; private var lastT = 0L
    private var fingerVx = 0f; private var fingerVy = 0f
    private var dragging = false
    private val slop = ViewConfiguration.get(ctx).scaledTouchSlop

    init {
        val a = host.area
        wx = rnd.nextInt((a.width - f.w).coerceAtLeast(1)).toFloat()
        wy = (a.top - f.h).toFloat()  // yukarıdan düşerek gelir
        view.setOnTouchListener { _, e -> onTouch(e) }
        show(4, false)
        lp.x = wx.toInt(); lp.y = wy.toInt()
        wm.addView(view, lp)
    }

    fun remove() {
        runCatching { wm.removeView(view) }
    }

    // ---------- dokunma ----------

    private fun onTouch(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = e.rawX; downY = e.rawY
                lastX = e.rawX; lastY = e.rawY; lastT = e.eventTime
                fingerVx = 0f; fingerVy = 0f
                dragging = false
            }
            MotionEvent.ACTION_MOVE -> {
                if (!dragging && hypot(e.rawX - downX, e.rawY - downY) > slop) {
                    dragging = true
                    go(S.DRAG, Int.MAX_VALUE)
                }
                val dt = (e.eventTime - lastT).coerceAtLeast(1)
                // tik başına hız (1 tik = 40 ms), yumuşatılmış
                fingerVx = fingerVx * 0.5f + (e.rawX - lastX) / dt * 40f * 0.5f
                fingerVy = fingerVy * 0.5f + (e.rawY - lastY) / dt * 40f * 0.5f
                lastX = e.rawX; lastY = e.rawY; lastT = e.eventTime
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (dragging) {
                    dragging = false
                    // fırlatma
                    vx = fingerVx.coerceIn(-30 * k, 30 * k)
                    vy = fingerVy.coerceIn(-30 * k, 30 * k)
                    go(S.FALL, Int.MAX_VALUE)
                } else if (e.actionMasked == MotionEvent.ACTION_UP) {
                    tap()
                }
            }
        }
        return true
    }

    private fun tap() {
        when (s) {
            S.WALL_HOLD, S.WALL_CLIMB, S.CEIL_HOLD, S.CEIL_WALK -> letGo()
            S.FALL, S.JUMP, S.DRAG -> {}
            else -> { vy = -14 * k; vx = dir * 2 * k; go(S.JUMP, Int.MAX_VALUE) }
        }
    }

    // ---------- durum makinesi ----------

    private fun go(next: S, ticks: Int) {
        s = next; t = 0; dur = ticks
    }

    private fun ground() = host.area.ground - f.floorBottom.toFloat()

    private fun letGo() {
        vx = when (s) {
            S.WALL_HOLD, S.WALL_CLIMB -> if (onRightWall) -3 * k else 3 * k
            else -> 0f
        }
        vy = 0f
        if (s == S.WALL_HOLD || s == S.WALL_CLIMB) dir = if (onRightWall) -1 else 1
        go(S.FALL, Int.MAX_VALUE)
    }

    private fun decideOnFloor() {
        val r = rnd.nextFloat()
        when {
            r < 0.40f -> { if (rnd.nextFloat() < 0.3f) dir = -dir; go(S.WALK, rnd.nextInt(50, 250)) }
            r < 0.58f -> go(S.STAND, rnd.nextInt(25, 100))
            r < 0.72f -> go(S.SIT, rnd.nextInt(100, 400))
            r < 0.80f -> go(S.SPRAWL, rnd.nextInt(75, 250))
            r < 0.86f -> go(S.CREEP, rnd.nextInt(50, 150))
            r < 0.90f -> { vy = -14 * k; vx = dir * 2 * k; go(S.JUMP, Int.MAX_VALUE) }
            else -> go(S.WALK, 2000) // duvara kadar yürü
        }
    }

    /** Her 40 ms'de bir çağrılır. */
    fun tick() {
        val a = host.area
        t++
        val walkSpeed = 2f * k
        when (s) {
            S.STAND, S.SIT, S.SPRAWL -> {
                wy = ground()
                if (t >= dur) decideOnFloor()
            }
            S.WALK, S.CREEP -> {
                wy = ground()
                val speed = if (s == S.WALK) walkSpeed else if ((t / 14) % 2 == 0) walkSpeed * 0.5f else 0f
                wx += dir * speed
                val leftEdge = wx + f.floorLeft
                val rightEdge = wx + f.w - f.floorLeft
                val hitLeft = dir < 0 && leftEdge <= 0
                val hitRight = dir > 0 && rightEdge >= a.width
                if (hitLeft || hitRight) {
                    if (s == S.WALK && host.climbEnabled && f.canClimb && rnd.nextFloat() < 0.6f) {
                        onRightWall = hitRight
                        go(S.WALL_HOLD, 20)
                    } else {
                        dir = -dir
                    }
                } else if (t >= dur) decideOnFloor()
            }
            S.JUMP, S.FALL -> {
                vy = (vy + 1.0f * k).coerceAtMost(40 * k)
                vx *= 0.99f
                wx += vx; wy += vy
                // yan duvarlardan sek
                if (wx + f.floorLeft < 0 && vx < 0) { wx = -f.floorLeft.toFloat(); vx = -vx * 0.5f }
                if (wx + f.w - f.floorLeft > a.width && vx > 0) { wx = (a.width - f.w + f.floorLeft).toFloat(); vx = -vx * 0.5f }
                if (vx > 0.5f) dir = 1 else if (vx < -0.5f) dir = -1
                if (wy >= ground() && vy >= 0) {
                    wy = ground(); vx = 0f; vy = 0f
                    go(S.BOUNCE, 8)
                }
            }
            S.BOUNCE -> {
                wy = ground()
                if (t >= dur) go(S.STAND, rnd.nextInt(10, 40))
            }
            S.DRAG -> {
                wx = lastX - f.w / 2f
                wy = lastY - f.dragTop - f.h * 0.06f
                fingerVx *= 0.8f; fingerVy *= 0.8f
            }
            S.WALL_HOLD, S.WALL_CLIMB -> {
                wx = if (onRightWall) (a.width - f.w + f.wallLeft).toFloat() else -f.wallLeft.toFloat()
                if (s == S.WALL_CLIMB) {
                    val phase = (t / 8) % 3
                    if (phase != 2) wy -= 1.5f * k
                }
                if (wy + f.ceilTop <= a.top) {
                    if (host.ceilingEnabled && f.canCeiling) {
                        wy = (a.top - f.ceilTop).toFloat()
                        dir = if (onRightWall) -1 else 1
                        wx = if (onRightWall) (a.width - f.w).toFloat() else 0f
                        go(S.CEIL_HOLD, rnd.nextInt(20, 60))
                    } else {
                        wy = (a.top - f.ceilTop).toFloat()
                        if (s == S.WALL_CLIMB) go(S.WALL_HOLD, rnd.nextInt(25, 80)) else if (t >= dur) letGo()
                    }
                } else if (wy > ground()) {
                    wy = ground()
                } else if (t >= dur) {
                    val r = rnd.nextFloat()
                    when {
                        r < 0.3f -> go(S.WALL_HOLD, rnd.nextInt(25, 100))
                        r < 0.42f -> letGo()
                        else -> go(S.WALL_CLIMB, rnd.nextInt(50, 150))
                    }
                }
            }
            S.CEIL_HOLD, S.CEIL_WALK -> {
                wy = (a.top - f.ceilTop).toFloat()
                if (s == S.CEIL_WALK) {
                    val phase = (t / 8) % 3
                    if (phase != 2) wx += dir * 1.5f * k
                    if (dir < 0 && wx <= 0) { wx = 0f; dir = 1 }
                    if (dir > 0 && wx + f.w >= a.width) { wx = (a.width - f.w).toFloat(); dir = -1 }
                }
                if (t >= dur) {
                    val r = rnd.nextFloat()
                    when {
                        r < 0.3f -> letGo()
                        r < 0.55f -> go(S.CEIL_HOLD, rnd.nextInt(25, 100))
                        else -> go(S.CEIL_WALK, rnd.nextInt(50, 200))
                    }
                }
            }
        }
        // ekrandan taşmasın (döndürme vb. sonrasında)
        if (s != S.DRAG && s != S.WALL_HOLD && s != S.WALL_CLIMB) {
            wx = wx.coerceIn(-f.floorLeft.toFloat(), (a.width - f.w + f.floorLeft).toFloat().coerceAtLeast(0f))
        }
        if (s == S.STAND || s == S.SIT || s == S.WALK) {
            if (wy > ground() + 1) wy = ground()
        }
        draw()
        place()
    }

    private fun draw() {
        val n = when (s) {
            S.STAND -> 1
            S.WALK -> f.walk?.let { it[(t / 6) % it.size] } ?: intArrayOf(1, 2, 1, 3)[(t / 6) % 4]
            S.SIT -> 11
            S.SPRAWL -> 21
            S.CREEP -> if ((t / 14) % 2 == 0) 20 else 21
            S.JUMP -> if (vy < 0) 22 else 4
            S.FALL -> 4
            S.BOUNCE -> if (t < 4) 18 else 19
            S.DRAG -> when {
                fingerVx < -6 * k -> 8
                fingerVx < -2 * k -> 6
                fingerVx > 6 * k -> 9
                fingerVx > 2 * k -> 7
                else -> 5
            }
            S.WALL_HOLD -> 13
            S.WALL_CLIMB -> intArrayOf(14, 12, 13)[(t / 8) % 3]
            S.CEIL_HOLD -> 23
            S.CEIL_WALK -> intArrayOf(25, 23, 24)[(t / 8) % 3]
        }
        val flip = when (s) {
            S.WALL_HOLD, S.WALL_CLIMB -> onRightWall
            S.DRAG -> false
            else -> dir > 0
        }
        if (f.image) {
            show(imageFrame(), flip)
            imageMotion(flip)
        } else {
            show(n, flip)
            if (f.lively) imageMotion(flip, mild = true)
        }
    }

    // ---------- tek resimli karakterlerin canlandırılması ----------

    private fun imageFrame() = when (s) {
        S.SIT -> 11
        S.SPRAWL, S.CREEP -> 21
        S.DRAG -> 5
        S.WALL_HOLD, S.WALL_CLIMB -> 13
        S.CEIL_HOLD, S.CEIL_WALK -> 23
        S.BOUNCE -> if (t < 4) 18 else 19
        else -> 1
    }

    private fun imageMotion(flip: Boolean, mild: Boolean = false) {
        val ph = t.toFloat()
        var rot = 0f
        var sx = 1f
        var sy = 1f
        var ty = 0f
        var top = false
        when (s) {
            S.WALK -> {
                // kareler adımları gösteriyorsa yalnızca hafif yaylanma
                val w = sin(ph * (if (mild) 0.45f else 0.45f))
                rot = w * (if (mild) 2.5f else 8f)
                ty = -abs(w) * f.h * (if (mild) 0.025f else 0.05f)
                sy = 1f + abs(w) * (if (mild) 0.015f else 0.03f)
            }
            S.STAND -> {
                val b = sin(ph * 0.18f)
                sy = 1f + b * 0.025f; sx = 1f - b * 0.012f
                rot = sin(ph * 0.05f) * 2f
            }
            S.SIT -> { sy = 1f + sin(ph * 0.12f) * 0.02f }
            S.SPRAWL -> { sy = 1f + sin(ph * 0.1f) * 0.04f }
            S.CREEP -> { sx = 1f + sin(ph * 0.45f) * 0.06f }
            S.JUMP -> { if (vy < 0) { sy = 1.08f; sx = 0.94f } else { rot = sin(ph * 0.6f) * 6f } }
            S.FALL -> { rot = (vx * 1.5f).coerceIn(-25f, 25f) + sin(ph * 0.7f) * 7f; sy = 1.04f; sx = 0.97f }
            S.BOUNCE -> {}
            S.DRAG -> {
                // sarkaç: parmağın hızı iter, yerçekimi geri çeker
                swingV += -swing * 0.08f - fingerVx / k * 0.35f
                swingV *= 0.9f
                swing = (swing + swingV).coerceIn(-40f, 40f)
                rot = swing; top = true
            }
            S.WALL_CLIMB -> { rot = sin(ph * 0.5f) * 6f; ty = sin(ph * 0.5f) * f.h * 0.015f }
            S.WALL_HOLD -> { rot = sin(ph * 0.1f) * 2f }
            S.CEIL_WALK -> { rot = sin(ph * 0.4f) * 10f; top = true }
            S.CEIL_HOLD -> { rot = sin(ph * 0.12f) * 4f; top = true }
        }
        if (s != S.DRAG) { swing = 0f; swingV = 0f }
        view.pivotX = f.w / 2f
        view.pivotY = if (top) f.h * 0.05f else f.h.toFloat()
        view.rotation = rot
        view.scaleX = (if (flip) -1f else 1f) * sx
        view.scaleY = sy
        view.translationY = ty
    }

    private fun show(n: Int, flip: Boolean) {
        if (n != shownFrame) {
            view.setImageBitmap(f.get(n))
            shownFrame = n
        }
        if (flip != shownFlip) {
            view.scaleX = if (flip) -1f else 1f
            shownFlip = flip
        }
    }

    private fun place() {
        val x = wx.toInt()
        val y = wy.toInt()
        if (x != lp.x || y != lp.y) {
            lp.x = x; lp.y = y
            runCatching { wm.updateViewLayout(view, lp) }
        }
    }
}
