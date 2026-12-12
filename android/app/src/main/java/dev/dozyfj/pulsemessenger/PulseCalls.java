package dev.dozyfj.pulsemessenger;

import android.app.Activity;
import android.graphics.Bitmap;
import android.media.AudioManager;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.TextView;
import android.view.View;
import android.widget.ImageView;
import android.widget.Toast;
import dev.dozyfj.pulsemessenger.CallHistory;
import dev.dozyfj.pulsemessenger.PulseApi;
import dev.dozyfj.pulsemessenger.PulseCalls;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import org.json.JSONArray;
import org.json.JSONObject;

final class PulseCalls {
    private static final String DOCUMENT = "https://appassets.androidplatform.net/pulse-call.html";
    private static final String ENDPOINT = "/v1/calls";
    private static final String HOST = "appassets.androidplatform.net";
    static final int MICROPHONE_PERMISSION = 46;
    private Session active;
    private final Activity activity;
    private final Function<String, Bitmap> avatar;
    private final Predicate<String> blocked;
    private final Supplier<Account> currentAccount;
    private final BiConsumer<Account, CallHistory.Entry> finished;
    private Session permissionTarget;
    private boolean polling;
    private boolean running;
    private Account unsupported;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService network = Executors.newSingleThreadExecutor();
    private final Runnable poll = () -> PulseCalls.this.poll();

    record Account(String server, String token, String username) {}

    static final class Session {
        final Account account;
        boolean answered;
        long connectedAt;
        CallScreen dialog;
        Button endButton;
        final String id;
        Button muteButton;
        boolean muted;
        Button speakerButton;
        boolean speaker;
        Button bluetoothButton;
        boolean bluetooth;
        View returnBar;
        TextView returnText;
        ImageView returnMic;
        final String offer;
        final String peer;
        final boolean video;
        boolean camera = true;
        Button cameraButton;
        boolean published;
        Ringtone ringtone;
        boolean vibrating;
        TextView status;
        WebView web;
        final long startedAt = System.currentTimeMillis();
        int previousAudioMode = -1;

        Session(Account account, String id, String peer, String offer) {
            this(account, id, peer, offer, offer != null && offer.contains("m=video"));
        }

        Session(Account account, String id, String peer, String offer, boolean video) {
            this.account = account;
            this.id = id;
            this.peer = peer;
            this.offer = offer;
            this.video = video;
        }

        boolean outgoing() {
            return this.offer == null;
        }
    }

    PulseCalls(Activity activity, Supplier<Account> currentAccount, Predicate<String> blocked, BiConsumer<Account, CallHistory.Entry> finished, Function<String, Bitmap> avatar) {
        this.activity = activity;
        this.currentAccount = currentAccount;
        this.blocked = blocked;
        this.finished = finished;
        this.avatar = avatar;
    }

    void resume() {
        this.running = true;
        schedulePoll(0L);
    }

    void pause() {
        this.running = false;
        this.main.removeCallbacks(this.poll);
        if (this.active != this.permissionTarget) {
            finish(this.active, true);
        }
    }

    void destroy() {
        this.running = false;
        this.main.removeCallbacksAndMessages(null);
        finish(this.active, true);
        this.permissionTarget = null;
        this.network.shutdown();
    }

    void call(String peer) {
        call(peer, false);
    }

    void call(String peer, boolean video) {
        Account account = this.currentAccount.get();
        if (account == null) {
            toast("Для звонка войдите на сервер chatPuls");
            return;
        }
        if (this.active != null || this.permissionTarget != null) {
            return;
        }
        if (this.blocked.test(peer)) {
            toast("Сначала разблокируйте контакт");
        } else {
            requestMicrophone(new Session(account, UUID.randomUUID().toString(), peer, null, video));
        }
    }

