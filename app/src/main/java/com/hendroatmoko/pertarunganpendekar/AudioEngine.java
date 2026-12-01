package com.hendroatmoko.pertarunganpendekar;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.content.res.AssetManager;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;

import java.util.HashMap;
import java.util.Map;

/**
 * 100% Native Android Audio Engine (SoundPool for zero-latency SFX + MediaPlayer for BGM & Voice).
 */
public final class AudioEngine {

    private static final String AUDIO_DIR = "game/assets/audio/";
    private static final String VOICE_DIR = "game/assets/voice/";

    private final AssetManager am;
    private final GameModels.GameConfig cfg;
    private final SoundPool sfxPool;
    private final Map<String, Integer> sfxIds = new HashMap<>();
    private MediaPlayer bgmPlayer;
    private MediaPlayer voicePlayer;
    private String currentBgmKey = "";

    public AudioEngine(Context ctx, GameModels.GameConfig cfg) {
        this.am = ctx.getAssets();
        this.cfg = cfg;

        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        this.sfxPool = new SoundPool.Builder()
                .setMaxStreams(10)
                .setAudioAttributes(attrs)
                .build();

        preloadSfx();
    }

    private void preloadSfx() {
        String[] keys = {
                "sfx_attack", "sfx_hit", "sfx_crit", "sfx_guard",
                "sfx_skill", "sfx_ult", "sfx_jump", "sfx_dash",
                "sfx_heal", "sfx_buy", "sfx_ko"
        };
        for (String k : keys) {
            try (AssetFileDescriptor afd = am.openFd(AUDIO_DIR + k + ".mp3")) {
                int id = sfxPool.load(afd, 1);
                sfxIds.put(k, id);
            } catch (Exception ignored) {}
        }
    }

    public synchronized void playBgm(String key) {
        if (key == null) return;
        if (key.equals(currentBgmKey) && bgmPlayer != null) {
            applyVolumes();
            return;
        }
        stopBgm();
        try (AssetFileDescriptor afd = am.openFd(AUDIO_DIR + key + ".mp3")) {
            bgmPlayer = new MediaPlayer();
            bgmPlayer.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build());
            bgmPlayer.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            bgmPlayer.setLooping(true);
            bgmPlayer.prepare();
            currentBgmKey = key;
            applyVolumes();
        } catch (Exception ignored) {
            currentBgmKey = "";
        }
    }

    public synchronized void applyVolumes() {
        if (bgmPlayer != null) {
            float v = cfg.bgmOn ? Math.max(0f, Math.min(1f, cfg.bgmVol)) : 0f;
            bgmPlayer.setVolume(v, v);
            if (cfg.bgmOn && v > 0.01f) {
                if (!bgmPlayer.isPlaying()) bgmPlayer.start();
            } else {
                if (bgmPlayer.isPlaying()) bgmPlayer.pause();
            }
        }
    }

    public void playSfx(String key) {
        if (!cfg.sfxOn || cfg.sfxVol <= 0.01f) return;
        Integer id = sfxIds.get(key);
        if (id != null) {
            float v = Math.max(0f, Math.min(1f, cfg.sfxVol));
            sfxPool.play(id, v, v, 1, 0, 1.0f);
        }
    }

    public synchronized void playVoice(String key) {
        if (!cfg.voiceOn || cfg.voiceVol <= 0.01f || key == null) return;
        stopVoice();
        try (AssetFileDescriptor afd = am.openFd(VOICE_DIR + key + ".mp3")) {
            voicePlayer = new MediaPlayer();
            voicePlayer.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build());
            voicePlayer.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            float v = Math.max(0f, Math.min(1f, cfg.voiceVol));
            voicePlayer.setVolume(v, v);
            voicePlayer.setOnCompletionListener(mp -> {
                try { mp.release(); } catch (Exception ignored) {}
                if (voicePlayer == mp) voicePlayer = null;
            });
            voicePlayer.prepare();
            voicePlayer.start();
        } catch (Exception ignored) {}
    }

    public synchronized void onPause() {
        if (bgmPlayer != null && bgmPlayer.isPlaying()) bgmPlayer.pause();
        if (voicePlayer != null && voicePlayer.isPlaying()) voicePlayer.pause();
    }

    public synchronized void onResume() {
        applyVolumes();
    }

    public synchronized void stopBgm() {
        if (bgmPlayer != null) {
            try { bgmPlayer.stop(); bgmPlayer.release(); } catch (Exception ignored) {}
            bgmPlayer = null;
            currentBgmKey = "";
        }
    }

    private void stopVoice() {
        if (voicePlayer != null) {
            try {
                voicePlayer.setOnCompletionListener(null);
                if (voicePlayer.isPlaying()) voicePlayer.stop();
                voicePlayer.reset();
                voicePlayer.release();
            } catch (Exception ignored) {}
            voicePlayer = null;
        }
    }

    public synchronized void release() {
        stopBgm();
        stopVoice();
        sfxPool.release();
    }
}
