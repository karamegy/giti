package io.github.karamegy.giti.engine;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.util.Base64;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import io.github.karamegy.giti.audio.SpaceSoundEngine;
import io.github.karamegy.giti.data.FirebaseManager;
import io.github.karamegy.giti.models.PilotData;

/**
 * Pure Native 60 FPS Hardware-Accelerated Canvas Space Arcade Engine.
 * Supports all 10 single-player modes, custom vector Pharaoh & Mercenary fleets,
 * Giant Bosses, Particles, Combos, Homing Missiles, EMP Shockwave, Hyper-Beam,
 * AI Wingman Drones, and Kids Theme.
 */
public class SpaceGameView extends SurfaceView implements SurfaceHolder.Callback, Runnable {

    public interface GameEventListener {
        void onHudUpdated(long score, int level, int lives, long gems, int combo);
        void onSpecialWeaponsUpdated(int empPct, int beamPct);
        void onBossHudUpdated(boolean visible, String bossName, int hpPct);
        void onWaveBanner(String message);
        void onGameOver(long finalScore, int finalLevel, long highScore, long gems);
    }

    private Thread gameThread;
    private volatile boolean surfaceReady = false;
    private volatile boolean runningThread = false;
    private volatile boolean playing = false;
    private volatile boolean paused = false;

    private final Object lock = new Object();
    private final Random rng = new Random();
    private final SpaceSoundEngine sound;
    private final FirebaseManager fm;
    private PilotData pilot;
    private GameEventListener listener;

    private int width = 480;
    private int height = 800;
    private float dp = 1f;

    // Game State
    private int currentGame = 1;
    private long score = 0;
    private int lives = 12;
    private int level = 1;
    private int weaponTier = 1;
    private int homingAmmo = 0;
    private float empCharge = 100f;
    private float beamCharge = 100f;
    private float hyperBeamTimer = 0f;
    private float beamTickAcc = 0f;
    private float empWaveRadius = 0f;
    private float empWaveAlpha = 0f;
    private float empWaveX = 0f, empWaveY = 0f;
    private boolean hasShield = true;
    private boolean autoFire = false;
    private float autoFireAcc = 0f;
    private float spawnAcc = 0f;
    private float spawnIntervalMs = 640f;
    private float baseSpeed = 4.2f;
    private long nextBossScore = 240;

    // Combo & Screen Shake
    private int comboCount = 0;
    private float comboTimer = 0f;
    private float shakeTimer = 0f;
    private float bgTime = 0f;

    // Player coordinates
    private float playerX = 240f;
    private float playerY = 640f;
    private float targetPlayerX = 240f;

    // Entities
    private static class Star {
        float x, y, speed, size, phase;
        int layer;
    }

    private static class Projectile {
        float x, y, vx, vy, w, h;
        int damage;
        int color;
        boolean homing;
        boolean isEnemy;
        boolean isBossBolt;
    }

    private static class Entity {
        float x, y, baseX, vx, vy, w, h, phase;
        String kind; // warship, meteor, star, heart, shield, gem, weapon_up, homing_pack, mine
        String warshipType; // pharaoh_horus, pharaoh_anubis, merc_viper, merc_dreadnought
        String pattern; // sine, sine_slow, zigzag, tracker, straight
        int hp, maxHp, scoreVal;
        float shootTimer, stunTimer, hitFlash;
    }

    private static class Boss {
        String name;
        boolean isPharaoh;
        float x, y, targetY, w, h, vx;
        int hp, maxHp;
        float shootTimer, summonTimer, hitFlash;
    }

    private static class Particle {
        float x, y, vx, vy, life, maxLife, size;
        int color;
    }

    private static class FloatingText {
        float x, y, life;
        String text;
        int color;
    }

    private final List<Star> stars = new ArrayList<>();
    private final List<Projectile> playerProjs = new ArrayList<>();
    private final List<Projectile> enemyProjs = new ArrayList<>();
    private final List<Entity> entities = new ArrayList<>();
    private final List<Particle> particles = new ArrayList<>();
    private final List<FloatingText> floatingTexts = new ArrayList<>();
    private Boss currentBoss = null;

    // Reusable Paints
    private final Paint pBg = new Paint();
    private final Paint pFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path tmpPath = new Path();
    private final RectF tmpRect = new RectF();

    public SpaceGameView(Context context) {
        this(context, null);
    }

    public SpaceGameView(Context context, AttributeSet attrs) {
        super(context, attrs);
        getHolder().addCallback(this);
        this.dp = getResources().getDisplayMetrics().density;
        this.sound = SpaceSoundEngine.getInstance(context);
        this.fm = FirebaseManager.getInstance(context);
        this.pilot = fm.getCurrentPilot();

        pStroke.setStyle(Paint.Style.STROKE);
        pText.setTextAlign(Paint.Align.CENTER);
        setFocusable(true);
    }

    public void setGameEventListener(GameEventListener listener) {
        this.listener = listener;
    }

    public boolean isPlaying() { return playing; }
    public boolean isPaused() { return paused; }
    public boolean isAutoFire() { return autoFire; }
    public long getScore() { return score; }
    public int getLevel() { return level; }

    public void startGame(int gameMode) {
        synchronized (lock) {
            this.pilot = fm.getCurrentPilot();
            this.currentGame = gameMode;
            this.score = 0;
            this.lives = 12;
            this.level = 1;
            this.weaponTier = (gameMode == 8 || gameMode == 10) ? 3 : 1;
            this.homingAmmo = (gameMode == 8) ? 15 : 0;
            this.empCharge = 100f;
            this.beamCharge = 100f;
            this.hyperBeamTimer = 0f;
            this.empWaveAlpha = 0f;
            this.hasShield = true;
            this.autoFire = false;
            this.comboCount = 0;
            this.comboTimer = 0f;
            this.shakeTimer = 0f;
            this.nextBossScore = (gameMode == 9) ? 40 : 240;

            float[] speeds = {0, 3.6f, 4.4f, 5.2f, 3.8f, 4.6f, 4.3f, 5.6f, 4.6f, 4.8f, 4.9f};
            float[] rates = {0, 700f, 540f, 470f, 620f, 530f, 540f, 450f, 510f, 580f, 480f};
            float speedFactor = pilot.hasItem("time_warp") ? 0.75f : 1.0f;
            this.baseSpeed = (gameMode >= 1 && gameMode <= 10 ? speeds[gameMode] : 4.2f) * speedFactor;
            this.spawnIntervalMs = (gameMode >= 1 && gameMode <= 10 ? rates[gameMode] : 600f);
            this.spawnAcc = 0f;

            playerProjs.clear();
            enemyProjs.clear();
            entities.clear();
            particles.clear();
            floatingTexts.clear();
            currentBoss = null;

            playerX = width / 2f;
            targetPlayerX = playerX;
            playerY = height - 145f * dp;

            playing = true;
            paused = false;
        }
        notifyHud();
        notifySpecials();
        notifyBoss();
        notifyBanner("⚔️ المستوى 1: هجوم الأسطول الفرعوني والمرتزقة!");
    }

    public void setPaused(boolean p) {
        this.paused = p;
    }

    public void stopGame() {
        synchronized (lock) {
            playing = false;
            paused = false;
            autoFire = false;
            playerProjs.clear();
            enemyProjs.clear();
            entities.clear();
            currentBoss = null;
        }
    }

    public void setAutoFire(boolean enable) {
        this.autoFire = enable;
    }