    public void requestMicrophone(Session session) {
        boolean mic = this.activity.checkSelfPermission("android.permission.RECORD_AUDIO") == 0;
        boolean cam = !session.video || this.activity.checkSelfPermission("android.permission.CAMERA") == 0;
        if (mic && cam) {
            startAudio(session);
        } else {
            this.permissionTarget = session;
            this.activity.requestPermissions(session.video ? new String[]{"android.permission.RECORD_AUDIO", "android.permission.CAMERA"}
                    : new String[]{"android.permission.RECORD_AUDIO"}, 46);
        }
    }

    void microphoneResult(boolean ignored) {
        boolean granted = this.activity.checkSelfPermission("android.permission.RECORD_AUDIO") == 0;
        Session target = this.permissionTarget;
        this.permissionTarget = null;
        if (target == null) {
            return;
        }
        if (!granted || !target.account.equals(this.currentAccount.get())) {
            if (this.active == target) {
                finish(target, true);
            }
            if (!granted) {
                toast("Для звонка нужен доступ к микрофону");
                return;
            }
            return;
        }
        if (target.video && this.activity.checkSelfPermission("android.permission.CAMERA") != 0) {
            target.camera = false;
            toast("Без доступа к камере — только голос");
        }
        startAudio(target);
    }

    private void schedulePoll(long delay) {
        this.main.removeCallbacks(this.poll);
        if (this.running) {
            this.main.postDelayed(this.poll, delay);
        }
    }

    public void poll() {
        if (!this.running || this.polling) {
            return;
        }
        final Account account = this.currentAccount.get();
        if (this.active != null && !this.active.account.equals(account)) {
            finish(this.active, true);
        }
        if (account == null || (this.active == null && account.equals(this.unsupported))) {
            schedulePoll(2500L);
        } else {
            this.polling = true;
            this.network.execute(() -> {
                Handler handler;
                Runnable runnable;
                try {
                    try {
                        final JSONArray items = new PulseApi(account.server, account.token).request(ENDPOINT, null).getJSONArray("calls");
                        this.main.post(() -> {
                            if (!this.running || !account.equals(this.currentAccount.get())) {
                                return;
                            }
                            receive(account, items);

                        });
                        handler = this.main;
                        runnable = () -> PulseCalls.this.onPollFinished();
                    } catch (PulseApi.ApiError error) {
                        if (error.code == 404) {
                            this.main.post(() -> this.unsupported = account);
                        }
                        handler = this.main;
                        runnable = () -> PulseCalls.this.onPollFinished();
                    } catch (Exception e) {
                        handler = this.main;
                        runnable = () -> PulseCalls.this.onPollFinished();
                    }
                    handler.post(runnable);
                } catch (Throwable th) {
                    this.main.post(() -> PulseCalls.this.onPollFinished());
                    throw th;
                }

            });
        }
    }

    public void onPollFinished() {
        this.polling = false;
        schedulePoll(1200L);
    }

