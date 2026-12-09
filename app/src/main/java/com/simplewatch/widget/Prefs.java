package com.simplewatch.widget;

import android.content.Context;
import android.content.SharedPreferences;

/** Widget ki saari settings ek jagah. */
public class Prefs {

    public static final String NAME = "watch_prefs";

    public static final int[] COLORS = {
            0xFFFFFFFF, 0xFF2F6BFF, 0xFF22D3EE, 0xFF4ADE80,
            0xFFFBBF24, 0xFFF472B6, 0xFFEF4444, 0xFF111111
    };

    public static final int[] BACKGROUNDS = {
            R.drawable.bg_00, R.drawable.bg_01, R.drawable.bg_02, R.drawable.bg_03,
            R.drawable.bg_04, R.drawable.bg_05, R.drawable.bg_06, R.drawable.bg_07,
            R.drawable.bg_08, R.drawable.bg_09, R.drawable.bg_10
    };

    public int alphaStep = 0;          // 0..10  -> 0%..100% parda
    public int textColor = 0xFFFFFFFF;
    public int textSize = 46;          // sp
    public boolean mono = true;
    public boolean h24 = true;
    public boolean showSeconds = true;
    public boolean showDate = true;
    public String label = "SIMPLE WATCH";

    public static Prefs load(Context context) {
        SharedPreferences sp = context.getSharedPreferences(NAME, Context.MODE_PRIVATE);
        Prefs p = new Prefs();
        p.alphaStep = Math.max(0, Math.min(10, sp.getInt("alphaStep", 0)));
        p.textColor = sp.getInt("textColor", 0xFFFFFFFF);
        p.textSize = Math.max(20, Math.min(72, sp.getInt("textSize", 46)));
        p.mono = sp.getBoolean("mono", true);
        p.h24 = sp.getBoolean("h24", true);
        p.showSeconds = sp.getBoolean("showSeconds", true);
        p.showDate = sp.getBoolean("showDate", true);
        p.label = sp.getString("label", "SIMPLE WATCH");
        return p;
    }

    public void save(Context context) {
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE).edit()
                .putInt("alphaStep", alphaStep)
                .putInt("textColor", textColor)
                .putInt("textSize", textSize)
                .putBoolean("mono", mono)
                .putBoolean("h24", h24)
                .putBoolean("showSeconds", showSeconds)
                .putBoolean("showDate", showDate)
                .putString("label", label)
                .apply();
    }

    public static int bgRes(int step) {
        return BACKGROUNDS[Math.max(0, Math.min(BACKGROUNDS.length - 1, step))];
    }

    public int layoutRes() {
        return mono ? R.layout.widget_watch : R.layout.widget_watch_sans;
    }

    /** Label aur date ke liye halka (60% alpha) version. */
    public int softColor() {
        int alpha = (textColor >>> 24) & 0xFF;
        int soft = Math.max(80, (int) (alpha * 0.62f));
        return (textColor & 0x00FFFFFF) | (soft << 24);
    }
}
