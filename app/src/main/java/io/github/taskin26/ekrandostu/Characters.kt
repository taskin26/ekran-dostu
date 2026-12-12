package io.github.taskin26.ekrandostu

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.InputStream
import java.util.zip.ZipInputStream

data class CharInfo(val id: String, val name: String, val builtIn: Boolean)

/** Bir karakterin ekran boyutuna ölçeklenmiş kareleri ve hizalama ölçüleri. */
class Frames(
    val bitmaps: Map<Int, Bitmap>,
    val boxes: Map<Int, Rect>,
    val w: Int,
    val h: Int,
    /** Tek resimden yapılmış karakter: hareket kodla canlandırılır. */
    val image: Boolean = false,
    /** Pakete özel yürüyüş kareleri (adim.txt, ör. "2,3,15,16"); yoksa standart 1,2,1,3. */
    val walk: IntArray? = null,
    /** Karelerin üstüne hafif kod hareketi (sallanma, nefes, tırmanırken kıpırdanma). */
    val lively: Boolean = false,
) {
    fun has(vararg n: Int) = n.all { bitmaps.containsKey(it) }
    fun get(n: Int): Bitmap = bitmaps[n] ?: bitmaps.getValue(1)
    private fun boxOf(n: Int) = boxes[n] ?: boxes.getValue(1)

    /** Yerdeyken ayakların hizası (görünen kısmın altı). */
    val floorBottom: Int = listOf(1, 2, 3, 11, 18, 19, 20, 21).filter { it in bitmaps }.maxOf { boxOf(it).bottom }
    /** Sola bakarken görünen kısmın sol kenarı (yürürken duvara değme). */
    val floorLeft: Int = listOf(1, 2, 3).filter { it in bitmaps }.minOf { boxOf(it).left }
    /** Duvara tutunurken görünen kısmın sol kenarı. */
    val wallLeft: Int = listOf(12, 13, 14).filter { it in bitmaps }.minOfOrNull { boxOf(it).left } ?: 0
    /** Tavana tutunurken görünen kısmın üstü. */
    val ceilTop: Int = listOf(23, 24, 25).filter { it in bitmaps }.minOfOrNull { boxOf(it).top } ?: 0
    /** Tutulup taşınırken görünen kısmın üstü. */
    val dragTop: Int = listOf(5, 6, 7, 8, 9, 10).filter { it in bitmaps }.minOfOrNull { boxOf(it).top } ?: boxOf(1).top
    val canClimb = has(12, 13, 14)
    val canCeiling = has(23, 24, 25)
}

object Characters {
    private val BUILT_IN = listOf(
        "pamuk", "tarcin", "duman", "karabas", "ponpon", "boncuk", "pofuduk", "kizil", "minnos", "cadi", "kral", "kaptan", "bahar", "kis", "profesor", "ninja", "seker", "gece", "gunes", "lokum", "superpati", "astroponpon", "korsankarabas", "buyucufare", "ascoboncuk", "djkizil", "prensespamuk", "partipanda", "aslankral", "aslan", "kaplan", "koala", "findik", "superfare", "astrokedi", "korsankaplan", "ninjapanda", "rockaslan", "kartavsan", "cicekkoala", "sporkopek", "sihirbaztilki", "prenskaplan", "dogumgunu", "dedektif", "kispanda", "ascifare", "kahramanpanda", "cici", "beyazkaplan", "djkoala", "kralicetavsan", "uzaykopek", "korsantilki",
    )
    private val SHIME = Regex("(?i)(?:^|/)shime(\\d+)\\.png$")
    private const val MAX_FRAME = 46
    private const val MAX_BYTES = 4 * 1024 * 1024

    private fun customDir(ctx: Context) = File(ctx.filesDir, "chars").apply { mkdirs() }

