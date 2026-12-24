package io.github.karamegy.giti.activities;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import io.github.karamegy.giti.R;
import io.github.karamegy.giti.ads.AdManager;
import io.github.karamegy.giti.audio.SpaceSoundEngine;
import io.github.karamegy.giti.data.FirebaseManager;
import io.github.karamegy.giti.engine.SpaceGameView;
import io.github.karamegy.giti.models.PilotData;

public class GameActivity extends AppCompatActivity implements SpaceGameView.GameEventListener {

    private SpaceGameView gameView;
    private View hudTopBar, bossHudBox, controlsBar, gameOverlay;
    private TextView tvScore, tvLevel, tvLives, tvLiveGems, btnSound;
    private TextView tvBossName, tvBossHpPct, tvWaveBanner;
    private ProgressBar pbBossHp;
    private View btnEmp, btnBeam;
    private TextView btnFire, tvEmpPct, tvBeamPct;
    private TextView tvOverlayTitle, tvOverlayDesc, tvOverlayHighScore;
    private Button btnOverlayPrimary;

    private int gameNum = 1;
    private boolean isResumeState = false;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable hideBannerTask;
    private Runnable longPressAutoFireTask;
    private boolean autoFireTriggeredOnPress = false;

    private static final String[] TITLES = {
            "",
            "⭐ 1. صائد النجوم والأسطول الفرعوني",
            "☄️ 2. تحدي النيازك وكمين المرتزقة",
            "🚀 3. غزو الفضاء السريع",
            "💎 4. جامع الألماس وحراس المعبد",
            "⚡ 5. حرب الثقوب السوداء",
            "🛡️ 6. معركة حقول الألغام والطرادات",
            "🌀 7. سباق الثقوب الدودية",
            "🔥 8. حرب الليزر والصواريخ المتطورة",
            "👑 9. معركة الزعماء العمالقة (Boss Rush)",
            "🔒 10. معركة الحصار الفضائي الشاملة"
    };

    private static final String[] DESCS = {
            "",
            "اجمع النجوم وواجه مقاتلات حورس وطرادات المرتزقة وزعيم كل مستوى.",
            "تفادَ العواصف النيزكية واشتبك مع أساطيل المرتزقة المسلحة.",
            "معركة جوية سريعة ضد المراكب الفرعونية ومرتزقة المجرة.",
            "اجمع الألماس الثمين واخترق دفاعات حراس المعبد الذهبي.",
            "موجات متطورة حول الثقب الأسود والليزر المزدوج.",
            "دمر طرادات أنوبيس المدرعة وحقول الألغام الفضائية المتفجرة.",
            "سرعة فائقة عبر الثقوب الدودية ومناورات حادة ضد أسراب المقاتلات.",
            "ابدأ بسلاح LV3 و15 صاروخ موجه ضد أشرس الأساطيل!",
            "واجه سفن القيادة العملاقة (Boss Rush) مباشرة وبشكل متتالي!",
            "ملحمة الحصار الفضائي الشاملة ضد تحالف المرتزقة والأسطول الفرعوني."
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game);

        gameNum = getIntent().getIntExtra("game_num", 1);
        if (gameNum < 1 || gameNum > 10) gameNum = 1;

