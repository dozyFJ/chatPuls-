package dev.dozyfj.pulsemessenger;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.SoundPool;

/**
 * Фирменные звуки chatPuls (res/raw/cp_*.ogg, синтезированы для chatPuls): мелодия входящего звонка,
 * гудок ожидания ответа, «отправлено», «новое сообщение», «соединились», «звонок завершён».
 * Звуки внутри приложения (отправлено, новое сообщение, соединились, завершён) идут по громкости медиа — их слышно и
 * в беззвучном режиме звонка, а выключаются в Настройки → «Звуки в приложении» (pref {@code appSounds}).
 * Мелодия входящего звонка, как у обычного звонка, молчит в беззвучном и вибро-режиме.
 */
final class PulseSounds {
    private static SoundPool pool;
    private static int send;
    private static int message;
    private static int connect;
    private static int end;
    private static MediaPlayer loop;

    private PulseSounds() {
    }

    private static boolean audible(Context context) {
        AudioManager audio = context.getSystemService(AudioManager.class);
        return audio == null || audio.getRingerMode() == AudioManager.RINGER_MODE_NORMAL;
    }

    private static synchronized void ensurePool(Context context) {
        if (pool != null) {
            return;
        }
        Context app = context.getApplicationContext();
        pool = new SoundPool.Builder().setMaxStreams(3).setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
        send = pool.load(app, R.raw.cp_send, 1);
        message = pool.load(app, R.raw.cp_message, 1);
        connect = pool.load(app, R.raw.cp_connect, 1);
        end = pool.load(app, R.raw.cp_end, 1);
    }

    /** Заранее загрузить короткие звуки (SoundPool грузит асинхронно). */
    static void preload(Context context) {
        try {
            ensurePool(context);
        } catch (RuntimeException ignored) {
        }
    }

    static boolean enabled(Context context) {
        return context.getSharedPreferences("pulse", Context.MODE_PRIVATE).getBoolean("appSounds", true);
    }

    private static void play(Context context, int which, float volume) {
        try {
            if (!enabled(context)) {
                return;
            }
            ensurePool(context);
            pool.play(which, volume, volume, 1, 0, 1.0f);
        } catch (RuntimeException ignored) {
        }
    }

    static void sent(Context context) {
        play(context, send, 0.35f);
    }

    static void message(Context context) {
        play(context, message, 0.5f);
    }

    static void connected(Context context) {
        play(context, connect, 0.4f);
    }

    static void ended(Context context) {
        play(context, end, 0.4f);
    }

    /** Мелодия входящего звонка (по кругу). false — не заиграла (беззвучный режим или ошибка). */
    static synchronized boolean ringtone(Context context) {
        if (!audible(context)) {
            return false;
        }
        return startLoop(context, R.raw.cp_ringtone, AudioAttributes.USAGE_NOTIFICATION_RINGTONE, 0.7f);
    }

    /** Гудок ожидания ответа у звонящего (по кругу, в динамик разговора). */
    static synchronized void ringback(Context context) {
        if (enabled(context)) {
            startLoop(context, R.raw.cp_ringback, AudioAttributes.USAGE_VOICE_COMMUNICATION_SIGNALLING, 0.5f);
        }
    }

    private static boolean startLoop(Context context, int res, int usage, float volume) {
        stopLoop();
        try {
            MediaPlayer player = new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder().setUsage(usage)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
            android.content.res.AssetFileDescriptor file = context.getResources().openRawResourceFd(res);
            player.setDataSource(file.getFileDescriptor(), file.getStartOffset(), file.getLength());
            file.close();
            player.setLooping(true);
            player.setVolume(volume, volume);
            player.prepare();
            player.start();
            loop = player;
            return true;
        } catch (Exception e) {
            stopLoop();
            return false;
        }
    }

    static synchronized void stopLoop() {
        if (loop != null) {
            try {
                loop.stop();
            } catch (RuntimeException ignored) {
            }
            loop.release();
            loop = null;
        }
    }
}