    fun list(ctx: Context): List<CharInfo> {
        val builtIn = BUILT_IN.map { key ->
            val name = runCatching { ctx.assets.open("chars/$key/name.txt").use { it.readBytes().toString(Charsets.UTF_8) } }
                .getOrDefault(key)
            CharInfo("b:$key", name.trim(), true)
        }
        val custom = customDir(ctx).listFiles().orEmpty()
            .filter { File(it, "shime1.png").exists() }
            .sortedBy { it.name }
            .map { dir ->
                val nameFile = File(dir, "name.txt")
                val name = if (nameFile.exists()) nameFile.readText().trim() else dir.name
                CharInfo("c:${dir.name}", name, false)
            }
        return builtIn + custom
    }

    fun exists(ctx: Context, id: String) = list(ctx).any { it.id == id }

    private fun open(ctx: Context, id: String, n: Int): InputStream? {
        val key = id.substringAfter(':')
        return if (id.startsWith("b:")) {
            runCatching { ctx.assets.open("chars/$key/shime$n.png") }.getOrNull()
        } else {
            File(customDir(ctx), "$key/shime$n.png").takeIf { it.exists() }?.inputStream()
        }
    }

    fun thumbnail(ctx: Context, id: String): Bitmap? = open(ctx, id, 1)?.use { BitmapFactory.decodeStream(it) }

    /** Kareleri yükler; boy, karakterin piksel cinsinden yüksekliği. */
    fun load(ctx: Context, id: String, heightPx: Int): Frames? {
        val first = thumbnail(ctx, id) ?: return null
        val scale = heightPx.toFloat() / first.height
        val w = (first.width * scale).toInt().coerceAtLeast(8)
        val h = heightPx.coerceAtLeast(8)
        first.recycle()
        val bitmaps = HashMap<Int, Bitmap>()
        val boxes = HashMap<Int, Rect>()
        for (n in 1..MAX_FRAME) {
            val raw = open(ctx, id, n)?.use { BitmapFactory.decodeStream(it) } ?: continue
            val bmp = Bitmap.createScaledBitmap(raw, w, h, true)
            if (bmp != raw) raw.recycle()
            bitmaps[n] = bmp
            boxes[n] = visibleBox(bmp)
        }
        if (1 !in bitmaps) return null
        val adim = File(customDir(ctx), id.substringAfter(':') + "/adim.txt")
        val walk = if (id.startsWith("c:") && adim.exists()) {
            adim.readText().split(',', ' ', '\n').mapNotNull { it.trim().toIntOrNull() }.filter { it in bitmaps }
                .takeIf { it.size >= 2 }?.toIntArray()
        } else null
        val lively = id.startsWith("c:") && File(customDir(ctx), id.substringAfter(':') + "/canli.txt").exists()
        return Frames(bitmaps, boxes, w, h, image = id.startsWith("c:r"), walk = walk, lively = lively)
    }

    private fun visibleBox(b: Bitmap): Rect {
        val w = b.width
        val h = b.height
        val px = IntArray(w * h)
        b.getPixels(px, 0, w, 0, 0, w, h)
        var l = w; var t = h; var r = 0; var bo = 0
        for (y in 0 until h) {
            val row = y * w
            for (x in 0 until w) {
                if ((px[row + x] ushr 24) > 40) {
                    if (x < l) l = x
                    if (x > r) r = x
                    if (y < t) t = y
                    if (y > bo) bo = y
                }
            }
        }
        return if (r < l) Rect(0, 0, w, h) else Rect(l, t, r + 1, bo + 1)
    }

    fun delete(ctx: Context, id: String) {
        if (!id.startsWith("c:")) return
        File(customDir(ctx), id.substringAfter(':')).deleteRecursively()
    }

