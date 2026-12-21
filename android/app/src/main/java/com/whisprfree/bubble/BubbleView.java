package com.whisprfree.bubble;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/** The round floating button. Purple = ready, red = listening, spinner = working. */
class BubbleView extends View {
    enum State { IDLE, LISTENING, WORKING }

    private State state = State.IDLE;
    private float level = 0f; // mic loudness 0..1 for the pulse ring
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint icon = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private float spin = 0f;

    BubbleView(Context c) {
        super(c);
        icon.setColor(0xFFFFFFFF);
        stroke.setColor(0xFFFFFFFF);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        ring.setStyle(Paint.Style.FILL);
        setLayerType(LAYER_TYPE_SOFTWARE, null); // needed for the soft shadow
    }

    void setState(State s) { state = s; level = 0f; invalidate(); }
    State getState() { return state; }
    void setLevel(float l) { level = Math.max(0f, Math.min(1f, l)); invalidate(); }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), cx = w / 2f, cy = h / 2f;
        float rad = Math.min(w, h) * 0.36f;

        if (state == State.LISTENING) {
            ring.setColor(0x40EF4444);
            c.drawCircle(cx, cy, rad * (1.12f + 0.25f * level), ring);
            fill.setShader(null);
            fill.setColor(0xFFEF4444);
        } else {
            fill.setShader(new LinearGradient(cx - rad, cy - rad, cx + rad, cy + rad,
                0xFF5B5BF6, 0xFF9B5CF6, Shader.TileMode.CLAMP));
        }
        fill.setShadowLayer(rad * 0.18f, 0, rad * 0.08f, 0x55000000);
        c.drawCircle(cx, cy, rad, fill);

        float u = rad / 10f; // icon unit
        if (state == State.WORKING) {
            stroke.setStrokeWidth(u * 1.6f);
            r.set(cx - 4.5f * u, cy - 4.5f * u, cx + 4.5f * u, cy + 4.5f * u);
            c.drawArc(r, spin, 270, false, stroke);
            spin = (spin + 12) % 360;
            postInvalidateOnAnimation();
            return;
        }
        if (state == State.LISTENING) { // stop square
            r.set(cx - 3.2f * u, cy - 3.2f * u, cx + 3.2f * u, cy + 3.2f * u);
            c.drawRoundRect(r, u, u, icon);
            return;
        }
        // microphone
        r.set(cx - 2.6f * u, cy - 5.6f * u, cx + 2.6f * u, cy + 2.0f * u);
        c.drawRoundRect(r, 2.6f * u, 2.6f * u, icon);
        stroke.setStrokeWidth(u * 1.3f);
        r.set(cx - 4.6f * u, cy - 4.0f * u, cx + 4.6f * u, cy + 4.2f * u);
        c.drawArc(r, 0, 180, false, stroke);
        c.drawLine(cx, cy + 4.2f * u, cx, cy + 6.4f * u, stroke);
    }
}
