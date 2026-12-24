package io.github.karamegy.giti.engine;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.SweepGradient;
import android.util.AttributeSet;
import android.view.View;

public class RadarView extends View {
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sweepPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint blipPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float angle = 0f;
    private final float[][] blips = {
            {0.35f, -0.45f, 0},
            {-0.52f, 0.28f, 1},
            {0.62f, 0.35f, 0},
            {-0.25f, -0.58f, 1}
    };

    public RadarView(Context context) {
        super(context);
        init();
    }

    public RadarView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setColor(Color.parseColor("#8800F3FF"));
        ringPaint.setStrokeWidth(3f);

        blipPaint.setStyle(Paint.Style.FILL);

        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setColor(Color.WHITE);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float r = Math.min(cx, cy) - 8f;
        if (r <= 10f) return;

        // Radar background disc
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setColor(Color.parseColor("#CC060C22"));
        canvas.drawCircle(cx, cy, r, bg);

        // Sweep gradient beam
        canvas.save();
        canvas.rotate(angle, cx, cy);
        SweepGradient sg = new SweepGradient(cx, cy,
                new int[]{Color.TRANSPARENT, Color.parseColor("#1100F3FF"), Color.parseColor("#AA00F3FF")},
                new float[]{0f, 0.72f, 1f});
        sweepPaint.setShader(sg);
        canvas.drawCircle(cx, cy, r, sweepPaint);
        canvas.restore();

        // Concentric rings & crosshairs
        canvas.drawCircle(cx, cy, r, ringPaint);
        canvas.drawCircle(cx, cy, r * 0.66f, ringPaint);
        canvas.drawCircle(cx, cy, r * 0.33f, ringPaint);
        canvas.drawLine(cx - r, cy, cx + r, cy, ringPaint);
        canvas.drawLine(cx, cy - r, cx, cy + r, ringPaint);

        // Pulsing blips
        for (int i = 0; i < blips.length; i++) {
            float bx = cx + blips[i][0] * r;
            float by = cy + blips[i][1] * r;
            float pulse = (float) (Math.sin(Math.toRadians(angle * 2 + i * 90)) * 0.5 + 0.5);
            blipPaint.setColor(blips[i][2] == 0 ? Color.parseColor("#FFD32A") : Color.parseColor("#FF3838"));
            blipPaint.setAlpha((int) (110 + pulse * 145));
            canvas.drawCircle(bx, by, 5f + pulse * 4f, blipPaint);
        }

        // Center UFO icon
        textPaint.setTextSize(r * 0.45f);
        canvas.drawText("🛸", cx, cy + r * 0.16f, textPaint);

        angle = (angle + 3.2f) % 360f;
        postInvalidateOnAnimation();
    }
}