    public void fireWeapon() {
        synchronized (lock) {
            if (!playing || paused) return;
            int projColor = Color.parseColor("#00F3FF");
            int baseDamage = 1;
            float pw = 5f * dp;

            if (pilot.hasItem("supernova_gold")) { projColor = Color.parseColor("#F1C40F"); baseDamage = 3; pw = 9f * dp; }
            else if (pilot.hasItem("blackhole_purple")) { projColor = Color.parseColor("#A55EEA"); baseDamage = 3; pw = 8.5f * dp; }
            else if (pilot.hasItem("emerald_quantum")) { projColor = Color.parseColor("#2ECC71"); baseDamage = 2; pw = 7f * dp; }
            else if (pilot.hasItem("lava_red")) { projColor = Color.parseColor("#FF3838"); baseDamage = 2; pw = 7f * dp; }
            else if (pilot.hasItem("plasma_blue")) { projColor = Color.parseColor("#00F3FF"); baseDamage = 2; pw = 7f * dp; }
            else if (currentGame == 8 || currentGame == 10 || weaponTier >= 4) { projColor = Color.parseColor("#FF9F43"); baseDamage = 3; pw = 8f * dp; }
            else if (weaponTier == 3) { projColor = Color.parseColor("#2ECC71"); baseDamage = 2; pw = 7f * dp; }
            else if (weaponTier == 2) { projColor = Color.parseColor("#FF3838"); baseDamage = 2; pw = 6.5f * dp; }

            if (weaponTier == 1) {
                sound.playLaser();
                spawnPlayerProj(0, 0, projColor, baseDamage, pw, false);
            } else if (weaponTier == 2) {
                sound.playLaser();
                spawnPlayerProj(-12 * dp, 0, projColor, baseDamage, pw, false);
                spawnPlayerProj(12 * dp, 0, projColor, baseDamage, pw, false);
            } else if (weaponTier == 3) {
                sound.playLaser();
                spawnPlayerProj(0, 0, projColor, baseDamage, pw, false);
                spawnPlayerProj(-14 * dp, -1.7f * dp, projColor, baseDamage, pw, false);
                spawnPlayerProj(14 * dp, 1.7f * dp, projColor, baseDamage, pw, false);
            } else if (weaponTier == 4) {
                sound.playLaser();
                spawnPlayerProj(-10 * dp, 0, projColor, baseDamage, pw, false);
                spawnPlayerProj(10 * dp, 0, projColor, baseDamage, pw, false);
                spawnPlayerProj(-22 * dp, -2.3f * dp, Color.parseColor("#00F3FF"), 1, 5f * dp, false);
                spawnPlayerProj(22 * dp, 2.3f * dp, Color.parseColor("#00F3FF"), 1, 5f * dp, false);
            } else {
                sound.playMissile();
                spawnPlayerProj(0, 0, projColor, baseDamage, pw, false);
                spawnPlayerProj(-14 * dp, -1.2f * dp, projColor, baseDamage, pw, false);
                spawnPlayerProj(14 * dp, 1.2f * dp, projColor, baseDamage, pw, false);
                spawnPlayerProj(-26 * dp, -2.4f * dp, Color.parseColor("#FF9F43"), 3, 8f * dp, true);
                spawnPlayerProj(26 * dp, 2.4f * dp, Color.parseColor("#FF9F43"), 3, 8f * dp, true);
            }

            if (homingAmmo > 0 && weaponTier < 5) {
                homingAmmo--;
                sound.playMissile();
                spawnPlayerProj(0, 0, Color.parseColor("#FF9F43"), 4, 9f * dp, true);
            }

            if (pilot.hasItem("ai_drone")) {
                spawnPlayerProj(-36 * dp, -0.4f * dp, Color.parseColor("#00F3FF"), 1, 4.5f * dp, false);
                spawnPlayerProj(36 * dp, 0.4f * dp, Color.parseColor("#00F3FF"), 1, 4.5f * dp, false);
            }
        }
    }

    private void spawnPlayerProj(float offsetX, float vx, int color, int damage, float w, boolean homing) {
        if (playerProjs.size() > 64) return;
        Projectile p = new Projectile();
        p.x = playerX + offsetX;
        p.y = playerY - 22 * dp;
        p.vx = vx;
        p.vy = homing ? -10.5f * dp : -14.5f * dp;
        p.w = w;
        p.h = homing ? 24 * dp : 22 * dp;
        p.color = color;
        p.damage = damage;
        p.homing = homing;
        p.isEnemy = false;
        playerProjs.add(p);
    }

    public void activateEMP() {
        synchronized (lock) {
            if (!playing || paused || empCharge < 100f) return;
            empCharge = 0f;
            empWaveX = playerX;
            empWaveY = playerY;
            empWaveRadius = 25 * dp;
            empWaveAlpha = 255f;
            shakeTimer = 18f;
            sound.playEmp();
            SpaceSoundEngine.vibrate(getContext(), 75);

            enemyProjs.clear();
            for (int i = entities.size() - 1; i >= 0; i--) {
                Entity ent = entities.get(i);
                if ("warship".equals(ent.kind) || "meteor".equals(ent.kind) || "mine".equals(ent.kind)) {
                    ent.stunTimer = 140f;
                    ent.hp -= 3;
                    if (ent.hp <= 0) {
                        spawnExplosion(ent.x + ent.w / 2f, ent.y + ent.h / 2f, Color.parseColor("#00F3FF"), 18);
                        addScore(ent.scoreVal, ent.x + ent.w / 2f, ent.y);
                        entities.remove(i);
                    }
                }
            }
            if (currentBoss != null) {
                int empDmg = Math.max(12, Math.round(currentBoss.maxHp * 0.25f));
                damageBossLocked(empDmg);
            }
        }
        notifySpecials();
        notifyHud();
        notifyBanner("🌀 نبضة EMP: تم تدمير قذائف العدو وشل الأسطول!");
    }

    public void activateHyperBeam() {
        synchronized (lock) {
            if (!playing || paused || beamCharge < 100f) return;
            beamCharge = 0f;
            hyperBeamTimer = 155f;
            beamTickAcc = 0f;
            sound.playBeam();
            SpaceSoundEngine.vibrate(getContext(), 60);
        }
        notifySpecials();
        notifyBanner("☀️ إطلاق الشعاع الكوني الحارق!");
    }

