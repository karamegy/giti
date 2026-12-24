package io.github.karamegy.giti.activities;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import io.github.karamegy.giti.R;
import io.github.karamegy.giti.audio.SpaceSoundEngine;

public class CockpitActivity extends AppCompatActivity {

    private CountDownTimer timer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cockpit);

        TextView tvTimer = findViewById(R.id.tvCockpitTimer);
        TextView tvStatus = findViewById(R.id.tvCockpitStatus);
        findViewById(R.id.btnExitCockpit).setOnClickListener(v -> finish());

        SpaceSoundEngine.getInstance(this).playPowerup();

        timer = new CountDownTimer(10_000, 1_000) {
            @Override
            public void onTick(long ms) {
                int sec = (int) Math.ceil(ms / 1000.0);
                tvTimer.setText(String.valueOf(sec));
                if (sec == 7) tvStatus.setText("📡 تم رصد أسطول حورس الذهبي في القطاع 7...");
                else if (sec == 4) tvStatus.setText("⚡ شحن أنظمة الدروع والنبضة الكهرومغناطيسية 100%...");
                else if (sec == 2) tvStatus.setText("🚀 المحركات جاهزة للإقلاع الفضائي!");
            }

            @Override
            public void onFinish() {
                tvTimer.setText("0");
                Toast.makeText(CockpitActivity.this, "✨ انتهت جولة محاكاة الكابينة بنجاح!", Toast.LENGTH_SHORT).show();
                finish();
            }
        }.start();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (timer != null) timer.cancel();
    }
}
