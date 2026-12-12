package dev.dozyfj.pulsemessenger;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.ContactsContract;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.format.DateFormat;
import android.text.format.DateUtils;
import android.util.Base64;
import android.util.Patterns;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsetsController;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import androidx.core.content.FileProvider;
import dev.dozyfj.pulsemessenger.CallHistory;
import dev.dozyfj.pulsemessenger.ChatStore;
import dev.dozyfj.pulsemessenger.MainActivity;
import dev.dozyfj.pulsemessenger.PhoneHost;
import dev.dozyfj.pulsemessenger.PulseApi;
import dev.dozyfj.pulsemessenger.PulseCalls;
import dev.dozyfj.pulsemessenger.UpdateManager;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.SocketTimeoutException;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import java.util.function.ToLongFunction;
import javax.net.ssl.SSLException;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public final class MainActivity extends Activity {
    private static final int ACCOUNT_SETTINGS = 1;
    private static final int APP_SETTINGS = 0;
    private static final int CALLS = 7;
    private static final int CALLS_TAB = 6;
    private static final int CHANNELS_TAB = 2;
    private static final int CHATS = 0;
    private static final int CLIPS = 5;
    private static final int COMMUNITIES = 4;
    private static final int COMMUNITIES_TAB = 3;
    private static final int CONTACTS = 1;
    private static final int CONTACTS_TAB = 4;
    private static final int FEED = 6;
    private static final int FEED_CHAT_OFFSET = 1;
    private static final int FEED_TAB = 5;
    private static final int INSTALL_PERMISSION = 41;
    private static final int LEGACY_FEED_OR_NEWS = 3;
    private static final int MESSAGES_TAB = 0;
    private static final int PICK_PHONE_CONTACT = 43;
    private static final int PICK_PROFILE_PHOTO = 42;
    private static final int RECORD_VOICE_PERMISSION = 45;
    private static final int SERVER_SETTINGS = 2;
    private static final int SETTINGS = 2;
    private TextView alertsChoice;
    private int allChatsTab;
    private AlphabetRail alphabetRail;
    private TextView audioCallButton;
    private TextView authStatus;
    private int authenticationGeneration;
    private boolean awaitingInstallPermission;
    private HorizontalScrollView callFilterStrip;
    private CallHistory callHistory;
    private PulseCalls calls;
    private boolean canPullRefresh;
    private LinearLayout compose;
    private LinearLayout content;
    private Button createButton;
    private boolean dark;
    private TextView drawerClose;
    private TextView drawerTitle;
    private TextView eventsChoice;
    private boolean eventsSelected;
    private LinearLayout feedContent;
    private LinearLayout feedHeader;
    private boolean feedOpen;
    private FrameLayout feedOverlay;
    private LinearLayout feedPanel;
    private ScrollView feedScroll;
    private LinearLayout navigator;
    private int navServer;
    private int feedSection;
    private TextView headerAction;
    private TextView headerBack;
    private TextView headerTitle;
    private Button hostButton;
    private TextView hostText;
    private LinearLayout list;
    private boolean mainBodySwipe;
    private EditText messageInput;
    private boolean notificationDrawer;
    private SlidingTabs notificationTabs;
    private ImageView notificationsButton;
    private String peer;
    private PhoneHost phoneHost;
    private String photoProfileKey;
    private String photoField = "photo";
    private FrameLayout body;
    private boolean searchMode;
    private String searchQuery = "";
    private LinearLayout searchPanel;
    private EditText searchInput;
    private ImageView searchButton;
    private final Runnable searchRefresh = () -> {
        if (this.searchMode && this.peer == null) {
            showSearchResults();
            this.scroll.scrollTo(0, 0);
        }
    };
    private File playingFile;
    private SharedPreferences preferences;
    private TextView pullRefreshHint;
    private boolean pullingRefresh;
    private View pulseBrand;
    private ImageView settingsButton;
    private TextView brandText;
    private FrameLayout headerAvatar;
    private ImageView pageMenuButton;
    private FrameLayout shellRoot;
    private FrameLayout peerPanel; // правая панель профиля собеседника (свайп влево в чате)
    private boolean watchPeerPanel;
    private FrameLayout headerPeerAvatar;
    private String profileReturnPeer; // из какого чата открыли профиль — туда же вернёт «Назад»
    // Нижний док: 5 разделов. Контакты и архив — в меню-бургере,
    // уведомления и настройки — в шапке.
    // «Клипы» скрыты (страница 5 осталась в коде, вернём, когда будет сервер для видео).
    private static final int[] DOCK = {1 /* Чаты */, 3 /* Звонки */, 5 /* Сообщества */, 0 /* Профиль */};
    private TextView headerMenuButton;
    private LinearLayout headerBar;
    private HorizontalScrollView sideRailScroll;
    private LinearLayout sideRail;
    private HorizontalScrollView channelStrip;
    private LinearLayout channelRow;
    private SlidingTabs channelTabs;
    private TextView menuFab;
    private File recordingFile;
    private String requestedVoicePeer;
    private boolean resumed;
    private boolean revealOnRight;
    private String revealedChat;
    private ScrollView scroll;
    private boolean sectionArchive;
    private SlidingTabs settingsTabs;
    private Button shareHostButton;
    private TextView status;
    private ChatStore store;
    private float swipeX;
    private float swipeY;
    private String swipedChat;
    private int tabSwipeDistance;
    private boolean tabSwipeHandled;
    private Button updateButton;
    private TextView updateText;
    private UpdateManager updates;
    private Button useHostButton;
    private ImageView chatMenuButton; // «⋯» пилюлей в шапке чата → выпадающее меню опций
    private Button voiceButton;
    private MediaPlayer voicePlayer;
    private MediaRecorder voiceRecorder;
    // Запись голосового: панель с таймером и живой волной вместо поля ввода (как в Telegram).
    private LinearLayout recordPanel;
    private VoiceWaveView recordWave;
    private TextView recordTimer;
    private View recordDot;
    private Button sendButton;
    private long recordStarted;
    private android.animation.ObjectAnimator recordPulse;
    private final Runnable recordTick = new Runnable() {
        @Override
        public void run() {
            MediaRecorder recorder = MainActivity.this.voiceRecorder;
            if (recorder == null || MainActivity.this.recordWave == null) {
                return;
            }
            float level = 0f;
            try {
                // Громкость в логарифмической шкале, чтобы тихая речь тоже была видна.
                int amplitude = recorder.getMaxAmplitude();
                level = amplitude <= 0 ? 0f : (float) Math.max(0.0, Math.log10(amplitude / 120.0) / Math.log10(32767 / 120.0));
            } catch (RuntimeException ignored) {
            }
            MainActivity.this.recordWave.push(level);
            long elapsed = (System.currentTimeMillis() - MainActivity.this.recordStarted) / 1000;
            MainActivity.this.recordTimer.setText(String.format(java.util.Locale.ROOT, "%d:%02d / 0:15", elapsed / 60, elapsed % 60));
            MainActivity.this.recordDot.setAlpha((System.currentTimeMillis() / 500) % 2 == 0 ? 1f : 0.25f);
            MainActivity.this.handler.postDelayed(this, 70);
        }
    };
    private boolean waitingForRefresh;
    private boolean watchDrawerSwipe;
    private boolean watchTabSwipe;
    private static final int[] ALL_CHATS_ORDER = {5, 0, 3, 4, 6};
    private static final String[] ALL_CHATS_LABELS = {"Чаты", "Группы", "Каналы", "Сообщества", "Контакты", "Фид", "Звонки"};
    private static final String[] PROFILE_SECTIONS = {"Стена", "Фото", "Чаты", "Реки"};
    private static final int PROFILE_FEED = 0;
    private static final int PROFILE_ALBUM = 1;
    private static final int PROFILE_CHATS = 2;
    private static final int PROFILE_RECS = 3;
    // Вкладки внутри «Ленты» профиля.
    private static final int FEED_ALL = 0;
    private static final int FEED_FOLLOWING = 1;
    private static final int FEED_RECS = 2;
    private static final int FEED_LIKES = 3;
    private static final String[] FEED_TABS = {"Все", "Подписки", "Рекомендации", "Понравилось"};
    private int feedFilter = FEED_ALL;
    private static final int ALBUM_PICKER = 47;
    private static final String[] SETTINGS_TABS = {"Приложение", "Аккаунт", "Сервер"};
    private static final String[] SETTINGS_ICONS = {"⚙", "♙", "▤"};
    private int page = 6;
    private int chatFilter = 0;
    private int settingsTab = 0;
    private final TextView[] settingsChoices = new TextView[3];
    private String connectionStatus = "";
    private final TextView[] callFilterChoices = new TextView[CallFilter.values().length];
    private CallFilter callFilter = CallFilter.ALL;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final AtomicBoolean syncing = new AtomicBoolean();
    private final Runnable hidePullRefreshHint = () -> MainActivity.this.hidePullRefreshHintNow();
    private final Runnable hostListener = () -> MainActivity.this.refreshHostControls();
    private final UpdateManager.Listener updateListener = () -> MainActivity.this.onUpdateChanged();
    private final Runnable poll = new Runnable() {
        @Override
        public void run() {
            MainActivity.this.sync();
            MainActivity.this.refreshHostControls();
            MainActivity.this.updates.checkIfStale(120_000L); // OTA: раз в 2 минуты, чтобы не упереться в лимит GitHub API (60 запросов в час)
            MainActivity.this.handler.postDelayed(this, 6000L);
        }
    };

    // Фильтры звонков, которые видны пользователю (отклонённые и недоступные — только во «Всех»).
    // Одна пилюля «Все»: пропущенные, входящие и исходящие — разделами внутри (0.18.1).
    private static final CallFilter[] VISIBLE_CALL_FILTERS = {CallFilter.ALL};

    enum CallFilter {
        ALL("Все", "Звонков пока нет."),
        INCOMING("Входящие", "Входящих звонков пока нет."),
        OUTGOING("Исходящие", "Исходящих звонков пока нет."),
        MISSED("Пропущенные", "Пропущенных звонков пока нет."),
        DECLINED("Отклонённые", "Отклонённых звонков пока нет."),
        UNAVAILABLE("Недоступные", "Недоступных звонков пока нет.");

        final String empty;
        final String label;

        CallFilter(String label, String empty) {
            this.label = label;
            this.empty = empty;
        }

        boolean matches(CallHistory.Entry entry) {
            switch (this) {
                case ALL:
                    return true;
                case INCOMING:
                    return entry.incoming();
                case OUTGOING:
                    return !entry.incoming();
                case MISSED:
                    return entry.outcome() == CallHistory.Outcome.MISSED;
                case DECLINED:
                    return entry.outcome() == CallHistory.Outcome.DECLINED;
                case UNAVAILABLE:
                    return entry.outcome() == CallHistory.Outcome.UNAVAILABLE;
                default:
                    throw new IncompatibleClassChangeError();
            }
        }
    }

    public void hidePullRefreshHintNow() {
        this.pullRefreshHint.setVisibility(View.GONE);
    }

    @Override
    protected void onCreate(Bundle bundle) {
        this.preferences = getSharedPreferences("pulse", 0);
        this.dark = this.preferences.getBoolean("dark", false);
        setTheme(this.dark ? R.style.PulseDarkTheme : R.style.PulseTheme);
        super.onCreate(bundle);
        getWindow().setSoftInputMode(16);
        this.store = ChatStore.get(this);
        this.callHistory = new CallHistory(this.preferences);
        CallScreen.useTheme(palette().dark, pastel()); // экран звонка в цветах выбранной темы
        this.calls = new PulseCalls(this, () -> {
                PulseCalls.Account currentCallAccount;
                currentCallAccount = MainActivity.this.currentCallAccount();
                return currentCallAccount;
        }, obj -> {
                boolean isPeerBlocked;
                isPeerBlocked = MainActivity.this.isPeerBlocked((String) obj);
                return isPeerBlocked;
        }, (obj, obj2) -> MainActivity.this.recordCall((PulseCalls.Account) obj, (CallHistory.Entry) obj2), obj -> {
                Bitmap peerAvatar;
                peerAvatar = MainActivity.this.peerAvatar((String) obj);
                return peerAvatar;
        });
        // Полоска свёрнутого звонка — сразу под шапкой, сдвигает содержимое вниз (как в Telegram).
        this.calls.setBarHost(bar -> {
            if (this.headerBar != null && this.headerBar.getParent() instanceof LinearLayout) {
                LinearLayout shell = (LinearLayout) this.headerBar.getParent();
                shell.addView(bar, shell.indexOfChild(this.headerBar) + 1, new LinearLayout.LayoutParams(-1, dp(40.0f)));
            }
        });
        // Кнопка «Чат» на экране звонка: экран сворачивается, открывается переписка, звонок продолжается.
        this.calls.setOpenChat(name -> {
            this.page = 0;
            this.openProfile = null;
            this.friendsOpen = false;
            this.peer = name;
            render();
        });
        this.updates = UpdateManager.get(this);
        this.phoneHost = PhoneHost.get(this);
        migrateToCloudServer();
        if (bundle != null) {
            boolean z = true;
            this.feedSection = bundle.getInt("feedSection", PROFILE_FEED);
            if (this.feedSection < 0 || this.feedSection >= PROFILE_SECTIONS.length || this.feedSection == PROFILE_CHATS || this.feedSection == PROFILE_ALBUM) {
                this.feedSection = PROFILE_FEED;
            }
            this.page = bundle.getInt("page", this.page);
            if (this.page == 5) {
                this.page = 0; // клипов больше нет (удалены в 0.18.0)
            }
            this.sectionArchive = bundle.getBoolean("sectionArchive");
            int i = bundle.getInt("callFilter");
            if (i >= 0 && i < this.callFilterChoices.length) {
                this.callFilter = CallFilter.values()[i];
            }
            if (this.callFilter == CallFilter.DECLINED || this.callFilter == CallFilter.UNAVAILABLE) {
                this.callFilter = CallFilter.ALL;
            }
            this.chatFilter = bundle.getInt("chatFilter", 0);
            if (this.chatFilter != 2) {
                this.chatFilter = 0;
            }
            this.allChatsTab = bundle.getInt("allChatsTab", bundle.getBoolean("groupsSelected") ? 1 : 0);
            if (this.allChatsTab == 2) {
                this.allChatsTab = 0; // каналов больше нет — только сообщества
            }
            if (this.page == 0 && this.allChatsTab == 3 && this.chatFilter == 0) {
                this.page = 4;
            }
            if (this.allChatsTab < 0 || this.allChatsTab >= 3 || this.allChatsTab == 1) {
                this.allChatsTab = 0;
            }
            this.settingsTab = bundle.getInt("settingsTab", 0);
            if (this.settingsTab < 0 || this.settingsTab > 2) {
                this.settingsTab = 0;
            }
            this.peer = bundle.getString("peer");
            this.awaitingInstallPermission = bundle.getBoolean("awaitingInstallPermission", false);
            this.photoProfileKey = bundle.getString("photoProfileKey");
            this.photoField = bundle.getString("photoField", "photo");
            boolean legacyFeedPage = this.page == 3 && !bundle.containsKey("feedOpen");
            if (!bundle.getBoolean("feedOpen") && !legacyFeedPage) {
                z = false;
            }
            this.feedOpen = z;
            this.notificationDrawer = bundle.getBoolean("notificationDrawer");
            this.eventsSelected = bundle.getBoolean("eventsSelected");
            if (this.page < 0 || this.page == 3 || this.page > 7) {
                this.page = 0;
            }
            if (this.chatFilter < 0 || this.chatFilter > 2) {
                this.chatFilter = 0;
            }
        }
        buildShell();
        render();
        if (this.feedOpen) {
            showDrawer(this.notificationDrawer, false);
        }
    }

    public PulseCalls.Account currentCallAccount() {
        if (onlineAccount()) {
            return new PulseCalls.Account(this.preferences.getString("server", ""), this.preferences.getString("token", ""), user());
        }
        return null;
    }

    public boolean isPeerBlocked(String name) {
        return this.store.isBlocked(owner(), name);
    }

    public void recordCall(PulseCalls.Account account, CallHistory.Entry entry) {
        String historyOwner = account.server() + "|" + account.username();
        this.callHistory.add(historyOwner, entry);
        if (!this.resumed || this.page != 7 || !historyOwner.equals(owner())) {
            return;
        }
        showCallHistory();
    }

    public Bitmap peerAvatar(String name) {
        return loadProfilePhoto(chatAvatarKey(name));
    }

    @Override
    protected void onResume() {
        super.onResume();
        this.resumed = true;
        this.calls.resume();
        if (this.peer != null) {
            refreshMessages();
        }
        this.handler.post(this.poll);
        this.updates.bind(this.updateListener);
        this.phoneHost.bind(this.hostListener);
        this.updates.checkIfNeeded();
        ChatWatchService.appVisible = true;
        ChatWatchService.startIfWanted(this); // уведомления в фоне, когда приложение закрыто
        if (this.peer != null) {
            ChatWatchService.clear(this, this.peer);
        }
        // Android 13+: разрешение на уведомления спрашиваем один раз.
        if (Build.VERSION.SDK_INT >= 33 && onlineAccount() && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0
                && !this.preferences.getBoolean("askedNotify", false)) {
            this.preferences.edit().putBoolean("askedNotify", true).apply();
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 74);
        }
        openPeerFromIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        openPeerFromIntent(intent);
    }

    /** Нажатие на уведомление о сообщении — открыть этот чат. */
    private void openPeerFromIntent(Intent intent) {
        String target = intent == null ? null : intent.getStringExtra(ChatWatchService.EXTRA_PEER);
        if (target == null || target.isEmpty()) {
            return;
        }
        intent.removeExtra(ChatWatchService.EXTRA_PEER);
        this.page = 0;
        this.openProfile = null;
        this.friendsOpen = false;
        this.peer = target;
        ChatWatchService.clear(this, target);
        render();
    }

    @Override
    protected void onPause() {
        ChatWatchService.appVisible = false;
        this.calls.pause();
        finishVoiceRecording(false);
        stopVoicePlayback();
        this.resumed = false;
        this.handler.removeCallbacks(this.poll);
        this.updates.unbind(this.updateListener);
        this.phoneHost.unbind(this.hostListener);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        this.calls.destroy();
        this.handler.removeCallbacksAndMessages(null);
        this.worker.shutdown();
        super.onDestroy();
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        state.putString("photoProfileKey", this.photoProfileKey);
        state.putString("photoField", this.photoField);
        state.putInt("allChatsTab", this.allChatsTab);
        state.putBoolean("sectionArchive", this.sectionArchive);
        state.putInt("callFilter", this.callFilter.ordinal());
        state.putBoolean("feedOpen", this.feedOpen);
        state.putBoolean("notificationDrawer", this.notificationDrawer);
        state.putBoolean("eventsSelected", this.eventsSelected);
        state.putInt("settingsTab", this.settingsTab);
        state.putInt("feedSection", this.feedSection);
        state.putInt("page", this.page);
        state.putInt("chatFilter", this.chatFilter);
        state.putString("peer", this.peer);
        state.putBoolean("awaitingInstallPermission", this.awaitingInstallPermission);
        super.onSaveInstanceState(state);
    }

    /** Профиль собеседника из шапки чата; «Назад» вернёт в этот же чат. */
    private void openPeerProfile() {
        if (this.peer == null) {
            return;
        }
        String name = this.peer;
        this.profileReturnPeer = name;
        showUserProfile(name);
    }

    @Override
    public void onBackPressed() {
        if (this.authGate != null) {
            super.onBackPressed(); // на экране входа «Назад» просто сворачивает приложение
            return;
        }
        if (this.peerPanel != null) {
            closePeerPanel();
            return;
        }
        if (this.selectMode && this.peer != null) {
            exitSelection();
            return;
        }
        if (!this.feedOpen && this.peer == null && this.page == 4 && this.openedCommunity != null && this.openedChannel != null) {
            this.openedChannel = null;
            render();
            return;
        }
        if (!this.feedOpen && this.peer == null && this.page == 4 && this.openedCommunity != null) {
            this.openedCommunity = null;
            render();
            return;
        }
        if (!this.feedOpen && this.peer == null && (this.openProfile != null || this.friendsOpen)) {
            this.openProfile = null;
            this.friendsOpen = false;
            if (this.profileReturnPeer != null) {
                this.peer = this.profileReturnPeer;
                this.profileReturnPeer = null;
                this.page = 0;
            }
            render();
            return;
        }
        if (this.searchMode && !this.feedOpen) {
            closeSearch();
            return;
        }
        if (!this.feedOpen) {
            if (this.peer == null) {
                if (!this.sectionArchive) {
                    if (this.page == 0) {
                        if (this.chatFilter != 2) {
                            if (!isMainSectionOpen() || this.allChatsTab == 0) {
                                super.onBackPressed();
                                return;
                            } else {
                                selectAllChatsTab(0);
                                return;
                            }
                        }
                        selectHeaderFilter(0);
                        return;
                    }
                    showMainMessages();
                    return;
                }
                setSectionArchive(false);
                return;
            }
            this.peer = null;
            this.page = 0;
            render();
            return;
        }
        hideFeedDrawer();
    }

    // ---- Экран входа/регистрации: без аккаунта на сервере приложение дальше не пускает ----
    private FrameLayout authGate;
    private TextView gateStatus;
    private boolean gateRegister = true;

    private void syncAuthGate() {
        if (this.shellRoot == null) {
            return;
        }
        if (!onlineAccount() && this.authGate == null) {
            showAuthGate();
        } else if (onlineAccount() && this.authGate != null) {
            final FrameLayout gate = this.authGate;
            this.authGate = null;
            this.gateStatus = null;
            gate.animate().alpha(0f).setDuration(220L).withEndAction(() -> {
                if (gate.getParent() instanceof FrameLayout) {
                    ((FrameLayout) gate.getParent()).removeView(gate);
                }
            }).start();
        }
    }

    private void showAuthGate() {
        final FrameLayout gate = new FrameLayout(this);
        gate.setClickable(true);
        gate.setFocusable(true);
        gate.setElevation(dp(40.0f));
        gate.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{primaryContainer(), Palette.mix(primaryContainer(), surfaceColor(), 0.6f), surfaceColor()}));
        ScrollView scroller = new ScrollView(this);
        scroller.setFillViewport(true);
        gate.addView(scroller, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout page = column();
        page.setGravity(Gravity.CENTER_HORIZONTAL);
        page.setPadding(dp(24.0f), dp(56.0f), dp(24.0f), dp(28.0f));
        scroller.addView(page, new FrameLayout.LayoutParams(-1, -2));
        // Знак chatPuls: круг акцента с пульсом.
        FrameLayout mark = new FrameLayout(this);
        mark.setBackground(surface(accent(), 40, 0));
        mark.setElevation(dp(6.0f));
        ImageView pulse = new ImageView(this);
        pulse.setImageResource(R.drawable.ic_pulse_mark);
        pulse.setImageTintList(ColorStateList.valueOf(onAccent() == 0xFFFFFFFF ? 0xFFFFFFFF : onAccent()));
        mark.addView(pulse, new FrameLayout.LayoutParams(dp(44.0f), dp(44.0f), Gravity.CENTER));
        page.addView(mark, new LinearLayout.LayoutParams(dp(88.0f), dp(88.0f)));
        mark.setScaleX(0.6f);
        mark.setScaleY(0.6f);
        mark.setAlpha(0f);
        mark.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(420L).setInterpolator(new android.view.animation.OvershootInterpolator(1.6f)).start();
        TextView brand = text("chatPuls", 34, ink(), true);
        brand.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC));
        brand.setPadding(0, dp(16.0f), 0, 0);
        page.addView(brand);
        TextView tagline = text("Мессенджер со сквозным шифрованием.\nЧаты, звонки и сообщества — через мобильный интернет и Wi-Fi.", 14, muted(), false);
        tagline.setGravity(Gravity.CENTER);
        tagline.setPadding(0, dp(6.0f), 0, dp(26.0f));
        page.addView(tagline);
        // Карточка формы.
        LinearLayout card = column();
        card.setPadding(dp(18.0f), dp(16.0f), dp(18.0f), dp(18.0f));
        card.setBackground(surface(containerLow(), 28, 0));
        card.setElevation(dp(2.0f));
        page.addView(card, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout modes = new LinearLayout(this);
        modes.setPadding(dp(4.0f), dp(4.0f), dp(4.0f), dp(4.0f));
        modes.setBackground(surface(containerHigh(), 22, 0));
        final TextView registerTab = text("Регистрация", 15, ink(), true);
        final TextView loginTab = text("Вход", 15, ink(), true);
        for (TextView tab : new TextView[]{registerTab, loginTab}) {
            tab.setGravity(Gravity.CENTER);
            modes.addView(tab, new LinearLayout.LayoutParams(0, dp(40.0f), 1.0f));
        }
        card.addView(modes, new LinearLayout.LayoutParams(-1, -2));
        final EditText server = field("Адрес сервера", 17);
        String draft = this.preferences.getString("serverDraft", "");
        server.setText(draft.startsWith("https://") ? draft : DEFAULT_SERVER);
        server.setVisibility(View.GONE);
        card.addView(server);
        final EditText username = field("chatId — латиница, цифры, _", 524289);
        username.setFilters(new InputFilter[]{new InputFilter.LengthFilter(32)});
        LinearLayout.LayoutParams fieldParams = new LinearLayout.LayoutParams(-1, -2);
        fieldParams.topMargin = dp(14.0f);
        card.addView(username, fieldParams);
        final EditText password = field("Пароль — минимум 10 символов", 129);
        password.setFilters(new InputFilter[]{new InputFilter.LengthFilter(128)});
        card.addView(password, new LinearLayout.LayoutParams(-1, -2));
        final EditText repeat = field("Повторите пароль", 129);
        repeat.setFilters(new InputFilter[]{new InputFilter.LengthFilter(128)});
        card.addView(repeat, new LinearLayout.LayoutParams(-1, -2));
        final Button go = button("Создать аккаунт", true);
        LinearLayout.LayoutParams goParams = new LinearLayout.LayoutParams(-1, dp(52.0f));
        goParams.topMargin = dp(14.0f);
        card.addView(go, goParams);
        final Button hidden = new Button(this); // второй кнопкой authenticate() блокирует повторные нажатия
        this.gateStatus = text("", 13, muted(), false);
        this.gateStatus.setGravity(Gravity.CENTER);
        this.gateStatus.setPadding(0, dp(10.0f), 0, 0);
        this.gateStatus.setAccessibilityLiveRegion(1);
        this.gateStatus.setVisibility(View.INVISIBLE);
        card.addView(this.gateStatus, new LinearLayout.LayoutParams(-1, -2));
        final Runnable applyMode = () -> {
            boolean reg = this.gateRegister;
            registerTab.setTextColor(reg ? onAccent() : muted());
            registerTab.setBackground(reg ? accentPill(18) : null);
            loginTab.setTextColor(!reg ? onAccent() : muted());
            loginTab.setBackground(!reg ? accentPill(18) : null);
            repeat.setVisibility(reg ? View.VISIBLE : View.GONE);
            go.setText(reg ? "Создать аккаунт" : "Войти");
            this.connectionStatus = "";
            updateStatus();
        };
        registerTab.setOnClickListener(v -> {
            this.gateRegister = true;
            applyMode.run();
        });
        loginTab.setOnClickListener(v -> {
            this.gateRegister = false;
            applyMode.run();
        });
        applyMode.run();
        go.setOnClickListener(v -> {
            if (this.gateRegister && !password.getText().toString().equals(repeat.getText().toString())) {
                repeat.setError("Пароли не совпадают");
                return;
            }
            authenticate(server, username, password, this.gateRegister, go, hidden);
        });
        TextView serverLine = text("Сервер: " + server.getText().toString().replace("https://", "") + " · изменить", 12, muted(), false);
        serverLine.setGravity(Gravity.CENTER);
        serverLine.setPadding(0, dp(18.0f), 0, 0);
        serverLine.setOnClickListener(v -> {
            server.setVisibility(server.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
            if (server.getVisibility() == View.VISIBLE) {
                server.requestFocus();
            }
        });
        page.addView(serverLine);
        TextView privacy = text("Сообщения шифруются на телефоне — сервер их не читает.", 12, muted(), false);
        privacy.setGravity(Gravity.CENTER);
        privacy.setPadding(0, dp(6.0f), 0, 0);
        page.addView(privacy);
        this.authGate = gate;
        this.shellRoot.addView(gate, new FrameLayout.LayoutParams(-1, -1));
        gate.setAlpha(0f);
        gate.animate().alpha(1f).setDuration(200L).start();
    }

    private boolean onlineAccount() {
        return !this.preferences.getString("token", "").isEmpty();
    }

    private String user() {
        return onlineAccount() ? this.preferences.getString("user", "") : "я";
    }

    private String owner() {
        return onlineAccount() ? this.preferences.getString("server", "") + "|" + user() : "local";
    }

    public int dp(float value) {
        return Math.round(getResources().getDisplayMetrics().density * value);
    }

    // ---- Темы: палитры Material 3 (светлая и тёмная у каждой). «Океан» — основная, как раньше. ----
    // Порядок цветов: accent, onAccent, accentPill, primaryContainer, onPrimaryContainer, secondaryContainer,
    // surface, containerLow, container, containerHigh, outline, ink, muted.
    private static final int GROUP_MAIN = 0;
    private static final int GROUP_COLORS = 1;
    private static final int GROUP_AOS = 2;
    private static final int GROUP_FLAT = 3;
    private static final String[] GROUP_NAMES = {"Основная", "Палитры", "AOS", "Плоские цвета"};

    private static final class Palette {
        final String key;
        final String name;
        final boolean main;
        final int group;
        final int[] light;
        final int[] dark;
        /** Цвета сцены для градиентного фона чата (день и ночь, по 4); null — фон обычный. */
        int[] sceneDay;
        int[] sceneNight;

        Palette(String key, String name, boolean main, int[] light, int[] dark) {
            this(key, name, main ? GROUP_MAIN : GROUP_COLORS, light, dark);
        }

        Palette(String key, String name, int group, int[] light, int[] dark) {
            this.key = key;
            this.name = name;
            this.group = group;
            this.main = group == GROUP_MAIN;
            this.light = light;
            this.dark = dark;
        }

        /** Палитра из одного цвета (как стили AOS): все 13 тонов выводятся из акцента. */
        static Palette seed(String key, String name, int group, int accentLight, int accentDark, int[] day, int[] night) {
            Palette p = new Palette(key, name, group, seedLight(accentLight), seedDark(accentDark));
            p.sceneDay = day;
            p.sceneNight = night;
            return p;
        }

        static int mix(int a, int b, float t) {
            int ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
            int br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
            return 0xFF000000 | (Math.round(ar + (br - ar) * t) << 16) | (Math.round(ag + (bg - ag) * t) << 8) | Math.round(ab + (bb - ab) * t);
        }

        static int[] seedLight(int a) {
            int w = 0xFFFFFFFF;
            int k = 0xFF000000;
            return new int[]{a, mix(a, k, 0.72f), mix(a, w, 0.68f), mix(a, w, 0.78f), mix(a, k, 0.72f), mix(mix(a, 0xFF9E9E9E, 0.5f), w, 0.78f),
                    mix(a, w, 0.97f), mix(a, w, 0.95f), mix(a, w, 0.925f), mix(a, w, 0.895f), mix(0xFFC6C6C6, a, 0.14f), mix(0xFF1A1A1A, a, 0.08f), mix(0xFF474747, a, 0.12f)};
        }

        static int[] seedDark(int a) {
            int w = 0xFFFFFFFF;
            int k = 0xFF000000;
            int bright = mix(a, w, 0.25f);
            return new int[]{bright, mix(a, k, 0.72f), mix(a, w, 0.42f), mix(a, k, 0.52f), mix(a, w, 0.80f), mix(mix(a, 0xFF808080, 0.5f), k, 0.60f),
                    mix(0xFF111111, a, 0.05f), mix(0xFF181818, a, 0.06f), mix(0xFF1D1D1D, a, 0.07f), mix(0xFF272727, a, 0.08f), mix(0xFF454545, a, 0.10f), mix(0xFFE6E6E6, a, 0.06f), mix(0xFFC4C4C4, a, 0.08f)};
        }
    }

    private static int[] sc(int a, int b, int c, int d) {
        return new int[]{a, b, c, d};
    }

    private static final Palette[] PALETTES = {
            new Palette("ocean", "Океан", true,
                    new int[]{0xFF2E6DA8, 0xFF0B3556, 0xFFC4DFFA, 0xFFCFE5FF, 0xFF001D35, 0xFFD3E4F8, 0xFFF7F9FF, 0xFFF1F4FA, 0xFFEBEEF4, 0xFFE5E8EE, 0xFFC1C7CE, 0xFF181C20, 0xFF41474D},
                    new int[]{0xFF9CCAFF, 0xFF003258, 0xFFA9D1FF, 0xFF00497D, 0xFFCFE5FF, 0xFF2B4A66, 0xFF101418, 0xFF181C20, 0xFF1C2024, 0xFF262A2F, 0xFF41474D, 0xFFE0E2E8, 0xFFC1C7CE}),
            new Palette("lime", "Салатовый", false,
                    new int[]{0xFF4C6A00, 0xFF1B2B00, 0xFFCBEF8F, 0xFFCDF28C, 0xFF141F00, 0xFFDCE7C8, 0xFFF9FAEF, 0xFFF3F5E8, 0xFFEDEFE3, 0xFFE7E9DD, 0xFFC5C8B9, 0xFF1A1C16, 0xFF45483C},
                    new int[]{0xFFB1D46F, 0xFF1D3300, 0xFFB9E07E, 0xFF374F00, 0xFFCDF28C, 0xFF3F4A31, 0xFF12140E, 0xFF1A1C16, 0xFF1E201A, 0xFF282B23, 0xFF45483C, 0xFFE3E3D8, 0xFFC5C8B9}),
            new Palette("emerald", "Изумрудный", false,
                    new int[]{0xFF006C4C, 0xFF002116, 0xFFA7F2CC, 0xFF89F8C7, 0xFF002114, 0xFFCFE9DB, 0xFFF5FBF5, 0xFFEFF5EF, 0xFFE9EFE9, 0xFFE3EAE4, 0xFFBFC9C2, 0xFF171D1A, 0xFF404943},
                    new int[]{0xFF6CDBAC, 0xFF003826, 0xFF7EE5B8, 0xFF005138, 0xFF89F8C7, 0xFF334B3F, 0xFF0F1512, 0xFF171D1A, 0xFF1B211E, 0xFF252B28, 0xFF404943, 0xFFDEE4DF, 0xFFBFC9C2}),
            new Palette("red", "Красный", false,
                    new int[]{0xFFB3261E, 0xFF410E0B, 0xFFFFD0CA, 0xFFFFDAD6, 0xFF410002, 0xFFF7DCD8, 0xFFFFF8F7, 0xFFFCF0EE, 0xFFF6EAE8, 0xFFF0E4E2, 0xFFD8C2BE, 0xFF231918, 0xFF534341},
                    new int[]{0xFFFFB4AB, 0xFF690005, 0xFFFFBDB4, 0xFF93000A, 0xFFFFDAD6, 0xFF5D3F3B, 0xFF1A1110, 0xFF231918, 0xFF271D1C, 0xFF322826, 0xFF534341, 0xFFF1DEDC, 0xFFD8C2BE}),
            new Palette("orange", "Апельсин", false,
                    new int[]{0xFFF57C00, 0xFF3A1A00, 0xFFFFD3A8, 0xFFFFDCC0, 0xFF3A1A00, 0xFFFFE4CC, 0xFFFFF8F6, 0xFFFCF1ED, 0xFFF6EBE7, 0xFFF0E5E1, 0xFFD8C2B9, 0xFF221A16, 0xFF53443D},
                    new int[]{0xFFFFA64D, 0xFF4A2400, 0xFFFFB870, 0xFF7A3D00, 0xFFFFDCC0, 0xFF5C4430, 0xFF1A120E, 0xFF221A16, 0xFF271E1A, 0xFF322824, 0xFF53443D, 0xFFF0DFD8, 0xFFD8C2B9}),
            new Palette("lavender", "Лаванда", false,
                    new int[]{0xFF6750A4, 0xFF2A1B57, 0xFFDCD0FB, 0xFFE9DDFF, 0xFF22005D, 0xFFE8DEF8, 0xFFFDF7FF, 0xFFF7F2FA, 0xFFF1ECF4, 0xFFEBE6EE, 0xFFCAC4D0, 0xFF1D1B20, 0xFF49454F},
                    new int[]{0xFFCFBCFF, 0xFF381E72, 0xFFD5C6FF, 0xFF4F378A, 0xFFE9DDFF, 0xFF4A4458, 0xFF141218, 0xFF1D1B20, 0xFF211F26, 0xFF2B2930, 0xFF49454F, 0xFFE6E0E9, 0xFFCAC4D0}),
            new Palette("sakura", "Сакура", false,
                    new int[]{0xFF984061, 0xFF3E0021, 0xFFFFD0DE, 0xFFFFD9E2, 0xFF3E001D, 0xFFF9DCE3, 0xFFFFF8F8, 0xFFFAF1F3, 0xFFF4EBED, 0xFFEEE5E8, 0xFFD5C2C6, 0xFF22191C, 0xFF514347},
                    new int[]{0xFFFFB0C8, 0xFF5E1133, 0xFFFFBED1, 0xFF7B2949, 0xFFFFD9E2, 0xFF5A3F47, 0xFF191113, 0xFF22191C, 0xFF261D20, 0xFF31282A, 0xFF514347, 0xFFEFDFE1, 0xFFD5C2C6}),
            new Palette("amber", "Янтарь", false,
                    new int[]{0xFF8B5000, 0xFF2D1600, 0xFFFFD9AE, 0xFFFFDCBE, 0xFF2C1600, 0xFFF4DFCB, 0xFFFFF8F4, 0xFFFAF2EC, 0xFFF4ECE6, 0xFFEEE6E0, 0xFFD5C3B5, 0xFF201B16, 0xFF51453A},
                    new int[]{0xFFFFB870, 0xFF4A2800, 0xFFFFC48A, 0xFF693C00, 0xFFFFDCBE, 0xFF56442F, 0xFF18120D, 0xFF201B16, 0xFF241F1A, 0xFF2F2924, 0xFF51453A, 0xFFECE0D8, 0xFFD5C3B5}),
            // ---- Стили из AOS-лаунчера: акцент день/ночь + цвета сцены (верх, низ, свечение, акцент) для фона чата. ----
            Palette.seed("aos_aurora", "Aurora", GROUP_AOS, 0xFF6D4AE0, 0xFF8B7CF6, sc(0xFFE9E4FF, 0xFFD6CCFF, 0xFFB8F0E0, 0xFF8B7CF6), sc(0xFF0B0A2A, 0xFF1A1250, 0xFF1F7A6A, 0xFF6D4AE0)),
            Palette.seed("aos_twilight", "Twilight", GROUP_AOS, 0xFF8A4FD8, 0xFFB58CFF, sc(0xFFE6D8FF, 0xFFFFD9F0, 0xFFE0B0FF, 0xFFB58CFF), sc(0xFF120A2E, 0xFF6A3A8A, 0xFF4A2C72, 0xFF8A4FD8)),
            Palette.seed("aos_synth", "Synthwave", GROUP_AOS, 0xFFE0298F, 0xFFFF4FB0, sc(0xFFFFE9D6, 0xFFFFC9C9, 0xFFE3B5FF, 0xFFFF4FB0), sc(0xFF1A0840, 0xFF12002E, 0xFF8A2C8F, 0xFFE0298F)),
            Palette.seed("aos_neon", "Neon City", GROUP_AOS, 0xFFD63AF0, 0xFFFF6AF5, sc(0xFFF6E6FF, 0xFFE1C8FF, 0xFFC8A6FF, 0xFFFF6AF5), sc(0xFF12082B, 0xFF0A0620, 0xFF7A2C9E, 0xFFD63AF0)),
            Palette.seed("aos_matrix", "Matrix", GROUP_AOS, 0xFF12A24A, 0xFF2BFF7A, sc(0xFFEAF8EC, 0xFFCDEBD0, 0xFFA8D8AE, 0xFF2BFF7A), sc(0xFF02130A, 0xFF000A04, 0xFF0E6A32, 0xFF12A24A)),
            Palette.seed("aos_winter", "Winter", GROUP_AOS, 0xFF3B82C4, 0xFF7CC0F2, sc(0xFFEAF4FF, 0xFFCFE5FA, 0xFFA9CCEE, 0xFF7CC0F2), sc(0xFF0B1A2C, 0xFF07121F, 0xFF2C5F8A, 0xFF3B82C4)),
            Palette.seed("aos_glacier", "Glacier", GROUP_AOS, 0xFF1AA6C8, 0xFF4FD8F5, sc(0xFFE3FBFF, 0xFFB5EEF8, 0xFF9AF0FF, 0xFF4FD8F5), sc(0xFF04141F, 0xFF14506A, 0xFF1E6A86, 0xFF1AA6C8)),
            Palette.seed("aos_dawn", "Dawn", GROUP_AOS, 0xFFE0688A, 0xFFFF9AB5, sc(0xFFBFE3FF, 0xFFFFD3B0, 0xFFFFE9A8, 0xFFFF9AB5), sc(0xFF1B1440, 0xFFE0728A, 0xFFFFA56B, 0xFFE0688A)),
            Palette.seed("aos_sunrise", "Sunrise", GROUP_AOS, 0xFFD6336C, 0xFFFF6FA0, sc(0xFFFFE9E0, 0xFFFFD3B8, 0xFFF7A0B8, 0xFFFF6FA0), sc(0xFF1B0F2E, 0xFF150B2B, 0xFF7A2B6B, 0xFFD6336C)),
            Palette.seed("aos_desert", "Desert", GROUP_AOS, 0xFFD9822B, 0xFFFFA84D, sc(0xFFFFF1C9, 0xFFFAD08F, 0xFFF6B26B, 0xFFFFA84D), sc(0xFF0C0A24, 0xFF2A1038, 0xFF6A2E4F, 0xFFD9822B)),
            Palette.seed("aos_ember", "Ember", GROUP_AOS, 0xFFE0592A, 0xFFFF8A5C, sc(0xFFFFE9DD, 0xFFFFD1BA, 0xFFFFB08A, 0xFFFF8A5C), sc(0xFF2A1410, 0xFF1A0C0A, 0xFF8A3B1F, 0xFFE0592A)),
            Palette.seed("aos_volcano", "Volcano", GROUP_AOS, 0xFFE0592A, 0xFFFF8A5C, sc(0xFFFFD9B8, 0xFFFF9A5C, 0xFFFF8A3D, 0xFFE0592A), sc(0xFF220808, 0xFF7A2410, 0xFF4A1810, 0xFFFF8A5C)),
            Palette.seed("aos_forest", "Forest", GROUP_AOS, 0xFF1E9E6A, 0xFF3DDC97, sc(0xFFE3F6EC, 0xFFC5EBD6, 0xFF8FDDB5, 0xFF3DDC97), sc(0xFF0C1F18, 0xFF07120E, 0xFF1B7A55, 0xFF1E9E6A)),
            Palette.seed("aos_galaxy", "Galaxy", GROUP_AOS, 0xFF6D5BFF, 0xFF9A8CFF, sc(0xFFEDEBFF, 0xFFD3CEFF, 0xFFB0A8F5, 0xFF9A8CFF), sc(0xFF0B0A1F, 0xFF05050F, 0xFF41358F, 0xFF6D5BFF)),
            Palette.seed("aos_hornet", "Black & Yellow", GROUP_AOS, 0xFFC99700, 0xFFFFC400, sc(0xFFFFF7CC, 0xFFFFE680, 0xFFFFD83D, 0xFFFFC400), sc(0xFF0B0B0B, 0xFF050505, 0xFF6B5200, 0xFFE0A800)),
            Palette.seed("aos_graphite", "Graphite", GROUP_AOS, 0xFF4B5563, 0xFF9CA3AF, sc(0xFFEEF0F2, 0xFFD5D9DD, 0xFFB8BEC6, 0xFF9CA3AF), sc(0xFF121417, 0xFF0B0D0F, 0xFF3A4048, 0xFF4B5563)),
            // ---- Плоские цвета ----
            Palette.seed("flat_orange", "Оранжевый", GROUP_FLAT, 0xFFFB8C00, 0xFFFFA733, null, null),
            Palette.seed("flat_red", "Красный", GROUP_FLAT, 0xFFE53935, 0xFFFF5C58, null, null),
            Palette.seed("flat_yellow", "Жёлтый", GROUP_FLAT, 0xFFC79A00, 0xFFFFD21F, null, null),
            Palette.seed("flat_green", "Зелёный", GROUP_FLAT, 0xFF2E9E48, 0xFF4FD66E, null, null),
            Palette.seed("flat_blue", "Синий", GROUP_FLAT, 0xFF1E6FE0, 0xFF4D93FF, null, null),
            Palette.seed("flat_pink", "Розовый", GROUP_FLAT, 0xFFE0306E, 0xFFFF5C94, null, null),
            Palette.seed("flat_black", "Чёрный", GROUP_FLAT, 0xFF4B5563, 0xFF9CA3AF, null, null),
    };

    // ---- «Как в AOS»: тема берётся из лаунчера AOS (content://org.anthezis.ahome.theme/current). ----
    private static final String AOS_LIVE = "aos_live";
    private static final android.net.Uri AOS_THEME = android.net.Uri.parse("content://org.anthezis.ahome.theme/current");
    private Palette aosLive;
    private boolean aosLiveRead;

    /** Палитра из текущей темы AOS: акцент лаунчера + 4 цвета его сцены. null — AOS не установлен. */
    private Palette aosLivePalette() {
        if (this.aosLiveRead) {
            return this.aosLive;
        }
        this.aosLiveRead = true;
        android.database.Cursor c = null;
        try {
            c = getContentResolver().query(AOS_THEME, null, null, null, null);
            if (c != null && c.moveToFirst()) {
                int accent = c.getInt(c.getColumnIndexOrThrow("accent"));
                int[] scene = new int[4];
                for (int i = 0; i < 4; i++) {
                    scene[i] = c.getInt(c.getColumnIndexOrThrow("scene" + (i + 1)));
                }
                boolean anyScene = false;
                for (int color : scene) {
                    anyScene |= color != 0;
                }
                accent |= 0xFF000000;
                int[] colors = anyScene ? scene : null;
                if (colors != null) {
                    for (int i = 0; i < 4; i++) {
                        colors[i] |= 0xFF000000;
                    }
                }
                this.aosLive = Palette.seed(AOS_LIVE, "Как в AOS", GROUP_AOS, accent, accent, colors, colors);
            }
        } catch (Exception ignored) {
            this.aosLive = null;
        } finally {
            if (c != null) {
                c.close();
            }
        }
        return this.aosLive;
    }

    /** Мягкий градиент из цветов сцены под переписку; null — у темы нет сцены. */
    private Drawable chatSceneBackground() {
        Palette p = palette();
        int[] scene = this.dark ? p.sceneNight : p.sceneDay;
        if (scene == null) {
            return null;
        }
        int base = tone(6);
        float keep = this.dark ? 0.62f : 0.55f; // сцена притушена к фону, чтобы пузыри и текст читались
        int[] colors = new int[4];
        for (int i = 0; i < 4; i++) {
            colors[i] = Palette.mix(scene[i], base, keep);
        }
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, colors);
        return g;
    }

    private Palette palette() {
        String key = this.preferences == null ? "ocean" : this.preferences.getString("palette", "ocean");
        if (AOS_LIVE.equals(key)) {
            Palette live = aosLivePalette();
            if (live != null) {
                return live;
            }
        }
        for (Palette p : PALETTES) {
            if (p.key.equals(key)) {
                return p;
            }
        }
        return PALETTES[0];
    }

    private int tone(int index) {
        Palette p = palette();
        return (this.dark ? p.dark : p.light)[index];
    }

    public int ink() {
        return tone(11);
    }

    /** primary — акцент выбранной темы. */
    private int accent() {
        return tone(0);
    }

    private int onAccent() {
        // пастель: тёмный текст на светлой заливке; без пастели — onPrimary (белый на насыщенном акценте в светлой теме)
        return pastel() || this.dark ? tone(1) : 0xFFFFFFFF;
    }

    private int primaryContainer() {
        return tone(3);
    }

    private int onPrimaryContainer() {
        return tone(4);
    }

    private int secondaryContainer() {
        return tone(5);
    }

    /** Фон экрана (surface). */
    private int surfaceColor() {
        return tone(6);
    }

    private int containerLow() {
        return tone(7);
    }

    private int container() {
        return tone(8);
    }

    private int containerHigh() {
        return tone(9);
    }

    private GradientDrawable surface(int fill, int radius, int outline) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setCornerRadius(dp(radius));
        if (outline != 0) {
            shape.setStroke(dp(1.0f), outline);
        }
        return shape;
    }

    /** Заливка акцентом в пастельном варианте (кнопки, выбранные вкладки, док, FAB). */
    private GradientDrawable accentPill(int radius) {
        return surface(pastel() ? tone(2) : accent(), radius, 0);
    }

    private GradientDrawable headerAccentPill() {
        return accentPill(24);
    }

    private int onHeaderAccent() {
        return onAccent();
    }

    private int muted() {
        return tone(12);
    }

    private int headerInk() {
        return ink();
    }

    private Drawable barSurface(int fill, int edge) {
        LayerDrawable background = new LayerDrawable(new Drawable[]{new ColorDrawable(fill), new ColorDrawable(surfaceOutline())});
        background.setLayerHeight(1, dp(1.0f));
        background.setLayerGravity(1, edge | 7);
        return background;
    }

    private Drawable headerSurface() {
        return barSurface(surfaceColor(), 80);
    }

    /** outlineVariant: тонкие разделители и контуры. */
    private int surfaceOutline() {
        return tone(10);
    }

    private GradientDrawable card() {
        return glass(16);
    }

    /**
     * Карточка Material 3 (filled card): сплошная тональная заливка без обводки и прозрачности.
     * Имя осталось от прежнего «стеклянного» стиля, чтобы не трогать все места вызова.
     */
    private GradientDrawable glass(int radius) {
        return surface(containerHigh(), radius, 0);
    }

    private LinearLayout column() {
        LinearLayout view = new LinearLayout(this);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }

    public TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) {
            view.setTypeface(Typeface.DEFAULT, 1);
        }
        return view;
    }

    private Button button(String title, boolean primary) {
        Button b = new Button(this);
        b.setText(title);
        b.setAllCaps(false);
        b.setTextSize(15.0f);
        b.setMinHeight(dp(48.0f));
        b.setTextColor(primary ? onAccent() : ink());
        // Кнопки — полностью круглые «пилюли».
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(this.dark ? 0x33FFFFFF : 0x26303030), primary ? accentPill(24) : surface(secondaryContainer(), 24, 0), null));
        return pop(b, 0.95f);
    }

    private void applySystemBarColors(int background) {
        getWindow().setStatusBarColor(background);
        getWindow().setNavigationBarColor(background);
        WindowInsetsController insets = Build.VERSION.SDK_INT >= 30 ? getWindow().getInsetsController() : null;
        if (insets != null) {
            insets.setSystemBarsAppearance(this.dark ? 0 : 24, 24);
        } else if (!this.dark) {
            View decor = getWindow().getDecorView();
            decor.setSystemUiVisibility(decor.getSystemUiVisibility() | 8192 | 16);
        }
    }

    private void buildShell() {
        LinearLayout column = column();
        // Сплошной фон Material 3 (surface).
        column.setBackgroundColor(surfaceColor());
        FrameLayout frameLayout = new FrameLayout(this);
        frameLayout.addView(column, new FrameLayout.LayoutParams(-1, -1));
        setContentView(frameLayout);
        this.shellRoot = frameLayout;
        if (Build.VERSION.SDK_INT >= 29) {
            frameLayout.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> view.setSystemGestureExclusionRects(Collections.singletonList(new Rect(0, 0, dp(24.0f), Math.min(bottom - top, dp(200.0f))))));
        }
        column.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override
            public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.addAction(new AccessibilityNodeInfo.AccessibilityAction(R.id.open_feed_drawer, "Открыть навигацию"));
            }

            @Override
            public boolean performAccessibilityAction(View host, int action, Bundle arguments) {
                if (action == R.id.open_feed_drawer) {
                    MainActivity.this.showFeedDrawer(true);
                    return true;
                }
                return super.performAccessibilityAction(host, action, arguments);
            }
        });
        applySystemBarColors(surfaceColor());
        LinearLayout column2 = column();
        this.headerBar = column2;
        column2.setBackground(headerSurface());
        ViewGroup.LayoutParams headerParams = new LinearLayout.LayoutParams(-1, -2);
        column.addView(column2, headerParams);
        LinearLayout headingRow = new LinearLayout(this);
        headingRow.setGravity(Gravity.CENTER_VERTICAL);
        // Узкая шапка как в YouTube: слева значок и название, справа уведомления и поиск.
        headingRow.setMinimumHeight(dp(48.0f));
        headingRow.setPadding(dp(4.0f), dp(2.0f), dp(6.0f), dp(2.0f));
        FrameLayout headerLine = new FrameLayout(this);
        column2.addView(headerLine, new LinearLayout.LayoutParams(-1, -2));
        headerLine.addView(headingRow, new FrameLayout.LayoutParams(-1, -2));
        this.pulseBrand = buildPulseBrand();
        this.headerBack = iconOnly(headerControl(""), R.drawable.ic_back, 22, headerInk());
        headingRow.addView(this.headerBack, new LinearLayout.LayoutParams(dp(40.0f), dp(40.0f)));
        // Бургер слева, как в YouTube/Telegram: профиль, контакты, архив, уведомления, настройки.
        this.headerMenuButton = iconOnly(headerControl(""), R.drawable.ic_menu, 22, headerInk());
        this.headerMenuButton.setContentDescription("Меню");
        this.headerMenuButton.setTooltipText("Меню");
        headingRow.addView(this.headerMenuButton, new LinearLayout.LayoutParams(dp(44.0f), dp(44.0f)));
        // Название раздела — сразу справа от бургера, курсивом.
        LinearLayout.LayoutParams brandParams = new LinearLayout.LayoutParams(-2, dp(40.0f));
        brandParams.setMarginStart(dp(4.0f));
        headingRow.addView(this.pulseBrand, brandParams);
        this.settingsTabs = buildSettingsTabs(headingRow);
        // В чате: аватар собеседника слева от имени; нажатие по аватару или имени — профиль собеседника.
        this.headerPeerAvatar = new FrameLayout(this);
        this.headerPeerAvatar.setClipToOutline(true);
        this.headerPeerAvatar.setContentDescription("Профиль собеседника");
        this.headerPeerAvatar.setOnClickListener(v -> openPeerProfile());
        pop(this.headerPeerAvatar, 0.9f);
        LinearLayout.LayoutParams peerAvatarParams = new LinearLayout.LayoutParams(dp(38.0f), dp(38.0f));
        peerAvatarParams.setMarginStart(dp(2.0f));
        headingRow.addView(this.headerPeerAvatar, peerAvatarParams);
        LinearLayout heading = column();
        heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.setOnClickListener(v -> openPeerProfile());
        LinearLayout.LayoutParams headingParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        headingParams.setMargins(dp(6.0f), 0, dp(6.0f), 0);
        headingRow.addView(heading, headingParams);
        this.headerTitle = text("", 18, headerInk(), true);
        this.headerTitle.setGravity(Gravity.START);
        this.headerTitle.setSingleLine(true);
        this.headerTitle.setEllipsize(TextUtils.TruncateAt.END);
        heading.addView(this.headerTitle, new LinearLayout.LayoutParams(-1, -2));
        this.status = text("", 12, muted(), false);
        this.status.setGravity(Gravity.START);
        heading.addView(this.status);
        this.searchButton = new ImageView(this);
        this.searchButton.setBackground(headerRipple());
        this.searchButton.setPadding(dp(10.0f), dp(10.0f), dp(10.0f), dp(10.0f));
        this.searchButton.setImageResource(R.drawable.ic_search);
        this.searchButton.setImageTintList(ColorStateList.valueOf(headerInk()));
        this.searchButton.setContentDescription("Поиск");
        this.searchButton.setTooltipText("Поиск");
        this.searchButton.setFocusable(true);
        this.searchButton.setOnClickListener(v -> openSearch());
        pop(this.searchButton, 0.86f);
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(dp(44.0f), dp(44.0f));
        this.notificationsButton = new ImageView(this);
        this.notificationsButton.setBackground(headerRipple());
        this.notificationsButton.setPadding(dp(10.0f), dp(10.0f), dp(10.0f), dp(10.0f));
        this.notificationsButton.setTooltipText("Уведомления");
        this.notificationsButton.setImageResource(R.drawable.ic_notification_bell);
        this.notificationsButton.setImageTintList(ColorStateList.valueOf(headerInk()));
        this.notificationsButton.setContentDescription("Уведомления");
        this.notificationsButton.setFocusable(true);
        this.notificationsButton.setOnClickListener(v -> showDrawer(true, true));
        pop(this.notificationsButton, 0.86f);
        LinearLayout.LayoutParams notificationParams = new LinearLayout.LayoutParams(dp(44.0f), dp(44.0f));
        headingRow.addView(this.notificationsButton, notificationParams);
        headingRow.addView(this.searchButton, searchParams);
        // «⋯» пилюлей перед аватаркой — опции текущего раздела (выпадающее меню).
        this.pageMenuButton = new ImageView(this);
        this.pageMenuButton.setImageResource(R.drawable.ic_more_horiz);
        this.pageMenuButton.setImageTintList(ColorStateList.valueOf(headerInk()));
        this.pageMenuButton.setPadding(dp(10.0f), dp(4.0f), dp(10.0f), dp(4.0f));
        this.pageMenuButton.setBackground(new RippleDrawable(ColorStateList.valueOf(this.dark ? 0x33FFFFFF : 0x22000000), surface(container(), 16, 0), null));
        this.pageMenuButton.setContentDescription("Опции раздела");
        this.pageMenuButton.setTooltipText("Опции раздела");
        this.pageMenuButton.setFocusable(true);
        this.pageMenuButton.setOnClickListener(v -> {
            pop(v, 0.9f);
            showPageMenu(v);
        });
        headingRow.addView(this.pageMenuButton, new LinearLayout.LayoutParams(dp(46.0f), dp(32.0f)));
        // Справа — своя аватарка (как в YouTube/Gmail), нажатие открывает профиль.
        this.headerAvatar = new FrameLayout(this);
        this.headerAvatar.setClipToOutline(true);
        GradientDrawable avatarShape = new GradientDrawable();
        avatarShape.setShape(GradientDrawable.OVAL);
        avatarShape.setColor(containerHigh());
        this.headerAvatar.setBackground(avatarShape);
        this.headerAvatar.setContentDescription("Мой профиль");
        this.headerAvatar.setFocusable(true);
        this.headerAvatar.setOnClickListener(v -> openMainWall());
        pop(this.headerAvatar, 0.88f);
        LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(dp(34.0f), dp(34.0f));
        avatarParams.setMarginStart(dp(6.0f));
        avatarParams.setMarginEnd(dp(6.0f));
        headingRow.addView(this.headerAvatar, avatarParams);
        this.settingsButton = new ImageView(this);
        this.settingsButton.setBackground(headerRipple());
        this.settingsButton.setPadding(dp(10.0f), dp(10.0f), dp(10.0f), dp(10.0f));
        this.settingsButton.setImageResource(R.drawable.ic_settings);
        this.settingsButton.setImageTintList(ColorStateList.valueOf(headerInk()));
        this.settingsButton.setContentDescription("Настройки");
        this.settingsButton.setTooltipText("Настройки");
        this.settingsButton.setFocusable(true);
        this.settingsButton.setOnClickListener(v -> openPage(2));
        headingRow.addView(this.settingsButton, new LinearLayout.LayoutParams(dp(44.0f), dp(44.0f)));
        this.audioCallButton = text("", 12, headerInk(), true);
        this.audioCallButton.setGravity(Gravity.CENTER);
        iconOnly(this.audioCallButton, R.drawable.ic_audio_call, 21, headerInk());
        this.audioCallButton.setBackground(headerRipple());
        this.audioCallButton.setContentDescription("Аудиозвонок");
        this.audioCallButton.setFocusable(true);
        this.audioCallButton.setOnClickListener(v -> {
            if (this.peer != null) {
                this.calls.call(this.peer);
            }

        });
        headingRow.addView(this.audioCallButton, new LinearLayout.LayoutParams(dp(40.0f), dp(40.0f)));
        this.chatMenuButton = new ImageView(this);
        this.chatMenuButton.setImageResource(R.drawable.ic_more_horiz);
        this.chatMenuButton.setImageTintList(ColorStateList.valueOf(headerInk()));
        this.chatMenuButton.setPadding(dp(10.0f), dp(4.0f), dp(10.0f), dp(4.0f));
        this.chatMenuButton.setBackground(new RippleDrawable(ColorStateList.valueOf(this.dark ? 0x33FFFFFF : 0x22000000), surface(container(), 16, 0), null));
        this.chatMenuButton.setContentDescription("Опции чата");
        this.chatMenuButton.setTooltipText("Опции чата");
        this.chatMenuButton.setFocusable(true);
        this.chatMenuButton.setOnClickListener(v -> {
            pop(v, 0.9f);
            showChatMenu(v);
        });
        LinearLayout.LayoutParams menuParams = new LinearLayout.LayoutParams(dp(46.0f), dp(32.0f));
        menuParams.setMarginStart(dp(4.0f));
        menuParams.setMarginEnd(dp(6.0f));
        headingRow.addView(this.chatMenuButton, menuParams);
        this.headerAction = headerControl("↻");
        headingRow.addView(this.headerAction, new LinearLayout.LayoutParams(dp(38.0f), dp(40.0f)));
        buildSearchPanel(headerLine);
        // Главный экран: содержимое раздела, под ним — нижний док разделов.
        LinearLayout mainRow = new LinearLayout(this);
        mainRow.setBaselineAligned(false);
        column.addView(mainRow, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        // Разделы — нижний док в один ряд (иконки в скруглённых квадратах), без серой подложки.
        this.sideRailScroll = new HorizontalScrollView(this);
        this.sideRailScroll.setHorizontalScrollBarEnabled(false);
        this.sideRailScroll.setFillViewport(true);
        this.sideRailScroll.setBackground(barSurface(surfaceColor(), Gravity.TOP));
        this.sideRail = new LinearLayout(this);
        this.sideRail.setGravity(Gravity.CENTER);
        this.sideRail.setPadding(dp(6.0f), dp(6.0f), dp(6.0f), dp(6.0f));
        this.sideRailScroll.addView(this.sideRail, new FrameLayout.LayoutParams(-1, -2));
        LinearLayout rightColumn = column();
        mainRow.addView(rightColumn, new LinearLayout.LayoutParams(0, -1, 1.0f));
        // Pill Tab Bar подразделов: дорожка, по которой переезжает акцентная пилюля.
        this.channelStrip = new HorizontalScrollView(this);
        this.channelStrip.setHorizontalScrollBarEnabled(false);
        this.channelStrip.setFillViewport(false);
        this.channelStrip.setClipToPadding(false);
        this.channelStrip.setPadding(dp(12.0f), dp(10.0f), dp(12.0f), dp(2.0f));
        GradientDrawable indicator = new GradientDrawable();
        indicator.setColor(accent());
        indicator.setCornerRadii(new float[]{dp(3.0f), dp(3.0f), dp(3.0f), dp(3.0f), 0, 0, 0, 0});
        this.channelTabs = new SlidingTabs(indicator);
        this.channelTabs.underline = true;
        this.channelStrip.addView(this.channelTabs, new FrameLayout.LayoutParams(-2, -2));
        this.channelRow = new LinearLayout(this);
        this.channelRow.setPadding(dp(3.0f), dp(3.0f), dp(3.0f), dp(3.0f));
        this.channelTabs.addView(this.channelRow, new FrameLayout.LayoutParams(-2, -2));
        buildCallFilters(rightColumn);
        FrameLayout body = new FrameLayout(this);
        this.body = body;
        rightColumn.addView(body, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        // Пилюли подразделов — сверху содержимого, без серой полосы.
        this.channelStrip.setPadding(dp(6.0f), dp(2.0f), dp(6.0f), 0);
        this.channelStrip.setBackground(tabDivider());
        rightColumn.addView(this.channelStrip, 0, new LinearLayout.LayoutParams(-1, -2));
        this.scroll = new ScrollView(this);
        this.scroll.setFillViewport(true);
        body.addView(this.scroll, new FrameLayout.LayoutParams(-1, -1));
        this.content = column();
        this.content.setPadding(dp(16.0f), dp(12.0f), dp(16.0f), dp(12.0f));
        this.scroll.addView(this.content);
        this.scroll.setOnScrollChangeListener((view, x, y, oldX, oldY) -> {
            refreshScrollControls();
        });
        this.scroll.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> refreshScrollControls());
        this.createButton = floatingButton("", "");
        this.createButton.setOnClickListener(v -> {
            if (this.page == 6) {
                openPostComposer();
            } else {
                newChat();
            }
        });
        FrameLayout.LayoutParams fabParams = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.RIGHT);
        fabParams.rightMargin = dp(18.0f);
        fabParams.bottomMargin = dp(18.0f);
        fabParams.height = dp(54.0f);
        body.addView(this.createButton, fabParams);
        this.alphabetRail = new AlphabetRail();
        FrameLayout.LayoutParams railParams = new FrameLayout.LayoutParams(dp(26.0f), -1, Gravity.RIGHT);
        railParams.setMargins(0, dp(10.0f), dp(6.0f), dp(84.0f));
        body.addView(this.alphabetRail, railParams);
        this.pullRefreshHint = text("", 13, ink(), true);
        this.pullRefreshHint.setGravity(Gravity.CENTER);
        this.pullRefreshHint.setPadding(dp(14.0f), dp(8.0f), dp(14.0f), dp(8.0f));
        this.pullRefreshHint.setBackground(card());
        this.pullRefreshHint.setAccessibilityLiveRegion(1);
        this.pullRefreshHint.setVisibility(View.GONE);
        FrameLayout.LayoutParams hintParams = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        hintParams.topMargin = dp(12.0f); // подсказка сверху — там, откуда тянем
        this.pullRefreshHint.setElevation(dp(6.0f));
        body.addView(this.pullRefreshHint, hintParams);
        // Кнопка возврата в навигатор вместо шапки.
        this.menuFab = text("☰", 20, ink(), true);
        this.menuFab.setGravity(Gravity.CENTER);
        this.menuFab.setBackground(new RippleDrawable(ColorStateList.valueOf(this.dark ? 0x33FFFFFF : 0x26303030), glass(22), null));
        this.menuFab.setContentDescription("Меню");
        this.menuFab.setFocusable(true);
        this.menuFab.setElevation(dp(4.0f));
        this.menuFab.setOnClickListener(v -> showFeedDrawer(true));
        FrameLayout.LayoutParams fabMenuParams = new FrameLayout.LayoutParams(dp(44.0f), dp(44.0f), Gravity.TOP | Gravity.LEFT);
        fabMenuParams.leftMargin = dp(10.0f);
        fabMenuParams.topMargin = dp(8.0f);
        body.addView(this.menuFab, fabMenuParams);
        this.compose = column();
        column.addView(this.compose, new LinearLayout.LayoutParams(-1, -2));
        column.addView(this.sideRailScroll, new LinearLayout.LayoutParams(-1, -2));
        buildFeedDrawer(frameLayout, surfaceColor());
    }

    private Button floatingButton(String label, String description) {
        Button action = new Button(this);
        action.setText(label);
        action.setContentDescription(description);
        action.setTextSize(15.0f);
        action.setAllCaps(false);
        action.setMinWidth(0);
        action.setMinimumWidth(0);
        action.setPadding(dp(18.0f), 0, dp(18.0f), 0);
        action.setTextColor(onAccent());
        GradientDrawable pill = accentPill(28);
        action.setBackground(new RippleDrawable(ColorStateList.valueOf(this.dark ? 0x33303030 : 0x33FFFFFF), pill, null));
        return pop(action, 0.93f);
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                this.tabSwipeHandled = false;
                this.swipeX = event.getRawX();
                this.swipeY = event.getRawY();
                this.canPullRefresh = !this.feedOpen && !this.waitingForRefresh && this.peerPanel == null
                        && (isMainPage() || this.peer != null)
                        && containsTouch(this.scroll, event) && !this.scroll.canScrollVertically(-1) // в самом начале страницы
                        && !containsTouch(this.alphabetRail, event) && !containsTouch(this.createButton, event);
                this.pullingRefresh = false;
                this.swipedChat = null;
                // Свайп «В архив» по чату убран: он дублировал архив (вкладка «Архив» и долгое нажатие).
                if (false && !this.feedOpen && this.peer == null && this.page == 0 && this.list != null && containsTouch(this.scroll, event)) {
                    for (int i = 0; i < this.list.getChildCount(); i++) {
                        View row = this.list.getChildAt(i);
                        Object tag = row.getTag();
                        if ((tag instanceof String) && containsTouch(row, event)) {
                            this.swipedChat = (String) tag;
                            break;
                        }
                    }
                }
                boolean onSettingsHeaderTabs = containsTouch(this.settingsTabs, event);
                boolean onHeaderTabs = onSettingsHeaderTabs;
                this.tabSwipeDistance = dp(onHeaderTabs ? 24.0f : 40.0f);
                // Свайп по горизонтальной ленте (вкладки сообществ, галерея, кружки) листает её саму, а не страницы.
                this.mainBodySwipe = isMainPage() && containsTouch(this.scroll, event) && !touchesHorizontalScroller(this.content, event);
                if (this.feedOpen) {
                    this.watchDrawerSwipe = containsTouch(this.feedHeader, event);
                } else {
                    this.watchDrawerSwipe = false && this.swipeX <= dp(28.0f) && !onHeaderTabs
                            && !containsTouch(this.headerBack, event);
                }
                this.watchTabSwipe = !this.feedOpen && !this.watchDrawerSwipe && this.peer == null
                        && !containsTouch(this.alphabetRail, event) && (this.mainBodySwipe || onHeaderTabs);
                // В чате свайп справа налево открывает правую панель с профилем собеседника.
                this.watchPeerPanel = this.peer != null && !this.feedOpen && this.peerPanel == null && !this.selectMode && containsTouch(this.scroll, event);
                break;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_MOVE: {
                boolean finished = event.getActionMasked() == MotionEvent.ACTION_UP;
                if (this.tabSwipeHandled) {
                    if (finished) {
                        this.tabSwipeHandled = false;
                    }
                    return true;
                }
                if (this.canPullRefresh) {
                    float lift = event.getRawY() - this.swipeY; // палец ведём сверху вниз
                    float sideways = Math.abs(event.getRawX() - this.swipeX);
                    if (!this.pullingRefresh && lift >= dp(14.0f) && lift > sideways * 1.5f) {
                        this.pullingRefresh = true;
                        this.watchTabSwipe = false;
                        this.watchDrawerSwipe = false;
                        MotionEvent cancel = MotionEvent.obtain(event);
                        cancel.setAction(MotionEvent.ACTION_CANCEL);
                        super.dispatchTouchEvent(cancel);
                        cancel.recycle();
                    }
                    if (this.pullingRefresh) {
                        boolean ready = lift >= dp(56.0f);
                        if (finished) {
                            this.canPullRefresh = false;
                            this.pullingRefresh = false;
                            if (ready) {
                                refreshFromPull();
                            } else {
                                this.pullRefreshHint.setVisibility(View.GONE);
                            }
                        } else {
                            showPullRefreshHint(ready ? "Готово — обновим" : "Проведите пальцем сверху вниз, чтобы обновить", false);
                        }
                        return true;
                    }
                    if (finished || (sideways > dp(18.0f) && sideways > Math.abs(lift))) {
                        this.canPullRefresh = false;
                    }
                }
                if (this.watchPeerPanel) {
                    float px = event.getRawX() - this.swipeX;
                    float py = Math.abs(event.getRawY() - this.swipeY);
                    if (py > dp(20.0f) && py > Math.abs(px)) {
                        this.watchPeerPanel = false;
                    } else if (px <= -dp(60.0f) && Math.abs(px) > py * 1.5f) {
                        this.watchPeerPanel = false;
                        MotionEvent cancel = MotionEvent.obtain(event);
                        cancel.setAction(MotionEvent.ACTION_CANCEL);
                        super.dispatchTouchEvent(cancel);
                        cancel.recycle();
                        openPeerPanel();
                        return true;
                    }
                    if (finished) {
                        this.watchPeerPanel = false;
                    }
                }
                if (this.watchTabSwipe || this.watchDrawerSwipe) {
                    float dx = event.getRawX() - this.swipeX;
                    float dy = Math.abs(event.getRawY() - this.swipeY);
                    if (dy > dp(20.0f) && dy > Math.abs(dx)) {
                        this.watchTabSwipe = false;
                        this.watchDrawerSwipe = false;
                    }
                    int drawerDistance = dp(40.0f);
                    boolean drawerGesture = this.watchDrawerSwipe && (this.feedOpen ? dx <= -drawerDistance : dx >= drawerDistance);
                    boolean tabGesture = this.watchTabSwipe && Math.abs(dx) >= this.tabSwipeDistance;
                    if ((tabGesture || drawerGesture) && Math.abs(dx) > dy * 1.5f) {
                        this.watchTabSwipe = false;
                        this.watchDrawerSwipe = false;
                        this.tabSwipeHandled = !finished;
                        MotionEvent cancel = MotionEvent.obtain(event);
                        cancel.setAction(MotionEvent.ACTION_CANCEL);
                        super.dispatchTouchEvent(cancel);
                        cancel.recycle();
                        int step = dx < 0.0f ? 1 : -1;
                        if (drawerGesture) {
                            if (this.feedOpen) {
                                hideFeedDrawer();
                            } else {
                                showFeedDrawer(true);
                            }
                            return true;
                        }
                        if (this.swipedChat != null) {
                            revealChatArchive(this.swipedChat, dx < 0.0f);
                        } else if (this.mainBodySwipe) {
                            swipeMainPage(step);
                        } else if (containsTouch(this.settingsTabs, this.swipeX, this.swipeY)) {
                            selectSectionTab(Math.max(0, Math.min(2, this.settingsTab + step)));
                        }
                        return true;
                    }
                }
                if (finished) {
                    this.watchDrawerSwipe = false;
                    this.watchTabSwipe = false;
                }
                break;
            }
            case MotionEvent.ACTION_CANCEL:
            case MotionEvent.ACTION_POINTER_DOWN:
                if (this.pullingRefresh) {
                    this.pullRefreshHint.setVisibility(View.GONE);
                }
                this.canPullRefresh = false;
                this.pullingRefresh = false;
                this.watchDrawerSwipe = false;
                this.watchTabSwipe = false;
                if (this.tabSwipeHandled) {
                    this.tabSwipeHandled = false;
                    return true;
                }
                break;
            default:
                break;
        }
        return super.dispatchTouchEvent(event);
    }

    private void showPullRefreshHint(String message, boolean dismiss) {
        this.handler.removeCallbacks(this.hidePullRefreshHint);
        this.pullRefreshHint.setText(message);
        this.pullRefreshHint.setVisibility(View.VISIBLE);
        if (dismiss) {
            this.handler.postDelayed(this.hidePullRefreshHint, 2200L);
        }
    }

    private void refreshFromPull() {
        if (this.page == 7) {
            showCallHistory();
            showPullRefreshHint("Обновлено", true);
            return;
        }
        if (onlineAccount()) {
            this.waitingForRefresh = true;
            showPullRefreshHint("Обновление…", false);
            sync();
        } else {
            if (this.peer != null) {
                refreshMessages();
            } else if (this.list != null) {
                refreshChats();
            } else {
                render();
            }
            showPullRefreshHint("Обновлено", true);
        }
    }

    private boolean containsTouch(View view, MotionEvent event) {
        return containsTouch(view, event.getRawX(), event.getRawY());
    }

    private boolean containsTouch(View view, float rawX, float rawY) {
        if (view == null || !view.isShown()) {
            return false;
        }
        int[] location = new int[2];
        view.getLocationOnScreen(location);
        float x = rawX - location[0];
        float y = rawY - location[1];
        if (x < 0.0f || x >= view.getWidth() || y < 0.0f || y >= view.getHeight()) {
            return false;
        }
        return true;
    }



    private void openMainWall() {
        this.openProfile = null;
        this.friendsOpen = false;
        this.feedSection = PROFILE_FEED;
        openPage(6);
    }

    private void showHeaderMenu(View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        addHeaderMenuItem(menu, "Настройки", () -> openPage(2));
        addHeaderMenuItem(menu, "Сообщества", () -> selectAllChatsTab(3));
        menu.show();
    }

    private void addHeaderMenuItem(PopupMenu menu, String title, Runnable action) {
        menu.getMenu().add(title).setOnMenuItemClickListener(item -> {
            action.run();
            return true;
        });
    }

    /** Узор-фон раздела: свои иконки на каждой странице, очень бледно. */
    private String patternKey = "";

    private void applySectionPattern() {
        int[] icons;
        String key;
        if (this.peer != null || this.page == 0 || this.page == 1) {
            key = "chats";
            icons = new int[]{R.drawable.ic_chat_empty, R.drawable.ic_pulse_mark, R.drawable.ic_send, R.drawable.ic_mic, R.drawable.ic_contacts};
        } else if (this.page == 7) {
            key = "calls";
            icons = new int[]{R.drawable.ic_audio_call, R.drawable.ic_video_call, R.drawable.ic_mic};
        } else if (this.page == 4) {
            key = "communities";
            icons = new int[]{R.drawable.ic_community_rail, R.drawable.ic_star, R.drawable.ic_mic, R.drawable.ic_server, R.drawable.ic_chat_empty};
        } else if (this.page == 6) {
            key = "profile";
            icons = new int[]{R.drawable.ic_feed_profile, R.drawable.ic_image, R.drawable.ic_star, R.drawable.ic_pulse_mark};
        } else {
            key = "settings";
            icons = new int[]{R.drawable.ic_settings, R.drawable.ic_server, R.drawable.ic_archive};
        }
        Drawable scene = this.peer != null ? chatSceneBackground() : null;
        key = key + (this.dark ? "|d" : "|l") + (scene != null ? "|scene" : "");
        if (key.equals(this.patternKey) || this.body == null) {
            return;
        }
        this.patternKey = key;
        IconPattern pattern = new IconPattern(this, icons, ink(), this.dark ? 16 : 14);
        this.body.setBackground(scene == null ? pattern : new android.graphics.drawable.LayerDrawable(new Drawable[]{scene, pattern}));
    }

    private void render() {
        syncAuthGate();
        this.socialGeneration++;
        applySectionPattern();
        if (this.page != 6 || this.peer != null) {
            this.openProfile = null;
            this.friendsOpen = false;
            this.openFolder = null;
        }
        if (this.page != 4 || this.peer != null) {
            this.openedCommunity = null;
        }
        if (this.peer == null) {
            this.selectMode = false;
            this.selected.clear();
            if (this.peerPanel != null) {
                closePeerPanel();
            }
        }
        if (this.openProfile == null && this.peer == null) {
            this.profileReturnPeer = null;
        }
        if (this.searchMode && (this.peer != null || !isMainPage())) {
            this.searchMode = false;
            this.searchQuery = "";
            this.searchPanel.setVisibility(View.GONE);
        }
        finishVoiceRecording(false);
        this.voiceButton = null;
        this.revealedChat = null;
        this.content.removeAllViews();
        this.compose.removeAllViews();
        String key = renderKey();
        if (!key.equals(this.lastRenderKey)) {
            this.lastRenderKey = key;
            int position = tabPosition();
            int previous = this.lastTabPosition;
            this.lastTabPosition = position;
            this.content.animate().cancel();
            if (position >= 0 && previous >= 0 && position != previous) {
                // Смена вкладки или раздела — как листание рабочих столов: новая страница въезжает сбоку.
                float width = Math.max(dp(200.0f), this.scroll.getWidth());
                float from = (position > previous ? 1 : -1) * width * 0.35f;
                this.content.setTranslationY(0.0f);
                this.content.setTranslationX(from);
                this.content.setAlpha(0.35f);
                this.content.animate().translationX(0.0f).alpha(1.0f).setDuration(230L)
                        .setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f)).start();
            } else {
                // Открыли чат, профиль и т.п. — лёгкий fade + сдвиг снизу.
                this.content.setTranslationX(0.0f);
                this.content.setAlpha(0.0f);
                this.content.setTranslationY(dp(10.0f));
                this.content.animate().alpha(1.0f).translationY(0.0f).setDuration(170L)
                        .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
            }
            // Страховка: если анимацию кто-то прервёт, через 0.4 с ставим страницу на место.
            this.content.removeCallbacks(this.settleContent);
            this.content.postDelayed(this.settleContent, 400L);
        }
        this.list = null;
        this.messageInput = null;
        this.updateText = null;
        this.updateButton = null;
        this.hostText = null;
        this.hostButton = null;
        this.useHostButton = null;
        this.shareHostButton = null;
        this.authStatus = null;
        updateStatus();
        updateHeader();
        renderCallFilters();
        renderSectionTabs();
        boolean showEmptySection = this.page == 0 && isMainSectionOpen() && this.allChatsTab != 0;
        boolean feedFab = this.page == 6 && this.feedSection == PROFILE_FEED && this.openProfile == null && !this.friendsOpen && this.openFolder == null && onlineAccount();
        boolean showFab = !this.searchMode && this.peer == null && !showEmptySection && (this.page == 0 || this.page == 1 || feedFab);
        if (showFab) {
            String label = feedFab ? "Что нового?" : this.page == 1 ? "Новый контакт" : "Создать чат";
            this.createButton.setText("+  " + label);
            this.createButton.setContentDescription(label);
        }
        boolean fabWasVisible = this.createButton.getVisibility() == View.VISIBLE;
        this.createButton.setVisibility(showFab ? View.VISIBLE : View.GONE);
        if (showFab && !fabWasVisible) {
            popIn(this.createButton, 0.6f);
        }
        FrameLayout.LayoutParams refreshHintParams = (FrameLayout.LayoutParams) this.pullRefreshHint.getLayoutParams();
        refreshHintParams.bottomMargin = dp(showFab ? 80.0f : 12.0f);
        this.pullRefreshHint.setLayoutParams(refreshHintParams);
        if (!isMainPage() && this.peer == null) {
            this.pullRefreshHint.setVisibility(View.GONE);
        }
        this.alphabetRail.setVisibility(View.GONE);
        int reservedBottom = showFab ? 96 : 12; // место под плавающей кнопкой, чтобы она не закрывала последний элемент
        this.content.setPadding(dp(16.0f), dp(12.0f), dp(16.0f), dp(reservedBottom));
        if (this.searchMode && this.peer == null) {
            showSearchResults();
        } else if (this.peer != null) {
            showConversation();
        } else if (this.page == 2) {
            showSettings();
        } else if (this.page == 4) {
            showCommunities();
        } else if (this.page == 6) {
            if (this.openProfile != null) {
                renderUserProfile();
            } else if (this.friendsOpen) {
                showFriends();
            } else {
                showFeedPage();
            }
        } else if (this.page == 7) {
            showCallHistory();
        } else if (showEmptySection) {
            showSectionWithArchive("К каналам", "Каналов пока нет.", "В архиве пока нет каналов.");
        } else {
            showChats();
        }
        this.scroll.scrollTo(0, 0);
        refreshScrollControls();
        // Анимацию смены экрана здесь не отменяем — иначе страница застревает сдвинутой вбок (баг 0.8.4).
    }

    private LinearLayout newCard() {
        return newCard(this.content);
    }

    private LinearLayout newCard(LinearLayout parent) {
        LinearLayout card = column();
        card.setPadding(dp(16.0f), dp(16.0f), dp(16.0f), dp(16.0f));
        card.setBackground(card());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(12.0f);
        parent.addView(card, params);
        return card;
    }

    private TextView allChatsChoice(LinearLayout row, String label, int size, int width, final Runnable select) {
        TextView choice = text(label, size, ink(), true);
        choice.setGravity(Gravity.CENTER);
        choice.setSingleLine(true);
        choice.setFocusable(true);
        choice.setOnClickListener(view -> select.run());
        if (width == 0) {
            choice.setAutoSizeTextTypeUniformWithConfiguration(9, size, 1, 2);
        }
        row.addView(choice, new LinearLayout.LayoutParams(dp(width), dp(44.0f), width == 0 ? 1.0f : 0.0f));
        return choice;
    }

    private boolean isMainSectionOpen() {
        return this.peer == null && isMainPage() && (this.page != 0 || this.chatFilter == 0);
    }

    private int activeChatsTab() {
        if (this.page == 4) {
            return 3;
        }
        if (this.page == 1) {
            return 4;
        }
        if (this.page == 6) {
            return 5;
        }
        if (this.page == 7) {
            return 6;
        }
        return this.allChatsTab;
    }

    private int adjacentChatsTab(int direction) {
        int active = activeChatsTab();
        for (int i = 0; i < ALL_CHATS_ORDER.length; i++) {
            if (ALL_CHATS_ORDER[i] == active) {
                int next = i + direction;
                if (next < 0 || next >= ALL_CHATS_ORDER.length) {
                    return -1;
                }
                return ALL_CHATS_ORDER[next];
            }
        }
        return -1;
    }

    private void selectAllChatsTab(int tab) {
        int i;
        if (tab < 0 || tab >= ALL_CHATS_LABELS.length || tab == 1 || tab == 2) { // групп и каналов нет — есть сообщества
            return;
        }
        if (isMainSectionOpen() && tab == activeChatsTab()) {
            return;
        }
        switch (tab) {
            case 3:
                i = 4;
                break;
            case 4:
                i = 1;
                break;
            case 5:
                i = 6;
                break;
            case 6:
                i = 7;
                break;
            default:
                i = 0;
                break;
        }
        this.page = i;
        if (this.page == 0) {
            this.allChatsTab = tab;
        }
        this.chatFilter = 0;
        this.sectionArchive = false;
        render();
    }

    private void openPage(int page) {
        this.page = page;
        this.peer = null;
        this.sectionArchive = false;
        render();
    }

    public void showMainMessages() {
        this.page = 0;
        this.peer = null;
        this.chatFilter = 0;
        this.allChatsTab = 0;
        this.sectionArchive = false;
        render();
    }

    // ---- Анимации: быстрые и лёгкие ----
    private String lastRenderKey = "";
    private int lastDockServer = -1;

    /** «Поп» при нажатии: кнопка чуть сжимается и пружинит обратно. */
    private <T extends View> T pop(T view, float pressedScale) {
        android.animation.StateListAnimator states = new android.animation.StateListAnimator();
        android.animation.ObjectAnimator down = android.animation.ObjectAnimator.ofPropertyValuesHolder(view,
                android.animation.PropertyValuesHolder.ofFloat(View.SCALE_X, pressedScale),
                android.animation.PropertyValuesHolder.ofFloat(View.SCALE_Y, pressedScale));
        down.setDuration(70L);
        android.animation.ObjectAnimator up = android.animation.ObjectAnimator.ofPropertyValuesHolder(view,
                android.animation.PropertyValuesHolder.ofFloat(View.SCALE_X, 1.0f),
                android.animation.PropertyValuesHolder.ofFloat(View.SCALE_Y, 1.0f));
        up.setDuration(260L);
        up.setInterpolator(new android.view.animation.OvershootInterpolator(3.0f));
        states.addState(new int[]{android.R.attr.state_pressed}, down);
        states.addState(new int[0], up);
        view.setStateListAnimator(states);
        return view;
    }

    /** Пружинистое появление (масштаб из меньшего). */
    private void popIn(View view, float from) {
        view.setScaleX(from);
        view.setScaleY(from);
        view.animate().scaleX(1.0f).scaleY(1.0f).setDuration(260L)
                .setInterpolator(new android.view.animation.OvershootInterpolator(2.5f)).start();
    }

    private int lastTabPosition = -1;
    private final Runnable settleContent = () -> {
        this.content.setTranslationX(0.0f);
        this.content.setTranslationY(0.0f);
        this.content.setAlpha(1.0f);
    };

    private boolean touchesHorizontalScroller(View view, MotionEvent event) {
        if (view == null || view.getVisibility() != View.VISIBLE || !containsTouch(view, event)) {
            return false;
        }
        if (view instanceof HorizontalScrollView && (view.canScrollHorizontally(1) || view.canScrollHorizontally(-1))) {
            return true;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                if (touchesHorizontalScroller(group.getChildAt(i), event)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Порядковый номер «страницы» для направления анимации: раздел дока × 100 + вкладка внутри. -1 — не вкладка (чат, чужой профиль, папка). */
    private int tabPosition() {
        if (this.peer != null || this.openProfile != null || this.friendsOpen || this.openFolder != null || this.openedCommunity != null || this.searchMode) {
            return -1;
        }
        int current = currentNavServer();
        int slot = -1;
        for (int i = 0; i < DOCK.length; i++) {
            if (DOCK[i] == current) {
                slot = i;
            }
        }
        if (slot < 0) {
            return -1;
        }
        int tab = 0;
        if (current == NAV_CHATS) {
            tab = this.page == 1 ? 2 : this.chatFilter == 2 ? 1 : 0;
        } else if (current == NAV_PROFILE) {
            tab = this.feedSection == PROFILE_RECS ? 1 + this.feedFilter : 0;
        } else if (current == NAV_COMMUNITIES) {
            tab = this.communityCategory + 1;
        } else if (current == NAV_CALLS) {
            tab = java.util.Arrays.asList(VISIBLE_CALL_FILTERS).indexOf(this.callFilter);
        }
        return slot * 100 + tab;
    }

    private String renderKey() {
        return this.page + "|" + this.peer + "|" + this.allChatsTab + "|" + this.feedSection + "|" + this.settingsTab + "|"
                + this.chatFilter + "|" + this.friendsOpen + "|" + this.openProfile + "|" + this.sectionArchive + "|" + this.communityCategory + "|" + this.feedFilter + "|" + this.openFolder + "|" + (this.openedCommunity == null ? "" : this.openedCommunity.optLong("id") + "/" + this.openedChannel);
    }

    /** Векторная иконка по центру кнопки вместо символа из шрифта. */
    private <T extends TextView> T iconOnly(T view, int icon, int sizeDp, int tint) {
        view.setText("");
        Drawable drawable = getDrawable(icon).mutate();
        drawable.setTint(tint);
        LayerDrawable layer = new LayerDrawable(new Drawable[]{drawable});
        layer.setLayerGravity(0, Gravity.CENTER);
        layer.setLayerSize(0, dp(sizeDp), dp(sizeDp));
        view.setForeground(layer);
        return pop(view, 0.86f);
    }

    // Пастельные цвета аватаров; буква на них — тёмная.
    private static final int[] AVATAR_COLORS = {0xFFA8E6CF, 0xFFA8D8FF, 0xFFFFD8A8, 0xFFFFB3B3, 0xFFD5C4FF, 0xFFFFC4E1, 0xFFA6E9E6};
    private static final int AVATAR_INK = 0xFF1F2933;
    // Без пастели: насыщенные аватары с белой буквой и яркое кольцо историй.
    private static final int[] AVATAR_COLORS_VIVID = {0xFF2E7D32, 0xFF1565C0, 0xFFEF6C00, 0xFFC62828, 0xFF6A1B9A, 0xFFAD1457, 0xFF00838F};
    private static final int[] STORY_RING_VIVID = {0xFF1E88E5, 0xFF00ACC1, 0xFF8E24AA, 0xFF00ACC1, 0xFF1E88E5};

    /** Пастельные цвета (по умолчанию) или насыщенные — переключатель в Настройки → Приложение. */
    private boolean pastel() {
        return this.preferences == null || this.preferences.getBoolean("pastel", true);
    }

    private int[] avatarColors() {
        return pastel() ? AVATAR_COLORS : AVATAR_COLORS_VIVID;
    }

    private int avatarInk() {
        return pastel() ? AVATAR_INK : 0xFFFFFFFF;
    }

    private int[] storyRing() {
        return pastel() ? STORY_RING : STORY_RING_VIVID;
    }

    private Drawable headerRipple() {
        GradientDrawable mask = new GradientDrawable();
        mask.setShape(GradientDrawable.OVAL);
        mask.setColor(0xFFFFFFFF);
        return new android.graphics.drawable.RippleDrawable(ColorStateList.valueOf(withAlpha(headerInk(), 40)), null, mask);
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    private View buildPulseBrand() {
        LinearLayout badge = new LinearLayout(this);
        badge.setGravity(Gravity.CENTER);
        badge.setContentDescription("chatPuls");
        // Лого — только текст «chatPuls», без значка.
        TextView wordmark = text("chatPuls", 20, headerInk(), true);
        wordmark.setTypeface(android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD_ITALIC));
        this.brandText = wordmark;
        wordmark.setLetterSpacing(-0.01f);
        badge.addView(wordmark);
        return badge;
    }

    private boolean isChatsPage() {
        return this.page == 0 && this.allChatsTab == 0;
    }

    private void selectProfileTab(int section) {
        if (section == PROFILE_CHATS) {
            if (!isChatsPage()) {
                showMainMessages();
            }
        } else if (this.page != 6 || this.feedSection != section) {
            this.feedSection = section;
            openPage(6);
        }
    }

    private void buildCallFilters(LinearLayout root) {
        this.callFilterStrip = new HorizontalScrollView(this);
        this.callFilterStrip.setHorizontalScrollBarEnabled(false);
        this.callFilterStrip.setClipToPadding(false);
        this.callFilterStrip.setPadding(dp(6.0f), dp(2.0f), dp(6.0f), 0);
        this.callFilterStrip.setBackground(tabDivider());
        LinearLayout filters = new LinearLayout(this);
        this.callFilterStrip.addView(filters, new FrameLayout.LayoutParams(-2, -2));
        for (final CallFilter filter : VISIBLE_CALL_FILTERS) {
            TextView choice = tabLabel(filter.label, false);
            choice.setFocusable(true);
            choice.setOnClickListener(v -> {
                if (this.callFilter == filter) {
                    return;
                }
                this.callFilter = filter;
                renderCallFilters();
                showCallHistory();
                this.scroll.scrollTo(0, 0);

            });
            filters.addView(choice, new LinearLayout.LayoutParams(-2, dp(44.0f)));
            this.callFilterChoices[filter.ordinal()] = choice;
        }
        root.addView(this.callFilterStrip, new LinearLayout.LayoutParams(-1, -2));
    }

    private void renderCallFilters() {
        boolean visible = false; // фильтры заменены разделами внутри списка
        this.callFilterStrip.setVisibility(visible ? View.VISIBLE : View.GONE);
        if (visible) {
            int i = 0;
            while (i < this.callFilterChoices.length) {
                TextView choice = this.callFilterChoices[i];
                if (choice == null) {
                    i++;
                    continue;
                }
                boolean selected = i == this.callFilter.ordinal();
                choice.setSelected(selected);
                int color = selected ? accent() : muted();
                choice.setTextColor(color);
                for (Drawable d : choice.getCompoundDrawablesRelative()) {
                    if (d != null) {
                        d.setTint(color);
                    }
                }
                choice.setBackground(selected ? tabUnderline() : null);
                i++;
            }
        }
    }

    /** Звонки: вкладки-пилюли (Все · Пропущенные · Входящие · Исходящие), внутри — разделы по дням. */
    private void showCallHistory() {
        this.content.removeAllViews();
        this.callFilter = CallFilter.ALL;
        // Разделы по типу звонка (без «Сегодня/Вчера»): дата — справа в строке.
        List<CallHistory.Entry> missed = new ArrayList<>();
        List<CallHistory.Entry> incoming = new ArrayList<>();
        List<CallHistory.Entry> outgoing = new ArrayList<>();
        for (CallHistory.Entry entry : this.callHistory.entries(owner())) {
            if (CallFilter.MISSED.matches(entry)) {
                missed.add(entry);
            } else if (entry.incoming()) {
                incoming.add(entry);
            } else {
                outgoing.add(entry);
            }
        }
        if (missed.isEmpty() && incoming.isEmpty() && outgoing.isEmpty()) {
            emptyState(this.content, R.drawable.ic_audio_call, CallFilter.ALL.empty, null, null);
            return;
        }
        addCallSection("Пропущенные", 0, 0, missed);
        addCallSection("Входящие", 0, 0, incoming);
        addCallSection("Исходящие", 0, 0, outgoing);
    }

    private void addCallSection(String title, int icon, int tint, List<CallHistory.Entry> entries) {
        if (entries.isEmpty()) {
            return;
        }
        TextView header = text(title + "  ·  " + entries.size(), 13, muted(), true);
        header.setPadding(dp(4.0f), dp(10.0f), 0, dp(6.0f));
        this.content.addView(header);
        LinearLayout group = column();
        group.setBackground(card());
        group.setClipToOutline(true);
        LinearLayout.LayoutParams groupParams = new LinearLayout.LayoutParams(-1, -2);
        groupParams.bottomMargin = dp(12.0f);
        this.content.addView(group, groupParams);
        for (int i = 0; i < entries.size(); i++) {
            CallHistory.Entry entry = entries.get(i);
            if (i > 0) {
                View line = new View(this);
                line.setBackgroundColor(surfaceOutline());
                LinearLayout.LayoutParams lineParams = new LinearLayout.LayoutParams(-1, 1);
                lineParams.setMarginStart(dp(62.0f));
                group.addView(line, lineParams);
            }
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12.0f), 0, dp(14.0f), 0);
            FrameLayout badge = new FrameLayout(this);
            GradientDrawable round = new GradientDrawable();
            round.setShape(GradientDrawable.OVAL);
            round.setColor(secondaryContainer());
            badge.setBackground(round);
            // Иконка по типу звонка: пропущенный — красная трубка, входящий — стрелка вниз, исходящий — вверх.
            boolean missed = CallFilter.MISSED.matches(entry);
            int rowIcon = missed ? R.drawable.ic_call_decline : entry.incoming() ? R.drawable.ic_arrow_down : R.drawable.ic_arrow_up;
            int rowTint = missed ? 0xFFE5484D : accent();
            ImageView picture = new ImageView(this);
            picture.setImageResource(rowIcon);
            picture.setImageTintList(ColorStateList.valueOf(rowTint));
            badge.addView(picture, new FrameLayout.LayoutParams(dp(18.0f), dp(18.0f), Gravity.CENTER));
            LinearLayout.LayoutParams badgeParams = new LinearLayout.LayoutParams(dp(38.0f), dp(38.0f));
            badgeParams.setMarginEnd(dp(12.0f));
            row.addView(badge, badgeParams);
            LinearLayout texts = column();
            texts.addView(text(entry.peer(), 15, missed ? rowTint : ink(), true));
            texts.addView(text((entry.incoming() ? "Входящий" : "Исходящий") + " · " + entry.outcome().label, 12, muted(), false));
            row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1.0f));
            row.addView(text(chatListTime(entry.time()), 12, muted(), false)); // сегодня — время, раньше — «Вчера», день недели или дата
            group.addView(row, new LinearLayout.LayoutParams(-1, dp(60.0f)));
        }
    }

    private boolean isMainPage() {
        return this.page == 0 || this.page == 6 || this.page == 1 || this.page == 4 || this.page == 7;
    }

    /**
     * Свайп по содержимому: сначала листает вкладки раздела (Все чаты/Архив, Лента/Рекомендации,
     * категории сообществ), на краю — переходит к соседнему разделу дока.
     */
    private void swipeMainPage(int direction) {
        int current = currentNavServer();
        if (current == NAV_CHATS && this.page == 0) {
            if (direction < 0 && this.chatFilter == 2) {
                selectHeaderFilter(0);
                return;
            }
        }
        if (current == NAV_PROFILE && this.page == 6 && this.feedSection == PROFILE_RECS && this.openProfile == null && !this.friendsOpen) {
            int next = this.feedFilter + direction;
            if (next >= 0 && next < FEED_TABS.length) {
                this.feedFilter = next;
                render();
                return;
            }
            if (direction > 0) {
                return;
            }
            // С «Все» свайп вправо возвращает на «Вы» (ниже, общим путём).
        }
        if (current == NAV_COMMUNITIES && this.page == 4 && this.openedCommunity != null) {
            return; // внутри сообщества свайп ничего не листает
        }
        if (current == NAV_COMMUNITIES && this.page == 4 && this.openedCommunity == null) {
            int next = this.communityCategory + direction;
            if (next >= -1 && next < COMMUNITY_CATEGORIES.length) {
                selectCommunityCategory(next);
                return;
            }
        }
        final List<NavCheck> checks = new ArrayList<>();
        final List<Runnable> opens = new ArrayList<>();
        buildChannels(current, new ChannelSink() {
            @Override
            public void group(String label) {
            }

            @Override
            public void channel(String glyph, String label, NavCheck active, Runnable open) {
                checks.add(active);
                opens.add(open);
            }
        });
        if (checks.size() > 1) {
            int active = -1;
            for (int i = 0; i < checks.size(); i++) {
                if (checks.get(i).active()) {
                    active = i;
                    break;
                }
            }
            int next = active + direction;
            if (active >= 0 && next >= 0 && next < opens.size()) {
                opens.get(next).run();
                return;
            }
        }
        // На краю вкладок дальше не листаем: разделы дока переключаются только нажатием на док
        // (иначе вместе с внутренними страницами «уезжали» и основные).
    }

    private void selectHeaderFilter(int filter) {
        if (this.chatFilter == filter) {
            return;
        }
        this.chatFilter = filter;
        render();
    }

    final class SlidingTabs extends FrameLayout {
        private final Rect bounds;
        private final GradientDrawable pill;
        private ValueAnimator slide;

        SlidingTabs(GradientDrawable pill) {
            super(MainActivity.this);
            this.bounds = new Rect();
            this.pill = pill;
            setWillNotDraw(false);
        }

        void moveTo(final View tab, boolean animate) {
            SlidingTabs slidingTabs;
            View tab2;
            if (tab.getWidth() == 0) {
                return;
            }
            if (this.slide != null) {
                this.slide.cancel();
            }
            if (!animate) {
                slidingTabs = this;
                tab2 = tab;
            } else {
                if (!this.bounds.isEmpty()) {
                    final int fromLeft = this.bounds.left;
                    final int fromRight = this.bounds.right;
                    final int fromTop = this.bounds.top;
                    final int fromBottom = this.bounds.bottom;
                    this.slide = ValueAnimator.ofFloat(0.0f, 1.0f);
                    this.slide.setDuration(180L);
                    this.slide.addUpdateListener(animation -> {
                            float progress = animation.getAnimatedFraction();
                            int left = Math.round((tab.getLeft() - fromLeft) * progress) + fromLeft;
                            int right = Math.round((tab.getRight() - fromRight) * progress) + fromRight;
                            int top = Math.round((tab.getTop() - fromTop) * progress) + fromTop;
                            int bottom = Math.round((tab.getBottom() - fromBottom) * progress) + fromBottom;
                            this.bounds.set(left, top, right, bottom);
                            invalidate();

                    });
                    this.slide.start();
                    return;
                }
                slidingTabs = this;
                tab2 = tab;
            }
            slidingTabs.bounds.set(tab2.getLeft(), tab2.getTop(), tab2.getRight(), tab2.getBottom());
            invalidate();
        }

        boolean underline;

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (this.underline && !this.bounds.isEmpty()) {
                // Вкладки M3: полоска под текстом вместо заливки.
                int inset = dp(10.0f);
                this.pill.setBounds(this.bounds.left + inset, this.bounds.bottom - dp(3.0f), this.bounds.right - inset, this.bounds.bottom);
            } else {
                this.pill.setBounds(this.bounds);
            }
            this.pill.draw(canvas);
        }
    }

    final class AlphabetRail extends LinearLayout {
        private static final String LABELS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ#";
        private int lastIndex;
        private final TextView[] letters;
        private final View[] targets;

        AlphabetRail() {
            super(MainActivity.this);
            this.targets = new View[LABELS.length()];
            this.letters = new TextView[LABELS.length()];
            this.lastIndex = -1;
            setOrientation(LinearLayout.VERTICAL);
            setPadding(0, MainActivity.this.dp(4.0f), 0, MainActivity.this.dp(4.0f));
            setContentDescription("Алфавитная прокрутка");
            for (int i = 0; i < LABELS.length(); i++) {
                final int index = i;
                TextView letter = MainActivity.this.text("•", 9, MainActivity.this.ink(), true);
                letter.setContentDescription(String.valueOf(LABELS.charAt(i)));
                letter.setGravity(Gravity.CENTER);
                letter.setOnClickListener(view -> MainActivity.AlphabetRail.this.jumpToLetter(index, view));
                this.letters[i] = letter;
                addView(letter, new LinearLayout.LayoutParams(-1, 0, 1.0f));
            }
        }

        public void jumpToLetter(int index, View view) {
            jumpTo(index);
        }

        static int bucket(String name) {
            int letter = name.isEmpty() ? -1 : Character.toUpperCase(name.charAt(0)) - 'A';
            if (letter < 0 || letter >= 26) {
                return 26;
            }
            return letter;
        }

        void bind(LinearLayout rows, List<String> names) {
            Arrays.fill(this.targets, (Object) null);
            for (int i = 0; i < names.size(); i++) {
                int letter = bucket(names.get(i));
                if (this.targets[letter] == null) {
                    this.targets[letter] = rows.getChildAt(i);
                }
            }
            for (int i2 = 0; i2 < this.letters.length; i2++) {
                this.letters[i2].setEnabled(this.targets[i2] != null);
                this.letters[i2].setAlpha(this.targets[i2] != null ? 1.0f : 0.4f);
            }
            MainActivity.this.refreshScrollControls();
        }

        private void jumpTo(int index) {
            View target = this.targets[index];
            if (target == null) {
                return;
            }
            Rect position = new Rect();
            target.getDrawingRect(position);
            MainActivity.this.scroll.offsetDescendantRectToMyCoords(target, position);
            MainActivity.this.scroll.scrollTo(0, position.top);
        }

        @Override
        public boolean onInterceptTouchEvent(MotionEvent event) {
            return event.getActionMasked() == 0 || super.onInterceptTouchEvent(event);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            int index;
            switch (event.getActionMasked()) {
                case 0:
                    showMarker(-1);
                    getParent().requestDisallowInterceptTouchEvent(true);
                    break;
                case 1:
                case 2:
                    break;
                case 3:
                    showMarker(-1);
                    return true;
                default:
                    return super.onTouchEvent(event);
            }
            int height = (getHeight() - getPaddingTop()) - getPaddingBottom();
            if (height > 0 && this.lastIndex != (index = Math.max(0, Math.min(this.letters.length - 1, (int) (((event.getY() - getPaddingTop()) * this.letters.length) / height))))) {
                jumpTo(index);
                showMarker(index);
            }
            if (event.getActionMasked() == 1) {
                showMarker(-1);
            }
            return true;
        }

        private void showMarker(int index) {
            if (this.lastIndex >= 0) {
                this.letters[this.lastIndex].setText("•");
            }
            if (index >= 0) {
                this.letters[index].setText(String.valueOf(LABELS.charAt(index)));
            }
            this.lastIndex = index;
        }
    }

    private void buildFeedDrawer(FrameLayout windowContent, int background) {
        this.feedOverlay = new FrameLayout(this);
        this.feedOverlay.setBackgroundColor(Integer.MIN_VALUE);
        this.feedOverlay.setOnClickListener(v -> hideFeedDrawer());
        this.feedOverlay.setVisibility(View.GONE);
        windowContent.addView(this.feedOverlay, new FrameLayout.LayoutParams(-1, -1));
        this.feedPanel = column();
        this.feedPanel.setClickable(true);
        this.feedPanel.setBackgroundColor(background);
        FrameLayout.LayoutParams panelParams = new FrameLayout.LayoutParams(-1, -1, Gravity.LEFT);
        this.feedOverlay.addView(this.feedPanel, panelParams);
        this.feedHeader = new LinearLayout(this);
        this.feedHeader.setGravity(Gravity.CENTER_VERTICAL);
        this.feedHeader.setPadding(dp(12.0f), dp(12.0f), dp(12.0f), dp(12.0f));
        this.feedHeader.setBackground(headerSurface());
        this.feedPanel.addView(this.feedHeader, new LinearLayout.LayoutParams(-1, -2));
        this.drawerTitle = text("Лента", 20, headerInk(), true);
        this.drawerTitle.setGravity(Gravity.CENTER);
        this.feedHeader.addView(this.drawerTitle, new LinearLayout.LayoutParams(0, -2, 1.0f));
        this.drawerClose = iconOnly(headerControl(""), R.drawable.ic_close, 20, headerInk());
        this.drawerClose.setOnClickListener(v -> hideFeedDrawer());
        this.feedHeader.addView(this.drawerClose, new LinearLayout.LayoutParams(dp(40.0f), dp(40.0f)));
        buildNotificationTabs();
        ScrollView feedScroll = new ScrollView(this);
        this.feedScroll = feedScroll;
        this.feedPanel.addView(feedScroll, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        // Навигатор в стиле Discord: слева вертикальная колонка разделов, справа — их «каналы».
        this.navigator = new LinearLayout(this);
        this.navigator.setBaselineAligned(false);
        this.navigator.setVisibility(View.GONE);
        this.feedPanel.addView(this.navigator, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        this.feedContent = column();
        this.feedContent.setPadding(dp(16.0f), dp(12.0f), dp(16.0f), dp(12.0f));
        feedScroll.addView(this.feedContent, new FrameLayout.LayoutParams(-1, -2));
    }

    private void buildNotificationTabs() {
        this.notificationTabs = new SlidingTabs(accentPill(22));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(dp(16.0f), dp(8.0f), dp(16.0f), 0);
        this.feedPanel.addView(this.notificationTabs, params);
        LinearLayout row = new LinearLayout(this);
        row.setPadding(dp(3.0f), dp(3.0f), dp(3.0f), dp(3.0f));
        this.notificationTabs.addView(row, new FrameLayout.LayoutParams(-1, -2));
        this.alertsChoice = allChatsChoice(row, "Уведомления", 13, 0, () -> selectNotificationTab(false));
        this.eventsChoice = allChatsChoice(row, "События", 13, 0, () -> selectNotificationTab(true));
        row.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            if (right - left != oldRight - oldLeft) {
                this.notificationTabs.moveTo(this.eventsSelected ? this.eventsChoice : this.alertsChoice, false);
            }

        });
    }

    private void selectNotificationTab(boolean events) {
        if (this.eventsSelected == events) {
            return;
        }
        this.eventsSelected = events;
        this.notificationTabs.moveTo(events ? this.eventsChoice : this.alertsChoice, true);
        renderFeedDrawer();
    }

    public void showFeedDrawer(boolean animate) {
        showDrawer(false, animate);
    }

    private void showDrawer(boolean notifications, boolean animate) {
        this.notificationDrawer = notifications;
        this.feedOpen = true;
        this.feedOverlay.setVisibility(View.VISIBLE);
        ((ViewGroup) this.feedOverlay.getParent()).getChildAt(0).setImportantForAccessibility(4);
        renderFeedDrawer();
        this.feedPanel.animate().cancel();
        if (!animate || !notifications) {
            this.feedPanel.setTranslationX(0.0f);
        } else {
            this.feedPanel.setTranslationX(-this.feedOverlay.getWidth());
            this.feedPanel.animate().translationX(0.0f).setDuration(220L).start();
        }
    }

    private void hideFeedDrawer() {
        if (this.feedOpen) {
            this.feedOpen = false;
            this.feedPanel.animate().cancel();
            // Главная страница навигатора меняется на раздел сразу, без выезда в сторону.
            this.feedPanel.animate().translationX(this.notificationDrawer ? -this.feedPanel.getWidth() : 0.0f)
                    .setDuration(this.notificationDrawer ? 170L : 0L).withEndAction(() -> {
                if (!this.feedOpen) {
                    this.feedOverlay.setVisibility(View.GONE);
                    if (this.peer != null) {
                        refreshMessages();
                    }
                    ((ViewGroup) this.feedOverlay.getParent()).getChildAt(0).setImportantForAccessibility(0);
                }

            }).start();
        }
    }

    private void renderFeedDrawer() {
        this.drawerTitle.setText(this.notificationDrawer ? "Центр уведомлений" : "chatPuls");
        this.drawerClose.setContentDescription(this.notificationDrawer ? "Закрыть центр уведомлений" : "Закрыть навигацию");
        this.drawerClose.setText("×");
        // Навигатор — это главная страница, а не выезжающее меню: закрывать его нечем, уйти можно только кнопкой раздела.
        this.drawerClose.setVisibility(this.notificationDrawer ? View.VISIBLE : View.GONE);
        this.drawerTitle.setGravity(this.notificationDrawer ? Gravity.CENTER : Gravity.CENTER_VERTICAL | Gravity.START);
        this.drawerTitle.setPadding(this.notificationDrawer ? 0 : dp(8.0f), 0, 0, 0);
        this.drawerTitle.setTextSize(this.notificationDrawer ? 20 : 24);
        this.notificationTabs.setVisibility(this.notificationDrawer ? View.VISIBLE : View.GONE);
        this.feedScroll.setVisibility(this.notificationDrawer ? View.VISIBLE : View.GONE);
        this.navigator.setVisibility(this.notificationDrawer ? View.GONE : View.VISIBLE);
        this.feedContent.removeAllViews();
        if (!this.notificationDrawer) {
            this.navServer = currentNavServer();
            renderNavigator();
            return;
        }
        this.alertsChoice.setSelected(!this.eventsSelected);
        this.alertsChoice.setTextColor(this.eventsSelected ? ink() : onAccent());
        this.eventsChoice.setSelected(this.eventsSelected);
        this.eventsChoice.setTextColor(this.eventsSelected ? onAccent() : ink());
        newCard(this.feedContent).addView(text(this.eventsSelected ? "Событий пока нет." : "Уведомлений пока нет.", 15, muted(), false));
    }

    // ---- Навигатор в стиле Discord (мобильная версия) ----
    // Слева — вертикальная колонка «серверов» (разделов Pulse), справа — список их «каналов»:
    // Лента, Альбом, Рекомендации и т. д. Открывается свайпом от левого края или кнопкой ☰.

    private static final String[] NAV_TITLES = {"Профиль", "Чаты", "Контакты", "Звонки", "Каналы", "Сообщества", "Клипы", "Уведомления", "Настройки"};
    private static final int[] NAV_ICONS = {R.drawable.ic_feed_profile, R.drawable.ic_pulse_mark, R.drawable.ic_contacts,
            R.drawable.ic_audio_call, R.drawable.ic_feed_channels, R.drawable.ic_community_rail, R.drawable.ic_video_call,
            R.drawable.ic_notification_bell, 0};
    private static final int NAV_PROFILE = 0;
    private static final int NAV_CHATS = 1;
    private static final int NAV_CONTACTS = 2;
    private static final int NAV_CALLS = 3;
    private static final int NAV_CHANNELS = 4;
    private static final int NAV_COMMUNITIES = 5;
    private static final int NAV_CLIPS = 6;
    private static final int NAV_ALERTS = 7;
    private static final int NAV_SETTINGS = 8;

    private interface NavCheck {
        boolean active();
    }

    private int currentNavServer() {
        switch (this.page) {
            case 1:
                return NAV_CHATS;
            case 2:
                return NAV_SETTINGS;
            case 4:
                return NAV_COMMUNITIES;
            case 5:
                return NAV_CLIPS;
            case 6:
                return NAV_PROFILE;
            case 7:
                return NAV_CALLS;
            default:
                return this.allChatsTab == 3 ? NAV_COMMUNITIES : NAV_CHATS;
        }
    }

    private void renderNavigator() {
        this.navigator.removeAllViews();
        // Левая колонка: круглые иконки разделов, у выбранного — акцентная полоска слева, как в Discord.
        ScrollView railScroll = new ScrollView(this);
        railScroll.setVerticalScrollBarEnabled(false);
        railScroll.setBackgroundColor(containerLow());
        LinearLayout rail = column();
        rail.setGravity(Gravity.CENTER_HORIZONTAL);
        rail.setPadding(0, dp(10.0f), 0, dp(10.0f));
        railScroll.addView(rail, new FrameLayout.LayoutParams(-1, -2));
        this.navigator.addView(railScroll, new LinearLayout.LayoutParams(dp(76.0f), -1));
        for (int i = 0; i < NAV_TITLES.length; i++) {
            if (i == NAV_CHANNELS || i == NAV_CLIPS) {
                continue; // каналов нет, клипы скрыты
            }
            final int server = i;
            boolean selected = server == this.navServer;
            FrameLayout item = new FrameLayout(this);
            item.setContentDescription(NAV_TITLES[i]);
            item.setTooltipText(NAV_TITLES[i]);
            item.setFocusable(true);
            item.setOnClickListener(v -> {
                this.navServer = server;
                renderNavigator();
            });
            View marker = new View(this);
            marker.setBackground(surface(ink(), 3, 0));
            marker.setVisibility(selected ? View.VISIBLE : View.INVISIBLE);
            item.addView(marker, new FrameLayout.LayoutParams(dp(4.0f), dp(36.0f), Gravity.LEFT | Gravity.CENTER_VERTICAL));
            FrameLayout bubble = new FrameLayout(this);
            bubble.setBackground(selected ? accentPill(16) : glass(26));
            int tint = selected ? onAccent() : ink();
            if (NAV_ICONS[i] != 0) {
                ImageView icon = new ImageView(this);
                icon.setImageResource(NAV_ICONS[i]);
                icon.setImageTintList(ColorStateList.valueOf(tint));
                bubble.addView(icon, new FrameLayout.LayoutParams(dp(24.0f), dp(24.0f), Gravity.CENTER));
            } else {
                TextView glyph = text("⚙", 22, tint, true);
                glyph.setGravity(Gravity.CENTER);
                bubble.addView(glyph, new FrameLayout.LayoutParams(-1, -1));
            }
            item.addView(bubble, new FrameLayout.LayoutParams(dp(52.0f), dp(52.0f), Gravity.CENTER));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(60.0f));
            if (i == 1) {
                // Разделитель после профиля — как между личными сообщениями и серверами в Discord.
                View line = new View(this);
                line.setBackgroundColor(surfaceOutline());
                LinearLayout.LayoutParams lineParams = new LinearLayout.LayoutParams(dp(32.0f), dp(2.0f));
                lineParams.setMargins(0, dp(4.0f), 0, dp(4.0f));
                rail.addView(line, lineParams);
            }
            rail.addView(item, params);
        }

        // Правая часть: название раздела и его «каналы».
        ScrollView channelsScroll = new ScrollView(this);
        LinearLayout channels = column();
        channels.setPadding(dp(10.0f), dp(12.0f), dp(12.0f), dp(16.0f));
        channelsScroll.addView(channels, new FrameLayout.LayoutParams(-1, -2));
        this.navigator.addView(channelsScroll, new LinearLayout.LayoutParams(0, -1, 1.0f));
        TextView title = text(NAV_TITLES[this.navServer], 20, ink(), true);
        title.setPadding(dp(8.0f), 0, 0, dp(10.0f));
        channels.addView(title);
        buildChannels(this.navServer, new ChannelSink() {
            @Override
            public void group(String label) {
                navGroup(channels, label);
            }

            @Override
            public void channel(String glyph, String label, NavCheck active, Runnable open) {
                navChannel(channels, glyph, label, active, open);
            }
        });
    }

    private interface ChannelSink {
        void group(String label);

        void channel(String glyph, String label, NavCheck active, Runnable open);
    }

    /** «Каналы» раздела: используются и в навигаторе, и в полоске над содержимым, и для кнопок колонки слева. */
    private void buildChannels(int server, ChannelSink sink) {
        switch (server) {
            case NAV_PROFILE:
                sink.group("Моя страница");
                // «Вы» — своя страница (баннер, галерея, мои записи); «Лента» — истории, люди и рекомендации.
                sink.channel("#", "Вы", () -> this.page == 6 && this.feedSection == PROFILE_FEED && !this.friendsOpen, () -> selectProfileTab(PROFILE_FEED));
                sink.channel("☆", "Лента", () -> this.page == 6 && this.feedSection == PROFILE_RECS && !this.friendsOpen, () -> selectProfileTab(PROFILE_RECS));
                // «Друзья» — счётчик на карточке профиля. Каналов нет — только сообщества.
                break;
            case NAV_CHATS:
                sink.group("Личные сообщения");
                sink.channel("#", "Все чаты", () -> isChatsPage() && this.chatFilter != 2, this::showMainMessages);
                break;
            case NAV_CONTACTS:
                sink.group("Люди");
                sink.channel("#", "Все контакты", () -> this.page == 1, () -> selectAllChatsTab(4));
                sink.channel("+", "Новый контакт", () -> false, () -> {
                    selectAllChatsTab(4);
                    newChat();
                });
                break;
            case NAV_CALLS:
                sink.group("История звонков");
                for (final CallFilter filter : VISIBLE_CALL_FILTERS) {
                    sink.channel(filter == CallFilter.ALL ? "#" : "·", filter.label,
                            () -> this.page == 7 && this.callFilter == filter, () -> {
                                this.callFilter = filter;
                                if (this.page == 7) {
                                    render();
                                } else {
                                    selectAllChatsTab(6);
                                }
                            });
                }
                break;
            case NAV_CHANNELS:
                sink.group("Каналы");
                sink.channel("#", "Все каналы", () -> this.page == 0 && this.allChatsTab == 2, () -> selectAllChatsTab(2));
                break;
            case NAV_COMMUNITIES:
                sink.group("Сообщества");
                // Категории — вкладками под плашкой поиска (addCommunityTabs), не в полосе под шапкой.
                sink.channel("#", "Все", () -> this.page == 4, () -> selectCommunityCategory(-1));
                break;
            case NAV_ALERTS:
                sink.group("Центр уведомлений");
                sink.channel("#", "Уведомления", () -> false, () -> {
                    this.eventsSelected = false;
                    showDrawer(true, false);
                });
                sink.channel("#", "События", () -> false, () -> {
                    this.eventsSelected = true;
                    showDrawer(true, false);
                });
                break;
            default:
                sink.group("Настройки");
                // Вкладок нет: Приложение, Аккаунт и Сервер — разделы на одной странице.
                sink.channel("#", "Настройки", () -> this.page == 2, () -> openPage(2));
                break;
        }
    }

    private void renderSideRail(boolean visible) {
        this.sideRailScroll.setVisibility(visible ? View.VISIBLE : View.GONE);
        this.channelStrip.setVisibility(View.GONE);
        if (!visible) {
            return;
        }
        int current = currentNavServer();
        this.sideRail.removeAllViews();
        // Все разделы стараются уместиться в один ряд; если экран узкий — док прокручивается.
        int dockWidth = getResources().getDisplayMetrics().widthPixels - dp(12.0f) - dp(6.0f);
        final int dockItemWidth = Math.max(dp(44.0f), Math.min(dp(76.0f), dockWidth / DOCK.length));
        int unreadTotal = 0;
        for (int count : this.store.unreadByPeer(owner(), user()).values()) {
            unreadTotal += count;
        }
        for (int slot = 0; slot < DOCK.length; slot++) {
            final int i = DOCK[slot];
            final int server = i;
            boolean selected = server == current;
            FrameLayout item = new FrameLayout(this);
            item.setContentDescription(NAV_TITLES[i]);
            item.setTooltipText(NAV_TITLES[i]);
            item.setFocusable(true);
            item.setOnClickListener(v -> openNavServer(server));
            pop(item, 0.88f);
            FrameLayout bubble = new FrameLayout(this);
            bubble.setBackground(selected ? accentPill(14) : glass(14));
            int tint = selected ? onAccent() : ink();
            if (NAV_ICONS[i] != 0) {
                ImageView icon = new ImageView(this);
                icon.setImageResource(NAV_ICONS[i]);
                icon.setImageTintList(ColorStateList.valueOf(tint));
                bubble.addView(icon, new FrameLayout.LayoutParams(dp(22.0f), dp(22.0f), Gravity.CENTER));
            } else {
                TextView glyph = text("⚙", 20, tint, true);
                glyph.setGravity(Gravity.CENTER);
                bubble.addView(glyph, new FrameLayout.LayoutParams(-1, -1));
            }
            int bubbleSize = Math.min(dp(42.0f), dockItemWidth - dp(4.0f));
            item.addView(bubble, new FrameLayout.LayoutParams(bubbleSize, bubbleSize, Gravity.TOP | Gravity.CENTER_HORIZONTAL));
            // Подпись под иконкой — новичку сразу видно, где что.
            TextView caption = text(NAV_TITLES[i], 10, selected ? accent() : muted(), selected);
            caption.setSingleLine(true);
            caption.setEllipsize(TextUtils.TruncateAt.END);
            caption.setGravity(Gravity.CENTER);
            item.addView(caption, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
            if (selected && server != this.lastDockServer) {
                popIn(bubble, 0.8f);
            }
            if (server == NAV_CHATS && unreadTotal > 0) {
                TextView count = text(unreadTotal > 99 ? "99+" : String.valueOf(unreadTotal), 10, Color.WHITE, true);
                count.setGravity(Gravity.CENTER);
                count.setPadding(dp(5.0f), 0, dp(5.0f), 0);
                GradientDrawable badge = surface(0xFFE5484D, 9, 0);
                badge.setStroke(dp(2.0f), surfaceColor());
                count.setBackground(badge);
                count.setMinWidth(dp(18.0f));
                FrameLayout.LayoutParams countParams = new FrameLayout.LayoutParams(-2, dp(18.0f), Gravity.TOP | Gravity.END);
                countParams.setMargins(0, dp(2.0f), dp(2.0f), 0);
                item.addView(count, countParams);
                item.setContentDescription(NAV_TITLES[i] + ", непрочитанных: " + unreadTotal);
            }
            this.sideRail.addView(item, new LinearLayout.LayoutParams(dockItemWidth, dp(60.0f)));
        }
        this.lastDockServer = current;
        this.channelRow.removeAllViews();
        final int[] count = {0};
        final TextView[] activeTab = {null};
        // В профиле вкладки — пилюлями (заливка), в остальных разделах — с полоской под текстом.
        final boolean pills = current == NAV_PROFILE || current == NAV_CALLS; // в профиле и звонках — пилюли (пользователь выбрал их окончательно), в остальных разделах — полоска
        this.channelStrip.setBackground(pills ? null : tabDivider());
        this.channelStrip.setPadding(dp(pills ? 14.0f : 6.0f), dp(pills ? 10.0f : 2.0f), dp(pills ? 14.0f : 6.0f), dp(pills ? 4.0f : 0.0f));
        buildChannels(current, new ChannelSink() {
            @Override
            public void group(String label) {
            }

            @Override
            public void channel(String glyph, String label, NavCheck active, Runnable open) {
                boolean on = active.active();
                TextView chip = tabLabel(label, on);
                if (pills) {
                    int color = on ? onAccent() : ink();
                    chip.setTextColor(color);
                    for (Drawable d : chip.getCompoundDrawablesRelative()) {
                        if (d != null) {
                            d.setTint(color);
                        }
                    }
                    chip.setPadding(dp(16.0f), 0, dp(16.0f), 0);
                    chip.setBackground(on ? accentPill(20) : surface(secondaryContainer(), 20, 0));
                }
                chip.setFocusable(true);
                chip.setSelected(on);
                chip.setOnClickListener(v -> {
                    if (!pills) {
                        MainActivity.this.channelTabs.moveTo(chip, true);
                    }
                    open.run();
                });
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, dp(pills ? 40.0f : 44.0f));
                if (pills && MainActivity.this.channelRow.getChildCount() > 0) {
                    params.setMarginStart(dp(8.0f));
                }
                MainActivity.this.channelRow.addView(chip, params);
                if (on) {
                    activeTab[0] = chip;
                }
                count[0]++;
            }
        });
        // В чужом профиле и в списке друзей пилюли «Вы · Лента» не показываем — они путают.
        boolean foreignProfile = current == NAV_PROFILE && (this.openProfile != null || this.friendsOpen);
        // В профиле вкладки «Вы · Лента» — внутри страницы под поиском (как в «Сообществах»), полоса сверху не нужна.
        this.channelStrip.setVisibility(count[0] > 1 && !foreignProfile && current != NAV_PROFILE ? View.VISIBLE : View.GONE);
        if (activeTab[0] != null && !pills) {
            final TextView target = activeTab[0];
            this.channelRow.post(() -> {
                this.channelTabs.moveTo(target, false);
                this.channelStrip.smoothScrollTo(Math.max(0, target.getLeft() - dp(24.0f)), 0);
            });
        } else {
            this.channelTabs.bounds.setEmpty();
            this.channelTabs.invalidate();
        }
    }

    /** Вкладка: иконка слева, текст справа, без фона; выбранная — акцентом. */
    private TextView tabLabel(String label, boolean on) {
        int color = on ? accent() : muted();
        TextView tab = text(label, 14, color, true);
        tab.setGravity(Gravity.CENTER);
        tab.setSingleLine(true);
        tab.setPadding(dp(12.0f), 0, dp(12.0f), 0);
        pop(tab, 0.93f);
        int icon = tabIcon(label);
        if (icon != 0) {
            Drawable drawable = getDrawable(icon).mutate();
            drawable.setTint(color);
            drawable.setBounds(0, 0, dp(18.0f), dp(18.0f));
            tab.setCompoundDrawablesRelative(drawable, null, null, null);
            tab.setCompoundDrawablePadding(dp(7.0f));
        }
        return tab;
    }

    private static int tabIcon(String label) {
        switch (label) {
            case "Вы":
                return R.drawable.ic_feed_profile;
            case "Лента":
                return R.drawable.ic_pulse_mark;
            case "Рекомендации":
                return R.drawable.ic_star;
            case "Архив":
                return R.drawable.ic_archive;
            case "Каналы":
                return R.drawable.ic_feed_channels;
            case "Друзья":
                return R.drawable.ic_community_rail;
            case "Все чаты":
                return R.drawable.ic_chat_empty;
            case "Все клипы":
                return R.drawable.ic_video_call;
            case "Приложение":
                return R.drawable.ic_settings;
            case "Аккаунт":
                return R.drawable.ic_feed_profile;
            case "Сервер":
                return R.drawable.ic_server;
            case "Все":
                return R.drawable.ic_community_rail;
            case "Общение":
                return R.drawable.ic_chat_empty;
            case "Игры":
                return R.drawable.ic_star;
            case "Музыка":
                return R.drawable.ic_mic;
            case "Учёба":
                return R.drawable.ic_archive;
            case "Технологии":
                return R.drawable.ic_server;
            case "Спорт":
                return R.drawable.ic_pulse_mark;
            case "Пропущенные":
                return R.drawable.ic_call_decline;
            case "Входящие":
                return R.drawable.ic_arrow_down;
            case "Исходящие":
                return R.drawable.ic_arrow_up;
            default:
                return 0;
        }
    }

    private Drawable tabUnderline() {
        GradientDrawable bar = new GradientDrawable();
        bar.setColor(accent());
        bar.setCornerRadii(new float[]{dp(3.0f), dp(3.0f), dp(3.0f), dp(3.0f), 0, 0, 0, 0});
        LayerDrawable layer = new LayerDrawable(new Drawable[]{bar});
        layer.setLayerGravity(0, Gravity.BOTTOM | Gravity.FILL_HORIZONTAL);
        layer.setLayerHeight(0, dp(3.0f));
        layer.setLayerInsetLeft(0, dp(10.0f));
        layer.setLayerInsetRight(0, dp(10.0f));
        return layer;
    }

    /** Тонкая линия под полосой вкладок. */
    private Drawable tabDivider() {
        ColorDrawable line = new ColorDrawable(surfaceOutline());
        LayerDrawable layer = new LayerDrawable(new Drawable[]{line});
        layer.setLayerGravity(0, Gravity.BOTTOM | Gravity.FILL_HORIZONTAL);
        layer.setLayerHeight(0, dp(1.0f));
        return layer;
    }

    /** Нажатие на раздел в колонке слева — сразу открываем его первый «канал». */
    private void openNavServer(int server) {
        if (server == currentNavServer() && server != NAV_ALERTS) {
            this.scroll.smoothScrollTo(0, 0);
            return;
        }
        final Runnable[] first = {null};
        buildChannels(server, new ChannelSink() {
            @Override
            public void group(String label) {
            }

            @Override
            public void channel(String glyph, String label, NavCheck active, Runnable open) {
                if (first[0] == null) {
                    first[0] = open;
                }
            }
        });
        if (first[0] != null) {
            first[0].run();
        }
    }

    private void navGroup(LinearLayout parent, String label) {
        TextView group = text(label.toUpperCase(java.util.Locale.ROOT), 11, muted(), true);
        group.setLetterSpacing(0.06f);
        group.setPadding(dp(8.0f), dp(6.0f), 0, dp(6.0f));
        parent.addView(group);
    }

    private void navChannel(LinearLayout parent, String glyph, String label, NavCheck active, Runnable open) {
        boolean selected = active.active();
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(10.0f), 0, dp(10.0f), 0);
        row.setFocusable(true);
        row.setContentDescription(label);
        row.setBackground(new RippleDrawable(ColorStateList.valueOf(this.dark ? 0x33FFFFFF : 0x26303030),
                selected ? accentPill(12) : glass(12), null));
        int color = selected ? onAccent() : ink();
        TextView mark = text(glyph, 17, selected ? onAccent() : muted(), true);
        mark.setGravity(Gravity.CENTER);
        row.addView(mark, new LinearLayout.LayoutParams(dp(24.0f), -2));
        TextView name = text(label, 15, color, true);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        name.setPadding(dp(8.0f), 0, 0, 0);
        row.addView(name, new LinearLayout.LayoutParams(0, -2, 1.0f));
        row.setOnClickListener(v -> {
            hideFeedDrawer();
            open.run();
        });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(44.0f));
        params.bottomMargin = dp(6.0f);
        parent.addView(row, params);
    }

    private void refreshWall() {
        if (!this.feedOpen || this.notificationDrawer) {
            if (this.page == 6) {
                render();
                return;
            }
            return;
        }
        renderFeedDrawer();
    }

    // ---- Истории (кружки в стиле Instagram/Telegram под шапкой ленты) ----

    private static final int STORY_PICKER = 45;
    private static final long STORY_LIFETIME = 24L * 60 * 60 * 1000;
    // Кольцо историй в цветах акцента: синий → пурпурный.
    private static final int[] STORY_RING = {0xFF8EC5FF, 0xFFA6E9E6, 0xFFC9B8FF, 0xFFA6E9E6, 0xFF8EC5FF}; // пастельное кольцо

    private String storyKey() {
        return "story." + owner() + ".";
    }

    private boolean hasStory() {
        long time = this.preferences.getLong(storyKey() + "time", 0L);
        return !this.preferences.getString(storyKey() + "uri", "").isEmpty() && System.currentTimeMillis() - time < STORY_LIFETIME;
    }

    private ImageView storyArrow(boolean forward) {
        ImageView arrow = new ImageView(this);
        arrow.setImageResource(R.drawable.ic_back);
        arrow.setRotation(forward ? 180.0f : 0.0f);
        arrow.setImageTintList(ColorStateList.valueOf(ink()));
        arrow.setPadding(dp(6.0f), dp(6.0f), dp(6.0f), dp(6.0f));
        arrow.setBackground(surface(containerHigh(), 16, 0));
        arrow.setContentDescription(forward ? "Дальше" : "Назад");
        pop(arrow, 0.9f);
        return arrow;
    }

    private void showStories(LinearLayout parent) {
        HorizontalScrollView scroller = new HorizontalScrollView(this);
        scroller.setHorizontalScrollBarEnabled(false);
        scroller.setFillViewport(true);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_HORIZONTAL);
        row.setPadding(0, dp(2.0f), 0, dp(2.0f));
        scroller.addView(row, new FrameLayout.LayoutParams(-1, -2));
        // Кружки по центру, по бокам — стрелки «‹ ›» (листают на три кружка, видны только если есть куда листать).
        LinearLayout band = new LinearLayout(this);
        band.setGravity(Gravity.CENTER_VERTICAL);
        final ImageView left = storyArrow(false);
        final ImageView right = storyArrow(true);
        band.addView(left, new LinearLayout.LayoutParams(dp(32.0f), dp(32.0f)));
        band.addView(scroller, new LinearLayout.LayoutParams(0, -2, 1.0f));
        band.addView(right, new LinearLayout.LayoutParams(dp(32.0f), dp(32.0f)));
        left.setOnClickListener(v -> scroller.smoothScrollBy(-dp(228.0f), 0));
        right.setOnClickListener(v -> scroller.smoothScrollBy(dp(228.0f), 0));
        Runnable arrows = () -> {
            left.setAlpha(scroller.canScrollHorizontally(-1) ? 1.0f : 0.25f);
            right.setAlpha(scroller.canScrollHorizontally(1) ? 1.0f : 0.25f);
        };
        scroller.setOnScrollChangeListener((v, x, y, ox, oy) -> arrows.run());
        scroller.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> arrows.run());
        LinearLayout.LayoutParams scrollerParams = new LinearLayout.LayoutParams(-1, -2);
        scrollerParams.bottomMargin = dp(8.0f);
        parent.addView(band, scrollerParams);

        List<String> peers = this.store.chats(owner());
        for (int i = 0; i < peers.size() && i < 30; i++) {
            final String name = peers.get(i);
            // Тестовые собеседники (*_test) показываются с историей — как в Instagram.
            final boolean demoStory = demoFeed() && name.endsWith("_test");
            View bubble = storyBubble(chatAvatar(name), name, demoStory);
            bubble.setTag(name);
            bubble.setContentDescription(demoStory ? "История " + name : "Профиль " + name);
            bubble.setOnClickListener(v -> {
                hideFeedDrawer();
                if (demoStory) {
                    int res = name.startsWith("max") ? R.raw.demo_photo : R.raw.demo_story;
                    Bitmap image = BitmapFactory.decodeStream(getResources().openRawResource(res));
                    showStoryViewer(image, name, (Math.abs(name.hashCode()) % 50 + 5) + " мин назад · тест", 5000L);
                } else {
                    // Без истории круг открывает профиль, а не чат (написать можно из профиля, долгое нажатие — сразу чат).
                    showUserProfile(name);
                }
            });
            bubble.setOnLongClickListener(v -> {
                hideFeedDrawer();
                this.peer = name;
                this.page = 0;
                render();
                return true;
            });
            row.addView(bubble);
        }
        if (onlineAccount()) {
            loadServerStories(row);
        }
    }

    private View storyBubble(View avatar, String label, boolean active) {
        LinearLayout item = column();
        item.setGravity(Gravity.CENTER_HORIZONTAL);
        item.setPadding(dp(5.0f), 0, dp(5.0f), 0);
        item.setFocusable(true);
        item.setClickable(true);
        item.addView(storyCircle(avatar, active, false), new LinearLayout.LayoutParams(dp(64.0f), dp(64.0f)));
        TextView name = text(label, 11, active ? ink() : muted(), active);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        name.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(dp(68.0f), -2);
        nameParams.topMargin = dp(4.0f);
        item.addView(name, nameParams);
        return item;
    }

    private FrameLayout storyCircle(View avatar, boolean active, boolean addBadge) {
        FrameLayout holder = new FrameLayout(this);
        FrameLayout ring = new FrameLayout(this);
        GradientDrawable ringShape;
        if (active) {
            ringShape = new GradientDrawable();
            ringShape.setGradientType(GradientDrawable.SWEEP_GRADIENT);
            ringShape.setColors(storyRing());
        } else {
            ringShape = new GradientDrawable();
            ringShape.setColor(0);
            ringShape.setStroke(dp(1.5f), surfaceOutline());
        }
        ringShape.setShape(GradientDrawable.OVAL);
        ring.setBackground(ringShape);
        int gap = dp(active ? 2.5f : 3.0f);
        ring.setPadding(gap, gap, gap, gap);
        FrameLayout inner = new FrameLayout(this);
        GradientDrawable innerShape = new GradientDrawable();
        innerShape.setShape(GradientDrawable.OVAL);
        innerShape.setColor(surfaceColor());
        inner.setBackground(innerShape);
        int innerGap = dp(active ? 2.5f : 0.0f);
        inner.setPadding(innerGap, innerGap, innerGap, innerGap);
        avatar.setClipToOutline(true);
        GradientDrawable avatarShape = new GradientDrawable();
        avatarShape.setShape(GradientDrawable.OVAL);
        avatarShape.setColor(secondaryContainer());
        avatar.setBackground(avatarShape);
        inner.addView(avatar, new FrameLayout.LayoutParams(-1, -1));
        ring.addView(inner, new FrameLayout.LayoutParams(-1, -1));
        holder.addView(ring, new FrameLayout.LayoutParams(-1, -1));
        if (addBadge) {
            TextView plus = text("+", 14, onAccent(), true);
            plus.setGravity(Gravity.CENTER);
            plus.setIncludeFontPadding(false);
            GradientDrawable badge = accentPill(11);
            badge.setStroke(dp(2.0f), surfaceColor());
            plus.setBackground(badge);
            holder.addView(plus, new FrameLayout.LayoutParams(dp(22.0f), dp(22.0f), Gravity.END | Gravity.BOTTOM));
        }
        return holder;
    }

    private void pickStory() {
        Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*");
        try {
            startActivityForResult(picker, STORY_PICKER);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Выбор фото недоступен", Toast.LENGTH_SHORT).show();
        }
    }

    private void saveStory(Uri uri) {
        try {
            getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (SecurityException ignored) {
        }
        this.preferences.edit().putString(storyKey() + "uri", uri.toString()).putLong(storyKey() + "time", System.currentTimeMillis()).apply();
        if (onlineAccount()) {
            uploadStory(uri);
        } else {
            Toast.makeText(this, "История опубликована на 24 часа", Toast.LENGTH_SHORT).show();
        }
        refreshWall();
    }

    private void storyActions() {
        boolean mine = hasStory();
        String[] items = mine ? new String[]{"Смотреть", "Новая история", "Удалить историю"} : new String[]{"Добавить историю"};
        actionSheet("Моя история", items, (dialog, which) -> {
            if (!mine || which == 1) {
                pickStory();
            } else if (which == 0) {
                openStory();
            } else {
                this.preferences.edit().remove(storyKey() + "uri").remove(storyKey() + "time").apply();
                serverCall("/v1/stories/delete", new JSONObject(), result -> {
                }, null);
                refreshWall();
            }
        });
    }

    private void openStory() {
        Uri uri = Uri.parse(this.preferences.getString(storyKey() + "uri", ""));
        android.app.Dialog viewer = new android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        FrameLayout screen = new FrameLayout(this);
        screen.setBackgroundColor(Color.BLACK);
        ImageView picture = new ImageView(this);
        picture.setScaleType(ImageView.ScaleType.FIT_CENTER);
        try {
            picture.setImageURI(uri);
        } catch (SecurityException e) {
            Toast.makeText(this, "Нет доступа к фото истории", Toast.LENGTH_SHORT).show();
            return;
        }
        if (picture.getDrawable() == null) {
            Toast.makeText(this, "Фото истории недоступно", Toast.LENGTH_SHORT).show();
            return;
        }
        screen.addView(picture, new FrameLayout.LayoutParams(-1, -1));
        View track = new View(this);
        track.setBackgroundColor(0x55FFFFFF);
        FrameLayout.LayoutParams trackParams = new FrameLayout.LayoutParams(-1, dp(3.0f), Gravity.TOP);
        trackParams.setMargins(dp(10.0f), dp(14.0f), dp(10.0f), 0);
        screen.addView(track, trackParams);
        View progress = new View(this);
        progress.setBackgroundColor(Color.WHITE);
        progress.setPivotX(0.0f);
        progress.setScaleX(0.0f);
        screen.addView(progress, trackParams);
        long age = System.currentTimeMillis() - this.preferences.getLong(storyKey() + "time", 0L);
        TextView caption = text("Вы · " + DateUtils.getRelativeTimeSpanString(System.currentTimeMillis() - age, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS), 14, Color.WHITE, true);
        FrameLayout.LayoutParams captionParams = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.START);
        captionParams.setMargins(dp(14.0f), dp(26.0f), 0, 0);
        screen.addView(caption, captionParams);
        screen.setOnClickListener(v -> viewer.dismiss());
        viewer.setContentView(screen);
        viewer.show();
        progress.animate().scaleX(1.0f).setDuration(5000L).setInterpolator(new android.view.animation.LinearInterpolator()).withEndAction(() -> {
            if (viewer.isShowing()) {
                viewer.dismiss();
            }
        }).start();
    }

    private String wallProfileKey() {
        return "wall." + owner() + ".";
    }

    /** Вкладки профиля «Вы · Лента» — как категории в «Сообществах»: под поиском, с полоской под выбранной. */
    private void addProfileTabs() {
        LinearLayout row = new LinearLayout(this);
        row.setBackground(tabDivider());
        String[] labels = {"Вы", "Лента"};
        int[] sections = {PROFILE_FEED, PROFILE_RECS};
        for (int i = 0; i < 2; i++) {
            final int section = sections[i];
            boolean on = this.feedSection == section;
            TextView tab = tabLabel(labels[i], on);
            tab.setBackground(on ? tabUnderline() : null);
            tab.setOnClickListener(v -> selectProfileTab(section));
            row.addView(tab, new LinearLayout.LayoutParams(-2, dp(44.0f)));
        }
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(6.0f);
        this.content.addView(row, params);
    }

    private void showFeedPage() {
        if (this.feedSection != PROFILE_ALBUM && this.openFolder == null) {
            addProfileTabs(); // поиск — лупой в шапке

        }
        if (this.feedSection == PROFILE_ALBUM) {
            showAlbum();
        } else if (this.feedSection == PROFILE_RECS) {
            // «Лента», как в Instagram: истории, публикации друзей и подписок, публикации сообществ, люди.
            // Под основными пилюлями — вкладки ленты: Все · Подписки · Рекомендации · Лайки.
            addFeedTabs();
            showStories(this.content); // истории — внутри каждой пилюли (Все, Подписки, Рекомендации, Понравилось), сразу под ними
            if (this.feedFilter == FEED_LIKES) {
                TextView hint = text("Записи, на которые вы поставили реакцию", 13, muted(), false);
                hint.setPadding(dp(4.0f), dp(4.0f), 0, dp(4.0f));
                this.content.addView(hint);
                showSocialFeed(true, true, true);
            } else {
                showSocialFeed(this.feedFilter != FEED_RECS, this.feedFilter != FEED_FOLLOWING, false);
                if (this.feedFilter == FEED_RECS) { // люди — только в «Рекомендациях» и в «Друзьях», не в общей ленте
                    TextView people = text("Кого добавить", 13, muted(), true);
                    people.setPadding(dp(4.0f), dp(10.0f), 0, dp(6.0f));
                    this.content.addView(people);
                    showRecommendations();
                }
            }
        } else if (this.openFolder != null) {
            showFolder(this.openFolder);
        } else {
            showMyWall(this.content, true);
            showGallery();
            profileSectionHeader(this.content, "Записи");
            if (onlineAccount()) {
                // Новая запись — плавающей кнопкой «Что нового?» (openPostComposer), не карточкой.
                showServerFeed();
            } else {
                showWallPosts(true);
            }
            if (demoFeed()) {
                showMyDemoPosts();
            }
        }
    }

    // ---- Поиск по всему приложению: чаты, контакты, сообщения, стена, звонки ----

    private void buildSearchPanel(FrameLayout headerLine) {
        LinearLayout panel = new LinearLayout(this);
        panel.setGravity(Gravity.CENTER_VERTICAL);
        int inset = dp(getResources().getConfiguration().screenWidthDp >= 360 ? 14.0f : 10.0f);
        panel.setPadding(inset, dp(6.0f), inset, dp(6.0f));
        // Панель поиска перекрывает шапку, поэтому она почти непрозрачная — иначе под ней видны кнопки.
        panel.setBackground(barSurface(surfaceColor(), 80));
        panel.setVisibility(View.GONE);
        panel.setClickable(true);
        TextView back = iconOnly(headerControl(""), R.drawable.ic_back, 22, headerInk());
        back.setContentDescription("Закрыть поиск");
        back.setOnClickListener(v -> closeSearch());
        panel.addView(back, new LinearLayout.LayoutParams(dp(40.0f), dp(40.0f)));
        LinearLayout box = new LinearLayout(this);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(dp(12.0f), 0, dp(4.0f), 0);
        box.setBackground(surface(containerHigh(), 28, 0));
        LinearLayout.LayoutParams boxParams = new LinearLayout.LayoutParams(0, dp(44.0f), 1.0f);
        boxParams.setMarginStart(dp(6.0f));
        panel.addView(box, boxParams);
        ImageView lens = new ImageView(this);
        lens.setImageResource(R.drawable.ic_search);
        lens.setImageTintList(ColorStateList.valueOf(muted()));
        box.addView(lens, new LinearLayout.LayoutParams(dp(20.0f), dp(20.0f)));
        this.searchInput = new EditText(this);
        this.searchInput.setHint("Поиск: чаты, сообщения, стена…");
        this.searchInput.setHintTextColor(muted());
        this.searchInput.setTextColor(headerInk());
        this.searchInput.setTextSize(15);
        this.searchInput.setSingleLine(true);
        this.searchInput.setBackground(null);
        this.searchInput.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        this.searchInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        LinearLayout.LayoutParams inputParams = new LinearLayout.LayoutParams(0, -1, 1.0f);
        inputParams.setMarginStart(dp(8.0f));
        box.addView(this.searchInput, inputParams);
        TextView clear = text("×", 22, muted(), false);
        clear.setGravity(Gravity.CENTER);
        clear.setContentDescription("Очистить");
        clear.setOnClickListener(v -> this.searchInput.setText(""));
        box.addView(clear, new LinearLayout.LayoutParams(dp(36.0f), -1));
        this.searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable editable) {
                MainActivity.this.searchQuery = editable.toString().trim();
                MainActivity.this.handler.removeCallbacks(MainActivity.this.searchRefresh);
                MainActivity.this.handler.postDelayed(MainActivity.this.searchRefresh, 200L);
            }
        });
        headerLine.addView(panel, new FrameLayout.LayoutParams(-1, -1));
        this.searchPanel = panel;
    }

    private void openSearch() {
        this.searchMode = true;
        this.searchPanel.setVisibility(View.VISIBLE);
        this.searchPanel.setAlpha(0.0f);
        this.searchPanel.animate().alpha(1.0f).setDuration(140L).start();
        this.searchInput.setText(this.searchQuery);
        this.searchInput.requestFocus();
        android.view.inputmethod.InputMethodManager keyboard = getSystemService(android.view.inputmethod.InputMethodManager.class);
        if (keyboard != null) {
            keyboard.showSoftInput(this.searchInput, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
        }
        render();
    }

    private void closeSearch() {
        if (!this.searchMode) {
            return;
        }
        this.searchMode = false;
        this.searchQuery = "";
        this.handler.removeCallbacks(this.searchRefresh);
        android.view.inputmethod.InputMethodManager keyboard = getSystemService(android.view.inputmethod.InputMethodManager.class);
        if (keyboard != null) {
            keyboard.hideSoftInputFromWindow(this.searchInput.getWindowToken(), 0);
        }
        this.searchPanel.setVisibility(View.GONE);
        render();
    }

    private void openFromSearch(String name) {
        this.searchMode = false;
        this.searchQuery = "";
        android.view.inputmethod.InputMethodManager keyboard = getSystemService(android.view.inputmethod.InputMethodManager.class);
        if (keyboard != null) {
            keyboard.hideSoftInputFromWindow(this.searchInput.getWindowToken(), 0);
        }
        this.searchPanel.setVisibility(View.GONE);
        this.peer = name;
        this.page = 0;
        render();
    }

    /** Текст с подсвеченным совпадением. */
    private CharSequence highlight(String value, String query) {
        android.text.SpannableString result = new android.text.SpannableString(value);
        if (query.isEmpty()) {
            return result;
        }
        String lower = value.toLowerCase(Locale.ROOT);
        String needle = query.toLowerCase(Locale.ROOT);
        int index = lower.indexOf(needle);
        while (index >= 0) {
            result.setSpan(new android.text.style.StyleSpan(Typeface.BOLD), index, index + needle.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            result.setSpan(new android.text.style.ForegroundColorSpan(accent()), index, index + needle.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            index = lower.indexOf(needle, index + needle.length());
        }
        return result;
    }

    /** Отрывок вокруг совпадения, чтобы найденное слово было видно в одной строке. */
    private static String excerpt(String text, String query) {
        String flat = text.replace('\n', ' ');
        int index = flat.toLowerCase(Locale.ROOT).indexOf(query.toLowerCase(Locale.ROOT));
        if (index <= 30) {
            return flat;
        }
        return "…" + flat.substring(index - 25);
    }

    private TextView searchSection(String title) {
        TextView label = text(title, 13, muted(), true);
        label.setPadding(dp(4.0f), dp(10.0f), 0, dp(6.0f));
        this.content.addView(label);
        return label;
    }

    private LinearLayout searchRow(View leading, CharSequence title, CharSequence subtitle, Runnable open) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12.0f), dp(10.0f), dp(12.0f), dp(10.0f));
        row.setBackground(card());
        row.setFocusable(true);
        row.setClickable(true);
        if (open != null) {
            row.setOnClickListener(v -> open.run());
        }
        if (leading != null) {
            LinearLayout.LayoutParams leadingParams = new LinearLayout.LayoutParams(dp(36.0f), dp(36.0f));
            leadingParams.setMarginEnd(dp(10.0f));
            row.addView(leading, leadingParams);
        }
        LinearLayout texts = column();
        row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView first = text("", 15, ink(), true);
        first.setText(title);
        first.setSingleLine(true);
        first.setEllipsize(TextUtils.TruncateAt.END);
        texts.addView(first);
        if (subtitle != null) {
            TextView second = text("", 13, muted(), false);
            second.setText(subtitle);
            second.setMaxLines(2);
            second.setEllipsize(TextUtils.TruncateAt.END);
            texts.addView(second);
        }
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(8.0f);
        this.content.addView(row, params);
        return row;
    }

    private void showSearchResults() {
        this.content.removeAllViews();
        final String query = this.searchQuery;
        if (query.isEmpty()) {
            newCard().addView(text("Ищите по чатам, контактам, сообщениям, записям на стене и звонкам.", 14, muted(), false));
            return;
        }
        String needle = query.toLowerCase(Locale.ROOT);
        int found = 0;
        List<String> chats = new ArrayList<>();
        for (String name : this.store.chats(owner())) {
            if (name.toLowerCase(Locale.ROOT).contains(needle)) {
                chats.add(name);
            }
        }
        if (!chats.isEmpty()) {
            searchSection("Чаты и контакты");
            for (String name : chats) {
                searchRow(chatAvatar(name), highlight(name, query), this.store.isArchived(owner(), name) ? "в архиве" : null, () -> openFromSearch(name));
                found++;
            }
        }
        List<ChatStore.Message> messages = this.store.searchMessages(owner(), user(), query, 50);
        if (!messages.isEmpty()) {
            searchSection("Сообщения");
            for (ChatStore.Message message : messages) {
                final String peer = message.from().equals(user()) ? message.to() : message.from();
                String when = DateUtils.getRelativeTimeSpanString(message.time(), System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString();
                String who = message.from().equals(user()) ? "Вы → " + peer : peer;
                searchRow(chatAvatar(peer), who + " · " + when, highlight(excerpt(message.text(), query), query), () -> openFromSearch(peer));
                found++;
            }
        }
        org.json.JSONArray posts = wallPosts();
        boolean wallHeader = false;
        for (int i = 0; i < posts.length(); i++) {
            JSONObject post = posts.optJSONObject(i);
            if (post == null || !post.optString("text").toLowerCase(Locale.ROOT).contains(needle)) {
                continue;
            }
            if (!wallHeader) {
                searchSection("Записи на стене");
                wallHeader = true;
            }
            String when = DateUtils.getRelativeTimeSpanString(post.optLong("time"), System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString();
            searchRow(null, when, highlight(excerpt(post.optString("text"), query), query), () -> {
                this.searchMode = false;
                this.searchQuery = "";
                this.searchPanel.setVisibility(View.GONE);
                this.feedSection = PROFILE_FEED;
                selectAllChatsTab(5);
            });
            found++;
        }
        boolean callsHeader = false;
        for (CallHistory.Entry entry : this.callHistory.entries(owner())) {
            if (!entry.peer().toLowerCase(Locale.ROOT).contains(needle)) {
                continue;
            }
            if (!callsHeader) {
                searchSection("Звонки");
                callsHeader = true;
            }
            String details = (entry.incoming() ? "Входящий" : "Исходящий") + " · " + entry.outcome().label + " · "
                    + DateUtils.formatDateTime(this, entry.time(), DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_SHOW_TIME);
            searchRow(chatAvatar(entry.peer()), highlight(entry.peer(), query), details, () -> openFromSearch(entry.peer()));
            found++;
            if (found > 200) {
                break;
            }
        }
        if (found == 0) {
            newCard().addView(text("По запросу «" + query + "» ничего не нашлось.", 14, muted(), false));
        }
    }

    // ---- «Пульс дружбы» в клиенте: друзья, подписки, чужие профили, серверная лента и истории ----

    private static final String[] AUDIENCES = {"all", "friends", "close"};
    private static final String[] AUDIENCE_LABELS = {"Все подписчики", "Друзья", "Близкие 💗"};
    private String openProfile;
    private boolean friendsOpen;
    private int socialGeneration;
    private String wallAudience = "all";
    private String peopleQuery = "";

    interface JsonCallback {
        void accept(JSONObject result);
    }

    /** Запрос к серверу в фоне; ответ приходит на главный поток, только если экран не сменился. */
    /** Распаковывает фото из ответа сервера в фоне, чтобы лента не дёргалась при прокрутке. */
    private void warmImages(Object node, int depth) {
        if (node == null || depth > 4) {
            return;
        }
        if (node instanceof JSONObject) {
            JSONObject object = (JSONObject) node;
            JSONArray names = object.names();
            for (int i = 0; names != null && i < names.length(); i++) {
                String name = names.optString(i);
                Object value = object.opt(name);
                if (value instanceof String && ((String) value).length() > 256
                        && (name.equals("image") || name.equals("cover") || name.equals("avatar") || name.equals("photo"))) {
                    decodeBase64((String) value, name);
                } else {
                    warmImages(value, depth + 1);
                }
            }
        } else if (node instanceof JSONArray) {
            JSONArray array = (JSONArray) node;
            for (int i = 0; i < array.length() && i < 200; i++) {
                warmImages(array.opt(i), depth + 1);
            }
        }
    }

    private void serverCall(String path, JSONObject body, JsonCallback onResult, Runnable onError) {
        if (!onlineAccount()) {
            if (onError != null) {
                onError.run();
            }
            return;
        }
        final String base = this.preferences.getString("server", "");
        final String token = this.preferences.getString("token", "");
        final int generation = this.socialGeneration;
        this.worker.execute(() -> {
            JSONObject result = null;
            try {
                result = new PulseApi(base, token).request(path, body);
                warmImages(result, 0);
            } catch (Exception ignored) {
            }
            final JSONObject finalResult = result;
            this.handler.post(() -> {
                if (isDestroyed() || generation != this.socialGeneration) {
                    return;
                }
                if (finalResult != null) {
                    onResult.accept(finalResult);
                } else if (onError != null) {
                    onError.run();
                } else if (body != null) {
                    // Действие пользователя не прошло — не молчим.
                    Toast.makeText(this, "Не получилось: нет связи с сервером", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private static String levelLabel(String level) {
        switch (level) {
            case "close":
                return "Близкий";
            case "friend":
                return "Друг";
            case "following":
                return "Вы подписаны";
            case "follower":
                return "Подписан на вас";
            default:
                return "";
        }
    }

    private Bitmap decodeBase64(String encoded, String cacheKey) {
        if (encoded == null || encoded.isEmpty()) {
            return null;
        }
        // Ключ по содержимому: картинку можно заранее распаковать в фоне (см. warmImages).
        String key = "b64#" + encoded.length() + ":" + encoded.hashCode();
        Bitmap cached = this.photoCache.get(key);
        if (cached != null) {
            return cached;
        }
        try {
            byte[] data = Base64.decode(encoded, Base64.DEFAULT);
            Bitmap bitmap = BitmapFactory.decodeByteArray(data, 0, data.length);
            if (bitmap != null) {
                this.photoCache.put(key, bitmap);
            }
            return bitmap;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** Сжимает картинку под лимит сервера: уменьшает сторону и качество, пока не влезет. */
    private static String encodeForUpload(Bitmap source, int maxSide, int limit) {
        Bitmap bitmap = source;
        int side = Math.max(source.getWidth(), source.getHeight());
        if (side > maxSide) {
            float scale = maxSide / (float) side;
            bitmap = Bitmap.createScaledBitmap(source, Math.max(1, Math.round(source.getWidth() * scale)), Math.max(1, Math.round(source.getHeight() * scale)), true);
        }
        for (int quality = 85; quality >= 40; quality -= 15) {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, output);
            String encoded = Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP);
            if (encoded.length() <= limit) {
                return encoded;
            }
        }
        return null;
    }

    /** Отправляет на сервер имя, аватар и фон профиля, чтобы их видели другие. */
    private void syncProfileUp() {
        if (!onlineAccount()) {
            return;
        }
        final String key = wallProfileKey();
        final String name = this.preferences.getString(key + "name", "");
        final Bitmap avatar = loadImage(key, "photo");
        final Bitmap cover = loadImage(key, "cover");
        final String base = this.preferences.getString("server", "");
        final String token = this.preferences.getString("token", "");
        this.worker.execute(() -> {
            try {
                JSONObject body = new JSONObject().put("displayName", name.length() > 60 ? name.substring(0, 60) : name);
                String avatarData = avatar == null ? "" : encodeForUpload(avatar, 384, 110000);
                String coverData = cover == null ? "" : encodeForUpload(cover, 960, 380000);
                if (avatarData != null) {
                    body.put("avatar", avatarData);
                }
                if (coverData != null) {
                    body.put("cover", coverData);
                }
                new PulseApi(base, token).request("/v1/profile", body);
            } catch (Exception e) {
                this.handler.post(() -> {
                    if (!isDestroyed()) {
                        Toast.makeText(this, "Профиль сохранён на телефоне, но не отправлен на сервер", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    private void uploadStory(Uri uri) {
        if (!onlineAccount()) {
            return;
        }
        final String base = this.preferences.getString("server", "");
        final String token = this.preferences.getString("token", "");
        final String audience = this.wallAudience;
        this.worker.execute(() -> {
            String result = "История видна друзьям и подписчикам";
            try {
                BitmapFactory.Options options = new BitmapFactory.Options();
                options.inJustDecodeBounds = true;
                try (InputStream input = getContentResolver().openInputStream(uri)) {
                    BitmapFactory.decodeStream(input, null, options);
                }
                options.inJustDecodeBounds = false;
                options.inSampleSize = 1;
                while (Math.max(options.outWidth, options.outHeight) / (options.inSampleSize * 2) >= 1080) {
                    options.inSampleSize *= 2;
                }
                Bitmap bitmap;
                try (InputStream input = getContentResolver().openInputStream(uri)) {
                    bitmap = BitmapFactory.decodeStream(input, null, options);
                }
                String encoded = bitmap == null ? null : encodeForUpload(bitmap, 1080, 480000);
                if (encoded == null) {
                    throw new IOException("story too large");
                }
                new PulseApi(base, token).request("/v1/stories", new JSONObject().put("image", encoded).put("audience", audience));
            } catch (Exception e) {
                result = "Историю не удалось отправить на сервер — она видна только вам";
            }
            final String message = result;
            this.handler.post(() -> {
                if (!isDestroyed()) {
                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    /** Добавляет в ряд историй кружки людей, на которых вы подписаны (с сервера). */
    private void loadServerStories(LinearLayout row) {
        serverCall("/v1/stories", null, result -> {
            JSONArray stories = result.optJSONArray("stories");
            if (stories == null) {
                return;
            }
            int insertAt = 0;
            for (int i = 0; i < stories.length(); i++) {
                JSONObject story = stories.optJSONObject(i);
                if (story == null || story.optString("name").equals(user())) {
                    continue;
                }
                final String name = story.optString("name");
                for (int j = row.getChildCount() - 1; j >= 0; j--) {
                    if (name.equals(row.getChildAt(j).getTag())) {
                        row.removeViewAt(j);
                    }
                }
                View bubble = storyBubble(chatAvatar(name), story.optString("displayName").isEmpty() ? name : story.optString("displayName"), true);
                bubble.setTag(name);
                bubble.setContentDescription("История " + name);
                bubble.setOnClickListener(v -> openServerStory(name));
                bubble.setOnLongClickListener(v -> {
                    showUserProfile(name);
                    return true;
                });
                row.addView(bubble, Math.min(insertAt++, row.getChildCount()));
            }
        }, null);
    }

    private void openServerStory(String name) {
        serverCall("/v1/story?name=" + Uri.encode(name), null, story -> {
            Bitmap image = decodeBase64(story.optString("image"), "story:" + name);
            if (image == null) {
                Toast.makeText(this, "История недоступна", Toast.LENGTH_SHORT).show();
                return;
            }
            showStoryViewer(image, name, DateUtils.getRelativeTimeSpanString(story.optLong("time"), System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString(), 5000L);
        }, () -> Toast.makeText(this, "История уже исчезла", Toast.LENGTH_SHORT).show());
    }

    /**
     * Просмотр истории другого человека, как в Instagram: полоса времени, сверху аватар, имя, время,
     * «⋯» (профиль, написать, пожаловаться) и «×»; снизу поле ответа — ответ уходит в личный чат.
     */
    private void showStoryViewer(Bitmap image, final String author, String when, long duration) {
        final android.app.Dialog viewer = new android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        FrameLayout screen = new FrameLayout(this);
        screen.setBackgroundColor(Color.BLACK);
        ImageView picture = new ImageView(this);
        picture.setScaleType(ImageView.ScaleType.FIT_CENTER);
        picture.setImageBitmap(image);
        screen.addView(picture, new FrameLayout.LayoutParams(-1, -1));
        // затемнение сверху и снизу, чтобы текст читался на любом фото
        View topShade = new View(this);
        topShade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0x99000000, 0x00000000}));
        screen.addView(topShade, new FrameLayout.LayoutParams(-1, dp(130.0f), Gravity.TOP));
        View bottomShade = new View(this);
        bottomShade.setBackground(new GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP, new int[]{0x99000000, 0x00000000}));
        screen.addView(bottomShade, new FrameLayout.LayoutParams(-1, dp(140.0f), Gravity.BOTTOM));
        FrameLayout.LayoutParams trackParams = new FrameLayout.LayoutParams(-1, dp(3.0f), Gravity.TOP);
        trackParams.setMargins(dp(10.0f), dp(14.0f), dp(10.0f), 0);
        View track = new View(this);
        track.setBackground(surface(0x55FFFFFF, 2, 0));
        screen.addView(track, trackParams);
        final View progress = new View(this);
        progress.setBackground(surface(Color.WHITE, 2, 0));
        progress.setPivotX(0.0f);
        progress.setScaleX(0.0f);
        screen.addView(progress, trackParams);
        // шапка: аватар, @имя · время, ⋯, ×
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout.LayoutParams headParams = new FrameLayout.LayoutParams(-1, dp(48.0f), Gravity.TOP);
        headParams.setMargins(dp(10.0f), dp(24.0f), dp(6.0f), 0);
        screen.addView(head, headParams);
        FrameLayout avatar = chatAvatar(author);
        applyPeerProfile(author, new ImageView(this), avatar);
        avatar.setOnClickListener(v -> {
            viewer.dismiss();
            showUserProfile(author);
        });
        LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(dp(34.0f), dp(34.0f));
        avatarParams.setMarginEnd(dp(10.0f));
        head.addView(avatar, avatarParams);
        TextView who = text("@" + author, 14, Color.WHITE, true);
        who.setSingleLine(true);
        who.setEllipsize(TextUtils.TruncateAt.END);
        head.addView(who, new LinearLayout.LayoutParams(-2, -2));
        TextView time = text("  " + when, 13, 0xCCFFFFFF, false);
        time.setSingleLine(true);
        head.addView(time, new LinearLayout.LayoutParams(0, -2, 1.0f));
        final Runnable[] resume = {null};
        TextView more = iconOnly(new TextView(this), R.drawable.ic_more, 22, Color.WHITE);
        more.setContentDescription("Ещё");
        more.setOnClickListener(v -> {
            progress.animate().cancel(); // пауза, пока открыто меню
            actionSheet("@" + author, new String[]{"Открыть профиль", "Написать сообщение", "Пожаловаться"}, (d, which) -> {
                viewer.dismiss();
                if (which == 0) {
                    showUserProfile(author);
                } else if (which == 1) {
                    this.peer = author;
                    this.page = 0;
                    render();
                } else {
                    reportAbuse(author, null, null);
                }
            });
        });
        head.addView(more, new LinearLayout.LayoutParams(dp(44.0f), dp(44.0f)));
        TextView close = iconOnly(new TextView(this), R.drawable.ic_close, 22, Color.WHITE);
        close.setContentDescription("Закрыть");
        close.setOnClickListener(v -> viewer.dismiss());
        head.addView(close, new LinearLayout.LayoutParams(dp(44.0f), dp(44.0f)));
        // низ: «Ответить…» + отправить
        LinearLayout reply = new LinearLayout(this);
        reply.setGravity(Gravity.CENTER_VERTICAL);
        reply.setPadding(dp(16.0f), 0, dp(6.0f), 0);
        reply.setBackground(surface(0x33FFFFFF, 26, 0x66FFFFFF));
        FrameLayout.LayoutParams replyParams = new FrameLayout.LayoutParams(-1, dp(52.0f), Gravity.BOTTOM);
        replyParams.setMargins(dp(12.0f), 0, dp(12.0f), dp(18.0f));
        screen.addView(reply, replyParams);
        final EditText input = new EditText(this);
        input.setHint("Ответить @" + author + "…");
        input.setHintTextColor(0xB3FFFFFF);
        input.setTextColor(Color.WHITE);
        input.setBackground(null);
        input.setSingleLine(true);
        input.setTextSize(15.0f);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(2000)});
        input.setOnFocusChangeListener((v, focused) -> {
            if (focused) {
                progress.animate().cancel(); // пока пишешь — история на паузе
            }
        });
        reply.addView(input, new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView send = iconOnly(new TextView(this), R.drawable.ic_send, 22, Color.WHITE);
        send.setContentDescription("Отправить ответ");
        send.setOnClickListener(v -> {
            String value = input.getText().toString().trim();
            if (value.isEmpty()) {
                return;
            }
            if (this.store.isBlocked(owner(), author)) {
                Toast.makeText(this, "Сначала разблокируйте контакт", Toast.LENGTH_SHORT).show();
                return;
            }
            this.store.queue(owner(), user(), author, "Ответ на историю: " + value, !onlineAccount());
            sync();
            Toast.makeText(this, "Ответ отправлен @" + author, Toast.LENGTH_SHORT).show();
            viewer.dismiss();
        });
        reply.addView(send, new LinearLayout.LayoutParams(dp(44.0f), dp(44.0f)));
        picture.setOnClickListener(v -> viewer.dismiss());
        viewer.setContentView(screen);
        android.view.Window window = viewer.getWindow();
        if (window != null) {
            window.setSoftInputMode(16); // adjustResize — поле ответа поднимается над клавиатурой
        }
        viewer.show();
        progress.animate().scaleX(1.0f).setDuration(duration).setInterpolator(new android.view.animation.LinearInterpolator()).withEndAction(() -> {
            if (viewer.isShowing() && !input.hasFocus()) {
                viewer.dismiss();
            }
        }).start();
    }

    private void showFullscreen(Bitmap image, String caption, long duration) {
        android.app.Dialog viewer = new android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        FrameLayout screen = new FrameLayout(this);
        screen.setBackgroundColor(Color.BLACK);
        ImageView picture = new ImageView(this);
        picture.setScaleType(ImageView.ScaleType.FIT_CENTER);
        picture.setImageBitmap(image);
        screen.addView(picture, new FrameLayout.LayoutParams(-1, -1));
        FrameLayout.LayoutParams trackParams = new FrameLayout.LayoutParams(-1, dp(3.0f), Gravity.TOP);
        trackParams.setMargins(dp(10.0f), dp(14.0f), dp(10.0f), 0);
        View track = new View(this);
        track.setBackgroundColor(0x55FFFFFF);
        screen.addView(track, trackParams);
        View progress = new View(this);
        progress.setBackgroundColor(Color.WHITE);
        progress.setPivotX(0.0f);
        progress.setScaleX(0.0f);
        screen.addView(progress, trackParams);
        TextView title = text(caption, 14, Color.WHITE, true);
        FrameLayout.LayoutParams titleParams = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.START);
        titleParams.setMargins(dp(14.0f), dp(26.0f), 0, 0);
        screen.addView(title, titleParams);
        screen.setOnClickListener(v -> viewer.dismiss());
        viewer.setContentView(screen);
        viewer.show();
        progress.animate().scaleX(1.0f).setDuration(duration).setInterpolator(new android.view.animation.LinearInterpolator()).withEndAction(() -> {
            if (viewer.isShowing()) {
                viewer.dismiss();
            }
        }).start();
    }

    /** Полоска «пульса» пары: от 0 до 100, растёт от взаимной переписки. */
    private View pulseBar(int pulse) {
        LinearLayout box = column();
        TextView label = text("Пульс дружбы · " + pulse, 12, muted(), true);
        box.addView(label);
        FrameLayout bar = new FrameLayout(this);
        bar.setBackground(surface(secondaryContainer(), 4, 0));
        View fill = new View(this);
        GradientDrawable gradient = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{0xFF0EA5E9, 0xFF06B6D4, 0xFF3B82F6});
        gradient.setCornerRadius(dp(4.0f));
        fill.setBackground(gradient);
        bar.addView(fill, new FrameLayout.LayoutParams(0, -1));
        bar.post(() -> {
            FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) fill.getLayoutParams();
            params.width = Math.round(bar.getWidth() * Math.max(0, Math.min(100, pulse)) / 100f);
            fill.setLayoutParams(params);
        });
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(-1, dp(8.0f));
        barParams.topMargin = dp(4.0f);
        box.addView(bar, barParams);
        return box;
    }

    private TextView levelChip(String level) {
        TextView chip = text(levelLabel(level), 12, level.equals("close") ? 0xFFD62976 : accent(), true);
        chip.setPadding(dp(8.0f), dp(3.0f), dp(8.0f), dp(3.0f));
        chip.setBackground(surface(0, 12, level.equals("close") ? 0xFFD62976 : accent()));
        return chip;
    }

    private Button followButton(final JSONObject person, final Runnable after) {
        final String name = person.optString("name");
        boolean following = person.optBoolean("following");
        boolean followsMe = person.optBoolean("followsMe");
        Button button = button(following ? "Отписаться" : followsMe ? "Подписаться в ответ" : "Подписаться", !following);
        button.setOnClickListener(v -> {
            button.setEnabled(false);
            try {
                serverCall("/v1/follow", new JSONObject().put("name", name).put("follow", !following), result -> {
                    String level = result.optString("level");
                    Toast.makeText(this, level.equals("friend") || level.equals("close") ? "Теперь вы друзья 🤝" : !following ? "Вы подписались" : "Вы отписались", Toast.LENGTH_SHORT).show();
                    after.run();
                }, () -> {
                    button.setEnabled(true);
                    Toast.makeText(this, "Нет связи с сервером", Toast.LENGTH_SHORT).show();
                });
            } catch (JSONException ignored) {
            }
        });
        return button;
    }

    private void personRow(LinearLayout parent, JSONObject person, boolean showFollow, Runnable refresh) {
        final String name = person.optString("name");
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12.0f), dp(10.0f), dp(12.0f), dp(10.0f));
        row.setBackground(card());
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(v -> showUserProfile(name));
        LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(dp(40.0f), dp(40.0f));
        avatarParams.setMarginEnd(dp(10.0f));
        row.addView(chatAvatar(name), avatarParams);
        LinearLayout texts = column();
        row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1.0f));
        String display = person.optString("displayName");
        texts.addView(text(display.isEmpty() ? "@" + name : display, 15, ink(), true));
        String level = person.optString("level");
        String details = (display.isEmpty() ? "" : "@" + name + " · ") + (levelLabel(level).isEmpty() ? "не знакомы" : levelLabel(level))
                + (person.optInt("pulse") > 0 ? " · пульс " + person.optInt("pulse") : "");
        texts.addView(text(details, 12, level.equals("close") ? 0xFFD62976 : muted(), false));
        if (showFollow && !person.optBoolean("following")) {
            Button follow = followButton(person, refresh);
            follow.setTextSize(13);
            row.addView(follow, new LinearLayout.LayoutParams(-2, dp(40.0f)));
        }
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(8.0f);
        parent.addView(row, params);
    }

    // ---- Экран «Друзья и подписки» ----

    private void openFriends() {
        this.friendsOpen = true;
        this.openProfile = null;
        if (this.page != 6) {
            selectAllChatsTab(5);
        } else {
            render();
        }
    }

    private void showFriends() {
        this.content.removeAllViews();
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView back = text("Профиль", 15, accent(), true);
        Drawable backIcon = getDrawable(R.drawable.ic_back).mutate();
        backIcon.setTint(accent());
        backIcon.setBounds(0, 0, dp(18.0f), dp(18.0f));
        back.setCompoundDrawablesRelative(backIcon, null, null, null);
        back.setCompoundDrawablePadding(dp(4.0f));
        back.setPadding(dp(4.0f), dp(8.0f), dp(8.0f), dp(8.0f));
        back.setOnClickListener(v -> {
            this.friendsOpen = false;
            render();
        });
        head.addView(back);
        this.content.addView(head);
        final EditText search = field("Найти людей по chatId", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        search.setText(this.peopleQuery);
        search.setBackground(glass(16));
        search.setPadding(dp(14.0f), dp(10.0f), dp(14.0f), dp(10.0f));
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(-1, -2);
        searchParams.bottomMargin = dp(10.0f);
        this.content.addView(search, searchParams);
        final LinearLayout list = column();
        this.content.addView(list, new LinearLayout.LayoutParams(-1, -2));
        TextView maybe = text("Возможно, вы знакомы", 13, muted(), true);
        maybe.setPadding(dp(4.0f), dp(14.0f), 0, dp(6.0f));
        this.content.addView(maybe);
        showRecommendations();
        final Runnable[] reload = new Runnable[1];
        reload[0] = () -> {
            String query = this.peopleQuery;
            list.removeAllViews();
            list.addView(text("Загрузка…", 14, muted(), false));
            if (query.isEmpty()) {
                serverCall("/v1/friends", null, result -> {
                    list.removeAllViews();
                    TextView stats = text("Друзья " + result.optInt("friends") + "  ·  Подписчики " + result.optInt("followers") + "  ·  Подписки " + result.optInt("following"), 13, muted(), true);
                    stats.setPadding(dp(4.0f), 0, 0, dp(8.0f));
                    list.addView(stats);
                    JSONArray people = result.optJSONArray("people");
                    if (people == null || people.length() == 0) {
                        newCard(list).addView(text("Пока никого. Найдите людей по chatId выше или загляните во вкладку «Лента».", 14, muted(), false));
                        return;
                    }
                    for (int i = 0; i < people.length(); i++) {
                        personRow(list, people.optJSONObject(i), true, reload[0]);
                    }
                }, () -> {
                    list.removeAllViews();
                    newCard(list).addView(text("Нет связи с сервером", 14, muted(), false));
                });
            } else {
                serverCall("/v1/people?q=" + Uri.encode(query), null, result -> {
                    list.removeAllViews();
                    JSONArray people = result.optJSONArray("people");
                    if (people == null || people.length() == 0) {
                        newCard(list).addView(text("Никого не нашли", 14, muted(), false));
                        return;
                    }
                    for (int i = 0; i < people.length(); i++) {
                        personRow(list, people.optJSONObject(i), true, reload[0]);
                    }
                }, null);
            }
        };
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable editable) {
                MainActivity.this.peopleQuery = editable.toString().trim().toLowerCase(Locale.ROOT);
                MainActivity.this.handler.removeCallbacks(reload[0]);
                MainActivity.this.handler.postDelayed(reload[0], 300L);
            }
        });
        reload[0].run();
    }

    // ---- Чужой профиль ----

    private void showUserProfile(String name) {
        if (name.equals(user())) {
            this.openProfile = null;
            this.friendsOpen = false;
            if (this.page != 6) {
                selectAllChatsTab(5);
            } else {
                render();
            }
            return;
        }
        // Без сервера профиль тоже открывается — покажем локальную карточку (renderUserProfile, onError).
        this.openProfile = name;
        this.friendsOpen = false;
        if (this.feedOpen) {
            hideFeedDrawer();
        }
        this.peer = null;
        if (this.page != 6) {
            selectAllChatsTab(5);
        } else {
            render();
        }
    }

    private void renderUserProfile() {
        final String name = this.openProfile;
        this.content.removeAllViews();
        TextView back = text(this.profileReturnPeer != null ? "К чату" : "Назад", 15, accent(), true);
        Drawable backIcon = getDrawable(R.drawable.ic_back).mutate();
        backIcon.setTint(accent());
        backIcon.setBounds(0, 0, dp(18.0f), dp(18.0f));
        back.setCompoundDrawablesRelative(backIcon, null, null, null);
        back.setCompoundDrawablePadding(dp(4.0f));
        back.setPadding(dp(4.0f), dp(8.0f), dp(8.0f), dp(8.0f));
        back.setOnClickListener(v -> onBackPressed());
        this.content.addView(back);
        final LinearLayout holder = column();
        this.content.addView(holder, new LinearLayout.LayoutParams(-1, -2));
        newCard(holder).addView(text("Загрузка профиля @" + name + "…", 14, muted(), false));
        serverCall("/v1/profile?name=" + Uri.encode(name), null, profile -> {
            holder.removeAllViews();
            LinearLayout card = column();
            card.setBackground(glass(22));
            card.setClipToOutline(true);
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
            cardParams.bottomMargin = dp(12.0f);
            holder.addView(card, cardParams);
            FrameLayout cover = new FrameLayout(this);
            Bitmap coverImage = decodeBase64(profile.optString("cover"), "cover:" + name);
            if (coverImage != null) {
                ImageView picture = new ImageView(this);
                picture.setScaleType(ImageView.ScaleType.CENTER_CROP);
                picture.setImageBitmap(coverImage);
                cover.addView(picture, new FrameLayout.LayoutParams(-1, -1));
            } else {
                cover.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR, this.dark
                        ? new int[]{0xFF0C4A6E, 0xFF164E63, 0xFF1C2024} : new int[]{0xFFCFE5FF, 0xFFCFFAFE, 0xFFE0F2FE}));
            }
            card.addView(cover, new LinearLayout.LayoutParams(-1, dp(130.0f)));
            LinearLayout details = new LinearLayout(this);
            details.setGravity(Gravity.BOTTOM);
            details.setPadding(dp(16.0f), 0, dp(12.0f), 0);
            LinearLayout.LayoutParams detailsParams = new LinearLayout.LayoutParams(-1, -2);
            detailsParams.topMargin = -dp(40.0f);
            card.addView(details, detailsParams);
            FrameLayout avatar = new FrameLayout(this);
            boolean story = profile.optBoolean("story");
            GradientDrawable ring = new GradientDrawable();
            ring.setShape(GradientDrawable.OVAL);
            if (story) {
                ring.setGradientType(GradientDrawable.SWEEP_GRADIENT);
                ring.setColors(storyRing());
            } else {
                ring.setColor(containerHigh());
            }
            avatar.setBackground(ring);
            avatar.setPadding(dp(3.0f), dp(3.0f), dp(3.0f), dp(3.0f));
            FrameLayout photo = outlinedAvatar();
            photo.setClipToOutline(true);
            Bitmap avatarImage = decodeBase64(profile.optString("avatar"), "avatar:" + name);
            if (avatarImage != null) {
                ImageView picture = new ImageView(this);
                picture.setScaleType(ImageView.ScaleType.CENTER_CROP);
                picture.setImageBitmap(avatarImage);
                photo.addView(picture, new FrameLayout.LayoutParams(-1, -1));
            } else {
                TextView initial = text(name.substring(0, 1).toUpperCase(Locale.ROOT), 30, ink(), true);
                initial.setGravity(Gravity.CENTER);
                photo.addView(initial, new FrameLayout.LayoutParams(-1, -1));
            }
            avatar.addView(photo, new FrameLayout.LayoutParams(-1, -1));
            if (story) {
                avatar.setOnClickListener(v -> openServerStory(name));
            }
            details.addView(avatar, new LinearLayout.LayoutParams(dp(86.0f), dp(86.0f)));
            details.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1.0f));
            String level = profile.optString("level");
            if (!levelLabel(level).isEmpty()) {
                details.addView(levelChip(level));
            }
            LinearLayout info = column();
            info.setPadding(dp(16.0f), dp(10.0f), dp(16.0f), dp(16.0f));
            card.addView(info, new LinearLayout.LayoutParams(-1, -2));
            String display = profile.optString("displayName");
            info.addView(text(display.isEmpty() ? "@" + name : display, 20, ink(), true));
            if (!display.isEmpty()) {
                info.addView(text("@" + name, 13, muted(), false));
            }
            TextView stats = text("Друзья " + profile.optInt("friends") + "  ·  Подписчики " + profile.optInt("followers") + "  ·  Подписки " + profile.optInt("following"), 13, muted(), true);
            stats.setPadding(0, dp(8.0f), 0, dp(8.0f));
            info.addView(stats);
            if (level.equals("friend") || level.equals("close")) {
                View pulse = pulseBar(profile.optInt("pulse"));
                LinearLayout.LayoutParams pulseParams = new LinearLayout.LayoutParams(-1, -2);
                pulseParams.bottomMargin = dp(10.0f);
                info.addView(pulse, pulseParams);
            }
            LinearLayout actions = new LinearLayout(this);
            info.addView(actions, new LinearLayout.LayoutParams(-1, -2));
            Button follow = followButton(profile, this::render);
            actions.addView(follow, new LinearLayout.LayoutParams(0, -2, 1.0f));
            Button write = button("Написать", false);
            LinearLayout.LayoutParams writeParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
            writeParams.setMarginStart(dp(8.0f));
            actions.addView(write, writeParams);
            write.setOnClickListener(v -> {
                this.openProfile = null;
                this.store.createChat(owner(), name);
                this.peer = name;
                this.page = 0;
                render();
            });
            serverCall("/v1/posts?name=" + Uri.encode(name), null, result -> showPosts(holder, result.optJSONArray("posts"),
                    "Записей, которые вам видны, пока нет. Друзьям и близким видно больше."), null);
        }, () -> {
            // Сервер не отдал профиль (нет входа, нет связи или человек не зарегистрирован на этом сервере) —
            // показываем то, что знаем на телефоне.
            holder.removeAllViews();
            LinearLayout card = column();
            card.setGravity(Gravity.CENTER_HORIZONTAL);
            card.setPadding(dp(16.0f), dp(22.0f), dp(16.0f), dp(18.0f));
            card.setBackground(card());
            FrameLayout photo = chatAvatar(name);
            card.addView(photo, new LinearLayout.LayoutParams(dp(84.0f), dp(84.0f)));
            TextView nick = text("@" + name, 20, ink(), true);
            nick.setPadding(0, dp(12.0f), 0, dp(4.0f));
            card.addView(nick);
            TextView hint = text(onlineAccount() ? "Профиль на сервере пока недоступен: человек ещё не заходил в chatPuls на этом сервере или нет связи."
                    : "Полный профиль виден, когда вы вошли на сервер.", 13, muted(), false);
            hint.setGravity(Gravity.CENTER);
            card.addView(hint, new LinearLayout.LayoutParams(-1, -2));
            Button write = button("Написать", true);
            write.setOnClickListener(v -> {
                this.openProfile = null;
                this.profileReturnPeer = null;
                this.peer = name;
                this.page = 0;
                render();
            });
            LinearLayout.LayoutParams writeParams = new LinearLayout.LayoutParams(-1, -2);
            writeParams.topMargin = dp(14.0f);
            card.addView(write, writeParams);
            holder.addView(card, new LinearLayout.LayoutParams(-1, -2));
        });
    }

    private void showPosts(LinearLayout parent, JSONArray posts, String empty) {
        if (posts == null || posts.length() == 0) {
            if (empty != null) {
                newCard(parent).addView(text(empty, 14, muted(), false));
            }
            return;
        }
        final java.util.Map<Long, LinearLayout> footers = new java.util.LinkedHashMap<>();
        for (int i = 0; i < posts.length(); i++) {
            JSONObject post = posts.optJSONObject(i);
            if (post == null) {
                continue;
            }
            final String author = post.optString("author");
            final long id = post.optLong("id");
            boolean mine = author.equals(user());
            LinearLayout card = newCard(parent);
            LinearLayout head = new LinearLayout(this);
            head.setGravity(Gravity.CENTER_VERTICAL);
            View avatar = mine ? outlinedAvatar() : chatAvatar(author);
            if (mine) {
                showProfilePhoto((FrameLayout) avatar, wallProfileKey(), "♙", 14, ink());
            }
            avatar.setOnClickListener(v -> showUserProfile(author));
            LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(dp(34.0f), dp(34.0f));
            avatarParams.setMarginEnd(dp(10.0f));
            head.addView(avatar, avatarParams);
            LinearLayout who = column();
            who.addView(text(mine ? "Вы" : "@" + author, 14, ink(), true));
            String audience = post.optString("audience");
            String meta = DateUtils.getRelativeTimeSpanString(post.optLong("time"), System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)
                    + (audience.equals("close") ? " · близким" : audience.equals("friends") ? " · друзьям" : "");
            who.addView(text(meta, 12, muted(), false));
            head.addView(who, new LinearLayout.LayoutParams(0, -2, 1.0f));
            card.addView(head);
            TextView body = mentions(text(post.optString("text"), 15, ink(), false));
            body.setPadding(0, dp(10.0f), 0, 0);
            if (post.optString("text").isEmpty()) {
                body.setVisibility(View.GONE);
            }
            card.addView(body);
            if (post.optBoolean("hasImage")) {
                addPostMedia(card, "post", id);
            }
            if ("demo".equals(post.optString("video"))) {
                addDemoVideo(card);
            }
            if ("demo".equals(post.optString("gif"))) {
                addDemoImage(card, R.raw.demo_gif, true);
            }
            if ("demo".equals(post.optString("photo"))) {
                addDemoImage(card, R.raw.demo_photo, false);
            }
            JSONObject repost = post.optJSONObject("repost");
            if (repost != null) {
                addRepost(card, repost);
            }
            footers.put(id, postFooter(card, "post", id));
            if (mine && id > 0) {
                card.setOnLongClickListener(v -> {
                    showDialog(new SheetBuilder().setTitle("Удалить запись?").setNegativeButton("Отмена", null)
                            .setPositiveButton("Удалить", (dialog, which) -> {
                                try {
                                    serverCall("/v1/posts/delete", new JSONObject().put("id", id), result -> render(), null);
                                } catch (JSONException ignored) {
                                }
                            }).create());
                    return true;
                });
            }
        }
        loadReactions("post", footers);
    }

    /** Поле новой записи с выбором, кому она видна. */
    /** Новая запись — нижним листом. */
    private void openPostComposer() {
        final Dialog sheet = new Dialog(this);
        sheet.requestWindowFeature(1);
        LinearLayout card = column();
        card.setPadding(dp(20.0f), dp(10.0f), dp(20.0f), dp(24.0f));
        TextView sheetTitle = text("Новая запись", 20, ink(), true);
        sheetTitle.setPadding(0, 0, 0, dp(6.0f));
        card.addView(sheetTitle);
        final EditText input = field("Что у вас нового?", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setSingleLine(false);
        input.setMaxLines(6);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(2000)});
        card.addView(input, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, -2);
        rowParams.topMargin = dp(8.0f);
        addMediaPicker(card);
        card.addView(row, rowParams);
        int selected = Math.max(0, java.util.Arrays.asList(AUDIENCES).indexOf(this.wallAudience));
        final TextView audience = text("Видно: " + AUDIENCE_LABELS[selected] + " ▾", 13, accent(), true);
        audience.setPadding(dp(4.0f), dp(8.0f), dp(8.0f), dp(8.0f));
        audience.setOnClickListener(v -> actionSheet("Кому видна запись", AUDIENCE_LABELS, (dialog, which) -> {
            this.wallAudience = AUDIENCES[which];
            audience.setText("Видно: " + AUDIENCE_LABELS[which] + " ▾");
        }));
        row.addView(audience, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button publish = button("Опубликовать", true);
        row.addView(publish, new LinearLayout.LayoutParams(-2, dp(42.0f)));
        publish.setOnClickListener(v -> {
            String value = input.getText().toString().trim();
            if (value.isEmpty() && this.pendingMedia == null) {
                return;
            }
            publish.setEnabled(false);
            try {
                JSONObject body = new JSONObject().put("text", value).put("audience", this.wallAudience);
                if (this.pendingMedia != null) {
                    body.put("image", this.pendingMedia);
                }
                serverCall("/v1/posts", body, result -> {
                    this.pendingMedia = null;
                    sheet.dismiss();
                    render();
                }, () -> {
                    publish.setEnabled(true);
                    Toast.makeText(this, "Нет связи с сервером", Toast.LENGTH_SHORT).show();
                });
            } catch (JSONException ignored) {
            }
        });
        input.requestFocus();
        showSheet(sheet, card);
    }

    private void feedSection(LinearLayout list, String title, JSONArray posts) {
        if (posts.length() == 0) {
            return;
        }
        TextView header = text(title + "  ·  " + posts.length(), 13, muted(), true);
        header.setPadding(dp(4.0f), dp(6.0f), 0, dp(6.0f));
        list.addView(header);
        showPosts(list, posts, null);
    }

    /** Тестовый контент в Ленте (Настройки → Приложение). Нужен, чтобы посмотреть, как выглядит лента. */
    private boolean demoFeed() {
        return this.preferences.getBoolean("demoFeed", false);
    }

    /** Одна плашка вместо пометок «· тест» в заголовках: нажатие — выключить в настройках. */
    private View demoBadge() {
        TextView badge = text("Тестовый контент · выключается в Настройки → Приложение", 12, onPrimaryContainer(), true);
        badge.setPadding(dp(12.0f), dp(8.0f), dp(12.0f), dp(8.0f));
        badge.setBackground(surface(primaryContainer(), 12, 0));
        badge.setOnClickListener(v -> openPage(2));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, dp(4.0f), 0, dp(6.0f));
        badge.setLayoutParams(params);
        return badge;
    }

    /** Лайк или реакция (кроме дизлайка) на тестовой записи. */
    private boolean demoLiked(String kind, long id) {
        JSONObject saved = this.demoReactions.get(kind + id);
        if (saved == null || saved.isNull("mine")) {
            return false;
        }
        String mine = saved.optString("mine", "");
        return !mine.isEmpty() && !mine.equals("dislike");
    }

    private void showDemoFeed(boolean withFriends, boolean withCommunities, boolean likedOnly) {
        long now = System.currentTimeMillis();
        String[][] friends = {
                {"chatpuls_team", "Первый видео-пост в chatPuls! Нажмите на видео, чтобы включить звук или поставить на паузу.", "3"},
                {"anya_pulse", "Наконец-то переехали на chatPuls всей компанией Кто ещё не тут — пишите мне.", "12"},
                {"max_dev", "Собрал свой лаунчер на Material 3, скоро выложу. Тёмная тема — топ.", "47"},
                {"katya.art", "Новая серия рисунков почти готова. Завтра покажу в историях!", "130"},
                {"sasha_run", "10 км за 52 минуты. Погода идеальная, мотивация — тоже.", "300"}};
        JSONArray posts = new JSONArray();
        for (int i = 0; i < friends.length; i++) {
            try {
                JSONObject post = new JSONObject().put("id", -1 - i).put("author", friends[i][0]).put("text", friends[i][1])
                        .put("time", now - Long.parseLong(friends[i][2]) * 60_000L).put("audience", "all");
                if (likedOnly && !demoLiked("post", -1 - i)) {
                    continue;
                }
                if (i == 0) {
                    post.put("video", "demo");
                } else if (friends[i][0].equals("max_dev")) {
                    post.put("gif", "demo");
                } else if (friends[i][0].equals("katya.art")) {
                    post.put("photo", "demo");
                } else if (friends[i][0].equals("sasha_run")) {
                    post.put("repost", new JSONObject().put("author", "chatpuls_team").put("text", "Бегуны, у нас теперь есть сообщество «Спорт» — заходите!"));
                }
                posts.put(post);
            } catch (JSONException ignored) {
            }
        }
        LinearLayout list = column();
        this.content.addView(list, new LinearLayout.LayoutParams(-1, -2));
        if (!likedOnly) {
            list.addView(demoBadge());
        }
        if (withFriends) {
            feedSection(list, "Друзья и подписки", posts);
        }
        if (!withCommunities) {
            return;
        }
        String[][] communities = {
                {"Геймеры", "1", "max_dev", "Кто сегодня вечером в катку? Собираем пати на 5 человек.", "20"},
                {"Музыка на вечер", "2", "anya_pulse", "Мой плейлист на эту неделю: лоуфай + немного джаза. Делитесь своими!", "95"},
                {"Android-разработка", "4", "chatpuls_team", "В chatPuls появились сообщества и сквозное шифрование. Тестим!", "180"}};
        int shown = 0;
        for (int i = 0; i < communities.length; i++) {
            if (!likedOnly || demoLiked("cpost", -100 - i)) {
                shown++;
            }
        }
        if (shown == 0) {
            return;
        }
        TextView header = text("Сообщества  ·  " + shown, 13, muted(), true);
        header.setPadding(dp(4.0f), dp(6.0f), 0, dp(6.0f));
        list.addView(header);
        for (int i = 0; i < communities.length; i++) {
            String[] row = communities[i];
            if (likedOnly && !demoLiked("cpost", -100 - i)) {
                continue;
            }
            try {
                communityPostCard(list, new JSONObject().put("id", -100 - i).put("communityName", row[0]).put("category", Integer.parseInt(row[1]))
                        .put("author", row[2]).put("text", row[3]).put("time", now - Long.parseLong(row[4]) * 60_000L));
            } catch (JSONException ignored) {
            }
        }
    }

    /** Вкладка «Лента»: публикации друзей и подписок + публикации моих сообществ. */
    private void showSocialFeed(boolean withFriends, boolean withCommunities, boolean likedOnly) {
        if (demoFeed()) {
            showDemoFeed(withFriends, withCommunities, likedOnly);
        }
        if (!onlineAccount()) {
            return;
        }
        final LinearLayout friends = column();
        final LinearLayout communities = column();
        this.content.addView(friends, new LinearLayout.LayoutParams(-1, -2));
        this.content.addView(communities, new LinearLayout.LayoutParams(-1, -2));
        if (withFriends) {
            serverCall("/v1/feed", null, result -> {
                JSONArray posts = result.optJSONArray("posts");
                JSONArray others = new JSONArray();
                for (int i = 0; posts != null && i < posts.length(); i++) {
                    JSONObject post = posts.optJSONObject(i);
                    if (post != null && (likedOnly || !post.optString("author").equals(user()))) {
                        others.put(post);
                    }
                }
                if (likedOnly) {
                    onlyLiked("post", others, liked -> feedSection(friends, "Записи", liked));
                } else {
                    feedSection(friends, "Друзья и подписки", others);
                }
            }, null);
        }
        if (!withCommunities) {
            return;
        }
        serverCall("/v1/communities/feed", null, result -> {
            JSONArray all = result.optJSONArray("posts");
            if (all == null || all.length() == 0) {
                return;
            }
            if (likedOnly) {
                onlyLiked("cpost", all, liked -> showCommunityFeedSection(communities, liked));
            } else {
                showCommunityFeedSection(communities, all);
            }
        }, null);
    }

    /** Оставляет записи, на которые я поставил лайк или реакцию (кроме дизлайка). */
    private void onlyLiked(final String kind, final JSONArray posts, final java.util.function.Consumer<JSONArray> done) {
        StringBuilder ids = new StringBuilder();
        for (int i = 0; i < posts.length() && i < 100; i++) {
            JSONObject post = posts.optJSONObject(i);
            if (post != null && post.optLong("id") > 0) {
                ids.append(ids.length() == 0 ? "" : ",").append(post.optLong("id"));
            }
        }
        if (ids.length() == 0) {
            return;
        }
        serverCall("/v1/reactions?kind=" + kind + "&ids=" + ids, null, result -> {
            java.util.Set<Long> liked = new java.util.HashSet<>();
            JSONArray items = result.optJSONArray("items");
            for (int i = 0; items != null && i < items.length(); i++) {
                JSONObject item = items.optJSONObject(i);
                String mine = item == null || item.isNull("mine") ? "" : item.optString("mine", "");
                if (!mine.isEmpty() && !mine.equals("dislike")) {
                    liked.add(item.optLong("id"));
                }
            }
            JSONArray out = new JSONArray();
            for (int i = 0; i < posts.length(); i++) {
                JSONObject post = posts.optJSONObject(i);
                if (post != null && liked.contains(post.optLong("id"))) {
                    out.put(post);
                }
            }
            done.accept(out);
        }, null);
    }

    private void showCommunityFeedSection(LinearLayout communities, JSONArray posts) {
        {
            if (posts == null || posts.length() == 0) {
                return;
            }
            TextView header = text("Сообщества  ·  " + posts.length(), 13, muted(), true);
            header.setPadding(dp(4.0f), dp(6.0f), 0, dp(6.0f));
            communities.addView(header);
            for (int i = 0; i < posts.length(); i++) {
                JSONObject post = posts.optJSONObject(i);
                if (post != null) {
                    communityPostCard(communities, post);
                }
            }
        }
    }

    private void communityPostCard(LinearLayout parent, JSONObject post) {
        LinearLayout card = newCard(parent);
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        JSONObject community = new JSONObject();
        try {
            community.put("name", post.optString("communityName"));
        } catch (JSONException ignored) {
        }
        LinearLayout.LayoutParams badgeParams = new LinearLayout.LayoutParams(dp(34.0f), dp(34.0f));
        badgeParams.setMarginEnd(dp(10.0f));
        head.addView(communityBadge(community), badgeParams);
        LinearLayout who = column();
        who.addView(text(post.optString("communityName"), 14, ink(), true));
        who.addView(text("@" + post.optString("author") + " · " + DateUtils.getRelativeTimeSpanString(post.optLong("time"), System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS), 12, muted(), false));
        head.addView(who, new LinearLayout.LayoutParams(0, -2, 1.0f));
        card.addView(head);
        TextView body = mentions(text(post.optString("text"), 15, ink(), false));
        body.setPadding(0, dp(10.0f), 0, 0);
        if (post.optString("text").isEmpty()) {
            body.setVisibility(View.GONE);
        }
        card.addView(body);
        long id = post.optLong("id");
        if (post.optBoolean("hasImage")) {
            addPostMedia(card, "cpost", id);
        }
        LinearLayout footer = postFooter(card, "cpost", id);
        if (id > 0) {
            java.util.Map<Long, LinearLayout> one = new java.util.HashMap<>();
            one.put(id, footer);
            loadReactions("cpost", one);
        }
    }

    // ---- Фото и GIF в записях ----
    private static final int POST_MEDIA_PICKER = 47;
    private String pendingMedia; // base64 выбранного фото/GIF для новой записи
    private ImageView pendingPreview;
    private TextView pendingLabel;

    /** Кнопка «Фото / GIF» и превью в окне новой записи. */
    private void addMediaPicker(LinearLayout parent) {
        this.pendingMedia = null;
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView pick = text("Фото / GIF", 14, accent(), true);
        Drawable icon = getDrawable(R.drawable.ic_image).mutate();
        icon.setTint(accent());
        icon.setBounds(0, 0, dp(18.0f), dp(18.0f));
        pick.setCompoundDrawablesRelative(icon, null, null, null);
        pick.setCompoundDrawablePadding(dp(6.0f));
        pick.setPadding(dp(4.0f), dp(10.0f), dp(12.0f), dp(10.0f));
        pick.setOnClickListener(v -> {
            Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            picker.addCategory(Intent.CATEGORY_OPENABLE);
            picker.setType("image/*");
            try {
                startActivityForResult(picker, POST_MEDIA_PICKER);
            } catch (ActivityNotFoundException e) {
                Toast.makeText(this, "Нет приложения для выбора фото", Toast.LENGTH_SHORT).show();
            }
        });
        row.addView(pick);
        this.pendingLabel = text("", 12, muted(), false);
        row.addView(this.pendingLabel, new LinearLayout.LayoutParams(0, -2, 1.0f));
        parent.addView(row, new LinearLayout.LayoutParams(-1, -2));
        this.pendingPreview = new ImageView(this);
        this.pendingPreview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        this.pendingPreview.setBackground(surface(secondaryContainer(), 14, 0));
        this.pendingPreview.setClipToOutline(true);
        this.pendingPreview.setVisibility(View.GONE);
        this.pendingPreview.setOnClickListener(v -> {
            this.pendingMedia = null;
            this.pendingPreview.setVisibility(View.GONE);
            this.pendingLabel.setText("");
        });
        parent.addView(this.pendingPreview, new LinearLayout.LayoutParams(-1, dp(160.0f)));
    }

    /** Читает выбранное фото/GIF в фоне: GIF до ~350 КБ — как есть (анимация), иначе — JPEG под лимит. */
    private void loadPendingMedia(final Uri uri) {
        if (this.pendingLabel != null) {
            this.pendingLabel.setText("Загрузка…");
        }
        this.worker.execute(() -> {
            String encoded = null;
            boolean gif = false;
            Bitmap preview = null;
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                byte[] chunk = new byte[16384];
                int read;
                while (in != null && (read = in.read(chunk)) > 0 && buffer.size() < 12_000_000) {
                    buffer.write(chunk, 0, read);
                }
                byte[] bytes = buffer.toByteArray();
                gif = bytes.length > 4 && bytes[0] == 'G' && bytes[1] == 'I' && bytes[2] == 'F';
                BitmapFactory.Options bounds = new BitmapFactory.Options();
                bounds.inJustDecodeBounds = true;
                BitmapFactory.decodeByteArray(bytes, 0, bytes.length, bounds);
                BitmapFactory.Options options = new BitmapFactory.Options();
                options.inSampleSize = Math.max(1, Math.max(bounds.outWidth, bounds.outHeight) / 1600);
                preview = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, options);
                if (gif && bytes.length <= 360_000) {
                    encoded = Base64.encodeToString(bytes, Base64.NO_WRAP);
                } else if (preview != null) {
                    gif = false;
                    encoded = encodeForUpload(preview, 1280, 480_000);
                }
            } catch (Exception ignored) {
            }
            final String result = encoded;
            final boolean animated = gif;
            final Bitmap shown = preview;
            this.handler.post(() -> {
                if (result == null || this.pendingPreview == null) {
                    if (this.pendingLabel != null) {
                        this.pendingLabel.setText("Не получилось открыть картинку");
                    }
                    return;
                }
                this.pendingMedia = result;
                this.pendingPreview.setImageBitmap(shown);
                this.pendingPreview.setVisibility(View.VISIBLE);
                this.pendingLabel.setText(animated ? "GIF · нажмите на превью, чтобы убрать" : "Фото · нажмите на превью, чтобы убрать");
            });
        });
    }

    /** Картинка записи: грузится отдельно (/v1/media), GIF анимируется на Android 9+. */
    private void addPostMedia(LinearLayout card, String kind, long id) {
        final ImageView media = new ImageView(this);
        media.setAdjustViewBounds(true);
        media.setMaxHeight(dp(420.0f));
        media.setScaleType(ImageView.ScaleType.FIT_CENTER);
        media.setBackground(surface(secondaryContainer(), 14, 0));
        media.setClipToOutline(true);
        media.setMinimumHeight(dp(160.0f));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(10.0f);
        card.addView(media, params);
        if (id <= 0) {
            return;
        }
        serverCall("/v1/media?kind=" + kind + "&id=" + id, null, result -> {
            String encoded = result.optString("image");
            try {
                byte[] bytes = Base64.decode(encoded, Base64.DEFAULT);
                boolean gif = bytes.length > 4 && bytes[0] == 'G' && bytes[1] == 'I' && bytes[2] == 'F';
                media.setMinimumHeight(0);
                if (gif && Build.VERSION.SDK_INT >= 28) {
                    Drawable drawable = android.graphics.ImageDecoder.decodeDrawable(android.graphics.ImageDecoder.createSource(java.nio.ByteBuffer.wrap(bytes)));
                    media.setImageDrawable(drawable);
                    if (drawable instanceof android.graphics.drawable.AnimatedImageDrawable) {
                        ((android.graphics.drawable.AnimatedImageDrawable) drawable).start();
                    }
                } else {
                    Bitmap bitmap = decodeBase64(encoded, "post");
                    if (bitmap != null) {
                        media.setImageBitmap(bitmap);
                    }
                }
            } catch (Exception ignored) {
            }
        }, null);
    }

    // ---- Реакции и комментарии к записям ----
    // Реакции записей (лайков/дизлайков-кнопок больше нет: «like» — это 👍; «dislike» сервер ещё принимает, но не показываем).
    private static final String[] REACTION_KEYS = {"like", "love", "fire", "laugh", "wow", "sad", "clap", "party"};
    private static final String[] REACTION_EMOJI = {"👍", "❤️", "🔥", "😂", "😮", "😢", "👏", "🎉"};

    /** Нижняя строка записи: реакции-эмодзи с числами, кнопка «☺ +» (панель реакций) и комментарии; числа приходят с сервера. */
    private LinearLayout postFooter(LinearLayout card, final String kind, final long id) {
        LinearLayout footer = new LinearLayout(this);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(40.0f));
        params.topMargin = dp(10.0f);
        card.addView(footer, params);
        try {
            // Тестовые записи (id ≤ 0) — правдоподобные числа без сервера.
            JSONObject fake = new JSONObject().put("counts", new JSONObject().put("like", (int) (Math.abs(id) * 7 % 40) + 3)
                    .put("fire", (int) (Math.abs(id) * 3 % 9)).put("love", (int) (Math.abs(id) * 11 % 14)).put("laugh", (int) (Math.abs(id) * 5 % 4))).put("comments", (int) (Math.abs(id) * 5 % 12)).put("mine", JSONObject.NULL);
            JSONObject saved = id > 0 ? null : this.demoReactions.get(kind + id);
            applyReactions(footer, kind, id, id > 0 ? new JSONObject().put("counts", new JSONObject()).put("comments", 0).put("mine", JSONObject.NULL) : saved != null ? saved : fake);
        } catch (JSONException ignored) {
        }
        return footer;
    }

    private TextView reactionChip(String label, int icon, boolean on) {
        TextView chip = text(label, 13, on ? onAccent() : ink(), true);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setPadding(dp(icon != 0 ? 10.0f : 12.0f), 0, dp(12.0f), 0);
        chip.setBackground(on ? accentPill(16) : surface(secondaryContainer(), 16, 0));
        if (icon != 0) {
            Drawable drawable = getDrawable(icon).mutate();
            drawable.setTint(on ? onAccent() : ink());
            drawable.setBounds(0, 0, dp(16.0f), dp(16.0f));
            chip.setCompoundDrawablesRelative(drawable, null, null, null);
            chip.setCompoundDrawablePadding(dp(5.0f));
        }
        chip.setFocusable(true);
        pop(chip, 0.9f);
        return chip;
    }

    private void applyReactions(final LinearLayout footer, final String kind, final long id, JSONObject summary) {
        footer.removeAllViews();
        JSONObject counts = summary.optJSONObject("counts");
        if (counts == null) {
            counts = new JSONObject();
        }
        final String mine = summary.isNull("mine") ? null : summary.optString("mine", null);
        // Реакции с числами — по убыванию, своя подсвечена; прокручиваются, если их много.
        java.util.List<Integer> order = new java.util.ArrayList<>();
        for (int i = 0; i < REACTION_KEYS.length; i++) {
            if (counts.optInt(REACTION_KEYS[i]) > 0 || REACTION_KEYS[i].equals(mine)) {
                order.add(i);
            }
        }
        final JSONObject c = counts;
        order.sort((x, y) -> c.optInt(REACTION_KEYS[y]) - c.optInt(REACTION_KEYS[x]));
        LinearLayout chips = new LinearLayout(this);
        chips.setGravity(Gravity.CENTER_VERTICAL);
        for (int i : order) {
            final String key = REACTION_KEYS[i];
            TextView chip = reactionChip(REACTION_EMOJI[i] + "  " + Math.max(1, counts.optInt(key)), 0, key.equals(mine));
            chip.setTextSize(14);
            chip.setOnClickListener(v -> react(footer, kind, id, key));
            chips.addView(chip, chipParams());
        }
        final TextView add = reactionChip(order.isEmpty() ? "☺  Реакция" : "☺ +", 0, false);
        add.setContentDescription("Поставить реакцию");
        add.setOnClickListener(v -> showReactionPicker(add, footer, kind, id, mine));
        chips.addView(add, chipParams());
        android.widget.HorizontalScrollView strip = new android.widget.HorizontalScrollView(this);
        strip.setHorizontalScrollBarEnabled(false);
        strip.addView(chips);
        footer.addView(strip, new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView comments = reactionChip(String.valueOf(summary.optInt("comments")), R.drawable.ic_chat_empty, false);
        comments.setContentDescription("Комментарии");
        comments.setOnClickListener(v -> openComments(footer, kind, id));
        LinearLayout.LayoutParams commentParams = new LinearLayout.LayoutParams(-2, dp(32.0f));
        commentParams.setMarginStart(dp(6.0f));
        footer.addView(comments, commentParams);
    }

    /** Панель реакций над кнопкой: крупные эмодзи в пилюле, выбранная подсвечена, появляются с пружинкой. */
    private void showReactionPicker(View anchor, final LinearLayout footer, final String kind, final long id, String mine) {
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(6.0f), dp(4.0f), dp(6.0f), dp(4.0f));
        bar.setBackground(surface(containerHigh(), 26, surfaceOutline()));
        final android.widget.PopupWindow popup = new android.widget.PopupWindow(bar, -2, -2, true);
        popup.setOutsideTouchable(true);
        popup.setElevation(dp(10.0f));
        popup.setBackgroundDrawable(new ColorDrawable(0));
        int cell = dp(40.0f);
        for (int i = 0; i < REACTION_KEYS.length; i++) {
            final String key = REACTION_KEYS[i];
            TextView emoji = text(REACTION_EMOJI[i], 24, ink(), false);
            emoji.setGravity(Gravity.CENTER);
            if (key.equals(mine)) {
                emoji.setBackground(surface(primaryContainer(), 20, 0));
            }
            emoji.setScaleX(0.3f);
            emoji.setScaleY(0.3f);
            emoji.setAlpha(0.0f);
            emoji.animate().scaleX(1.0f).scaleY(1.0f).alpha(1.0f).setStartDelay(i * 22L).setDuration(220L)
                    .setInterpolator(new android.view.animation.OvershootInterpolator(2.2f)).start();
            emoji.setOnTouchListener((v, e) -> {
                if (e.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                    v.animate().scaleX(1.35f).scaleY(1.35f).translationY(-dp(6.0f)).setDuration(110L).start();
                } else if (e.getAction() == android.view.MotionEvent.ACTION_CANCEL) {
                    v.animate().scaleX(1.0f).scaleY(1.0f).translationY(0.0f).setDuration(110L).start();
                }
                return false;
            });
            emoji.setOnClickListener(v -> {
                popup.dismiss();
                react(footer, kind, id, key);
            });
            bar.addView(emoji, new LinearLayout.LayoutParams(cell, cell));
        }
        bar.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
        int[] at = new int[2];
        anchor.getLocationOnScreen(at);
        int screen = getResources().getDisplayMetrics().widthPixels;
        int x = Math.max(dp(8.0f), Math.min(at[0], screen - bar.getMeasuredWidth() - dp(8.0f)));
        int y = Math.max(dp(8.0f), at[1] - bar.getMeasuredHeight() - dp(8.0f));
        popup.showAtLocation(anchor, Gravity.NO_GRAVITY, x, y);
    }

    private LinearLayout.LayoutParams chipParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, dp(32.0f));
        params.setMarginEnd(dp(6.0f));
        return params;
    }

    private void react(final LinearLayout footer, final String kind, final long id, String reaction) {
        if (id <= 0) {
            reactLocally(footer, kind, id, reaction);
            return;
        }
        try {
            serverCall("/v1/reactions", new JSONObject().put("kind", kind).put("id", id).put("reaction", reaction),
                    result -> applyReactions(footer, kind, id, result), null);
        } catch (JSONException ignored) {
        }
    }

    // Тестовые записи (id ≤ 0): реакции и комментарии работают локально, без сервера — чтобы всё можно было потрогать.
    private final java.util.Map<String, JSONObject> demoReactions = new java.util.HashMap<>();
    private final java.util.Map<String, JSONArray> demoComments = new java.util.HashMap<>();
    private static final String[][] DEMO_COMMENT_POOL = {
            {"max_dev", "Огонь 🔥"}, {"anya_pulse", "Согласна на все сто"}, {"katya.art", "Красиво получилось!"},
            {"sasha_run", "Я в деле"}, {"dima_test", "А когда следующая часть?"}, {"chatpuls_team", "Спасибо, что тестите!"},
            {"max_test", "Плюсую"}, {"anya_test", "Ахаха, классика"}, {"katya.art", "Сохранила себе"},
            {"max_dev", "Надо попробовать"}, {"sasha_run", "Мотивирует"}, {"dima_test", "Жиза"}};

    private JSONObject demoSummary(String kind, long id) {
        JSONObject saved = this.demoReactions.get(kind + id);
        if (saved != null) {
            return saved;
        }
        try {
            return new JSONObject().put("counts", new JSONObject().put("like", (int) (Math.abs(id) * 7 % 40) + 3)
                    .put("fire", (int) (Math.abs(id) * 3 % 9)).put("love", (int) (Math.abs(id) * 11 % 14)).put("laugh", (int) (Math.abs(id) * 5 % 4))).put("comments", (int) (Math.abs(id) * 5 % 12)).put("mine", JSONObject.NULL);
        } catch (JSONException e) {
            return new JSONObject();
        }
    }

    private void reactLocally(LinearLayout footer, String kind, long id, String reaction) {
        try {
            JSONObject summary = new JSONObject(demoSummary(kind, id).toString());
            JSONObject counts = summary.optJSONObject("counts");
            if (counts == null) {
                counts = new JSONObject();
                summary.put("counts", counts);
            }
            String mine = summary.isNull("mine") ? null : summary.optString("mine", null);
            if (mine != null) {
                counts.put(mine, Math.max(0, counts.optInt(mine) - 1));
            }
            if (reaction.equals(mine)) {
                summary.put("mine", JSONObject.NULL);
            } else {
                counts.put(reaction, counts.optInt(reaction) + 1);
                summary.put("mine", reaction);
            }
            this.demoReactions.put(kind + id, summary);
            applyReactions(footer, kind, id, summary);
        } catch (JSONException ignored) {
        }
    }

    private JSONArray demoCommentList(String kind, long id) {
        JSONArray list = this.demoComments.get(kind + id);
        if (list == null) {
            list = new JSONArray();
            int count = demoSummary(kind, id).optInt("comments");
            long now = System.currentTimeMillis();
            for (int i = 0; i < count; i++) {
                String[] c = DEMO_COMMENT_POOL[(int) ((Math.abs(id) * 3 + i) % DEMO_COMMENT_POOL.length)];
                try {
                    list.put(new JSONObject().put("author", c[0]).put("text", c[1]).put("time", now - (count - i) * 7L * 60_000L));
                } catch (JSONException ignored) {
                }
            }
            this.demoComments.put(kind + id, list);
        }
        return list;
    }

    /** Тестовые записи на своей странице «Вы»: видео, GIF, фото, репост и обычный текст. */
    private void showMyDemoPosts() {
        long now = System.currentTimeMillis();
        JSONArray posts = new JSONArray();
        try {
            posts.put(new JSONObject().put("id", -200).put("author", user()).put("text", "Мой первый видео-пост").put("video", "demo")
                    .put("time", now - 25 * 60_000L).put("audience", "all"));
            posts.put(new JSONObject().put("id", -201).put("author", user()).put("text", "Пульс бьётся — chatPuls живой").put("gif", "demo")
                    .put("time", now - 2 * 3_600_000L).put("audience", "all"));
            posts.put(new JSONObject().put("id", -202).put("author", user()).put("text", "Закат в горах. Сохраню в галерею").put("photo", "demo")
                    .put("time", now - 5 * 3_600_000L).put("audience", "friends"));
            posts.put(new JSONObject().put("id", -203).put("author", user()).put("text", "Согласен, это лучший мессенджер!")
                    .put("repost", new JSONObject().put("author", "anya_pulse").put("text", "Наконец-то переехали на chatPuls всей компанией.").put("photo", "demo"))
                    .put("time", now - 9 * 3_600_000L).put("audience", "all"));
            posts.put(new JSONObject().put("id", -204).put("author", user()).put("text", "Это запись только для близких — их видят друзья с пульсом от 60.")
                    .put("time", now - 26 * 3_600_000L).put("audience", "close"));
        } catch (JSONException ignored) {
        }
        LinearLayout list = column();
        this.content.addView(list, new LinearLayout.LayoutParams(-1, -2));
        list.addView(demoBadge());
        feedSection(list, "Мои записи", posts);
    }

    /** Картинка тестовой записи из ресурсов: фото или GIF (GIF анимируется на Android 9+). */
    private void addDemoImage(LinearLayout card, int res, boolean gif) {
        ImageView media = new ImageView(this);
        media.setAdjustViewBounds(true);
        media.setMaxHeight(dp(420.0f));
        media.setScaleType(ImageView.ScaleType.FIT_CENTER);
        media.setBackground(surface(secondaryContainer(), 14, 0));
        media.setClipToOutline(true);
        try {
            if (gif && Build.VERSION.SDK_INT >= 28) {
                Drawable drawable = android.graphics.ImageDecoder.decodeDrawable(android.graphics.ImageDecoder.createSource(getResources(), res));
                media.setImageDrawable(drawable);
                if (drawable instanceof android.graphics.drawable.AnimatedImageDrawable) {
                    ((android.graphics.drawable.AnimatedImageDrawable) drawable).start();
                }
            } else {
                media.setImageBitmap(BitmapFactory.decodeStream(getResources().openRawResource(res)));
            }
        } catch (Exception ignored) {
        }
        FrameLayout frame = new FrameLayout(this);
        frame.addView(media, new FrameLayout.LayoutParams(-1, -2));
        if (gif) {
            TextView badge = text("GIF", 11, 0xFFFFFFFF, true);
            badge.setPadding(dp(8.0f), dp(3.0f), dp(8.0f), dp(3.0f));
            badge.setBackground(surface(0x66000000, 10, 0));
            FrameLayout.LayoutParams badgeParams = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.START);
            badgeParams.setMargins(dp(10.0f), dp(10.0f), 0, 0);
            frame.addView(badge, badgeParams);
        }
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(10.0f);
        card.addView(frame, params);
    }

    /** Репост: подпись «Репост» и вложенная карточка исходной записи. */
    private void addRepost(LinearLayout card, JSONObject original) {
        TextView label = text("Репост", 12, muted(), true);
        Drawable icon = getDrawable(R.drawable.ic_repost).mutate();
        icon.setTint(muted());
        icon.setBounds(0, 0, dp(14.0f), dp(14.0f));
        label.setCompoundDrawablesRelative(icon, null, null, null);
        label.setCompoundDrawablePadding(dp(5.0f));
        label.setPadding(0, dp(10.0f), 0, dp(6.0f));
        card.addView(label);
        LinearLayout inner = column();
        inner.setPadding(dp(12.0f), dp(10.0f), dp(12.0f), dp(12.0f));
        inner.setBackground(surface(container(), 14, surfaceOutline()));
        final String author = original.optString("author");
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(dp(26.0f), dp(26.0f));
        avatarParams.setMarginEnd(dp(8.0f));
        head.addView(chatAvatar(author), avatarParams);
        head.addView(text("@" + author, 13, ink(), true));
        head.setOnClickListener(v -> showUserProfile(author));
        inner.addView(head);
        TextView body = text(original.optString("text"), 14, ink(), false);
        body.setPadding(0, dp(6.0f), 0, 0);
        inner.addView(body);
        if ("demo".equals(original.optString("photo"))) {
            addDemoImage(inner, R.raw.demo_photo, false);
        }
        card.addView(inner, new LinearLayout.LayoutParams(-1, -2));
    }

    // ---- Тестовый видео-пост (видео из ресурсов приложения; настоящие видео в постах — когда будет сервер на VPS) ----

    /** Видео в карточке: квадрат со скруглением, играет без звука по кругу; нажатие — звук, повторное — пауза. */
    private void addDemoVideo(LinearLayout card) {
        final FrameLayout frame = new FrameLayout(this);
        frame.setBackground(surface(0xFF1B4F80, 14, 0));
        frame.setClipToOutline(true);
        final android.view.TextureView texture = new android.view.TextureView(this);
        frame.addView(texture, new FrameLayout.LayoutParams(-1, -1));
        final TextView badge = text("ВИДЕО · без звука", 11, 0xFFFFFFFF, true);
        badge.setPadding(dp(10.0f), dp(4.0f), dp(10.0f), dp(4.0f));
        badge.setBackground(surface(0x66000000, 12, 0));
        FrameLayout.LayoutParams badgeParams = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.START);
        badgeParams.setMargins(dp(10.0f), dp(10.0f), 0, 0);
        frame.addView(badge, badgeParams);
        final ImageView paused = new ImageView(this);
        paused.setImageResource(R.drawable.ic_send);
        paused.setImageTintList(ColorStateList.valueOf(0xFFFFFFFF));
        paused.setPadding(dp(16.0f), dp(16.0f), dp(16.0f), dp(16.0f));
        paused.setBackground(surface(0x66000000, 32, 0));
        paused.setVisibility(View.GONE);
        frame.addView(paused, new FrameLayout.LayoutParams(dp(64.0f), dp(64.0f), Gravity.CENTER));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(10.0f);
        card.addView(frame, params);
        // Квадрат: высота = ширине.
        frame.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            int width = r - l;
            if (width > 0 && v.getLayoutParams().height != width) {
                v.getLayoutParams().height = width;
                v.post(v::requestLayout);
            }
        });
        final android.media.MediaPlayer[] player = new android.media.MediaPlayer[1];
        final boolean[] sound = {false};
        texture.setSurfaceTextureListener(new android.view.TextureView.SurfaceTextureListener() {
            @Override
            public void onSurfaceTextureAvailable(android.graphics.SurfaceTexture surfaceTexture, int width, int height) {
                try {
                    android.media.MediaPlayer mp = android.media.MediaPlayer.create(MainActivity.this, R.raw.demo_video);
                    if (mp == null) {
                        return;
                    }
                    player[0] = mp;
                    mp.setSurface(new android.view.Surface(surfaceTexture));
                    mp.setLooping(true);
                    mp.setVolume(0f, 0f);
                    mp.start();
                } catch (RuntimeException ignored) {
                }
            }

            @Override
            public void onSurfaceTextureSizeChanged(android.graphics.SurfaceTexture surfaceTexture, int width, int height) {
            }

            @Override
            public boolean onSurfaceTextureDestroyed(android.graphics.SurfaceTexture surfaceTexture) {
                if (player[0] != null) {
                    player[0].release();
                    player[0] = null;
                }
                return true;
            }

            @Override
            public void onSurfaceTextureUpdated(android.graphics.SurfaceTexture surfaceTexture) {
            }
        });
        frame.setOnClickListener(v -> {
            android.media.MediaPlayer mp = player[0];
            if (mp == null) {
                return;
            }
            try {
                if (!mp.isPlaying()) {
                    mp.start();
                    paused.setVisibility(View.GONE);
                } else if (!sound[0]) {
                    sound[0] = true;
                    mp.setVolume(1f, 1f);
                    badge.setText("ВИДЕО · звук");
                } else {
                    mp.pause();
                    paused.setVisibility(View.VISIBLE);
                    popIn(paused, 0.8f);
                }
            } catch (RuntimeException ignored) {
            }
        });
    }

    private void loadReactions(final String kind, final java.util.Map<Long, LinearLayout> footers) {
        StringBuilder ids = new StringBuilder();
        for (Long id : footers.keySet()) {
            if (id > 0) {
                ids.append(ids.length() == 0 ? "" : ",").append(id);
            }
        }
        if (ids.length() == 0 || !onlineAccount()) {
            return;
        }
        serverCall("/v1/reactions?kind=" + kind + "&ids=" + ids, null, result -> {
            JSONArray items = result.optJSONArray("items");
            for (int i = 0; items != null && i < items.length(); i++) {
                JSONObject item = items.optJSONObject(i);
                LinearLayout footer = item == null ? null : footers.get(item.optLong("id"));
                if (footer != null) {
                    applyReactions(footer, kind, item.optLong("id"), item);
                }
            }
        }, null);
    }

    /** Комментарии к записи — нижним листом: список и поле ввода. */
    private void openComments(final LinearLayout footer, final String kind, final long id) {
        final Dialog sheet = new Dialog(this);
        sheet.requestWindowFeature(1);
        LinearLayout panel = column();
        panel.setPadding(dp(20.0f), dp(10.0f), dp(20.0f), dp(20.0f));
        panel.addView(text("Комментарии", 20, ink(), true));
        final LinearLayout list = column();
        ScrollView scroller = new ScrollView(this);
        scroller.addView(list);
        panel.addView(scroller, new LinearLayout.LayoutParams(-1, dp(280.0f)));
        TextView loading = text("Загрузка…", 14, muted(), false);
        loading.setPadding(0, dp(10.0f), 0, 0);
        list.addView(loading);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        final EditText input = field("Написать комментарий…", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(1000)});
        row.addView(input, new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button send = iconOnly(button("", true), R.drawable.ic_send, 20, onAccent());
        row.addView(send, new LinearLayout.LayoutParams(dp(52.0f), dp(48.0f)));
        panel.addView(row, new LinearLayout.LayoutParams(-1, -2));
        final java.util.function.Consumer<JSONObject> show = result -> {
            list.removeAllViews();
            JSONArray comments = result.optJSONArray("comments");
            if (comments == null || comments.length() == 0) {
                TextView empty = text("Пока нет комментариев. Будьте первым!", 14, muted(), false);
                empty.setPadding(0, dp(10.0f), 0, 0);
                list.addView(empty);
                return;
            }
            for (int i = 0; i < comments.length(); i++) {
                JSONObject c = comments.optJSONObject(i);
                if (c == null) {
                    continue;
                }
                LinearLayout item = new LinearLayout(this);
                item.setPadding(0, dp(8.0f), 0, dp(8.0f));
                String author = c.optString("author");
                FrameLayout avatar = chatAvatar(author);
                LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(dp(32.0f), dp(32.0f));
                avatarParams.setMarginEnd(dp(10.0f));
                item.addView(avatar, avatarParams);
                LinearLayout texts = column();
                texts.addView(text((author.equals(user()) ? "Вы" : "@" + author) + " · "
                        + DateUtils.getRelativeTimeSpanString(c.optLong("time"), System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS), 12, muted(), true));
                texts.addView(mentions(text(c.optString("text"), 15, ink(), false)));
                item.addView(texts, new LinearLayout.LayoutParams(0, -2, 1.0f));
                list.addView(item);
            }
            scroller.post(() -> scroller.fullScroll(View.FOCUS_DOWN));
        };
        final Runnable reload = () -> {
            if (id <= 0) {
                try {
                    show.accept(new JSONObject().put("comments", demoCommentList(kind, id)));
                } catch (JSONException ignored) {
                }
                return;
            }
            serverCall("/v1/comments?kind=" + kind + "&id=" + id, null, show::accept, () -> {
                list.removeAllViews();
                list.addView(text("Нет связи с сервером", 14, muted(), false));
            });
        };
        send.setOnClickListener(v -> {
            String value = input.getText().toString().trim();
            if (value.isEmpty()) {
                return;
            }
            if (id <= 0) {
                // Тестовая запись: комментарий только на этом телефоне.
                try {
                    demoCommentList(kind, id).put(new JSONObject().put("author", user()).put("text", value).put("time", System.currentTimeMillis()));
                    JSONObject summary = new JSONObject(demoSummary(kind, id).toString());
                    summary.put("comments", demoCommentList(kind, id).length());
                    this.demoReactions.put(kind + id, summary);
                    applyReactions(footer, kind, id, summary);
                } catch (JSONException ignored) {
                }
                input.setText("");
                reload.run();
                return;
            }
            try {
                serverCall("/v1/comments", new JSONObject().put("kind", kind).put("id", id).put("text", value), result -> {
                    input.setText("");
                    reload.run();
                    java.util.Map<Long, LinearLayout> one = new java.util.HashMap<>();
                    one.put(id, footer);
                    loadReactions(kind, one); // обновить счётчик комментариев на карточке
                }, null);
            } catch (JSONException ignored) {
            }
        });
        reload.run();
        showSheet(sheet, panel);
    }

    /** Новая публикация в сообществе (только для участников). */
    private void writeToCommunity(final JSONObject community) {
        final Dialog sheet = new Dialog(this);
        sheet.requestWindowFeature(1);
        LinearLayout panel = column();
        panel.setPadding(dp(20.0f), dp(10.0f), dp(20.0f), dp(24.0f));
        panel.addView(text("Публикация в «" + community.optString("name") + "»", 18, ink(), true));
        final EditText input = field("Что нового в сообществе?", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setSingleLine(false);
        input.setMaxLines(6);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(2000)});
        panel.addView(input, new LinearLayout.LayoutParams(-1, -2));
        addMediaPicker(panel);
        Button publish = button("Опубликовать", true);
        LinearLayout.LayoutParams publishParams = new LinearLayout.LayoutParams(-1, -2);
        publishParams.topMargin = dp(10.0f);
        panel.addView(publish, publishParams);
        publish.setOnClickListener(v -> {
            String value = input.getText().toString().trim();
            if (value.isEmpty() && this.pendingMedia == null) {
                return;
            }
            publish.setEnabled(false);
            try {
                JSONObject body = new JSONObject().put("id", community.optLong("id")).put("text", value);
                if (this.pendingMedia != null) {
                    body.put("image", this.pendingMedia);
                }
                serverCall("/v1/communities/posts", body, result -> {
                    this.pendingMedia = null;
                    sheet.dismiss();
                    Toast.makeText(this, "Опубликовано в «" + community.optString("name") + "»", Toast.LENGTH_SHORT).show();
                }, () -> publish.setEnabled(true));
            } catch (JSONException ignored) {
            }
        });
        input.requestFocus();
        showSheet(sheet, panel);
    }

    private void showServerFeed() {
        final LinearLayout list = column();
        this.content.addView(list, new LinearLayout.LayoutParams(-1, -2));
        newCard(list).addView(text("Загрузка ленты…", 14, muted(), false));
        serverCall("/v1/feed", null, result -> {
            list.removeAllViews();
            // Под галереей — разделы, как в звонках: мои записи и записи друзей/подписок.
            JSONArray posts = result.optJSONArray("posts");
            JSONArray mine = new JSONArray();
            JSONArray others = new JSONArray();
            for (int i = 0; posts != null && i < posts.length(); i++) {
                JSONObject post = posts.optJSONObject(i);
                if (post != null) {
                    (post.optString("author").equals(user()) ? mine : others).put(post);
                }
            }
            if (mine.length() == 0) {
                newCard(list).addView(text("Записей пока нет — нажмите «Что нового?».", 14, muted(), false));
            } else {
                showPosts(list, mine, null); // заголовок «Записи» уже есть над секцией
            }
        }, () -> {
            list.removeAllViews();
            newCard(list).addView(text("Нет связи с сервером", 14, muted(), false));
        });
    }

    /** «Рекомендации»: люди — сначала те, кто на вас подписан, и с кем уже есть пульс. */
    private void showRecommendations() {
        final LinearLayout list = column();
        this.content.addView(list, new LinearLayout.LayoutParams(-1, -2));
        if (!onlineAccount()) {
            newCard(list).addView(text("Рекомендации появятся, когда вы войдёте на сервер.", 14, muted(), false));
            return;
        }
        newCard(list).addView(text("Подбираем людей…", 14, muted(), false));
        serverCall("/v1/people", null, result -> {
            list.removeAllViews();
            JSONArray people = result.optJSONArray("people");
            List<JSONObject> picks = new ArrayList<>();
            for (int i = 0; people != null && i < people.length(); i++) {
                JSONObject person = people.optJSONObject(i);
                if (person != null && !person.optBoolean("following")) {
                    picks.add(person);
                }
            }
            picks.sort((a, b) -> Boolean.compare(b.optBoolean("followsMe"), a.optBoolean("followsMe")));
            if (picks.isEmpty()) {
                newCard(list).addView(text("Вы уже подписаны на всех на этом сервере", 14, muted(), false));
                return;
            }
            TextView title = text("Возможно, вы знакомы", 13, muted(), true);
            title.setPadding(dp(4.0f), 0, 0, dp(8.0f));
            list.addView(title);
            for (JSONObject person : picks) {
                personRow(list, person, true, this::render);
            }
        }, () -> {
            list.removeAllViews();
            newCard(list).addView(text("Нет связи с сервером", 14, muted(), false));
        });
    }



    // ---- Стена: свои записи (пока хранятся на устройстве) ----

    private String wallPostsKey() {
        return wallProfileKey() + "posts";
    }

    private org.json.JSONArray wallPosts() {
        try {
            return new org.json.JSONArray(this.preferences.getString(wallPostsKey(), "[]"));
        } catch (JSONException e) {
            return new org.json.JSONArray();
        }
    }

    private void showWallPosts(boolean composer) {
        if (composer) {
            LinearLayout card = newCard();
            final EditText input = field("Что у вас нового?", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            input.setSingleLine(false);
            input.setMaxLines(6);
            input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(2000)});
            card.addView(input, new LinearLayout.LayoutParams(-1, -2));
            Button publish = button("Опубликовать", true);
            LinearLayout.LayoutParams publishParams = new LinearLayout.LayoutParams(-1, -2);
            publishParams.topMargin = dp(8.0f);
            card.addView(publish, publishParams);
            publish.setOnClickListener(v -> {
                String value = input.getText().toString().trim();
                if (value.isEmpty()) {
                    return;
                }
                org.json.JSONArray posts = wallPosts();
                org.json.JSONArray next = new org.json.JSONArray();
                try {
                    next.put(new JSONObject().put("text", value).put("time", System.currentTimeMillis()));
                    for (int i = 0; i < posts.length() && i < 199; i++) {
                        next.put(posts.get(i));
                    }
                } catch (JSONException e) {
                    return;
                }
                this.preferences.edit().putString(wallPostsKey(), next.toString()).apply();
                render();
            });
        }
        org.json.JSONArray posts = wallPosts();
        if (posts.length() == 0) {
            newCard().addView(text(composer ? "Записей на стене пока нет. Напишите первую." : "В ленте пока пусто: здесь появятся ваши записи и истории.", 14, muted(), false));
            return;
        }
        for (int i = 0; i < posts.length(); i++) {
            JSONObject post = posts.optJSONObject(i);
            if (post == null) {
                continue;
            }
            final long time = post.optLong("time");
            LinearLayout card = newCard();
            LinearLayout head = new LinearLayout(this);
            head.setGravity(Gravity.CENTER_VERTICAL);
            FrameLayout avatar = outlinedAvatar();
            showProfilePhoto(avatar, wallProfileKey(), "♙", 14, ink());
            LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(dp(34.0f), dp(34.0f));
            avatarParams.setMarginEnd(dp(10.0f));
            head.addView(avatar, avatarParams);
            LinearLayout who = column();
            who.addView(text(onlineAccount() ? "@" + user() : "Вы", 14, ink(), true));
            who.addView(text(DateUtils.getRelativeTimeSpanString(time, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString(), 12, muted(), false));
            head.addView(who, new LinearLayout.LayoutParams(0, -2, 1.0f));
            card.addView(head);
            TextView body = mentions(text(post.optString("text"), 15, ink(), false));
            body.setPadding(0, dp(10.0f), 0, 0);
            card.addView(body);
            card.setOnLongClickListener(v -> {
                showDialog(new SheetBuilder().setTitle("Удалить запись?").setNegativeButton("Отмена", null)
                        .setPositiveButton("Удалить", (dialog, which) -> deleteWallPost(time)).create());
                return true;
            });
        }
    }

    private void deleteWallPost(long time) {
        org.json.JSONArray posts = wallPosts();
        org.json.JSONArray next = new org.json.JSONArray();
        for (int i = 0; i < posts.length(); i++) {
            JSONObject post = posts.optJSONObject(i);
            if (post != null && post.optLong("time") != time) {
                next.put(post);
            }
        }
        this.preferences.edit().putString(wallPostsKey(), next.toString()).apply();
        render();
    }

    // ---- Фотоальбом: фото из галереи телефона ----

    private String albumKey() {
        return wallProfileKey() + "album";
    }

    private List<String> albumPhotos() {
        List<String> result = new ArrayList<>();
        try {
            org.json.JSONArray array = new org.json.JSONArray(this.preferences.getString(albumKey(), "[]"));
            for (int i = 0; i < array.length(); i++) {
                result.add(array.getString(i));
            }
        } catch (JSONException ignored) {
        }
        return result;
    }

    private void saveAlbum(List<String> photos) {
        this.preferences.edit().putString(albumKey(), new org.json.JSONArray(photos).toString()).apply();
    }

    private void pickAlbumPhotos() {
        Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        try {
            startActivityForResult(picker, ALBUM_PICKER);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Выбор фото недоступен", Toast.LENGTH_SHORT).show();
        }
    }

    private void addAlbumPhotos(Intent data) {
        List<Uri> picked = new ArrayList<>();
        if (data.getClipData() != null) {
            for (int i = 0; i < data.getClipData().getItemCount(); i++) {
                picked.add(data.getClipData().getItemAt(i).getUri());
            }
        } else if (data.getData() != null) {
            picked.add(data.getData());
        }
        List<String> photos = albumPhotos();
        for (Uri uri : picked) {
            try {
                getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (SecurityException ignored) {
            }
            String value = uri.toString();
            photos.remove(value);
            photos.add(0, value);
        }
        saveAlbum(photos);
        if (this.openFolder != null && !this.openFolder.isEmpty()) {
            List<String> inFolder = folderPhotos(this.openFolder);
            for (Uri uri : picked) {
                inFolder.remove(uri.toString());
                inFolder.add(0, uri.toString());
            }
            saveFolder(this.openFolder, inFolder);
        }
        if (this.page == 6) {
            render();
        }
    }

    // ---- Моя галерея: «Все фото» + папки (категории), которые создаёт пользователь. Хранятся на телефоне. ----
    private String openFolder; // null — галерея закрыта, "" — все фото, иначе имя папки

    private String foldersKey() {
        return wallProfileKey() + "folders";
    }

    private org.json.JSONArray folders() {
        try {
            return new org.json.JSONArray(this.preferences.getString(foldersKey(), "[]"));
        } catch (JSONException e) {
            return new org.json.JSONArray();
        }
    }

    private List<String> folderPhotos(String name) {
        if (name.isEmpty()) {
            return albumPhotos();
        }
        List<String> result = new ArrayList<>();
        org.json.JSONArray all = folders();
        for (int i = 0; i < all.length(); i++) {
            JSONObject folder = all.optJSONObject(i);
            if (folder != null && name.equals(folder.optString("name"))) {
                org.json.JSONArray photos = folder.optJSONArray("photos");
                for (int j = 0; photos != null && j < photos.length(); j++) {
                    result.add(photos.optString(j));
                }
            }
        }
        return result;
    }

    private void saveFolder(String name, List<String> photos) {
        if (name.isEmpty()) {
            saveAlbum(photos);
            return;
        }
        org.json.JSONArray all = folders();
        boolean found = false;
        for (int i = 0; i < all.length(); i++) {
            JSONObject folder = all.optJSONObject(i);
            if (folder != null && name.equals(folder.optString("name"))) {
                try {
                    folder.put("photos", new org.json.JSONArray(photos));
                } catch (JSONException ignored) {
                }
                found = true;
            }
        }
        if (!found) {
            try {
                all.put(new JSONObject().put("name", name).put("photos", new org.json.JSONArray(photos)));
            } catch (JSONException ignored) {
            }
        }
        this.preferences.edit().putString(foldersKey(), all.toString()).apply();
    }

    private void deleteFolder(String name) {
        org.json.JSONArray all = folders();
        org.json.JSONArray kept = new org.json.JSONArray();
        for (int i = 0; i < all.length(); i++) {
            JSONObject folder = all.optJSONObject(i);
            if (folder != null && !name.equals(folder.optString("name"))) {
                kept.put(folder);
            }
        }
        this.preferences.edit().putString(foldersKey(), kept.toString()).apply();
    }

    /** «Моя галерея» в Ленте: горизонтальный ряд папок-баннеров. */
    private void showGallery() {
        profileSectionHeader(this.content, "Галерея  ·  " + albumPhotos().size());
        HorizontalScrollView slider = new HorizontalScrollView(this);
        slider.setHorizontalScrollBarEnabled(false);
        slider.setClipToPadding(false);
        LinearLayout row = new LinearLayout(this);
        slider.addView(row, new FrameLayout.LayoutParams(-2, -2));
        addFolderCard(row, "", "Все фото", albumPhotos());
        org.json.JSONArray all = folders();
        for (int i = 0; i < all.length(); i++) {
            JSONObject folder = all.optJSONObject(i);
            if (folder != null) {
                String name = folder.optString("name");
                addFolderCard(row, name, name, folderPhotos(name));
            }
        }
        // «Новая папка»
        LinearLayout add = column();
        add.setGravity(Gravity.CENTER);
        add.setBackground(new RippleDrawable(ColorStateList.valueOf(this.dark ? 0x22FFFFFF : 0x1A000000), surface(0, 18, surfaceOutline()), null));
        add.setContentDescription("Новая папка");
        add.setFocusable(true);
        add.setOnClickListener(v -> createFolder());
        pop(add, 0.95f);
        ImageView plus = new ImageView(this);
        plus.setImageResource(R.drawable.ic_archive);
        plus.setImageTintList(ColorStateList.valueOf(accent()));
        LinearLayout.LayoutParams plusParams = new LinearLayout.LayoutParams(dp(28.0f), dp(28.0f));
        plusParams.gravity = Gravity.CENTER_HORIZONTAL;
        add.addView(plus, plusParams);
        TextView addLabel = text("Новая папка", 13, accent(), true);
        addLabel.setPadding(0, dp(8.0f), 0, 0);
        addLabel.setGravity(Gravity.CENTER);
        add.addView(addLabel, new LinearLayout.LayoutParams(-2, -2));
        LinearLayout.LayoutParams addParams = new LinearLayout.LayoutParams(dp(120.0f), dp(150.0f));
        addParams.setMarginStart(dp(10.0f));
        row.addView(add, addParams);
        LinearLayout.LayoutParams sliderParams = new LinearLayout.LayoutParams(-1, -2);
        sliderParams.bottomMargin = dp(14.0f);
        this.content.addView(slider, sliderParams);
    }

    private void addFolderCard(LinearLayout row, final String key, String label, List<String> photos) {
        FrameLayout card = new FrameLayout(this);
        card.setBackground(surface(containerHigh(), 18, 0));
        card.setClipToOutline(true);
        card.setFocusable(true);
        card.setContentDescription(label + ", фото: " + photos.size());
        card.setOnClickListener(v -> {
            this.openFolder = key;
            render();
        });
        if (!key.isEmpty()) {
            card.setOnLongClickListener(v -> {
                actionSheet(label, new String[]{"Удалить папку"}, (dialog, which) -> {
                    deleteFolder(key);
                    render();
                });
                return true;
            });
        }
        pop(card, 0.95f);
        ImageView cover = new ImageView(this);
        cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        card.addView(cover, new FrameLayout.LayoutParams(-1, -1));
        if (!photos.isEmpty()) {
            loadThumbnail(cover, Uri.parse(photos.get(0)), dp(200.0f));
        } else {
            cover.setImageResource(R.drawable.ic_image);
            cover.setScaleType(ImageView.ScaleType.CENTER);
            cover.setImageTintList(ColorStateList.valueOf(muted()));
        }
        LinearLayout caption = column();
        caption.setPadding(dp(10.0f), dp(18.0f), dp(10.0f), dp(8.0f));
        caption.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0x00000000, 0xA0000000, 0xE6000000}));
        TextView name = text(label, 14, 0xFFFFFFFF, true);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        caption.addView(name);
        caption.addView(text(photos.size() + " фото", 11, 0xDDFFFFFF, false));
        card.addView(caption, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(120.0f), dp(150.0f));
        if (row.getChildCount() > 0) {
            params.setMarginStart(dp(10.0f));
        }
        row.addView(card, params);
    }

    private void createFolder() {
        final Dialog sheet = new Dialog(this);
        sheet.requestWindowFeature(1);
        LinearLayout panel = column();
        panel.setPadding(dp(20.0f), dp(10.0f), dp(20.0f), dp(24.0f));
        panel.addView(text("Новая папка", 20, ink(), true));
        final EditText input = field("Название, например «Путешествия»", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(40)});
        panel.addView(input, new LinearLayout.LayoutParams(-1, -2));
        Button create = button("Создать", true);
        LinearLayout.LayoutParams createParams = new LinearLayout.LayoutParams(-1, -2);
        createParams.topMargin = dp(10.0f);
        panel.addView(create, createParams);
        create.setOnClickListener(v -> {
            String name = input.getText().toString().trim();
            if (name.isEmpty()) {
                return;
            }
            if (name.equals("Все фото") || !folderPhotos(name).isEmpty() || folderExists(name)) {
                Toast.makeText(this, "Такая папка уже есть", Toast.LENGTH_SHORT).show();
                return;
            }
            saveFolder(name, new ArrayList<>());
            sheet.dismiss();
            this.openFolder = name;
            render();
        });
        input.requestFocus();
        showSheet(sheet, panel);
    }

    private boolean folderExists(String name) {
        org.json.JSONArray all = folders();
        for (int i = 0; i < all.length(); i++) {
            JSONObject folder = all.optJSONObject(i);
            if (folder != null && name.equals(folder.optString("name"))) {
                return true;
            }
        }
        return false;
    }

    /** Открытая папка галереи: сетка фото 3 в ряд. */
    private void showFolder(final String key) {
        TextView back = text("Галерея", 15, accent(), true);
        Drawable backIcon = getDrawable(R.drawable.ic_back).mutate();
        backIcon.setTint(accent());
        backIcon.setBounds(0, 0, dp(18.0f), dp(18.0f));
        back.setCompoundDrawablesRelative(backIcon, null, null, null);
        back.setCompoundDrawablePadding(dp(4.0f));
        back.setPadding(dp(4.0f), dp(4.0f), dp(8.0f), dp(8.0f));
        back.setOnClickListener(v -> {
            this.openFolder = null;
            render();
        });
        this.content.addView(back);
        final List<String> photos = folderPhotos(key);
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(text((key.isEmpty() ? "Все фото" : key) + " · " + photos.size(), 18, ink(), true), new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button add = button("+ Фото", true);
        add.setOnClickListener(v -> pickAlbumPhotos());
        top.addView(add, new LinearLayout.LayoutParams(-2, dp(40.0f)));
        this.content.addView(top);
        if (photos.isEmpty()) {
            emptyState(this.content, R.drawable.ic_image, "В папке пока нет фото.", null, null);
            return;
        }
        final int columns = 3;
        final int gap = dp(4.0f);
        int width = this.content.getWidth() > 0 ? this.content.getWidth() : getResources().getDisplayMetrics().widthPixels - dp(32.0f);
        final int cellSize = Math.max(dp(60.0f), (width - gap * (columns - 1)) / columns);
        LinearLayout row = null;
        for (int i = 0; i < photos.size(); i++) {
            if (i % columns == 0) {
                row = new LinearLayout(this);
                LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, -2);
                rowParams.topMargin = gap;
                this.content.addView(row, rowParams);
            }
            final String photo = photos.get(i);
            ImageView thumb = new ImageView(this);
            thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
            thumb.setBackground(surface(secondaryContainer(), 10, 0));
            thumb.setClipToOutline(true);
            thumb.setOnClickListener(v -> openImage(Uri.parse(photo), key.isEmpty() ? "Все фото" : key));
            thumb.setOnLongClickListener(v -> {
                actionSheet("Фото", new String[]{"Удалить из папки"}, (dialog, which) -> {
                    List<String> current = folderPhotos(key);
                    current.remove(photo);
                    saveFolder(key, current);
                    render();
                });
                return true;
            });
            LinearLayout.LayoutParams thumbParams = new LinearLayout.LayoutParams(0, cellSize, 1.0f);
            if (i % columns != 0) {
                thumbParams.setMarginStart(gap);
            }
            row.addView(thumb, thumbParams);
            loadThumbnail(thumb, Uri.parse(photo), dp(140.0f));
        }
        if (photos.size() % columns != 0) {
            for (int i = photos.size() % columns; i < columns; i++) {
                LinearLayout.LayoutParams spacer = new LinearLayout.LayoutParams(0, 1, 1.0f);
                spacer.setMarginStart(gap);
                row.addView(new View(this), spacer);
            }
        }
    }

    private void showAlbum() {
        LinearLayout card = newCard();
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        final List<String> photos = albumPhotos();
        top.addView(text(photos.isEmpty() ? "Альбом" : "Альбом · " + photos.size(), 16, ink(), true), new LinearLayout.LayoutParams(0, -2, 1.0f));
        Button add = button("+ Фото", true);
        top.addView(add, new LinearLayout.LayoutParams(-2, dp(40.0f)));
        add.setOnClickListener(v -> pickAlbumPhotos());
        card.addView(top);
        if (photos.isEmpty()) {
            TextView empty = text("Добавьте фото из галереи — они останутся в альбоме на этом телефоне.", 14, muted(), false);
            empty.setPadding(0, dp(10.0f), 0, 0);
            card.addView(empty);
            return;
        }
        final int columns = 3;
        final int gap = dp(4.0f);
        int width = this.content.getWidth() > 0 ? this.content.getWidth() : getResources().getDisplayMetrics().widthPixels;
        final int cellSize = Math.max(dp(60.0f), (width - dp(32.0f) - dp(32.0f) - gap * (columns - 1)) / columns);
        LinearLayout row = null;
        for (int i = 0; i < photos.size(); i++) {
            if (i % columns == 0) {
                row = new LinearLayout(this);
                LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, -2);
                rowParams.topMargin = gap;
                card.addView(row, rowParams);
            }
            final String photo = photos.get(i);
            ImageView thumb = new ImageView(this);
            thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
            thumb.setBackground(surface(secondaryContainer(), 10, 0));
            thumb.setClipToOutline(true);
            thumb.setContentDescription("Фото " + (i + 1));
            thumb.setOnClickListener(v -> openImage(Uri.parse(photo), "Альбом"));
            thumb.setOnLongClickListener(v -> {
                showDialog(new SheetBuilder().setTitle("Убрать фото из альбома?").setMessage("Само фото в галерее останется.")
                        .setNegativeButton("Отмена", null).setPositiveButton("Убрать", (dialog, which) -> {
                            List<String> current = albumPhotos();
                            current.remove(photo);
                            saveAlbum(current);
                            render();
                        }).create());
                return true;
            });
            LinearLayout.LayoutParams thumbParams = new LinearLayout.LayoutParams(0, cellSize, 1.0f);
            if (i % columns != 0) {
                thumbParams.setMarginStart(gap);
            }
            row.addView(thumb, thumbParams);
            loadThumbnail(thumb, Uri.parse(photo), dp(140.0f));
        }
        if (photos.size() % columns != 0) {
            for (int i = photos.size() % columns; i < columns; i++) {
                LinearLayout.LayoutParams spacer = new LinearLayout.LayoutParams(0, 1, 1.0f);
                spacer.setMarginStart(gap);
                row.addView(new View(this), spacer);
            }
        }
    }

    /** Миниатюра из галереи: декодируется в фоне с уменьшением, чтобы не тормозить прокрутку. */
    private void loadThumbnail(final ImageView target, final Uri uri, final int size) {
        final String cacheKey = "thumb:" + uri;
        Bitmap cached = this.photoCache.get(cacheKey);
        if (cached != null) {
            target.setImageBitmap(cached);
            return;
        }
        this.worker.execute(() -> {
            Bitmap bitmap = null;
            try {
                BitmapFactory.Options options = new BitmapFactory.Options();
                options.inJustDecodeBounds = true;
                try (InputStream input = getContentResolver().openInputStream(uri)) {
                    BitmapFactory.decodeStream(input, null, options);
                }
                options.inJustDecodeBounds = false;
                options.inSampleSize = 1;
                while (Math.min(options.outWidth, options.outHeight) / (options.inSampleSize * 2) >= size) {
                    options.inSampleSize *= 2;
                }
                try (InputStream input = getContentResolver().openInputStream(uri)) {
                    bitmap = BitmapFactory.decodeStream(input, null, options);
                }
            } catch (IOException | SecurityException | IllegalArgumentException ignored) {
            }
            final Bitmap result = bitmap;
            this.handler.post(() -> {
                if (result != null) {
                    this.photoCache.put(cacheKey, result);
                    target.setImageBitmap(result);
                }
            });
        });
    }

    /** Полноэкранный просмотр фото (для альбома). */
    private void openImage(Uri uri, String caption) {
        android.app.Dialog viewer = new android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        FrameLayout screen = new FrameLayout(this);
        screen.setBackgroundColor(Color.BLACK);
        ImageView picture = new ImageView(this);
        picture.setScaleType(ImageView.ScaleType.FIT_CENTER);
        screen.addView(picture, new FrameLayout.LayoutParams(-1, -1));
        TextView title = text(caption, 14, Color.WHITE, true);
        FrameLayout.LayoutParams titleParams = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.START);
        titleParams.setMargins(dp(14.0f), dp(18.0f), 0, 0);
        screen.addView(title, titleParams);
        screen.setOnClickListener(v -> viewer.dismiss());
        viewer.setContentView(screen);
        viewer.show();
        loadThumbnail(picture, uri, Math.max(getResources().getDisplayMetrics().widthPixels, dp(400.0f)));
    }

    /** Шапка профиля: фон (своё фото), аватар поверх фона, chatId и почта. */
    /**
     * Своя страница профиля — по образцу стены сообщества: карточка-шапка (фото с историей, имя, @chatId, пилюля «Изменить»),
     * затем секции: «Разделы» (слайдер карточек: друзья, подписчики, подписки, история), «Галерея», «Записи».
     */
    private void showMyWall(LinearLayout parent, boolean showSections) {
        final String key = wallProfileKey();
        // ---- Шапка-карточка: фон профиля (если задан) под затемнением ----
        FrameLayout backdrop = new FrameLayout(this);
        backdrop.setBackground(card());
        backdrop.setClipToOutline(true);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
        cardParams.bottomMargin = dp(4.0f);
        parent.addView(backdrop, cardParams);
        Bitmap coverImage = loadImage(key, "cover");
        if (coverImage != null) {
            ImageView picture = new ImageView(this) {
                @Override
                protected void onMeasure(int widthSpec, int heightSpec) {
                    int width = MeasureSpec.getMode(widthSpec) == MeasureSpec.EXACTLY ? MeasureSpec.getSize(widthSpec) : 0;
                    int height = MeasureSpec.getMode(heightSpec) == MeasureSpec.EXACTLY ? MeasureSpec.getSize(heightSpec) : 0;
                    setMeasuredDimension(width, height);
                }
            };
            picture.setScaleType(ImageView.ScaleType.CENTER_CROP);
            picture.setImageBitmap(coverImage);
            picture.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            backdrop.addView(picture, new FrameLayout.LayoutParams(-1, -1));
        }
        LinearLayout banner = column();
        banner.setPadding(dp(14.0f), dp(14.0f), dp(14.0f), dp(14.0f));
        if (coverImage != null) {
            banner.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, this.dark
                    ? new int[]{0x55101418, 0xF0101418} : new int[]{0x55F7F9FF, 0xF5F7F9FF}));
            banner.setPadding(dp(14.0f), dp(56.0f), dp(14.0f), dp(14.0f));
        }
        backdrop.addView(banner, new FrameLayout.LayoutParams(-1, -2));
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        banner.addView(head);
        // Фото без кольца истории: история — первым кружком ниже, как «Создать» в «Сообществах».
        FrameLayout story = outlinedAvatar();
        showProfilePhoto(story, key, initialOf(user().isEmpty() ? "?" : user()), 26, ink());
        story.setContentDescription("Фото профиля");
        story.setOnClickListener(v -> pickImage(key, "photo"));
        LinearLayout.LayoutParams storyParams = new LinearLayout.LayoutParams(dp(64.0f), dp(64.0f));
        storyParams.setMarginEnd(dp(12.0f));
        head.addView(story, storyParams);
        LinearLayout titles = column();
        String shownName = this.preferences.getString(key + "name", "");
        TextView nameView = text(shownName.isEmpty() ? (onlineAccount() ? "@" + user() : "Мой профиль") : shownName, 19, ink(), true);
        nameView.setSingleLine(true);
        nameView.setEllipsize(TextUtils.TruncateAt.END);
        titles.addView(nameView);
        final TextView meta = text(onlineAccount() ? (shownName.isEmpty() ? "личный профиль" : "@" + user()) : "без сервера · на этом телефоне", 13, muted(), false);
        meta.setSingleLine(true);
        meta.setEllipsize(TextUtils.TruncateAt.END);
        titles.addView(meta);
        head.addView(titles, new LinearLayout.LayoutParams(0, -2, 1.0f));
        // Пилюля действия справа — как «Вступить» у сообщества.
        TextView action = text(onlineAccount() ? "Изменить" : "Войти", 13, onlineAccount() ? ink() : onAccent(), true);
        action.setGravity(Gravity.CENTER);
        action.setPadding(dp(14.0f), 0, dp(14.0f), 0);
        action.setBackground(onlineAccount() ? surface(container(), 16, surfaceOutline()) : accentPill(16));
        pop(action, 0.92f);
        final boolean hasCover = coverImage != null;
        action.setOnClickListener(v -> {
            if (!onlineAccount()) {
                this.settingsTab = 1;
                openPage(2);
                return;
            }
            String[] items = hasCover ? new String[]{"Редактировать профиль", "Сменить фон профиля", "Убрать фон профиля"}
                    : new String[]{"Редактировать профиль", "Добавить фон профиля"};
            actionSheet("Профиль", items, (d, which) -> {
                if (which == 0) {
                    editWallProfile(key);
                } else if (which == 1) {
                    pickImage(key, "cover");
                } else {
                    this.preferences.edit().remove(key + "cover").apply();
                    refreshWall();
                    syncProfileUp();
                }
            });
        });
        head.addView(action, new LinearLayout.LayoutParams(-2, dp(34.0f)));
        String email = this.preferences.getString(key + "email", "");
        if (!email.isEmpty()) {
            TextView about = text(email, 14, ink(), false);
            about.setPadding(0, dp(10.0f), 0, 0);
            banner.addView(about, new LinearLayout.LayoutParams(-1, -2));
        }
        // Ниже баннера на странице «Вы» — только «Галерея» и «Записи». Друзья — счётчиком в баннере (тап — список друзей).
        if (!onlineAccount()) {
            return;
        }
        meta.setOnClickListener(v -> openFriends());
        serverCall("/v1/friends", null, result -> {
            int count = result.optInt("friends");
            int followers = result.optInt("followers");
            meta.setText((shownName.isEmpty() ? "" : "@" + user() + " · ") + count + " " + plural(count, "друг", "друга", "друзей")
                    + " · " + followers + " " + plural(followers, "подписчик", "подписчика", "подписчиков"));
        }, null);
    }


    /** Заголовок секции страницы — как «Каналы» / «Записи» у сообщества. */
    private void profileSectionHeader(LinearLayout parent, String title) {
        TextView header = text(title, 13, muted(), true);
        header.setPadding(dp(4.0f), dp(14.0f), 0, dp(6.0f));
        parent.addView(header);
    }


    private void addProfileSection(LinearLayout tabs, String label, int section) {
        boolean selected = this.feedSection == section;
        TextView tab = text(label, 14, selected ? onAccent() : ink(), true);
        tab.setGravity(Gravity.CENTER);
        tab.setFocusable(true);
        tab.setSelected(selected);
        tab.setBackground(selected ? accentPill(22) : surface(0, 22, surfaceOutline()));
        tab.setOnClickListener(v -> selectProfileTab(section));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(44.0f), 1.0f);
        if (tabs.getChildCount() > 0) {
            params.setMarginStart(dp(6.0f));
        }
        tabs.addView(tab, params);
    }

    /** Декодированные аватарки: раньше каждую заново распаковывали из base64 при каждой перерисовке списка. */
    private final android.util.LruCache<String, Bitmap> photoCache = new android.util.LruCache<String, Bitmap>(12 * 1024 * 1024) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount();
        }
    };

    private Bitmap loadProfilePhoto(String key) {
        return loadImage(key, "photo");
    }

    private Bitmap loadImage(String key, String field) {
        String encoded = this.preferences.getString(key + field, "");
        if (encoded.isEmpty()) {
            return null;
        }
        String cacheKey = key + field + "#" + encoded.length() + ":" + encoded.hashCode();
        Bitmap cached = this.photoCache.get(cacheKey);
        if (cached != null) {
            return cached;
        }
        try {
            byte[] data = Base64.decode(encoded, Base64.DEFAULT);
            Bitmap bitmap = BitmapFactory.decodeByteArray(data, 0, data.length);
            if (bitmap != null) {
                this.photoCache.put(cacheKey, bitmap);
            }
            return bitmap;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static String initialOf(String name) {
        String label = name == null ? "" : name.trim();
        return label.isEmpty() ? "?" : label.substring(0, label.offsetByCodePoints(0, 1)).toUpperCase(Locale.ROOT);
    }

    private void showProfilePhoto(FrameLayout frame, String key, String fallback, int placeholderSize, int placeholderColor) {
        frame.removeAllViews();
        Bitmap avatar = loadProfilePhoto(key);
        if (avatar != null) {
            ImageView picture = new ImageView(this);
            picture.setScaleType(ImageView.ScaleType.CENTER_CROP);
            picture.setImageBitmap(avatar);
            frame.addView(picture, new FrameLayout.LayoutParams(-1, -1));
            return;
        }
        // Нет фото — первая буква на цветном кружке, как в Telegram.
        String letter = fallback == null || fallback.isEmpty() || "♙".equals(fallback) ? initialOf(user()) : fallback;
        TextView placeholder = text(letter, placeholderSize, avatarInk(), true);
        placeholder.setGravity(Gravity.CENTER);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(avatarColors()[Math.floorMod(key.hashCode(), avatarColors().length)]);
        placeholder.setBackground(circle);
        frame.addView(placeholder, new FrameLayout.LayoutParams(-1, -1));
    }

    private void addProfileField(LinearLayout fields, String label, String value) {
        fields.addView(text(label, 11, muted(), true));
        TextView field = text(value.isEmpty() ? "—" : value, 14, ink(), false);
        field.setPadding(0, 0, 0, dp(6.0f));
        fields.addView(field);
    }

    private void editWallProfile(final String key) {
        LinearLayout form = column();
        form.setPadding(dp(20.0f), dp(8.0f), dp(20.0f), 0);
        final EditText name = field("ФИО", 97);
        final EditText email = field("Почта", 33);
        final EditText phone = field("Телефон", 3);
        name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(100)});
        email.setFilters(new InputFilter[]{new InputFilter.LengthFilter(254)});
        phone.setFilters(new InputFilter[]{new InputFilter.LengthFilter(40)});
        name.setText(this.preferences.getString(key + "name", ""));
        email.setText(this.preferences.getString(key + "email", ""));
        phone.setText(this.preferences.getString(key + "phone", ""));
        form.addView(name);
        form.addView(email);
        form.addView(phone);
        final Sheet dialog = new SheetBuilder().setTitle("Профиль").setView(form)
                .setNeutralButton("Фото профиля", (dialogInterface, which) -> pickProfilePhoto(key))
                .setNegativeButton("Отмена", null).setPositiveButton("Сохранить", null).create();
        dialog.setOnShowListener(ignored -> dialog.getButton(-1).setOnClickListener(v -> {
            String address = email.getText().toString().trim();
            if (!address.isEmpty() && !Patterns.EMAIL_ADDRESS.matcher(address).matches()) {
                email.setError("Проверьте адрес почты");
                return;
            }
            this.preferences.edit().putString(key + "name", name.getText().toString().trim()).putString(key + "email", address).putString(key + "phone", phone.getText().toString().trim()).apply();
            dialog.dismiss();
            refreshWall();
            syncProfileUp();

        }));
        showDialog(dialog);
    }

    private void pickProfilePhoto(String key) {
        pickImage(key, "photo");
    }

    /** field: "photo" — аватар, "cover" — фон профиля. */
    private void pickImage(String key, String field) {
        Intent picker = new Intent("android.intent.action.OPEN_DOCUMENT").addCategory("android.intent.category.OPENABLE").setType("image/*");
        try {
            this.photoProfileKey = key;
            this.photoField = field;
            startActivityForResult(picker, 42);
        } catch (ActivityNotFoundException e) {
            this.photoProfileKey = null;
            Toast.makeText(this, "Выбор фото недоступен", Toast.LENGTH_SHORT).show();
        }
    }

    private void saveProfilePhoto(final Uri uri, final String key) {
        saveImage(uri, key, "photo");
    }

    private void saveImage(final Uri uri, final String key, final String field) {
        final int maxSide = field.equals("cover") ? 1280 : 384;
        this.worker.execute(() -> {
            try {
                BitmapFactory.Options options = new BitmapFactory.Options();
                options.inJustDecodeBounds = true;
                try (InputStream input = getContentResolver().openInputStream(uri)) {
                    BitmapFactory.decodeStream(input, null, options);
                }
                if (options.outWidth <= 0 || options.outHeight <= 0) {
                    throw new IOException("Invalid photo");
                }
                options.inJustDecodeBounds = false;
                options.inSampleSize = 1;
                while (Math.max(options.outWidth, options.outHeight) / options.inSampleSize > maxSide) {
                    options.inSampleSize *= 2;
                }
                try (InputStream input = getContentResolver().openInputStream(uri); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                    Bitmap bitmap = BitmapFactory.decodeStream(input, null, options);
                    if (bitmap == null) {
                        throw new IOException("Could not decode photo");
                    }
                    boolean saved = bitmap.compress(Bitmap.CompressFormat.JPEG, 85, output);
                    bitmap.recycle();
                    if (!saved) {
                        throw new IOException("Could not save photo");
                    }
                    this.preferences.edit().putString(key + field, Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)).apply();
                }
                this.handler.post(() -> {
                    if (isDestroyed()) {
                        return;
                    }
                    if (key.equals(wallProfileKey())) {
                        refreshWall();
                        syncProfileUp();
                    } else if (this.page == 0 || this.page == 1) {
                        refreshChats();
                    }

                });
            } catch (IOException | SecurityException e) {
                this.handler.post(this::onProfilePhotoFailed);
            }

        });
    }

    public void onProfilePhotoFailed() {
        if (!isDestroyed()) {
            Toast.makeText(this, "Не удалось открыть фото", Toast.LENGTH_LONG).show();
        }
    }

    public void refreshScrollControls() {
        boolean chatList = this.peer == null && this.list != null && (this.page == 0 || this.page == 1);
        boolean hasChatRows = chatList && this.list.getChildCount() > 0 && (this.list.getChildAt(0).getTag() instanceof String);
        if (this.alphabetRail == null) {
            return;
        }
        // Алфавитная полоса отключена: она отъедала 24dp справа и обрезала поиск и вкладки.
        boolean showRail = false;
        this.alphabetRail.setVisibility(showRail ? View.VISIBLE : View.GONE);
        int rightPadding = dp(showRail ? 40.0f : 16.0f);
        if (this.content.getPaddingRight() != rightPadding) {
            this.content.setPadding(this.content.getPaddingLeft(), this.content.getPaddingTop(), rightPadding, this.content.getPaddingBottom());
        }
    }

    private void setSectionArchive(boolean open) {
        this.sectionArchive = open;
        render();
    }

    // Категории сообществ — вкладки под шапкой; во «Всех» — разделы по категориям.
    private static final String[] COMMUNITY_CATEGORIES = {"Общение", "Игры", "Музыка", "Учёба", "Технологии", "Спорт"};
    private int communityCategory = -1; // -1 — все

    private void showCommunities() {
        if (this.openedCommunity != null) {
            showCommunityPage(this.openedCommunity);
            return;
        }
        // Данных о сообществах пока нет (нет API) — список пуст. Когда появится, во «Всех»
        // выводим разделы communitySection(...) по каждой категории, в категории — только её.
        // Вёрстка как в «Чатах»: плашка поиска, под ней вкладки категорий, ниже список.
        addCommunityTabs();
        // Кружки моих сообществ + «Создать», ниже разделы как в звонках.
        final String where = this.communityCategory < 0 ? "" : " в категории «" + COMMUNITY_CATEGORIES[this.communityCategory] + "»";
        final LinearLayout holder = column();
        this.content.addView(holder, new LinearLayout.LayoutParams(-1, -2));
        if (!onlineAccount()) {
            communityCircles(holder, new JSONArray());
            communitySection(holder, "Мои сообщества", R.drawable.ic_community_rail, "Сообщества работают, когда вы вошли на сервер.", null);
            return;
        }
        serverCall("/v1/communities" + (this.communityCategory < 0 ? "" : "?category=" + this.communityCategory), null, result -> {
            holder.removeAllViews();
            JSONArray mine = result.optJSONArray("mine");
            JSONArray joined = result.optJSONArray("joined");
            JSONArray circles = new JSONArray();
            for (int i = 0; mine != null && i < mine.length(); i++) {
                circles.put(mine.opt(i));
            }
            for (int i = 0; joined != null && i < joined.length(); i++) {
                circles.put(joined.opt(i));
            }
            communityCircles(holder, circles);
            communitySection(holder, "Мои сообщества", R.drawable.ic_community_rail, "Вы пока не создали сообщество" + where + ".", mine);
            communitySection(holder, "Подписки", R.drawable.ic_star, "Вы пока не вступили ни в одно сообщество" + where + ".", joined);
            communitySection(holder, "Рекомендуемые", R.drawable.ic_pulse_mark, "Здесь появятся популярные сообщества" + where + ".", result.optJSONArray("recommended"));
        }, () -> {
            holder.removeAllViews();
            communityCircles(holder, new JSONArray());
            communitySection(holder, "Мои сообщества", R.drawable.ic_community_rail, "Нет связи с сервером.", null);
        });
    }

    /** Ряд кружков: «Создать» + сообщества, где я владелец или участник. */
    private void communityCircles(LinearLayout parent, JSONArray communities) {
        HorizontalScrollView slider = new HorizontalScrollView(this);
        slider.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        slider.addView(row, new FrameLayout.LayoutParams(-2, -2));
        // «Создать»
        LinearLayout create = column();
        create.setGravity(Gravity.CENTER_HORIZONTAL);
        create.setFocusable(true);
        create.setContentDescription("Создать сообщество");
        create.setOnClickListener(v -> createCommunity());
        pop(create, 0.92f);
        FrameLayout plus = new FrameLayout(this);
        plus.setBackground(surface(0, 32, accent()));
        TextView sign = text("+", 26, accent(), true);
        sign.setGravity(Gravity.CENTER);
        plus.addView(sign, new FrameLayout.LayoutParams(-1, -1));
        create.addView(plus, new LinearLayout.LayoutParams(dp(62.0f), dp(62.0f)));
        TextView createLabel = text("Создать", 12, accent(), true);
        createLabel.setPadding(0, dp(6.0f), 0, 0);
        create.addView(createLabel);
        row.addView(create, new LinearLayout.LayoutParams(dp(76.0f), -2));
        for (int i = 0; i < communities.length(); i++) {
            final JSONObject community = communities.optJSONObject(i);
            if (community == null) {
                continue;
            }
            LinearLayout item = column();
            item.setGravity(Gravity.CENTER_HORIZONTAL);
            item.setFocusable(true);
            item.setContentDescription(community.optString("name"));
            item.setOnClickListener(v -> openCommunity(community));
            pop(item, 0.92f);
            FrameLayout ring = new FrameLayout(this);
            GradientDrawable ringShape = new GradientDrawable();
            ringShape.setShape(GradientDrawable.OVAL);
            ringShape.setGradientType(GradientDrawable.SWEEP_GRADIENT);
            ringShape.setColors(storyRing());
            ring.setBackground(ringShape);
            ring.setPadding(dp(3.0f), dp(3.0f), dp(3.0f), dp(3.0f));
            ring.addView(communityBadge(community), new FrameLayout.LayoutParams(-1, -1));
            item.addView(ring, new LinearLayout.LayoutParams(dp(62.0f), dp(62.0f)));
            TextView label = text(community.optString("name"), 12, ink(), false);
            label.setSingleLine(true);
            label.setEllipsize(TextUtils.TruncateAt.END);
            label.setGravity(Gravity.CENTER);
            label.setPadding(0, dp(6.0f), 0, 0);
            item.addView(label, new LinearLayout.LayoutParams(dp(72.0f), -2));
            row.addView(item, new LinearLayout.LayoutParams(dp(76.0f), -2));
        }
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(4.0f);
        params.bottomMargin = dp(4.0f);
        parent.addView(slider, params);
    }

    /** Круглый значок сообщества: первая буква на цвете категории. */
    private FrameLayout communityBadge(JSONObject community) {
        FrameLayout badge = new FrameLayout(this);
        GradientDrawable round = new GradientDrawable();
        round.setShape(GradientDrawable.OVAL);
        round.setColor(avatarColors()[Math.floorMod(community.optString("name").hashCode(), avatarColors().length)]);
        badge.setBackground(round);
        TextView letter = text(initialOf(community.optString("name")), 20, avatarInk(), true);
        letter.setGravity(Gravity.CENTER);
        badge.addView(letter, new FrameLayout.LayoutParams(-1, -1));
        return badge;
    }

    private static String categoryName(int category) {
        return category >= 0 && category < COMMUNITY_CATEGORIES.length ? COMMUNITY_CATEGORIES[category] : "Сообщество";
    }

    /** Карточка сообщества нижним листом: описание, участники, Вступить / Выйти. */
    private JSONObject openedCommunity; // открытая страница сообщества (раздел «Сообщества»), null — список

    /** Открыть страницу сообщества — отдельной страницей, не нижним листом. */
    private void openCommunity(final JSONObject community) {
        this.openedCommunity = community;
        this.openedChannel = null;
        render();
    }

    private String openedChannel; // ключ открытого канала (general, flood, c<id>); null — стена «Записи»
    private String openedChannelName;

    /** Страница сообщества как сервер в Discord: шапка, каналы-пилюли слайдером, внутри — чат канала или записи. */
    private void showCommunityPage(final JSONObject community) {
        if (this.openedChannel != null) {
            // Открытый канал: без баннера сообщества — только «‹ <сообщество>» (назад к стене) и название канала.
            TextView toWall = text(community.optString("name"), 15, accent(), true);
            toWall.setSingleLine(true);
            toWall.setEllipsize(TextUtils.TruncateAt.END);
            Drawable wallIcon = getDrawable(R.drawable.ic_back).mutate();
            wallIcon.setTint(accent());
            wallIcon.setBounds(0, 0, dp(18.0f), dp(18.0f));
            toWall.setCompoundDrawablesRelative(wallIcon, null, null, null);
            toWall.setCompoundDrawablePadding(dp(4.0f));
            toWall.setPadding(dp(4.0f), dp(4.0f), dp(8.0f), dp(4.0f));
            toWall.setOnClickListener(v -> {
                this.openedChannel = null;
                render();
            });
            this.content.addView(toWall);
            TextView channelTitle = text("# " + this.openedChannelName, 20, ink(), true);
            channelTitle.setPadding(dp(4.0f), dp(2.0f), 0, dp(4.0f));
            this.content.addView(channelTitle);
            showCommunityChannel(community, this.openedChannel, this.openedChannelName);
            return;
        }
        TextView back = text("Сообщества", 15, accent(), true);
        Drawable backIcon = getDrawable(R.drawable.ic_back).mutate();
        backIcon.setTint(accent());
        backIcon.setBounds(0, 0, dp(18.0f), dp(18.0f));
        back.setCompoundDrawablesRelative(backIcon, null, null, null);
        back.setCompoundDrawablePadding(dp(4.0f));
        back.setPadding(dp(4.0f), dp(4.0f), dp(8.0f), dp(8.0f));
        back.setOnClickListener(v -> {
            this.openedCommunity = null;
            render();
        });
        this.content.addView(back);
        LinearLayout banner = newCard(this.content);
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        banner.addView(head);
        LinearLayout.LayoutParams badgeParams = new LinearLayout.LayoutParams(dp(56.0f), dp(56.0f));
        badgeParams.setMarginEnd(dp(12.0f));
        head.addView(communityBadge(community), badgeParams);
        LinearLayout titles = column();
        TextView name = text(community.optString("name"), 19, ink(), true);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        titles.addView(name);
        int members = community.optInt("members");
        final boolean owner = community.optString("owner").equals(user());
        final boolean joined = owner || community.optBoolean("joined");
        titles.addView(text(categoryName(community.optInt("category")) + " · " + members + " " + plural(members, "участник", "участника", "участников") + (owner ? " · вы владелец" : ""), 13, muted(), false));
        head.addView(titles, new LinearLayout.LayoutParams(0, -2, 1.0f));
        if (!owner) {
            TextView action = text(joined ? "Выйти" : "Вступить", 13, joined ? ink() : onAccent(), true);
            action.setGravity(Gravity.CENTER);
            action.setPadding(dp(14.0f), 0, dp(14.0f), 0);
            action.setBackground(joined ? surface(container(), 16, surfaceOutline()) : accentPill(16));
            pop(action, 0.92f);
            action.setOnClickListener(v -> {
                action.setEnabled(false);
                try {
                    serverCall("/v1/communities/join", new JSONObject().put("id", community.optLong("id")).put("join", !joined), result -> {
                        Toast.makeText(this, joined ? "Вы вышли из сообщества" : "Вы вступили в «" + community.optString("name") + "»", Toast.LENGTH_SHORT).show();
                        if (result.has("id")) {
                            this.openedCommunity = result;
                        } else {
                            try {
                                community.put("joined", !joined);
                            } catch (JSONException ignored) {
                            }
                        }
                        render();
                    }, () -> action.setEnabled(true));
                } catch (JSONException ignored) {
                }
            });
            head.addView(action, new LinearLayout.LayoutParams(-2, dp(34.0f)));
        }
        String description = community.optString("description");
        if (!description.isEmpty()) {
            TextView about = text(description, 14, ink(), false);
            about.setPadding(0, dp(10.0f), 0, 0);
            banner.addView(about, new LinearLayout.LayoutParams(-1, -2));
        }
        if (!joined) {
            emptyState(this.content, R.drawable.ic_community_rail, "Каналы и записи видят только участники. Вступите, чтобы читать и писать.", null, null);
            return;
        }
        // Стена сообщества: секция «Каналы» — слайдер карточек, ниже «Записи».
        TextView channelsHeader = text("Каналы", 13, muted(), true);
        channelsHeader.setPadding(dp(4.0f), dp(14.0f), 0, dp(6.0f));
        this.content.addView(channelsHeader);
        HorizontalScrollView strip = new HorizontalScrollView(this);
        strip.setHorizontalScrollBarEnabled(false);
        final LinearLayout cards = new LinearLayout(this);
        strip.addView(cards, new FrameLayout.LayoutParams(-2, -2));
        this.content.addView(strip, new LinearLayout.LayoutParams(-1, -2));
        serverCall("/v1/communities/channels?id=" + community.optLong("id"), null, result -> {
            JSONArray channels = result.optJSONArray("channels");
            for (int i = 0; channels != null && i < channels.length(); i++) {
                JSONObject channel = channels.optJSONObject(i);
                if (channel != null) {
                    cards.addView(channelCard(community, channel), channelCardParams());
                }
            }
            if (owner) {
                LinearLayout add = column();
                add.setGravity(Gravity.CENTER);
                add.setBackground(surface(0, 18, accent()));
                ImageView plus = new ImageView(this);
                plus.setImageResource(R.drawable.ic_tag);
                plus.setImageTintList(ColorStateList.valueOf(accent()));
                add.addView(plus, new LinearLayout.LayoutParams(dp(26.0f), dp(26.0f)));
                TextView label = text("Новый канал", 14, accent(), true);
                label.setPadding(0, dp(6.0f), 0, 0);
                add.addView(label);
                pop(add, 0.95f);
                add.setOnClickListener(v -> createChannel(community));
                cards.addView(add, channelCardParams());
            }
        }, null);
        TextView postsHeader = text("Записи", 13, muted(), true);
        postsHeader.setPadding(dp(4.0f), dp(14.0f), 0, dp(6.0f));
        this.content.addView(postsHeader);
        showCommunityPosts(community);
    }

    private LinearLayout.LayoutParams channelCardParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(132.0f), dp(104.0f));
        params.setMarginEnd(dp(8.0f));
        return params;
    }

    /** Карточка канала в слайдере: значок (# или замок), название, «приватный». */
    private View channelCard(final JSONObject community, final JSONObject channel) {
        final boolean locked = channel.optBoolean("private") && !channel.optBoolean("unlocked");
        LinearLayout card = column();
        card.setPadding(dp(14.0f), dp(12.0f), dp(12.0f), dp(12.0f));
        card.setBackground(new RippleDrawable(ColorStateList.valueOf(this.dark ? 0x22FFFFFF : 0x1A000000), card(), null));
        FrameLayout badge = new FrameLayout(this);
        badge.setBackground(channel.optBoolean("private") ? surface(secondaryContainer(), 12, 0) : accentPill(12));
        ImageView icon = new ImageView(this);
        icon.setImageResource(channel.optBoolean("private") ? R.drawable.ic_lock : R.drawable.ic_tag);
        icon.setImageTintList(ColorStateList.valueOf(channel.optBoolean("private") ? ink() : onAccent()));
        badge.addView(icon, new FrameLayout.LayoutParams(dp(20.0f), dp(20.0f), Gravity.CENTER));
        card.addView(badge, new LinearLayout.LayoutParams(dp(36.0f), dp(36.0f)));
        TextView name = text(channel.optString("name"), 15, ink(), true);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        name.setPadding(0, dp(8.0f), 0, 0);
        card.addView(name);
        card.addView(text(channel.optBoolean("private") ? (locked ? "приватный · пароль" : "приватный") : "открытый", 12, muted(), false));
        pop(card, 0.95f);
        card.setOnClickListener(v -> {
            if (locked) {
                unlockChannel(community, channel);
            } else {
                this.openedChannel = channel.optString("key");
                this.openedChannelName = channel.optString("name");
                render();
            }
        });
        return card;
    }

    /** Владелец: новый канал (название и, если нужен приватный, пароль). */
    private void createChannel(final JSONObject community) {
        final Dialog sheet = new Dialog(this);
        sheet.requestWindowFeature(1);
        LinearLayout panel = column();
        panel.setPadding(dp(20.0f), dp(10.0f), dp(20.0f), dp(24.0f));
        panel.addView(text("Новый канал", 20, ink(), true));
        final EditText name = field("Название (2–30 символов)", InputType.TYPE_CLASS_TEXT);
        name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(30)});
        panel.addView(name, new LinearLayout.LayoutParams(-1, -2));
        final EditText password = field("Пароль — только для приватного (необязательно)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        password.setFilters(new InputFilter[]{new InputFilter.LengthFilter(64)});
        LinearLayout.LayoutParams passwordParams = new LinearLayout.LayoutParams(-1, -2);
        passwordParams.topMargin = dp(8.0f);
        panel.addView(password, passwordParams);
        TextView hint = text("С паролем канал станет приватным: участники входят по паролю.", 12, muted(), false);
        hint.setPadding(0, dp(6.0f), 0, 0);
        panel.addView(hint);
        Button create = button("Создать", true);
        LinearLayout.LayoutParams createParams = new LinearLayout.LayoutParams(-1, -2);
        createParams.topMargin = dp(12.0f);
        panel.addView(create, createParams);
        create.setOnClickListener(v -> {
            String title = name.getText().toString().trim();
            String secret = password.getText().toString();
            if (title.length() < 2 || (!secret.isEmpty() && secret.length() < 4)) {
                Toast.makeText(this, secret.isEmpty() || secret.length() >= 4 ? "Название от 2 символов" : "Пароль от 4 символов", Toast.LENGTH_SHORT).show();
                return;
            }
            create.setEnabled(false);
            try {
                JSONObject body = new JSONObject().put("id", community.optLong("id")).put("name", title);
                if (!secret.isEmpty()) {
                    body.put("password", secret);
                }
                serverCall("/v1/communities/channels", body, result -> {
                    sheet.dismiss();
                    Toast.makeText(this, "Канал «" + title + "» создан", Toast.LENGTH_SHORT).show();
                    render();
                }, () -> create.setEnabled(true));
            } catch (JSONException ignored) {
                create.setEnabled(true);
            }
        });
        showSheet(sheet, panel);
    }

    /** Вход в приватный канал по паролю. */
    private void unlockChannel(final JSONObject community, final JSONObject channel) {
        final Dialog sheet = new Dialog(this);
        sheet.requestWindowFeature(1);
        LinearLayout panel = column();
        panel.setPadding(dp(20.0f), dp(10.0f), dp(20.0f), dp(24.0f));
        panel.addView(text("# " + channel.optString("name"), 20, ink(), true));
        TextView about = text("Приватный канал. Введите пароль — его даёт владелец сообщества.", 13, muted(), false);
        about.setPadding(0, dp(4.0f), 0, dp(8.0f));
        panel.addView(about);
        final EditText password = field("Пароль", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        password.setFilters(new InputFilter[]{new InputFilter.LengthFilter(64)});
        panel.addView(password, new LinearLayout.LayoutParams(-1, -2));
        Button enter = button("Войти", true);
        LinearLayout.LayoutParams enterParams = new LinearLayout.LayoutParams(-1, -2);
        enterParams.topMargin = dp(12.0f);
        panel.addView(enter, enterParams);
        enter.setOnClickListener(v -> {
            enter.setEnabled(false);
            try {
                serverCall("/v1/communities/channels/unlock", new JSONObject().put("id", community.optLong("id"))
                        .put("channel", channel.optString("key")).put("password", password.getText().toString()), result -> {
                    sheet.dismiss();
                    this.openedChannel = channel.optString("key");
                    this.openedChannelName = channel.optString("name");
                    render();
                }, () -> {
                    enter.setEnabled(true);
                    Toast.makeText(this, "Неверный пароль", Toast.LENGTH_SHORT).show();
                });
            } catch (JSONException ignored) {
                enter.setEnabled(true);
            }
        });
        showSheet(sheet, panel);
    }

    /** Записи сообщества (вкладка «Записи»). */
    private void showCommunityPosts(final JSONObject community) {
        final LinearLayout posts = column();
        this.content.addView(posts, new LinearLayout.LayoutParams(-1, -2));
        serverCall("/v1/communities/feed?id=" + community.optLong("id"), null, result -> {
            JSONArray items = result.optJSONArray("posts");
            if (items == null || items.length() == 0) {
                emptyState(posts, R.drawable.ic_chat_empty, "Записей пока нет. Напишите первую — можно с фото или GIF.", "Написать", () -> writeToCommunity(community));
                return;
            }
            Button write = button("Новая запись", true);
            write.setOnClickListener(v -> writeToCommunity(community));
            LinearLayout.LayoutParams writeParams = new LinearLayout.LayoutParams(-1, -2);
            writeParams.bottomMargin = dp(8.0f);
            posts.addView(write, writeParams);
            for (int i = 0; i < items.length(); i++) {
                JSONObject post = items.optJSONObject(i);
                if (post != null) {
                    communityPostCard(posts, post);
                }
            }
        }, null);
    }

    /** Канал-чат сообщества: сообщения всех участников, обновляются каждые 3 секунды, поле ввода снизу. */
    private void showCommunityChannel(final JSONObject community, final String channel, final String channelName) {
        final long id = community.optLong("id");
        final LinearLayout list = column();
        list.setPadding(0, dp(4.0f), 0, dp(4.0f));
        this.content.addView(list, new LinearLayout.LayoutParams(-1, -2));
        final TextView hint = text("Загрузка…", 14, muted(), false);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, dp(24.0f), 0, dp(24.0f));
        list.addView(hint, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(8.0f), 0, dp(8.0f));
        final EditText input = field("Написать в #" + channelName, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        input.setSingleLine(false);
        input.setMaxLines(4);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(2000)});
        // Как поле ввода в личном чате: рамка со скруглением, а не подчёркивание.
        input.setMinHeight(dp(48.0f));
        input.setBackground(surface(0, 16, surfaceOutline()));
        input.setPadding(dp(12.0f), dp(10.0f), dp(12.0f), dp(10.0f));
        LinearLayout.LayoutParams inputParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        inputParams.setMarginEnd(dp(8.0f));
        row.addView(input, inputParams);
        Button send = iconOnly(button("", true), R.drawable.ic_send, 22, onAccent());
        send.setContentDescription("Отправить");
        row.addView(send, new LinearLayout.LayoutParams(dp(56.0f), dp(48.0f)));
        this.content.addView(row, new LinearLayout.LayoutParams(-1, -2));
        final long[] last = {0};
        final String[] lastAuthor = {null};
        final int generation = this.socialGeneration;
        final java.util.function.Consumer<JSONArray> append = messages -> {
            if (messages == null || messages.length() == 0) {
                if (last[0] == 0) {
                    hint.setText("Здесь пока тихо. Напишите первым!");
                }
                return;
            }
            hint.setVisibility(View.GONE);
            for (int i = 0; i < messages.length(); i++) {
                JSONObject message = messages.optJSONObject(i);
                if (message == null || message.optLong("id") <= last[0]) {
                    continue;
                }
                last[0] = message.optLong("id");
                String author = message.optString("author");
                boolean mine = author.equals(user());
                boolean first = !author.equals(lastAuthor[0]);
                lastAuthor[0] = author;
                LinearLayout line = new LinearLayout(this);
                line.setGravity(Gravity.TOP);
                line.setPadding(0, first ? dp(10.0f) : dp(2.0f), 0, 0);
                FrameLayout avatar = new FrameLayout(this);
                if (first) {
                    TextView letter = text(initialOf(author), 14, avatarInk(), true);
                    letter.setGravity(Gravity.CENTER);
                    letter.setBackground(surface(avatarColors()[Math.abs(author.hashCode()) % avatarColors().length], 18, 0));
                    avatar.addView(letter, new FrameLayout.LayoutParams(-1, -1));
                    avatar.setOnClickListener(v -> showUserProfile(author));
                }
                LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(dp(36.0f), first ? dp(36.0f) : 1);
                avatarParams.setMarginEnd(dp(10.0f));
                line.addView(avatar, avatarParams);
                LinearLayout texts = column();
                if (first) {
                    LinearLayout who = new LinearLayout(this);
                    who.setGravity(Gravity.BOTTOM);
                    who.addView(text(mine ? "Вы" : "@" + author, 14, mine ? accent() : ink(), true));
                    TextView time = text("  " + DateUtils.formatDateTime(this, message.optLong("time"), DateUtils.FORMAT_SHOW_TIME), 11, muted(), false);
                    who.addView(time);
                    texts.addView(who);
                }
                TextView body = mentions(text(message.optString("text"), 15, ink(), false));
                body.setTextIsSelectable(true);
                texts.addView(body);
                line.addView(texts, new LinearLayout.LayoutParams(0, -2, 1.0f));
                list.addView(line, new LinearLayout.LayoutParams(-1, -2));
            }
            if (this.scroll != null) {
                this.scroll.post(() -> this.scroll.fullScroll(130));
            }
        };
        final Runnable[] poll = new Runnable[1];
        poll[0] = () -> {
            if (this.socialGeneration != generation || this.openedCommunity == null) {
                return;
            }
            serverCall("/v1/communities/messages?id=" + id + "&channel=" + channel + "&after=" + last[0], null, result -> {
                append.accept(result.optJSONArray("messages"));
                this.handler.postDelayed(poll[0], 3000);
            }, () -> this.handler.postDelayed(poll[0], 6000));
        };
        poll[0].run();
        send.setOnClickListener(v -> {
            String value = input.getText().toString().trim();
            if (value.isEmpty()) {
                return;
            }
            send.setEnabled(false);
            try {
                serverCall("/v1/communities/messages", new JSONObject().put("id", id).put("channel", channel).put("text", value), result -> {
                    send.setEnabled(true);
                    input.setText("");
                    JSONArray one = new JSONArray();
                    one.put(result);
                    append.accept(one);
                }, () -> {
                    send.setEnabled(true);
                    Toast.makeText(this, "Не отправилось", Toast.LENGTH_SHORT).show();
                });
            } catch (JSONException ignored) {
                send.setEnabled(true);
            }
        });
    }

    private static String plural(int n, String one, String few, String many) {
        int mod10 = n % 10;
        int mod100 = n % 100;
        if (mod10 == 1 && mod100 != 11) {
            return one;
        }
        if (mod10 >= 2 && mod10 <= 4 && (mod100 < 12 || mod100 > 14)) {
            return few;
        }
        return many;
    }

    /** Создать своё сообщество: название, категория, описание. */
    private void createCommunity() {
        if (!onlineAccount()) {
            Toast.makeText(this, "Чтобы создать сообщество, войдите на сервер", Toast.LENGTH_SHORT).show();
            return;
        }
        final Dialog sheet = new Dialog(this);
        sheet.requestWindowFeature(1);
        LinearLayout panel = column();
        panel.setPadding(dp(20.0f), dp(10.0f), dp(20.0f), dp(24.0f));
        panel.addView(text("Новое сообщество", 20, ink(), true));
        final EditText name = field("Название", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(40)});
        panel.addView(name, new LinearLayout.LayoutParams(-1, -2));
        final EditText about = field("Описание (необязательно)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        about.setFilters(new InputFilter[]{new InputFilter.LengthFilter(300)});
        panel.addView(about, new LinearLayout.LayoutParams(-1, -2));
        final int[] category = {Math.max(0, this.communityCategory)};
        final TextView pick = text("Категория: " + COMMUNITY_CATEGORIES[category[0]] + " ▾", 14, accent(), true);
        pick.setPadding(dp(4.0f), dp(12.0f), dp(4.0f), dp(4.0f));
        pick.setOnClickListener(v -> actionSheet("Категория", COMMUNITY_CATEGORIES, (d, which) -> {
            category[0] = which;
            pick.setText("Категория: " + COMMUNITY_CATEGORIES[which] + " ▾");
        }));
        panel.addView(pick);
        Button create = button("Создать", true);
        LinearLayout.LayoutParams createParams = new LinearLayout.LayoutParams(-1, -2);
        createParams.topMargin = dp(12.0f);
        panel.addView(create, createParams);
        create.setOnClickListener(v -> {
            String title = name.getText().toString().trim();
            if (title.length() < 3) {
                name.setError("Минимум 3 символа");
                return;
            }
            create.setEnabled(false);
            try {
                serverCall("/v1/communities", new JSONObject().put("name", title).put("category", category[0]).put("description", about.getText().toString().trim()), result -> {
                    sheet.dismiss();
                    Toast.makeText(this, "Сообщество «" + title + "» создано", Toast.LENGTH_SHORT).show();
                    render();
                }, () -> {
                    create.setEnabled(true);
                    name.setError("Не получилось: имя занято или нет связи");
                });
            } catch (JSONException ignored) {
            }
        });
        name.requestFocus();
        showSheet(sheet, panel);
    }

    private void communitySection(LinearLayout parent, String title, int icon, String emptyText, JSONArray items) {
        int size = items == null ? 0 : items.length();
        TextView header = text(title + "  ·  " + size, 13, muted(), true);
        header.setPadding(dp(4.0f), dp(10.0f), 0, dp(6.0f));
        parent.addView(header);
        if (size == 0) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12.0f), dp(12.0f), dp(14.0f), dp(12.0f));
            row.setBackground(card());
            FrameLayout badge = new FrameLayout(this);
            GradientDrawable round = new GradientDrawable();
            round.setShape(GradientDrawable.OVAL);
            round.setColor(secondaryContainer());
            badge.setBackground(round);
            ImageView picture = new ImageView(this);
            picture.setImageResource(icon);
            picture.setImageTintList(ColorStateList.valueOf(accent()));
            badge.addView(picture, new FrameLayout.LayoutParams(dp(18.0f), dp(18.0f), Gravity.CENTER));
            LinearLayout.LayoutParams badgeParams = new LinearLayout.LayoutParams(dp(38.0f), dp(38.0f));
            badgeParams.setMarginEnd(dp(12.0f));
            row.addView(badge, badgeParams);
            row.addView(text(emptyText, 14, muted(), false), new LinearLayout.LayoutParams(0, -2, 1.0f));
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, -2);
            rowParams.bottomMargin = dp(8.0f);
            parent.addView(row, rowParams);
            return;
        }
        // Плитки 2 в ряд (как сервера в Discord): аватар, название, категория и участники, «Вступить».
        LinearLayout tilesRow = null;
        for (int i = 0; i < size; i++) {
            final JSONObject community = items.optJSONObject(i);
            if (community == null) {
                continue;
            }
            if (tilesRow == null || tilesRow.getChildCount() == 2) {
                tilesRow = new LinearLayout(this);
                LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, -2);
                rowParams.bottomMargin = dp(8.0f);
                parent.addView(tilesRow, rowParams);
            }
            LinearLayout tile = column();
            tile.setGravity(Gravity.CENTER_HORIZONTAL);
            tile.setPadding(dp(10.0f), dp(14.0f), dp(10.0f), dp(12.0f));
            tile.setBackground(new RippleDrawable(ColorStateList.valueOf(this.dark ? 0x22FFFFFF : 0x1A000000), card(), null));
            tile.setFocusable(true);
            tile.setOnClickListener(v -> openCommunity(community));
            pop(tile, 0.96f);
            tile.addView(communityBadge(community), new LinearLayout.LayoutParams(dp(58.0f), dp(58.0f)));
            TextView name = text(community.optString("name"), 15, ink(), true);
            name.setGravity(Gravity.CENTER);
            name.setMaxLines(2);
            name.setEllipsize(TextUtils.TruncateAt.END);
            name.setPadding(0, dp(8.0f), 0, dp(2.0f));
            tile.addView(name, new LinearLayout.LayoutParams(-1, -2));
            int members = community.optInt("members");
            TextView meta = text(categoryName(community.optInt("category")) + " · " + members + " " + plural(members, "участник", "участника", "участников"), 12, muted(), false);
            meta.setGravity(Gravity.CENTER);
            meta.setMaxLines(2);
            tile.addView(meta, new LinearLayout.LayoutParams(-1, -2));
            if (!community.optBoolean("joined")) {
                TextView join = text("Вступить", 13, onAccent(), true);
                join.setGravity(Gravity.CENTER);
                join.setPadding(dp(16.0f), 0, dp(16.0f), 0);
                join.setBackground(accentPill(16));
                join.setOnClickListener(v -> {
                    try {
                        serverCall("/v1/communities/join", new JSONObject().put("id", community.optLong("id")).put("join", true), result -> {
                            Toast.makeText(this, "Вы вступили в «" + community.optString("name") + "»", Toast.LENGTH_SHORT).show();
                            render();
                        }, null);
                    } catch (JSONException ignored) {
                    }
                });
                pop(join, 0.92f);
                LinearLayout.LayoutParams joinParams = new LinearLayout.LayoutParams(-2, dp(32.0f));
                joinParams.topMargin = dp(8.0f);
                tile.addView(join, joinParams);
            }
            LinearLayout.LayoutParams tileParams = new LinearLayout.LayoutParams(0, -1, 1.0f);
            if (tilesRow.getChildCount() == 1) {
                tileParams.setMarginStart(dp(8.0f));
            }
            tilesRow.addView(tile, tileParams);
        }
        if (tilesRow != null && tilesRow.getChildCount() == 1) {
            View spacer = new View(this);
            // Высота -1, как у плитки: иначе ряд меряется по 1px пустышки и одиночная плитка сжимается в линию.
            LinearLayout.LayoutParams spacerParams = new LinearLayout.LayoutParams(0, -1, 1.0f);
            spacerParams.setMarginStart(dp(8.0f));
            tilesRow.addView(spacer, spacerParams);
        }
    }

    private void addCommunityTabs() {
        HorizontalScrollView strip = new HorizontalScrollView(this);
        strip.setHorizontalScrollBarEnabled(false);
        strip.setBackground(tabDivider());
        LinearLayout row = new LinearLayout(this);
        strip.addView(row, new FrameLayout.LayoutParams(-2, -2));
        TextView selected = null;
        for (int c = -1; c < COMMUNITY_CATEGORIES.length; c++) {
            final int category = c;
            boolean on = this.communityCategory == c;
            TextView tab = tabLabel(c < 0 ? "Все" : COMMUNITY_CATEGORIES[c], on);
            tab.setBackground(on ? tabUnderline() : null);
            tab.setOnClickListener(v -> selectCommunityCategory(category));
            row.addView(tab, new LinearLayout.LayoutParams(-2, dp(44.0f)));
            if (on) {
                selected = tab;
            }
        }
        if (selected != null) {
            final TextView target = selected;
            strip.post(() -> strip.scrollTo(Math.max(0, target.getLeft() - dp(24.0f)), 0));
        }
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(6.0f);
        this.content.addView(strip, params);
    }

    private void selectCommunityCategory(int category) {
        this.communityCategory = category;
        if (this.page == 4) {
            render();
        } else {
            selectAllChatsTab(3);
        }
    }

    private void addArchiveRow(boolean open, String backLabel, Runnable action) {
        addArchiveRow(this.content, open, backLabel, action);
    }

    private void addArchiveRow(LinearLayout parent, boolean open, String backLabel, final Runnable action) {
        Button archive = button(open ? "‹  " + backLabel : "Архив", false);
        archive.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        archive.setPadding(dp(16.0f), 0, dp(16.0f), 0);
        archive.setOnClickListener(view -> action.run());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(48.0f));
        params.bottomMargin = dp(8.0f);
        parent.addView(archive, params);
    }

    private void showSectionWithArchive(String backLabel, String empty, String archiveEmpty) {
        addArchiveRow(this.sectionArchive, backLabel, () -> setSectionArchive(!this.sectionArchive));
        emptyState(this.content, R.drawable.ic_feed_channels, this.sectionArchive ? archiveEmpty : empty, null, null);
    }

    /** Пустой экран: иконка по центру, подпись и (необязательно) кнопка действия. */
    private void emptyState(LinearLayout parent, int icon, String message, String actionLabel, Runnable action) {
        LinearLayout box = column();
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(dp(24.0f), dp(48.0f), dp(24.0f), dp(24.0f));
        FrameLayout badge = new FrameLayout(this);
        badge.setBackground(surface(secondaryContainer(), 28, 0));
        ImageView picture = new ImageView(this);
        picture.setImageResource(icon);
        picture.setImageTintList(ColorStateList.valueOf(accent()));
        badge.addView(picture, new FrameLayout.LayoutParams(dp(32.0f), dp(32.0f), Gravity.CENTER));
        box.addView(badge, new LinearLayout.LayoutParams(dp(72.0f), dp(72.0f)));
        TextView label = text(message, 15, muted(), false);
        label.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(-2, -2);
        labelParams.topMargin = dp(14.0f);
        box.addView(label, labelParams);
        if (actionLabel != null && action != null) {
            Button button = button(actionLabel, true);
            button.setOnClickListener(v -> action.run());
            LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(-2, dp(44.0f));
            buttonParams.topMargin = dp(16.0f);
            box.addView(button, buttonParams);
        }
        parent.addView(box, new LinearLayout.LayoutParams(-1, -2));
    }

    /** Вкладки под поиском: Все чаты · Архив. */
    /** Вкладки «Ленты» под пилюлями Вы · Лента: полоска под текстом, листаются вбок. */
    private void addFeedTabs() {
        // Внутри «Ленты» — пилюли (отличаются от вкладок «Вы · Лента» выше); у каждой свои секции с заголовками.
        HorizontalScrollView strip = new HorizontalScrollView(this);
        strip.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setPadding(0, dp(6.0f), 0, dp(2.0f));
        strip.addView(row, new FrameLayout.LayoutParams(-2, -2));
        for (int i = 0; i < FEED_TABS.length; i++) {
            final int filter = i;
            boolean on = this.feedFilter == i;
            TextView tab = text(FEED_TABS[i], 14, on ? onAccent() : ink(), true);
            tab.setGravity(Gravity.CENTER);
            tab.setSingleLine(true);
            tab.setPadding(dp(16.0f), 0, dp(16.0f), 0);
            tab.setBackground(on ? accentPill(18) : surface(secondaryContainer(), 18, 0));
            pop(tab, 0.94f);
            tab.setOnClickListener(v -> {
                if (this.feedFilter != filter) {
                    this.feedFilter = filter;
                    render();
                }
            });
            LinearLayout.LayoutParams tabParams = new LinearLayout.LayoutParams(-2, dp(36.0f));
            tabParams.setMarginEnd(dp(8.0f));
            row.addView(tab, tabParams);
        }
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(6.0f);
        this.content.addView(strip, params);
    }

    /**
     * Архив как в Telegram: в «Чатах» — строка «Архив · N» над списком (только если там что-то есть);
     * в самом архиве — строка «‹ Все чаты» для возврата.
     */
    private void addArchiveRow() {
        boolean inArchive = this.chatFilter == 2;
        int archived = inArchive ? 0 : this.store.chats(owner(), user(), 2).size();
        if (!inArchive && archived == 0) {
            return;
        }
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(4.0f), 0, dp(8.0f), 0);
        row.setFocusable(true);
        row.setBackground(new RippleDrawable(ColorStateList.valueOf(this.dark ? 0x22FFFFFF : 0x1A000000), null, new ColorDrawable(0xFFFFFFFF)));
        FrameLayout circle = new FrameLayout(this);
        circle.setBackground(surface(inArchive ? containerHigh() : secondaryContainer(), 25, 0));
        ImageView icon = new ImageView(this);
        icon.setImageResource(inArchive ? R.drawable.ic_back : R.drawable.ic_archive);
        icon.setImageTintList(ColorStateList.valueOf(ink()));
        circle.addView(icon, new FrameLayout.LayoutParams(dp(22.0f), dp(22.0f), Gravity.CENTER));
        row.addView(circle, new LinearLayout.LayoutParams(dp(50.0f), dp(50.0f)));
        LinearLayout texts = column();
        texts.setPadding(dp(14.0f), 0, 0, 0);
        texts.addView(text(inArchive ? "Все чаты" : "Архив", 16, ink(), true));
        texts.addView(text(inArchive ? "Вернуться к списку чатов" : archived + " " + plural(archived, "чат", "чата", "чатов"), 13, muted(), false));
        row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1.0f));
        row.setOnClickListener(v -> selectHeaderFilter(inArchive ? 0 : 2));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(64.0f));
        params.bottomMargin = dp(4.0f);
        this.content.addView(row, params);
    }



    // ---- Тестовые переписки (только на телефоне, на сервер не уходят) ----
    private static final String[][][] DEMO_CHATS = {
            {{"anya_test"},
                    {"in", "180", "Привет! Ты уже пробовал новый chatPuls?"},
                    {"out", "176", "Да, ставлю каждое обновление по OTA"},
                    {"in", "175", "Мне нравится, что можно постить фото и GIF"},
                    {"out", "170", "И сообщества теперь отдельной страницей открываются"},
                    {"in", "95", "Кинь потом ссылку на своё сообщество, вступлю"},
                    {"out", "92", "Ок, создам вечером"},
                    {"in", "14", "Ну что, создал? 🙂"},
                    {"in", "13", "Жду приглашение"}},
            {{"max_test"},
                    {"out", "1500", "Макс, завтра созвон в силе?"},
                    {"in", "1490", "Да, в 18:00. Видеозвонок тут попробуем"},
                    {"out", "1488", "Звонки пока только в одной сети, проверим дома"},
                    {"in", "1470", "Понял, тогда голосовым скину детали"},
                    {"in", "60", "Кстати, сервер на VPS уже поднял?"}},
            {{"dima_test"},
                    {"in", "4400", "Сыграем сегодня?"},
                    {"out", "4390", "Давай после восьми"},
                    {"in", "4380", "Договорились"},
                    {"out", "4300", "Я в сообществе «Геймеры» пост закинул, глянь"}},
    };

    /** Кладёт тестовые переписки в локальную базу. force=false — один раз на аккаунт (при включённом тестовом контенте). */
    /** Чистка старого контента и свежий тестовый: переписки на телефоне, контент сервера на телефоне (если он здесь). */
    private void confirmResetToDemo() {
        final boolean hostHere = PhoneHost.wanted(this);
        String message = "Удалятся все переписки на этом телефоне" + (hostHere
                ? ", а на сервере этого телефона — посты, истории, реакции, комментарии, сообщества с каналами и недоставленные сообщения"
                : "") + ". Аккаунты, пароли, ключи шифрования, профили и подписки останутся. Затем появятся свежие тестовые чаты и лента."
                + (hostHere ? "" : "\n\nКонтент на чужом сервере (VPS) отсюда не чистится.");
        showDialog(new SheetBuilder().setTitle("Очистить и залить тестовое?").setMessage(message)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Очистить", (d, w) -> {
                    String currentOwner = owner();
                    this.store.wipe(currentOwner);
                    if (hostHere) {
                        PhoneServerStore server = new PhoneServerStore(this);
                        try {
                            server.wipeContent();
                        } finally {
                            server.close();
                        }
                    }
                    this.demoReactions.clear();
                    this.demoComments.clear();
                    this.preferences.edit().putBoolean("demoFeed", true).remove("demoChats|" + currentOwner).apply();
                    seedDemoChats(true);
                    this.peer = null;
                    this.page = 0;
                    render();
                    Toast.makeText(this, "Готово: старое удалено, тестовый контент на месте", Toast.LENGTH_LONG).show();
                }).create());
    }

    private void seedDemoChats(boolean force) {
        final String currentOwner = owner();
        final String currentUser = user();
        String flag = "demoChats|" + currentOwner;
        if (!force && (!demoFeed() || this.preferences.getBoolean(flag, false))) {
            return;
        }
        this.preferences.edit().putBoolean(flag, true).apply();
        long now = System.currentTimeMillis();
        for (String[][] chat : DEMO_CHATS) {
            String peer = chat[0][0];
            this.store.createChat(currentOwner, peer);
            for (int i = 1; i < chat.length; i++) {
                boolean out = chat[i][0].equals("out");
                long time = now - Long.parseLong(chat[i][1]) * 60_000L;
                String id = "demo-" + peer + "-" + i;
                this.store.delivered(currentOwner, currentUser, new ChatStore.Message(id, out ? currentUser : peer, out ? peer : currentUser,
                        chat[i][2], time, 0, ChatStore.DELIVERED));
            }
        }
        if (force) {
            refreshChats();
        }
    }

    private void showChats() {
        seedDemoChats(false);
        if (this.page == 0) {
            addArchiveRow();
        }
        this.list = column();
        this.content.addView(this.list, new LinearLayout.LayoutParams(-1, -2));
        this.list.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> refreshScrollControls());
        refreshChats();
    }

    private void refreshChats() {
        int i;
        boolean z;
        String formatted;
        String message;
        if (this.list == null || this.peer != null || this.page == 2) {
            return;
        }
        this.list.removeAllViews();
        boolean z2 = true;
        int filter = this.page == 1 ? 0 : this.chatFilter;
        List<String> names = this.page == 1 ? this.store.chats(owner()) : this.store.chats(owner(), user(), filter);
        names.sort(Comparator.<String>comparingInt(AlphabetRail::bucket).thenComparing(String.CASE_INSENSITIVE_ORDER));
        float f = 8.0f;
        if (names.isEmpty()) {
            this.alphabetRail.bind(this.list, names);
            if (filter == 3) {
                message = "Непрочитанных сообщений пока нет.";
            } else if (filter == 1) {
                message = "Входящих сообщений пока нет.";
            } else if (filter == 2) {
                message = "В архиве пока нет чатов.";
            } else {
                message = this.page == 1 ? "Пока здесь пусто. Нажмите «Новый контакт»." : "Пока здесь пусто. Нажмите «Создать чат».";
            }
            boolean canCreate = filter == 0;
            emptyState(this.list, this.page == 1 ? R.drawable.ic_contacts : R.drawable.ic_chat_empty,
                    canCreate ? (this.page == 1 ? "Контактов пока нет." : "Чатов пока нет.") : message,
                    canCreate ? (this.page == 1 ? "Новый контакт" : "Создать чат") : null, this::newChat);
            return;
        }
        Map<String, ChatStore.Message> latest = this.page == 0 ? this.store.latestMessages(owner(), user()) : Collections.emptyMap();
        Map<String, Integer> unread = this.page == 0 ? this.store.unreadByPeer(owner(), user()) : Collections.emptyMap();
        // «Все чаты»: разделы — сначала непрочитанные, потом прочитанные.
        final boolean sections = this.page == 0 && filter == 0;
        if (sections) {
            final Map<String, Integer> counts = unread;
            names.sort(Comparator.comparingInt(n -> counts.getOrDefault(n, 0) > 0 ? 0 : 1));
        }
        Boolean lastGroup = null;
        // Заголовки «Непрочитанные / Прочитанные» — только когда есть оба раздела.
        boolean anyUnread = false;
        boolean anyRead = false;
        for (String n : names) {
            if (unread.getOrDefault(n, 0) > 0) {
                anyUnread = true;
            } else {
                anyRead = true;
            }
        }
        final boolean showHeaders = sections && anyUnread && anyRead;
        // Плитки (renderChatGrid) пользователь попробовал и вернул список.
        for (final String name : names) {
            if (showHeaders) {
                boolean group = unread.getOrDefault(name, 0) > 0;
                if (lastGroup == null || lastGroup != group) {
                    lastGroup = group;
                    TextView header = text(group ? "Непрочитанные" : "Прочитанные", 13, muted(), true);
                    header.setPadding(dp(6.0f), dp(10.0f), 0, dp(4.0f));
                    this.list.addView(header);
                }
            }
            LinearLayout linearLayout = new LinearLayout(this);
            linearLayout.setGravity(Gravity.CENTER_VERTICAL);
            // Ровный список как в Telegram: без карточек, фон страницы (непрозрачный — для свайпа).
            linearLayout.setBackground(null); // прозрачно — виден узор раздела
            linearLayout.setClipToOutline(z2);
            ChatStore.Message preview = latest.get(name);
            LinearLayout linearLayout2 = new LinearLayout(this);
            linearLayout2.setGravity(Gravity.CENTER_VERTICAL);
            linearLayout2.setPadding(dp(4.0f), 0, dp(4.0f), 0);
            linearLayout2.setFocusable(z2);
            linearLayout2.setBackground(new RippleDrawable(ColorStateList.valueOf(this.dark ? 0x22FFFFFF : 0x1A000000), null, surface(0xFFFFFFFF, 16, 0)));
            linearLayout2.setOnLongClickListener(v -> {
                chatActions(name);
                return true;
            });
            pop(linearLayout2, 0.98f);
            linearLayout2.setOnClickListener(v -> {
                this.peer = name;
                this.page = 0;
                render();

            });
            LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(dp(50.0f), dp(50.0f));
            avatarParams.setMarginEnd(dp(12.0f));
            FrameLayout rowAvatar = chatAvatar(name);
            linearLayout2.addView(rowAvatar, avatarParams);
            if (this.page == 0) {
                applyPeerProfile(name, new ImageView(this), rowAvatar); // аватар собеседника с сервера
            }
            LinearLayout column = column();
            column.setGravity(Gravity.CENTER_VERTICAL);
            linearLayout2.addView(column, new LinearLayout.LayoutParams(0, -1, 1.0f));
            LinearLayout linearLayout3 = new LinearLayout(this);
            linearLayout3.setGravity(Gravity.CENTER_VERTICAL);
            TextView title = text(name, 16, ink(), preview != null);
            title.setSingleLine(true);
            title.setEllipsize(TextUtils.TruncateAt.END);
            int filter2 = filter;
            linearLayout3.addView(title, new LinearLayout.LayoutParams(0, -2, 1.0f));
            if (preview != null) {
                formatted = chatListTime(preview.time());
                TextView text = text(formatted, 11, muted(), false);
                text.setPadding(dp(6.0f), 0, 0, 0);
                linearLayout3.addView(text);
            }
            column.addView(linearLayout3, new LinearLayout.LayoutParams(-1, -2));
            int unreadCount = unread.getOrDefault(name, 0);
            if (preview != null) {
                LinearLayout previewRow = new LinearLayout(this);
                previewRow.setGravity(Gravity.CENTER_VERTICAL);
                TextView excerpt = text(preview.text(), 13, unreadCount > 0 ? ink() : muted(), false);
                excerpt.setSingleLine(true);
                excerpt.setEllipsize(TextUtils.TruncateAt.END);
                previewRow.addView(excerpt, new LinearLayout.LayoutParams(0, -2, 1.0f));
                if (unreadCount > 0) {
                    // Счётчик непрочитанных, как в Telegram.
                    TextView count = text(unreadCount > 99 ? "99+" : String.valueOf(unreadCount), 11, onAccent(), true);
                    count.setGravity(Gravity.CENTER);
                    count.setPadding(dp(6.0f), 0, dp(6.0f), 0);
                    count.setMinWidth(dp(20.0f));
                    count.setBackground(accentPill(10));
                    LinearLayout.LayoutParams countParams = new LinearLayout.LayoutParams(-2, dp(20.0f));
                    countParams.setMarginStart(dp(6.0f));
                    previewRow.addView(count, countParams);
                }
                i = -1;
                column.addView(previewRow, new LinearLayout.LayoutParams(-1, -2));
            } else {
                // Чат без сообщений — подсказка вместо пустой строки.
                TextView none = text("Нет сообщений", 13, muted(), false);
                none.setTypeface(Typeface.DEFAULT, Typeface.ITALIC);
                column.addView(none);
                i = -1;
            }
            linearLayout.addView(linearLayout2, new LinearLayout.LayoutParams(0, i, 1.0f));
            if (this.page != 0) {
                TextView actions = chatRowAction("", 20);
                iconOnly(actions, R.drawable.ic_more, 20, muted());
                actions.setContentDescription("Действия: " + name);
                actions.setOnClickListener(v -> chatActions(name));
                linearLayout.addView(actions, new LinearLayout.LayoutParams(dp(44.0f), -1));
            }
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(72.0f));
            params.bottomMargin = dp(2.0f);
            FrameLayout frameLayout = new FrameLayout(this);
            frameLayout.setTag(name);
            frameLayout.addView(linearLayout, new FrameLayout.LayoutParams(-1, -1));
            this.list.addView(frameLayout, params);
            if (this.page == 0 && name.equals(this.revealedChat)) {
                z = false;
                showArchiveAction(frameLayout, name, this.revealOnRight, false);
            } else {
                z = false;
            }
            filter = filter2;
            z2 = true;
            f = 8.0f;
        }
        this.alphabetRail.bind(this.list, names);
    }

    // Профили собеседников с сервера (фон и аватар) — кэш в памяти на 5 минут.
    private final Map<String, JSONObject> peerProfiles = new java.util.HashMap<>();
    private final Map<String, Long> peerProfileTimes = new java.util.HashMap<>();

    /** Ставит в плитку фон из баннера профиля собеседника и его аватар (если своё фото чату не задано). */
    private void applyPeerProfile(String name, ImageView banner, FrameLayout avatar) {
        if (!onlineAccount()) {
            return;
        }
        JSONObject cached = this.peerProfiles.get(name);
        Long time = this.peerProfileTimes.get(name);
        if (cached != null) {
            showPeerProfile(name, cached, banner, avatar);
        }
        if (time != null && System.currentTimeMillis() - time < 300_000L) {
            return;
        }
        this.peerProfileTimes.put(name, System.currentTimeMillis());
        serverCall("/v1/profile?name=" + Uri.encode(name), null, profile -> {
            this.peerProfiles.put(name, profile);
            showPeerProfile(name, profile, banner, avatar);
        }, null);
    }

    private void showPeerProfile(String name, JSONObject profile, ImageView banner, FrameLayout avatar) {
        Bitmap cover = decodeBase64(profile.optString("cover"), "cover:" + name);
        if (cover != null) {
            banner.setImageBitmap(cover);
        }
        if (loadProfilePhoto(chatAvatarKey(name)) == null) {
            Bitmap photo = decodeBase64(profile.optString("avatar"), "avatar:" + name);
            if (photo != null) {
                ImageView picture = new ImageView(this);
                picture.setScaleType(ImageView.ScaleType.CENTER_CROP);
                picture.setImageBitmap(photo);
                avatar.removeAllViews();
                avatar.addView(picture, new FrameLayout.LayoutParams(-1, -1));
            }
        }
    }

    /** Чаты плитками: сетка в 2 колонки, листается вниз. */
    private void renderChatGrid(List<String> names, Map<String, ChatStore.Message> latest, Map<String, Integer> unread) {
        LinearLayout row = null;
        for (int index = 0; index < names.size(); index++) {
            final String name = names.get(index);
            if (index % 2 == 0) {
                row = new LinearLayout(this);
                row.setBaselineAligned(false);
                LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, -2);
                rowParams.bottomMargin = dp(10.0f);
                this.list.addView(row, rowParams);
            }
            ChatStore.Message preview = latest.get(name);
            int unreadCount = unread.getOrDefault(name, 0);
            // Плитка: сверху баннер (фон профиля собеседника), аватар по центру поверх него, текст по центру.
            FrameLayout tile = new FrameLayout(this);
            tile.setTag(name);
            tile.setBackground(new RippleDrawable(ColorStateList.valueOf(this.dark ? 0x22FFFFFF : 0x1A000000), card(), null));
            tile.setClipToOutline(true);
            tile.setFocusable(true);
            tile.setContentDescription("Чат " + name + (unreadCount > 0 ? ", непрочитанных: " + unreadCount : ""));
            tile.setOnClickListener(v -> {
                this.peer = name;
                this.page = 0;
                render();
            });
            tile.setOnLongClickListener(v -> {
                chatActions(name);
                return true;
            });
            pop(tile, 0.96f);
            ImageView banner = new ImageView(this);
            banner.setScaleType(ImageView.ScaleType.CENTER_CROP);
            banner.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{primaryContainer(), secondaryContainer()}));
            tile.addView(banner, new FrameLayout.LayoutParams(-1, dp(64.0f), Gravity.TOP));
            LinearLayout body = column();
            body.setGravity(Gravity.CENTER_HORIZONTAL);
            body.setPadding(dp(10.0f), dp(30.0f), dp(10.0f), dp(12.0f));
            tile.addView(body, new FrameLayout.LayoutParams(-1, -2));
            FrameLayout ring = new FrameLayout(this);
            GradientDrawable ringShape = new GradientDrawable();
            ringShape.setShape(GradientDrawable.OVAL);
            ringShape.setColor(containerHigh());
            ring.setBackground(ringShape);
            ring.setPadding(dp(3.0f), dp(3.0f), dp(3.0f), dp(3.0f));
            FrameLayout avatar = chatAvatar(name);
            ring.addView(avatar, new FrameLayout.LayoutParams(-1, -1));
            body.addView(ring, new LinearLayout.LayoutParams(dp(62.0f), dp(62.0f)));
            TextView title = text(name, 15, ink(), true);
            title.setSingleLine(true);
            title.setEllipsize(TextUtils.TruncateAt.END);
            title.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
            titleParams.topMargin = dp(8.0f);
            body.addView(title, titleParams);
            TextView excerpt = text(preview != null ? preview.text() : "Нет сообщений", 13, unreadCount > 0 ? ink() : muted(), false);
            excerpt.setMaxLines(2);
            excerpt.setEllipsize(TextUtils.TruncateAt.END);
            excerpt.setGravity(Gravity.CENTER);
            body.addView(excerpt, new LinearLayout.LayoutParams(-1, -2));
            if (preview != null) {
                String when = DateUtils.isToday(preview.time())
                        ? DateFormat.getTimeFormat(this).format(Long.valueOf(preview.time()))
                        : DateFormat.getDateFormat(this).format(Long.valueOf(preview.time()));
                TextView time = text(when, 11, muted(), false);
                LinearLayout.LayoutParams timeParams = new LinearLayout.LayoutParams(-2, -2);
                timeParams.topMargin = dp(4.0f);
                body.addView(time, timeParams);
            }
            if (unreadCount > 0) {
                TextView count = text(unreadCount > 99 ? "99+" : String.valueOf(unreadCount), 11, onAccent(), true);
                count.setGravity(Gravity.CENTER);
                count.setPadding(dp(6.0f), 0, dp(6.0f), 0);
                count.setMinWidth(dp(22.0f));
                count.setBackground(accentPill(11));
                FrameLayout.LayoutParams countParams = new FrameLayout.LayoutParams(-2, dp(22.0f), Gravity.TOP | Gravity.END);
                countParams.setMargins(0, dp(8.0f), dp(8.0f), 0);
                tile.addView(count, countParams);
            }
            applyPeerProfile(name, banner, avatar);
            LinearLayout.LayoutParams tileParams = new LinearLayout.LayoutParams(0, -1, 1.0f);
            if (index % 2 == 1) {
                tileParams.setMarginStart(dp(10.0f));
            }
            row.addView(tile, tileParams);
        }
        if (row != null && names.size() % 2 == 1) {
            // Пустое место во второй колонке последнего ряда.
            LinearLayout.LayoutParams spacer = new LinearLayout.LayoutParams(0, 1, 1.0f);
            spacer.setMarginStart(dp(10.0f));
            row.addView(new View(this), spacer);
        }
    }

    private void revealChatArchive(String name, boolean onRight) {
        if (this.list == null) {
            return;
        }
        String previous = this.revealedChat;
        this.revealedChat = (name.equals(previous) && this.revealOnRight == onRight) ? null : name;
        this.revealOnRight = onRight;
        for (int i = 0; i < this.list.getChildCount(); i++) {
            View childAt = this.list.getChildAt(i);
            if (childAt instanceof FrameLayout) {
                FrameLayout frame = (FrameLayout) childAt;
                if (name.equals(frame.getTag()) && this.revealedChat != null) {
                    showArchiveAction(frame, name, onRight, true);
                } else if (previous != null && previous.equals(frame.getTag())) {
                    if (frame.getChildCount() > 1) {
                        frame.removeViewAt(0);
                    }
                    frame.getChildAt(0).animate().translationX(0.0f).setDuration(140L).start();
                }
            }
        }
    }

    private void showArchiveAction(FrameLayout frame, final String name, boolean onRight, boolean animate) {
        StringBuilder sb;
        String str;
        if (frame.getChildCount() > 1) {
            frame.removeViewAt(0);
        }
        View row = frame.getChildAt(0);
        final boolean archived = this.store.isArchived(owner(), name);
        Button archive = button(archived ? "Вернуть" : "В архив", true);
        if (archived) {
            sb = new StringBuilder();
            str = "Вернуть из архива ";
        } else {
            sb = new StringBuilder();
            str = "В архив ";
        }
        archive.setContentDescription(sb.append(str).append(name).toString());
        archive.setMinWidth(0);
        archive.setMinimumWidth(0);
        archive.setOnClickListener(v -> {
            this.store.setArchived(owner(), name, !archived);
            this.revealedChat = null;
            refreshChats();

        });
        int width = dp(104.0f);
        frame.addView(archive, 0, new FrameLayout.LayoutParams(width, -1, onRight ? 5 : 3));
        int offset = onRight ? -width : width;
        if (!animate) {
            row.setTranslationX(offset);
        } else {
            row.animate().translationX(offset).setDuration(140L).start();
        }
    }

    private String chatAvatarKey(String name) {
        return "chat.avatar/" + Uri.encode(owner()) + "/" + Uri.encode(name) + "/";
    }

    private FrameLayout outlinedAvatar() {
        FrameLayout avatar = new FrameLayout(this);
        GradientDrawable surface = new GradientDrawable();
        surface.setShape(1);
        surface.setColor(containerHigh());
        avatar.setBackground(surface);
        avatar.setClipToOutline(true);
        GradientDrawable ring = new GradientDrawable();
        ring.setShape(1);
        ring.setColor(0);
        ring.setStroke(dp(1.0f), (ink() & 0xFFFFFF) | (0xAC000000));
        avatar.setForeground(ring);
        avatar.setImportantForAccessibility(4);
        return avatar;
    }

    private FrameLayout chatAvatar(String name) {
        FrameLayout avatar = outlinedAvatar();
        String label = name.trim();
        showProfilePhoto(avatar, chatAvatarKey(name), initialOf(label), 19, ink());
        return avatar;
    }

    private TextView chatRowAction(String label, int size) {
        TextView action = text(label, size, ink(), false);
        action.setGravity(Gravity.CENTER);
        action.setFocusable(true);
        action.setBackground(new RippleDrawable(ColorStateList.valueOf(this.dark ? 0x33FFFFFF : 0x26303030), null, new ColorDrawable(-1)));
        return action;
    }

    private void newChat() {
        newChat(null);
    }

    private void newChat(String selectedContact) {
        if (this.page != 1) {
            showNewChatPicker(); // новый чат — из друзей, подписок, телефона и глобального поиска
            return;
        }
        boolean contact = this.page == 1;
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(1);
        LinearLayout panel = column();
        panel.setPadding(dp(20.0f), dp(10.0f), dp(20.0f), dp(24.0f));
        panel.setFocusableInTouchMode(true);
        TextView sheetTitle = text(this.page == 1 ? "Новый контакт" : "Новый чат", 20, ink(), true);
        sheetTitle.setPadding(0, 0, 0, dp(8.0f));
        panel.addView(sheetTitle);
        if (this.page == 1) {
            Button phonebook = button("Телефонная книга", false);
            panel.addView(phonebook, new LinearLayout.LayoutParams(-1, -2));
            phonebook.setOnClickListener(view -> MainActivity.this.pickFromPhonebook(dialog, view));
            if (selectedContact != null) {
                TextView picked = text(selectedContact, 14, ink(), true);
                picked.setPadding(0, dp(8.0f), 0, dp(4.0f));
                panel.addView(picked);
                panel.addView(text("Для чата введи chatId собеседника.", 13, muted(), false));
            }
        }
        final EditText input = field("chatId собеседника (латиница, цифры, _)", 524289);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(32)});
        panel.addView(input, new LinearLayout.LayoutParams(-1, -2));
        Button open = button("Открыть", true);
        LinearLayout.LayoutParams openParams = new LinearLayout.LayoutParams(-1, -2);
        openParams.topMargin = dp(8.0f);
        panel.addView(open, openParams);
        open.setOnClickListener(view -> MainActivity.this.openTypedChat(input, dialog, view));
        panel.requestFocus();
        showSheet(dialog, panel);
    }

    // ---- «Новый чат»: люди подтягиваются сами — друзья, подписки, подписчики, контакты телефона и поиск по серверу ----
    private static final String[] PICKER_TABS = {"Друзья", "Подписки", "Подписчики", "Телефон"};
    private int pickerTab;
    private Runnable pickerReload;

    private void showNewChatPicker() {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(1);
        LinearLayout panel = column();
        panel.setPadding(dp(16.0f), dp(10.0f), dp(16.0f), dp(16.0f));
        TextView title = text("Новый чат", 20, ink(), true);
        title.setPadding(dp(4.0f), 0, 0, dp(10.0f));
        panel.addView(title);
        // Поиск: по своим чатам и по всем людям на сервере.
        LinearLayout box = new LinearLayout(this);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(dp(14.0f), 0, dp(8.0f), 0);
        box.setBackground(surface(containerHigh(), 22, 0));
        ImageView lens = new ImageView(this);
        lens.setImageResource(R.drawable.ic_search);
        lens.setImageTintList(ColorStateList.valueOf(muted()));
        box.addView(lens, new LinearLayout.LayoutParams(dp(20.0f), dp(20.0f)));
        final EditText query = new EditText(this);
        query.setHint("Имя или chatId — поиск по всем");
        query.setHintTextColor(muted());
        query.setTextColor(ink());
        query.setTextSize(15);
        query.setSingleLine(true);
        query.setBackground(null);
        query.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        query.setPadding(dp(10.0f), 0, 0, 0);
        box.addView(query, new LinearLayout.LayoutParams(0, -1, 1.0f));
        panel.addView(box, new LinearLayout.LayoutParams(-1, dp(46.0f)));
        // Пилюли источников под шапкой.
        final LinearLayout pills = new LinearLayout(this);
        pills.setPadding(0, dp(10.0f), 0, dp(6.0f));
        android.widget.HorizontalScrollView pillScroll = new android.widget.HorizontalScrollView(this);
        pillScroll.setHorizontalScrollBarEnabled(false);
        pillScroll.addView(pills);
        panel.addView(pillScroll, new LinearLayout.LayoutParams(-1, -2));
        final LinearLayout list = column();
        ScrollView scroller = new ScrollView(this);
        scroller.addView(list);
        panel.addView(scroller, new LinearLayout.LayoutParams(-1, Math.round(getResources().getDisplayMetrics().heightPixels * 0.5f)));
        final int[] generation = {0};
        final Runnable reload = () -> {
            final int gen = ++generation[0];
            String q = query.getText().toString().trim();
            for (int i = 0; i < pills.getChildCount(); i++) {
                TextView pill = (TextView) pills.getChildAt(i);
                boolean on = q.isEmpty() && i == this.pickerTab;
                pill.setTextColor(on ? onAccent() : ink());
                pill.setBackground(on ? accentPill(18) : surface(secondaryContainer(), 18, 0));
            }
            list.removeAllViews();
            if (!q.isEmpty()) {
                pickerSearch(dialog, list, q, () -> gen == generation[0]);
            } else if (this.pickerTab == 3) {
                pickerPhone(list, query);
            } else {
                pickerFriends(dialog, list, this.pickerTab, () -> gen == generation[0]);
            }
        };
        this.pickerReload = reload;
        for (int i = 0; i < PICKER_TABS.length; i++) {
            final int tab = i;
            TextView pill = text(PICKER_TABS[i], 14, ink(), true);
            pill.setGravity(Gravity.CENTER);
            pill.setPadding(dp(16.0f), 0, dp(16.0f), 0);
            pop(pill, 0.94f);
            pill.setOnClickListener(v -> {
                this.pickerTab = tab;
                query.setText("");
                reload.run();
            });
            LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-2, dp(36.0f));
            pp.setMarginEnd(dp(8.0f));
            pills.addView(pill, pp);
        }
        final Runnable debounced = reload;
        query.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence c, int a, int b, int d) {
            }

            public void onTextChanged(CharSequence c, int a, int b, int d) {
            }

            public void afterTextChanged(android.text.Editable e) {
                query.removeCallbacks(debounced);
                query.postDelayed(debounced, 300L);
            }
        });
        dialog.setOnDismissListener(d -> this.pickerReload = null);
        reload.run();
        showSheet(dialog, panel);
    }

    /** Строка человека: аватар, имя, подпись; тап — открыть чат. */
    private void pickerPerson(final Dialog dialog, LinearLayout list, final String name, String subtitle) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(4.0f), 0, dp(4.0f), 0);
        row.setBackground(new RippleDrawable(ColorStateList.valueOf(this.dark ? 0x22FFFFFF : 0x1A000000), null, new ColorDrawable(0xFFFFFFFF)));
        FrameLayout avatar = chatAvatar(name);
        row.addView(avatar, new LinearLayout.LayoutParams(dp(44.0f), dp(44.0f)));
        LinearLayout texts = column();
        texts.setPadding(dp(12.0f), 0, 0, 0);
        texts.addView(text(name, 15, ink(), true));
        if (subtitle != null && !subtitle.isEmpty()) {
            texts.addView(text(subtitle, 12, muted(), false));
        }
        row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1.0f));
        row.setOnClickListener(v -> openPickedChat(dialog, name));
        list.addView(row, new LinearLayout.LayoutParams(-1, dp(58.0f)));
    }

    private void openPickedChat(Dialog dialog, String name) {
        this.store.createChat(owner(), name);
        this.store.setArchived(owner(), name, false);
        this.peer = name;
        this.page = 0;
        dialog.dismiss();
        render();
    }

    private void pickerNote(LinearLayout list, String message) {
        TextView note = text(message, 14, muted(), false);
        note.setPadding(dp(6.0f), dp(14.0f), dp(6.0f), dp(8.0f));
        list.addView(note);
    }

    private static String relationLabel(JSONObject person) {
        String level = person.optString("level");
        if ("close".equals(level)) {
            return "близкий друг";
        }
        if ("friend".equals(level)) {
            return "друг";
        }
        if (person.optBoolean("following")) {
            return "вы подписаны";
        }
        if (person.optBoolean("followsMe")) {
            return "подписан на вас";
        }
        return "";
    }

    private void pickerFriends(final Dialog dialog, final LinearLayout list, final int tab, final java.util.function.BooleanSupplier current) {
        if (!onlineAccount()) {
            pickerNote(list, "Друзья и подписки появятся, когда вы войдёте на сервер. Пока можно найти человека по chatId в поиске выше или выбрать из «Телефон».");
            return;
        }
        pickerNote(list, "Загрузка…");
        serverCall("/v1/friends", null, result -> {
            if (!current.getAsBoolean()) {
                return;
            }
            list.removeAllViews();
            JSONArray people = result.optJSONArray("people");
            int shown = 0;
            for (int i = 0; people != null && i < people.length(); i++) {
                JSONObject person = people.optJSONObject(i);
                if (person == null) {
                    continue;
                }
                boolean friend = person.optBoolean("following") && person.optBoolean("followsMe");
                boolean match = tab == 0 ? friend : tab == 1 ? person.optBoolean("following") : person.optBoolean("followsMe");
                if (!match) {
                    continue;
                }
                String display = person.optString("displayName");
                String label = relationLabel(person);
                pickerPerson(dialog, list, person.optString("name"), display.isEmpty() ? label : display + " · " + label);
                shown++;
            }
            if (shown == 0) {
                pickerNote(list, tab == 0 ? "Друзей пока нет — друзья это взаимные подписки." : tab == 1 ? "Вы пока ни на кого не подписаны." : "На вас пока никто не подписан.");
            }
        }, () -> {
            if (current.getAsBoolean()) {
                list.removeAllViews();
                pickerNote(list, "Нет связи с сервером.");
            }
        });
    }

    private void pickerSearch(final Dialog dialog, final LinearLayout list, final String raw, final java.util.function.BooleanSupplier current) {
        final String q = latinize(raw);
        java.util.Set<String> seen = new java.util.HashSet<>();
        // Сначала свои чаты.
        for (String name : this.store.chats(owner())) {
            if (!q.isEmpty() && name.contains(q)) {
                if (seen.isEmpty()) {
                    pickerNote(list, "Ваши чаты");
                }
                seen.add(name);
                pickerPerson(dialog, list, name, "есть переписка");
            }
        }
        // Точный chatId — можно открыть сразу.
        if (q.matches("[a-z0-9_]{3,32}") && !q.equals(user()) && !seen.contains(q)) {
            pickerPerson(dialog, list, q, "Открыть чат с @" + q);
            seen.add(q);
        }
        if (!onlineAccount()) {
            if (seen.isEmpty()) {
                pickerNote(list, "Ничего не нашлось. chatId — латиница, цифры и _, от 3 символов.");
            }
            return;
        }
        final TextView loading = text("Ищем на сервере…", 13, muted(), false);
        loading.setPadding(dp(6.0f), dp(12.0f), 0, dp(4.0f));
        list.addView(loading);
        serverCall("/v1/people?q=" + Uri.encode(q.isEmpty() ? raw : q), null, result -> {
            if (!current.getAsBoolean()) {
                return;
            }
            list.removeView(loading);
            JSONArray people = result.optJSONArray("people");
            boolean header = false;
            for (int i = 0; people != null && i < people.length(); i++) {
                JSONObject person = people.optJSONObject(i);
                if (person == null || seen.contains(person.optString("name"))) {
                    continue;
                }
                if (!header) {
                    pickerNote(list, "Глобальный поиск");
                    header = true;
                }
                String display = person.optString("displayName");
                String label = relationLabel(person);
                pickerPerson(dialog, list, person.optString("name"), display.isEmpty() ? label : label.isEmpty() ? display : display + " · " + label);
            }
            if (!header && seen.isEmpty()) {
                pickerNote(list, "Никого не нашли по «" + raw + "».");
            }
        }, () -> {
            if (current.getAsBoolean()) {
                list.removeView(loading);
            }
        });
    }

    /** Контакты телефона (разрешение READ_CONTACTS). Тап по контакту — ищем его в chatPuls по имени; номера на сервер не уходят. */
    private void pickerPhone(final LinearLayout list, final EditText query) {
        if (checkSelfPermission("android.permission.READ_CONTACTS") != 0) {
            pickerNote(list, "Покажем людей из вашей телефонной книги. Номера никуда не отправляются — по нажатию ищем человека в chatPuls по имени.");
            Button allow = button("Разрешить доступ к контактам", true);
            allow.setOnClickListener(v -> requestPermissions(new String[]{"android.permission.READ_CONTACTS"}, 77));
            list.addView(allow, new LinearLayout.LayoutParams(-1, -2));
            return;
        }
        android.database.Cursor c = null;
        int shown = 0;
        try {
            c = getContentResolver().query(android.provider.ContactsContract.Contacts.CONTENT_URI,
                    new String[]{android.provider.ContactsContract.Contacts.DISPLAY_NAME_PRIMARY}, null, null,
                    android.provider.ContactsContract.Contacts.DISPLAY_NAME_PRIMARY + " COLLATE NOCASE ASC");
            java.util.Set<String> seen = new java.util.HashSet<>();
            while (c != null && c.moveToNext() && shown < 400) {
                final String name = c.getString(0);
                if (name == null || name.trim().isEmpty() || !seen.add(name)) {
                    continue;
                }
                LinearLayout row = new LinearLayout(this);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(4.0f), 0, dp(4.0f), 0);
                row.setBackground(new RippleDrawable(ColorStateList.valueOf(this.dark ? 0x22FFFFFF : 0x1A000000), null, new ColorDrawable(0xFFFFFFFF)));
                FrameLayout avatar = outlinedAvatar();
                showProfilePhoto(avatar, "phone:" + name, initialOf(name.trim()), 17, ink());
                row.addView(avatar, new LinearLayout.LayoutParams(dp(44.0f), dp(44.0f)));
                LinearLayout texts = column();
                texts.setPadding(dp(12.0f), 0, 0, 0);
                texts.addView(text(name, 15, ink(), true));
                texts.addView(text("Найти в chatPuls", 12, muted(), false));
                row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1.0f));
                TextView invite = text("Пригласить", 13, accent(), true);
                invite.setPadding(dp(10.0f), dp(8.0f), dp(6.0f), dp(8.0f));
                invite.setOnClickListener(v -> inviteToChatPuls(name));
                row.addView(invite);
                row.setOnClickListener(v -> query.setText(name)); // поиск по имени: свои чаты + сервер
                list.addView(row, new LinearLayout.LayoutParams(-1, dp(58.0f)));
                shown++;
            }
        } catch (RuntimeException e) {
            pickerNote(list, "Не удалось прочитать контакты.");
        } finally {
            if (c != null) {
                c.close();
            }
        }
        if (shown == 0) {
            pickerNote(list, "В телефонной книге пусто.");
        }
    }

    private void inviteToChatPuls(String name) {
        Intent share = new Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, "Привет" + (name == null ? "" : ", " + name) + "! Я в chatPuls — мессенджере со сквозным шифрованием. Мой chatId: @" + user()
                        + ". Скачать: https://github.com/dozyFJ/chatPuls-/releases/latest");
        try {
            startActivity(Intent.createChooser(share, "Пригласить в chatPuls"));
        } catch (ActivityNotFoundException ignored) {
        }
    }

    /** Кириллица → латиница для поиска chatId по имени из контактов. */
    private static String latinize(String value) {
        String[] map = {"а", "a", "б", "b", "в", "v", "г", "g", "д", "d", "е", "e", "ё", "e", "ж", "zh", "з", "z", "и", "i", "й", "y", "к", "k",
                "л", "l", "м", "m", "н", "n", "о", "o", "п", "p", "р", "r", "с", "s", "т", "t", "у", "u", "ф", "f", "х", "h", "ц", "ts", "ч", "ch",
                "ш", "sh", "щ", "sch", "ъ", "", "ы", "y", "ь", "", "э", "e", "ю", "yu", "я", "ya", "і", "i", "ї", "yi", "є", "ye", "ґ", "g"};
        String v = value.trim().toLowerCase(Locale.ROOT);
        for (int i = 0; i < map.length; i += 2) {
            v = v.replace(map[i], map[i + 1]);
        }
        v = v.replaceAll("[\\s.\\-]+", "_").replaceAll("[^a-z0-9_]", "");
        return v.length() > 32 ? v.substring(0, 32) : v;
    }

    /** Меню действий нижним листом вместо системного списка AlertDialog. */
    private void actionSheet(String title, String[] items, DialogInterface.OnClickListener listener) {
        final Dialog sheet = new Dialog(this);
        sheet.requestWindowFeature(1);
        LinearLayout panel = column();
        panel.setPadding(dp(12.0f), dp(10.0f), dp(12.0f), dp(20.0f));
        TextView heading = text(title, 17, ink(), true);
        heading.setSingleLine(true);
        heading.setEllipsize(TextUtils.TruncateAt.END);
        heading.setPadding(dp(14.0f), 0, dp(14.0f), dp(8.0f));
        panel.addView(heading);
        for (int i = 0; i < items.length; i++) {
            final int which = i;
            String label = items[i];
            boolean danger = label.startsWith("Удалить") || label.startsWith("Заблокировать") || label.startsWith("Пожаловаться");
            int color = danger ? (this.dark ? 0xFFFFB4AB : 0xFFBA1A1A) : ink();
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(14.0f), 0, dp(14.0f), 0);
            row.setFocusable(true);
            row.setContentDescription(label);
            row.setBackground(new RippleDrawable(ColorStateList.valueOf(this.dark ? 0x22FFFFFF : 0x1A000000), null, surface(0xFFFFFFFF, 26, 0)));
            int icon = actionIcon(label);
            if (icon != 0) {
                ImageView picture = new ImageView(this);
                picture.setImageResource(icon);
                picture.setImageTintList(ColorStateList.valueOf(color));
                LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(22.0f), dp(22.0f));
                iconParams.setMarginEnd(dp(16.0f));
                row.addView(picture, iconParams);
            }
            row.addView(text(label, 15, color, true), new LinearLayout.LayoutParams(0, -2, 1.0f));
            row.setOnClickListener(v -> {
                sheet.dismiss();
                listener.onClick(sheet, which);
            });
            pop(row, 0.97f);
            panel.addView(row, new LinearLayout.LayoutParams(-1, dp(52.0f)));
        }
        showSheet(sheet, panel);
    }

    private static int actionIcon(String label) {
        if (label.contains("архив")) {
            return R.drawable.ic_archive;
        }
        if (label.contains("фото") || label.contains("История") || label.contains("истори")) {
            return R.drawable.ic_image;
        }
        if (label.startsWith("Удалить")) {
            return R.drawable.ic_close;
        }
        if (label.contains("локир")) {
            return R.drawable.ic_settings;
        }
        if (label.startsWith("Пожаловаться")) {
            return R.drawable.ic_notification_bell;
        }
        if (label.startsWith("Профиль")) {
            return R.drawable.ic_feed_profile;
        }
        if (label.startsWith("Повторить")) {
            return R.drawable.ic_arrow_up;
        }
        return 0;
    }

    /** Нижний лист (bottom sheet): ручка сверху, скруглённые верхние углы, выезжает снизу. */
    private void showSheet(Dialog dialog, LinearLayout panel) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(containerLow());
        float r = dp(24.0f);
        shape.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        panel.setBackground(shape);
        View handle = new View(this);
        handle.setBackground(surface(surfaceOutline(), 3, 0));
        LinearLayout.LayoutParams handleParams = new LinearLayout.LayoutParams(dp(36.0f), dp(4.0f));
        handleParams.gravity = Gravity.CENTER_HORIZONTAL;
        handleParams.bottomMargin = dp(14.0f);
        panel.addView(handle, 0, handleParams);
        dialog.setContentView(panel);
        dialog.setCanceledOnTouchOutside(true);
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(0));
            window.setGravity(Gravity.BOTTOM);
            window.setSoftInputMode(19); // adjustResize, клавиатура не перекрывает лист
            window.setWindowAnimations(android.R.style.Animation_Translucent);
        }
        dialog.show();
        if (window != null) {
            window.setLayout(-1, -2);
        }
        panel.setTranslationY(dp(400.0f));
        panel.animate().translationY(0).setDuration(240L).setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
    }

    public void pickFromPhonebook(Dialog sheet, View v) {
        try {
            startActivityForResult(new Intent("android.intent.action.PICK", ContactsContract.CommonDataKinds.Phone.CONTENT_URI), 43);
            sheet.dismiss();
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Телефонная книга недоступна", Toast.LENGTH_SHORT).show();
        }
    }

    public void openTypedChat(EditText input, Dialog sheet, View v) {
        String name = input.getText().toString().trim().toLowerCase(Locale.ROOT);
        if (!name.matches("[a-z0-9_]{3,32}") || name.equals(user())) {
            input.setError("Введите другой chatId: 3–32 символа");
            return;
        }
        this.store.createChat(owner(), name);
        this.store.setArchived(owner(), name, false);
        this.peer = name;
        this.page = 0;
        sheet.dismiss();
        render();
    }

    private void chatActions(final String name) {
        final String currentOwner = owner();
        final boolean archived = this.store.isArchived(currentOwner, name);
        final boolean blocked = this.store.isBlocked(currentOwner, name);
        String[] actions = new String[onlineAccount() ? 6 : 4];
        actions[0] = archived ? "Вернуть из архива" : "В архив";
        actions[1] = "Выбрать фото аватара";
        actions[2] = "Удалить";
        actions[3] = blocked ? "Разблокировать" : "Заблокировать";
        if (actions.length > 4) {
            actions[4] = "Пожаловаться";
            actions[5] = "Профиль и пульс дружбы";
        }
        actionSheet(name, actions, (dialog, which) -> {
            switch (which) {
                case 0:
                    this.store.setArchived(currentOwner, name, !archived);
                    refreshChats();
                    break;
                case 1:
                    pickProfilePhoto(chatAvatarKey(name));
                    break;
                case 2:
                    confirmDeleteChat(name);
                    break;
                case 3:
                    this.store.setBlocked(currentOwner, name, !blocked);
                    Toast.makeText(this, blocked ? "Контакт разблокирован" : "Контакт заблокирован на этом устройстве", Toast.LENGTH_SHORT).show();
                    refreshChats();
                    break;
                case 4:
                    reportAbuse(name, null, null);
                    break;
                case 5:
                    showUserProfile(name);
                    break;
            }

        });
    }

    /** Правая панель (как сайдбар): обложка, большое фото, @chatId и действия с собеседником. Открывается свайпом влево в чате. */
    private void openPeerProfilePanelContent(LinearLayout panel, final String name) {
        FrameLayout top = new FrameLayout(this);
        final ImageView cover = new ImageView(this);
        cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        cover.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{primaryContainer(), blend(primaryContainer(), surfaceColor(), 0.55f), surfaceColor()}));
        top.addView(cover, new FrameLayout.LayoutParams(-1, dp(150.0f)));
        TextView close = text("", 14, ink(), true);
        iconOnly(close, R.drawable.ic_close, 20, ink());
        close.setBackground(surface(containerHigh(), 18, 0));
        close.setOnClickListener(v -> closePeerPanel());
        FrameLayout.LayoutParams closeParams = new FrameLayout.LayoutParams(dp(36.0f), dp(36.0f), Gravity.TOP | Gravity.END);
        closeParams.setMargins(0, dp(12.0f), dp(12.0f), 0);
        top.addView(close, closeParams);
        final FrameLayout avatar = outlinedAvatar();
        showProfilePhoto(avatar, chatAvatarKey(name), initialOf(name.trim()), 44, ink()); // крупная буква под фото 112dp
        GradientDrawable ring = new GradientDrawable();
        ring.setShape(GradientDrawable.OVAL);
        ring.setStroke(dp(4.0f), surfaceColor());
        avatar.setForeground(ring);
        FrameLayout.LayoutParams avatarParams = new FrameLayout.LayoutParams(dp(112.0f), dp(112.0f), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        top.addView(avatar, avatarParams);
        top.setPadding(0, 0, 0, 0);
        LinearLayout.LayoutParams topParams = new LinearLayout.LayoutParams(-1, dp(206.0f));
        panel.addView(top, topParams);
        // Обложка 150dp сверху, фото 112dp внизу контейнера 206dp — «сидит» на нижнем крае обложки.
        applyPeerProfile(name, cover, avatar);
        TextView title = text("@" + name, 22, ink(), true);
        title.setGravity(Gravity.CENTER);
        title.setPadding(dp(12.0f), dp(10.0f), dp(12.0f), 0);
        panel.addView(title, new LinearLayout.LayoutParams(-1, -2));
        String state = this.store.isBlocked(owner(), name) ? "Заблокирован на этом устройстве" : this.store.isArchived(owner(), name) ? "Чат в архиве" : "Личный чат · сквозное шифрование";
        TextView sub = text(state, 13, muted(), false);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(dp(12.0f), dp(2.0f), dp(12.0f), dp(14.0f));
        panel.addView(sub, new LinearLayout.LayoutParams(-1, -2));
        // Быстрые действия: три круглые кнопки.
        LinearLayout quick = new LinearLayout(this);
        quick.setGravity(Gravity.CENTER);
        quick.setPadding(dp(14.0f), 0, dp(14.0f), 0);
        Object[][] actions = {{"Написать", R.drawable.ic_send}, {"Позвонить", R.drawable.ic_audio_call}, {"Профиль", R.drawable.ic_person}};
        for (Object[] action : actions) {
            final String label = (String) action[0];
            LinearLayout cell = column();
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            FrameLayout circle = new FrameLayout(this);
            circle.setBackground(accentPill(26));
            ImageView icon = new ImageView(this);
            icon.setImageResource((Integer) action[1]);
            icon.setImageTintList(ColorStateList.valueOf(onAccent()));
            circle.addView(icon, new FrameLayout.LayoutParams(dp(22.0f), dp(22.0f), Gravity.CENTER));
            cell.addView(circle, new LinearLayout.LayoutParams(dp(52.0f), dp(52.0f)));
            TextView caption = text(label, 12, ink(), false);
            caption.setGravity(Gravity.CENTER);
            caption.setSingleLine(true);
            caption.setPadding(0, dp(6.0f), 0, 0);
            cell.addView(caption, new LinearLayout.LayoutParams(-1, -2));
            pop(cell, 0.92f);
            cell.setOnClickListener(v -> {
                closePeerPanel();
                if (label.equals("Позвонить")) {
                    this.calls.call(name);
                } else if (label.equals("Профиль")) {
                    openPeerProfile();
                }
            });
            quick.addView(cell, new LinearLayout.LayoutParams(0, -2, 1.0f));
        }
        panel.addView(quick, new LinearLayout.LayoutParams(-1, -2));
        // Список действий.
        LinearLayout list = column();
        list.setBackground(card());
        list.setClipToOutline(true);
        LinearLayout.LayoutParams listParams = new LinearLayout.LayoutParams(-1, -2);
        listParams.setMargins(dp(14.0f), dp(18.0f), dp(14.0f), dp(24.0f));
        panel.addView(list, listParams);
        final boolean archived = this.store.isArchived(owner(), name);
        final boolean blocked = this.store.isBlocked(owner(), name);
        Object[][] rows = {
                {"Фото чата", R.drawable.ic_image, false},
                {archived ? "Вернуть из архива" : "В архив", R.drawable.ic_archive, false},
                {blocked ? "Разблокировать" : "Заблокировать", R.drawable.ic_block, !blocked},
                {"Удалить чат", R.drawable.ic_delete, true}};
        int danger = this.dark ? 0xFFFFB4AB : 0xFFBA1A1A;
        for (Object[] item : rows) {
            final String label = (String) item[0];
            int color = (Boolean) item[2] ? danger : ink();
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(16.0f), 0, dp(16.0f), 0);
            row.setBackground(new RippleDrawable(ColorStateList.valueOf(this.dark ? 0x22FFFFFF : 0x1A000000), null, new ColorDrawable(0xFFFFFFFF)));
            ImageView icon = new ImageView(this);
            icon.setImageResource((Integer) item[1]);
            icon.setImageTintList(ColorStateList.valueOf(color));
            row.addView(icon, new LinearLayout.LayoutParams(dp(20.0f), dp(20.0f)));
            TextView caption = text(label, 15, color, false);
            caption.setPadding(dp(14.0f), 0, 0, 0);
            row.addView(caption, new LinearLayout.LayoutParams(0, -2, 1.0f));
            row.setOnClickListener(v -> {
                closePeerPanel();
                String currentOwner = owner();
                switch (label) {
                    case "Фото чата":
                        pickProfilePhoto(chatAvatarKey(name));
                        break;
                    case "В архив":
                    case "Вернуть из архива":
                        this.store.setArchived(currentOwner, name, !archived);
                        Toast.makeText(this, archived ? "Чат возвращён из архива" : "Чат в архиве", Toast.LENGTH_SHORT).show();
                        break;
                    case "Заблокировать":
                    case "Разблокировать":
                        this.store.setBlocked(currentOwner, name, !blocked);
                        Toast.makeText(this, blocked ? "Контакт разблокирован" : "Контакт заблокирован на этом устройстве", Toast.LENGTH_SHORT).show();
                        break;
                    default:
                        confirmDeleteChat(name);
                        break;
                }
            });
            list.addView(row, new LinearLayout.LayoutParams(-1, dp(50.0f)));
        }
    }

    private static int blend(int a, int b, float t) {
        return Palette.mix(a, b, t);
    }

    private void openPeerPanel() {
        if (this.peer == null || this.shellRoot == null || this.peerPanel != null) {
            return;
        }
        final FrameLayout overlay = new FrameLayout(this);
        final View scrim = new View(this);
        scrim.setBackgroundColor(0x66000000);
        scrim.setAlpha(0f);
        scrim.setOnClickListener(v -> closePeerPanel());
        overlay.addView(scrim, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout panel = column();
        ScrollView scroller = new ScrollView(this);
        GradientDrawable sheetShape = new GradientDrawable();
        sheetShape.setColor(surfaceColor());
        float corner = dp(28.0f);
        sheetShape.setCornerRadii(new float[]{corner, corner, 0, 0, 0, 0, corner, corner}); // скруглён левый край
        scroller.setBackground(sheetShape);
        scroller.setClipToOutline(true);
        scroller.setElevation(dp(12.0f));
        scroller.setFitsSystemWindows(true);
        scroller.addView(panel, new FrameLayout.LayoutParams(-1, -2));
        int width = Math.round(getResources().getDisplayMetrics().widthPixels * 0.86f);
        overlay.addView(scroller, new FrameLayout.LayoutParams(width, -1, Gravity.END));
        openPeerProfilePanelContent(panel, this.peer);
        // Свайп вправо по панели — закрыть.
        final float[] start = new float[2];
        scroller.setOnTouchListener((v, e) -> {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                start[0] = e.getRawX();
                start[1] = e.getRawY();
            } else if (e.getActionMasked() == MotionEvent.ACTION_MOVE) {
                float dx = e.getRawX() - start[0];
                if (dx > dp(70.0f) && dx > Math.abs(e.getRawY() - start[1]) * 1.5f) {
                    closePeerPanel();
                    return true;
                }
            }
            return false;
        });
        this.peerPanel = overlay;
        this.shellRoot.addView(overlay, new FrameLayout.LayoutParams(-1, -1));
        scroller.setTranslationX(width);
        scroller.animate().translationX(0f).setDuration(240).setInterpolator(new android.view.animation.DecelerateInterpolator(2f)).start();
        scrim.animate().alpha(1f).setDuration(240).start();
    }

    private void closePeerPanel() {
        final FrameLayout overlay = this.peerPanel;
        if (overlay == null) {
            return;
        }
        this.peerPanel = null;
        View scrim = overlay.getChildAt(0);
        View sheet = overlay.getChildAt(1);
        scrim.animate().alpha(0f).setDuration(200).start();
        sheet.animate().translationX(sheet.getWidth()).setDuration(200).withEndAction(() -> {
            if (overlay.getParent() instanceof FrameLayout) {
                ((FrameLayout) overlay.getParent()).removeView(overlay);
            }
        }).start();
    }

    // ---- Упоминания @chatId в тексте: подсвечены акцентом, нажатие открывает профиль ----
    private static final java.util.regex.Pattern MENTION = java.util.regex.Pattern.compile("(?<![A-Za-z0-9_@])@([a-z0-9_]{3,32})");

    /** Подсвечивает @упоминания. Нажатие по упоминанию — профиль, остальные нажатия уходят родителю (меню, выбор). */
    private TextView mentions(final TextView view) {
        CharSequence source = view.getText();
        java.util.regex.Matcher matcher = MENTION.matcher(source);
        android.text.SpannableString spannable = null;
        while (matcher.find()) {
            if (spannable == null) {
                spannable = new android.text.SpannableString(source);
            }
            spannable.setSpan(new android.text.style.ForegroundColorSpan(accent()), matcher.start(), matcher.end(), 33);
            spannable.setSpan(new android.text.style.StyleSpan(Typeface.BOLD), matcher.start(), matcher.end(), 33);
        }
        if (spannable == null) {
            return view;
        }
        view.setText(spannable);
        final String text = spannable.toString();
        final String[] pressed = new String[1];
        view.setOnTouchListener((v, event) -> {
            int action = event.getActionMasked();
            String hit = mentionAt(view, text, event.getX(), event.getY());
            if (action == MotionEvent.ACTION_DOWN) {
                pressed[0] = hit;
                return hit != null; // не по упоминанию — пусть нажатие получит плашка
            }
            if (pressed[0] == null) {
                return false;
            }
            if (action == MotionEvent.ACTION_UP) {
                String name = pressed[0];
                pressed[0] = null;
                if (name.equals(hit)) {
                    pop(view, 0.98f);
                    if (this.peer != null) {
                        this.profileReturnPeer = this.peer; // «Назад» из профиля вернёт в чат
                    }
                    showUserProfile(name);
                }
            } else if (action == MotionEvent.ACTION_CANCEL) {
                pressed[0] = null;
            }
            return true;
        });
        return view;
    }

    private String mentionAt(TextView view, String text, float x, float y) {
        if (view.getLayout() == null) {
            return null;
        }
        int offset = view.getOffsetForPosition(x, y);
        java.util.regex.Matcher matcher = MENTION.matcher(text);
        while (matcher.find()) {
            if (offset >= matcher.start() && offset < matcher.end()) {
                return matcher.group(1);
            }
        }
        return null;
    }

    /** Время в списке чатов: сегодня — часы, вчера — «Вчера», на этой неделе — день недели, раньше — дата. */
    private String chatListTime(long time) {
        if (DateUtils.isToday(time)) {
            return DateFormat.getTimeFormat(this).format(time);
        }
        if (DateUtils.isToday(time + DateUtils.DAY_IN_MILLIS)) {
            return "Вчера";
        }
        if (System.currentTimeMillis() - time < 6 * DateUtils.DAY_IN_MILLIS) {
            return new java.text.SimpleDateFormat("EE", new java.util.Locale("ru")).format(time);
        }
        return DateFormat.getDateFormat(this).format(time);
    }

    /** «Новый звонок»: выбор собеседника из чатов — и сразу вызов. */
    private void pickCallTarget() {
        final List<String> names = this.store.chats(owner());
        names.sort(String.CASE_INSENSITIVE_ORDER);
        if (names.isEmpty()) {
            Toast.makeText(this, "Сначала создайте чат — звонить можно тем, с кем есть переписка", Toast.LENGTH_LONG).show();
            return;
        }
        String[] labels = new String[names.size()];
        for (int i = 0; i < labels.length; i++) {
            labels[i] = "@" + names.get(i);
        }
        actionSheet("Кому позвонить?", labels, (d, which) -> this.calls.call(names.get(which)));
    }

    /** «⋯» в шапке раздела: опции текущей страницы. */
    private void showPageMenu(View anchor) {
        List<Object[]> items = new ArrayList<>();
        if (this.page == 0 || this.page == 1) {
            items.add(new Object[]{"Контакты", R.drawable.ic_contacts, false});
            items.add(new Object[]{"Прочитать все", R.drawable.ic_chat_empty, false});
            items.add(new Object[]{this.chatFilter == 2 ? "Все чаты" : "Архив", R.drawable.ic_archive, false});
        } else if (this.page == 6) {
            items.add(new Object[]{"Новая папка", R.drawable.ic_image, false});
        } else if (this.page == 7) {
            items.add(new Object[]{"Новый звонок", R.drawable.ic_audio_call, false});
        }
        items.add(new Object[]{"Уведомления", R.drawable.ic_notification_bell, false});
        items.add(new Object[]{"Настройки", R.drawable.ic_settings, false});
        showDropdown(anchor, items, true, label -> {
            if ("Уведомления".equals(label)) {
                showDrawer(true, true);
                return;
            }
            switch (label) {
                case "Новый звонок":
                    pickCallTarget();
                    break;
                case "Контакты":
                    selectAllChatsTab(4);
                    break;
                case "Прочитать все":
                    String currentOwner = owner();
                    for (String name : this.store.unreadByPeer(currentOwner, user()).keySet()) {
                        this.store.markRead(currentOwner, user(), name, Long.MAX_VALUE);
                    }
                    Toast.makeText(this, "Все чаты прочитаны", Toast.LENGTH_SHORT).show();
                    render();
                    break;
                case "Архив":
                    showMainMessages();
                    selectHeaderFilter(2);
                    break;
                case "Все чаты":
                    showMainMessages();
                    selectHeaderFilter(0);
                    break;
                case "Новая папка":
                    createFolder();
                    break;
                default:
                    openPage(2);
                    break;
            }
        });
    }

    /** Выпадающее меню опций открытого чата (кнопка «⋯» в шапке): карточка под кнопкой, справа. */
    private void showChatMenu(View anchor) {
        final String name = this.peer;
        if (name == null) {
            return;
        }
        final String currentOwner = owner();
        final boolean archived = this.store.isArchived(currentOwner, name);
        final boolean blocked = this.store.isBlocked(currentOwner, name);
        List<Object[]> items = new ArrayList<>();
        items.add(new Object[]{"Профиль", R.drawable.ic_person, false});
        items.add(new Object[]{"Фото чата", R.drawable.ic_image, false});
        items.add(new Object[]{archived ? "Вернуть из архива" : "В архив", R.drawable.ic_archive, false});
        items.add(new Object[]{blocked ? "Разблокировать" : "Заблокировать", R.drawable.ic_block, !blocked});
        if (onlineAccount()) {
            items.add(new Object[]{"Пожаловаться", R.drawable.ic_flag, true});
        }
        items.add(new Object[]{"Удалить чат", R.drawable.ic_delete, true});
        LinearLayout panel = column();
        panel.setPadding(0, dp(6.0f), 0, dp(6.0f));
        panel.setBackground(surface(containerHigh(), 18, surfaceOutline()));
        panel.setElevation(dp(8.0f));
        final android.widget.PopupWindow popup = new android.widget.PopupWindow(panel, dp(230.0f), -2, true);
        popup.setOutsideTouchable(true);
        popup.setElevation(dp(8.0f));
        popup.setBackgroundDrawable(new ColorDrawable(0));
        int danger = this.dark ? 0xFFFFB4AB : 0xFFBA1A1A;
        for (Object[] item : items) {
            final String label = (String) item[0];
            int color = (Boolean) item[2] ? danger : ink();
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(16.0f), 0, dp(16.0f), 0);
            row.setFocusable(true);
            row.setBackground(new RippleDrawable(ColorStateList.valueOf(this.dark ? 0x22FFFFFF : 0x1A000000), null, new ColorDrawable(0xFFFFFFFF)));
            ImageView icon = new ImageView(this);
            icon.setImageResource((Integer) item[1]);
            icon.setImageTintList(ColorStateList.valueOf(color));
            row.addView(icon, new LinearLayout.LayoutParams(dp(20.0f), dp(20.0f)));
            TextView title = text(label, 15, color, false);
            title.setPadding(dp(14.0f), 0, 0, 0);
            row.addView(title, new LinearLayout.LayoutParams(0, -2, 1.0f));
            row.setOnClickListener(v -> {
                popup.dismiss();
                switch (label) {
                    case "Профиль":
                        openPeerProfile();
                        break;
                    case "Фото чата":
                        pickProfilePhoto(chatAvatarKey(name));
                        break;
                    case "В архив":
                    case "Вернуть из архива":
                        this.store.setArchived(currentOwner, name, !archived);
                        Toast.makeText(this, archived ? "Чат возвращён из архива" : "Чат в архиве", Toast.LENGTH_SHORT).show();
                        break;
                    case "Заблокировать":
                    case "Разблокировать":
                        this.store.setBlocked(currentOwner, name, !blocked);
                        Toast.makeText(this, blocked ? "Контакт разблокирован" : "Контакт заблокирован на этом устройстве", Toast.LENGTH_SHORT).show();
                        break;
                    case "Пожаловаться":
                        reportAbuse(name, null, null);
                        break;
                    default:
                        confirmDeleteChat(name);
                        break;
                }
            });
            panel.addView(row, new LinearLayout.LayoutParams(-1, dp(46.0f)));
        }
        popup.showAsDropDown(anchor, 0, dp(6.0f), Gravity.END);
        panel.setPivotX(dp(230.0f));
        panel.setPivotY(0);
        popIn(panel, 0.9f);
    }

    private void confirmDeleteChat(final String name) {
        final String currentOwner = owner();
        final String currentUser = user();
        showDialog(new SheetBuilder().setTitle("Удалить чат?").setMessage("Переписка с " + name + " будет удалена с этого устройства.").setNegativeButton("Отмена", (DialogInterface.OnClickListener) null).setPositiveButton("Удалить", (dialog, which) -> {
            this.store.deleteChat(currentOwner, currentUser, name);
            this.preferences.edit().remove("draft|" + currentOwner + "|" + name).remove(chatAvatarKey(name) + "photo").apply();
            if (name.equals(this.peer)) {
                this.peer = null;
                render();
            } else {
                refreshChats();
            }

        }).create());
    }

    private void showConversation() {
        ChatWatchService.clear(this, this.peer); // чат открыт — уведомление больше не нужно
        buildSelectionBar();
        updateSelectionBar();
        this.list = column();
        this.content.addView(this.list, new LinearLayout.LayoutParams(-1, -2));
        refreshMessages();
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12.0f), dp(4.0f), dp(12.0f), dp(4.0f));
        this.compose.addView(row);
        this.messageInput = new EditText(this);
        this.messageInput.setHint("Сообщение");
        this.messageInput.setMinHeight(dp(48.0f));
        this.messageInput.setTextColor(headerInk());
        this.messageInput.setHintTextColor(muted());
        this.messageInput.setBackground(surface(0, 16, surfaceOutline()));
        this.messageInput.setPadding(dp(12.0f), dp(10.0f), dp(12.0f), dp(10.0f));
        this.messageInput.setMaxLines(4);
        this.messageInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(2000)});
        final String draftKey = "draft|" + owner() + "|" + this.peer;
        this.messageInput.setText(this.preferences.getString(draftKey, ""));
        this.messageInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                MainActivity.this.preferences.edit().putString(draftKey, s.toString()).apply();
            }

            @Override
            public void afterTextChanged(Editable e) {
            }
        });
        LinearLayout.LayoutParams inputParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        inputParams.setMarginEnd(dp(6.0f));
        row.addView(this.messageInput, inputParams);
        // Панель записи: красная точка, таймер, волна. Видна только во время записи — на месте поля ввода.
        this.recordPanel = new LinearLayout(this);
        this.recordPanel.setGravity(Gravity.CENTER_VERTICAL);
        this.recordPanel.setPadding(dp(12.0f), 0, dp(10.0f), 0);
        this.recordPanel.setMinimumHeight(dp(48.0f));
        this.recordPanel.setBackground(surface(containerHigh(), 16, surfaceOutline()));
        this.recordDot = new View(this);
        this.recordDot.setBackground(surface(this.dark ? 0xFFFFB4AB : 0xFFBA1A1A, 5, 0));
        this.recordPanel.addView(this.recordDot, new LinearLayout.LayoutParams(dp(10.0f), dp(10.0f)));
        this.recordTimer = text("0:00 / 0:15", 14, ink(), true);
        this.recordTimer.setPadding(dp(8.0f), 0, dp(8.0f), 0);
        this.recordPanel.addView(this.recordTimer);
        this.recordWave = new VoiceWaveView(this, accent());
        this.recordPanel.addView(this.recordWave, new LinearLayout.LayoutParams(0, dp(34.0f), 1.0f));
        this.recordPanel.setVisibility(View.GONE);
        LinearLayout.LayoutParams recordParams = new LinearLayout.LayoutParams(0, dp(48.0f), 1.0f);
        recordParams.setMarginEnd(dp(6.0f));
        row.addView(this.recordPanel, 0, recordParams);
        this.voiceButton = iconOnly(button("", false), R.drawable.ic_mic, 22, ink());
        this.voiceButton.setContentDescription("Записать голосовое");
        this.voiceButton.setMinWidth(0);
        this.voiceButton.setMinimumWidth(0);
        this.voiceButton.setPadding(0, 0, 0, 0);
        LinearLayout.LayoutParams voiceParams = new LinearLayout.LayoutParams(dp(44.0f), dp(48.0f));
        voiceParams.setMarginEnd(dp(6.0f));
        row.addView(this.voiceButton, voiceParams);
        this.voiceButton.setOnClickListener(v -> {
            if (this.voiceRecorder != null) {
                finishVoiceRecording(false); // во время записи это «Удалить»
            } else {
                beginVoiceRecording();
            }

        });
        Button send = iconOnly(button("", true), R.drawable.ic_send, 22, onAccent());
        this.sendButton = send;
        send.setContentDescription("Отправить сообщение");
        row.addView(send, new LinearLayout.LayoutParams(dp(56.0f), dp(48.0f)));
        send.setOnClickListener(v -> {
            if (this.voiceRecorder != null) {
                finishVoiceRecording(true); // стоп и отправить голосовое
                return;
            }
            String value = this.messageInput.getText().toString().trim();
            if (value.isEmpty()) {
                return;
            }
            if (this.store.isBlocked(owner(), this.peer)) {
                this.messageInput.setError("Сначала разблокируйте контакт");
                return;
            }
            this.store.queue(owner(), user(), this.peer, value, !onlineAccount());
            this.messageInput.setText("");
            refreshMessages();
            this.scroll.post(() -> this.scroll.fullScroll(130));
            sync();

        });
        this.scroll.post(() -> this.scroll.fullScroll(130));
    }

    private void beginVoiceRecording() {
        if (this.peer == null || this.store.isBlocked(owner(), this.peer)) {
            return;
        }
        if (checkSelfPermission("android.permission.RECORD_AUDIO") != 0) {
            this.requestedVoicePeer = this.peer;
            requestPermissions(new String[]{"android.permission.RECORD_AUDIO"}, 45);
            return;
        }
        try {
            this.recordingFile = File.createTempFile("pulse-record-", ".m4a", getCacheDir());
            this.voiceRecorder = Build.VERSION.SDK_INT >= 31 ? new MediaRecorder(this) : new MediaRecorder();
            this.voiceRecorder.setAudioSource(1);
            this.voiceRecorder.setOutputFormat(2);
            this.voiceRecorder.setAudioEncoder(3);
            this.voiceRecorder.setAudioChannels(1);
            this.voiceRecorder.setAudioSamplingRate(16000);
            this.voiceRecorder.setAudioEncodingBitRate(24000);
            this.voiceRecorder.setMaxDuration(15000);
            this.voiceRecorder.setMaxFileSize(68000L);
            this.voiceRecorder.setOutputFile(this.recordingFile.getPath());
            this.voiceRecorder.setOnInfoListener((recorder, what, extra) -> {
                if (recorder == this.voiceRecorder) {
                    if (what == 800 || what == 801) {
                        finishVoiceRecording(true);
                    }
                }

            });
            this.voiceRecorder.prepare();
            this.voiceRecorder.start();
            showRecordingUi(true);
        } catch (IOException | RuntimeException e) {
            finishVoiceRecording(false);
            Toast.makeText(this, "Не удалось включить микрофон", Toast.LENGTH_SHORT).show();
        }
    }

    /** Переключает строку ввода в режим записи: панель с волной вместо поля, «Удалить» вместо микрофона, пульсирующая «Отправить». */
    private void showRecordingUi(boolean on) {
        this.handler.removeCallbacks(this.recordTick);
        if (this.recordPulse != null) {
            this.recordPulse.cancel();
            this.recordPulse = null;
        }
        if (this.messageInput == null || this.recordPanel == null) {
            return;
        }
        this.messageInput.setVisibility(on ? View.GONE : View.VISIBLE);
        this.recordPanel.setVisibility(on ? View.VISIBLE : View.GONE);
        if (this.voiceButton != null) {
            iconOnly(this.voiceButton, on ? R.drawable.ic_delete : R.drawable.ic_mic, 22, on ? (this.dark ? 0xFFFFB4AB : 0xFFBA1A1A) : ink());
            this.voiceButton.setContentDescription(on ? "Удалить запись" : "Записать голосовое");
        }
        if (this.sendButton != null) {
            this.sendButton.setContentDescription(on ? "Остановить и отправить голосовое" : "Отправить сообщение");
            this.sendButton.setScaleX(1f);
            this.sendButton.setScaleY(1f);
        }
        if (on) {
            this.recordStarted = System.currentTimeMillis();
            this.recordWave.reset();
            this.recordTimer.setText("0:00 / 0:15");
            popIn(this.recordPanel, 0.92f);
            if (this.sendButton != null) {
                this.recordPulse = android.animation.ObjectAnimator.ofPropertyValuesHolder(this.sendButton,
                        android.animation.PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.12f),
                        android.animation.PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.12f));
                this.recordPulse.setDuration(520);
                this.recordPulse.setRepeatMode(android.animation.ValueAnimator.REVERSE);
                this.recordPulse.setRepeatCount(android.animation.ValueAnimator.INFINITE);
                this.recordPulse.start();
            }
            this.handler.post(this.recordTick);
        }
    }

    private void finishVoiceRecording(boolean send) {
        MediaRecorder recorder = this.voiceRecorder;
        File file = this.recordingFile;
        this.voiceRecorder = null;
        this.recordingFile = null;
        if (recorder == null && file == null) {
            return;
        }
        boolean recorded = false;
        if (recorder != null) {
            try {
                recorder.stop();
                recorded = true;
            } catch (RuntimeException ignored) {
            } finally {
                recorder.release();
            }
        }
        boolean tooShort = System.currentTimeMillis() - this.recordStarted < 700;
        showRecordingUi(false);
        if (send && tooShort) {
            send = false;
            Toast.makeText(this, "Слишком короткое голосовое", Toast.LENGTH_SHORT).show();
        }
        if (!send) {
            if (file != null) {
                file.delete();
            }
            return;
        }
        try {
            if (!recorded || file == null || file.length() > 72000 || this.peer == null) {
                throw new IOException();
            }
            String audio = java.util.Base64.getEncoder().encodeToString(Files.readAllBytes(file.toPath()));
            if (!VoiceNote.valid(audio)) {
                throw new IOException();
            }
            this.store.queue(owner(), user(), this.peer, "Голосовое сообщение", !onlineAccount(), audio);
            refreshMessages();
            this.scroll.post(this::scrollToBottom);
            sync();
        } catch (IOException e) {
            Toast.makeText(this, "Голосовое сообщение не записалось", Toast.LENGTH_SHORT).show();
        } finally {
            if (file != null) {
                file.delete();
            }
        }
    }

    public void scrollToBottom() {
        this.scroll.fullScroll(130);
    }

    @Override
    public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(request, permissions, results);
        if (request == 77) {
            if (this.pickerReload != null) {
                this.pickerReload.run();
            }
            return;
        }
        boolean z = false;
        if (request == 46) {
            PulseCalls pulseCalls = this.calls;
            if (results.length > 0 && results[0] == 0) {
                z = true;
            }
            pulseCalls.microphoneResult(z);
            return;
        }
        if (request != 45) {
            return;
        }
        String target = this.requestedVoicePeer;
        this.requestedVoicePeer = null;
        if (results.length == 0 || results[0] != 0) {
            Toast.makeText(this, "Для записи нужен доступ к микрофону", Toast.LENGTH_SHORT).show();
        } else if (target != null && target.equals(this.peer) && this.voiceButton != null) {
            beginVoiceRecording();
        }
    }

    private void stopVoicePlayback() {
        if (this.voicePlayer != null) {
            this.voicePlayer.release();
            this.voicePlayer = null;
        }
        if (this.playingFile != null) {
            this.playingFile.delete();
            this.playingFile = null;
        }
    }

    private void playVoice(String audio) {
        stopVoicePlayback();
        try {
            this.playingFile = File.createTempFile("pulse-play-", ".m4a", getCacheDir());
            Files.write(this.playingFile.toPath(), java.util.Base64.getDecoder().decode(audio), new OpenOption[0]);
            this.voicePlayer = new MediaPlayer();
            this.voicePlayer.setAudioAttributes(new AudioAttributes.Builder().setUsage(1).build());
            this.voicePlayer.setDataSource(this.playingFile.getAbsolutePath());
            this.voicePlayer.setOnPreparedListener(player -> {
                if (player == this.voicePlayer) {
                    player.start();
                }

            });
            this.voicePlayer.setOnCompletionListener(player -> {
                if (player == this.voicePlayer) {
                    stopVoicePlayback();
                }

            });
            this.voicePlayer.setOnErrorListener((mediaPlayer, i, i2) -> {
                    boolean onVoicePlaybackError;
                    onVoicePlaybackError = MainActivity.this.onVoicePlaybackError(mediaPlayer, i, i2);
                    return onVoicePlaybackError;
            });
            this.voicePlayer.prepareAsync();
        } catch (IOException | RuntimeException e) {
            stopVoicePlayback();
            Toast.makeText(this, "Не удалось воспроизвести запись", Toast.LENGTH_SHORT).show();
        }
    }

    public boolean onVoicePlaybackError(MediaPlayer player, int what, int extra) {
        if (player == this.voicePlayer) {
            stopVoicePlayback();
            Toast.makeText(this, "Не удалось воспроизвести запись", Toast.LENGTH_SHORT).show();
            return true;
        }
        return true;
    }

    private void refreshMessages() {
        if (this.list == null || this.peer == null) {
            return;
        }
        this.list.removeAllViews();
        List<ChatStore.Message> messages = this.store.messages(owner(), user(), this.peer);
        if (this.resumed && !this.feedOpen && !messages.isEmpty()) {
            long through = messages.stream().mapToLong(obj -> ((ChatStore.Message) obj).sequence()).max().orElse(0L);
            this.store.markRead(owner(), user(), this.peer, through);
        }
        if (messages.isEmpty()) {
            emptyState(this.list, R.drawable.ic_chat_empty, "Сообщений пока нет. Напишите первым — текст шифруется прямо на телефоне.", null, null);
        }
        java.util.Set<String> edited = this.preferences.getStringSet("edited|" + owner(), java.util.Collections.emptySet());
        for (final ChatStore.Message message : messages) {
            if (ChatStore.isControl(message.text())) {
                continue; // служебные: правки и удаления у всех
            }
            final boolean mine = message.from().equals(user());
            final String key = message.from() + "|" + message.id();
            final LinearLayout bubble = column();
            bubble.setPadding(dp(12.0f), dp(9.0f), dp(12.0f), dp(9.0f));
            GradientDrawable outline = new GradientDrawable();
            outline.setColor(0);
            outline.setCornerRadius(dp(16.0f));
            int outlineColor = mine ? accent() : headerInk();
            outline.setStroke(dp(1.0f), (outlineColor & 0xFFFFFF) | (this.dark ? 0x65000000 : 0x50000000));
            if (this.selected.contains(key)) {
                outline.setColor((accent() & 0xFFFFFF) | 0x40000000);
            }
            bubble.setBackground(outline);
            if (message.audio().isEmpty()) {
                int maxWidth = Math.max(dp(120.0f), this.scroll.getWidth() > 0 ? Math.round(this.scroll.getWidth() * 0.76f) : dp(240.0f));
                String shown = message.text();
                // Ответ: первая строка «> цитата» — показываем блоком с полоской.
                int newline = shown.indexOf('\n');
                if (shown.startsWith("> ") && newline > 2) {
                    LinearLayout quote = new LinearLayout(this);
                    View bar = new View(this);
                    bar.setBackground(surface(accent(), 2, 0));
                    quote.addView(bar, new LinearLayout.LayoutParams(dp(3.0f), -1));
                    TextView quoted = text(shown.substring(2, newline), 13, muted(), false);
                    quoted.setMaxLines(2);
                    quoted.setEllipsize(TextUtils.TruncateAt.END);
                    quoted.setMaxWidth(maxWidth);
                    quoted.setPadding(dp(8.0f), 0, 0, 0);
                    quote.addView(quoted);
                    LinearLayout.LayoutParams quoteParams = new LinearLayout.LayoutParams(-2, -2);
                    quoteParams.bottomMargin = dp(4.0f);
                    bubble.addView(quote, quoteParams);
                    shown = shown.substring(newline + 1);
                }
                TextView body = mentions(text(shown, 16, headerInk(), false));
                body.setMaxWidth(maxWidth);
                bubble.addView(body);
                if (edited.contains(key)) {
                    TextView mark = text("изменено", 11, muted(), false);
                    mark.setPadding(0, dp(2.0f), 0, 0);
                    bubble.addView(mark);
                }
            } else {
                Button play = button("▶  Голосовое сообщение", false);
                play.setOnClickListener(v -> playVoice(message.audio()));
                bubble.addView(play);
            }
            String suffix = message.status() == 1 ? "В очереди" : message.status() == 2 ? failReason(message) + " · нажмите" : message.status() == 3 ? "Только на устройстве" : "";
            if (!suffix.isEmpty()) {
                TextView state = text(suffix, 11, muted(), false);
                state.setPadding(0, dp(4.0f), 0, 0);
                bubble.addView(state);
            }
            // Нажатие: в режиме выбора — отметить; двойное нажатие — включить режим выбора; у неотправленного — «Повторить/Удалить».
            bubble.setClickable(true);
            bubble.setFocusable(true);
            bubble.setOnClickListener(v -> {
                long now = System.currentTimeMillis();
                boolean doubleTap = key.equals(this.lastTapKey) && now - this.lastTapTime < 320;
                this.lastTapKey = key;
                this.lastTapTime = now;
                if (this.selectMode) {
                    toggleSelected(key);
                } else if (doubleTap) {
                    this.selectMode = true;
                    this.selected.clear();
                    toggleSelected(key);
                } else if (mine && message.status() == 2) {
                    this.handler.postDelayed(() -> {
                        if (!this.selectMode && this.lastTapTime == now) {
                            messageActions(message);
                        }
                    }, 330);
                }
            });
            bubble.setOnLongClickListener(v -> {
                if (this.selectMode) {
                    toggleSelected(key);
                } else {
                    pop(v, 0.97f);
                    showMessageMenu(v, message);
                }
                return true;
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, -2);
            params.gravity = mine ? Gravity.END : Gravity.START;
            params.topMargin = dp(8.0f);
            params.setMarginStart(mine ? dp(28.0f) : 0);
            params.setMarginEnd(mine ? 0 : dp(28.0f));
            this.list.addView(bubble, params);
        }
    }

    // ---- Действия с сообщениями: меню по долгому нажатию, выбор по двойному ----
    private boolean selectMode;
    private final java.util.LinkedHashSet<String> selected = new java.util.LinkedHashSet<>();
    private String lastTapKey;
    private long lastTapTime;
    private LinearLayout selectionBar;
    private TextView selectionCount;

    /** Служебное сообщение от автора: правка или удаление у всех. Применяем только к сообщениям этого же автора. */
    private void applyControl(String currentOwner, ChatStore.Message message) {
        if (!ChatStore.isControl(message.text())) {
            return;
        }
        try {
            JSONObject control = new JSONObject(message.text().substring(ChatStore.CONTROL.length()));
            String target = control.optString("id");
            if (target.isEmpty()) {
                return;
            }
            if ("edit".equals(control.optString("t"))) {
                String text = control.optString("text").trim();
                if (!text.isEmpty() && this.store.editText(currentOwner, message.from(), target, text)) {
                    markEdited(currentOwner, message.from() + "|" + target);
                }
            } else if ("del".equals(control.optString("t"))) {
                this.store.deleteMessage(currentOwner, message.from(), target);
            }
        } catch (JSONException ignored) {
        }
    }

    private void markEdited(String currentOwner, String key) {
        java.util.Set<String> edited = new java.util.HashSet<>(this.preferences.getStringSet("edited|" + currentOwner, java.util.Collections.emptySet()));
        if (edited.add(key)) {
            this.preferences.edit().putStringSet("edited|" + currentOwner, edited).apply();
        }
    }

    /** Отправить служебное сообщение собеседнику (идёт через обычную очередь, с шифрованием). */
    private void sendControl(String peer, JSONObject control) {
        this.store.queue(owner(), user(), peer, ChatStore.CONTROL + control, false);
        sync();
    }

    /** Выпадающее меню сообщения (долгое нажатие): ответить, копировать, перевести, изменить, выбрать, удалить, пожаловаться. */
    private void showMessageMenu(View anchor, final ChatStore.Message message) {
        final boolean mine = message.from().equals(user());
        final boolean voice = !message.audio().isEmpty();
        final boolean sent = message.status() == ChatStore.DELIVERED;
        List<Object[]> items = new ArrayList<>();
        if (mine && message.status() == 2) {
            items.add(new Object[]{"Повторить", R.drawable.ic_send, false});
        }
        if (!voice) {
            items.add(new Object[]{"Ответить", R.drawable.ic_repost, false});
            items.add(new Object[]{"Копировать", R.drawable.ic_archive, false});
            items.add(new Object[]{"Перевести", R.drawable.ic_search, false});
            if (mine) {
                items.add(new Object[]{"Изменить", R.drawable.ic_profile_edit, false});
            }
        }
        items.add(new Object[]{"Выбрать", R.drawable.ic_star, false});
        items.add(new Object[]{"Удалить", R.drawable.ic_delete, true});
        if (!mine && sent && onlineAccount()) {
            items.add(new Object[]{"Пожаловаться", R.drawable.ic_flag, true});
        }
        showDropdown(anchor, items, mine, label -> {
            String key = message.from() + "|" + message.id();
            switch (label) {
                case "Повторить":
                    this.store.retry(owner(), message);
                    sync();
                    refreshMessages();
                    break;
                case "Ответить":
                    replyTo(message);
                    break;
                case "Копировать":
                    copyText(messageBody(message.text()));
                    break;
                case "Перевести":
                    translateText(messageBody(message.text()));
                    break;
                case "Изменить":
                    editMessage(message);
                    break;
                case "Выбрать":
                    this.selectMode = true;
                    this.selected.clear();
                    toggleSelected(key);
                    break;
                case "Удалить":
                    java.util.List<ChatStore.Message> one = new ArrayList<>();
                    one.add(message);
                    confirmDeleteMessages(one);
                    break;
                default:
                    reportAbuse(message.from(), message.id(), message.text());
                    break;
            }
        });
    }

    /** Текст без строки-цитаты ответа. */
    private static String messageBody(String text) {
        int newline = text.indexOf('\n');
        return text.startsWith("> ") && newline > 2 ? text.substring(newline + 1) : text;
    }

    /** Общее выпадающее меню-карточка под элементом (как меню чата «⋯»). */
    private void showDropdown(View anchor, List<Object[]> items, boolean alignEnd, java.util.function.Consumer<String> onPick) {
        LinearLayout panel = column();
        panel.setPadding(0, dp(6.0f), 0, dp(6.0f));
        panel.setBackground(surface(containerHigh(), 18, surfaceOutline()));
        panel.setElevation(dp(8.0f));
        final android.widget.PopupWindow popup = new android.widget.PopupWindow(panel, dp(220.0f), -2, true);
        popup.setOutsideTouchable(true);
        popup.setElevation(dp(8.0f));
        popup.setBackgroundDrawable(new ColorDrawable(0));
        int danger = this.dark ? 0xFFFFB4AB : 0xFFBA1A1A;
        for (Object[] item : items) {
            final String label = (String) item[0];
            int color = (Boolean) item[2] ? danger : ink();
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(16.0f), 0, dp(16.0f), 0);
            row.setFocusable(true);
            row.setBackground(new RippleDrawable(ColorStateList.valueOf(this.dark ? 0x22FFFFFF : 0x1A000000), null, new ColorDrawable(0xFFFFFFFF)));
            ImageView icon = new ImageView(this);
            icon.setImageResource((Integer) item[1]);
            icon.setImageTintList(ColorStateList.valueOf(color));
            row.addView(icon, new LinearLayout.LayoutParams(dp(20.0f), dp(20.0f)));
            TextView title = text(label, 15, color, false);
            title.setPadding(dp(14.0f), 0, 0, 0);
            row.addView(title, new LinearLayout.LayoutParams(0, -2, 1.0f));
            row.setOnClickListener(v -> {
                popup.dismiss();
                onPick.accept(label);
            });
            panel.addView(row, new LinearLayout.LayoutParams(-1, dp(46.0f)));
        }
        popup.showAsDropDown(anchor, alignEnd ? anchor.getWidth() - dp(220.0f) : 0, dp(4.0f));
        panel.setPivotX(alignEnd ? dp(220.0f) : 0);
        panel.setPivotY(0);
        popIn(panel, 0.9f);
    }

    private void replyTo(ChatStore.Message message) {
        if (this.messageInput == null) {
            return;
        }
        String quote = messageBody(message.text()).replace('\n', ' ').trim();
        if (quote.length() > 80) {
            quote = quote.substring(0, 80) + "…";
        }
        String who = message.from().equals(user()) ? "Вы" : "@" + message.from();
        this.messageInput.setText("> " + who + ": " + quote + "\n");
        this.messageInput.setSelection(this.messageInput.getText().length());
        this.messageInput.requestFocus();
        android.view.inputmethod.InputMethodManager keyboard = (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (keyboard != null) {
            keyboard.showSoftInput(this.messageInput, 0);
        }
    }

    private void copyText(String value) {
        android.content.ClipboardManager clipboard = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("chatPuls", value));
            Toast.makeText(this, "Скопировано", Toast.LENGTH_SHORT).show();
        }
    }

    /** Перевод: системный переводчик (Google Переводчик и т. п.), иначе — сайт переводчика. */
    private void translateText(String value) {
        Intent intent = new Intent(Intent.ACTION_PROCESS_TEXT).setType("text/plain")
                .putExtra(Intent.EXTRA_PROCESS_TEXT, value).putExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true);
        if (Build.VERSION.SDK_INT >= 29) {
            Intent translate = new Intent(Intent.ACTION_TRANSLATE).putExtra(Intent.EXTRA_TEXT, value);
            if (translate.resolveActivity(getPackageManager()) != null) {
                startActivity(translate);
                return;
            }
        }
        try {
            startActivity(Intent.createChooser(intent, "Перевести"));
        } catch (ActivityNotFoundException e) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://translate.google.com/?sl=auto&tl=ru&text=" + Uri.encode(value))));
            } catch (ActivityNotFoundException ignored) {
                Toast.makeText(this, "Нет приложения-переводчика", Toast.LENGTH_SHORT).show();
            }
        }
    }

    /** Изменить своё сообщение: неотправленное правится на месте, отправленное — ещё и у собеседника. */
    private void editMessage(final ChatStore.Message message) {
        final Dialog sheet = new Dialog(this);
        sheet.requestWindowFeature(1);
        LinearLayout panel = column();
        panel.setPadding(dp(20.0f), dp(10.0f), dp(20.0f), dp(24.0f));
        panel.addView(text("Изменить сообщение", 20, ink(), true));
        final EditText input = field("Сообщение", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setSingleLine(false);
        input.setMaxLines(6);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(1800)});
        input.setText(message.text());
        input.setSelection(input.getText().length());
        panel.addView(input, new LinearLayout.LayoutParams(-1, -2));
        Button save = button("Сохранить", true);
        LinearLayout.LayoutParams saveParams = new LinearLayout.LayoutParams(-1, -2);
        saveParams.topMargin = dp(10.0f);
        panel.addView(save, saveParams);
        save.setOnClickListener(v -> {
            String value = input.getText().toString().trim();
            sheet.dismiss();
            if (value.isEmpty() || value.equals(message.text())) {
                return;
            }
            this.store.editText(owner(), message.from(), message.id(), value);
            if (message.status() == ChatStore.DELIVERED && onlineAccount()) {
                markEdited(owner(), message.from() + "|" + message.id());
                try {
                    sendControl(message.to(), new JSONObject().put("t", "edit").put("id", message.id()).put("text", value));
                } catch (JSONException ignored) {
                }
            }
            refreshMessages();
        });
        showSheet(sheet, panel);
    }

    /** Удалить: у меня (с этого телефона) или у всех (свои отправленные — служебным сообщением собеседнику). */
    private void confirmDeleteMessages(final List<ChatStore.Message> messages) {
        boolean everyone = onlineAccount() && !messages.isEmpty();
        for (ChatStore.Message m : messages) {
            if (!m.from().equals(user()) || m.status() != ChatStore.DELIVERED) {
                everyone = false;
            }
        }
        String title = messages.size() == 1 ? "Удалить сообщение?" : "Удалить " + messages.size() + " " + plural(messages.size(), "сообщение", "сообщения", "сообщений") + "?";
        String[] options = everyone ? new String[]{"Удалить у меня", "Удалить у всех"} : new String[]{"Удалить у меня"};
        final boolean canEveryone = everyone;
        actionSheet(title, options, (d, which) -> {
            String currentOwner = owner();
            for (ChatStore.Message m : messages) {
                if (canEveryone && which == 1) {
                    try {
                        sendControl(m.to(), new JSONObject().put("t", "del").put("id", m.id()));
                    } catch (JSONException ignored) {
                    }
                }
                this.store.deleteMessage(currentOwner, m.from(), m.id());
            }
            exitSelection();
            Toast.makeText(this, which == 1 ? "Удалено у всех" : "Удалено", Toast.LENGTH_SHORT).show();
        });
    }

    private void toggleSelected(String key) {
        if (!this.selected.remove(key)) {
            this.selected.add(key);
        }
        if (this.selected.isEmpty()) {
            exitSelection();
            return;
        }
        updateSelectionBar();
        refreshMessages();
    }

    private void exitSelection() {
        this.selectMode = false;
        this.selected.clear();
        updateSelectionBar();
        refreshMessages();
    }

    private List<ChatStore.Message> selectedMessages() {
        List<ChatStore.Message> result = new ArrayList<>();
        if (this.peer == null) {
            return result;
        }
        for (ChatStore.Message m : this.store.messages(owner(), user(), this.peer)) {
            if (this.selected.contains(m.from() + "|" + m.id())) {
                result.add(m);
            }
        }
        return result;
    }

    /** Полоса выбора над полем ввода: «Выбрано N» · Копировать · Удалить · ×. */
    private void buildSelectionBar() {
        this.selectionBar = new LinearLayout(this);
        this.selectionBar.setGravity(Gravity.CENTER_VERTICAL);
        this.selectionBar.setPadding(dp(14.0f), dp(6.0f), dp(8.0f), dp(6.0f));
        this.selectionBar.setBackground(surface(containerHigh(), 18, surfaceOutline()));
        this.selectionCount = text("Выбрано: 0", 15, ink(), true);
        this.selectionBar.addView(this.selectionCount, new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView copy = text("Копировать", 14, accent(), true);
        copy.setPadding(dp(10.0f), dp(8.0f), dp(10.0f), dp(8.0f));
        copy.setOnClickListener(v -> {
            StringBuilder all = new StringBuilder();
            for (ChatStore.Message m : selectedMessages()) {
                if (m.audio().isEmpty()) {
                    all.append(all.length() == 0 ? "" : "\n").append(messageBody(m.text()));
                }
            }
            copyText(all.toString());
            exitSelection();
        });
        this.selectionBar.addView(copy);
        TextView delete = text("Удалить", 14, this.dark ? 0xFFFFB4AB : 0xFFBA1A1A, true);
        delete.setPadding(dp(10.0f), dp(8.0f), dp(10.0f), dp(8.0f));
        delete.setOnClickListener(v -> confirmDeleteMessages(selectedMessages()));
        this.selectionBar.addView(delete);
        TextView close = text("", 14, ink(), true);
        iconOnly(close, R.drawable.ic_close, 20, ink());
        close.setOnClickListener(v -> exitSelection());
        this.selectionBar.addView(close, new LinearLayout.LayoutParams(dp(40.0f), dp(40.0f)));
        this.selectionBar.setVisibility(View.GONE);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(dp(12.0f), dp(4.0f), dp(12.0f), 0);
        this.compose.addView(this.selectionBar, 0, params);
    }

    private void updateSelectionBar() {
        if (this.selectionBar == null) {
            return;
        }
        this.selectionBar.setVisibility(this.selectMode ? View.VISIBLE : View.GONE);
        this.selectionCount.setText("Выбрано: " + this.selected.size());
    }

    /** Почему сообщение не отправлено (код ответа сервера, сохранённый в sync). */
    private String failReason(ChatStore.Message message) {
        int code = this.preferences.getInt("fail|" + owner() + "|" + message.id(), 0);
        switch (code) {
            case 404:
                return "Не доставлено: @" + message.to() + " нет на этом сервере";
            case 413:
                return "Не отправлено: слишком большое";
            case 400:
                return "Не отправлено: сервер отклонил";
            default:
                return "Не отправлено";
        }
    }

    private void messageActions(final ChatStore.Message message) {
        final String currentOwner = owner();
        if (this.preferences.getInt("fail|" + currentOwner + "|" + message.id(), 0) == 404) {
            showDialog(new SheetBuilder().setTitle("@" + message.to() + " не найден")
                    .setMessage("На сервере, к которому вы подключены, нет пользователя @" + message.to() + ". Аккаунты на разных серверах не видят друг друга: "
                            + "собеседник должен зарегистрироваться на вашем сервере (Настройки → Сервер → «Поделиться подключением») или вы — на его. Потом нажмите «Повторить».")
                    .setPositiveButton("Повторить", (d, w) -> {
                        this.store.retry(currentOwner, message);
                        sync();
                        refreshMessages();
                    })
                    .setNegativeButton("Удалить", (d, w) -> {
                        this.store.removeUnsent(currentOwner, message);
                        refreshMessages();
                    }).create());
            return;
        }
        actionSheet("Сообщение", new String[]{"Повторить", "Удалить"}, (ignored, which) -> {
            if (which == 0) {
                this.store.retry(currentOwner, message);
                sync();
            } else {
                this.store.removeUnsent(currentOwner, message);
            }
            refreshMessages();

        });
    }

    private SlidingTabs buildSettingsTabs(LinearLayout linearLayout) {
        final SlidingTabs tabs = new SlidingTabs(headerAccentPill());
        GradientDrawable track = new GradientDrawable();
        track.setColor(this.dark ? 0x26FFFFFF : 0x16000000);
        track.setCornerRadius(dp(28.0f));
        tabs.setBackground(track);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, -2);
        params.setMarginEnd(dp(6.0f));
        linearLayout.addView(tabs, params);
        LinearLayout row = new LinearLayout(this);
        row.setPadding(dp(3.0f), dp(3.0f), dp(3.0f), dp(3.0f));
        tabs.addView(row, new FrameLayout.LayoutParams(-2, -2));
        final TextView[] choices = this.settingsChoices;
        for (int i = 0; i < choices.length; i++) {
            final int tab = i;
            TextView choice = text(SETTINGS_ICONS[i], 22, ink(), true);
            choice.setGravity(Gravity.CENTER);
            choice.setContentDescription(SETTINGS_TABS[i]);
            choice.setTooltipText(SETTINGS_TABS[i]);
            choice.setFocusable(true);
            choice.setOnClickListener(v -> selectSectionTab(tab));
            choices[i] = choice;
            row.addView(choice, new LinearLayout.LayoutParams(dp(44.0f), dp(44.0f)));
        }
        row.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            if (right - left != oldRight - oldLeft) {
                tabs.moveTo(choices[this.settingsTab], false);
            }

        });
        return tabs;
    }







    private void renderSectionTabs() {
        // Вкладки настроек и клипов уже есть пилюлями над содержимым — в шапке их не дублируем.
        updateSectionTabs(this.settingsTabs, this.settingsChoices, false, this.settingsTab);
    }

    private void updateSectionTabs(SlidingTabs tabs, TextView[] choices, boolean visible, int selected) {
        boolean wasVisible = tabs.getVisibility() == View.VISIBLE;
        tabs.setVisibility(visible ? View.VISIBLE : View.GONE);
        if (visible) {
            int i = 0;
            while (i < choices.length) {
                choices[i].setSelected(i == selected);
                choices[i].setTextColor(i == selected ? onHeaderAccent() : headerInk());
                i++;
            }
            if (!wasVisible) {
                tabs.moveTo(choices[selected], false);
            }
        }
    }

    private void selectSectionTab(int tab) {
        if (this.settingsTab == tab) {
            return;
        }
        this.settingsTab = tab;
        this.settingsTabs.moveTo(this.settingsChoices[tab], true);
        render();
    }

    /** Настройки — одна страница с разделами вместо вкладок. */
    private void showSettings() {
        settingsSection("Приложение", R.drawable.ic_settings);
        showAppSettings();
        settingsSection("Подключение", R.drawable.ic_server); // аккаунт и сервер — один раздел
        showAccountSettings();
        showServerSettings();
    }

    private void settingsSection(String title, int icon) {
        TextView header = text(title, 14, accent(), true);
        Drawable drawable = getDrawable(icon).mutate();
        drawable.setTint(accent());
        drawable.setBounds(0, 0, dp(18.0f), dp(18.0f));
        header.setCompoundDrawablesRelative(drawable, null, null, null);
        header.setCompoundDrawablePadding(dp(8.0f));
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(4.0f), dp(this.content.getChildCount() == 0 ? 2.0f : 14.0f), 0, dp(8.0f));
        this.content.addView(header);
    }

    /** Менеджер тем: режим (светлая/тёмная) и палитры по группам: Основная · Палитры · AOS · Плоские цвета. */
    private void showThemeManager() {
        final Dialog sheet = new Dialog(this);
        sheet.requestWindowFeature(1);
        LinearLayout panel = column();
        panel.setPadding(dp(20.0f), dp(10.0f), dp(20.0f), dp(24.0f));
        panel.addView(text("Темы", 22, ink(), true));
        // Режим: две пилюли.
        LinearLayout modes = new LinearLayout(this);
        modes.setPadding(0, dp(12.0f), 0, dp(4.0f));
        String[] labels = {"Светлая", "Тёмная"};
        for (int i = 0; i < 2; i++) {
            final boolean wantDark = i == 1;
            boolean on = this.dark == wantDark;
            TextView mode = text(labels[i], 15, on ? onAccent() : ink(), true);
            mode.setGravity(Gravity.CENTER);
            mode.setBackground(on ? accentPill(20) : surface(container(), 20, surfaceOutline()));
            pop(mode, 0.94f);
            mode.setOnClickListener(v -> {
                if (this.dark != wantDark) {
                    sheet.dismiss();
                    this.preferences.edit().putBoolean("dark", wantDark).apply();
                    recreate();
                }
            });
            LinearLayout.LayoutParams modeParams = new LinearLayout.LayoutParams(0, dp(42.0f), 1.0f);
            if (i == 0) {
                modeParams.setMarginEnd(dp(8.0f));
            }
            modes.addView(mode, modeParams);
        }
        panel.addView(modes);
        java.util.ArrayList<Palette> all = new java.util.ArrayList<>(java.util.Arrays.asList(PALETTES));
        Palette live = aosLivePalette();
        if (live != null) {
            all.add(0, live); // «Как в AOS» — первой в группе AOS, только если лаунчер установлен
        }
        LinearLayout rows = column(); // тем много — список прокручивается
        for (int section = 0; section < GROUP_NAMES.length; section++) {
            TextView header = text(GROUP_NAMES[section], 13, muted(), true);
            header.setPadding(dp(2.0f), dp(14.0f), 0, dp(6.0f));
            rows.addView(header);
            for (final Palette p : all) {
                if (p.group != section) {
                    continue;
                }
                boolean on = p.key.equals(palette().key);
                LinearLayout row = new LinearLayout(this);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(14.0f), dp(10.0f), dp(14.0f), dp(10.0f));
                int[] tones = this.dark ? p.dark : p.light;
                row.setBackground(surface(tones[8], 16, on ? tones[0] : 0));
                // Превью палитры: акцент, заливка, контейнер, фон.
                int[] swatches = {tones[0], tones[2], tones[5], tones[6]};
                for (int swatch : swatches) {
                    View dot = new View(this);
                    GradientDrawable circle = new GradientDrawable();
                    circle.setShape(GradientDrawable.OVAL);
                    circle.setColor(swatch);
                    circle.setStroke(dp(1.0f), tones[10]);
                    dot.setBackground(circle);
                    LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(dp(22.0f), dp(22.0f));
                    dotParams.setMarginEnd(dp(-4.0f));
                    row.addView(dot, dotParams);
                }
                TextView name = text(p.name, 16, tones[11], true);
                name.setPadding(dp(16.0f), 0, 0, 0);
                row.addView(name, new LinearLayout.LayoutParams(0, -2, 1.0f));
                if (on) {
                    row.addView(text("выбрана", 12, tones[0], true));
                }
                pop(row, 0.97f);
                row.setOnClickListener(v -> {
                    if (!p.key.equals(palette().key)) {
                        sheet.dismiss();
                        this.preferences.edit().putString("palette", p.key).apply();
                        recreate();
                    }
                });
                LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, -2);
                rowParams.bottomMargin = dp(8.0f);
                rows.addView(row, rowParams);
            }
        }
        ScrollView list = new ScrollView(this);
        list.setVerticalScrollBarEnabled(false);
        list.addView(rows);
        panel.addView(list, new LinearLayout.LayoutParams(-1, Math.round(getResources().getDisplayMetrics().heightPixels * 0.6f)));
        showSheet(sheet, panel);
    }

    private void showAppSettings() {
        LinearLayout card = newCard();
        Switch pastelSwitch = new Switch(this);
        pastelSwitch.setText("Пастельные цвета");
        pastelSwitch.setTextColor(ink());
        pastelSwitch.setPadding(0, dp(12.0f), 0, dp(12.0f));
        pastelSwitch.setChecked(pastel());
        card.addView(pastelSwitch);
        pastelSwitch.setOnCheckedChangeListener((v, checked) -> {
            this.preferences.edit().putBoolean("pastel", checked).apply();
            recreate();
        });
        Switch bgNotify = new Switch(this);
        bgNotify.setText("Уведомления, когда chatPuls закрыт");
        bgNotify.setTextColor(ink());
        bgNotify.setPadding(0, dp(12.0f), 0, dp(12.0f));
        bgNotify.setChecked(this.preferences.getBoolean("bgNotify", true));
        card.addView(bgNotify);
        bgNotify.setOnCheckedChangeListener((v, checked) -> {
            this.preferences.edit().putBoolean("bgNotify", checked).apply();
            ChatWatchService.startIfWanted(this);
            if (checked && Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0) {
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 74);
            }
        });
        Button themes = button("Темы · " + palette().name, false);
        themes.setOnClickListener(v -> showThemeManager());
        LinearLayout.LayoutParams themesParams = new LinearLayout.LayoutParams(-1, -2);
        themesParams.bottomMargin = dp(8.0f);
        card.addView(themes, themesParams);
        this.updateText = text("", 14, muted(), false);
        this.updateText.setPadding(0, dp(8.0f), 0, dp(8.0f));
        card.addView(this.updateText);
        this.updateButton = button("Проверить обновления", false);
        card.addView(this.updateButton, new LinearLayout.LayoutParams(-1, -2));
        this.updateButton.setOnClickListener(v -> {
            if (this.updates.phase() == UpdateManager.Phase.READY) {
                requestInstall();
            } else {
                this.updates.check();
            }

        });
        refreshUpdateControls();
        // «Для разработчика»: тестовый контент — свёрнуто, чтобы не мешало.
        final LinearLayout dev = column();
        dev.setVisibility(this.devOpen ? View.VISIBLE : View.GONE);
        final TextView devToggle = text("Для разработчика", 14, muted(), true);
        devToggle.setPadding(dp(2.0f), dp(14.0f), 0, dp(6.0f));
        devToggle.setGravity(Gravity.CENTER_VERTICAL);
        final Drawable chevron = getDrawable(R.drawable.ic_arrow_down).mutate();
        chevron.setTint(muted());
        chevron.setBounds(0, 0, dp(18.0f), dp(18.0f));
        devToggle.setCompoundDrawablesRelative(null, null, chevron, null);
        devToggle.setCompoundDrawablePadding(dp(6.0f));
        devToggle.setOnClickListener(v -> {
            this.devOpen = !this.devOpen;
            dev.setVisibility(this.devOpen ? View.VISIBLE : View.GONE);
        });
        card.addView(devToggle);
        Switch demo = new Switch(this);
        demo.setText("Тестовый контент в Ленте");
        demo.setTextColor(ink());
        demo.setPadding(0, dp(12.0f), 0, dp(12.0f));
        demo.setChecked(demoFeed());
        dev.addView(demo);
        demo.setOnCheckedChangeListener((v, checked) -> this.preferences.edit().putBoolean("demoFeed", checked).apply());
        Button reset = button("Очистить и залить тестовый контент", false);
        reset.setOnClickListener(v -> confirmResetToDemo());
        LinearLayout.LayoutParams resetParams = new LinearLayout.LayoutParams(-1, -2);
        resetParams.bottomMargin = dp(8.0f);
        dev.addView(reset, resetParams);
        Button demoChats = button("Добавить тестовые переписки", false);
        demoChats.setOnClickListener(v -> {
            seedDemoChats(true);
            Toast.makeText(this, "Тестовые переписки добавлены в «Чаты»", Toast.LENGTH_SHORT).show();
        });
        LinearLayout.LayoutParams demoChatsParams = new LinearLayout.LayoutParams(-1, -2);
        demoChatsParams.bottomMargin = dp(8.0f);
        dev.addView(demoChats, demoChatsParams);
        card.addView(dev);
    }

    private boolean devOpen;

    private void showAccountSettings() {
        LinearLayout card = newCard();
        if (onlineAccount()) {
            card.addView(text("Аккаунт: " + user(), 16, ink(), true));
            TextView host = text(this.preferences.getString("server", ""), 13, muted(), false);
            host.setPadding(0, dp(6.0f), 0, dp(10.0f));
            card.addView(host);
            Button local = button("Выйти из аккаунта", false);
            card.addView(local);
            local.setOnClickListener(v -> {
                this.authenticationGeneration++;
                String session = serverSessionKey(this.preferences.getString("server", ""));
                this.preferences.edit().remove(session + "user").remove(session + "token").remove("token").remove("user").remove("server").apply();
                this.connectionStatus = "";
                this.peer = null;
                render();

            });
            return;
        }
        TextView hint = text("Войдите или создайте аккаунт на сервере chatPuls — чаты и звонки работают через мобильный интернет и Wi-Fi.", 14, muted(), false);
        hint.setPadding(0, dp(4.0f), 0, dp(8.0f));
        card.addView(hint);
        final EditText server = field("Адрес сервера", 17);
        String draft = this.preferences.getString("serverDraft", "");
        server.setText(draft.isEmpty() ? DEFAULT_SERVER : draft);
        server.setVisibility(View.GONE); // адрес общего сервера подставлен; сменить — в «Подключение» → «Изменить адрес сервера»
        card.addView(server);
        final EditText username = field("chatId", 524289);
        username.setFilters(new InputFilter[]{new InputFilter.LengthFilter(32)});
        card.addView(username);
        final EditText password = field("Пароль (минимум 10 символов)", 129);
        password.setFilters(new InputFilter[]{new InputFilter.LengthFilter(128)});
        card.addView(password);
        final Button login = button("Войти", true);
        final Button register = button("Создать аккаунт", false);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(8.0f);
        card.addView(login, p);
        LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(-1, -2);
        p2.topMargin = dp(8.0f);
        card.addView(register, p2);
        this.authStatus = text("", 14, muted(), false);
        this.authStatus.setPadding(0, dp(8.0f), 0, 0);
        this.authStatus.setAccessibilityLiveRegion(1);
        card.addView(this.authStatus);
        updateStatus();
        login.setOnClickListener(v -> authenticate(server, username, password, false, login, register));
        register.setOnClickListener(v -> authenticate(server, username, password, true, login, register));
    }

    /** Общий сервер chatPuls на VPS (Mirohost E-01): работает и через мобильный интернет, и через Wi-Fi. */
    static final String DEFAULT_SERVER = "https://78-27-240-25.sslip.io";

    /**
     * С 0.19.0 локальный сервер на телефоне выключен: все работают через общий сервер на VPS.
     * Один раз при запуске: сервер на телефоне останавливается, вход на локальный сервер сбрасывается
     * (сессия сохраняется под своим адресом), поле адреса заполняется общим сервером.
     */
    private void migrateToCloudServer() {
        SharedPreferences.Editor change = this.preferences.edit();
        if (this.preferences.getString("cloudServer", "").isEmpty()) {
            change.putString("cloudServer", DEFAULT_SERVER);
        }
        String draft = this.preferences.getString("serverDraft", "");
        if (draft.isEmpty() || !draft.startsWith("https://") || draft.contains("#")) {
            change.putString("serverDraft", DEFAULT_SERVER);
        }
        String current = this.preferences.getString("server", "");
        boolean localServer = !current.isEmpty() && (!current.startsWith("https://") || current.contains("#sha256=") || current.equals(this.preferences.getString("localServer", "")));
        if (localServer) {
            String session = serverSessionKey(current);
            change.putString(session + "user", this.preferences.getString("user", "")).putString(session + "token", this.preferences.getString("token", ""))
                    .remove("server").remove("user").remove("token");
        }
        change.apply();
        if (PhoneHost.wanted(this) || this.phoneHost.phase() == PhoneHost.Phase.RUNNING) {
            this.phoneHost.stop();
        }
    }

    private void showServerSettings() {
        String active;
        final String cloud = this.preferences.getString("cloudServer", "");
        final String local = this.preferences.getString("localServer", "");
        String current = this.preferences.getString("server", "");
        LinearLayout overview = newCard();
        overview.addView(text("Текущее подключение", 19, ink(), true));
        if (current.isEmpty()) {
            active = "Не подключено — войдите или создайте аккаунт";
        } else if (current.equals(cloud)) {
            active = "Сервер chatPuls · " + cloud.replace("https://", "");
        } else {
            active = (current.equals(local) || current.equals(this.phoneHost.localUrl()) || current.contains("#sha256=")) ? "Локальный сервер" : "Свой сервер";
        }
        overview.addView(text(active, 15, muted(), false));
        LinearLayout cloudCard = newCard();
        cloudCard.addView(text("Сервер chatPuls", 19, ink(), true));
        cloudCard.addView(text(cloud.isEmpty() ? "Укажите HTTPS-адрес своего сервера (VPS)." : cloud, 14, muted(), false));
        Button cloudConnect = button(cloud.isEmpty() ? "Указать сервер" : "Подключиться к этому серверу", false);
        cloudCard.addView(cloudConnect, new LinearLayout.LayoutParams(-1, -2));
        cloudConnect.setOnClickListener(v -> {
            if (!cloud.isEmpty()) {
                selectServer(cloud);
            } else {
                editServerAddress(true);
            }

        });
        if (!cloud.isEmpty()) {
            Button edit = button("Изменить адрес сервера", false);
            cloudCard.addView(edit, new LinearLayout.LayoutParams(-1, -2));
            edit.setOnClickListener(v -> editServerAddress(true));
        }
        // Локальный сервер и сервер на телефоне выключены с 0.19.0 (всё через общий сервер на VPS).
    }

    private void editServerAddress(final boolean cloud) {
        final String key = cloud ? "cloudServer" : "localServer";
        final EditText input = field(cloud ? "HTTPS-адрес" : "Ссылка подключения", 17);
        input.setText(this.preferences.getString(key, ""));
        LinearLayout form = column();
        form.setPadding(dp(20.0f), dp(8.0f), dp(20.0f), 0);
        form.addView(input);
        final Sheet dialog = new SheetBuilder().setTitle(cloud ? "Сервер chatPuls" : "Локальный сервер").setView(form).setNegativeButton("Отмена", (DialogInterface.OnClickListener) null).setPositiveButton("Подключиться", (DialogInterface.OnClickListener) null).create();
        dialog.setOnShowListener(ignored -> dialog.getButton(-1).setOnClickListener(v -> {
            try {
                String address = PulseApi.normalizeUrl(input.getText().toString());
                if (cloud && (!address.startsWith("https://") || address.contains("#"))) {
                    throw new IllegalArgumentException("Expected public HTTPS URL");
                }
                this.preferences.edit().putString(key, address).apply();
                dialog.dismiss();
                selectServer(address);
            } catch (Exception e) {
                input.setError(cloud ? "Укажите HTTPS-адрес сервера chatPuls" : "Укажите полную ссылку подключения");
            }

        }));
        showDialog(dialog);
    }

    private String serverSessionKey(String address) {
        return "session." + address + ".";
    }

    private void selectServer(String address) {
        this.authenticationGeneration++;
        String current = this.preferences.getString("server", "");
        SharedPreferences.Editor change = this.preferences.edit().putString("serverDraft", address);
        if (!address.equals(current)) {
            if (onlineAccount()) {
                String oldSession = serverSessionKey(current);
                change.putString(oldSession + "user", user()).putString(oldSession + "token", this.preferences.getString("token", ""));
            }
            String session = serverSessionKey(address);
            String name = this.preferences.getString(session + "user", "");
            String token = this.preferences.getString(session + "token", "");
            if (name.isEmpty() || token.isEmpty()) {
                change.remove("server").remove("user").remove("token");
            } else {
                change.putString("server", address).putString("user", name).putString("token", token);
            }
        }
        change.apply();
        this.connectionStatus = "";
        this.peer = null;
        selectSectionTab(1);
        sync();
    }

    private void showPhoneHost() {
        LinearLayout card = newCard();
        card.addView(text("Сервер на этом телефоне", 19, ink(), true));
        TextView hint = text("Общий сервер для телефонов в одной сети Wi-Fi. Аккаунты и сообщения сервера хранятся здесь отдельно от локальных чатов.", 14, muted(), false);
        hint.setPadding(0, dp(8.0f), 0, dp(8.0f));
        card.addView(hint);
        this.hostText = text("", 13, muted(), false);
        this.hostText.setTextIsSelectable(true);
        card.addView(this.hostText);
        this.hostButton = button("Запустить сервер", false);
        card.addView(this.hostButton, new LinearLayout.LayoutParams(-1, -2));
        this.hostButton.setOnClickListener(v -> {
            if (this.phoneHost.phase() != PhoneHost.Phase.RUNNING) {
                if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != 0) {
                    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 74);
                }
                this.phoneHost.start();
                return;
            }
            this.phoneHost.stop();

        });
        this.useHostButton = button("Подключиться на этом телефоне", false);
        card.addView(this.useHostButton, new LinearLayout.LayoutParams(-1, -2));
        this.useHostButton.setOnClickListener(v -> {
            String address = this.phoneHost.localUrl();
            if (address.isEmpty()) {
                return;
            }
            this.preferences.edit().putString("localServer", address).apply();
            selectServer(address);

        });
        this.shareHostButton = button("Поделиться подключением", false);
        card.addView(this.shareHostButton, new LinearLayout.LayoutParams(-1, -2));
        this.shareHostButton.setOnClickListener(v -> {
            List<String> addresses = this.phoneHost.lanUrls();
            if (addresses.isEmpty()) {
                return;
            }
            final String[] options = (String[]) addresses.toArray(new String[0]);
            if (options.length == 1) {
                shareHost(options[0]);
            } else {
                actionSheet("Выберите адрес своей сети Wi-Fi", options, (dialog, which) -> shareHost(options[which]));
            }

        });
        Button findLan = button("Найти серверы в Wi-Fi", false);
        card.addView(findLan, new LinearLayout.LayoutParams(-1, -2));
        findLan.setOnClickListener(v -> discoverLanServers());
        Button adminKey = button("Ключ администратора", false);
        card.addView(adminKey, new LinearLayout.LayoutParams(-1, -2));
        adminKey.setOnClickListener(v -> showAdminKey());
        refreshHostControls();
    }

    /** Поиск серверов chatPuls в той же Wi-Fi сети (mDNS): нажал — подключился, без ссылки. */
    private void discoverLanServers() {
        final android.net.nsd.NsdManager nsd = (android.net.nsd.NsdManager) getSystemService(NSD_SERVICE);
        if (nsd == null) {
            Toast.makeText(this, "Поиск в сети недоступен на этом телефоне", Toast.LENGTH_SHORT).show();
            return;
        }
        final Dialog sheet = new Dialog(this);
        sheet.requestWindowFeature(1);
        LinearLayout panel = column();
        panel.setPadding(dp(20.0f), dp(10.0f), dp(20.0f), dp(24.0f));
        panel.addView(text("Серверы в вашей сети", 20, ink(), true));
        final TextView status = text("Ищем серверы chatPuls в этой Wi-Fi сети…", 13, muted(), false);
        status.setPadding(0, dp(4.0f), 0, dp(10.0f));
        panel.addView(status);
        final LinearLayout list = column();
        panel.addView(list, new LinearLayout.LayoutParams(-1, -2));
        final java.util.Set<String> seen = new java.util.HashSet<>();
        final java.util.ArrayDeque<android.net.nsd.NsdServiceInfo> queue = new java.util.ArrayDeque<>();
        final boolean[] resolving = {false};
        final boolean[] open = {true};
        final Runnable[] next = new Runnable[1];
        // Старый API умеет резолвить только по одному сервису за раз — идём очередью.
        next[0] = () -> {
            if (!open[0] || resolving[0] || queue.isEmpty()) {
                return;
            }
            resolving[0] = true;
            android.net.nsd.NsdServiceInfo found = queue.poll();
            try {
                nsd.resolveService(found, new android.net.nsd.NsdManager.ResolveListener() {
                    @Override
                    public void onResolveFailed(android.net.nsd.NsdServiceInfo serviceInfo, int errorCode) {
                        MainActivity.this.handler.post(() -> {
                            resolving[0] = false;
                            next[0].run();
                        });
                    }

                    @Override
                    public void onServiceResolved(android.net.nsd.NsdServiceInfo info) {
                        String host = info.getHost() == null ? "" : info.getHost().getHostAddress();
                        byte[] raw = info.getAttributes() == null ? null : info.getAttributes().get("fp");
                        String fp = raw == null ? "" : new String(raw, java.nio.charset.StandardCharsets.UTF_8);
                        final String url = host.isEmpty() || host.contains(":") || fp.isEmpty() ? null
                                : "https://" + host + ":" + info.getPort() + "#sha256=" + fp;
                        final String name = info.getServiceName();
                        MainActivity.this.handler.post(() -> {
                            resolving[0] = false;
                            if (open[0] && url != null && seen.add(url)) {
                                status.setText("Нажмите на сервер, чтобы подключиться, затем войдите или зарегистрируйтесь.");
                                LinearLayout row = column();
                                row.setPadding(dp(14.0f), dp(12.0f), dp(14.0f), dp(12.0f));
                                row.setBackground(new RippleDrawable(ColorStateList.valueOf(MainActivity.this.dark ? 0x22FFFFFF : 0x1A000000), card(), null));
                                row.addView(text(name, 16, ink(), true));
                                row.addView(text(url.substring(8, url.indexOf('#')), 12, muted(), false));
                                pop(row, 0.97f);
                                row.setOnClickListener(v -> {
                                    sheet.dismiss();
                                    selectServer(url);
                                    Toast.makeText(MainActivity.this, "Подключено к «" + name + "». Войдите или зарегистрируйтесь.", Toast.LENGTH_LONG).show();
                                });
                                LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, -2);
                                rowParams.bottomMargin = dp(8.0f);
                                list.addView(row, rowParams);
                            }
                            next[0].run();
                        });
                    }
                });
            } catch (RuntimeException e) {
                resolving[0] = false;
            }
        };
        final android.net.nsd.NsdManager.DiscoveryListener discovery = new android.net.nsd.NsdManager.DiscoveryListener() {
            @Override
            public void onStartDiscoveryFailed(String serviceType, int errorCode) {
                MainActivity.this.handler.post(() -> status.setText("Не удалось начать поиск. Проверьте Wi-Fi."));
            }

            @Override
            public void onStopDiscoveryFailed(String serviceType, int errorCode) {
            }

            @Override
            public void onDiscoveryStarted(String serviceType) {
            }

            @Override
            public void onDiscoveryStopped(String serviceType) {
            }

            @Override
            public void onServiceFound(android.net.nsd.NsdServiceInfo serviceInfo) {
                MainActivity.this.handler.post(() -> {
                    queue.add(serviceInfo);
                    next[0].run();
                });
            }

            @Override
            public void onServiceLost(android.net.nsd.NsdServiceInfo serviceInfo) {
            }
        };
        try {
            nsd.discoverServices(PhoneHost.NSD_TYPE, android.net.nsd.NsdManager.PROTOCOL_DNS_SD, discovery);
        } catch (RuntimeException e) {
            status.setText("Не удалось начать поиск. Проверьте Wi-Fi.");
        }
        this.handler.postDelayed(() -> {
            if (open[0] && seen.isEmpty()) {
                status.setText("Пока ничего не найдено. Проверьте, что на телефоне друга запущен сервер (Настройки → Сервер) и вы в одной Wi-Fi сети. Поиск продолжается…");
            }
        }, 8000);
        sheet.setOnDismissListener(d -> {
            open[0] = false;
            try {
                nsd.stopServiceDiscovery(discovery);
            } catch (RuntimeException ignored) {
            }
        });
        showSheet(sheet, panel);
    }

    private static final String[] REPORT_REASONS = {"Спам", "Оскорбления", "Мошенничество", "Неприемлемый контент", "Другое"};

    /** Жалоба модератору сервера: на пользователя или на конкретное сообщение. */
    private void reportAbuse(final String target, final String messageId, final String messageText) {
        final String base = this.preferences.getString("server", "");
        final String token = this.preferences.getString("token", "");
        actionSheet(messageId == null ? "Пожаловаться на " + target : "Пожаловаться на сообщение",
                REPORT_REASONS, (dialog, which) -> this.worker.execute(() -> {
                    String result;
                    try {
                        new PulseApi(base, token).report(target, messageId, REPORT_REASONS[which], messageText);
                        result = "Жалоба отправлена модератору";
                    } catch (PulseApi.ApiError e) {
                        result = e.code == 429 ? "Слишком много жалоб, подождите" : e.code == 404 ? "Сообщение уже удалено" : "Не удалось отправить жалобу";
                    } catch (Exception e) {
                        result = "Нет соединения с сервером";
                    }
                    final String message = result;
                    this.handler.post(() -> {
                        if (!isDestroyed()) {
                            Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                        }
                    });
                }));
    }

    /** Ключ для приложения LunaX Admin: адрес сервера + секретный ключ. */
    private void showAdminKey() {
        List<String> addresses = this.phoneHost.lanUrls();
        String address = addresses.isEmpty() ? this.phoneHost.localUrl() : addresses.get(0);
        final String key = PhoneServerStore.adminToken(this);
        final String share = "chatPuls Admin\n" + address + "\n" + key;
        TextView details = text("Откройте chatPuls Admin на телефоне модератора и вставьте эти данные. С ключом можно банить пользователей и удалять сообщения, поэтому не отправляйте его посторонним.\n\n"
                + (address.isEmpty() ? "Запустите сервер, чтобы появился адрес." : address) + "\n\n" + key, 13, ink(), false);
        details.setTextIsSelectable(true);
        details.setPadding(dp(22.0f), dp(8.0f), dp(22.0f), 0);
        showDialog(new SheetBuilder().setTitle("Ключ администратора").setView(details)
                .setPositiveButton("Поделиться", (dialog, which) -> {
                    try {
                        startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, share), "Ключ chatPuls Admin"));
                    } catch (ActivityNotFoundException e) {
                        Toast.makeText(this, "Скопируйте ключ из окна", Toast.LENGTH_LONG).show();
                    }
                })
                .setNeutralButton("Новый ключ", (dialog, which) -> showDialog(new SheetBuilder().setTitle("Сменить ключ?")
                        .setMessage("Старый ключ перестанет работать во всех копиях chatPuls Admin.")
                        .setNegativeButton("Отмена", null)
                        .setPositiveButton("Сменить", (d, w) -> {
                            PhoneServerStore.rotateAdminToken(this);
                            showAdminKey();
                        }).create()))
                .setNegativeButton("Закрыть", null).create());
    }

    private void shareHost(String address) {
        try {
            startActivity(Intent.createChooser(new Intent("android.intent.action.SEND").setType("text/plain").putExtra("android.intent.extra.TEXT", address), "Подключение к chatPuls"));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "Скопируйте адрес сервера из настроек", Toast.LENGTH_LONG).show();
        }
    }

    public void refreshHostControls() {
        String description;
        if (this.hostText == null) {
            return;
        }
        PhoneHost.Phase phase = this.phoneHost.phase();
        boolean running = phase == PhoneHost.Phase.RUNNING;
        if (running) {
            List<String> addresses = this.phoneHost.lanUrls();
            description = "Сервер включён · HTTPS · порт 8443\n" + (addresses.isEmpty() ? "Подключите Wi-Fi для других телефонов." : String.join("\n\n", addresses)) + "\n\nНа другом телефоне вставьте полную ссылку в настройки chatPuls. Для интернета нужен отдельный HTTPS-туннель. Сервер расходует заряд; Android может остановить его.";
        } else if (phase == PhoneHost.Phase.STARTING) {
            description = "Запускаем сервер…";
        } else if (phase == PhoneHost.Phase.STOPPING) {
            description = "Останавливаем сервер…";
        } else {
            description = phase == PhoneHost.Phase.ERROR ? "Сервер не прошёл проверку подключения. Проверьте порт 8443 и повторите запуск." : "Сервер выключен. Данные сохраняются после остановки.";
        }
        this.hostText.setText(description);
        this.hostButton.setText(running ? "Остановить сервер" : "Запустить сервер");
        this.hostButton.setEnabled((phase == PhoneHost.Phase.STARTING || phase == PhoneHost.Phase.STOPPING) ? false : true);
        this.useHostButton.setVisibility(running ? View.VISIBLE : View.GONE);
        this.shareHostButton.setVisibility(running ? View.VISIBLE : View.GONE);
        this.shareHostButton.setEnabled(running && !this.phoneHost.lanUrls().isEmpty());
    }

    private EditText field(String hint, int inputType) {
        EditText v = new EditText(this);
        v.setHint(hint);
        v.setTextColor(ink());
        v.setHintTextColor(muted());
        v.setSingleLine(true);
        v.setInputType(inputType);
        return v;
    }

    private void showDialog(Dialog dialog) {
        if (!(dialog instanceof Sheet) && dialog.getWindow() != null) {
            dialog.getWindow().setWindowAnimations(R.style.PulseDialogAnimation);
        }
        dialog.show();
    }

    /** Окно в стиле приложения — нижний лист. Заменяет AlertDialog: тот же набор методов билдера. */
    final class Sheet extends Dialog {
        private final LinearLayout panel;
        private final Button[] buttons = new Button[3]; // -1 позитивная, -2 отмена, -3 нейтральная

        Sheet(LinearLayout panel) {
            super(MainActivity.this);
            this.panel = panel;
            requestWindowFeature(1);
        }

        Button getButton(int which) {
            return which == DialogInterface.BUTTON_POSITIVE ? this.buttons[0] : which == DialogInterface.BUTTON_NEGATIVE ? this.buttons[1] : this.buttons[2];
        }

        private boolean prepared;

        @Override
        public void show() {
            if (this.prepared) {
                super.show(); // второй вход — из showSheet
                return;
            }
            this.prepared = true;
            showSheet(this, this.panel);
        }
    }

    final class SheetBuilder {
        private CharSequence title;
        private CharSequence message;
        private View view;
        private final CharSequence[] labels = new CharSequence[3];
        private final DialogInterface.OnClickListener[] listeners = new DialogInterface.OnClickListener[3];

        SheetBuilder setTitle(CharSequence title) {
            this.title = title;
            return this;
        }

        SheetBuilder setMessage(CharSequence message) {
            this.message = message;
            return this;
        }

        SheetBuilder setView(View view) {
            this.view = view;
            return this;
        }

        SheetBuilder setPositiveButton(CharSequence label, DialogInterface.OnClickListener listener) {
            this.labels[0] = label;
            this.listeners[0] = listener;
            return this;
        }

        SheetBuilder setNegativeButton(CharSequence label, DialogInterface.OnClickListener listener) {
            this.labels[1] = label;
            this.listeners[1] = listener;
            return this;
        }

        SheetBuilder setNeutralButton(CharSequence label, DialogInterface.OnClickListener listener) {
            this.labels[2] = label;
            this.listeners[2] = listener;
            return this;
        }

        Sheet create() {
            LinearLayout panel = column();
            panel.setPadding(dp(20.0f), dp(10.0f), dp(20.0f), dp(24.0f));
            final Sheet sheet = new Sheet(panel);
            if (this.title != null) {
                TextView heading = text(this.title.toString(), 20, ink(), true);
                heading.setPadding(0, 0, 0, dp(8.0f));
                panel.addView(heading);
            }
            if (this.message != null) {
                TextView body = text(this.message.toString(), 15, muted(), false);
                body.setPadding(0, 0, 0, dp(12.0f));
                panel.addView(body);
            }
            if (this.view != null) {
                if (this.view.getParent() instanceof ViewGroup) {
                    ((ViewGroup) this.view.getParent()).removeView(this.view);
                }
                this.view.setPadding(0, this.view.getPaddingTop(), 0, this.view.getPaddingBottom());
                panel.addView(this.view, new LinearLayout.LayoutParams(-1, -2));
            }
            int[] order = {0, 2, 1}; // главная, затем дополнительная, затем отмена
            int[] codes = {DialogInterface.BUTTON_POSITIVE, DialogInterface.BUTTON_NEGATIVE, DialogInterface.BUTTON_NEUTRAL};
            for (int index : order) {
                if (this.labels[index] == null) {
                    continue;
                }
                String label = this.labels[index].toString();
                boolean primary = index == 0;
                boolean danger = primary && (label.startsWith("Удалить") || label.startsWith("Убрать") || label.startsWith("Сменить"));
                Button button = button(label, primary);
                if (danger) {
                    button.setTextColor(0xFFFFFFFF);
                    button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), surface(this_dark() ? 0xFFB3261E : 0xFFBA1A1A, 24, 0), null));
                }
                final DialogInterface.OnClickListener listener = this.listeners[index];
                final int code = codes[index];
                button.setOnClickListener(v -> {
                    sheet.dismiss();
                    if (listener != null) {
                        listener.onClick(sheet, code);
                    }
                });
                sheet.buttons[index] = button;
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
                params.topMargin = dp(8.0f);
                panel.addView(button, params);
            }
            return sheet;
        }
    }

    private boolean this_dark() {
        return this.dark;
    }

    private void refreshUpdateControls() {
        String description;
        if (this.updateText == null || this.updateButton == null) {
            return;
        }
        UpdateManager.Phase phase = this.updates.phase();
        switch (phase) {
            case CHECKING:
                description = "Проверяем обновления…";
                break;
            case DOWNLOADING:
                description = "Скачиваем обновление…";
                break;
            case CURRENT:
                description = "Установлена последняя версия";
                break;
            case UNPUBLISHED:
                description = "Обновления ещё не опубликованы";
                break;
            case READY:
                description = "Версия " + this.updates.update().name() + " готова к установке";
                break;
            case ERROR:
                description = "Не удалось проверить или скачать обновление";
                break;
            default:
                description = "Обновления";
                break;
        }
        this.updateText.setText(description);
        this.updateButton.setText(phase == UpdateManager.Phase.READY ? "Установить обновление" : "Проверить обновления");
        this.updateButton.setEnabled((phase == UpdateManager.Phase.CHECKING || phase == UpdateManager.Phase.DOWNLOADING) ? false : true);
    }

    public void onUpdateChanged() {
        refreshUpdateControls();
        updateHeader();
        if (this.updates.takeOffer()) {
            Sheet dialog = new SheetBuilder().setTitle("Обновление готово").setMessage("Версия " + this.updates.update().name() + " скачана и проверена. Подтвердите установку в Android, затем откройте приложение снова.").setNegativeButton("Позже", (DialogInterface.OnClickListener) null).setPositiveButton("Установить", (ignored, which) -> requestInstall()).create();
            showDialog(dialog);
        }
    }

    private void requestInstall() {
        if (!getPackageManager().canRequestPackageInstalls()) {
            try {
                this.awaitingInstallPermission = true;
                startActivityForResult(new Intent("android.settings.MANAGE_UNKNOWN_APP_SOURCES", Uri.parse("package:" + getPackageName())), 41);
                return;
            } catch (ActivityNotFoundException | SecurityException e) {
                this.awaitingInstallPermission = false;
                Toast.makeText(this, "Не удалось открыть настройки установки", Toast.LENGTH_LONG).show();
                return;
            }
        }
        this.updates.verify(obj -> MainActivity.this.openInstaller((File) obj), () -> {
            if (isDestroyed()) {
                return;
            }
            Toast.makeText(this, "Не удалось проверить обновление", Toast.LENGTH_LONG).show();

        });
    }

    public void openInstaller(File file) {
        if (isDestroyed() || isFinishing()) {
            return;
        }
        try {
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".updates", file);
            startActivity(new Intent("android.intent.action.VIEW").setDataAndType(uri, "application/vnd.android.package-archive").addFlags(1));
        } catch (ActivityNotFoundException | IllegalArgumentException | SecurityException e) {
            Toast.makeText(this, "Не удалось открыть установщик", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 43) {
            if (resultCode == -1 && data != null && data.getData() != null && this.page == 1) {
                showPickedPhoneContact(data.getData());
                return;
            }
            return;
        }
        if (requestCode == POST_MEDIA_PICKER) {
            if (resultCode == -1 && data != null && data.getData() != null) {
                loadPendingMedia(data.getData());
            }
            return;
        }
        if (requestCode == STORY_PICKER) {
            if (resultCode == -1 && data != null && data.getData() != null) {
                saveStory(data.getData());
            }
            return;
        }
        if (requestCode == ALBUM_PICKER) {
            if (resultCode == -1 && data != null) {
                addAlbumPhotos(data);
            }
            return;
        }
        if (requestCode == 42) {
            String key2 = this.photoProfileKey;
            String field = this.photoField;
            this.photoProfileKey = null;
            this.photoField = "photo";
            if (resultCode == -1 && key2 != null && data != null && data.getData() != null) {
                saveImage(data.getData(), key2, field);
                return;
            }
            return;
        }
        if (requestCode == 41 && this.awaitingInstallPermission) {
            this.awaitingInstallPermission = false;
            if (getPackageManager().canRequestPackageInstalls()) {
                requestInstall();
            }
        }
    }

    private void showPickedPhoneContact(Uri uri) {
        try (Cursor contact = getContentResolver().query(uri, new String[]{"display_name", "data1"}, null, null, null)) {
            if (contact != null && contact.moveToFirst()) {
                String name = contact.getString(0);
                String phone = contact.getString(1);
                if (phone != null && !phone.trim().isEmpty()) {
                    newChat(name != null && !name.trim().isEmpty() ? name + "\n" + phone : phone);
                    return;
                }
            }
        } catch (IllegalArgumentException | SecurityException ignored) {
        }
        Toast.makeText(this, "Не удалось прочитать выбранный контакт", Toast.LENGTH_SHORT).show();
        newChat();
    }

    private void authenticate(EditText server, EditText username, EditText password, final boolean register, final Button login, final Button signup) {
        try {
            final String base = PulseApi.normalizeUrl(server.getText().toString());
            this.preferences.edit().putString("serverDraft", base).apply();
            final String name = username.getText().toString().trim().toLowerCase(Locale.ROOT);
            final String secret = password.getText().toString();
            if (!PhoneServerStore.validName(name)) {
                username.setError("chatId: 3–32 латинские буквы, цифры или _");
                return;
            }
            if (secret.length() < 10 || secret.length() > 128) {
                password.setError("Пароль: от 10 до 128 символов");
                return;
            }
            final int generation = this.authenticationGeneration + 1;
            this.authenticationGeneration = generation;
            login.setEnabled(false);
            signup.setEnabled(false);
            this.connectionStatus = "Подключение…";
            updateStatus();
            this.worker.execute(() -> {
                try {
                    JSONObject result = new PulseApi(base, null).request(register ? "/v1/register" : "/v1/login", new JSONObject().put("username", name).put("password", secret));
                    String returnedUser = result.getString("username");
                    final String token = result.getString("token");
                    if (!name.equals(returnedUser) || !token.matches("[a-f0-9]{64}")) {
                        throw new IllegalStateException("Некорректный ответ");
                    }
                    this.handler.post(() -> {
                        if (isFinishing() || isDestroyed() || generation != this.authenticationGeneration) {
                            return;
                        }
                        String session = serverSessionKey(base);
                        this.preferences.edit().putString("server", base).putString("user", name).putString("token", token).putString(session + "user", name).putString(session + "token", token).apply();
                        this.connectionStatus = "Подключено";
                        this.peer = null;
                        this.page = 0;
                        render();
                        sync();

                    });
                } catch (Exception error) {
                    this.handler.post(() -> {
                        if (isFinishing() || isDestroyed() || generation != this.authenticationGeneration) {
                            return;
                        }
                        login.setEnabled(true);
                        signup.setEnabled(true);
                        this.connectionStatus = authenticationError(error, register);
                        updateStatus();

                    });
                }

            });
        } catch (Exception e) {
            server.setError("Укажите HTTPS-адрес или полную ссылку подключения");
        }
    }

    private static String authenticationError(Exception error, boolean register) {
        if (error instanceof PulseApi.ApiError) {
            int code = ((PulseApi.ApiError) error).code;
            switch (code) {
                case 400:
                    return "Сервер отклонил chatId или пароль";
                case 401:
                    return register ? "Сервер отклонил регистрацию" : "Неверный chatId или пароль";
                case 404:
                    return "По этому адресу не найден API chatPuls";
                case 409:
                    return register ? "Этот chatId уже занят. Войдите или выберите другой" : "Конфликт при входе";
                case 403:
                    return "Аккаунт заблокирован модератором";
                case 429:
                    return "Слишком много попыток. Повторите через минуту";
                default:
                    return "Ошибка сервера (HTTP " + code + ")";
            }
        }
        if (error instanceof SSLException) {
            return "Ошибка HTTPS. Проверьте сертификат или скопируйте полную ссылку подключения";
        }
        if (error instanceof SocketTimeoutException) {
            return "Сервер не ответил вовремя";
        }
        if ((error instanceof JSONException) || (error instanceof IllegalStateException)) {
            return "Некорректный ответ API chatPuls";
        }
        return "Нет соединения. Проверьте адрес, порт и сеть";
    }

    private void updateStatus() {
        String str;
        this.status.setVisibility(this.peer != null ? View.VISIBLE : View.GONE);
        if (this.peer != null) {
            TextView textView = this.status;
            if (this.connectionStatus.isEmpty()) {
                str = onlineAccount() ? "Ожидание сети" : "Не вошли · Настройки → Подключение";
            } else {
                str = this.connectionStatus;
            }
            // «Подключено» — статус сервера, а не человека: в шапке чата показываем «личный чат», а ошибки связи — как есть.
            if ("Подключено".equals(str)) {
                str = "личный чат · шифрование";
            }
            textView.setText(str);
        }
        if (this.gateStatus != null) {
            this.gateStatus.setText(this.connectionStatus);
            this.gateStatus.setVisibility(this.connectionStatus.isEmpty() ? View.INVISIBLE : View.VISIBLE);
        }
        if (this.authStatus != null) {
            this.authStatus.setText(this.connectionStatus);
            this.authStatus.setVisibility(this.connectionStatus.isEmpty() ? View.GONE : View.VISIBLE);
        }
    }

    private TextView headerControl(String glyph) {
        TextView control = text(glyph, 24, headerInk(), true);
        control.setGravity(Gravity.CENTER);
        control.setBackground(headerRipple());
        control.setClickable(true);
        control.setFocusable(true);
        return control;
    }

    private ImageView addCallButton(LinearLayout row, int icon, final String label) {
        ImageView button = new ImageView(this);
        button.setImageResource(icon);
        button.setImageTintList(ColorStateList.valueOf(headerInk()));
        button.setPadding(dp(9.0f), dp(9.0f), dp(9.0f), dp(9.0f));
        button.setContentDescription(label);
        button.setTooltipText(label);
        button.setFocusable(true);
        button.setOnClickListener(v -> showCallUnavailable(label));
        row.addView(button, new LinearLayout.LayoutParams(dp(38.0f), dp(40.0f)));
        return button;
    }

    private void showCallUnavailable(String label) {
        showDialog(new SheetBuilder().setTitle(label).setMessage("Звонки пока недоступны.").setPositiveButton("Закрыть", (DialogInterface.OnClickListener) null).create());
    }

    private String sectionTitle() {
        switch (this.page) {
            case 1:
                return "Контакты";
            case 2:
                return "Настройки";
            case 4:
                return "Сообщества";
            case 5:
                return "Клипы";
            case 6:
                return this.friendsOpen ? "Друзья" : "Профиль";
            case 7:
                return "Звонки";
            default:
                return this.chatFilter == 2 ? "Архив" : "Чаты";
        }
    }

    private void updateHeader() {
        if (this.headerTitle == null || this.updates == null) {
            return;
        }
        // Шапка всегда: на разделах — узкая как в YouTube (значок, chatPuls, уведомления, поиск),
        // в чате — назад, имя, звонки; в поиске — панель поиска.
        boolean showHeader = this.peer != null || this.searchMode;
        this.headerBar.setVisibility(View.VISIBLE);
        if (this.menuFab != null) {
            this.menuFab.setVisibility(View.GONE);
        }
        renderSideRail(!showHeader);
        int top = dp(12.0f);
        if (this.content.getPaddingTop() != top) {
            this.content.setPadding(this.content.getPaddingLeft(), top, this.content.getPaddingRight(), this.content.getPaddingBottom());
        }
        boolean chatHeader = this.peer == null;
        boolean mainHeader = chatHeader && !this.searchMode;
        this.headerMenuButton.setVisibility(View.GONE); // бургер убран: всё его меню есть в «⋯» справа
        View headingRowView = (View) this.headerMenuButton.getParent();
        headingRowView.setPadding(dp(mainHeader ? 16.0f : 4.0f), headingRowView.getPaddingTop(), headingRowView.getPaddingRight(), headingRowView.getPaddingBottom());
        this.pulseBrand.setVisibility(mainHeader ? View.VISIBLE : View.GONE);
        if (this.brandText != null) {
            this.brandText.setText(sectionTitle()); // вместо лого — название раздела
        }
        this.headerTitle.setVisibility(this.peer != null ? View.VISIBLE : View.GONE);
        this.headerPeerAvatar.setVisibility(this.peer != null ? View.VISIBLE : View.GONE);
        if (this.peer != null) {
            FrameLayout peerPhoto = chatAvatar(this.peer);
            this.headerPeerAvatar.removeAllViews();
            this.headerPeerAvatar.addView(peerPhoto, new FrameLayout.LayoutParams(-1, -1));
            applyPeerProfile(this.peer, new ImageView(this), peerPhoto);
        }
        this.status.setVisibility(this.peer != null ? View.VISIBLE : View.GONE);
        this.notificationsButton.setVisibility(View.GONE); // уведомления — в бургере
        // Поиск во всех разделах — лупой в шапке перед «⋯» (плашки поиска на страницах нет, 0.18.10).
        this.searchButton.setVisibility(mainHeader && this.peer == null && !this.searchMode && (this.page == 0 || this.page == 4 || this.page == 6 || this.page == 7) ? View.VISIBLE : View.GONE);
        this.headerAvatar.setVisibility(View.GONE); // кружка профиля в шапке нет: профиль — в доке (0.18.2)
        this.pageMenuButton.setVisibility(mainHeader ? View.VISIBLE : View.GONE);
        if (mainHeader) {
            showProfilePhoto(this.headerAvatar, wallProfileKey(), initialOf(user()), 14, ink());
        }
        this.settingsButton.setVisibility(View.GONE); // настройки — в меню-бургере
        this.headerBack.setVisibility(this.peer != null ? View.VISIBLE : View.GONE);
        this.headerAction.setVisibility(View.GONE); // синхронизация идёт сама
        this.audioCallButton.setVisibility(this.peer != null ? View.VISIBLE : View.GONE);
        this.chatMenuButton.setVisibility(this.peer == null ? View.GONE : View.VISIBLE);
        if (this.peer != null) {
            setTitle(this.peer);
            this.headerTitle.setText(this.peer);
            this.headerBack.setContentDescription("Назад к чатам");
            this.headerBack.setOnClickListener(v -> {
                this.peer = null;
                this.page = 0;
                render();

            });
            this.headerAction.setText("↻");
            this.headerAction.setContentDescription("Обновить сообщения");
            this.headerAction.setEnabled(onlineAccount());
            this.headerAction.setAlpha(onlineAccount() ? 1.0f : 0.45f);
            this.headerAction.setOnClickListener(v -> sync());
            return;
        }
        if (this.page == 2) {
            setTitle("Настройки");
            return;
        }
        if (this.page == 4) {
            setTitle("Сообщества");
            return;
        }
        if (this.page == 7) {
            setTitle("Звонки");
            return;
        }
        if (this.page == 6) {
            setTitle("Фид");
        } else if (this.page == 1) {
            setTitle("Контакты");
        } else {
            setTitle("Чаты");
        }
    }

    public void sync() {
        if (!onlineAccount() || !this.syncing.compareAndSet(false, true)) {
            return;
        }
        final String currentOwner = owner();
        final String currentUser = user();
        final String token = this.preferences.getString("token", "");
        final String base = this.preferences.getString("server", "");
        this.worker.execute(() -> {
            String result = "Подключено";
            boolean changed = false;
            try {
                PulseApi api = new PulseApi(base, token);
                // Сквозное шифрование: свой публичный ключ — на сервер, сообщения — зашифрованы для собеседника.
                E2E crypto = new E2E(this, currentOwner);
                try {
                    crypto.ensureUploaded(api, base);
                    api.useCrypto(crypto, currentUser, base);
                } catch (PulseApi.ApiError e) {
                    if (e.code == 401 || e.code == 403) {
                        throw e;
                    }
                    // старый сервер без /v1/keys — работаем без шифрования
                } catch (Exception e) {
                    if (e instanceof java.io.IOException) {
                        throw e;
                    }
                }
                for (ChatStore.Message message : this.store.pending(currentOwner)) {
                    if (this.store.isBlocked(currentOwner, message.to())) {
                        continue;
                    }
                    try {
                        this.store.confirmPendingDelivery(currentOwner, currentUser, api.send(message));
                    } catch (PulseApi.ApiError e) {
                        if (e.code != 400 && e.code != 404 && e.code != 409 && e.code != 413) {
                            throw e;
                        }
                        this.store.markFailed(currentOwner, message);
                        // Запоминаем причину, чтобы показать её под сообщением.
                        this.preferences.edit().putInt("fail|" + currentOwner + "|" + message.id(), e.code).apply();
                        result = e.code == 404 ? "@" + message.to() + " нет на этом сервере" : "Есть неотправленные сообщения";
                    }
                    changed = true;
                }
                for (int batch = 0; batch < 20; batch++) {
                    long before = this.store.cursor(currentOwner);
                    long removedBefore = this.store.removedCursor(currentOwner);
                    PulseApi.Batch incoming = api.fetch(before, removedBefore);
                    if (!incoming.removed().isEmpty()) {
                        this.store.applyRemovals(currentOwner, incoming.removed(), incoming.removedCursor());
                        changed = true;
                    }
                    if (incoming.messages().isEmpty()) {
                        if (incoming.removed().isEmpty()) {
                            break;
                        }
                        continue;
                    }
                    for (ChatStore.Message message : incoming.messages()) {
                        applyControl(currentOwner, message);
                    }
                    this.store.received(currentOwner, currentUser, incoming.messages());
                    changed = true;
                    if (this.store.cursor(currentOwner) <= before) {
                        break;
                    }
                }
            } catch (PulseApi.ApiError e) {
                result = e.code == 401 ? "Войдите снова" : e.code == 403 ? "Аккаунт заблокирован модератором" : "Нет соединения с сервером";
            } catch (Exception e) {
                result = "Нет соединения с сервером";
            } finally {
                this.syncing.set(false);
            }
            final String finalResult = result;
            final boolean finalChanged = changed;
            this.handler.post(() -> applySyncResult(currentOwner, finalResult, finalChanged));

        });
    }

    /** Фоновая синхронизация: отправляет очередь и забирает новые сообщения. UI обновляется, только если что-то изменилось. */

    public void applySyncResult(String currentOwner, String finalResult, boolean changed) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        if (this.waitingForRefresh) {
            this.waitingForRefresh = false;
            if (currentOwner.equals(owner()) && (isMainPage() || this.peer != null)) {
                showPullRefreshHint("Подключено".equals(finalResult) ? "Обновлено" : finalResult, true);
            } else {
                this.pullRefreshHint.setVisibility(View.GONE);
            }
        }
        if (!currentOwner.equals(owner())) {
            return;
        }
        boolean statusChanged = !finalResult.equals(this.connectionStatus);
        this.connectionStatus = finalResult;
        updateStatus();
        // Раньше список перерисовывался каждые 6 секунд: сбрасывались свайпы и прыгала прокрутка.
        if (changed || statusChanged) {
            if (this.peer == null) {
                refreshChats();
                if (changed && !this.searchMode) {
                    renderSideRail(true); // обновить счётчик непрочитанных в доке
                }
            } else {
                refreshMessages();
            }
        }
    }
}