        bindViews();
        gameView.setGameEventListener(this);
        setupControls();
        AdManager.preloadInterstitial(this);
        showBriefingOverlay();
    }

    private void bindViews() {
        gameView = findViewById(R.id.spaceGameView);
        hudTopBar = findViewById(R.id.hudTopBar);
        bossHudBox = findViewById(R.id.bossHudBox);
        controlsBar = findViewById(R.id.controlsBar);
        gameOverlay = findViewById(R.id.gameOverlay);

        tvScore = findViewById(R.id.tvScore);
        tvLevel = findViewById(R.id.tvLevel);
        tvLives = findViewById(R.id.tvLives);
        tvLiveGems = findViewById(R.id.tvLiveGems);
        btnSound = findViewById(R.id.btnSound);

        tvBossName = findViewById(R.id.tvBossName);
        tvBossHpPct = findViewById(R.id.tvBossHpPct);
        pbBossHp = findViewById(R.id.pbBossHp);
        tvWaveBanner = findViewById(R.id.tvWaveBanner);

        btnEmp = findViewById(R.id.btnEmp);
        btnBeam = findViewById(R.id.btnBeam);
        btnFire = findViewById(R.id.btnFire);
        tvEmpPct = findViewById(R.id.tvEmpPct);
        tvBeamPct = findViewById(R.id.tvBeamPct);

        tvOverlayTitle = findViewById(R.id.tvOverlayTitle);
        tvOverlayDesc = findViewById(R.id.tvOverlayDesc);
        tvOverlayHighScore = findViewById(R.id.tvOverlayHighScore);
        btnOverlayPrimary = findViewById(R.id.btnOverlayPrimary);

        SpaceSoundEngine engine = SpaceSoundEngine.getInstance(this);
        btnSound.setText(engine.isEnabled() ? "🔊" : "🔇");
    }

    @SuppressLint("ClickableViewAccessibility")
    private void setupControls() {
        btnOverlayPrimary.setOnClickListener(v -> {
            if (isResumeState) {
                isResumeState = false;
                gameOverlay.setVisibility(View.GONE);
                gameView.setPaused(false);
            } else {
                startBattle();
            }
        });

        findViewById(R.id.btnOverlayMenu).setOnClickListener(v -> {
            gameView.stopGame();
            finish();
        });

        findViewById(R.id.btnHome).setOnClickListener(v -> {
            gameView.stopGame();
            finish();
        });

        findViewById(R.id.btnPause).setOnClickListener(v -> togglePause());

        btnSound.setOnClickListener(v -> {
            SpaceSoundEngine s = SpaceSoundEngine.getInstance(this);
            boolean next = !s.isEnabled();
            s.setEnabled(this, next);
            btnSound.setText(next ? "🔊" : "🔇");
        });

        findViewById(R.id.btnSnap).setOnClickListener(v -> {
            if (!gameView.isPlaying()) return;
            String base64 = gameView.captureBattleCardBase64();
            FirebaseManager.getInstance(this).sendChatMessage(
                    "لقطة شاشة من داخل المعركة الفضائية 🎮 (النتيجة: " + gameView.getScore() + ")",
                    base64,
                    (ok, msg) -> {
                        Toast.makeText(this, ok ? "📸 تم إرسال بطاقة المعركة إلى شات الطيارين!" : msg, Toast.LENGTH_SHORT).show();
                        if (ok) {
                            gameView.stopGame();
                            Intent i = new Intent(this, MainActivity.class);
                            i.putExtra("open_chat", true);
                            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                            startActivity(i);
                            finish();
                        }
                    });
        });

        btnEmp.setOnClickListener(v -> gameView.activateEMP());
        btnBeam.setOnClickListener(v -> gameView.activateHyperBeam());

        // Tap = single shot, Long Press (350ms) = Auto-Fire ON, Tap while Auto-Fire = OFF
        btnFire.setOnTouchListener((v, event) -> {
            if (!gameView.isPlaying() || gameView.isPaused()) return false;
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    v.setScaleX(0.92f);
                    v.setScaleY(0.92f);
                    if (gameView.isAutoFire()) {
                        gameView.setAutoFire(false);
                        updateFireButtonStyle(false);
                        autoFireTriggeredOnPress = true;
                        return true;
                    }
                    autoFireTriggeredOnPress = false;
                    longPressAutoFireTask = () -> {
                        autoFireTriggeredOnPress = true;
                        gameView.setAutoFire(true);
                        updateFireButtonStyle(true);
                    };
                    handler.postDelayed(longPressAutoFireTask, 340);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.setScaleX(1f);
                    v.setScaleY(1f);
                    if (longPressAutoFireTask != null) {
                        handler.removeCallbacks(longPressAutoFireTask);
                        longPressAutoFireTask = null;
                    }
                    if (!autoFireTriggeredOnPress) {
                        gameView.fireWeapon();
                    }
                    return true;
            }
            return false;
        });
    }

    private void updateFireButtonStyle(boolean auto) {
        btnFire.setText(auto ? "🔥" : "⚡");
        btnFire.setBackgroundResource(auto ? R.drawable.btn_circle_autofire : R.drawable.btn_circle_fire);
    }

    private void showBriefingOverlay() {
        PilotData pilot = FirebaseManager.getInstance(this).getCurrentPilot();
        tvOverlayTitle.setText(TITLES[gameNum]);
        tvOverlayDesc.setText(DESCS[gameNum] + "\n\n💡 اسحب الشاشة لتحريك المركبة • اضغط مطولاً على ⚡ لتفعيل الإطلاق الآلي!");
        tvOverlayHighScore.setText("أعلى نتيجة سحابية: " + pilot.getHighScore(gameNum));
        btnOverlayPrimary.setText("🚀 ابدأ التحدي الآن");
        isResumeState = false;
        gameOverlay.setVisibility(View.VISIBLE);
        hudTopBar.setVisibility(View.GONE);
        controlsBar.setVisibility(View.GONE);
        bossHudBox.setVisibility(View.GONE);
    }

    private void startBattle() {
        gameOverlay.setVisibility(View.GONE);
        hudTopBar.setVisibility(View.VISIBLE);
        controlsBar.setVisibility(View.VISIBLE);
        updateFireButtonStyle(false);
        gameView.startGame(gameNum);
    }

    private void togglePause() {
        if (!gameView.isPlaying()) return;
        boolean nextPause = !gameView.isPaused();
        gameView.setPaused(nextPause);
        if (nextPause) {
            isResumeState = true;
            tvOverlayTitle.setText("⏸️ اللعبة متوقفة مؤقتاً");
            tvOverlayDesc.setText("خذ أنفاسك واستعد لمواصلة معركة الفضاء!");
            tvOverlayHighScore.setText("المستوى: " + gameView.getLevel() + " | النتيجة: " + gameView.getScore());
            btnOverlayPrimary.setText("▶️ استئناف اللعب");
            gameOverlay.setVisibility(View.VISIBLE);
        } else {
            isResumeState = false;
            gameOverlay.setVisibility(View.GONE);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (gameView.isPlaying() && !gameView.isPaused()) {
            togglePause();
        }
    }

    @Override
    public void onHudUpdated(long score, int level, int lives, long gems, int combo) {
        tvScore.setText("⭐ " + score);
        tvLevel.setText("⚔️ م" + level);
        tvLives.setText("❤️ " + lives);
        tvLiveGems.setText("💎 " + gems);
    }

    @Override
    public void onSpecialWeaponsUpdated(int empPct, int beamPct) {
        tvEmpPct.setText(empPct + "%");
        btnEmp.setAlpha(empPct >= 100 ? 1.0f : 0.48f);
        tvBeamPct.setText(beamPct + "%");
        btnBeam.setAlpha(beamPct >= 100 ? 1.0f : 0.48f);
    }

    @Override
    public void onBossHudUpdated(boolean visible, String bossName, int hpPct) {
        bossHudBox.setVisibility(visible ? View.VISIBLE : View.GONE);
        if (visible) {
            tvBossName.setText(bossName);
            tvBossHpPct.setText(hpPct + "%");
            pbBossHp.setProgress(hpPct);
        }
    }

    @Override
    public void onWaveBanner(String message) {
        tvWaveBanner.setText(message);
        tvWaveBanner.setVisibility(View.VISIBLE);
        if (hideBannerTask != null) handler.removeCallbacks(hideBannerTask);
        hideBannerTask = () -> tvWaveBanner.setVisibility(View.GONE);
        handler.postDelayed(hideBannerTask, 2600);
    }

    @Override
    public void onGameOver(long finalScore, int finalLevel, long highScore, long gems) {
        isResumeState = false;
        hudTopBar.setVisibility(View.GONE);
        controlsBar.setVisibility(View.GONE);
        bossHudBox.setVisibility(View.GONE);
        tvWaveBanner.setVisibility(View.GONE);

        PilotData pilot = FirebaseManager.getInstance(this).getCurrentPilot();
        tvOverlayTitle.setText("🏆 أحسنت صنعاً يا بطل الفضاء!");
        tvOverlayDesc.setText("البطل: " + pilot.name
                + "\nالمستوى الذي وصلت إليه: " + finalLevel
                + "\nنقاطك: " + finalScore
                + "\nرقمك القياسي: " + highScore);
        tvOverlayHighScore.setText("رصيد الجواهر المجانية: 💎 " + gems);
        btnOverlayPrimary.setText("🔄 العب مرة أخرى");
        gameOverlay.setVisibility(View.VISIBLE);
        AdManager.showInterstitialIfReady(this);
    }
}
