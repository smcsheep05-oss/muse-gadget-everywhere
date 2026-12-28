package ai.muse.gadgeteverywhere

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import ai.muse.gadgeteverywhere.Ui.dp
import kotlin.math.min
import kotlin.random.Random

/**
 * L 太空版面: a starfield with a ringed planet, glassy quick buttons and a
 * glowing pink talk button. Purely visual: pairing, the SDK and every
 * command keep their existing paths — quick buttons only send a chat
 * message through [ChatClient], and talking opens the existing call screen.
 */
class StarfieldView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    // Fixed seed: the same sky on every redraw, no twinkle bookkeeping.
    private val stars = Random(42).let { random ->
        List(160) { Triple(random.nextFloat(), random.nextFloat(), 0.6f + random.nextFloat() * 1.8f) }
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        if (w == 0f || h == 0f) return
        paint.shader = LinearGradient(0f, 0f, w, h,
            intArrayOf(Color.rgb(3, 6, 24), Color.rgb(16, 12, 48), Color.rgb(38, 10, 54)),
            null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint)
        // Nebula glows.
        for ((at, color) in listOf(
            floatArrayOf(0.82f, 0.16f, 0.55f) to Color.argb(70, 124, 58, 237),
            floatArrayOf(0.12f, 0.78f, 0.45f) to Color.argb(55, 219, 39, 119),
        )) {
            paint.shader = RadialGradient(at[0] * w, at[1] * h, at[2] * min(w, h),
                color, Color.TRANSPARENT, Shader.TileMode.CLAMP)
            canvas.drawCircle(at[0] * w, at[1] * h, at[2] * min(w, h), paint)
        }
        paint.shader = null
        for ((x, y, r) in stars) {
            paint.color = Color.argb(140 + (r * 50).toInt().coerceAtMost(115), 255, 255, 255)
            canvas.drawCircle(x * w, y * h, r, paint)
        }
        // Ringed planet, bottom right, clear of the clock.
        val px = w * 0.88f; val py = h * 0.86f; val pr = min(w, h) * 0.16f
        paint.shader = RadialGradient(px - pr * 0.4f, py - pr * 0.4f, pr * 1.6f,
            Color.rgb(196, 141, 250), Color.rgb(76, 29, 149), Shader.TileMode.CLAMP)
        canvas.drawCircle(px, py, pr, paint)
        paint.shader = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = pr * 0.09f
        paint.color = Color.argb(190, 255, 95, 162)
        canvas.save(); canvas.rotate(-18f, px, py)
        canvas.drawOval(px - pr * 1.7f, py - pr * 0.42f, px + pr * 1.7f, py + pr * 0.42f, paint)
        canvas.restore()
        paint.style = Paint.Style.FILL
    }
}

object SpaceTheme {
    private fun pill(context: Context, fill: Int, stroke: Int): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = context.dp(999).toFloat()
            setColor(fill)
            setStroke(context.dp(1), stroke)
        }

    private fun button(context: Context, label: Int, tag: String, talk: Boolean): Button =
        Button(context).apply {
            this.tag = tag
            text = context.getString(label)
            isAllCaps = false
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = if (talk) 22f else 17f
            minHeight = context.dp(if (talk) 68 else 56)
            minimumWidth = 0
            setTextColor(Color.WHITE)
            background = if (talk) pill(context, Color.rgb(255, 63, 143), Color.rgb(255, 150, 196))
                else pill(context, Color.argb(170, 18, 26, 56), Color.argb(160, 140, 170, 255))
            if (talk) {
                elevation = context.dp(12).toFloat()
                setShadowLayer(context.dp(14).toFloat(), 0f, 0f, Color.rgb(255, 63, 143))
            }
        }

    /**
     * 天氣 / 行程 / 台股 / 提醒 over a full-width 按一下說話. Quick buttons ask
     * Muse in chat; the reply arrives as usual. [feedback] is told what was sent.
     */
    fun quickBar(context: Context, feedback: (String) -> Unit): LinearLayout {
        val bar = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        val quick = listOf(
            Triple(R.string.space_weather, R.string.space_weather_prompt, "space_weather"),
            Triple(R.string.space_schedule, R.string.space_schedule_prompt, "space_schedule"),
            Triple(R.string.space_stocks, R.string.space_stocks_prompt, "space_stocks"),
            Triple(R.string.space_reminders, R.string.space_reminders_prompt, "space_reminders"),
        )
        for ((label, prompt, tag) in quick) {
            row.addView(button(context, label, tag, talk = false).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = context.dp(8)
                }
                setOnClickListener {
                    feedback(context.getString(R.string.space_sent, context.getString(label)))
                    ChatClient.send(context, context.getString(prompt), null, null) { result ->
                        if (!result.optBoolean("ok")) feedback(context.getString(R.string.space_failed))
                    }
                }
            })
        }
        bar.addView(row)
        bar.addView(button(context, R.string.space_talk, "space_talk", talk = true).apply {
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = context.dp(12) }
            setOnClickListener { context.startActivity(Intent(context, CallActivity::class.java)) }
        })
        return bar
    }
}
