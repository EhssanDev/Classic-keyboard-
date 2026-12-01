package dev.ehssan.classickeyboard

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.roundToInt

interface KeyboardCallbacks {
    fun onCommitText(text: String)
    fun onDeleteBackward()
    fun onEnter()
    fun onRequestPickerOrSwitch(longPress: Boolean)
}

private enum class Lang { EN, AR }
private enum class ShiftState { OFF, ON, LOCK }

/**
 * Builds and drives the whole on-screen keyboard: letter/symbol layers,
 * the shift/caps-lock state machine, the clipboard strip, and all the
 * sound + haptic feedback. Pure Kotlin/Android views — no XML layouts,
 * so the whole thing can be rebuilt in place whenever state changes.
 */
class KeyboardPanel(
    private val ctx: Context,
    private val callbacks: KeyboardCallbacks,
) {
    private val sound = SoundEngine(ctx)
    private val handler = Handler(Looper.getMainLooper())

    private var lang = Lang.EN
    private var shift = ShiftState.OFF
    private var symbols = false
    private var symbolsPage2 = false
    private var clipPanelOpen = false

    private var lastShiftTap = 0L
    private var backspaceRepeatRunnable: Runnable? = null

    private lateinit var root: FrameLayout
    private lateinit var keysContainer: LinearLayout
    private lateinit var clipContainer: FrameLayout
    private lateinit var shiftKeyView: TextView

    fun release() {
        sound.release()
        cancelBackspaceRepeat()
    }

    fun build(): View {
        root = FrameLayout(ctx)
        root.setBackgroundColor(color(R.color.ck_bg_deck))

        val column = LinearLayout(ctx)
        column.orientation = LinearLayout.VERTICAL
        root.addView(column, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))

        clipContainer = FrameLayout(ctx)
        column.addView(clipContainer, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))

        keysContainer = LinearLayout(ctx)
        keysContainer.orientation = LinearLayout.VERTICAL
        keysContainer.setPadding(dp(4), dp(6), dp(4), dp(6))
        column.addView(keysContainer, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))

        rebuildClipPanel()
        rebuildKeys()
        return root
    }

    // ---------- top strip: language/clipboard toolbar ----------

    private fun topToolbar(): View {
        val row = LinearLayout(ctx)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(8), dp(4), dp(8), dp(4))

        val title = TextView(ctx)
        title.text = if (lang == Lang.AR) "Classic Keyboard ⌘" else "Classic Keyboard ⌘"
        title.setTextColor(color(R.color.ck_muted_text))
        title.textSize = 11f
        title.typeface = Typeface.SERIF
        row.addView(title, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))

        val clipBtn = iconButton(R.drawable.ic_clip) {
            clipPanelOpen = !clipPanelOpen
            rebuildClipPanel()
        }
        row.addView(clipBtn, LinearLayout.LayoutParams(dp(34), dp(34)))

        return row
    }

    private fun iconButton(resId: Int, onClick: () -> Unit): ImageButton {
        val b = ImageButton(ctx)
        b.setImageResource(resId)
        b.setBackgroundResource(android.R.color.transparent)
        b.scaleType = android.widget.ImageView.ScaleType.CENTER_INSIDE
        b.setPadding(dp(6), dp(6), dp(6), dp(6))
        b.setOnClickListener { onClick() }
        return b
    }

    // ---------- clipboard panel ----------

    private fun rebuildClipPanel() {
        clipContainer.removeAllViews()
        clipContainer.addView(topToolbar(), FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        if (!clipPanelOpen) return

        val items = ClipStore.list(ctx)
        val wrap = LinearLayout(ctx)
        wrap.orientation = LinearLayout.VERTICAL
        wrap.setPadding(dp(8), dp(0), dp(8), dp(6))

        if (items.isEmpty()) {
            val empty = TextView(ctx)
            empty.text = L.t("الحافظة فارغة")
            empty.setTextColor(color(R.color.ck_muted_text))
            empty.textSize = 12f
            empty.gravity = Gravity.CENTER
            empty.setPadding(0, dp(10), 0, dp(10))
            wrap.addView(empty, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        } else {
            val scroll = HorizontalScrollView(ctx)
            scroll.isHorizontalScrollBarEnabled = false
            val row = LinearLayout(ctx)
            row.orientation = LinearLayout.HORIZONTAL
            for (item in items.take(20)) {
                row.addView(clipChip(item), LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).also {
                    it.marginEnd = dp(6)
                })
            }
            scroll.addView(row)
            wrap.addView(scroll, LinearLayout.LayoutParams(MATCH_PARENT, dp(52)))
        }

        clipContainer.addView(wrap, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).also {
            it.topMargin = dp(36)
        })
    }

    private fun clipChip(item: ClipItem): View {
        val card = LinearLayout(ctx)
        card.orientation = LinearLayout.HORIZONTAL
        card.gravity = Gravity.CENTER_VERTICAL
        card.setBackgroundResource(R.drawable.bg_panel_card)
        card.setPadding(dp(10), dp(6), dp(6), dp(6))

        val text = TextView(ctx)
        val shown = if (item.text.length > 28) item.text.take(28) + "…" else item.text
        text.text = shown
        text.setTextColor(color(R.color.ck_on_surface))
        text.textSize = 12.5f
        text.maxLines = 1
        card.addView(text, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))

        if (item.pinned) {
            val pin = TextView(ctx)
            pin.text = "★"
            pin.setTextColor(color(R.color.ck_brass))
            pin.textSize = 12f
            pin.setPadding(dp(6), 0, dp(2), 0)
            card.addView(pin)
        }

        card.setOnClickListener {
            sound.playKey()
            callbacks.onCommitText(item.text)
        }
        card.setOnLongClickListener {
            ClipStore.togglePin(ctx, item)
            rebuildClipPanel()
            true
        }
        return card
    }

    // ---------- main key rows ----------

    private fun rebuildKeys() {
        keysContainer.removeAllViews()

        if (symbols) {
            val rows = if (symbolsPage2) Layouts.SYM_ROWS_2 else Layouts.SYM_ROWS
            keysContainer.addView(symbolRow(rows[0]))
            keysContainer.addView(symbolRow(rows[1]))
            keysContainer.addView(symbolThirdRow(rows[2]))
            keysContainer.addView(bottomRow())
        } else {
            val rows = if (lang == Lang.EN) Layouts.EN_ROWS else Layouts.AR_ROWS
            keysContainer.addView(letterRow(rows[0], isRow1 = true))
            keysContainer.addView(letterRow(rows[1], isRow1 = false, indentDp = 16))
            keysContainer.addView(thirdRow(rows[2]))
            keysContainer.addView(bottomRow())
        }
    }

    private fun letterRow(keys: List<String>, isRow1: Boolean, indentDp: Int = 0): View {
        val row = LinearLayout(ctx)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_HORIZONTAL
        if (indentDp > 0) row.setPadding(dp(indentDp), 0, dp(indentDp), 0)

        val displayKeys: List<String> = if (isRow1 && lang == Lang.AR && shift != ShiftState.OFF) {
            Layouts.AR_ROW1_SHIFT
        } else keys

        for (k in displayKeys) {
            val label = applyShiftToLabel(k)
            row.addView(letterKey(label), LinearLayout.LayoutParams(0, dp(44), 1f).also {
                it.marginStart = dp(2); it.marginEnd = dp(2)
            })
        }
        return row
    }

    private fun applyShiftToLabel(raw: String): String {
        if (lang != Lang.EN) return raw
        return if (shift != ShiftState.OFF) raw.uppercase() else raw
    }

    private fun thirdRow(midKeys: List<String>): View {
        val row = LinearLayout(ctx)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL

        shiftKeyView = accentKeyView(if (shift == ShiftState.LOCK) "⏪" else "⇧")
        shiftKeyView.setOnClickListener { onShiftTap() }
        row.addView(shiftKeyView, LinearLayout.LayoutParams(0, dp(44), 1.4f).also {
            it.marginStart = dp(2); it.marginEnd = dp(2)
        })

        for (k in midKeys) {
            val label = applyShiftToLabel(k)
            row.addView(letterKey(label), LinearLayout.LayoutParams(0, dp(44), 1f).also {
                it.marginStart = dp(2); it.marginEnd = dp(2)
            })
        }

        val back = accentImageKey(R.drawable.ic_backspace)
        setRepeatingBackspace(back)
        row.addView(back, LinearLayout.LayoutParams(0, dp(44), 1.4f).also {
            it.marginStart = dp(2); it.marginEnd = dp(2)
        })

        return row
    }

    private fun symbolRow(keys: List<String>): View {
        val row = LinearLayout(ctx)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_HORIZONTAL
        for (k in keys) {
            row.addView(letterKey(k), LinearLayout.LayoutParams(0, dp(44), 1f).also {
                it.marginStart = dp(2); it.marginEnd = dp(2)
            })
        }
        return row
    }

    /** Symbols row 3, with backspace kept reachable at the end (mirrors thirdRow). */
    private fun symbolThirdRow(keys: List<String>): View {
        val row = LinearLayout(ctx)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL

        for (k in keys) {
            row.addView(letterKey(k), LinearLayout.LayoutParams(0, dp(44), 1f).also {
                it.marginStart = dp(2); it.marginEnd = dp(2)
            })
        }

        val back = accentImageKey(R.drawable.ic_backspace)
        setRepeatingBackspace(back)
        row.addView(back, LinearLayout.LayoutParams(0, dp(44), 1.4f).also {
            it.marginStart = dp(2); it.marginEnd = dp(2)
        })

        return row
    }

    private fun bottomRow(): View {
        val row = LinearLayout(ctx)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL

        val symKey = accentKeyView(if (symbols) (if (lang == Lang.EN) "ABC" else "ع ب ت") else if (symbolsPage2) "123" else "?123")
        symKey.textSize = 13f
        symKey.setOnClickListener {
            sound.playShift()
            haptic()
            if (!symbols) {
                symbols = true
            } else if (!symbolsPage2) {
                symbolsPage2 = true
            } else {
                symbols = false
                symbolsPage2 = false
            }
            rebuildKeys()
        }
        row.addView(symKey, LinearLayout.LayoutParams(0, dp(44), 1.3f).also {
            it.marginStart = dp(2); it.marginEnd = dp(2)
        })

        val globe = accentImageKey(R.drawable.ic_globe)
        globe.setOnClickListener {
            sound.playShift()
            haptic()
            lang = if (lang == Lang.EN) Lang.AR else Lang.EN
            symbols = false
            symbolsPage2 = false
            rebuildKeys()
        }
        globe.setOnLongClickListener {
            callbacks.onRequestPickerOrSwitch(true)
            true
        }
        row.addView(globe, LinearLayout.LayoutParams(0, dp(44), 1.1f).also {
            it.marginStart = dp(2); it.marginEnd = dp(2)
        })

        val comma = letterKey(if (symbols) "," else if (lang == Lang.AR) "،" else ",")
        row.addView(comma, LinearLayout.LayoutParams(0, dp(44), 1f).also {
            it.marginStart = dp(2); it.marginEnd = dp(2)
        })

        val space = spaceKey()
        row.addView(space, LinearLayout.LayoutParams(0, dp(44), 4.2f).also {
            it.marginStart = dp(2); it.marginEnd = dp(2)
        })

        val period = letterKey(".")
        row.addView(period, LinearLayout.LayoutParams(0, dp(44), 1f).also {
            it.marginStart = dp(2); it.marginEnd = dp(2)
        })

        val enter = accentImageEnterKey()
        row.addView(enter, LinearLayout.LayoutParams(0, dp(44), 1.5f).also {
            it.marginStart = dp(2); it.marginEnd = dp(2)
        })

        return row
    }

    // ---------- key view builders ----------

    private fun letterKey(label: String): TextView {
        val tv = TextView(ctx)
        tv.text = label
        tv.gravity = Gravity.CENTER
        tv.setTextColor(color(R.color.ck_key_text))
        tv.textSize = 17f
        tv.typeface = Typeface.SERIF
        tv.setBackgroundResource(R.drawable.bg_key)
        tv.isClickable = true
        tv.isFocusable = true
        tv.setOnClickListener {
            sound.playKey()
            haptic()
            callbacks.onCommitText(label)
            if (shift == ShiftState.ON) {
                shift = ShiftState.OFF
                rebuildKeys()
            }
        }
        return tv
    }

    private fun accentKeyView(label: String): TextView {
        val tv = TextView(ctx)
        tv.text = label
        tv.gravity = Gravity.CENTER
        tv.setTextColor(color(R.color.ck_key_text))
        tv.textSize = 15f
        tv.typeface = Typeface.SERIF
        tv.setBackgroundResource(R.drawable.bg_key_accent)
        tv.isClickable = true
        tv.isFocusable = true
        return tv
    }

    private fun accentImageKey(resId: Int): ImageButton {
        val b = ImageButton(ctx)
        b.setImageResource(resId)
        b.scaleType = android.widget.ImageView.ScaleType.CENTER_INSIDE
        b.setPadding(dp(10), dp(10), dp(10), dp(10))
        b.setBackgroundResource(R.drawable.bg_key_accent)
        return b
    }

    private fun accentImageEnterKey(): ImageButton {
        val b = ImageButton(ctx)
        b.setImageResource(R.drawable.ic_enter)
        b.scaleType = android.widget.ImageView.ScaleType.CENTER_INSIDE
        b.setPadding(dp(10), dp(10), dp(10), dp(10))
        b.setBackgroundResource(R.drawable.bg_key_enter)
        b.setOnClickListener {
            sound.playReturn()
            haptic()
            callbacks.onEnter()
        }
        return b
    }

    private fun spaceKey(): TextView {
        val tv = TextView(ctx)
        tv.text = if (lang == Lang.AR) "مساحة" else "space"
        tv.textSize = 10.5f
        tv.gravity = Gravity.CENTER
        tv.setTextColor(color(R.color.ck_muted_text))
        tv.setBackgroundResource(R.drawable.bg_key_space)
        tv.setOnClickListener {
            sound.playSpace()
            haptic()
            callbacks.onCommitText(" ")
        }
        return tv
    }

    // ---------- shift / backspace behavior ----------

    private fun onShiftTap() {
        val now = System.currentTimeMillis()
        val isDoubleTap = now - lastShiftTap < 320
        lastShiftTap = now
        sound.playShift()
        haptic()
        shift = when {
            isDoubleTap -> ShiftState.LOCK
            shift == ShiftState.LOCK -> ShiftState.OFF
            shift == ShiftState.OFF -> ShiftState.ON
            else -> ShiftState.OFF
        }
        rebuildKeys()
    }

    private fun setRepeatingBackspace(view: View) {
        view.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    sound.playBackspace()
                    haptic()
                    callbacks.onDeleteBackward()
                    v.isPressed = true
                    val r = object : Runnable {
                        var count = 0
                        override fun run() {
                            sound.playBackspace()
                            callbacks.onDeleteBackward()
                            count++
                            handler.postDelayed(this, if (count < 6) 180L else 55L)
                        }
                    }
                    backspaceRepeatRunnable = r
                    handler.postDelayed(r, 420)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    cancelBackspaceRepeat()
                    v.performClick()
                }
            }
            true
        }
        view.setOnClickListener { /* handled via touch above */ }
    }

    private fun cancelBackspaceRepeat() {
        backspaceRepeatRunnable?.let { handler.removeCallbacks(it) }
        backspaceRepeatRunnable = null
    }

    private fun haptic() {
        if (!Cfg.hapticEnabled(ctx)) return
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator == null || !vibrator.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(8, 40))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(8)
        }
    }

    fun notifyClipboardChanged() {
        if (clipPanelOpen) rebuildClipPanel()
    }

    private fun color(resId: Int): Int = ctx.resources.getColor(resId, ctx.theme)
    private fun dp(v: Int): Int = (v * ctx.resources.displayMetrics.density).roundToInt()
}
