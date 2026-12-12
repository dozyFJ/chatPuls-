package dev.dozyfj.pulsemessenger;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;

/**
 * Уведомления о сообщениях, когда chatPuls закрыт или свёрнут: служба в фоне раз в 20 с забирает новые сообщения
 * с сервера (как sync() в приложении: расшифровка, служебные правки/удаления, сохранение в ChatStore) и показывает
 * уведомление — в шторке и на экране блокировки. Пока приложение открыто, служба не опрашивает сервер (это делает sync()).
 * Своего push-сервиса (FCM) нет, поэтому это постоянная служба с тихим значком «chatPuls на связи».
 */
public final class ChatWatchService extends Service {
    static final String CHANNEL_WATCH = "chat-watch";
    static final String CHANNEL_MESSAGES = "messages_v2"; // v2: свой звук chatPuls (звук канала меняется только новым каналом)
    static final String EXTRA_PEER = "openPeer";
    private static final int WATCH_ID = 74;
    private static final long INTERVAL = 20_000L;
    /** Приложение на экране — служба молчит (MainActivity.onResume/onPause). */
    static volatile boolean appVisible;

    private HandlerThread thread;
    private Handler worker;
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            try {
                poll();
            } catch (Throwable ignored) {
            }
            if (ChatWatchService.this.worker != null) {
                ChatWatchService.this.worker.postDelayed(this, INTERVAL);
            }
        }
    };

    /** Включить службу, если есть вход на сервер и уведомления в фоне не выключены. */
    static void startIfWanted(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("pulse", 0);
        if (prefs.getString("token", "").isEmpty() || !prefs.getBoolean("bgNotify", true)) {
            context.stopService(new Intent(context, ChatWatchService.class));
            return;
        }
        try {
            context.startForegroundService(new Intent(context, ChatWatchService.class));
        } catch (RuntimeException ignored) {
            // Android 12+ может запретить запуск из фона — поднимется при следующем открытии приложения.
        }
    }

    static void createChannels(Context context) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        NotificationChannel watch = new NotificationChannel(CHANNEL_WATCH, "chatPuls на связи", NotificationManager.IMPORTANCE_MIN);
        watch.setDescription("Тихий значок: chatPuls проверяет новые сообщения в фоне");
        watch.setShowBadge(false);
        manager.createNotificationChannel(watch);
        NotificationChannel messages = new NotificationChannel(CHANNEL_MESSAGES, "Сообщения", NotificationManager.IMPORTANCE_HIGH);
        messages.setDescription("Новые личные сообщения");
        messages.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);
        messages.enableVibration(true);
        messages.setSound(android.net.Uri.parse("android.resource://" + context.getPackageName() + "/" + R.raw.cp_message),
                new android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION_COMMUNICATION_INSTANT)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
        manager.createNotificationChannel(messages);
        manager.deleteNotificationChannel("messages"); // старый канал с системным звуком
    }

    @Override
    public void onCreate() {
        super.onCreate();
        createChannels(this);
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        Notification notification = new Notification.Builder(this, CHANNEL_WATCH)
                .setSmallIcon(R.drawable.ic_chat_empty)
                .setContentTitle("chatPuls на связи")
                .setContentText("Сообщения придут, даже когда приложение закрыто")
                .setContentIntent(open)
                .setOngoing(true)
                .build();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(WATCH_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(WATCH_ID, notification);
        }
        this.thread = new HandlerThread("chat-watch");
        this.thread.start();
        this.worker = new Handler(this.thread.getLooper());
        this.worker.postDelayed(this.tick, 3_000L);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        if (this.worker != null) {
            this.worker.removeCallbacksAndMessages(null);
            this.worker = null;
        }
        if (this.thread != null) {
            this.thread.quitSafely();
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void poll() throws Exception {
        if (appVisible) {
            return;
        }
        SharedPreferences prefs = getSharedPreferences("pulse", 0);
        String base = prefs.getString("server", "");
        String token = prefs.getString("token", "");
        String user = prefs.getString("user", "");
        if (token.isEmpty() || user.isEmpty() || !prefs.getBoolean("bgNotify", true)) {
            stopSelf();
            return;
        }
        String owner = base + "|" + user;
        ChatStore store = ChatStore.get(this);
        PulseApi api = new PulseApi(base, token);
        try {
            api.useCrypto(new E2E(this, owner), user, base);
        } catch (Exception ignored) {
        }
        List<ChatStore.Message> fresh = new ArrayList<>();
        for (int batch = 0; batch < 10 && !appVisible; batch++) {
            long before = store.cursor(owner);
            PulseApi.Batch incoming = api.fetch(before, store.removedCursor(owner));
            if (!incoming.removed().isEmpty()) {
                store.applyRemovals(owner, incoming.removed(), incoming.removedCursor());
            }
            if (incoming.messages().isEmpty()) {
                break;
            }
            for (ChatStore.Message message : incoming.messages()) {
                if (ChatStore.isControl(message.text())) {
                    applyControl(store, prefs, owner, message);
                } else if (!message.from().equals(user) && message.to().equals(user) && !store.isBlocked(owner, message.from())) {
                    fresh.add(message);
                }
            }
            store.received(owner, user, incoming.messages());
            if (store.cursor(owner) <= before) {
                break;
            }
        }
        if (!fresh.isEmpty() && !appVisible) {
            notifyMessages(store, owner, user, fresh);
        }
    }

    /** Правка или «удалить у всех» от автора сообщения (то же, что applyControl в MainActivity). */
    private static void applyControl(ChatStore store, SharedPreferences prefs, String owner, ChatStore.Message message) {
        try {
            JSONObject control = new JSONObject(message.text().substring(ChatStore.CONTROL.length()));
            String target = control.optString("id");
            if (target.isEmpty()) {
                return;
            }
            if ("edit".equals(control.optString("t"))) {
                String text = control.optString("text").trim();
                if (!text.isEmpty() && store.editText(owner, message.from(), target, text)) {
                    java.util.Set<String> edited = new java.util.HashSet<>(prefs.getStringSet("edited|" + owner, java.util.Collections.emptySet()));
                    edited.add(message.from() + "|" + target);
                    prefs.edit().putStringSet("edited|" + owner, edited).apply();
                }
            } else if ("del".equals(control.optString("t"))) {
                store.deleteMessage(owner, message.from(), target);
            }
        } catch (Exception ignored) {
        }
    }

    /** Одно уведомление на собеседника: последние сообщения, число непрочитанных; нажатие открывает чат. */
    private void notifyMessages(ChatStore store, String owner, String user, List<ChatStore.Message> fresh) {
        NotificationManager manager = getSystemService(NotificationManager.class);
        Map<String, Integer> unread = store.unreadByPeer(owner, user);
        java.util.LinkedHashMap<String, List<String>> byPeer = new java.util.LinkedHashMap<>();
        for (ChatStore.Message message : fresh) {
            String line = message.audio().isEmpty() ? message.text() : "Голосовое сообщение";
            int newline = line.indexOf('\n');
            if (line.startsWith("> ") && newline > 2) {
                line = line.substring(newline + 1); // без цитаты ответа
            }
            byPeer.computeIfAbsent(message.from(), k -> new ArrayList<>()).add(line);
        }
        for (Map.Entry<String, List<String>> entry : byPeer.entrySet()) {
            String peer = entry.getKey();
            List<String> lines = entry.getValue();
            Integer count = unread.get(peer);
            int total = count == null ? lines.size() : Math.max(count, lines.size());
            Intent open = new Intent(this, MainActivity.class).putExtra(EXTRA_PEER, peer)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent tap = PendingIntent.getActivity(this, peer.hashCode(), open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            Notification.InboxStyle style = new Notification.InboxStyle();
            for (int i = Math.max(0, lines.size() - 5); i < lines.size(); i++) {
                style.addLine(lines.get(i));
            }
            if (total > 1) {
                style.setSummaryText(total + " " + (total % 10 == 1 && total % 100 != 11 ? "новое сообщение"
                        : total % 10 >= 2 && total % 10 <= 4 && (total % 100 < 10 || total % 100 >= 20) ? "новых сообщения" : "новых сообщений"));
            }
            // На заблокированном экране без подробностей — только «Новое сообщение».
            Notification publicVersion = new Notification.Builder(this, CHANNEL_MESSAGES)
                    .setSmallIcon(R.drawable.ic_chat_empty)
                    .setContentTitle("chatPuls")
                    .setContentText("Новое сообщение")
                    .build();
            Notification notification = new Notification.Builder(this, CHANNEL_MESSAGES)
                    .setSmallIcon(R.drawable.ic_chat_empty)
                    .setContentTitle("@" + peer)
                    .setContentText(lines.get(lines.size() - 1))
                    .setStyle(style)
                    .setNumber(total)
                    .setCategory(Notification.CATEGORY_MESSAGE)
                    .setVisibility(Notification.VISIBILITY_PRIVATE)
                    .setPublicVersion(publicVersion)
                    .setContentIntent(tap)
                    .setAutoCancel(true)
                    .setWhen(System.currentTimeMillis())
                    .build();
            try {
                manager.notify(notificationId(peer), notification);
            } catch (SecurityException ignored) {
                // нет разрешения на уведомления (Android 13+)
            }
        }
    }

    static int notificationId(String peer) {
        return 1000 + Math.floorMod(peer.hashCode(), 1_000_000);
    }

    /** Убрать уведомление собеседника (чат открыт). */
    static void clear(Context context, String peer) {
        context.getSystemService(NotificationManager.class).cancel(notificationId(peer));
    }
}
