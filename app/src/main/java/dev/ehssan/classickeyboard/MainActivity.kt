package dev.ehssan.classickeyboard

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.CompoundButton
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import kotlin.math.roundToInt

class MainActivity : Activity() {

    private lateinit var root: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawable(colorDrawable(R.color.ck_surface))
        render()
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun colorDrawable(resId: Int) =
        android.graphics.drawable.ColorDrawable(resources.getColor(resId, theme))

    private fun render() {
        val scroll = ScrollView(this)
        scroll.setBackgroundColor(color(R.color.ck_surface))

        root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(dp(20), dp(28), dp(20), dp(28))
        scroll.addView(root, ViewGroup.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        setContentView(scroll)

        root.addView(header())
        root.addView(spacer(18))
        root.addView(card(setupStepsContent()))
        root.addView(spacer(14))
        root.addView(sectionLabel(L.t("الصوت")))
        root.addView(card(soundContent()))
        root.addView(spacer(14))
        root.addView(sectionLabel(L.t("الحافظة")))
        root.addView(card(clipboardContent()))
        root.addView(spacer(14))
        root.addView(sectionLabel(L.t("عن التطبيق")))
        root.addView(card(aboutContent()))
        root.addView(spacer(20))
    }

    // ---------- sections ----------

    private fun header(): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL

        val chip = LinearLayout(this)
        chip.setBackgroundResource(R.drawable.bg_key_enter_normal)
        val chipSize = dp(44)
        val icon = TextView(this)
        icon.text = "⌨"
        icon.textSize = 20f
        icon.gravity = Gravity.CENTER
        icon.setTextColor(color(R.color.ck_key_body))
        chip.addView(icon, LinearLayout.LayoutParams(chipSize, chipSize))
        row.addView(chip, LinearLayout.LayoutParams(chipSize, chipSize))

        val textCol = LinearLayout(this)
        textCol.orientation = LinearLayout.VERTICAL
        textCol.setPadding(dp(12), 0, 0, 0)

        val title = TextView(this)
        title.text = getString(R.string.app_name)
        title.setTextColor(color(R.color.ck_on_surface))
        title.textSize = 20f
        title.typeface = Typeface.SERIF
        textCol.addView(title)

        val subtitle = TextView(this)
        subtitle.text = L.t("آلة كاتبة ميكانيكية حقيقية على هاتفك")
        subtitle.setTextColor(color(R.color.ck_muted_text))
        subtitle.textSize = 12.5f
        textCol.addView(subtitle)

        row.addView(textCol, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        return row
    }

    private fun setupStepsContent(): View {
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL

        col.addView(stepRow(
            L.t("1. فعّل اللوحة"),
            L.t("افتح إعدادات لوحات المفاتيح في أندرويد وفعّل Classic Keyboard"),
            L.t("فتح الإعدادات")
        ) {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        })

        col.addView(divider())

        col.addView(stepRow(
            L.t("2. اختر اللوحة"),
            L.t("اضغط مطولاً على زر المسافة في أي حقل كتابة واختر Classic Keyboard"),
            L.t("اختيار لوحة الإدخال")
        ) {
            val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        })

        return col
    }

    private fun stepRow(title: String, desc: String, btnLabel: String, onClick: () -> Unit): View {
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(0, dp(10), 0, dp(10))

        val t = TextView(this)
        t.text = title
        t.setTextColor(color(R.color.ck_on_surface))
        t.textSize = 15f
        t.typeface = Typeface.DEFAULT_BOLD
        col.addView(t)

        val d = TextView(this)
        d.text = desc
        d.setTextColor(color(R.color.ck_muted_text))
        d.textSize = 12.5f
        d.setPadding(0, dp(4), 0, dp(10))
        col.addView(d)

        val btn = Button(this)
        btn.text = btnLabel
        btn.isAllCaps = false
        btn.setTextColor(color(R.color.ck_key_body))
        btn.setBackgroundResource(R.drawable.bg_key_enter_normal)
        btn.setOnClickListener { onClick() }
        col.addView(btn, LinearLayout.LayoutParams(WRAP_CONTENT, dp(42)))

        return col
    }

    private fun soundContent(): View {
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL

        col.addView(switchRow(
            L.t("أصوات الآلة الكاتبة"),
            L.t("يشغّل صوت نقرة ميكانيكية حقيقية مع كل حرف"),
            Cfg.soundEnabled(this)
        ) { v -> Cfg.setSoundEnabled(this, v) })

        col.addView(divider())

        val volLabel = TextView(this)
        volLabel.text = L.t("مستوى الصوت")
        volLabel.setTextColor(color(R.color.ck_on_surface))
        volLabel.textSize = 15f
        volLabel.setPadding(0, dp(10), 0, 0)
        col.addView(volLabel)

        val seek = SeekBar(this)
        seek.max = 100
        seek.progress = (Cfg.volume(this) * 100).roundToInt()
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) Cfg.setVolume(this@MainActivity, progress / 100f)
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
        col.addView(seek, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))

