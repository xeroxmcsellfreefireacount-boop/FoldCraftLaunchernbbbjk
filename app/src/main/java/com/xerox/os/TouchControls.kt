package com.xerox.os

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View
import org.json.JSONObject
import kotlin.math.min

/** Persisted, editable mapping for the on-screen control layout. */
data class TouchControlProfile(
    val moveUp: String = "W", val moveDown: String = "S",
    val moveLeft: String = "A", val moveRight: String = "D",
    val actionA: String = "SPACE", val actionB: String = "E",
    val actionX: String = "R", val actionY: String = "Q",
    val lookSensitivity: Float = 1.0f
) {
    fun toJson() = JSONObject().apply {
        put("moveUp", moveUp); put("moveDown", moveDown); put("moveLeft", moveLeft); put("moveRight", moveRight)
        put("actionA", actionA); put("actionB", actionB); put("actionX", actionX); put("actionY", actionY)
        put("lookSensitivity", lookSensitivity.toDouble())
    }.toString()

    companion object {
        fun fromJson(raw: String?): TouchControlProfile = runCatching {
            val o = JSONObject(raw ?: "{}")
            TouchControlProfile(
                o.optString("moveUp", "W"), o.optString("moveDown", "S"),
                o.optString("moveLeft", "A"), o.optString("moveRight", "D"),
                o.optString("actionA", "SPACE"), o.optString("actionB", "E"),
                o.optString("actionX", "R"), o.optString("actionY", "Q"),
                o.optDouble("lookSensitivity", 1.0).toFloat().coerceIn(0.25f, 3f)
            )
        }.getOrDefault(TouchControlProfile())
    }
}

/**
 * Touch-layout preview and multi-touch event recognizer. It reports mapped key
 * transitions to a sink. The current app only ships a diagnostic sink; there is
 * no Wine/XServer input endpoint in this source tree to consume real game input.
 */
interface GameInputSink {
    fun keyState(key: String, pressed: Boolean)
    fun lookDelta(dx: Float, dy: Float)
}

class TouchControlOverlay(context: Context, private val profile: TouchControlProfile,
                          private val sink: GameInputSink) : View(context) {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(165, 35, 40, 52); style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(238, 48, 58); style = Paint.Style.STROKE; strokeWidth = 3f }
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 30f; textAlign = Paint.Align.CENTER }
    private val active = mutableMapOf<Int, String>()
    private var joyPointer = -1
    private var joyX = 0f; private var joyY = 0f
    private var lastLookX = Float.NaN; private var lastLookY = Float.NaN
    private val pressed = mutableSetOf<String>()
    var eventCount: Int = 0; private set
    var onEvent: ((String) -> Unit)? = null

    private fun radius() = min(width, height) * 0.105f
    private fun joyCenterX() = width * 0.18f
    private fun joyCenterY() = height * 0.76f
    private fun buttonCenters() = listOf(
        Triple(width * .83f, height * .76f, profile.actionA),
        Triple(width * .93f, height * .65f, profile.actionB),
        Triple(width * .73f, height * .65f, profile.actionX),
        Triple(width * .83f, height * .54f, profile.actionY)
    )

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val r = radius()
        canvas.drawCircle(joyCenterX(), joyCenterY(), r * 1.55f, fill)
        canvas.drawCircle(joyCenterX(), joyCenterY(), r * 1.55f, stroke)
        canvas.drawCircle(joyX.takeIf { joyPointer >= 0 } ?: joyCenterX(), joyY.takeIf { joyPointer >= 0 } ?: joyCenterY(), r * .65f, stroke)
        canvas.drawText("${profile.moveUp}/${profile.moveLeft}", joyCenterX(), joyCenterY() - r * 1.75f, label)
        canvas.drawText("${profile.moveDown}/${profile.moveRight}", joyCenterX(), joyCenterY() + r * 2.05f, label)
        buttonCenters().forEach { (x, y, key) ->
            val activeNow = pressed.contains(key)
            val old = fill.color
            fill.color = if (activeNow) Color.argb(220, 238, 48, 58) else Color.argb(165, 35, 40, 52)
            canvas.drawCircle(x, y, r * .72f, fill); fill.color = old
            canvas.drawCircle(x, y, r * .72f, stroke)
            canvas.drawText(key, x, y + label.textSize * .35f, label)
        }
        label.textSize = 22f
        canvas.drawText("TOUCH LAYOUT TEST • not connected to Wine yet", width / 2f, height * .12f, label)
        label.textSize = 30f
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val r = radius()
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val i = event.actionIndex; val id = event.getPointerId(i); val x = event.getX(i); val y = event.getY(i)
                if (joyPointer == -1 && distance(x, y, joyCenterX(), joyCenterY()) < r * 2.0f) {
                    joyPointer = id; joyX = x; joyY = y; updateJoystick(x, y)
                } else {
                    val hit = buttonCenters().minByOrNull { distance(x, y, it.first, it.second) }
                    if (hit != null && distance(x, y, hit.first, hit.second) <= r) {
                        active[id] = hit.third; setKey(hit.third, true)
                    } else if (x > width * .42f) { lastLookX = x; lastLookY = y }
                }
                invalidate(); return true
            }
            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until event.pointerCount) {
                    val id = event.getPointerId(i); val x = event.getX(i); val y = event.getY(i)
                    if (id == joyPointer) { joyX = x; joyY = y; updateJoystick(x, y) }
                    else if (active[id] == null && x > width * .42f) {
                        if (!lastLookX.isNaN()) sink.lookDelta((x - lastLookX) * profile.lookSensitivity, (y - lastLookY) * profile.lookSensitivity)
                        lastLookX = x; lastLookY = y; eventCount++; onEvent?.invoke("LOOK")
                    }
                }
                invalidate(); return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                val i = if (event.actionMasked == MotionEvent.ACTION_CANCEL) -1 else event.actionIndex
                if (i >= 0) {
                    val id = event.getPointerId(i); active.remove(id)?.let { setKey(it, false) }
                    if (id == joyPointer) { joyPointer = -1; releaseMovement() }
                } else { active.values.toList().forEach { setKey(it, false) }; active.clear(); joyPointer = -1; releaseMovement() }
                lastLookX = Float.NaN; lastLookY = Float.NaN; invalidate(); return true
            }
        }
        return true
    }

    private fun updateJoystick(x: Float, y: Float) {
        val dx = x - joyCenterX(); val dy = y - joyCenterY(); val threshold = radius() * .38f
        setKey(profile.moveLeft, dx < -threshold); setKey(profile.moveRight, dx > threshold)
        setKey(profile.moveUp, dy < -threshold); setKey(profile.moveDown, dy > threshold)
    }
    private fun releaseMovement() { listOf(profile.moveUp, profile.moveDown, profile.moveLeft, profile.moveRight).forEach { setKey(it, false) } }
    private fun setKey(key: String, down: Boolean) {
        val changed = if (down) pressed.add(key) else pressed.remove(key)
        if (changed) { sink.keyState(key, down); eventCount++; onEvent?.invoke("${if (down) "DOWN" else "UP"}:$key") }
    }
    private fun distance(x1: Float, y1: Float, x2: Float, y2: Float) = kotlin.math.hypot(x1 - x2, y1 - y2)
}

class DiagnosticInputSink : GameInputSink {
    val events = mutableListOf<String>()
    override fun keyState(key: String, pressed: Boolean) { events.add("${if (pressed) "DOWN" else "UP"}:$key") }
    override fun lookDelta(dx: Float, dy: Float) { events.add("LOOK:${dx.toInt()},${dy.toInt()}") }
}
