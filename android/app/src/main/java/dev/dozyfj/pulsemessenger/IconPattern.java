package dev.dozyfj.pulsemessenger;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;

/**
 * Фон раздела: ровная сетка маленьких тематических иконок (как плитка-«baseplate»),
 * очень бледная, чтобы не мешать читать. Ряды сдвинуты на полшага, иконки слегка повёрнуты.
 */
final class IconPattern extends Drawable {
    private final Drawable[] icons;
    private final int step;
    private final int size;
    private int alpha;

    IconPattern(Context context, int[] iconIds, int color, int alpha) {
        float density = context.getResources().getDisplayMetrics().density;
        this.step = Math.round(64 * density);
        this.size = Math.round(22 * density);
        this.alpha = alpha;
        this.icons = new Drawable[iconIds.length];
        for (int i = 0; i < iconIds.length; i++) {
            Drawable icon = context.getDrawable(iconIds[i]).mutate();
            icon.setTint(color);
            icon.setAlpha(alpha);
            this.icons[i] = icon;
        }
    }

    @Override
    public void draw(Canvas canvas) {
        int width = getBounds().width();
        int height = getBounds().height();
        int row = 0;
        int index = 0;
        for (int y = this.step / 2; y < height + this.step; y += this.step, row++) {
            int shift = (row % 2 == 0) ? 0 : this.step / 2;
            for (int x = this.step / 2 - shift; x < width + this.step; x += this.step) {
                Drawable icon = this.icons[index % this.icons.length];
                index++;
                int save = canvas.save();
                canvas.translate(getBounds().left + x, getBounds().top + y);
                canvas.rotate(((row + index) % 3 - 1) * 14f);
                icon.setBounds(-this.size / 2, -this.size / 2, this.size / 2, this.size / 2);
                icon.draw(canvas);
                canvas.restoreToCount(save);
            }
        }
    }

    @Override
    public void setAlpha(int alpha) {
        this.alpha = alpha;
        for (Drawable icon : this.icons) {
            icon.setAlpha(alpha);
        }
        invalidateSelf();
    }

    @Override
    public void setColorFilter(ColorFilter filter) {
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
