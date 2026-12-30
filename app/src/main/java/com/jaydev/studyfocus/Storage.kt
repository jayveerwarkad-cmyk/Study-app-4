package com.jaydev.studyfocus

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class Storage(context: Context) {
    private val sp: SharedPreferences =
        context.getSharedPreferences("focus", Context.MODE_PRIVATE)

    private fun today(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun tomorrow(): String {
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_YEAR, 1)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(c.time)
    }

    fun getAllowedApps(): MutableSet<String> =
        sp.getStringSet("allowed", mutableSetOf())!!.toMutableSet()

    fun setAllowedApps(s: Set<String>) {
        sp.edit().putStringSet("allowed", s).apply()
    }

    fun getSlots(): List<Pair<Int, Int>> {
        if (sp.getString("slotsDate", "") != today()) return emptyList()
        val arr = JSONArray(sp.getString("slots", "[]"))
        val out = mutableListOf<Pair<Int, Int>>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out.add(Pair(o.getInt("s"), o.getInt("e")))
        }
        return out
    }

    fun addSlot(startMin: Int, endMin: Int): Boolean {
        val cur = getSlots().toMutableList()
        if (cur.size >= 2 || endMin <= startMin) return false
        cur.add(Pair(startMin, endMin))
        val arr = JSONArray()
        for (p in cur) {
            arr.put(JSONObject().put("s", p.first).put("e", p.second))
        }
        sp.edit().putString("slotsDate", today()).putString("slots", arr.toString()).apply()
        return true
    }

    fun isStudyActiveNow(): Boolean {
        val c = Calendar.getInstance()
        val now = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
        for (p in getSlots()) {
            if (now >= p.first && now < p.second) return true
        }
        return timerEndMillis() > System.currentTimeMillis()
    }

    fun startTimer(minutes: Int) {
        sp.edit().putLong("timerEnd", System.currentTimeMillis() + minutes * 60000L).apply()
    }

    fun timerEndMillis(): Long = sp.getLong("timerEnd", 0L)

    fun getLimitMinutes(pkg: String): Int {
        val o = JSONObject(sp.getString("limits", "{}"))
        if (!o.has(pkg)) return 0
        val e = o.getJSONObject(pkg)
        return if (e.has("nextFrom") && e.getString("nextFrom") <= today())
            e.getInt("next") else e.getInt("cur")
    }

    fun setLimit(pkg: String, minutes: Int): Boolean {
        val o = JSONObject(sp.getString("limits", "{}"))
        val isNew = !o.has(pkg)
        val e = if (isNew) JSONObject().put("cur", 0) else o.getJSONObject(pkg)
        if (e.optString("changedOn") == today()) return false
        if (isNew) {
            e.put("cur", minutes)
        } else {
            e.put("next", minutes)
            e.put("nextFrom", tomorrow())
        }
        e.put("changedOn", today())
        o.put(pkg, e)
        sp.edit().putString("limits", o.toString()).apply()
        return true
    }

    fun getTheme(): String = sp.getString("theme", "naruto")!!

    fun setTheme(t: String) {
        sp.edit().putString("theme", t).apply()
    }

    fun getWallpaperUri(theme: String): String? = sp.getString("wp_" + theme, null)

    fun setWallpaperUri(theme: String, uri: String) {
        sp.edit().putString("wp_" + theme, uri).apply()
    }
}
