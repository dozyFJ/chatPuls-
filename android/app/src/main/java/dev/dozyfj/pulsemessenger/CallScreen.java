package dev.dozyfj.pulsemessenger;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.content.DialogInterface;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.SystemClock;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Locale;

final class CallScreen {
    private static final int BACKGROUND = 0xFF191A1C;
    private final Activity activity;
    private final LinearLayout controls;
    private final Dialog dialog;
    private final LinearLayout microphoneRow;
    private final LinearLayout screen;
    final TextView status;
    private TextView header;
    private RingPulse rings;
    private View avatarView;
    private Button endAction;
    private boolean connected;
    private android.widget.FrameLayout root;
    private View backdrop;
    private View halo;
    private View kindRow;
    private boolean video;
    private View topSpacer;
    private TextView titleView;
    private TextView idView;

    // Цвета текущей темы приложения (тёмные тона палитры): accent, onAccent, accentPill, primaryContainer, … containerHigh.
    // Задаёт MainActivity через useTheme(); по умолчанию — «Океан».
    private static int[] theme = {0xFF9CCAFF, 0xFF003258, 0xFFA9D1FF, 0xFF00497D, 0xFFCFE5FF, 0xFF2B4A66, 0xFF101418, 0xFF181C20, 0xFF1C2024, 0xFF262A2F};
    private static boolean pastel = true;

    static void useTheme(int[] darkTones, boolean pastelColors) {
        theme = darkTones;
        pastel = pastelColors;
    }

    private static final int ACCEPT = 0xFF27744C;

