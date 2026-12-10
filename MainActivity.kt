package com.onlyalert.safety

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tv = TextView(this).apply {
            text = "Only Alert ఓపెన్ అయింది!"
            textSize = 24f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#120612"))
            setPadding(40, 120, 40, 40)
        }
        setContentView(tv)
    }
}
