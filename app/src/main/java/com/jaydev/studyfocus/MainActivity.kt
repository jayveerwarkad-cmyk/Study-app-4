package com.jaydev.studyfocus

import android.app.AlertDialog
import android.app.TimePickerDialog
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private lateinit var store: Storage
    private lateinit var info: TextView
    private val PICK_WP = 11

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = Storage(this)

        val root = FrameLayout(this)
        root.addView(ThemeView(this, store.getTheme(), store.getWallpaperUri(store.getTheme())))

        val scroll = ScrollView(this)
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(32, 64, 32, 64)
        scroll.addView(col)
        root.addView(scroll)
        setContentView(root)

        info = TextView(this)
        info.setTextColor(0xFFFFFFFF.toInt())
        info.textSize = 16f
        info.setShadowLayer(8f, 0f, 0f, 0xFF000000.toInt())
        col.addView(info)

        addButton(col, "Start focus timer") { askTimer() }
        addButton(col, "Add study slot (max 2 per day, locked)") { addSlot() }
        addButton(col, "Choose important apps (never blocked)") { pickAllowed() }
        addButton(col, "Set daily app limit (once per day)") { pickLimitApp() }
        addButton(col, "Choose theme") { pickTheme() }
        addButton(col, "Set my own wallpaper for this theme") { pickWallpaper() }
        addButton(col, "Permission 1: Usage access") {
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        }
        addButton(col, "Permission 2: Accessibility (turn on Study Focus)") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        addButton(col, "Permission 3: Display over other apps") {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + packageName)))
        }
        addButton(col, "Permission 4: Device admin (blocks uninstall)") {
            val i = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
            i.putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN,
                ComponentName(this, AdminReceiver::class.java))
            startActivity(i)
        }
        refresh()
    }

    private fun addButton(col: LinearLayout, label: String, action: () -> Unit) {
        val b = Button(this)
        b.text = label
        b.setOnClickListener { action() }
        col.addView(b)
    }

    private fun refresh() {
        val sb = StringBuilder()
        for (p in store.getSlots()) {
            sb.append(String.format("  %02d:%02d to %02d:%02d\n",
                p.first / 60, p.first % 60, p.second / 60, p.second % 60))
        }
        val slots = if (sb.isEmpty()) "  none" else sb.toString()
        val left = (store.timerEndMillis() - System.currentTimeMillis()) / 60000L
        val timerText = if (left > 0) "Timer running: " + left + " min left\n" else "No timer running\n"
        info.text = "Study Focus\n" + timerText + "Today's study slots:\n" + slots +
            "\nTheme: " + store.getTheme()
    }

    private fun askTimer() {
        val input = EditText(this)
        input.hint = "Minutes (e.g. 45)"
        AlertDialog.Builder(this).setTitle("Focus timer").setView(input)
            .setPositiveButton("Start") { _, _ ->
                val m = input.text.toString().toIntOrNull()
                if (m != null) {
                    store.startTimer(m)
                    refresh()
                    Toast.makeText(this, "Timer started. No turning back!", Toast.LENGTH_SHORT).show()
                }
            }.show()
    }

    private fun addSlot() {
        if (store.getSlots().size >= 2) {
            Toast.makeText(this, "Aaj ke 2 slots ho chuke hain", Toast.LENGTH_LONG).show()
            return
        }
        val startPicker = TimePickerDialog(this, { _, sh, sm ->
            val endPicker = TimePickerDialog(this, { _, eh, em ->
                val ok = store.addSlot(sh * 60 + sm, eh * 60 + em)
                Toast.makeText(this,
                    if (ok) "Slot lock ho gaya" else "End time start se bada rakho",
                    Toast.LENGTH_LONG).show()
                refresh()
            }, sh + 1, sm, true)
            endPicker.setTitle("End time")
            endPicker.show()
        }, 9, 0, true)
        startPicker.setTitle("Start time")
        startPicker.show()
    }

    private fun installedApps(): List<Pair<String, String>> {
        val i = Intent(Intent.ACTION_MAIN)
        i.addCategory(Intent.CATEGORY_LAUNCHER)
        val out = mutableListOf<Pair<String, String>>()
        for (r in packageManager.queryIntentActivities(i, 0)) {
            val pkg = r.activityInfo.packageName
            if (pkg != packageName) out.add(Pair(r.loadLabel(packageManager).toString(), pkg))
        }
        return out.sortedBy { it.first.lowercase() }
    }

    private fun pickAllowed() {
        val apps = installedApps()
        val allowed = store.getAllowedApps()
        val checked = BooleanArray(apps.size) { apps[it].second in allowed }
        val names = Array(apps.size) { apps[it].first }
        AlertDialog.Builder(this).setTitle("Important apps")
            .setMultiChoiceItems(names, checked) { _, i, c -> checked[i] = c }
            .setPositiveButton("Save") { _, _ ->
                val chosen = mutableSetOf<String>()
                for (i in apps.indices) {
                    if (checked[i]) chosen.add(apps[i].second)
                }
                store.setAllowedApps(chosen)
            }.show()
    }

    private fun pickLimitApp() {
        val apps = installedApps()
        val names = Array(apps.size) { apps[it].first }
        AlertDialog.Builder(this).setTitle("Which app?")
            .setItems(names) { _, idx ->
                val input = EditText(this)
                input.hint = "Daily limit in minutes"
                AlertDialog.Builder(this).setTitle(apps[idx].first).setView(input)
                    .setPositiveButton("Set") { _, _ ->
                        val m = input.text.toString().toIntOrNull()
                        if (m != null) {
                            val ok = store.setLimit(apps[idx].second, m)
                            Toast.makeText(this,
                                if (ok) "Limit saved (naya limit kal se lagega)"
                                else "Aaj ek baar badal chuke ho",
                                Toast.LENGTH_LONG).show()
                        }
                    }.show()
            }.show()
    }

    private fun pickTheme() {
        val names = ThemeView.THEMES.toTypedArray()
        AlertDialog.Builder(this).setTitle("Theme")
            .setItems(names) { _, i ->
                store.setTheme(names[i])
                recreate()
            }.show()
    }

    private fun pickWallpaper() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT)
        i.type = "image/*"
        i.addCategory(Intent.CATEGORY_OPENABLE)
        i.addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or
            Intent.FLAG_GRANT_READ_URI_PERMISSION)
        startActivityForResult(i, PICK_WP)
    }

    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req == PICK_WP && res == RESULT_OK && data?.data != null) {
            val u = data.data!!
            contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            store.setWallpaperUri(store.getTheme(), u.toString())
            recreate()
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }
}