    /**
     * Seçilen dosyaları içe aktarır: Shimeji .zip paketleri (içinde img/Ad/shime1.png ...)
     * ya da doğrudan seçilmiş shime1.png, shime2.png ... dosyaları. Eklenen karakter sayısını döndürür.
     */
    fun import(ctx: Context, uris: List<Uri>): Int {
        val groups = LinkedHashMap<String, HashMap<Int, ByteArray>>()
        val groupNames = HashMap<String, String>()
        val walkSpec = HashMap<String, String>()
        val livelyPacks = HashSet<String>()
        val singleImage = HashSet<String>()   // tek resimden üretilmiş paketler (tek.txt): hareket kodla canlandırılır
        val loose = HashMap<Int, ByteArray>()
        for (uri in uris) {
            val fileName = displayName(ctx, uri)
            val m = SHIME.find(fileName)
            if (m != null) {
                ctx.contentResolver.openInputStream(uri)?.use { readLimited(it) }?.let { loose[m.groupValues[1].toInt()] = it }
                continue
            }
            if (fileName.lowercase().endsWith(".png")) continue
            val zipName = fileName.substringBeforeLast('.').ifBlank { "Karakter" }
            runCatching {
                ctx.contentResolver.openInputStream(uri)?.use { input ->
                    val zip = ZipInputStream(input)
                    while (true) {
                        val e = zip.nextEntry ?: break
                        if (e.isDirectory) continue
                        val path = e.name.replace('\\', '/')
                        if (path.substringAfterLast('/').equals("canli.txt", true)) {
                            livelyPacks += "$uri|" + path.substringBeforeLast('/', "")
                            continue
                        }
                        if (path.substringAfterLast('/').equals("adim.txt", true)) {
                            val txt = readLimited(zip)?.toString(Charsets.UTF_8)?.take(200) ?: "2,3"
                            walkSpec["$uri|" + path.substringBeforeLast('/', "")] = txt
                            continue
                        }
                        if (path.substringAfterLast('/').equals("tek.txt", true)) {
                            singleImage += "$uri|" + path.substringBeforeLast('/', "")
                            continue
                        }
                        val mm = SHIME.find(path) ?: continue
                        val n = mm.groupValues[1].toInt()
                        if (n !in 1..MAX_FRAME) continue
                        val parent = path.substringBeforeLast('/', "")
                        val key = "$uri|$parent"
                        val bytes = readLimited(zip) ?: continue
                        groups.getOrPut(key) { HashMap() }[n] = bytes
                        val last = parent.substringAfterLast('/')
                        groupNames[key] = if (last.isBlank() || last.equals("img", true)) zipName else last
                    }
                }
            }
        }
        if (loose.isNotEmpty()) {
            groups["loose"] = loose
            groupNames["loose"] = "Karakter ${list(ctx).count { !it.builtIn } + 1}"
        }
        var added = 0
        for ((key, frames) in groups) {
            if (1 !in frames) continue
            if (!isPng(frames.getValue(1))) continue
            val prefix = if (key in singleImage) "r" else "k"
            val dir = File(customDir(ctx), prefix + System.currentTimeMillis() + "_" + added)
            dir.mkdirs()
            for ((n, bytes) in frames) if (isPng(bytes)) File(dir, "shime$n.png").writeBytes(bytes)
            File(dir, "name.txt").writeText(groupNames[key] ?: "Karakter")
            walkSpec[key]?.let { File(dir, "adim.txt").writeText(it) }
            if (key in livelyPacks) File(dir, "canli.txt").writeText("1")
            added++
        }
        return added
    }

    private fun isPng(b: ByteArray): Boolean {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(b, 0, b.size, o)
        return o.outWidth in 1..2048 && o.outHeight in 1..2048
    }

    private fun readLimited(input: InputStream): ByteArray? {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        while (true) {
            val r = input.read(buf)
            if (r < 0) break
            out.write(buf, 0, r)
            if (out.size() > MAX_BYTES) return null
        }
        return out.toByteArray()
    }

    private fun displayName(ctx: Context, uri: Uri): String {
        runCatching {
            ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val s = c.getString(0)
                    if (!s.isNullOrBlank()) return s
                }
            }
        }
        return uri.lastPathSegment ?: "dosya"
    }
}
