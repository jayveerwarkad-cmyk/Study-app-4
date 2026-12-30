package com.jaydev.studyfocus

import android.os.Bundle
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class BlockActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = Storage(this)
        val root = FrameLayout(this)
        root.addView(ThemeView(this, store.getTheme(), store.getWallpaperUri(store.getTheme())))
        val tv = TextView(this)
        tv.text = intent.getStringExtra("msg") ?: "Focus karo!"
        tv.textSize = 26f
        tv.setTextColor(0xFFFFFFFF.toInt())
        tv.gravity = Gravity.CENTER
        tv.setShadowLayer(12f, 0f, 0f, 0xFF000000.toInt())
        root.addView(tv, FrameLayout.LayoutParams(-1, -1))
        setContentView(root)
    }

    override fun onBackPressed() {}
}
