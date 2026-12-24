package io.github.karamegy.giti.audio;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;

import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import io.github.karamegy.giti.data.FirebaseManager;

/**
 * Pure Native Procedural PCM Space Audio Engine (Zero external MP3 files, Zero latency).
 */
public class SpaceSoundEngine {
    private static final int SAMPLE_RATE = 22050;
    private static SpaceSoundEngine instance;

    private final ExecutorService executor = Executors.newFixedThreadPool(3);
    private boolean enabled;

    private final short[] pcmLaser;
    private final short[] pcmMissile;
    private final short[] pcmEmp;
    private final short[] pcmBeam;
    private final short[] pcmEnemyLaser;
    private final short[] pcmHit;
    private final short[] pcmExplosion;
    private final short[] pcmPowerup;
    private final short[] pcmBossAlert;

    private SpaceSoundEngine(Context context) {
        this.enabled = FirebaseManager.getInstance(context).isSoundEnabled();
        this.pcmLaser = synthSweep(880, 220, 0.08, 0.25, Wave.SAW);
        this.pcmMissile = synthSweep(640, 170, 0.13, 0.28, Wave.TRI);
        this.pcmEmp = synthSweep(1100, 65, 0.42, 0.40, Wave.SINE);
        this.pcmBeam = synthSweep(320, 680, 0.30, 0.32, Wave.SAW);
        this.pcmEnemyLaser = synthSweep(420, 140, 0.09, 0.18, Wave.SQUARE);
        this.pcmHit = synthSweep(260, 110, 0.06, 0.26, Wave.TRI);
        this.pcmExplosion = synthExplosion(0.24, 0.42);
        this.pcmPowerup = synthPowerup();
        this.pcmBossAlert = synthBossAlert();
    }

    public static synchronized SpaceSoundEngine getInstance(Context context) {
        if (instance == null) {
            instance = new SpaceSoundEngine(context.getApplicationContext());
        }
        return instance;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(Context context, boolean enable) {
        this.enabled = enable;
        FirebaseManager.getInstance(context).setSoundEnabled(enable);
    }

    public void playLaser() { playPcm(pcmLaser); }
    public void playMissile() { playPcm(pcmMissile); }
    public void playEmp() { playPcm(pcmEmp); }
    public void playBeam() { playPcm(pcmBeam); }
    public void playEnemyLaser() { playPcm(pcmEnemyLaser); }
    public void playHit() { playPcm(pcmHit); }
    public void playExplosion() { playPcm(pcmExplosion); }
    public void playPowerup() { playPcm(pcmPowerup); }
    public void playBossAlert() { playPcm(pcmBossAlert); }

    private void playPcm(short[] data) {
        if (!enabled || data == null) return;
        executor.execute(() -> {
            AudioTrack track = null;
            try {
                int bytesLen = data.length * 2;
                AudioAttributes attrs = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build();
                AudioFormat fmt = new AudioFormat.Builder()
                        .setSampleRate(SAMPLE_RATE)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build();
                track = new AudioTrack.Builder()
                        .setAudioAttributes(attrs)
                        .setAudioFormat(fmt)
                        .setBufferSizeInBytes(bytesLen)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build();
                track.write(data, 0, data.length);
                track.play();
                long sleepMs = (long) ((data.length * 1000.0) / SAMPLE_RATE) + 30;
                Thread.sleep(sleepMs);
            } catch (Exception ignored) {
            } finally {
                if (track != null) {
                    try {
                        track.stop();
                        track.release();
                    } catch (Exception ignored) {}
                }
            }
        });
    }

    public static void vibrate(Context context, long ms) {
        try {
            Vibrator v = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
            if (v == null || !v.hasVibrator()) return;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                v.vibrate(ms);
            }
        } catch (Exception ignored) {}
    }

    private enum Wave { SINE, SAW, SQUARE, TRI }

    private static short[] synthSweep(double fStart, double fEnd, double durSec, double vol, Wave wave) {
        int n = (int) (SAMPLE_RATE * durSec);
        short[] out = new short[n];
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double t = (double) i / n;
            double freq = fStart * Math.pow(fEnd / fStart, t);
            phase += 2.0 * Math.PI * freq / SAMPLE_RATE;
            double s;
            switch (wave) {
                case SAW:
                    s = 2.0 * ((phase / (2.0 * Math.PI)) % 1.0) - 1.0;
                    break;
                case SQUARE:
                    s = Math.sin(phase) >= 0 ? 1.0 : -1.0;
                    break;
                case TRI:
                    s = (2.0 / Math.PI) * Math.asin(Math.sin(phase));
                    break;
                default:
                    s = Math.sin(phase);
                    break;
            }
            double env = (1.0 - t) * (1.0 - t * 0.4);
            out[i] = (short) (s * env * vol * 32767);
        }
        return out;
    }

    private static short[] synthExplosion(double durSec, double vol) {
        int n = (int) (SAMPLE_RATE * durSec);
        short[] out = new short[n];
        Random rng = new Random(42);
        double lp = 0;
        for (int i = 0; i < n; i++) {
            double t = (double) i / n;
            double white = rng.nextDouble() * 2.0 - 1.0;
            double bass = Math.sin(2.0 * Math.PI * (120 * (1.0 - t * 0.7)) * i / SAMPLE_RATE);
            lp = lp * 0.75 + (white * 0.65 + bass * 0.35) * 0.25;
            double env = Math.pow(1.0 - t, 1.8);
            out[i] = (short) Math.max(-32767, Math.min(32767, lp * 2.6 * env * vol * 32767));
        }
        return out;
    }

    private static short[] synthPowerup() {
        short[] a = synthSweep(520, 780, 0.09, 0.28, Wave.SINE);
        short[] b = synthSweep(780, 1140, 0.13, 0.30, Wave.SINE);
        short[] out = new short[a.length + b.length];
        System.arraycopy(a, 0, out, 0, a.length);
        System.arraycopy(b, 0, out, a.length, b.length);
        return out;
    }

    private static short[] synthBossAlert() {
        short[] a = synthSweep(220, 175, 0.20, 0.34, Wave.SAW);
        short[] b = synthSweep(260, 195, 0.22, 0.34, Wave.SAW);
        short[] out = new short[a.length + b.length];
        System.arraycopy(a, 0, out, 0, a.length);
        System.arraycopy(b, 0, out, a.length, b.length);
        return out;
    }
}