    /**
     * Экран звонка-заставка: фото собеседника размытым фоном на весь экран (или цветной градиент),
     * по центру большое круглое фото с пульсирующими кольцами, имя, @chatId и статус; снизу — кнопки.
     */
    CallScreen(Activity activity, String str, String str2, boolean z, Bitmap bitmap) {
        this.activity = activity;
        this.dialog = new Dialog(activity, android.R.style.Theme_Material_NoActionBar);
        String name = str.trim().isEmpty() ? "?" : str;
        int tint = theme[3]; // primaryContainer темы — фон и круг без фото
        android.widget.FrameLayout root = new android.widget.FrameLayout(activity);
        this.root = root;
        root.setBackgroundColor(BACKGROUND);
        // Фон: размытое фото (уменьшаем до ~32px и растягиваем + RenderEffect на Android 12+) или градиент цвета аватара.
        if (bitmap != null) {
            ImageView backdrop = new ImageView(activity);
            int w = Build.VERSION.SDK_INT >= 31 ? 32 : 12;
            int h = Math.max(1, Math.round((float) w * bitmap.getHeight() / Math.max(1, bitmap.getWidth())));
            Bitmap small = Bitmap.createScaledBitmap(bitmap, w, h, true);
            if (Build.VERSION.SDK_INT < 31) {
                // Без RenderEffect: крошечная копия, растянутая с фильтром, — мягкое пятно вместо «пикселей».
                small = Bitmap.createScaledBitmap(small, w * 12, h * 12, true);
            }
            backdrop.setImageBitmap(small);
            backdrop.setScaleType(ImageView.ScaleType.CENTER_CROP);
            if (Build.VERSION.SDK_INT >= 31) {
                backdrop.setRenderEffect(android.graphics.RenderEffect.createBlurEffect(dp(18), dp(18), android.graphics.Shader.TileMode.CLAMP));
            }
            root.addView(backdrop, new android.widget.FrameLayout.LayoutParams(-1, -1));
            this.backdrop = backdrop;
        } else {
            View backdrop = new View(activity);
            backdrop.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{tint, theme[6]}));
            root.addView(backdrop, new android.widget.FrameLayout.LayoutParams(-1, -1));
            this.backdrop = backdrop;
        }
        View shade = new View(activity);
        shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0x66000000, 0x99000000, 0xE6000000}));
        root.addView(shade, new android.widget.FrameLayout.LayoutParams(-1, -1));
        this.screen = new LinearLayout(activity);
        this.screen.setOrientation(LinearLayout.VERTICAL);
        this.screen.setGravity(Gravity.CENTER_HORIZONTAL);
        this.screen.setPadding(dp(22), dp(16), dp(22), dp(28));
        // Фон до самых краёв, а содержимое — внутри системных панелей.
        this.screen.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(dp(22), dp(16) + insets.getSystemWindowInsetTop(), dp(22), dp(28) + insets.getSystemWindowInsetBottom());
            return insets;
        });
        root.addView(this.screen, new android.widget.FrameLayout.LayoutParams(-1, -1));
        this.header = label("🔒 chatPuls · аудиозвонок", 14, 0xCCFFFFFF, true);
        this.screen.addView(this.header, new LinearLayout.LayoutParams(-1, -2));
        this.topSpacer = new View(activity);
        this.screen.addView(this.topSpacer, new LinearLayout.LayoutParams(1, 0, 0.55f));
        // Большое фото с пульсирующими кольцами.
        android.widget.FrameLayout halo = new android.widget.FrameLayout(activity);
        this.rings = new RingPulse(activity);
        halo.addView(this.rings, new android.widget.FrameLayout.LayoutParams(-1, -1));
        View avatar;
        GradientDrawable round = new GradientDrawable();
        round.setShape(GradientDrawable.OVAL);
        round.setColor(pastel ? theme[2] : theme[0]);
        round.setStroke(dp(3), theme[0]);
        if (bitmap == null) {
            avatar = label(name.substring(0, name.offsetByCodePoints(0, 1)).toUpperCase(Locale.ROOT), 56, theme[1], true);
        } else {
            ImageView photo = new ImageView(activity);
            photo.setImageBitmap(bitmap);
            photo.setScaleType(ImageView.ScaleType.CENTER_CROP);
            photo.setClipToOutline(true);
            avatar = photo;
        }
        avatar.setBackground(round);
        avatar.setImportantForAccessibility(2);
        this.avatarView = avatar;
        halo.addView(avatar, new android.widget.FrameLayout.LayoutParams(dp(148), dp(148), Gravity.CENTER));
        this.screen.addView(halo, new LinearLayout.LayoutParams(dp(250), dp(250)));
        this.halo = halo;
        TextView title = label(name, 30, -1, true);
        this.titleView = title;
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.topMargin = dp(4);
        this.screen.addView(title, titleParams);
        this.idView = label(name.equals("?") ? "—" : "@" + name, 15, 0xCCFFFFFF, false);
        this.screen.addView(this.idView, new LinearLayout.LayoutParams(-1, -2));
        this.status = label(str2, 16, 0xFFFFFFFF, true);
        this.status.setAccessibilityLiveRegion(1);
        this.status.setPadding(dp(16), dp(6), dp(16), dp(6));
        this.status.setBackground(shape(0x33FFFFFF, 18));
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(-2, -2);
        statusParams.topMargin = dp(14);
        this.screen.addView(this.status, statusParams);
        LinearLayout kind = new LinearLayout(activity);
        kind.setGravity(Gravity.CENTER);
        kind.addView(new PulseWave(activity), new LinearLayout.LayoutParams(dp(80), dp(32)));
        LinearLayout.LayoutParams kindParams = new LinearLayout.LayoutParams(-1, -2);
        kindParams.topMargin = dp(10);
        this.screen.addView(kind, kindParams);
        this.kindRow = kind;
        int min = Math.min(dp(430), activity.getResources().getDisplayMetrics().widthPixels - dp(44));
        this.microphoneRow = new LinearLayout(activity);
        this.microphoneRow.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams microphoneParams = new LinearLayout.LayoutParams(min, -2);
        microphoneParams.topMargin = dp(10);
        this.screen.addView(this.microphoneRow, microphoneParams);
        this.screen.addView(new View(activity), new LinearLayout.LayoutParams(1, 0, 1.0f));
        this.controls = new LinearLayout(activity);
        this.controls.setGravity(Gravity.CENTER);
        this.screen.addView(this.controls, new LinearLayout.LayoutParams(min, -2));
        this.dialog.setContentView(root);
        this.dialog.setCanceledOnTouchOutside(false);
    }

    /** Мягкие кольца, расходящиеся от фото (как «пульс» вызова). */
    private final class RingPulse extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        boolean calm;
        boolean stopped;

        RingPulse(Activity context) {
            super(context);
            setImportantForAccessibility(2);
            this.paint.setStyle(Paint.Style.STROKE);
            this.paint.setStrokeWidth(CallScreen.this.dp(2));
            this.paint.setColor(theme[0]); // кольца цвета акцента темы
        }

        @Override
        protected void onDraw(Canvas canvas) {
            boolean animated = ValueAnimator.areAnimatorsEnabled();
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float inner = CallScreen.this.dp(74);
            float outer = Math.min(cx, cy) - CallScreen.this.dp(2);
            long now = animated ? SystemClock.uptimeMillis() : 0;
            if (this.stopped) {
                return;
            }
            if (this.calm) {
                // На связи: одно мягкое «дышащее» кольцо вместо расходящихся волн вызова.
                float b = (float) (0.5 + 0.5 * Math.sin(now / 700.0));
                this.paint.setAlpha(Math.round(70 + 90 * b));
                canvas.drawCircle(cx, cy, inner + CallScreen.this.dp(6) + CallScreen.this.dp(4) * b, this.paint);
            } else {
                for (int i = 0; i < 3; i++) {
                    float t = ((now / 1800f) + i / 3f) % 1f;
                    this.paint.setAlpha(Math.round(150 * (1f - t)));
                    canvas.drawCircle(cx, cy, inner + (outer - inner) * t, this.paint);
                }
            }
            if (animated && isShown()) {
                postInvalidateDelayed(32L);
            }
        }
    }

    public int dp(int value) {
        return Math.round(value * this.activity.getResources().getDisplayMetrics().density);
    }

    private TextView label(String value, int size, int color, boolean bold) {
        TextView text = new TextView(this.activity);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        text.setGravity(Gravity.CENTER);
        if (bold) {
            text.setTypeface(Typeface.DEFAULT, 1);
        }
        return text;
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(color);
        background.setCornerRadius(dp(radius));
        return background;
    }

    /** Кнопка вызова — широкая пилюля с трубкой и текстом: «Отклонить»/«Отмена»/«Завершить» — красная, «Принять» — акцент темы. */
    Button action(String name, int color, Runnable run) {
        boolean accept = color == ACCEPT;
        int fill = accept ? (pastel ? theme[2] : theme[0]) : color;
        int ink = accept ? theme[1] : 0xFFFFFFFF;
        Button action = control(name, fill, run);
        action.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), shape(fill, 30), null));
        if (!accept) {
            this.endAction = action;
        }
        action.setTextColor(ink);
        action.setTextSize(16.0f);
        action.setTypeface(Typeface.DEFAULT, 1);
        android.graphics.drawable.Drawable icon = this.activity.getDrawable(accept ? R.drawable.ic_call_answer : R.drawable.ic_call_decline).mutate();
        icon.setTint(ink);
        icon.setBounds(0, 0, dp(24), dp(24));
        action.setTag(icon);
        action.setText(withIcon(icon, name)); // трубка рядом с текстом, вместе по центру
        action.setGravity(Gravity.CENTER);
        action.setPadding(dp(24), 0, dp(24), 0);
        action.setContentDescription(name);
        action.setElevation(dp(4));
        if (accept && ValueAnimator.areAnimatorsEnabled()) {
            // «Принять» мягко подпрыгивает, пока звонят.
            ValueAnimator bounce = ValueAnimator.ofFloat(0f, 1f);
            bounce.setDuration(1400L);
            bounce.setRepeatCount(ValueAnimator.INFINITE);
            bounce.addUpdateListener(a -> {
                float t = (float) a.getAnimatedValue();
                float k = t < 0.35f ? (float) Math.sin(t / 0.35f * Math.PI * 3) * (1f - t / 0.35f) : 0f;
                action.setTranslationY(-Math.abs(k) * dp(5));
            });
            action.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override
                public void onViewAttachedToWindow(View v) {
                    bounce.start();
                }

                @Override
                public void onViewDetachedFromWindow(View v) {
                    bounce.cancel();
                }
            });
        }
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(60), 1.0f);
        params.setMargins(dp(6), 0, dp(6), 0);
        this.controls.addView(action, params);
        return action;
    }

    /** Новый текст кнопки вызова (например, «Отмена» → «Завершить»). */
    void setLabel(Button action, String name) {
        action.setText(action.getTag() instanceof android.graphics.drawable.Drawable
                ? withIcon((android.graphics.drawable.Drawable) action.getTag(), name) : name);
        action.setContentDescription(name);
    }

    private CharSequence withIcon(android.graphics.drawable.Drawable icon, String name) {
        android.text.SpannableString text = new android.text.SpannableString("\u00A0  " + name);
        text.setSpan(new android.text.style.ImageSpan(icon, android.text.style.DynamicDrawableSpan.ALIGN_CENTER), 0, 1, 0);
        return text;
    }

    /** Собеседник ответил: кольца сменяются спокойным «дыханием», шапка и статус — «на связи». */
    void setConnected() {
        if (this.connected) {
            return;
        }
        this.connected = true;
        this.rings.calm = true;
        this.header.setText("🔒 chatPuls · на связи");
        this.status.setBackground(shape((theme[0] & 0x00FFFFFF) | 0x55000000, 18));
        this.avatarView.animate().scaleX(1.06f).scaleY(1.06f).setDuration(160).withEndAction(() ->
                this.avatarView.animate().scaleX(1f).scaleY(1f).setDuration(220).start()).start();
    }

    /**
     * Экран «звонок завершён»: кнопки уходят, фото тускнеет, статус — итог звонка (длительность, «отклонён»…);
     * через 1,6 с окно закрывается само. Тап — закрыть сразу.
     */
    void showEnded(String title, String detail) {
        if (!this.dialog.isShowing()) {
            this.dialog.dismiss();
            return;
        }
        this.rings.stopped = true;
        this.rings.invalidate();
        this.header.setText("🔒 chatPuls");
        this.microphoneRow.animate().alpha(0f).setDuration(180).start();
        this.controls.animate().alpha(0f).setDuration(180).start();
        this.microphoneRow.setEnabled(false);
        for (int i = 0; i < this.controls.getChildCount(); i++) {
            this.controls.getChildAt(i).setEnabled(false);
        }
        for (int i = 0; i < this.microphoneRow.getChildCount(); i++) {
            View column = this.microphoneRow.getChildAt(i);
            if (column instanceof LinearLayout && ((LinearLayout) column).getChildCount() > 0) {
                ((LinearLayout) column).getChildAt(0).setEnabled(false);
            }
        }
        this.avatarView.animate().alpha(0.55f).scaleX(0.94f).scaleY(0.94f).setDuration(260).start();
        this.status.setText(detail == null ? title : title + " · " + detail);
        this.status.setBackground(shape(0x33FFFFFF, 18));
        this.screen.setOnClickListener(v -> dismiss());
        this.screen.postDelayed(this::dismiss, 1600L);
    }

    private Button micButton;

    /** Круглая кнопка-инструмент с иконкой и подписью (микрофон, динамик, чат, свернуть, Bluetooth). */
    Button tool(int icon, String label, Runnable run) {
        LinearLayout column = new LinearLayout(this.activity);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER_HORIZONTAL);
        Button action = control("", theme[9], run);
        column.addView(action, new LinearLayout.LayoutParams(dp(58), dp(58)));
        TextView caption = label(label, 12, 0xCCFFFFFF, false);
        caption.setSingleLine(true);
        caption.setPadding(0, dp(6), 0, 0);
        column.addView(caption, new LinearLayout.LayoutParams(-2, -2));
        action.setTag(caption);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, 1.0f);
        this.microphoneRow.addView(column, params);
        setTool(action, false, icon, label);
        return action;
    }

    /** Состояние кнопки-инструмента: включённая — белый круг с тёмной иконкой. */
    void setTool(Button action, boolean on, int icon, String label) {
        android.graphics.drawable.Drawable drawable = this.activity.getDrawable(icon).mutate();
        drawable.setTint(on ? 0xFF1A1C1E : 0xFFFFFFFF);
        action.setForeground(new android.graphics.drawable.InsetDrawable(drawable, dp(17)));
        GradientDrawable round = new GradientDrawable();
        round.setShape(GradientDrawable.OVAL);
        round.setColor(on ? 0xFFFFFFFF : theme[9]);
        action.setBackground(round);
        action.setContentDescription(label);
        if (action.getTag() instanceof TextView) {
            ((TextView) action.getTag()).setText(label);
        }
    }

    Button microphone(Runnable run) {
        this.micButton = tool(R.drawable.ic_mic, "Микрофон", run);
        return this.micButton;
    }

    /** Микрофон выключен — перечёркнутая иконка на светлом круге. */
    void setMuted(boolean muted) {
        if (this.micButton != null) {
            setTool(this.micButton, muted, muted ? R.drawable.ic_mic_off : R.drawable.ic_mic, muted ? "Без звука" : "Микрофон");
        }
    }

    /** Свернуть экран звонка (звонок продолжается) и вернуть обратно. */
    void hide() {
        this.dialog.hide();
    }

    void reopen() {
        this.dialog.show();
    }

    boolean isShowing() {
        return this.dialog.isShowing();
    }

    static int accent() {
        return theme[0];
    }

    static int onAccent() {
        return theme[1];
    }

    private Button control(String name, int color, final Runnable run) {
        Button action = new Button(this.activity);
        action.setText(name);
        action.setTextColor(-1);
        action.setTextSize(14.0f);
        action.setAllCaps(false);
        action.setMinWidth(0);
        action.setMinimumWidth(0);
        action.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), shape(color, 24), null));
        action.setOnClickListener(view -> run.run());
        return action;
    }

    private final class PulseWave extends View {
        private final Paint paint;

        PulseWave(Activity context) {
            super(context);
            this.paint = new Paint(1);
            setImportantForAccessibility(2);
            this.paint.setColor(theme[0]);
            this.paint.setStrokeWidth(CallScreen.this.dp(3));
            this.paint.setStrokeCap(Paint.Cap.ROUND);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            boolean animated = ValueAnimator.areAnimatorsEnabled();
            double phase = animated ? SystemClock.uptimeMillis() / 230.0d : 1.0d;
            float center = getHeight() / 2.0f;
            float interval = Math.min(CallScreen.this.dp(8), getWidth() / 8.0f);
            for (int i = -3; i <= 3; i++) {
                float x = (getWidth() / 2.0f) + (i * interval);
                float halfHeight = CallScreen.this.dp(4) + ((float) (((Math.sin((i * 0.9d) + phase) * 0.5d) + 0.5d) * CallScreen.this.dp(10)));
                canvas.drawLine(x, center - halfHeight, x, center + halfHeight, this.paint);
            }
            if (animated && isShown()) {
                postInvalidateDelayed(55L);
            }
        }
    }

    /** Видеозвонок: WebView с видео собеседника — на весь экран под затемнением и кнопками. */
    void attachVideo(View web) {
        this.video = true;
        web.setBackgroundColor(0xFF000000);
        this.root.addView(web, 1, new android.widget.FrameLayout.LayoutParams(-1, -1));
        View shade = this.root.getChildAt(2); // затемнение: на видео — только сверху и снизу, под текстом и кнопками
        if (shade != null && shade != this.screen) {
            shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0x99000000, 0x00000000, 0x00000000, 0xB3000000}));
        }
        this.header.setText("🔒 chatPuls · видеозвонок");
    }

    /** Пошло видео собеседника: фото, кольца и волна прячутся, остаются шапка, статус и кнопки поверх видео. */
    void showVideo() {
        if (!this.video) {
            return;
        }
        if (this.backdrop != null) {
            this.backdrop.setVisibility(View.GONE);
        }
        // Лицо собеседника не закрываем: имя и статус — наверх, под шапку, мельче и с тенью; фото, кольца, @chatId и волна прячутся.
        this.halo.setVisibility(View.GONE);
        this.kindRow.setVisibility(View.GONE);
        this.idView.setVisibility(View.GONE);
        this.topSpacer.setLayoutParams(new LinearLayout.LayoutParams(1, dp(6)));
        this.titleView.setTextSize(20);
        this.titleView.setShadowLayer(dp(4), 0, dp(1), 0xCC000000);
        this.header.setShadowLayer(dp(4), 0, dp(1), 0xCC000000);
    }

    boolean isVideo() {
        return this.video;
    }

    void attachMedia(View web) {
        this.screen.addView(web, new LinearLayout.LayoutParams(1, 1));
    }

    void show(final Runnable onCancel) {
        this.dialog.setOnCancelListener(dialogInterface -> onCancel.run());
        this.dialog.show();
        Window window = this.dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(BACKGROUND));
            window.addFlags(0x80000080);
            window.setStatusBarColor(0);
            window.setNavigationBarColor(0);
            if (Build.VERSION.SDK_INT >= 30 && window.getInsetsController() != null) {
                window.setDecorFitsSystemWindows(false);
                window.getInsetsController().setSystemBarsAppearance(0, 24);
                window.getInsetsController().show(WindowInsets.Type.systemBars());
            } else {
                window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
            }
            window.setLayout(-1, -1);
            this.screen.requestApplyInsets();
        }
    }

    void dismiss() {
        this.dialog.dismiss();
    }
}
