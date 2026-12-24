package io.github.karamegy.giti.engine;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import io.github.karamegy.giti.audio.SpaceSoundEngine;

/**
 * Pure Native 60 FPS Multi-Touch 1v1 Split-Screen Galactic Duel Engine (Game 11).
 */
public class SplitScreenGameView extends SurfaceView implements SurfaceHolder.Callback, Runnable {

    public interface SplitEventListener {
        void onSplitHudUpdated(int p1Lives, int p1Score, int p2Lives, int p2Score);
        void onSplitWinner(String winnerName, int p1Score, int p2Score);
    }

    private Thread loopThread;
    private volatile boolean running = false;
    private volatile boolean active = false;
    private final Object lock = new Object();
    private final Random rng = new Random();
    private final SpaceSoundEngine sound;
    private SplitEventListener listener;

    private int width = 480, height = 800;
    private float dp = 1f;

    private float p1X = 240, p2X = 240;
    private int p1Lives = 12, p2Lives = 12;
    private int p1Score = 0, p2Score = 0;
    private boolean p1Auto = false, p2Auto = false;
    private float p1FireAcc = 0, p2FireAcc = 0, meteorAcc = 0;

    private static class Bolt {
        float x, y, vy;
        boolean fromP1;
    }

    private static class Meteor {
        float x, y, vy;
    }

    private static class Spark {
        float x, y, vx, vy, life;
        int color;
    }

    private final List<Bolt> bolts = new ArrayList<>();
    private final List<Meteor> meteors = new ArrayList<>();
    private final List<Spark> sparks = new ArrayList<>();

    private final Paint pFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF tmpRect = new RectF();

    public SplitScreenGameView(Context context) {
        this(context, null);
    }

    public SplitScreenGameView(Context context, AttributeSet attrs) {
        super(context, attrs);
        getHolder().addCallback(this);
        this.dp = getResources().getDisplayMetrics().density;
        this.sound = SpaceSoundEngine.getInstance(context);
        pText.setTextAlign(Paint.Align.CENTER);
    }

    public void setSplitEventListener(SplitEventListener l) {
        this.listener = l;
    }

    public void startDuel() {
        synchronized (lock) {
            p1Lives = 12; p2Lives = 12;
            p1Score = 0; p2Score = 0;
            p1Auto = false; p2Auto = false;
            p1X = width / 2f; p2X = width / 2f;
            bolts.clear();
            meteors.clear();
            sparks.clear();
            active = true;
        }
        notifyHud();
    }

    public void stopDuel() {
        active = false;
    }

    public void fireP1() {
        synchronized (lock) {
            if (!active) return;
            Bolt b = new Bolt();
            b.x = p1X;
            b.y = height - 92 * dp;
            b.vy = -13f * dp;
            b.fromP1 = true;
            bolts.add(b);
            sound.playLaser();
        }
    }

    public void fireP2() {
        synchronized (lock) {
            if (!active) return;
            Bolt b = new Bolt();
            b.x = p2X;
            b.y = 92 * dp;
            b.vy = 13f * dp;
            b.fromP1 = false;
            bolts.add(b);
            sound.playEnemyLaser();
        }
    }

