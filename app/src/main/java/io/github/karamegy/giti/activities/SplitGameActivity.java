package io.github.karamegy.giti.activities;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import io.github.karamegy.giti.R;
import io.github.karamegy.giti.engine.SplitScreenGameView;

public class SplitGameActivity extends AppCompatActivity implements SplitScreenGameView.SplitEventListener {

    private SplitScreenGameView splitView;
    private TextView tvP1Hud, tvP2Hud;
    private Button btnP1Fire, btnP2Fire;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable p1HoldTask, p2HoldTask;
    private boolean p1HoldTriggered = false, p2HoldTriggered = false;

    @SuppressLint("ClickableViewAccessibility")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_split_game);

        splitView = findViewById(R.id.splitGameView);
        tvP1Hud = findViewById(R.id.tvP1Hud);
        tvP2Hud = findViewById(R.id.tvP2Hud);
        btnP1Fire = findViewById(R.id.btnP1Fire);
        btnP2Fire = findViewById(R.id.btnP2Fire);

        splitView.setSplitEventListener(this);

        findViewById(R.id.btnSplitExit).setOnClickListener(v -> {
            splitView.stopDuel();
            finish();
        });

        btnP1Fire.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    p1HoldTriggered = false;
                    p1HoldTask = () -> {
                        p1HoldTriggered = true;
                        boolean next = !splitView.isP1AutoFire();
                        splitView.setP1AutoFire(next);
                        btnP1Fire.setText(next ? "⚡ آلي P1 🔥" : "⚡ إطلاق P1");
                    };
                    handler.postDelayed(p1HoldTask, 350);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (p1HoldTask != null) handler.removeCallbacks(p1HoldTask);
                    if (!p1HoldTriggered) {
                        if (splitView.isP1AutoFire()) {
                            splitView.setP1AutoFire(false);
                            btnP1Fire.setText("⚡ إطلاق P1");
                        } else {
                            splitView.fireP1();
                        }
                    }
                    return true;
            }
            return false;
        });

        btnP2Fire.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    p2HoldTriggered = false;
                    p2HoldTask = () -> {
                        p2HoldTriggered = true;
                        boolean next = !splitView.isP2AutoFire();
                        splitView.setP2AutoFire(next);
                        btnP2Fire.setText(next ? "🔥 آلي P2 🔥" : "🔥 إطلاق P2");
                    };
                    handler.postDelayed(p2HoldTask, 350);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (p2HoldTask != null) handler.removeCallbacks(p2HoldTask);
                    if (!p2HoldTriggered) {
                        if (splitView.isP2AutoFire()) {
                            splitView.setP2AutoFire(false);
                            btnP2Fire.setText("🔥 إطلاق P2");
                        } else {
                            splitView.fireP2();
                        }
                    }
                    return true;
            }
            return false;
        });

        splitView.post(splitView::startDuel);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        splitView.stopDuel();
    }

    @Override
    public void onSplitHudUpdated(int p1Lives, int p1Score, int p2Lives, int p2Score) {
        tvP1Hud.setText("P1: ❤️ " + p1Lives + " | 🏆 " + p1Score);
        tvP2Hud.setText("P2: ❤️ " + p2Lives + " | 🏆 " + p2Score);
    }

    @Override
    public void onSplitWinner(String winnerName, int p1Score, int p2Score) {
        if (isFinishing()) return;
        new AlertDialog.Builder(this)
                .setTitle("🎉 انتصر " + winnerName + "!")
                .setMessage("🏆 النتيجة النهائية:\nاللاعب 1 (الأزرق): " + p1Score + "\nاللاعب 2 (الأحمر): " + p2Score)
                .setCancelable(false)
                .setPositiveButton("🔄 جولة جديدة", (d, w) -> splitView.startDuel())
                .setNegativeButton("🏠 القائمة الرئيسية", (d, w) -> finish())
                .show();
    }
}
