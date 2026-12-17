package com.example.mhtcetcountdown

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tv = TextView(this).apply {
            text = "Long-press the home screen, choose Wallpapers, then select MHT CET Countdown under Live wallpapers."
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.BLACK)
            textSize = 18f
            setPadding(48, 48, 48, 48)
        }
        setContentView(tv)
    }
}
