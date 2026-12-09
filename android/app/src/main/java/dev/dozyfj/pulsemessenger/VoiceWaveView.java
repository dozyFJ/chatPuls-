package dev.dozyfj.pulsemessenger;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** Живая волна громкости при записи голосового (как в Telegram): новые столбики появляются справа и уезжают влево. */
final class VoiceWaveView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bar = new RectF();
    private final float[] levels = new float[96];
    private int count;
    private float smooth;

    VoiceWaveView(Context context, int color) {
        super(context);
        this.paint.setColor(color);
    }

    /** level — 0..1 (нормированная громкость с микрофона). */
    void push(float level) {
        level = Math.max(0f, Math.min(1f, level));
        // Сглаживаем, чтобы волна «дышала», а не дёргалась.
        this.smooth = this.smooth * 0.35f + level * 0.65f;
        System.arraycopy(this.levels, 1, this.levels, 0, this.levels.length - 1);
        this.levels[this.levels.length - 1] = this.smooth;
        this.count = Math.min(this.levels.length, this.count + 1);
        invalidate();
    }

    void reset() {
        java.util.Arrays.fill(this.levels, 0f);
        this.count = 0;
        this.smooth = 0f;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float density = getResources().getDisplayMetrics().density;
        float width = 3f * density;
        float gap = 2.5f * density;
        float step = width + gap;
        float h = getHeight();
        float mid = h / 2f;
        float minH = 3f * density;
        int visible = (int) (getWidth() / step);
        float x = getWidth() - width;
        for (int i = this.levels.length - 1, n = 0; i >= 0 && n < visible; i--, n++, x -= step) {
            boolean empty = n >= this.count;
            float level = empty ? 0f : this.levels[i];
            float barH = Math.max(minH, level * (h - 2f * density));
            this.paint.setAlpha(empty ? 70 : 255);
            this.bar.set(x, mid - barH / 2f, x + width, mid + barH / 2f);
            canvas.drawRoundRect(this.bar, width / 2f, width / 2f, this.paint);
        }
    }
}