    public String captureBattleCardBase64() {
        Bitmap bmp = Bitmap.createBitmap(480, 240, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint bg = new Paint();
        bg.setShader(new LinearGradient(0, 0, 480, 240,
                Color.parseColor("#0B0C2A"), Color.parseColor("#1D1042"), Shader.TileMode.CLAMP));
        c.drawRect(0, 0, 480, 240, bg);

        Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(5f);
        border.setColor(Color.parseColor("#00F3FF"));
        c.drawRoundRect(new RectF(8, 8, 472, 232), 20, 20, border);

        Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
        txt.setColor(Color.parseColor("#00F3FF"));
        txt.setTextSize(26f);
        txt.setFakeBoldText(true);
        txt.setTextAlign(Paint.Align.RIGHT);
        c.drawText("🚀 بطاقة معركة الفضاء (Native V11)", 452, 52, txt);

        txt.setColor(Color.WHITE);
        txt.setTextSize(22f);
        c.drawText("البطل: " + pilot.name + "  " + pilot.ship, 452, 102, txt);
        txt.setColor(Color.parseColor("#F1C40F"));
        c.drawText("المستوى: " + level + "   |   النتيجة: " + score + " ⭐", 452, 148, txt);
        txt.setColor(Color.parseColor("#2ECC71"));
        txt.setTextSize(19f);
        c.drawText("اللعبة رقم #" + currentGame + "  |  الجواهر: 💎 " + pilot.gems, 452, 195, txt);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        bmp.compress(Bitmap.CompressFormat.PNG, 90, baos);
        bmp.recycle();
        return "data:image/png;base64," + Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!playing || paused) return false;
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
            float tx = event.getX();
            float margin = 32f * dp;
            targetPlayerX = Math.max(margin, Math.min(width - margin, tx));
            return true;
        }
        return super.onTouchEvent(event);
    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        surfaceReady = true;
        width = Math.max(getWidth(), 480);
        height = Math.max(getHeight(), 800);
        playerX = width / 2f;
        targetPlayerX = playerX;
        playerY = height - 145f * dp;
        initStarfield();
        startLoopThread();
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int w, int h) {
        synchronized (lock) {
            width = Math.max(w, 480);
            height = Math.max(h, 800);
            playerY = height - 145f * dp;
            playerX = Math.max(32f * dp, Math.min(width - 32f * dp, playerX));
            targetPlayerX = playerX;
            if (stars.isEmpty()) initStarfield();
        }
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        surfaceReady = false;
        stopLoopThread();
    }

    private void startLoopThread() {
        if (runningThread) return;
        runningThread = true;
        gameThread = new Thread(this, "SpaceGameLoop");
        gameThread.start();
    }

    private void stopLoopThread() {
        runningThread = false;
        if (gameThread != null) {
            try {
                gameThread.join(400);
            } catch (InterruptedException ignored) {}
            gameThread = null;
        }
    }

    private void initStarfield() {
        stars.clear();
        for (int i = 0; i < 65; i++) {
            Star s = new Star();
            s.x = rng.nextFloat() * width;
            s.y = rng.nextFloat() * height;
            s.layer = i % 3;
            s.speed = (s.layer == 0 ? 1.1f : (s.layer == 1 ? 2.4f : 4.2f)) * dp;
            s.size = (s.layer == 0 ? 1.2f : (s.layer == 1 ? 2.0f : 2.9f)) * dp;
            s.phase = rng.nextFloat() * 6.28f;
            stars.add(s);
        }
    }

    @Override
    public void run() {
        long lastTime = System.nanoTime();
        while (runningThread && surfaceReady) {
            long now = System.nanoTime();
            float rawMs = (now - lastTime) / 1_000_000f;
            lastTime = now;
            float dt = Math.min(rawMs / 16.67f, 2.2f);

            synchronized (lock) {
                updateBackground(dt);
                if (playing && !paused) {
                    updateGameplay(dt, rawMs);
                }
            }

            Canvas canvas = null;
            try {
                canvas = getHolder().lockCanvas();
                if (canvas != null) {
                    synchronized (lock) {
                        renderFrame(canvas);
                    }
                }
            } catch (Exception ignored) {
            } finally {
                if (canvas != null) {
                    try {
                        getHolder().unlockCanvasAndPost(canvas);
                    } catch (Exception ignored) {}
                }
            }

            long frameUsedMs = (System.nanoTime() - now) / 1_000_000L;
            long sleepMs = 16L - frameUsedMs;
            if (sleepMs > 1) {
                try { Thread.sleep(sleepMs); } catch (InterruptedException ignored) {}
            }
        }
    }

    private void updateBackground(float dt) {
        bgTime += 0.015f * dt;
        float speedMult = (currentGame == 7 && playing) ? 2.6f : 1.0f;
        for (int i = 0; i < stars.size(); i++) {
            Star s = stars.get(i);
            s.y += s.speed * speedMult * dt;
            s.phase += 0.08f * dt;
            if (s.y > height + 10) {
                s.y = -8;
                s.x = rng.nextFloat() * width;
            }
        }
    }

    private void updateGameplay(float dt, float rawMs) {
        // Smooth player tracking
        playerX += (targetPlayerX - playerX) * Math.min(1f, 0.35f * dt);

        if (shakeTimer > 0) shakeTimer = Math.max(0, shakeTimer - dt);
        if (comboTimer > 0) {
            comboTimer -= dt;
            if (comboTimer <= 0) {
                comboCount = 0;
                notifyHud();
            }
        }

        // EMP shockwave expansion
        if (empWaveAlpha > 0) {
            empWaveRadius += 22f * dp * dt;
            empWaveAlpha = Math.max(0f, empWaveAlpha - 8.5f * dt);
        }

        // Auto-Fire
        if (autoFire) {
            autoFireAcc += rawMs;
            if (autoFireAcc >= 145f) {
                autoFireAcc = 0f;
                fireWeapon();
            }
        }

        // Entity Spawner
        spawnAcc += rawMs;
        if (spawnAcc >= spawnIntervalMs) {
            spawnAcc = 0f;
            spawnWaveEntity();
        }

        // Hyper-Beam damage ticks
        if (hyperBeamTimer > 0) {
            hyperBeamTimer -= dt;
            beamTickAcc += dt;
            if (beamTickAcc >= 7f) {
                beamTickAcc = 0f;
                float beamHalf = 22f * dp;
                if (currentBoss != null && currentBoss.x < playerX + beamHalf && currentBoss.x + currentBoss.w > playerX - beamHalf) {
                    damageBossLocked(2);
                    sound.playHit();
                }
                for (int i = entities.size() - 1; i >= 0; i--) {
                    Entity ent = entities.get(i);
                    if (("warship".equals(ent.kind) || "meteor".equals(ent.kind) || "mine".equals(ent.kind))
                            && ent.x < playerX + beamHalf && ent.x + ent.w > playerX - beamHalf && ent.y < playerY) {
                        ent.hp -= 3;
                        if (ent.hp <= 0) {
                            spawnExplosion(ent.x + ent.w / 2f, ent.y + ent.h / 2f, Color.parseColor("#FFD32A"), 16);
                            addScore(ent.scoreVal, ent.x + ent.w / 2f, ent.y);
                            entities.remove(i);
                        }
                    }
                }
            }
        }

        // Update Player Projectiles
        for (int i = playerProjs.size() - 1; i >= 0; i--) {
            Projectile p = playerProjs.get(i);
            if (p.homing) {
                float[] tgt = findNearestTarget(p.x, p.y);
                if (tgt != null) {
                    float dx = tgt[0] - p.x;
                    float dy = tgt[1] - p.y;
                    float len = Math.max(1f, (float) Math.hypot(dx, dy));
                    float dvx = (dx / len) * 12f * dp;
                    float dvy = (dy / len) * 12f * dp;
                    p.vx += (dvx - p.vx) * 0.16f * dt;
                    p.vy += (dvy - p.vy) * 0.16f * dt;
                }
            }
            p.x += p.vx * dt;
            p.y += p.vy * dt;

            if (p.y < -40 * dp || p.x < -30 * dp || p.x > width + 30 * dp) {
                playerProjs.remove(i);
                continue;
            }

            boolean hit = false;
            if (currentBoss != null) {
                if (p.x + p.w / 2f > currentBoss.x + 8 * dp && p.x - p.w / 2f < currentBoss.x + currentBoss.w - 8 * dp
                        && p.y < currentBoss.y + currentBoss.h - 10 * dp && p.y + p.h > currentBoss.y + 8 * dp) {
                    hit = true;
                    sound.playHit();
                    spawnSparks(p.x, p.y, p.color, 5);
                    addWeaponEnergy(2f, 2f);
                    damageBossLocked(p.damage);
                }
            }

            if (!hit) {
                for (int j = entities.size() - 1; j >= 0; j--) {
                    Entity ent = entities.get(j);
                    if (!"warship".equals(ent.kind) && !"meteor".equals(ent.kind) && !"mine".equals(ent.kind)) continue;
                    if (p.x + p.w / 2f > ent.x && p.x - p.w / 2f < ent.x + ent.w
                            && p.y < ent.y + ent.h && p.y + p.h > ent.y) {
                        hit = true;
                        ent.hp -= p.damage;
                        ent.hitFlash = 4f;
                        if (ent.hp <= 0) {
                            spawnExplosion(ent.x + ent.w / 2f, ent.y + ent.h / 2f,
                                    "warship".equals(ent.kind) ? Color.parseColor("#FFD32A") : Color.parseColor("#FF9F43"), 18);
                            sound.playExplosion();
                            SpaceSoundEngine.vibrate(getContext(), 18);
                            registerKillCombo();
                            addScore(ent.scoreVal, ent.x + ent.w / 2f, ent.y);
                            addWeaponEnergy("warship".equals(ent.kind) ? 9f : 4f, "warship".equals(ent.kind) ? 8f : 3f);

                            if ("warship".equals(ent.kind) && rng.nextFloat() < 0.27f) {
                                float r = rng.nextFloat();
                                spawnPickupAt(r < 0.40f ? "weapon_up" : (r < 0.75f ? "homing_pack" : "gem"),
                                        ent.x + ent.w / 2f, ent.y + ent.h / 2f);
                            }
                            entities.remove(j);
                        } else {
                            sound.playHit();
                            spawnSparks(p.x, p.y, p.color, 5);
                        }
                        break;
                    }
                }
            }

            if (hit) {
                playerProjs.remove(i);
            }
        }

        // Update Boss
        if (currentBoss != null) {
            if (currentBoss.hitFlash > 0) currentBoss.hitFlash -= dt;
            if (currentBoss.y < currentBoss.targetY) {
                currentBoss.y += 2.4f * dp * dt;
            } else {
                currentBoss.x += currentBoss.vx * dt;
                if (currentBoss.x <= 10 * dp || currentBoss.x + currentBoss.w >= width - 10 * dp) {
                    currentBoss.vx = -currentBoss.vx;
                }
            }
            currentBoss.shootTimer += dt;
            float cd = Math.max(42f, 92f - level * 5f);
            if (currentBoss.shootTimer >= cd) {
                currentBoss.shootTimer = 0f;
                float cx = currentBoss.x + currentBoss.w / 2f;
                float by = currentBoss.y + currentBoss.h - 10 * dp;
                sound.playEnemyLaser();
                spawnEnemyProj(cx, by, 0, 5.5f * dp, Color.parseColor("#FF007F"), true);
                spawnEnemyProj(cx - 28 * dp, by - 8 * dp, -1.7f * dp, 5.1f * dp, Color.parseColor("#FF007F"), true);
                spawnEnemyProj(cx + 28 * dp, by - 8 * dp, 1.7f * dp, 5.1f * dp, Color.parseColor("#FF007F"), true);
            }
            currentBoss.summonTimer += dt;
            if (currentBoss.hp < currentBoss.maxHp * 0.55f && currentBoss.summonTimer > 250f && entities.size() < 7) {
                currentBoss.summonTimer = 0f;
                spawnWarship(currentBoss.isPharaoh ? "pharaoh_horus" : "merc_viper", 24 * dp);
                spawnWarship(currentBoss.isPharaoh ? "pharaoh_horus" : "merc_viper", width - 84 * dp);
            }
        }

        // Player hitbox
        float pLeft = playerX - 20 * dp;
        float pRight = playerX + 20 * dp;
        float pTop = playerY - 20 * dp;
        float pBottom = playerY + 22 * dp;

        // Update Entities
        for (int i = entities.size() - 1; i >= 0; i--) {
            Entity ent = entities.get(i);
            if (ent.hitFlash > 0) ent.hitFlash -= dt;
            if (ent.stunTimer > 0) {
                ent.stunTimer -= dt;
                continue;
            }
            ent.phase += 0.055f * dt;
            if ("sine".equals(ent.pattern)) {
                ent.y += ent.vy * dt;
                ent.x = Math.max(8 * dp, Math.min(width - ent.w - 8 * dp, ent.baseX + (float) Math.sin(ent.phase) * 42 * dp));
            } else if ("sine_slow".equals(ent.pattern)) {
                ent.y += ent.vy * dt;
                ent.x = Math.max(8 * dp, Math.min(width - ent.w - 8 * dp, ent.baseX + (float) Math.sin(ent.phase * 0.7f) * 30 * dp));
            } else if ("zigzag".equals(ent.pattern)) {
                ent.y += ent.vy * dt;
                ent.x += ent.vx * dt;
                if (ent.x <= 8 * dp || ent.x >= width - ent.w - 8 * dp) ent.vx = -ent.vx;
            } else if ("tracker".equals(ent.pattern)) {
                ent.y += ent.vy * dt;
                float diff = playerX - (ent.x + ent.w / 2f);
                ent.x += Math.signum(diff) * Math.min(Math.abs(diff), 1.3f * dp * dt);
            } else {
                ent.x += ent.vx * dt;
                ent.y += ent.vy * dt;
            }

            if ("warship".equals(ent.kind) && ent.y > 40 * dp && ent.y < height - 220 * dp) {
                ent.shootTimer += dt;
                float thresh = ("pharaoh_anubis".equals(ent.warshipType) || "merc_dreadnought".equals(ent.warshipType)) ? 102f : 132f;
                if (ent.shootTimer >= thresh) {
                    ent.shootTimer = 0f;
                    float sx = ent.x + ent.w / 2f;
                    float sy = ent.y + ent.h;
                    boolean pharaoh = ent.warshipType != null && ent.warshipType.startsWith("pharaoh");
                    spawnEnemyProj(sx, sy, 0, (baseSpeed + (pharaoh ? 2.6f : 3.0f)) * dp,
                            pharaoh ? Color.parseColor("#FFD32A") : Color.parseColor("#FF3838"), false);
                }
            }

            // Player collision
            if (ent.x < pRight && ent.x + ent.w > pLeft && ent.y < pBottom && ent.y + ent.h > pTop) {
                handlePickupOrCrash(ent);
                entities.remove(i);
                continue;
            }

            if (ent.y > height + 70 * dp) {
                entities.remove(i);
            }
        }

        // Update Enemy Projectiles
        for (int i = enemyProjs.size() - 1; i >= 0; i--) {
            Projectile ep = enemyProjs.get(i);
            ep.x += ep.vx * dt;
            ep.y += ep.vy * dt;
            if (ep.y > height + 30 * dp || ep.x < -20 * dp || ep.x > width + 20 * dp) {
                enemyProjs.remove(i);
                continue;
            }
            if (ep.x + ep.w / 2f > pLeft && ep.x - ep.w / 2f < pRight && ep.y + ep.h > pTop && ep.y < pBottom) {
                spawnExplosion(ep.x, ep.y, ep.color, 12);
                damagePlayerLocked();
                enemyProjs.remove(i);
            }
        }

        // Update Particles
        for (int i = particles.size() - 1; i >= 0; i--) {
            Particle pt = particles.get(i);
            pt.x += pt.vx * dt;
            pt.y += pt.vy * dt;
            pt.life -= dt;
            if (pt.life <= 0) particles.remove(i);
        }

        // Update Floating Texts
        for (int i = floatingTexts.size() - 1; i >= 0; i--) {
            FloatingText ft = floatingTexts.get(i);
            ft.y -= 1.6f * dp * dt;
            ft.life -= dt;
            if (ft.life <= 0) floatingTexts.remove(i);
        }
    }

    private void handlePickupOrCrash(Entity ent) {
        float cx = ent.x + ent.w / 2f;
        float cy = ent.y + ent.h / 2f;
        switch (ent.kind) {
            case "star":
                addScore(ent.scoreVal * 2, cx, cy);
                pilot.stars += 2;
                addWeaponEnergy(6f, 6f);
                sound.playPowerup();
                break;
            case "heart":
                lives++;
                sound.playPowerup();
                addFloatingText("+1 ❤️", cx, cy, Color.parseColor("#FF6B6B"));
                notifyHud();
                break;
            case "shield":
                hasShield = true;
                sound.playPowerup();
                addFloatingText("🛡️ درع نشط!", cx, cy, Color.parseColor("#00F3FF"));
                break;
            case "weapon_up":
                weaponTier = Math.min(weaponTier + 1, 5);
                addScore(40, cx, cy);
                addWeaponEnergy(15f, 15f);
                sound.playPowerup();
                notifyBanner("⚡ ترقية أسلحة المركبة إلى LV" + weaponTier + "!");
                break;
            case "homing_pack":
                homingAmmo += 15;
                addScore(50, cx, cy);
                sound.playPowerup();
                notifyBanner("🚀 ذخيرة 15 صاروخ موجه ذاتياً!");
                break;
            case "gem":
                int gain = pilot.hasItem("gem_multiplier") ? 20 : 10;
                pilot.gems += gain;
                addWeaponEnergy(10f, 10f);
                sound.playPowerup();
                addFloatingText("+" + gain + " 💎", cx, cy, Color.parseColor("#00F3FF"));
                fm.savePilotToCloud(pilot);
                notifyHud();
                break;
            default:
                spawnExplosion(cx, cy, Color.parseColor("#FF3838"), 18);
                damagePlayerLocked();
                break;
        }
    }

    private void damagePlayerLocked() {
        if (hasShield) {
            hasShield = false;
            sound.playHit();
            SpaceSoundEngine.vibrate(getContext(), 35);
            notifyBanner("🛡️ الدرع امتص الضربة!");
        } else {
            lives--;
            comboCount = 0;
            if (weaponTier > 1) weaponTier--;
            shakeTimer = 16f;
            sound.playExplosion();
            SpaceSoundEngine.vibrate(getContext(), 65);
            notifyHud();
            if (lives <= 0) {
                triggerGameOverLocked();
            }
        }
    }

    private void triggerGameOverLocked() {
        playing = false;
        autoFire = false;
        long prevBest = pilot.getHighScore(currentGame);
        if (score > prevBest) {
            pilot.setHighScore(currentGame, score);
            prevBest = score;
        }
        fm.savePilotToCloud(pilot);
        final long fScore = score;
        final int fLvl = level;
        final long fBest = prevBest;
        final long fGems = pilot.gems;
        if (listener != null) {
            post(() -> listener.onGameOver(fScore, fLvl, fBest, fGems));
        }
    }

    private void registerKillCombo() {
        comboCount = Math.min(comboCount + 1, 15);
        comboTimer = 140f;
    }

    private void addScore(int basePoints, float x, float y) {
        int mult = comboCount >= 10 ? 3 : (comboCount >= 5 ? 2 : 1);
        int earned = basePoints * mult;
        score += earned;
        addFloatingText("+" + earned + (mult > 1 ? " x" + mult : ""), x, y,
                mult > 1 ? Color.parseColor("#FFD32A") : Color.WHITE);
        notifyHud();
    }

    private void addWeaponEnergy(float empGain, float beamGain) {
        empCharge = Math.min(100f, empCharge + empGain);
        beamCharge = Math.min(100f, beamCharge + beamGain);
        notifySpecials();
    }

    private void spawnWaveEntity() {
        if (entities.size() > 28) return;
        if (currentBoss == null && score >= nextBossScore) {
            spawnBossForLevel(level);
            return;
        }

        float r = rng.nextFloat();
        if (currentBoss != null) {
            if (r < 0.36f) spawnPickup("star");
            else if (r < 0.54f) spawnPickup("weapon_up");
            else if (r < 0.70f) spawnPickup("homing_pack");
            else if (r < 0.84f) spawnPickup("shield");
            else if (r < 0.93f) spawnPickup("heart");
            else spawnPickup("gem");
            return;
        }

        // Tailored mode variety
        if (currentGame == 2 && r < 0.34f) { spawnPickup("meteor"); return; }
        if (currentGame == 4 && r < 0.14f) { spawnPickup("gem"); return; }
        if (currentGame == 6 && r < 0.22f) { spawnPickup("mine"); return; }

        if (r < 0.18f) spawnWarship("pharaoh_horus", -1f);
        else if (r < 0.33f) spawnWarship("merc_viper", -1f);
        else if (r < 0.44f) spawnWarship("pharaoh_anubis", -1f);
        else if (r < 0.54f) spawnWarship("merc_dreadnought", -1f);
        else if (r < 0.72f) spawnPickup("star");
        else if (r < 0.83f) spawnPickup("meteor");
        else if (r < 0.88f) spawnPickup("weapon_up");
        else if (r < 0.92f) spawnPickup("homing_pack");
        else if (r < 0.96f) spawnPickup("shield");
        else if (r < 0.985f) spawnPickup("heart");
        else spawnPickup("gem");
    }

    private void spawnWarship(String type, float customX) {
        Entity e = new Entity();
        e.kind = "warship";
        e.warshipType = type;
        e.phase = rng.nextFloat() * 6.28f;
        e.shootTimer = rng.nextFloat() * 55f;

        if ("pharaoh_horus".equals(type)) {
            e.hp = 2 + level / 3; e.w = 50 * dp; e.h = 46 * dp; e.scoreVal = 35;
            e.vy = baseSpeed * 0.84f * dp; e.pattern = "sine";
        } else if ("pharaoh_anubis".equals(type)) {
            e.hp = 5 + level / 2; e.w = 60 * dp; e.h = 54 * dp; e.scoreVal = 60;
            e.vy = baseSpeed * 0.62f * dp; e.pattern = "tracker";
        } else if ("merc_viper".equals(type)) {
            e.hp = 2 + level / 3; e.w = 48 * dp; e.h = 46 * dp; e.scoreVal = 35;
            e.vy = baseSpeed * 0.95f * dp; e.vx = (rng.nextBoolean() ? 1 : -1) * 1.7f * dp; e.pattern = "zigzag";
        } else {
            e.hp = 6 + level / 2; e.w = 62 * dp; e.h = 52 * dp; e.scoreVal = 70;
            e.vy = baseSpeed * 0.58f * dp; e.pattern = "sine_slow";
        }
        e.maxHp = e.hp;
        e.x = customX >= 0 ? customX : (10 * dp + rng.nextFloat() * Math.max(20f, width - e.w - 20 * dp));
        e.baseX = e.x;
        e.y = -e.h - 10 * dp;
        entities.add(e);
    }

    private void spawnPickup(String kind) {
        float x = 14 * dp + rng.nextFloat() * Math.max(20f, width - 56 * dp);
        spawnPickupAt(kind, x, -44 * dp);
    }

    private void spawnPickupAt(String kind, float x, float y) {
        Entity e = new Entity();
        e.kind = kind;
        e.w = 38 * dp;
        e.h = 38 * dp;
        e.x = Math.max(8 * dp, Math.min(width - e.w - 8 * dp, x));
        e.y = y;
        e.vx = "meteor".equals(kind) ? (rng.nextFloat() - 0.5f) * 1.6f * dp : 0;
        e.vy = baseSpeed * ("meteor".equals(kind) ? 1.06f : 0.85f) * dp;
        e.hp = "mine".equals(kind) ? 2 : 1;
        e.maxHp = e.hp;
        e.scoreVal = "star".equals(kind) ? 20 : 18;
        e.pattern = "straight";
        entities.add(e);
    }

    private void spawnBossForLevel(int lvl) {
        sound.playBossAlert();
        SpaceSoundEngine.vibrate(getContext(), 90);

        boolean isPharaoh = (lvl % 2 == 1);
        String[] pharaohNames = {
                "👑 سفينة القيادة الفرعونية: حورس الأكبر",
                "👑 مدمرة أوزوريس الشمسية العظمى",
                "👑 حارس المعبد الكوني: رع الذهبي"
        };
        String[] mercNames = {
                "☠️ طراد قيادة المرتزقة: فالكيري",
                "☠️ المدمرة السيبرانية: نيميسيس",
                "☠️ إمبراطور المرتزقة المدرع: كراكن"
        };

        Boss b = new Boss();
        b.isPharaoh = isPharaoh;
        b.name = isPharaoh ? pharaohNames[(lvl / 2) % pharaohNames.length]
                : mercNames[((lvl - 1) / 2) % mercNames.length];
        b.maxHp = 34 + lvl * 18;
        b.hp = b.maxHp;
        b.w = 146 * dp;
        b.h = 104 * dp;
        b.x = (width - b.w) / 2f;
        b.y = -b.h - 20 * dp;
        b.targetY = 104 * dp;
        b.vx = (1.9f + Math.min(lvl * 0.25f, 2.3f)) * dp;
        currentBoss = b;

        notifyBoss();
        notifyBanner("⚠️ تحذير: اقتراب " + b.name + "!");
    }

    private void damageBossLocked(int dmg) {
        if (currentBoss == null) return;
        currentBoss.hp -= dmg;
        currentBoss.hitFlash = 4f;
        if (currentBoss.hp <= 0) {
            float bx = currentBoss.x + currentBoss.w / 2f;
            float by = currentBoss.y + currentBoss.h / 2f;
            spawnExplosion(bx, by, Color.parseColor("#FFD32A"), 36);
            spawnExplosion(bx - 36 * dp, by - 14 * dp, Color.parseColor("#FF3838"), 20);
            spawnExplosion(bx + 36 * dp, by + 12 * dp, Color.parseColor("#00F3FF"), 20);
            sound.playExplosion();
            SpaceSoundEngine.vibrate(getContext(), 110);
            shakeTimer = 22f;

            score += 180L + level * 40L;
            int gemReward = pilot.hasItem("gem_multiplier") ? 40 : 25;
            pilot.gems += gemReward;
            pilot.stars += 50;
            fm.savePilotToCloud(pilot);

            currentBoss = null;
            level++;
            baseSpeed = Math.min(baseSpeed + 0.32f, 8.6f);
            weaponTier = Math.min(weaponTier + 1, 5);
            addWeaponEnergy(50f, 50f);
            nextBossScore = score + (currentGame == 9 ? 110L : (270L + level * 45L));

            notifyBoss();
            notifyHud();
            notifyBanner("🏆 تم تدمير الزعيم! المستوى " + level + " + سلاح LV" + weaponTier);
        } else {
            notifyBoss();
        }
    }

    private void spawnEnemyProj(float x, float y, float vx, float vy, int color, boolean isBoss) {
        if (enemyProjs.size() > 40) return;
        Projectile ep = new Projectile();
        ep.x = x;
        ep.y = y;
        ep.vx = vx;
        ep.vy = vy;
        ep.w = (isBoss ? 11 : 7) * dp;
        ep.h = (isBoss ? 22 : 18) * dp;
        ep.color = color;
        ep.isEnemy = true;
        ep.isBossBolt = isBoss;
        enemyProjs.add(ep);
    }

    private float[] findNearestTarget(float x, float y) {
        if (currentBoss != null) {
            return new float[]{currentBoss.x + currentBoss.w / 2f, currentBoss.y + currentBoss.h / 2f};
        }
        float[] best = null;
        float bestDist = Float.MAX_VALUE;
        for (int i = 0; i < entities.size(); i++) {
            Entity ent = entities.get(i);
            if (!"warship".equals(ent.kind) && !"meteor".equals(ent.kind) && !"mine".equals(ent.kind)) continue;
            float cx = ent.x + ent.w / 2f;
            float cy = ent.y + ent.h / 2f;
            if (cy > y) continue;
            float d = (float) Math.hypot(cx - x, cy - y);
            if (d < bestDist) {
                bestDist = d;
                best = new float[]{cx, cy};
            }
        }
        return best;
    }

    private void spawnExplosion(float x, float y, int color, int count) {
        for (int i = 0; i < count; i++) {
            if (particles.size() > 160) break;
            Particle p = new Particle();
            double ang = rng.nextDouble() * Math.PI * 2;
            float spd = (1.5f + rng.nextFloat() * 5.2f) * dp;
            p.x = x;
            p.y = y;
            p.vx = (float) Math.cos(ang) * spd;
            p.vy = (float) Math.sin(ang) * spd;
            p.maxLife = 16f + rng.nextFloat() * 14f;
            p.life = p.maxLife;
            p.size = (2.5f + rng.nextFloat() * 4.5f) * dp;
            p.color = (i % 3 == 0) ? Color.WHITE : color;
            particles.add(p);
        }
    }

    private void spawnSparks(float x, float y, int color, int count) {
        spawnExplosion(x, y, color, count);
    }

    private void addFloatingText(String text, float x, float y, int color) {
        if (floatingTexts.size() > 16) floatingTexts.remove(0);
        FloatingText ft = new FloatingText();
        ft.text = text;
        ft.x = x;
        ft.y = y;
        ft.life = 32f;
        ft.color = color;
        floatingTexts.add(ft);
    }

    // ===================== RENDERING (60 FPS NATIVE CANVAS) =====================

    private void renderFrame(Canvas c) {
        c.save();
        if (shakeTimer > 0) {
            float sx = (rng.nextFloat() - 0.5f) * 14f * dp;
            float sy = (rng.nextFloat() - 0.5f) * 14f * dp;
            c.translate(sx, sy);
        }

        drawSpaceBackground(c);
        drawStars(c);

        if (playing) {
            // Black Hole vortex visual in Game 5
            if (currentGame == 5) drawBlackHoleVortex(c);

            // EMP shockwave ring
            if (empWaveAlpha > 0) {
                pStroke.setColor(Color.parseColor("#00F3FF"));
                pStroke.setAlpha((int) empWaveAlpha);
                pStroke.setStrokeWidth(6f * dp);
                c.drawCircle(empWaveX, empWaveY, empWaveRadius, pStroke);
                pStroke.setColor(Color.parseColor("#FFD32A"));
                pStroke.setAlpha((int) (empWaveAlpha * 0.6f));
                pStroke.setStrokeWidth(3f * dp);
                c.drawCircle(empWaveX, empWaveY, empWaveRadius * 0.78f, pStroke);
            }

            // Hyper-Beam column
            if (hyperBeamTimer > 0) {
                float bw = (18f + (float) Math.sin(bgTime * 45f) * 3f) * dp;
                pFill.setColor(Color.parseColor("#5500F3FF"));
                c.drawRect(playerX - bw * 1.45f, 0, playerX + bw * 1.45f, playerY - 12 * dp, pFill);
                pFill.setColor(Color.parseColor("#CCFFD32A"));
                c.drawRect(playerX - bw * 0.85f, 0, playerX + bw * 0.85f, playerY - 12 * dp, pFill);
                pFill.setColor(Color.WHITE);
                c.drawRect(playerX - bw * 0.35f, 0, playerX + bw * 0.35f, playerY - 12 * dp, pFill);
            }

            // Entities
            for (int i = 0; i < entities.size(); i++) {
                drawEntity(c, entities.get(i));
            }

            // Boss
            if (currentBoss != null) {
                drawBoss(c, currentBoss);
            }

            // Projectiles
            drawProjectiles(c, playerProjs);
            drawProjectiles(c, enemyProjs);

            // Player Ship + Thruster + Shield + Drones + Helmet
            drawPlayerShip(c);

            // Particles & Floating Combat Text
            drawParticles(c);
            drawFloatingTexts(c);

            // Combo indicator inside canvas
            if (comboCount >= 3) {
                pText.setColor(Color.parseColor("#FFD32A"));
                pText.setTextSize(17f * dp);
                pText.setFakeBoldText(true);
                c.drawText("🔥 COMBO x" + comboCount + "!", width / 2f, height - 102 * dp, pText);
            }
        }
        c.restore();
    }

    private void drawSpaceBackground(Canvas c) {
        int cStart, cEnd;
        if (pilot.isKidsAccount()) {
            cStart = Color.parseColor("#6C2D91");
            cEnd = Color.parseColor("#2B1055");
        } else if (pilot.hasItem("orion_nebula")) {
            cStart = Color.parseColor("#51186A");
            cEnd = Color.parseColor("#04030D");
        } else if (pilot.hasItem("milkyway_deep")) {
            cStart = Color.parseColor("#002B5B");
            cEnd = Color.parseColor("#01030A");
        } else {
            cStart = Color.parseColor("#0B0E2E");
            cEnd = Color.parseColor("#020208");
        }
        pBg.setShader(new RadialGradient(width * 0.5f, height * 0.35f, Math.max(width, height) * 0.78f,
                cStart, cEnd, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, width, height, pBg);

        // Soft drifting nebula clouds
        float nx1 = width * 0.2f + (float) Math.sin(bgTime) * 45 * dp;
        float ny1 = height * 0.25f + (float) Math.cos(bgTime * 0.7f) * 35 * dp;
        pBg.setShader(new RadialGradient(nx1, ny1, 180 * dp,
                Color.parseColor("#2E8A2BE2"), Color.TRANSPARENT, Shader.TileMode.CLAMP));
        c.drawCircle(nx1, ny1, 180 * dp, pBg);

        float nx2 = width * 0.82f + (float) Math.cos(bgTime * 0.8f) * 40 * dp;
        float ny2 = height * 0.72f + (float) Math.sin(bgTime * 0.6f) * 35 * dp;
        pBg.setShader(new RadialGradient(nx2, ny2, 170 * dp,
                Color.parseColor("#2400B4FF"), Color.TRANSPARENT, Shader.TileMode.CLAMP));
        c.drawCircle(nx2, ny2, 170 * dp, pBg);
        pBg.setShader(null);
    }

    private void drawBlackHoleVortex(Canvas c) {
        float vx = width * 0.5f;
        float vy = height * 0.32f;
        pStroke.setColor(Color.parseColor("#55A55EEA"));
        pStroke.setStrokeWidth(3f * dp);
        for (int r = 1; r <= 3; r++) {
            float rad = (24 * r + (float) Math.sin(bgTime * 3 + r) * 6) * dp;
            c.drawCircle(vx, vy, rad, pStroke);
        }
        pFill.setColor(Color.parseColor("#CC05010E"));
        c.drawCircle(vx, vy, 22 * dp, pFill);
    }

    private void drawStars(Canvas c) {
        for (int i = 0; i < stars.size(); i++) {
            Star s = stars.get(i);
            int alpha = (int) (130 + 125 * Math.sin(s.phase));
            pFill.setColor(s.layer == 2 ? Color.parseColor("#CCF6FF") : Color.WHITE);
            pFill.setAlpha(Math.max(40, Math.min(255, alpha)));
            if (currentGame == 7 && playing) {
                pStroke.setColor(Color.parseColor("#AA00F3FF"));
                pStroke.setStrokeWidth(s.size * 0.8f);
                c.drawLine(s.x, s.y, s.x, s.y - 14 * dp, pStroke);
            } else {
                c.drawCircle(s.x, s.y, s.size, pFill);
            }
        }
        pFill.setAlpha(255);
    }

    private void drawPlayerShip(Canvas c) {
        // Thruster flame
        float flameH = (16f + rng.nextFloat() * 12f) * dp;
        pFill.setColor(Color.parseColor("#FF9F43"));
        tmpPath.reset();
        tmpPath.moveTo(playerX - 8 * dp, playerY + 18 * dp);
        tmpPath.lineTo(playerX + 8 * dp, playerY + 18 * dp);
        tmpPath.lineTo(playerX, playerY + 18 * dp + flameH);
        tmpPath.close();
        c.drawPath(tmpPath, pFill);

        pFill.setColor(Color.parseColor("#00F3FF"));
        tmpPath.reset();
        tmpPath.moveTo(playerX - 4 * dp, playerY + 18 * dp);
        tmpPath.lineTo(playerX + 4 * dp, playerY + 18 * dp);
        tmpPath.lineTo(playerX, playerY + 18 * dp + flameH * 0.65f);
        tmpPath.close();
        c.drawPath(tmpPath, pFill);

        // Energy Shield Bubble
        if (hasShield) {
            pFill.setColor(Color.parseColor("#2A00F3FF"));
            c.drawCircle(playerX, playerY, 34 * dp, pFill);
            pStroke.setColor(Color.parseColor("#CC00F3FF"));
            pStroke.setStrokeWidth(2.4f * dp);
            c.drawCircle(playerX, playerY, 34 * dp, pStroke);
        }

        // Royal Helmet Halo
        if (pilot.hasItem("golden_emperor")) {
            pStroke.setColor(Color.parseColor("#FFD32A"));
            pStroke.setStrokeWidth(2.2f * dp);
            c.drawCircle(playerX, playerY, 39 * dp, pStroke);
        } else if (pilot.hasItem("cyber_mind")) {
            pStroke.setColor(Color.parseColor("#A55EEA"));
            pStroke.setStrokeWidth(2.2f * dp);
            c.drawCircle(playerX, playerY, 39 * dp, pStroke);
        }

        // AI Wingman Drones
        if (pilot.hasItem("ai_drone")) {
            float bob = (float) Math.sin(bgTime * 6f) * 4 * dp;
            drawMiniDrone(c, playerX - 38 * dp, playerY + 6 * dp + bob);
            drawMiniDrone(c, playerX + 38 * dp, playerY + 6 * dp - bob);
        }

        // Player Ship Icon
        pText.setColor(Color.WHITE);
        pText.setTextSize(38 * dp);
        c.drawText(pilot.ship != null ? pilot.ship : "🛸", playerX, playerY + 13 * dp, pText);
    }

    private void drawMiniDrone(Canvas c, float x, float y) {
        pFill.setColor(Color.parseColor("#00F3FF"));
        c.drawCircle(x, y, 6.5f * dp, pFill);
        pFill.setColor(Color.WHITE);
        c.drawCircle(x, y, 3f * dp, pFill);
    }

    private void drawEntity(Canvas c, Entity ent) {
        float cx = ent.x + ent.w / 2f;
        float cy = ent.y + ent.h / 2f;

        if ("warship".equals(ent.kind)) {
            drawWarshipVector(c, ent);
            // Mini HP Bar
            if (ent.maxHp > 1) {
                float bw = 36 * dp;
                float bh = 4 * dp;
                float bx = cx - bw / 2f;
                float by = ent.y - 7 * dp;
                pFill.setColor(Color.parseColor("#AA000000"));
                c.drawRect(bx, by, bx + bw, by + bh, pFill);
                float ratio = Math.max(0f, (float) ent.hp / ent.maxHp);
                pFill.setColor(ratio > 0.45f ? Color.parseColor("#2ECC71") : Color.parseColor("#FF3838"));
                c.drawRect(bx, by, bx + bw * ratio, by + bh, pFill);
            }
            if (ent.stunTimer > 0) {
                pStroke.setColor(Color.parseColor("#00F3FF"));
                pStroke.setStrokeWidth(2f * dp);
                c.drawCircle(cx, cy, ent.w * 0.55f, pStroke);
            }
        } else if ("mine".equals(ent.kind)) {
            pFill.setColor(Color.parseColor("#3D3D3D"));
            c.drawCircle(cx, cy, 15 * dp, pFill);
            pStroke.setColor(Color.parseColor("#FF3838"));
            pStroke.setStrokeWidth(2.5f * dp);
            c.drawCircle(cx, cy, 15 * dp, pStroke);
            pFill.setColor((int) (bgTime * 10) % 2 == 0 ? Color.parseColor("#FF3838") : Color.parseColor("#FFD32A"));
            c.drawCircle(cx, cy, 5 * dp, pFill);
        } else {
            String icon = "⭐";
            if ("meteor".equals(ent.kind)) icon = "☄️";
            else if ("heart".equals(ent.kind)) icon = "❤️";
            else if ("shield".equals(ent.kind)) icon = "🛡️";
            else if ("gem".equals(ent.kind)) icon = "💎";
            else if ("weapon_up".equals(ent.kind)) icon = "⚡";
            else if ("homing_pack".equals(ent.kind)) icon = "🚀";

            pText.setColor(Color.WHITE);
            pText.setTextSize(28 * dp);
            c.drawText(icon, cx, cy + 10 * dp, pText);
        }
    }

    private void drawWarshipVector(Canvas c, Entity ent) {
        float x = ent.x, y = ent.y, w = ent.w, h = ent.h;
        boolean flash = ent.hitFlash > 0;
        String t = ent.warshipType;

        tmpPath.reset();
        if ("pharaoh_horus".equals(t)) {
            tmpPath.moveTo(x + w * 0.5f, y + h);
            tmpPath.lineTo(x + w * 0.36f, y + h * 0.62f);
            tmpPath.lineTo(x, y + h * 0.38f);
            tmpPath.lineTo(x + w * 0.25f, y + h * 0.22f);
            tmpPath.lineTo(x + w * 0.5f, y + h * 0.08f);
            tmpPath.lineTo(x + w * 0.75f, y + h * 0.22f);
            tmpPath.lineTo(x + w, y + h * 0.38f);
            tmpPath.lineTo(x + w * 0.64f, y + h * 0.62f);
            tmpPath.close();
            pFill.setColor(flash ? Color.WHITE : Color.parseColor("#F1C40F"));
            c.drawPath(tmpPath, pFill);
            pStroke.setColor(Color.parseColor("#FFF3A1"));
            pStroke.setStrokeWidth(1.5f * dp);
            c.drawPath(tmpPath, pStroke);
            pFill.setColor(Color.parseColor("#00F3FF"));
            c.drawCircle(x + w * 0.5f, y + h * 0.54f, 5 * dp, pFill);
        } else if ("pharaoh_anubis".equals(t)) {
            tmpPath.moveTo(x + w * 0.5f, y + h);
            tmpPath.lineTo(x + w * 0.16f, y + h * 0.64f);
            tmpPath.lineTo(x + w * 0.10f, y + h * 0.15f);
            tmpPath.lineTo(x + w * 0.34f, y + h * 0.34f);
            tmpPath.lineTo(x + w * 0.5f, y + h * 0.06f);
            tmpPath.lineTo(x + w * 0.66f, y + h * 0.34f);
            tmpPath.lineTo(x + w * 0.90f, y + h * 0.15f);
            tmpPath.lineTo(x + w * 0.84f, y + h * 0.64f);
            tmpPath.close();
            pFill.setColor(flash ? Color.WHITE : Color.parseColor("#192A56"));
            c.drawPath(tmpPath, pFill);
            pStroke.setColor(Color.parseColor("#F1C40F"));
            pStroke.setStrokeWidth(2.2f * dp);
            c.drawPath(tmpPath, pStroke);
            pFill.setColor(Color.parseColor("#00F3FF"));
            c.drawCircle(x + w * 0.5f, y + h * 0.55f, 6 * dp, pFill);
        } else if ("merc_viper".equals(t)) {
            tmpPath.moveTo(x + w * 0.5f, y + h);
            tmpPath.lineTo(x + w * 0.28f, y + h * 0.60f);
            tmpPath.lineTo(x, y + h * 0.72f);
            tmpPath.lineTo(x + w * 0.22f, y + h * 0.20f);
            tmpPath.lineTo(x + w * 0.5f, y + h * 0.08f);
            tmpPath.lineTo(x + w * 0.78f, y + h * 0.20f);
            tmpPath.lineTo(x + w, y + h * 0.72f);
            tmpPath.lineTo(x + w * 0.72f, y + h * 0.60f);
            tmpPath.close();
            pFill.setColor(flash ? Color.WHITE : Color.parseColor("#2F3542"));
            c.drawPath(tmpPath, pFill);
            pStroke.setColor(Color.parseColor("#FF3838"));
            pStroke.setStrokeWidth(2f * dp);
            c.drawPath(tmpPath, pStroke);
            pFill.setColor(Color.parseColor("#FF9F43"));
            c.drawCircle(x + w * 0.5f, y + h * 0.50f, 4.5f * dp, pFill);
        } else {
            // merc_dreadnought
            tmpPath.moveTo(x + w * 0.5f, y + h);
            tmpPath.lineTo(x + w * 0.14f, y + h * 0.74f);
            tmpPath.lineTo(x + w * 0.05f, y + h * 0.28f);
            tmpPath.lineTo(x + w * 0.28f, y + h * 0.10f);
            tmpPath.lineTo(x + w * 0.72f, y + h * 0.10f);
            tmpPath.lineTo(x + w * 0.95f, y + h * 0.28f);
            tmpPath.lineTo(x + w * 0.86f, y + h * 0.74f);
            tmpPath.close();
            pFill.setColor(flash ? Color.WHITE : Color.parseColor("#3D3D3D"));
            c.drawPath(tmpPath, pFill);
            pStroke.setColor(Color.parseColor("#FF9F43"));
            pStroke.setStrokeWidth(2.2f * dp);
            c.drawPath(tmpPath, pStroke);
            pFill.setColor(Color.parseColor("#FF4757"));
            c.drawCircle(x + w * 0.5f, y + h * 0.50f, 7 * dp, pFill);
        }
    }

    private void drawBoss(Canvas c, Boss b) {
        float x = b.x, y = b.y, w = b.w, h = b.h;
        boolean flash = b.hitFlash > 0;

        tmpPath.reset();
        tmpPath.moveTo(x + w * 0.5f, y + h);
        tmpPath.lineTo(x + w * 0.32f, y + h * 0.74f);
        tmpPath.lineTo(x, y + h * 0.52f);
        tmpPath.lineTo(x + w * 0.12f, y + h * 0.22f);
        tmpPath.lineTo(x + w * 0.36f, y + h * 0.34f);
        tmpPath.lineTo(x + w * 0.5f, y + h * 0.06f);
        tmpPath.lineTo(x + w * 0.64f, y + h * 0.34f);
        tmpPath.lineTo(x + w * 0.88f, y + h * 0.22f);
        tmpPath.lineTo(x + w, y + h * 0.52f);
        tmpPath.lineTo(x + w * 0.68f, y + h * 0.74f);
        tmpPath.close();

        if (b.isPharaoh) {
            pFill.setColor(flash ? Color.WHITE : Color.parseColor("#1E272E"));
            c.drawPath(tmpPath, pFill);
            pStroke.setColor(Color.parseColor("#FFD32A"));
            pStroke.setStrokeWidth(3.2f * dp);
            c.drawPath(tmpPath, pStroke);
            // Golden inner crest
            pFill.setColor(flash ? Color.WHITE : Color.parseColor("#F1C40F"));
            c.drawCircle(x + w * 0.5f, y + h * 0.55f, 18 * dp, pFill);
            pFill.setColor(Color.parseColor("#00F3FF"));
            c.drawCircle(x + w * 0.5f, y + h * 0.55f, 9 * dp, pFill);
        } else {
            pFill.setColor(flash ? Color.WHITE : Color.parseColor("#1B1464"));
            c.drawPath(tmpPath, pFill);
            pStroke.setColor(Color.parseColor("#FF3838"));
            pStroke.setStrokeWidth(3.2f * dp);
            c.drawPath(tmpPath, pStroke);
            pFill.setColor(flash ? Color.WHITE : Color.parseColor("#FF007F"));
            c.drawCircle(x + w * 0.5f, y + h * 0.55f, 17 * dp, pFill);
            pFill.setColor(Color.WHITE);
            c.drawCircle(x + w * 0.5f, y + h * 0.55f, 7 * dp, pFill);
        }
    }

    private void drawProjectiles(Canvas c, List<Projectile> list) {
        for (int i = 0; i < list.size(); i++) {
            Projectile p = list.get(i);
            // Outer glow
            pFill.setColor(p.color);
            pFill.setAlpha(110);
            tmpRect.set(p.x - p.w * 0.85f, p.y - 2 * dp, p.x + p.w * 0.85f, p.y + p.h + 2 * dp);
            c.drawRoundRect(tmpRect, p.w, p.w, pFill);

            // Bright core
            pFill.setAlpha(255);
            tmpRect.set(p.x - p.w / 2f, p.y, p.x + p.w / 2f, p.y + p.h);
            c.drawRoundRect(tmpRect, p.w / 2f, p.w / 2f, pFill);

            if (p.homing || p.isBossBolt) {
                pFill.setColor(Color.WHITE);
                c.drawCircle(p.x, p.y + p.h * 0.3f, p.w * 0.35f, pFill);
            }
        }
    }

    private void drawParticles(Canvas c) {
        for (int i = 0; i < particles.size(); i++) {
            Particle pt = particles.get(i);
            pFill.setColor(pt.color);
            pFill.setAlpha((int) (255 * (pt.life / pt.maxLife)));
            c.drawCircle(pt.x, pt.y, pt.size * (pt.life / pt.maxLife), pFill);
        }
        pFill.setAlpha(255);
    }

    private void drawFloatingTexts(Canvas c) {
        pText.setTextSize(14f * dp);
        pText.setFakeBoldText(true);
        for (int i = 0; i < floatingTexts.size(); i++) {
            FloatingText ft = floatingTexts.get(i);
            pText.setColor(ft.color);
            pText.setAlpha((int) Math.min(255, ft.life * 10));
            c.drawText(ft.text, ft.x, ft.y, pText);
        }
        pText.setAlpha(255);
    }

    // ===================== CALLBACK NOTIFIERS =====================

    private void notifyHud() {
        if (listener == null) return;
        final long s = score, g = pilot.gems;
        final int l = level, lv = lives, cb = comboCount;
        post(() -> listener.onHudUpdated(s, l, lv, g, cb));
    }

    private void notifySpecials() {
        if (listener == null) return;
        final int e = Math.min(100, (int) empCharge);
        final int b = Math.min(100, (int) beamCharge);
        post(() -> listener.onSpecialWeaponsUpdated(e, b));
    }

    private void notifyBoss() {
        if (listener == null) return;
        final boolean vis = currentBoss != null;
        final String name = vis ? currentBoss.name : "";
        final int pct = vis ? Math.max(0, Math.round((currentBoss.hp * 100f) / currentBoss.maxHp)) : 0;
        post(() -> listener.onBossHudUpdated(vis, name, pct));
    }

    private void notifyBanner(String msg) {
        if (listener == null) return;
        post(() -> listener.onWaveBanner(msg));
    }
}
