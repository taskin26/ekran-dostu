package io.github.taskin26.ekrandostu

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max

/**
 * Tek bir resimden karakter: arka planı siler, resmi bozmadan eğip döndürerek
 * Shimeji karelerini (shimeN.png) üretir.
 */
object ImageCharacter {

    private fun segmenter() = SubjectSegmentation.getClient(
        SubjectSegmenterOptions.Builder().enableForegroundBitmap().build()
    )

    /** Arka plan silici modelini önceden indirtir (uygulama açılınca çağrılır). */
    fun prepare(ctx: Context) {
        runCatching {
            ModuleInstall.getClient(ctx).installModules(
                ModuleInstallRequest.newBuilder().addApi(segmenter()).build()
            )
        }
    }

    fun load(ctx: Context, uri: Uri, maxSide: Int = 1200): Bitmap? {
        val raw = runCatching { decode(ctx, uri, maxSide) }.getOrNull() ?: return null
        return raw.copy(Bitmap.Config.ARGB_8888, true)
    }

    private fun decode(ctx: Context, uri: Uri, maxSide: Int): Bitmap? {
        return if (Build.VERSION.SDK_INT >= 28) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(ctx.contentResolver, uri)) { d, info, _ ->
                d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                d.isMutableRequired = true
                val s = info.size
                val big = max(s.width, s.height)
                if (big > maxSide) {
                    val f = maxSide.toFloat() / big
                    d.setTargetSize((s.width * f).toInt().coerceAtLeast(1), (s.height * f).toInt().coerceAtLeast(1))
                }
            }
        } else {
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
            var sample = 1
            while (max(o.outWidth, o.outHeight) / sample > maxSide * 2) sample *= 2
            val b = ctx.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return null
            val big = max(b.width, b.height)
            if (big > maxSide) Bitmap.createScaledBitmap(b, b.width * maxSide / big, b.height * maxSide / big, true) else b
        }
    }

    /** Resmin kenarları zaten saydamsa (hazır PNG) arka plan silmeye gerek yok. */
    private fun alreadyCut(b: Bitmap): Boolean {
        val pts = listOf(0 to 0, b.width - 1 to 0, 0 to b.height - 1, b.width - 1 to b.height - 1, b.width / 2 to 0)
        return pts.all { (x, y) -> Color.alpha(b.getPixel(x, y)) < 20 }
    }

    /**
     * Arka planı siler. Önce Google'ın telefonda çalışan aracı, olmazsa kenar renginden temizleme.
     * Sonuç ana iş parçacığında döner; ikinci değer "yedek yöntem kullanıldı" bilgisidir.
     */
    fun cutOut(ctx: Context, src: Bitmap, done: (Bitmap?, Boolean) -> Unit) {
        if (alreadyCut(src)) { done(trim(src), false); return }
        val seg = runCatching { segmenter() }.getOrNull()
        if (seg == null) { done(trim(floodCut(src)), true); return }
        seg.process(InputImage.fromBitmap(src, 0))
            .addOnSuccessListener { r ->
                val fg = r.foregroundBitmap
                if (fg != null && hasContent(fg)) done(trim(fg), false)
                else Thread { val b = trim(floodCut(src)); android.os.Handler(android.os.Looper.getMainLooper()).post { done(b, true) } }.start()
                seg.close()
            }
            .addOnFailureListener {
                prepare(ctx)
                Thread { val b = trim(floodCut(src)); android.os.Handler(android.os.Looper.getMainLooper()).post { done(b, true) } }.start()
                seg.close()
            }
    }

    private fun hasContent(b: Bitmap): Boolean {
        val w = b.width; val h = b.height
        val px = IntArray(w * h); b.getPixels(px, 0, w, 0, 0, w, h)
        val n = px.count { (it ushr 24) > 40 }
        return n > w * h / 50
    }

    /** Kenarlardan başlayıp kenar rengine benzeyen bütün pikselleri siler (düz arka planlı resimler için). */
    private fun floodCut(src: Bitmap): Bitmap {
        val w = src.width; val h = src.height
        val px = IntArray(w * h); src.getPixels(px, 0, w, 0, 0, w, h)
        // kenar renklerinin ortalaması
        var r = 0L; var g = 0L; var bl = 0L; var n = 0
        fun sample(i: Int) { val c = px[i]; r += Color.red(c); g += Color.green(c); bl += Color.blue(c); n++ }
        for (x in 0 until w step 4) { sample(x); sample((h - 1) * w + x) }
        for (y in 0 until h step 4) { sample(y * w); sample(y * w + w - 1) }
        val br = (r / n).toInt(); val bg = (g / n).toInt(); val bb = (bl / n).toInt()
        val tol = 42
        fun near(c: Int) = abs(Color.red(c) - br) + abs(Color.green(c) - bg) + abs(Color.blue(c) - bb) < tol * 2
        val seen = BooleanArray(w * h)
        val stack = IntArray(w * h)
        var sp = 0
        fun push(i: Int) { if (!seen[i] && near(px[i])) { seen[i] = true; stack[sp++] = i } }
        for (x in 0 until w) { push(x); push((h - 1) * w + x) }
        for (y in 0 until h) { push(y * w); push(y * w + w - 1) }
        while (sp > 0) {
            val i = stack[--sp]
            px[i] = 0
            val x = i % w; val y = i / w
            if (x > 0) push(i - 1)
            if (x < w - 1) push(i + 1)
            if (y > 0) push(i - w)
            if (y < h - 1) push(i + w)
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    private fun trim(b: Bitmap): Bitmap? {
        val w = b.width; val h = b.height
        val px = IntArray(w * h); b.getPixels(px, 0, w, 0, 0, w, h)
        var l = w; var t = h; var r = -1; var bo = -1
        for (y in 0 until h) for (x in 0 until w) {
            if ((px[y * w + x] ushr 24) > 20) {
                if (x < l) l = x; if (x > r) r = x; if (y < t) t = y; if (y > bo) bo = y
            }
        }
        if (r < l || bo < t) return null
        return Bitmap.createBitmap(b, l, t, r - l + 1, bo - t + 1)
    }

    /** Kesilmiş resimden kareleri üretip yeni karakter olarak kaydeder. */
    fun save(ctx: Context, cut: Bitmap, name: String): Boolean {
        val dir = File(File(ctx.filesDir, "chars"), "r" + System.currentTimeMillis())
        if (!dir.mkdirs()) return false
        val s = 256
        val hTarget = 224f
        val k = hTarget / max(cut.width, cut.height).toFloat()
        val iw = cut.width * k
        val ih = cut.height * k
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        fun frame(n: Int, rot: Float = 0f, sx: Float = 1f, sy: Float = 1f, pivot: Char = 'f', dx: Float = 0f, dy: Float = 0f) {
            val (px, py, ax, ay) = when (pivot) {
                't' -> listOf(s / 2f + dx, 6f + dy, iw / 2, ih * 0.04f)          // tepeden tutulmuş
                'l' -> listOf(4f + iw / 2 + dx, s - 3f + dy, iw / 2, ih)          // sol duvara yaslı
                else -> listOf(s / 2f + dx, s - 3f + dy, iw / 2, ih)              // ayaklar altta
            }
            val m = Matrix()
            m.setScale(k, k)
            m.postTranslate(-ax, -ay)
            m.postScale(sx, sy)
            m.postRotate(rot)
            m.postTranslate(px, py)
            val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
            Canvas(bmp).drawBitmap(cut, m, paint)
            FileOutputStream(File(dir, "shime$n.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bmp.recycle()
        }

        return runCatching {
            frame(1)
            frame(2, rot = -4f, dy = -3f); frame(3, rot = 4f, dy = -3f)
            frame(4, rot = -10f, sx = 1.03f, sy = 0.98f)
            frame(5, pivot = 't'); frame(6, rot = -8f, pivot = 't'); frame(7, rot = 8f, pivot = 't')
            frame(8, rot = -16f, pivot = 't'); frame(9, rot = 16f, pivot = 't'); frame(10, rot = 3f, pivot = 't')
            frame(11, sx = 1.06f, sy = 0.86f)
            frame(12, rot = 3f, pivot = 'l', dy = -6f); frame(13, pivot = 'l'); frame(14, rot = -3f, pivot = 'l', dy = -10f)
            frame(18, sx = 1.12f, sy = 0.86f); frame(19, sx = 0.95f, sy = 1.05f)
            frame(20, rot = -84f, dx = iw * 0.1f + ih * 0.45f, dy = -iw * 0.5f + 6f)
            frame(21, rot = -90f, dx = ih * 0.45f, dy = -iw * 0.5f + 6f)
            frame(22, sx = 0.96f, sy = 1.04f, dy = -4f)
            frame(23, pivot = 't'); frame(24, rot = -5f, pivot = 't'); frame(25, rot = 5f, pivot = 't')
            File(dir, "name.txt").writeText(name.ifBlank { "Karakterim" })
            true
        }.getOrElse {
            dir.deleteRecursively()
            false
        }
    }
}
