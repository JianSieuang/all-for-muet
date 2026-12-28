package io.github.jiansieuang.muetcards;

import android.graphics.Typeface;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;

/** Finds type sizes at which a text fits its room, with no word broken in two. */
final class Fit {
    private static final int[] SIZES = {34, 30, 26, 22, 20, 18, 16, 15, 14, 13, 12, 11, 10, 9, 8};

    private static StaticLayout layout(String text, float px, int width, boolean bold) {
        TextPaint paint = new TextPaint(TextPaint.ANTI_ALIAS_FLAG);
        paint.setTextSize(px);
        paint.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        StaticLayout.Builder b = StaticLayout.Builder.obtain(text, 0, text.length(), paint, Math.max(1, width)).setAlignment(Layout.Alignment.ALIGN_NORMAL);
        // As a TextView does: Chinese comes from a taller font, and its lines take that font's height.
        if (android.os.Build.VERSION.SDK_INT >= 28) b.setUseLineSpacingFromFallbacks(true);
        return b.build();
    }

    /** All in dp, rounded up. */
    static int height(String text, int size, float density, int width, boolean bold) {
        return (int) Math.ceil(layout(text, size * density, (int) (width * density), bold).getHeight() / density);
    }

    static int width(String text, int size, float density) {
        return (int) Math.ceil(layout("", size * density, 1, true).getPaint().measureText(text) / density);
    }

    /** No word is cut in the middle. Phones' own fonts differ, so leave 4%. */
    private static boolean whole(String text, float px, float width, boolean bold) {
        TextPaint paint = layout("", px, 1, bold).getPaint();
        for (String part : text.split(" ")) if (!part.isEmpty() && part.charAt(0) < 0x2E80 && paint.measureText(part) > width * 0.96f) return false;
        return true;
    }

    /** The largest type size at which the text fits, all in dp. */
    static int size(String text, int most, int least, float density, int width, int height, boolean bold) {
        for (int size : SIZES) {
            if (size > most) continue;
            if (size <= least) break;
            if (whole(text, size * density, width * density, bold) && height(text, size, density, width, bold) <= height) return size;
        }
        return least;
    }

    private Fit() { }
}
