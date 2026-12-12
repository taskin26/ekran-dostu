package io.github.taskin26.ekrandostu

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private val pink = Color.parseColor("#E8508A")
    private val ink = Color.parseColor("#3A2A30")
    private val soft = Color.parseColor("#7A6870")
    private val main = Handler(Looper.getMainLooper())
    private lateinit var content: LinearLayout
    private val reqImport = 7
    private val reqPhoto = 8
    private val reqBg = 9
    private val reqBgLock = 10

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val scroll = ScrollView(this)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(28))
        }
        scroll.addView(content)
        // Kenardan kenara ekranlarda durum ve gezinme çubuğunun altında kalmasın
        scroll.setOnApplyWindowInsetsListener { v, ins ->
            @Suppress("DEPRECATION")
            v.setPadding(0, ins.systemWindowInsetTop, 0, ins.systemWindowInsetBottom)
            ins
        }
        setContentView(scroll)
        ImageCharacter.prepare(this)
    }

    override fun onResume() {
        super.onResume()
        build()
        // pil karakteri açıksa servisi uyandır
        if (PetService.buddyWanted(this)) runCatching { PetService.send(this, PetService.ACTION_BUDDY) }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun rounded(fill: Int, stroke: Int = 0, radius: Int = 18) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = dp(radius).toFloat()
        if (stroke != 0) setStroke(dp(2), stroke)
    }

    private fun text(s: String, size: Float = 15f, color: Int = ink, bold: Boolean = false) = TextView(this).apply {
        text = s
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun button(s: String, filled: Boolean = true, onClick: () -> Unit) = Button(this).apply {
        text = s
        isAllCaps = false
        textSize = 16f
        setTextColor(if (filled) Color.WHITE else pink)
        background = rounded(if (filled) pink else Color.WHITE, if (filled) 0 else pink, 26)
        setPadding(dp(16), dp(12), dp(16), dp(12))
        setOnClickListener { onClick() }
    }

    private fun LinearLayout.gap(h: Int) = addView(View(context), LinearLayout.LayoutParams(1, dp(h)))

    private fun build() {
        content.removeAllViews()
        content.addView(text("Ekran Dostu", 28f, pink, true))
        content.addView(text("Bir karaktere dokun, ekranında gezmeye başlasın.", 15f, soft))
        content.gap(14)

        if (!Settings.canDrawOverlays(this)) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = rounded(Color.parseColor("#FFE3EE"), pink)
                setPadding(dp(16), dp(14), dp(16), dp(14))
            }
            card.addView(text("Önce bir izin gerekiyor", 17f, ink, true))
            card.addView(text("Karakterlerin diğer uygulamaların üzerinde görünebilmesi için açılan sayfada \"Ekran Dostu\" iznini aç, sonra geri dön.", 14f, soft))
            card.gap(10)
            card.addView(button("İzni ver") { askOverlay() })
            content.addView(card)
            content.gap(16)
        }

        content.addView(button("Resimden karakter yap") { pickPhoto() })
        content.addView(text("Galeriden bir resim ya da fotoğraf seç. Arka planı silinir ve ekranda gezen bir karaktere dönüşür.", 13f, soft).apply {
            setPadding(dp(4), dp(6), dp(4), 0)
        })
        content.gap(16)

        // karakterler: 3 sütunlu ızgara
        val chars = Characters.list(this)
        val active = Prefs.active(this)
        var row: LinearLayout? = null
        chars.forEachIndexed { i, c ->
            if (i % 3 == 0) {
                row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                content.addView(row)
                content.gap(10)
            }
            row!!.addView(cell(c, active.count { it == c.id }), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = if (i % 3 != 2) dp(10) else 0
            })
        }
        val rest = (3 - chars.size % 3) % 3
        repeat(rest) {
            row?.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f).apply { marginEnd = if (it < rest - 1) dp(10) else 0 })
        }

        content.gap(6)
        content.addView(button("+ Karakter ekle (Shimeji paketi)", filled = false) { pickFiles() })
        content.addView(text("Shimeji .zip paketi ya da shime1.png, shime2.png… adlı resimleri seçebilirsin. Kendi eklediğin karakteri silmek için üzerine uzun bas.", 13f, soft).apply {
            setPadding(dp(4), dp(6), dp(4), 0)
        })

        content.gap(22)
        content.addView(text("Ayarlar", 19f, ink, true))
        content.gap(8)

        val sizeLabel = text("Boyut: ${Prefs.size(this)}", 15f)
        content.addView(sizeLabel)
        content.addView(SeekBar(this).apply {
            max = 120
            progress = Prefs.size(this@MainActivity) - 40
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar, p: Int, fromUser: Boolean) { sizeLabel.text = "Boyut: ${p + 40}" }
                override fun onStartTrackingTouch(s: SeekBar) {}
                override fun onStopTrackingTouch(s: SeekBar) {
                    Prefs.setSize(this@MainActivity, s.progress + 40)
                    refreshService()
                }
            })
        })
        content.gap(6)
        content.addView(switch("Duvarlara tırmansın", Prefs.climb(this)) { Prefs.setClimb(this, it); refreshService() })
        content.addView(switch("Tavanda gezsin", Prefs.ceiling(this)) { Prefs.setCeiling(this, it); refreshService() })

        batterySection()
        if (hasA11y()) a11ySection()

        content.gap(16)
        content.addView(text("Kilit ekranı (duvar kâğıdı yöntemi)", 17f, ink, true))
        if (PetAccessibility.isOn() && Prefs.a11yPets(this)) {
            content.addView(text("Erişilebilirlik açık olduğu için karakterler kilit ekranında zaten geziyor; bu yönteme gerek yok. Açık kalsa da kopya karakter çizmez, sadece arka plan resmini gösterir.", 13f, soft).apply {
                setPadding(dp(4), 0, dp(4), dp(4))
            })
        }
        content.addView(switch("Kilit ekranında da gezsinler", Prefs.lockPets(this)) { on ->
            Prefs.setLockPets(this, on)
            if (on && !wallpaperActive()) askWallpaper()
            later { build() }
        })
        if (Prefs.lockPets(this)) {
            if (!wallpaperActive()) {
                content.addView(button("Kilit ekranı duvar kâğıdını uygula", filled = false) { askWallpaper() })
                content.gap(6)
            }
            content.addView(button("Ana ekran resmini seç", filled = false) { pickBg(false) })
            content.gap(6)
            content.addView(button("Kilit ekranı resimlerini seç", filled = false) { pickBg(true) })
            content.gap(6)
            content.addView(button("Resimleri sıfırla", filled = false) {
                java.io.File(filesDir, "duvar").deleteRecursively(); java.io.File(filesDir, "duvar.jpg").delete()
                Toast.makeText(this, "Resimler kaldırıldı", Toast.LENGTH_SHORT).show()
            })
            content.addView(text("Ana ekran ve kilit ekranı için ayrı resim seçebilirsin. Kilit ekranı için birden çok resim seçersen, telefon her kilitlendiğinde sıradaki resim gelir. Resimleri istediğin zaman buradan değiştirebilirsin. Kapatmak için anahtarı kapatman yeterli.", 13f, soft).apply {
                setPadding(dp(4), dp(6), dp(4), 0)
            })
        }
        content.addView(text("Not: Ekran tamamen kapalıyken (siyah ekran) Android hiçbir uygulamanın görüntü göstermesine izin vermiyor.", 13f, soft).apply {
            setPadding(dp(4), dp(6), dp(4), 0)
        })

        content.gap(18)
        val n = active.size
        content.addView(text(if (n == 0) "Şu an ekranda karakter yok." else "Şu an ekranda $n karakter var.", 15f, soft))
        content.gap(8)
        if (n > 0) content.addView(button("Hepsini ekrandan kaldır") {
            PetService.send(this, PetService.ACTION_CLEAR)
            later { build() }
        })

        content.gap(22)
        content.addView(text("İpuçları", 17f, ink, true))
        content.addView(text(
            "• Karaktere dokunursan zıplar, duvardaysa düşer.\n" +
                "• Parmağınla tutup sürükleyebilir, fırlatabilirsin.\n" +
                "• Bildirimdeki \"Hepsini kaldır\" ile hepsini kapatırsın.\n" +
                "• Xiaomi / Redmi / POCO telefonlarda karakter görünmezse: Ayarlar → Uygulamalar → Ekran Dostu → Diğer izinler → \"Arka planda çalışırken açılır pencereleri göster\" iznini de aç.",
            14f, soft,
        ).apply { setLineSpacing(0f, 1.2f) })
    }

    private fun cell(c: CharInfo, count: Int): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = rounded(Color.WHITE, if (count > 0) pink else Color.parseColor("#F3C6D8"))
            setPadding(dp(6), dp(10), dp(6), dp(10))
        }
        box.addView(ImageView(this).apply {
            setImageBitmap(Characters.thumbnail(this@MainActivity, c.id))
            scaleType = ImageView.ScaleType.FIT_CENTER
        }, LinearLayout.LayoutParams(dp(78), dp(78)))
        box.addView(text(c.name, 15f, pink, true).apply { gravity = Gravity.CENTER; maxLines = 1 })
        if (count > 0) box.addView(text("ekranda: $count", 12f, soft).apply { gravity = Gravity.CENTER })
        box.setOnClickListener { addPet(c) }
        if (!c.builtIn) box.setOnLongClickListener {
            AlertDialog.Builder(this)
                .setTitle("${c.name} silinsin mi?")
                .setMessage("Bu karakter uygulamadan kaldırılır.")
                .setPositiveButton("Sil") { _, _ ->
                    Characters.delete(this, c.id)
                    PetService.send(this, PetService.ACTION_REFRESH)
                    later { build() }
                }
                .setNegativeButton("Vazgeç", null)
                .show()
            true
        }
        return box
    }

    private fun switch(label: String, on: Boolean, changed: (Boolean) -> Unit) = Switch(this).apply {
        text = label
        textSize = 15f
        setTextColor(ink)
        isChecked = on
        setPadding(0, dp(6), 0, dp(6))
        setOnCheckedChangeListener { _, v -> changed(v) }
    }

    private fun batterySection() {
        content.gap(16)
        content.addView(text("Pil karakteri", 17f, ink, true))
        val onBar = PetAccessibility.isOn()
        content.addView(text(if (onBar) "Durum çubuğunda, pilin yanında oturur." else "Durum çubuğunun altından, pilin altında sarkar.", 13f, soft))
        content.addView(switch("Pil karakteri açık", Prefs.batteryBuddy(this)) { v ->
            Prefs.setBatteryBuddy(this, v); updateBuddy()
            later { build() }
        })
        if (Prefs.batteryBuddy(this)) {
            content.addView(button("Pil karakterini seç", filled = false) { chooseBatteryChar() })
            content.gap(4)
            content.addView(slider("Konum (sağdan)", 0, 300, Prefs.batteryX(this)) { Prefs.setBatteryX(this, it); updateBuddy() })
            content.addView(slider("Yükseklik", -20, 60, Prefs.batteryY(this)) { Prefs.setBatteryY(this, it); updateBuddy() })
            content.addView(slider("Boyut", 100, 400, Prefs.batterySize(this)) { Prefs.setBatterySize(this, it); updateBuddy() })
            content.addView(switch("Arada ayağa kalksın", Prefs.batteryStand(this)) { v -> Prefs.setBatteryStand(this, v); updateBuddy() })
            content.addView(slider("Görünürlük (%)", 30, 100, Prefs.batteryAlpha(this)) { Prefs.setBatteryAlpha(this, it); updateBuddy() })
            content.addView(switch("Pil yüzdesi etiketi (gerçek pil simgesinin üstüne)", Prefs.batteryLabel(this)) { v ->
                Prefs.setBatteryLabel(this, v); updateBuddy(); later { build() }
            })
            if (Prefs.batteryLabel(this)) {
                content.addView(slider("Etiket konumu (sağdan)", 0, 200, Prefs.badgeX(this)) { Prefs.setBadgeX(this, it); updateBuddy() })
                content.addView(slider("Etiket yüksekliği", -20, 20, Prefs.badgeY(this)) { Prefs.setBadgeY(this, it); updateBuddy() })
                content.addView(slider("Etiket boyutu (%)", 50, 200, Prefs.badgeSize(this)) { Prefs.setBadgeSize(this, it); updateBuddy() })
                content.addView(text("Etiketi telefonun kendi pil simgesinin tam üstüne getir; onu kapatır, yüzdeyi bizim etiket gösterir.", 13f, soft).apply { setPadding(dp(4), 0, dp(4), dp(6)) })
            }
            content.addView(text(if (onBar) "Şarj olurken sevinçle zıplar, pil %15'in altına düşünce yatar." else "Şarj olurken neşeyle sallanır, pil %15'in altına düşünce sarkıp kalır.", 13f, soft).apply { setPadding(dp(4), 0, dp(4), dp(6)) })
        }
    }

    private var buddyPending = false

    /** Kaydırıcılar hızlı değiştiği için güncellemeyi biraz geciktirerek toplar. */
    private fun updateBuddy() {
        if (buddyPending) return
        buddyPending = true
        main.postDelayed({
            buddyPending = false
            val a = PetAccessibility.instance
            if (a != null) a.refresh()
            else if (Settings.canDrawOverlays(this)) PetService.send(this, PetService.ACTION_BUDDY)
        }, 150)
    }

    /** Sade sürümde erişilebilirlik hizmeti yoktur. */
    private fun hasA11y() = runCatching {
        packageManager.getServiceInfo(ComponentName(this, PetAccessibility::class.java), 0); true
    }.getOrDefault(false)

    private fun a11ySection() {
        content.gap(16)
        content.addView(text("Pil ve kilit ekranı (Erişilebilirlik)", 17f, ink, true))
        val on = PetAccessibility.isOn()
        val lost = !on && Prefs.a11yWasOn(this)
        content.addView(text(when {
            on -> "Erişilebilirlik izni açık."
            lost -> "Erişilebilirlik izni kapanmış (telefon kapatmış olabilir). Aşağıdan tekrar aç; kapanmasın diye Ekran Dostu'nun pil tasarrufunu \"Kısıtlama yok\" yap."
            else -> "Bu özellikler için Erişilebilirlik izni gerekiyor."
        }, 14f, if (on) pink else if (lost) Color.rgb(200, 60, 60) else soft))
        if (!on) {
            content.gap(6)
            content.addView(button("Erişilebilirlik iznini aç") {
                runCatching { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
            })
            content.gap(6)
            content.addView(button("İzin kilitliyse: Uygulama bilgileri", filled = false) {
                runCatching { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))) }
            })
            content.addView(text("1) \"Erişilebilirlik iznini aç\" → Yüklü uygulamalar → Ekran Dostu → aç.\n2) Gri ve kilitli görünüyorsa: \"Uygulama bilgileri\"ne gir, sağ üstteki ⋮ menüsünden \"Kısıtlanmış ayarlara izin ver\" de, sonra 1. adımı tekrarla.\nEkran Dostu bu izinle yalnızca çizim yapar, ekrandaki hiçbir şeyi okumaz.", 13f, soft).apply {
                setPadding(dp(4), dp(6), dp(4), 0); setLineSpacing(0f, 1.15f)
            })
        }
        content.addView(switch("Ekrandaki karakterler kilit ekranında da gezsin", Prefs.a11yPets(this)) { v ->
            Prefs.setA11yPets(this, v); refreshService()
        })

    }

    private fun slider(label: String, min: Int, max: Int, value: Int, changed: (Int) -> Unit): View {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(4), 0, dp(4)) }
        val t = text("$label: $value", 14f)
        box.addView(t)
        box.addView(SeekBar(this).apply {
            this.max = max - min
            progress = value - min
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar, p: Int, fromUser: Boolean) {
                    t.text = "$label: ${p + min}"
                    if (fromUser) changed(p + min)
                }
                override fun onStartTrackingTouch(s: SeekBar) {}
                override fun onStopTrackingTouch(s: SeekBar) {}
            })
        })
        return box
    }

    private fun chooseBatteryChar() {
        val chars = Characters.list(this)
        AlertDialog.Builder(this)
            .setTitle("Pilin üstünde kim otursun?")
            .setItems(chars.map { it.name }.toTypedArray()) { _, i ->
                Prefs.setBatteryChar(this, chars[i].id)
                updateBuddy()
                Toast.makeText(this, "${chars[i].name} pilin üstüne oturdu", Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun later(block: () -> Unit) = main.postDelayed(block, 350)

    private fun addPet(c: CharInfo) {
        if (!Settings.canDrawOverlays(this)) { askOverlay(); return }
        if (Prefs.active(this).size >= PetService.MAX_PETS) {
            Toast.makeText(this, "En fazla ${PetService.MAX_PETS} karakter olabilir", Toast.LENGTH_SHORT).show()
            return
        }
        if (Build.VERSION.SDK_INT >= 33 && !Prefs.askedNotifications(this) &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            Prefs.setAskedNotifications(this)
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 3)
        }
        PetService.send(this, PetService.ACTION_ADD, c.id)
        Toast.makeText(this, "${c.name} ekrana çıktı!", Toast.LENGTH_SHORT).show()
        later { build() }
    }

    private fun refreshService() {
        if (Prefs.active(this).isNotEmpty()) PetService.send(this, PetService.ACTION_REFRESH)
    }

    private fun askOverlay() {
        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
    }

    private fun pickFiles() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream", "image/png"))
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        }
        @Suppress("DEPRECATION")
        startActivityForResult(i, reqImport)
    }

    private fun wallpaperActive(): Boolean =
        runCatching { WallpaperManager.getInstance(this).wallpaperInfo?.packageName == packageName }.getOrDefault(false)

    private fun askWallpaper() {
        val i = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
            .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, ComponentName(this, LockWallpaper::class.java))
        Toast.makeText(this, "Açılan ekranda \"Duvar kâğıdı olarak ayarla\" de; seçenek çıkarsa kilit ekranını da işaretle.", Toast.LENGTH_LONG).show()
        runCatching { startActivity(i) }.onFailure {
            runCatching { startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)) }
        }
    }

    private fun pickBg(lock: Boolean) {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
            if (lock) putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        }
        @Suppress("DEPRECATION")
        startActivityForResult(i, if (lock) reqBgLock else reqBg)
    }

    private fun saveBg(uris: List<Uri>, lock: Boolean) {
        Thread {
            val dir = java.io.File(filesDir, "duvar").apply { mkdirs() }
            if (lock) dir.listFiles { f -> f.name.startsWith("kilit_") }?.forEach { it.delete() }
            var n = 0
            uris.take(30).forEachIndexed { idx, uri ->
                runCatching {
                    val b = ImageCharacter.load(this, uri, 2400) ?: error("resim yok")
                    val name = if (lock) "kilit_%02d.jpg".format(idx) else "ana.jpg"
                    java.io.FileOutputStream(java.io.File(dir, name)).use {
                        b.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, it)
                    }
                    n++
                }
            }
            main.post {
                val msg = when {
                    n == 0 -> "Resim açılamadı"
                    lock -> "$n kilit ekranı resmi ayarlandı"
                    else -> "Ana ekran resmi ayarlandı"
                }
                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            }
        }.start()
    }

    private fun pickPhoto() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
        }
        @Suppress("DEPRECATION")
        startActivityForResult(i, reqPhoto)
    }

    private fun fromPhoto(uri: Uri) {
        Toast.makeText(this, "Resim hazırlanıyor…", Toast.LENGTH_SHORT).show()
        Thread {
            val bmp = ImageCharacter.load(this, uri)
            main.post {
                if (bmp == null) {
                    Toast.makeText(this, "Resim açılamadı", Toast.LENGTH_LONG).show()
                    return@post
                }
                ImageCharacter.cutOut(this, bmp) { cut, fallback ->
                    if (cut == null) {
                        Toast.makeText(this, "Resimde karakter bulunamadı", Toast.LENGTH_LONG).show()
                        return@cutOut
                    }
                    if (fallback) {
                        Toast.makeText(this, "Akıllı arka plan silici henüz inmemiş; basit yöntem kullanıldı. Birkaç dakika sonra tekrar denersen daha temiz keser.", Toast.LENGTH_LONG).show()
                    }
                    askName(cut)
                }
            }
        }.start()
    }

    private fun askName(cut: android.graphics.Bitmap) {
        val input = EditText(this).apply {
            setText("Karakterim")
            setSelectAllOnFocus(true)
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(ImageView(this@MainActivity).apply {
                setImageBitmap(cut)
                scaleType = ImageView.ScaleType.FIT_CENTER
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(180)))
            addView(input)
        }
        AlertDialog.Builder(this)
            .setTitle("Karakterin adı ne olsun?")
            .setView(box)
            .setPositiveButton("Kaydet") { _, _ ->
                val name = input.text.toString().trim()
                Thread {
                    val ok = ImageCharacter.save(this, cut, name)
                    main.post {
                        Toast.makeText(this, if (ok) "$name hazır! Listeden dokunup ekrana çıkarabilirsin." else "Kaydedilemedi", Toast.LENGTH_LONG).show()
                        build()
                    }
                }.start()
            }
            .setNegativeButton("Vazgeç", null)
            .show()
    }

    @Deprecated("Activity sonucu")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if ((requestCode == reqBg || requestCode == reqBgLock) && resultCode == RESULT_OK && data != null) {
            val list = mutableListOf<Uri>()
            data.clipData?.let { cd -> for (k in 0 until cd.itemCount) list += cd.getItemAt(k).uri }
            data.data?.let { if (it !in list) list += it }
            if (list.isNotEmpty()) saveBg(list, requestCode == reqBgLock)
            return
        }
        if (requestCode == reqPhoto && resultCode == RESULT_OK) {
            data?.data?.let { fromPhoto(it) }
            return
        }
        if (requestCode != reqImport || resultCode != RESULT_OK || data == null) return
        val uris = mutableListOf<Uri>()
        data.clipData?.let { cd -> for (k in 0 until cd.itemCount) uris += cd.getItemAt(k).uri }
        data.data?.let { if (it !in uris) uris += it }
        if (uris.isEmpty()) return
        Toast.makeText(this, "İçe aktarılıyor…", Toast.LENGTH_SHORT).show()
        Thread {
            val n = runCatching { Characters.import(this, uris) }.getOrDefault(0)
            main.post {
                val msg = if (n > 0) "$n karakter eklendi" else "Uygun resim bulunamadı (shime1.png gerekli)"
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
                build()
            }
        }.start()
    }
}