    public void setP1AutoFire(boolean enable) { this.p1Auto = enable; }
    public void setP2AutoFire(boolean enable) { this.p2Auto = enable; }
    public boolean isP1AutoFire() { return p1Auto; }
    public boolean isP2AutoFire() { return p2Auto; }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!active) return false;
        int count = event.getPointerCount();
        float margin = 30 * dp;
        synchronized (lock) {
            for (int i = 0; i < count; i++) {
                float x = event.getX(i);
                float y = event.getY(i);
                if (y < height / 2f) {
                    p2X = Math.max(margin, Math.min(width - margin, x));
                } else {
                    p1X = Math.max(margin, Math.min(width - margin, x));
                }
            }
        }
        return true;
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        width = Math.max(getWidth(), 480);
        height = Math.max(getHeight(), 800);
        p1X = width / 2f;
        p2X = width / 2f;
        running = true;
        loopThread = new Thread(this, "SplitDuelLoop");
        loopThread.start();
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int w, int h) {
        synchronized (lock) {
            width = Math.max(w, 480);
            height = Math.max(h, 800);
        }
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        running = false;
        if (loopThread != null) {
            try { loopThread.join(400); } catch (InterruptedException ignored) {}
        }
    }

    @Override
    public void run() {
        long last = System.nanoTime();
        while (running) {
            long now = System.nanoTime();
            float rawMs = (now - last) / 1_000_000f;
            last = now;
            float dt = Math.min(rawMs / 16.67f, 2.2f);

            synchronized (lock) {
                if (active) updateDuel(dt, rawMs);
            }

            Canvas c = null;
            try {
                c = getHolder().lockCanvas();
                if (c != null) {
                    synchronized (lock) {
                        drawDuel(c);
                    }
                }
            } catch (Exception ignored) {
            } finally {
                if (c != null) {
                    try { getHolder().unlockCanvasAndPost(c); } catch (Exception ignored) {}
                }
            }

            long used = (System.nanoTime() - now) / 1_000_000L;
            if (16L - used > 1) {
                try { Thread.sleep(16L - used); } catch (InterruptedException ignored) {}
            }
        }
    }

    private void updateDuel(float dt, float rawMs) {
        if (p1Auto) {
            p1FireAcc += rawMs;
            if (p1FireAcc >= 165f) { p1FireAcc = 0; fireP1(); }
        }
        if (p2Auto) {
            p2FireAcc += rawMs;
            if (p2FireAcc >= 165f) { p2FireAcc = 0; fireP2(); }
        }
        meteorAcc += rawMs;
        if (meteorAcc >= 1150f) {
            meteorAcc = 0;
            Meteor m = new Meteor();
            m.x = 24 * dp + rng.nextFloat() * Math.max(20f, width - 48 * dp);
            boolean down = rng.nextBoolean();
            m.y = down ? 20 * dp : height - 20 * dp;
            m.vy = (down ? 4.2f : -4.2f) * dp;
            meteors.add(m);
        }

        float p1Y = height - 76 * dp;
        float p2Y = 76 * dp;
        float hitR = 26 * dp;

        for (int i = bolts.size() - 1; i >= 0; i--) {
            Bolt b = bolts.get(i);
            b.y += b.vy * dt;
            if (b.y < -30 || b.y > height + 30) {
                bolts.remove(i);
                continue;
            }
            if (b.fromP1 && Math.abs(b.x - p2X) < hitR && Math.abs(b.y - p2Y) < hitR) {
                p2Lives--;
                p1Score += 100;
                spawnBurst(p2X, p2Y, Color.parseColor("#00F3FF"));
                sound.playExplosion();
                bolts.remove(i);
                notifyHud();
                if (p2Lives <= 0) finishDuel("اللاعب 1 (المجرة الزرقاء)");
            } else if (!b.fromP1 && Math.abs(b.x - p1X) < hitR && Math.abs(b.y - p1Y) < hitR) {
                p1Lives--;
                p2Score += 100;
                spawnBurst(p1X, p1Y, Color.parseColor("#FF3838"));
                sound.playExplosion();
                bolts.remove(i);
                notifyHud();
                if (p1Lives <= 0) finishDuel("اللاعب 2 (المجرة الحمراء)");
            }
        }

        for (int i = meteors.size() - 1; i >= 0; i--) {
            Meteor m = meteors.get(i);
            m.y += m.vy * dt;
            if (m.y < -40 || m.y > height + 40) {
                meteors.remove(i);
                continue;
            }
            if (Math.abs(m.x - p1X) < hitR && Math.abs(m.y - p1Y) < hitR) {
                p1Lives--;
                spawnBurst(p1X, p1Y, Color.parseColor("#FF9F43"));
                sound.playExplosion();
                meteors.remove(i);
                notifyHud();
                if (p1Lives <= 0) finishDuel("اللاعب 2 (المجرة الحمراء)");
            } else if (Math.abs(m.x - p2X) < hitR && Math.abs(m.y - p2Y) < hitR) {
                p2Lives--;
                spawnBurst(p2X, p2Y, Color.parseColor("#FF9F43"));
                sound.playExplosion();
                meteors.remove(i);
                notifyHud();
                if (p2Lives <= 0) finishDuel("اللاعب 1 (المجرة الزرقاء)");
            }
        }

        for (int i = sparks.size() - 1; i >= 0; i--) {
            Spark s = sparks.get(i);
            s.x += s.vx * dt;
            s.y += s.vy * dt;
            s.life -= dt;
            if (s.life <= 0) sparks.remove(i);
        }
    }

    private void finishDuel(String winner) {
        active = false;
        p1Auto = false;
        p2Auto = false;
        final int s1 = p1Score, s2 = p2Score;
        if (listener != null) {
            post(() -> listener.onSplitWinner(winner, s1, s2));
        }
    }

    private void spawnBurst(float x, float y, int color) {
        for (int i = 0; i < 16; i++) {
            Spark s = new Spark();
            double a = rng.nextDouble() * Math.PI * 2;
            float spd = (2 + rng.nextFloat() * 4.5f) * dp;
            s.x = x; s.y = y;
            s.vx = (float) Math.cos(a) * spd;
            s.vy = (float) Math.sin(a) * spd;
            s.life = 18f;
            s.color = color;
            sparks.add(s);
        }
    }

    private void drawDuel(Canvas c) {
        // Top half (Player 2 - Red Galaxy)
        pFill.setColor(Color.parseColor("#230010"));
        c.drawRect(0, 0, width, height / 2f, pFill);
        // Bottom half (Player 1 - Blue Galaxy)
        pFill.setColor(Color.parseColor("#00142D"));
        c.drawRect(0, height / 2f, width, height, pFill);

        // Glowing divider
        pStroke.setColor(Color.parseColor("#00F3FF"));
        pStroke.setStrokeWidth(3f * dp);
        c.drawLine(0, height / 2f, width, height / 2f, pStroke);

        // Bolts
        for (int i = 0; i < bolts.size(); i++) {
            Bolt b = bolts.get(i);
            pFill.setColor(b.fromP1 ? Color.parseColor("#00F3FF") : Color.parseColor("#FF3838"));
            tmpRect.set(b.x - 4 * dp, b.y - 12 * dp, b.x + 4 * dp, b.y + 12 * dp);
            c.drawRoundRect(tmpRect, 4 * dp, 4 * dp, pFill);
        }

        // Meteors
        pText.setColor(Color.WHITE);
        pText.setTextSize(26 * dp);
        for (int i = 0; i < meteors.size(); i++) {
            Meteor m = meteors.get(i);
            c.drawText("☄️", m.x, m.y + 9 * dp, pText);
        }

        // Ships
        pText.setTextSize(36 * dp);
        c.drawText("🚀", p2X, 86 * dp, pText);
        c.drawText("🛸", p1X, height - 64 * dp, pText);

        // Sparks
        for (int i = 0; i < sparks.size(); i++) {
            Spark s = sparks.get(i);
            pFill.setColor(s.color);
            pFill.setAlpha((int) Math.min(255, s.life * 14));
            c.drawCircle(s.x, s.y, 4 * dp, pFill);
        }
        pFill.setAlpha(255);
    }

    private void notifyHud() {
        if (listener == null) return;
        final int l1 = p1Lives, s1 = p1Score, l2 = p2Lives, s2 = p2Score;
        post(() -> listener.onSplitHudUpdated(l1, s1, l2, s2));
    }
}
