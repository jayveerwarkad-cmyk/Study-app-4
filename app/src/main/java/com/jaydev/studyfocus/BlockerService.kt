package com.jaydev.studyfocus

import android.accessibilityservice.AccessibilityService
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import java.util.Calendar

class BlockerService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName || pkg == "com.android.systemui") return

        val store = Storage(this)
        if (pkg in homePackages()) return

        if (store.isStudyActiveNow()) {
            if (pkg !in store.getAllowedApps() && !isCritical(pkg)) {
                block("Study time chal raha hai. Focus karo!")
            }
            return
        }

        val limit = store.getLimitMinutes(pkg)
        if (limit > 0 && usedTodayMinutes(pkg) >= limit) {
            block("Aaj ki limit khatam ho gayi is app ki.")
        }
    }

    private fun block(msg: String) {
        val i = Intent(this, BlockActivity::class.java)
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        i.putExtra("msg", msg)
        startActivity(i)
        performGlobalAction(GLOBAL_ACTION_HOME)
    }

    private fun usedTodayMinutes(pkg: String): Int {
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val c = Calendar.getInstance()
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        val stats = usm.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY, c.timeInMillis, System.currentTimeMillis())
        var ms = 0L
        if (stats != null) {
            for (s in stats) {
                if (s.packageName == pkg) ms += s.totalTimeInForeground
            }
        }
        return (ms / 60000L).toInt()
    }

    private fun homePackages(): Set<String> {
        val i = Intent(Intent.ACTION_MAIN)
        i.addCategory(Intent.CATEGORY_HOME)
        val out = mutableSetOf<String>()
        for (r in packageManager.queryIntentActivities(i, 0)) {
            out.add(r.activityInfo.packageName)
        }
        return out
    }

    private fun isCritical(pkg: String): Boolean {
        return pkg.contains("dialer") || pkg.contains("incallui") || pkg == "com.android.settings"
    }

    override fun onInterrupt() {}
}