        col.addView(divider())

        col.addView(switchRow(
            L.t("الاهتزاز اللمسي"),
            L.t("رجّة خفيفة مع كل ضغطة مفتاح"),
            Cfg.hapticEnabled(this)
        ) { v -> Cfg.setHapticEnabled(this, v) })

        return col
    }

    private fun clipboardContent(): View {
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL

        col.addView(switchRow(
            L.t("حفظ سجل النسخ"),
            L.t("يحفظ آخر ما نسخته ليظهر بزر الحافظة فوق اللوحة"),
            Cfg.saveClipHistory(this)
        ) { v -> Cfg.setSaveClipHistory(this, v) })

        col.addView(divider())

        val count = ClipStore.list(this).size
        val info = TextView(this)
        info.text = if (count == 0) L.t("السجل فارغ حالياً") else "$count"
        info.setTextColor(color(R.color.ck_muted_text))
        info.textSize = 12.5f
        info.setPadding(0, dp(10), 0, dp(10))
        col.addView(info)

        val clearBtn = Button(this)
        clearBtn.text = L.t("مسح السجل")
        clearBtn.isAllCaps = false
        clearBtn.setTextColor(color(R.color.ck_on_surface))
        clearBtn.setBackgroundResource(R.drawable.bg_key_accent_normal)
        clearBtn.setOnClickListener {
            ClipStore.clear(this)
            render()
        }
        col.addView(clearBtn, LinearLayout.LayoutParams(WRAP_CONTENT, dp(42)))

        return col
    }

    private fun aboutContent(): View {
        val t = TextView(this)
        t.text = L.t("صُنع يدوياً بدون إعلانات ولا صلاحيات زائدة")
        t.setTextColor(color(R.color.ck_muted_text))
        t.textSize = 12.5f
        return t
    }

    // ---------- small helpers ----------

    private fun switchRow(title: String, desc: String, checked: Boolean, onChange: (Boolean) -> Unit): View {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(0, dp(8), 0, dp(8))

        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL

        val t = TextView(this)
        t.text = title
        t.setTextColor(color(R.color.ck_on_surface))
        t.textSize = 15f
        col.addView(t)

        val d = TextView(this)
        d.text = desc
        d.setTextColor(color(R.color.ck_muted_text))
        d.textSize = 12f
        d.setPadding(0, dp(2), 0, 0)
        col.addView(d)

        row.addView(col, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))

        val sw = Switch(this)
        sw.isChecked = checked
        sw.setOnCheckedChangeListener { _: CompoundButton, isChecked: Boolean -> onChange(isChecked) }
        row.addView(sw, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))

        return row
    }

    private fun sectionLabel(text: String): View {
        val t = TextView(this)
        t.text = text
        t.setTextColor(color(R.color.ck_brass))
        t.textSize = 12.5f
        t.typeface = Typeface.DEFAULT_BOLD
        t.setPadding(dp(4), 0, dp(4), dp(6))
        return t
    }

    private fun card(content: View): View {
        val wrap = LinearLayout(this)
        wrap.orientation = LinearLayout.VERTICAL
        wrap.setBackgroundResource(R.drawable.bg_panel_card)
        wrap.setPadding(dp(14), dp(10), dp(14), dp(10))
        wrap.addView(content, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        return wrap
    }

    private fun divider(): View {
        val v = View(this)
        v.setBackgroundColor(color(R.color.ck_key_ring))
        return v.also {
            val lp = LinearLayout.LayoutParams(MATCH_PARENT, dp(1))
            lp.topMargin = dp(4)
            lp.bottomMargin = dp(4)
            it.layoutParams = lp
        }
    }

    private fun spacer(h: Int): View {
        val v = View(this)
        v.layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, dp(h))
        return v
    }

    private fun color(resId: Int): Int = resources.getColor(resId, theme)
    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).roundToInt()
}
