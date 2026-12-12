package io.github.taskin26.ekrandostu

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent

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

    private var buddy: BatteryBuddy? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        instance = this
        Prefs.setA11yWasOn(this, true)
        runCatching { getSystemService(android.app.NotificationManager::class.java).cancel(PetService.NOTE_A11Y) }
        buddy = BatteryBuddy(this, wm, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, onBar = true).also { it.start() }
        // ekrandaki karakterler bu katmana geçsin
        if (Prefs.active(this).isNotEmpty() || Prefs.batteryBuddy(this)) runCatching { PetService.send(this, PetService.ACTION_REFRESH) }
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
        buddy?.stop(); buddy = null
        if (Prefs.active(this).isNotEmpty() || Prefs.batteryBuddy(this)) runCatching { PetService.send(this, PetService.ACTION_REFRESH) }
    }

    /** Ayarlar değişince çağrılır. */
    fun refresh() { buddy?.refresh() }
}