    private void receive(Account account, JSONArray items) {
        CallHistory.Outcome outcome;
        Session session = this.active;
        for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.optJSONObject(i);
            if (item != null) {
                String state = item.optString("state");
                if (session != null && session.id.equals(item.optString("id"))) {
                    if (state.equals("ended")) {
                        String reason = item.optString("reason");
                        if (reason.equals("declined")) {
                            outcome = CallHistory.Outcome.DECLINED;
                        } else if (reason.equals("unavailable")) {
                            outcome = CallHistory.Outcome.UNAVAILABLE;
                        } else {
                            outcome = remoteOutcome(session);
                        }
                        finish(session, false, outcome);
                        toast("Звонок завершён");
                        return;
                    }
                    if (session.outgoing() && !session.answered && state.equals("answered") && session.web != null) {
                        session.answered = true;
                        PulseSounds.stopLoop();
                        session.status.setText("Соединение…");
                        session.web.evaluateJavascript("acceptAnswer(" + JSONObject.quote(item.optString("answer")) + ")", null);
                        return;
                    }
                    return;
                }
                if (session == null && state.equals("ringing") && account.username.equals(item.optString("to"))) {
                    String peer = item.optString("from");
                    Session incoming = new Session(account, item.optString("id"), peer, item.optString("offer"));
                    incoming.published = true;
                    if (this.blocked.test(peer)) {
                        request(incoming, "end", null);
                        return;
                    } else {
                        if (this.permissionTarget != null) {
                            return;
                        }
                        this.active = incoming;
                        showIncoming(incoming);
                        return;
                    }
                }
            }
        }
        if (session != null && session.published) {
            finish(session, false, remoteOutcome(session));
            toast("Звонок завершён");
        }
    }

    private void showIncoming(final Session session) {
        session.dialog = new CallScreen(this.activity, session.peer, session.video ? "Входящий видеозвонок" : "Входящий звонок", true, this.avatar.apply(session.peer));
        session.dialog.action("Отклонить", 0xFFB33B45, () -> finish(session, true, CallHistory.Outcome.DECLINED));
        session.dialog.action("Принять", 0xFF27744C, () -> PulseCalls.this.requestMicrophone(session));
        session.dialog.show(() -> finish(session, true));
        PulseSounds.ringtone(this.activity); // фирменная мелодия chatPuls (в беззвучном режиме — только вибрация)
        vibrate(session);
    }

    private void startAudio(final Session session) {
        if (this.activity.isFinishing() || this.activity.isDestroyed()) {
            return;
        }
        if (this.active != null && this.active != session) {
            return;
        }
        this.active = session;
        stopRingtone(session);
        if (session.dialog != null) {
            session.dialog.dismiss();
        }
        try {
            session.dialog = new CallScreen(this.activity, session.peer, "Ожидание сети…", !session.outgoing(), this.avatar.apply(session.peer));
            session.status = session.dialog.status;
            session.web = new WebView(this.activity);
            boolean video = session.video && session.camera;
            if (video) {
                session.dialog.attachVideo(session.web);
            } else {
                session.dialog.attachMedia(session.web);
            }
            session.muteButton = session.dialog.microphone(() -> PulseCalls.toggleMute(session));
            if (video) {
                session.cameraButton = session.dialog.tool(R.drawable.ic_video_call, "Камера", () -> toggleCamera(session));
                session.dialog.tool(R.drawable.ic_repost, "Повернуть", () -> {
                    if (session.web != null) {
                        session.web.evaluateJavascript("switchCamera()", null);
                    }
                });
            }
            session.speakerButton = session.dialog.tool(R.drawable.ic_volume_up, "Динамик", () -> toggleSpeaker(session));
            if (bluetoothDevice() != null) {
                session.bluetoothButton = session.dialog.tool(R.drawable.ic_bluetooth, "Гарнитура", () -> toggleBluetooth(session));
            }
            if (!video) session.dialog.tool(R.drawable.ic_chat_empty, "Чат", () -> {
                minimize(session);
                if (this.openChat != null) {
                    this.openChat.accept(session.peer);
                }
            });
            session.dialog.tool(R.drawable.ic_arrow_down, "Свернуть", () -> minimize(session));
            session.endButton = session.dialog.action("Отмена", 0xFFB33B45, () -> finish(session, true));
            session.dialog.show(() -> finish(session, true));
            AudioManager audio = (AudioManager) this.activity.getSystemService(AudioManager.class);
            session.previousAudioMode = audio.getMode();
            audio.setMode(3);
            if (video && !session.speaker) {
                toggleSpeaker(session); // видеозвонок — сразу на громкую, как в мессенджерах
            }
            configureWeb(session);
            if (session.outgoing()) {
                PulseSounds.ringback(this.activity); // фирменный гудок ожидания ответа
            }
            this.main.postDelayed(() -> {
                if (this.active != session || session.published) {
                    return;
                }
                fail(session, "Не удалось подготовить звонок");

            }, 22000L);
        } catch (RuntimeException e) {
            fail(session, "Не удалось запустить аудиосвязь");
        }
    }

    private java.util.function.Consumer<String> openChat;

    /** Что сделать по кнопке «Чат» на экране звонка (MainActivity открывает переписку). */
    private java.util.function.Consumer<View> barHost;

    /** Куда вставить полоску идущего звонка (под шапкой приложения, как в Telegram). */
    void setBarHost(java.util.function.Consumer<View> barHost) {
        this.barHost = barHost;
    }

    void setOpenChat(java.util.function.Consumer<String> openChat) {
        this.openChat = openChat;
    }

    private AudioManager audio() {
        return (AudioManager) this.activity.getSystemService(AudioManager.class);
    }

    /** Подключённая Bluetooth-гарнитура для звонка (Android 12+), иначе null. */
    private android.media.AudioDeviceInfo bluetoothDevice() {
        if (android.os.Build.VERSION.SDK_INT < 31) {
            return null;
        }
        for (android.media.AudioDeviceInfo device : audio().getAvailableCommunicationDevices()) {
            int type = device.getType();
            if (type == android.media.AudioDeviceInfo.TYPE_BLUETOOTH_SCO || type == android.media.AudioDeviceInfo.TYPE_BLE_HEADSET) {
                return device;
            }
        }
        return null;
    }

    private void route(Session session) {
        AudioManager audio = audio();
        try {
            if (android.os.Build.VERSION.SDK_INT >= 31) {
                android.media.AudioDeviceInfo target = null;
                if (session.bluetooth) {
                    target = bluetoothDevice();
                } else if (session.speaker) {
                    for (android.media.AudioDeviceInfo device : audio.getAvailableCommunicationDevices()) {
                        if (device.getType() == android.media.AudioDeviceInfo.TYPE_BUILTIN_SPEAKER) {
                            target = device;
                        }
                    }
                }
                if (target != null) {
                    audio.setCommunicationDevice(target);
                } else {
                    audio.clearCommunicationDevice();
                }
            } else {
                audio.setSpeakerphoneOn(session.speaker);
            }
        } catch (RuntimeException ignored) {
        }
        session.dialog.setTool(session.speakerButton, session.speaker, R.drawable.ic_volume_up, "Динамик");
        if (session.bluetoothButton != null) {
            session.dialog.setTool(session.bluetoothButton, session.bluetooth, R.drawable.ic_bluetooth, "Гарнитура");
        }
    }

    private void toggleSpeaker(Session session) {
        session.speaker = !session.speaker;
        if (session.speaker) {
            session.bluetooth = false;
        }
        route(session);
    }

    private void toggleBluetooth(Session session) {
        session.bluetooth = !session.bluetooth;
        if (session.bluetooth) {
            session.speaker = false;
        }
        route(session);
    }

    /** Свернуть экран звонка внутри приложения: сверху плашка «Идёт звонок — вернуться». */
    private void minimize(final Session session) {
        if (this.active != session || session.dialog == null) {
            return;
        }
        session.dialog.hide();
        android.view.ViewGroup root = this.activity.findViewById(android.R.id.content);
        if (root == null) {
            return;
        }
        if (session.returnBar == null) {
            // Полоска как в Telegram: на всю ширину под шапкой, слева микрофон, по центру имя и время, справа «положить трубку».
            float density = this.activity.getResources().getDisplayMetrics().density;
            int ink = CallScreen.onAccent();
            android.widget.LinearLayout bar = new android.widget.LinearLayout(this.activity);
            bar.setGravity(android.view.Gravity.CENTER_VERTICAL);
            bar.setBackgroundColor(CallScreen.accent());
            bar.setPadding(Math.round(4 * density), 0, Math.round(4 * density), 0);
            ImageView mic = new ImageView(this.activity);
            mic.setImageResource(session.muted ? R.drawable.ic_mic_off : R.drawable.ic_mic);
            mic.setImageTintList(android.content.res.ColorStateList.valueOf(ink));
            mic.setPadding(Math.round(9 * density), Math.round(9 * density), Math.round(9 * density), Math.round(9 * density));
            mic.setContentDescription("Микрофон");
            mic.setOnClickListener(v -> {
                if (this.active == session && session.web != null) {
                    toggleMute(session);
                    mic.setImageResource(session.muted ? R.drawable.ic_mic_off : R.drawable.ic_mic);
                }
            });
            bar.addView(mic, new android.widget.LinearLayout.LayoutParams(Math.round(40 * density), Math.round(40 * density)));
            TextView label = new TextView(this.activity);
            label.setTextColor(ink);
            label.setTextSize(14);
            label.setSingleLine(true);
            label.setEllipsize(android.text.TextUtils.TruncateAt.END);
            label.setGravity(android.view.Gravity.CENTER);
            bar.addView(label, new android.widget.LinearLayout.LayoutParams(0, -2, 1.0f));
            ImageView hangup = new ImageView(this.activity);
            hangup.setImageResource(R.drawable.ic_call_decline);
            hangup.setImageTintList(android.content.res.ColorStateList.valueOf(ink));
            hangup.setPadding(Math.round(9 * density), Math.round(9 * density), Math.round(9 * density), Math.round(9 * density));
            hangup.setContentDescription("Завершить звонок");
            hangup.setOnClickListener(v -> finish(session, true));
            bar.addView(hangup, new android.widget.LinearLayout.LayoutParams(Math.round(40 * density), Math.round(40 * density)));
            bar.setContentDescription("Вернуться к звонку");
            bar.setOnClickListener(v -> {
                if (this.active == session && session.dialog != null) {
                    removeReturnBar(session);
                    session.dialog.reopen();
                }
            });
            session.returnBar = bar;
            session.returnText = label;
            session.returnMic = mic;
            if (this.barHost != null) {
                this.barHost.accept(bar);
            } else {
                android.widget.FrameLayout.LayoutParams params = new android.widget.FrameLayout.LayoutParams(-1, Math.round(40 * density), android.view.Gravity.TOP);
                params.topMargin = Math.round(52 * density);
                root.addView(bar, params);
            }
            // Выезжает сверху.
            bar.setTranslationY(-40 * density);
            bar.setAlpha(0f);
            bar.animate().translationY(0f).alpha(1f).setDuration(200L).start();
        }
        updateReturnBar(session);
    }

    private void updateReturnBar(final Session session) {
        if (session.returnBar == null || this.active != session) {
            return;
        }
        String time = "";
        if (session.connectedAt > 0) {
            long seconds = (SystemClock.elapsedRealtime() - session.connectedAt) / 1000;
            time = String.format(Locale.getDefault(), " · %02d:%02d", seconds / 60, seconds % 60);
        }
        String text = session.peer + (time.isEmpty() ? " · соединение…" : time);
        android.text.SpannableString line = new android.text.SpannableString(text);
        line.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, session.peer.length(), 0);
        session.returnText.setText(line);
        if (session.returnMic != null) {
            session.returnMic.setImageResource(session.muted ? R.drawable.ic_mic_off : R.drawable.ic_mic);
        }
        this.main.postDelayed(() -> updateReturnBar(session), 1000L);
    }

    private void removeReturnBar(Session session) {
        if (session.returnBar != null && session.returnBar.getParent() instanceof android.view.ViewGroup) {
            ((android.view.ViewGroup) session.returnBar.getParent()).removeView(session.returnBar);
        }
        session.returnBar = null;
        session.returnText = null;
        session.returnMic = null;
    }

    private void toggleCamera(Session session) {
        if (session.web == null || session.cameraButton == null) {
            return;
        }
        session.camera = !session.camera;
        session.web.evaluateJavascript("setCamera(" + session.camera + ")", null);
        session.dialog.setTool(session.cameraButton, !session.camera, R.drawable.ic_video_call, session.camera ? "Камера" : "Камера выкл.");
    }

    static void toggleMute(Session session) {
        session.muted = !session.muted;
        session.web.evaluateJavascript("mute(" + session.muted + ")", null);
        session.dialog.setMuted(session.muted);
        session.muteButton.setSelected(session.muted);
    }

    private void configureWeb(final Session session) {
        WebView web = session.web;
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.getSettings().setMediaPlaybackRequiresUserGesture(false);
        web.addJavascriptInterface(new Bridge(session), "PulseCall");
        web.setWebChromeClient(new MediaPermissions(session));
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
                PulseCalls.this.fail(session, "Аудиосвязь прервалась");
                return true;
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return true;
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                if ("GET".equals(request.getMethod()) && PulseCalls.DOCUMENT.equals(request.getUrl().toString())) {
                    try {
                        return new WebResourceResponse("text/html", "UTF-8", PulseCalls.this.activity.getAssets().open("pulse-call.html"));
                    } catch (IOException e) {
                    }
                }
                return new WebResourceResponse("text/plain", "UTF-8", new ByteArrayInputStream(new byte[0]));
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                if (PulseCalls.this.active != session || !PulseCalls.DOCUMENT.equals(url)) {
                    return;
                }
                // Сначала берём ICE-серверы (STUN/TURN) у сервера chatPuls, иначе через мобильный интернет звонок не пробьётся.
                final String offer = JSONObject.quote(session.offer == null ? "" : session.offer);
                PulseCalls.this.network.execute(() -> {
                    String ice = "[{\"urls\":[\"stun:stun.l.google.com:19302\"]}]";
                    try {
                        ice = new PulseApi(session.account.server, session.account.token).request("/v1/turn", null).getJSONArray("iceServers").toString();
                    } catch (Exception ignored) {
                        // старый сервер без /v1/turn — хватит публичного STUN
                    }
                    final String servers = ice;
                    PulseCalls.this.main.post(() -> {
                        if (PulseCalls.this.active == session && session.web != null) {
                            view.evaluateJavascript("begin(" + offer + ", " + servers + ", " + (session.video && session.camera) + ")", null);
                        }
                    });
                });
            }
        });
        web.loadUrl(DOCUMENT);
    }

    class MediaPermissions extends WebChromeClient {
        final Session session;

        MediaPermissions(Session session) {
            this.session = session;
        }

        @Override
        public void onPermissionRequest(final PermissionRequest request) {
            Handler handler = PulseCalls.this.main;
            final Session session = this.session;
            handler.post(() -> {
                    if (PulseCalls.this.active == session && "https".equals(request.getOrigin().getScheme()) && PulseCalls.HOST.equals(request.getOrigin().getHost()) && PulseCalls.this.activity.checkSelfPermission("android.permission.RECORD_AUDIO") == 0) {
                        boolean camera = session.video && PulseCalls.this.activity.checkSelfPermission("android.permission.CAMERA") == 0;
                        request.grant(camera ? new String[]{"android.webkit.resource.AUDIO_CAPTURE", "android.webkit.resource.VIDEO_CAPTURE"}
                                : new String[]{"android.webkit.resource.AUDIO_CAPTURE"});
                    } else {
                        request.deny();
                    }

            });
        }

    }

    public final class Bridge {
        private final Session session;

        Bridge(Session session) {
            this.session = session;
        }

        @JavascriptInterface
        public void description(final String sdp) {
            PulseCalls.this.main.post(() -> {
                    if (PulseCalls.this.active != this.session || this.session.web == null) {
                        return;
                    }
                    if (this.session.muted) {
                        this.session.web.evaluateJavascript("mute(true)", null);
                    }
                    this.session.published = false;
                    PulseCalls.this.request(this.session, this.session.outgoing() ? "offer" : "answer", sdp);

            });
        }

        @JavascriptInterface
        public void event(final String state) {
            PulseCalls.this.main.post(() -> {
                    if (PulseCalls.this.active != this.session || this.session.web == null) {
                        return;
                    }
                    if ("connected".equals(state) && this.session.connectedAt == 0) {
                        this.session.connectedAt = SystemClock.elapsedRealtime();
                        this.session.dialog.setLabel(this.session.endButton, "Завершить");
                        this.session.dialog.setConnected();
                        this.session.dialog.showVideo();
                        PulseSounds.stopLoop();
                        PulseSounds.connected(PulseCalls.this.activity);
                        PulseCalls.this.updateDuration(this.session);
                        return;
                    }
                    if ("camera-off".equals(state)) {
                        PulseCalls.this.toast("Камера недоступна — звоним только голосом");
                    }
                    if ("failed".equals(state)) {
                        PulseCalls.this.fail(this.session, "Не удалось соединиться. Проверьте интернет и попробуйте ещё раз");
                    }

            });
        }

    }

    public void updateDuration(final Session session) {
        if (this.active != session) {
            return;
        }
        long seconds = (SystemClock.elapsedRealtime() - session.connectedAt) / 1000;
        session.status.setText(String.format(Locale.getDefault(), "На связи · %02d:%02d", Long.valueOf(seconds / 60), Long.valueOf(seconds % 60)));
        this.main.postDelayed(() -> PulseCalls.this.updateDuration(session), 1000L);
    }

    public void request(Session session, String action, String sdp) {
        request(session, action, sdp, null);
    }

    private void request(final Session session, final String action, final String sdp, final String reason) {
        this.network.execute(() -> {
            try {
                JSONObject body = new JSONObject().put("id", session.id).put("action", action);
                if (sdp != null) {
                    body.put("sdp", sdp);
                }
                if (reason != null) {
                    body.put("reason", reason);
                }
                if (action.equals("offer")) {
                    body.put("to", session.peer);
                }
                new PulseApi(session.account.server, session.account.token).request(ENDPOINT, body);
                if (!action.equals("end")) {
                    this.main.post(() -> {
                        if (this.active != session) {
                            return;
                        }
                        this.unsupported = null;
                        session.published = true;
                        if (session.outgoing() && session.connectedAt == 0) {
                            session.status.setText("Ожидание ответа…");
                        }
                        schedulePoll(0L);

                    });
                }
            } catch (Exception error) {
                if (action.equals("end")) {
                    return;
                }
                this.main.post(() -> {
                    if (error instanceof PulseApi.ApiError) {
                        PulseApi.ApiError api = (PulseApi.ApiError) error;
                        if (api.code == 409) {
                            fail(session, "Собеседник занят или звонок уже завершён");
                            return;
                        } else if (api.code == 404) {
                            fail(session, "Собеседник или функция звонков недоступны на сервере");
                            return;
                        }
                    }
                    // Точная причина вместо общего «не ответил».
                    if (error instanceof PulseApi.ApiError) {
                        int code = ((PulseApi.ApiError) error).code;
                        fail(session, code == 401 ? "Войдите на сервер снова" : code == 403 ? "Аккаунт заблокирован на сервере"
                                : code == 413 ? "Сервер отклонил звонок: слишком большой запрос" : code == 429 ? "Слишком много попыток, подождите минуту"
                                : "Сервер звонков вернул ошибку " + code);
                    } else if (error instanceof java.net.SocketTimeoutException) {
                        fail(session, "Сервер звонков долго не отвечает. Проверьте, что вы в одной Wi-Fi сети с сервером");
                    } else if (error instanceof java.net.ConnectException || error instanceof java.net.NoRouteToHostException || error instanceof java.net.UnknownHostException) {
                        fail(session, "Нет связи с сервером: он выключен или вы в другой сети");
                    } else if (error instanceof javax.net.ssl.SSLException) {
                        fail(session, "Сервер сменил сертификат — подключитесь к нему заново по ссылке или через «Найти серверы в Wi-Fi»");
                    } else {
                        fail(session, "Сервер звонков не ответил");
                    }

                });
            }

        });
    }

    public void fail(Session session, String message) {
        if (this.active != session) {
            return;
        }
        finish(session, true, CallHistory.Outcome.UNAVAILABLE);
        toast(message);
    }

    private CallHistory.Outcome remoteOutcome(Session session) {
        return session.connectedAt > 0 ? CallHistory.Outcome.COMPLETED : CallHistory.Outcome.MISSED;
    }

    private void finish(Session session, boolean notify) {
        if (session == null) {
            return;
        }
        CallHistory.Outcome outcome = (session.outgoing() && session.connectedAt == 0) ? CallHistory.Outcome.CANCELED : remoteOutcome(session);
        finish(session, notify, outcome);
    }

    private void finish(Session session, boolean notify, CallHistory.Outcome outcome) {
        String reason;
        if (session != this.active) {
            return;
        }
        this.active = null;
        stopRingtone(session);
        PulseSounds.stopLoop();
        if (session.connectedAt > 0) {
            PulseSounds.ended(this.activity);
        }
        if (this.permissionTarget == session) {
            this.permissionTarget = null;
        }
        if (notify) {
            switch (outcome) {
                case DECLINED:
                    reason = "declined";
                    break;
                case UNAVAILABLE:
                    reason = "unavailable";
                    break;
                default:
                    reason = null;
                    break;
            }
            request(session, "end", null, reason);
        }
        removeReturnBar(session);
        if (session.dialog != null) {
            if (this.activity.isFinishing() || this.activity.isDestroyed()) {
                session.dialog.dismiss();
            } else {
                // Короткий экран итога вместо мгновенного закрытия.
                String detail = null;
                String title;
                if (session.connectedAt > 0) {
                    long seconds = (SystemClock.elapsedRealtime() - session.connectedAt) / 1000;
                    title = "Звонок завершён";
                    detail = String.format(Locale.getDefault(), "%02d:%02d", seconds / 60, seconds % 60);
                } else if (outcome == CallHistory.Outcome.DECLINED) {
                    title = session.outgoing() ? "Звонок отклонён" : "Вы отклонили звонок";
                } else if (outcome == CallHistory.Outcome.CANCELED) {
                    title = session.outgoing() ? "Звонок отменён" : "Пропущенный звонок";
                } else if (outcome == CallHistory.Outcome.UNAVAILABLE) {
                    title = "Абонент недоступен";
                } else {
                    title = "Звонок завершён";
                }
                session.dialog.showEnded(title, detail);
            }
        }
        if (session.web != null) {
            session.web.removeJavascriptInterface("PulseCall");
            ViewParent parent = session.web.getParent();
            if (parent instanceof ViewGroup) {
                ViewGroup parent2 = (ViewGroup) parent;
                parent2.removeView(session.web);
            }
            session.web.destroy();
        }
        if (session.previousAudioMode >= 0) {
            AudioManager audio = (AudioManager) this.activity.getSystemService(AudioManager.class);
            try {
                if (android.os.Build.VERSION.SDK_INT >= 31) {
                    audio.clearCommunicationDevice();
                } else {
                    audio.setSpeakerphoneOn(false);
                }
            } catch (RuntimeException ignored) {
            }
            audio.setMode(session.previousAudioMode);
        }
        this.finished.accept(session.account, new CallHistory.Entry(session.peer, !session.outgoing(), outcome, session.startedAt));
    }

    private void stopRingtone(Session session) {
        if (session.ringtone != null) {
            session.ringtone.stop();
            session.ringtone = null;
        }
        if (session.vibrating) {
            session.vibrating = false;
            try {
                ((android.os.Vibrator) this.activity.getSystemService(android.content.Context.VIBRATOR_SERVICE)).cancel();
            } catch (RuntimeException ignored) {
            }
        }
    }

    /** Входящий звонок вибрирует (как обычный звонок), если телефон не в беззвучном режиме. */
    private void vibrate(Session session) {
        try {
            AudioManager audio = (AudioManager) this.activity.getSystemService(AudioManager.class);
            if (audio == null || audio.getRingerMode() == AudioManager.RINGER_MODE_SILENT) {
                return;
            }
            android.os.Vibrator vibrator = (android.os.Vibrator) this.activity.getSystemService(android.content.Context.VIBRATOR_SERVICE);
            if (vibrator == null || !vibrator.hasVibrator()) {
                return;
            }
            long[] pattern = {0L, 700L, 900L};
            vibrator.vibrate(android.os.VibrationEffect.createWaveform(pattern, 0));
            session.vibrating = true;
        } catch (RuntimeException ignored) {
        }
    }

    private void toast(String message) {
        Toast.makeText(this.activity, message, Toast.LENGTH_LONG).show();
    }
}
