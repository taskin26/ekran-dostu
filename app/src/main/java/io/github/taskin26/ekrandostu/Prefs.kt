package io.github.taskin26.ekrandostu

import android.content.Context

object Prefs {
    private fun p(c: Context) = c.getSharedPreferences("ayarlar", Context.MODE_PRIVATE)

    fun size(c: Context) = p(c).getInt("boyut", 80)
    fun setSize(c: Context, v: Int) = p(c).edit().putInt("boyut", v).apply()

    fun climb(c: Context) = p(c).getBoolean("tirman", true)
    fun setClimb(c: Context, v: Boolean) = p(c).edit().putBoolean("tirman", v).apply()

    fun ceiling(c: Context) = p(c).getBoolean("tavan", true)
    fun setCeiling(c: Context, v: Boolean) = p(c).edit().putBoolean("tavan", v).apply()

    fun lockPets(c: Context) = p(c).getBoolean("kilit", false)
    fun setLockPets(c: Context, v: Boolean) = p(c).edit().putBoolean("kilit", v).apply()

    fun batteryBuddy(c: Context) = p(c).getBoolean("pil", true)
    fun setBatteryBuddy(c: Context, v: Boolean) = p(c).edit().putBoolean("pil", v).apply()
    fun batteryChar(c: Context) = p(c).getString("pil_karakter", "").orEmpty()
    fun setBatteryChar(c: Context, v: String) = p(c).edit().putString("pil_karakter", v).apply()
    fun batterySize(c: Context) = p(c).getInt("pil_boyut", 180)
    fun setBatterySize(c: Context, v: Int) = p(c).edit().putInt("pil_boyut", v).apply()
    fun batteryX(c: Context) = p(c).getInt("pil_x", 6)
    fun setBatteryX(c: Context, v: Int) = p(c).edit().putInt("pil_x", v).apply()
    fun batteryY(c: Context) = p(c).getInt("pil_y", 0)
    fun setBatteryY(c: Context, v: Int) = p(c).edit().putInt("pil_y", v).apply()
    fun batteryLabel(c: Context) = p(c).getBoolean("pil_yazi", true)
    fun setBatteryLabel(c: Context, v: Boolean) = p(c).edit().putBoolean("pil_yazi", v).apply()
    fun batteryAlpha(c: Context) = p(c).getInt("pil_saydam", 100)
    fun setBatteryAlpha(c: Context, v: Int) = p(c).edit().putInt("pil_saydam", v).apply()
    fun badgeX(c: Context) = p(c).getInt("etiket_x", 14)
    fun setBadgeX(c: Context, v: Int) = p(c).edit().putInt("etiket_x", v).apply()
    fun badgeY(c: Context) = p(c).getInt("etiket_y", 0)
    fun setBadgeY(c: Context, v: Int) = p(c).edit().putInt("etiket_y", v).apply()
    fun badgeSize(c: Context) = p(c).getInt("etiket_boyut", 100)
    fun setBadgeSize(c: Context, v: Int) = p(c).edit().putInt("etiket_boyut", v).apply()
    fun batteryStand(c: Context) = p(c).getBoolean("pil_kalk", true)
    fun setBatteryStand(c: Context, v: Boolean) = p(c).edit().putBoolean("pil_kalk", v).apply()
    fun a11yWasOn(c: Context) = p(c).getBoolean("erisim_vardi", false)
    fun setA11yWasOn(c: Context, v: Boolean) = p(c).edit().putBoolean("erisim_vardi", v).apply()
    fun a11yPets(c: Context) = p(c).getBoolean("erisim_kilit", true)
    fun setA11yPets(c: Context, v: Boolean) = p(c).edit().putBoolean("erisim_kilit", v).apply()

    fun active(c: Context): List<String> =
        p(c).getString("aktif", "").orEmpty().split('|').filter { it.isNotBlank() }

    fun setActive(c: Context, ids: List<String>) = p(c).edit().putString("aktif", ids.joinToString("|")).commit()

    fun askedNotifications(c: Context) = p(c).getBoolean("bildirim_soruldu", false)
    fun setAskedNotifications(c: Context) = p(c).edit().putBoolean("bildirim_soruldu", true).apply()
}
