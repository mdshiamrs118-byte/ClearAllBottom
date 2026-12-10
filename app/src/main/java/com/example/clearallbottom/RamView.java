package com.example.clearallbottom;

import android.app.ActivityManager;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import android.view.ViewOutlineProvider;

import java.io.BufferedReader;
import java.io.FileReader;

/** The RAM info shown on Recents (used / free / total, optionally swap), in one of several looks. */
public class RamView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final float d;
    private final ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
    private final RamLooks.Data data = new RamLooks.Data();
    private final boolean demo;
    private int opacity = Prefs.D_RAM_OPACITY;
    private int look = Prefs.D_RAM_LOOK;
    private boolean autoColor = Prefs.D_RAM_AUTO;
    private int fixedColor = Prefs.D_RAM_COLOR;
    private float[] size = {0f, 0f};

    public RamView(Context c) {
        this(c, false, Prefs.D_RAM_LOOK);
    }

    /** A view with made-up numbers, used for the look picker in the settings app. */
    public RamView(Context c, boolean demo, int demoLook) {
        super(c);
        this.demo = demo;
        this.look = demoLook;
        d = c.getResources().getDisplayMetrics().density;
        setClickable(false);
        setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(),
                        RamLooks.radius(look, d, v.getHeight()));
            }
        });
        applyElevation();
        refresh();
    }

    public void configure(int opacityPct, boolean swap, int lookId, boolean auto, int color) {
        opacity = Math.max(10, Math.min(100, opacityPct));
        boolean relayout = swap != data.swap || lookId != look;
        data.swap = swap;
        look = Math.max(0, Math.min(RamLooks.COUNT - 1, lookId));
        autoColor = auto;
        fixedColor = color;
        applyElevation();
        invalidateOutline();
        if (relayout) requestLayout();
        refresh();
    }

    private void applyElevation() {
        setElevation(RamLooks.flat(look) ? 0f : 10 * d);
    }

    public void refresh() {
        if (demo) {
            RamLooks.Data x = RamLooks.demo(data.swap, fixedColor, autoColor);
            copyFrom(x);
        } else {
            try {
                ActivityManager am =
                        (ActivityManager) getContext().getSystemService(Context.ACTIVITY_SERVICE);
                if (am != null) {
                    am.getMemoryInfo(mi);
                    data.total = mi.totalMem;
                    data.avail = mi.availMem;
                    data.used = Math.max(0, data.total - data.avail);
                }
            } catch (Throwable ignored) {
            }
            if (data.swap) readSwap();
            data.frac = data.total > 0 ? Math.min(1f, data.used / (float) data.total) : 0f;
            data.accent = autoColor ? RamLooks.autoColor(data.frac) : fixedColor;
        }
        invalidate();
    }

    private void copyFrom(RamLooks.Data x) {
        data.total = x.total;
        data.used = x.used;
        data.avail = x.avail;
        data.swapTotal = x.swapTotal;
        data.swapUsed = x.swapUsed;
        data.frac = x.frac;
        data.accent = x.accent;
    }

    private void readSwap() {
        long st = 0, sf = 0;
        try {
            BufferedReader br = new BufferedReader(new FileReader("/proc/meminfo"));
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith("SwapTotal:")) st = kb(line);
                else if (line.startsWith("SwapFree:")) sf = kb(line);
            }
            br.close();
        } catch (Throwable ignored) {
        }
        data.swapTotal = st;
        data.swapUsed = Math.max(0, st - sf);
    }

    private static long kb(String line) {
        String[] parts = line.trim().split("\\s+");
        try {
            return Long.parseLong(parts[1]) * 1024L;
        } catch (Exception e) {
            return 0L;
        }
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int sw = getResources().getDisplayMetrics().widthPixels;
        size = RamLooks.size(look, paint, d, sw, data);
        setMeasuredDimension(Math.round(size[0]), Math.round(size[1]));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        // values (and so text widths) change over time: re-measure if the size drifted
        int sw = getResources().getDisplayMetrics().widthPixels;
        float[] want = RamLooks.size(look, paint, d, sw, data);
        if (Math.abs(want[0] - getWidth()) > 1f || Math.abs(want[1] - getHeight()) > 1f) {
            post(new Runnable() {
                @Override
                public void run() {
                    requestLayout();
                }
            });
        }
        RamLooks.draw(canvas, paint, rect, look, d, getWidth(), getHeight(), opacity, data);
    }
}
