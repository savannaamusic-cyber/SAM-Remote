package com.example.samremote

import android.app.Activity
import android.hardware.ConsumerIrManager
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private var ir: ConsumerIrManager? = null
    private lateinit var status: TextView

    // Samsung-compatible 32-bit command words commonly used by Samsung TV remotes.
    // These are a starting profile; SAM sets can vary.
    private val codes = mapOf(
        "POWER" to "E0E09966",
        "SOURCE" to "E0E0807F",
        "HDMI" to "E0E09768",
        "1" to "E0E020DF", "2" to "E0E0A05F", "3" to "E0E0609F",
        "4" to "E0E010EF", "5" to "E0E0906F", "6" to "E0E050AF",
        "7" to "E0E030CF", "8" to "E0E0B04F", "9" to "E0E0708F",
        "0" to "E0E08877",
        "VOL +" to "E0E0E01F", "VOL -" to "E0E0D02F",
        "MUTE" to "E0E0F00F",
        "CH +" to "E0E048B7", "CH -" to "E0E008F7",
        "UP" to "E0E006F9", "DOWN" to "E0E08679",
        "LEFT" to "E0E0A659", "RIGHT" to "E0E046B9",
        "OK" to "E0E016E9", "MENU" to "E0E058A7",
        "RETURN" to "E0E01AE5", "EXIT" to "E0E0B44B",
        "INFO" to "E0E0F807"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ir = getSystemService(CONSUMER_IR_SERVICE) as? ConsumerIrManager

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(18, 18, 18, 18)
            setBackgroundColor(0xFF17191D.toInt())
        }

        val title = TextView(this).apply {
            text = "SAM  REMOTE"
            textSize = 26f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 10, 0, 4)
        }
        root.addView(title, matchWrap())

        val subtitle = TextView(this).apply {
            text = "UA39T4100TH  •  Redmi 10 IR"
            textSize = 13f
            setTextColor(0xFFB8C0CC.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 12)
        }
        root.addView(subtitle, matchWrap())

        status = TextView(this).apply {
            textSize = 13f
            setTextColor(0xFFFFD166.toInt())
            gravity = Gravity.CENTER
            text = if (ir?.hasIrEmitter() == true) "فرستنده مادون قرمز آماده است" else
                "فرستنده IR در این دستگاه شناسایی نشد"
            setPadding(4, 8, 4, 12)
        }
        root.addView(status, matchWrap())

        addRow(root, listOf("POWER", "SOURCE", "HDMI"))
        addRow(root, listOf("1", "2", "3"))
        addRow(root, listOf("4", "5", "6"))
        addRow(root, listOf("7", "8", "9"))
        addRow(root, listOf("MUTE", "0", "INFO"))
        addRow(root, listOf("VOL -", "MENU", "VOL +"))
        addRow(root, listOf("CH -", "UP", "CH +"))
        addRow(root, listOf("LEFT", "OK", "RIGHT"))
        addRow(root, listOf("RETURN", "DOWN", "EXIT"))

        val hint = TextView(this).apply {
            text = "گوشی را از قسمت فرستنده مادون قرمز به سمت تلویزیون بگیر."
            textSize = 12f
            setTextColor(0xFFB8C0CC.toInt())
            gravity = Gravity.CENTER
            setPadding(8, 14, 8, 4)
        }
        root.addView(hint, matchWrap())

        setContentView(root)
    }

    private fun matchWrap() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    )

    private fun addRow(parent: LinearLayout, labels: List<String>) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        labels.forEach { label ->
            val button = Button(this).apply {
                text = label
                isAllCaps = false
                textSize = 13f
                setTextColor(0xFFFFFFFF.toInt())
                setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    if (label == "POWER") 0xFFB3261E.toInt() else 0xFF303640.toInt()
                ))
                setOnClickListener { send(label) }
            }
            val lp = LinearLayout.LayoutParams(0, 48, 1f)
            lp.setMargins(4, 4, 4, 4)
            row.addView(button, lp)
        }
        parent.addView(row, matchWrap())
    }

    private fun send(label: String) {
        val manager = ir
        if (manager == null || !manager.hasIrEmitter()) {
            Toast.makeText(this, "فرستنده مادون قرمز در دسترس نیست.", Toast.LENGTH_SHORT).show()
            return
        }
        val hex = codes[label]
        if (hex == null) {
            Toast.makeText(this, "برای این دکمه هنوز کدی تعریف نشده.", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val pattern = samsungPattern(hex)
            manager.transmit(38000, pattern)
            status.text = "فرمان $label ارسال شد؛ عملکرد تلویزیون را بررسی کن."
        } catch (e: Exception) {
            status.text = "ارسال فرمان ناموفق بود: ${e.message ?: "خطای نامشخص"}"
        }
    }

    // Samsung protocol: 38 kHz carrier, 4.5 ms header, 32 LSB-first data bits.
    private fun samsungPattern(hex: String): IntArray {
        val bytes = hex.chunked(2).map { it.toInt(16) }
        val out = ArrayList<Int>()
        out.add(4500); out.add(4500)
        for (b in bytes) {
            for (bit in 0 until 8) {
                out.add(560)
                out.add(if (((b shr bit) and 1) == 1) 1690 else 560)
            }
        }
        out.add(560)
        return out.toIntArray()
    }
}
