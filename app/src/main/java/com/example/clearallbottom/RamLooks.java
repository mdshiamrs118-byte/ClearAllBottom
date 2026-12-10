package com.example.clearallbottom;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The different looks of the RAM info shown on Recents. Used by the launcher hook (through
 * RamView), the settings app and the preview, so all of them draw exactly the same thing.
 */
final class RamLooks {
    private RamLooks() {}

    static final String[] NAMES = {"Classic", "Pill", "Fill capsule", "Line", "Badge",
            "Text only", "Ring chip", "Ring card", "Segments", "Dual", "Terminal", "Arc gauge",
            "Split bar", "Dots"};
    static final String[] DESCS = {
            "The original glass card with used, free and total",
            "One slim line with a thin bar underneath",
            "Capsule that fills up as memory is used",
            "Tiny label and a hairline bar, no background",
            "Smallest: just RAM and the percentage",
            "Plain text, no background at all",
            "Small ring gauge and the used amount",
            "Ring with used, free and total beside it",
            "Ten blocks that light up",
            "Used and free side by side",
            "Monospace, like a terminal readout",
            "Half-circle gauge",
            "Used and free as one split bar",
            "Row of dots that fill up"};
    static final int COUNT = NAMES.length;
    static final int DEFAULT = 1;

    static final class Data {
        long total, used, avail, swapTotal, swapUsed;
        boolean swap;
        float frac;
        int accent = 0xFF3DDC97;
    }

    static Data demo(boolean swap, int fixedColor, boolean auto) {
        Data x = new Data();
        x.total = (long) (7.9 * 1073741824L);
        x.used = (long) (4.9 * 1073741824L);
        x.avail = x.total - x.used;
        x.swapTotal = 4L * 1073741824L;
        x.swapUsed = (long) (1.2 * 1073741824L);
        x.swap = swap;
        x.frac = 0.62f;
        x.accent = auto ? autoColor(x.frac) : fixedColor;
        return x;
    }

    static int autoColor(float frac) {
        return frac < 0.60f ? 0xFF3DDC97 : frac < 0.80f ? 0xFFFFB74D : 0xFFFF6B6B;
    }

    /** Looks with no background of their own (no card, no shadow). */
    static boolean flat(int look) {
        return look == 3 || look == 5;
    }

    // ------------------------------------------------------------------ text helpers
    private static final int WHITE = 0xFFFFFFFF;
    private static final int MUTED = 0xFFAEB4C0;
    private static final Typeface REG = Typeface.create("sans-serif", Typeface.NORMAL);
    private static final Typeface MED = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private static final Typeface BOLD = Typeface.create("sans-serif-medium", Typeface.BOLD);
    private static final Typeface MONO = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD);

    static String fmt(long bytes) {
        double gb = bytes / 1073741824.0;
        if (gb >= 1.0) return String.format(Locale.US, "%.1f GB", gb);
        return String.format(Locale.US, "%d MB", bytes / 1048576L);
    }

    private static String gb(long bytes) {
        return String.format(Locale.US, "%.1f", bytes / 1073741824.0);
    }

    private static String pct(Data x) {
        return Math.round(x.frac * 100f) + "%";
    }

    private static String swapStr(Data x) {
        return x.swapTotal > 0 ? "swap " + fmt(x.swapUsed) : "swap none";
    }

    private static final class Seg {
        String s;
        float size, gap, ls;
        int color;
        Typeface tf;
    }

    private static Seg seg(String s, float sizeSp, int color, Typeface tf, float gapDp, float ls) {
        Seg g = new Seg();
        g.s = s;
        g.size = sizeSp;
        g.color = color;
        g.tf = tf;
        g.gap = gapDp;
        g.ls = ls;
        return g;
    }

    private static void setup(Paint p, Seg g, float d) {
        p.setTypeface(g.tf);
        p.setTextSize(g.size * d);
        p.setLetterSpacing(g.ls);
        p.setTextAlign(Paint.Align.LEFT);
    }

    private static float rowWidth(Paint p, List<Seg> segs, float d) {
        float w = 0f;
        for (int i = 0; i < segs.size(); i++) {
            Seg g = segs.get(i);
            setup(p, g, d);
            w += p.measureText(g.s) + (i > 0 ? g.gap * d : 0f);
        }
        p.setLetterSpacing(0f);
        return w;
    }

    private static void drawRow(Canvas c, Paint p, List<Seg> segs, float x, float base, float d) {
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < segs.size(); i++) {
            Seg g = segs.get(i);
            setup(p, g, d);
            if (i > 0) x += g.gap * d;
            p.setColor(g.color);
            c.drawText(g.s, x, base, p);
            x += p.measureText(g.s);
        }
        p.setLetterSpacing(0f);
    }

    private static float textBase(Paint p, float h, float sizeSp, float d) {
        return h / 2f + sizeSp * d * 0.36f;
    }

    // ------------------------------------------------------------------ sizes
    /** @return {width, height} in px */
    static float[] size(int look, Paint p, float d, float screenW, Data x) {
        float w, h;
        switch (look) {
            case 0:
                w = Math.min(screenW - 32 * d, 340 * d);
                h = (x.swap ? 116 : 94) * d;
                break;
            case 1:
                w = rowWidth(p, pillSegs(x), d) + 28 * d;
                h = 30 * d;
                break;
            case 2:
                w = rowWidth(p, capsuleSegs(x), d) + 28 * d;
                h = 30 * d;
                break;
            case 3:
                w = (x.swap ? 230 : 190) * d;
                h = 28 * d;
                break;
            case 4:
                w = rowWidth(p, badgeSegs(x), d) + 20 * d;
                h = 22 * d;
                break;
            case 5:
                w = rowWidth(p, textSegs(x), d) + 8 * d;
                h = 22 * d;
                break;
            case 6:
                w = rowWidth(p, chipSegs(x), d) + 8 * d + 20 * d + 8 * d + 14 * d;
                h = 34 * d;
                break;
            case 7:
                w = 164 * d;
                h = (x.swap ? 92 : 76) * d;
                break;
            case 8:
                w = 12 * d + rowWidth(p, listOf(seg("RAM", 10.5f, MUTED, MED, 0, 0.12f)), d)
                        + 8 * d + (10 * 5 + 9 * 2.5f) * d + 8 * d
                        + rowWidth(p, segTail(x), d) + 12 * d;
                h = 28 * d;
                break;
            case 9:
                w = (24 + (x.swap ? 3 : 2) * 72) * d;
                h = 44 * d;
                break;
            case 10:
                w = 12 * d + rowWidth(p, listOf(seg("RAM", 11, 0xFFFFFFFF, MONO, 0, 0)), d)
                        + 8 * d + (10 * 6 + 9 * 1.5f) * d + 8 * d
                        + rowWidth(p, termTail(x), d) + 12 * d;
                h = 28 * d;
                break;
            case 11:
                w = 132 * d;
                h = (x.swap ? 92 : 80) * d;
                break;
            case 12:
                w = 214 * d;
                h = (x.swap ? 62 : 48) * d;
                break;
            default:
                w = 12 * d + rowWidth(p, listOf(seg("RAM", 10.5f, MUTED, MED, 0, 0.12f)), d)
                        + 8 * d + (12 * 5.2f + 11 * 3.4f) * d + 8 * d
                        + rowWidth(p, listOf(seg(pct(x), 12, x.accent, BOLD, 0, 0)), d) + 12 * d;
                h = 26 * d;
                break;
        }
        p.setTypeface(Typeface.DEFAULT);
        return new float[]{w, h};
    }

    static float radius(int look, float d, float h) {
        switch (look) {
            case 0: return 22 * d;
            case 7: return 20 * d;
            case 9: return 16 * d;
            case 11: return 20 * d;
            case 12: return 16 * d;
            case 10: return 8 * d;
            default: return h / 2f;
        }
    }

    private static List<Seg> listOf(Seg s) {
        List<Seg> l = new ArrayList<>();
        l.add(s);
        return l;
    }

    private static List<Seg> pillSegs(Data x) {
        List<Seg> l = new ArrayList<>();
        l.add(seg("RAM", 10.5f, MUTED, MED, 0, 0.12f));
        l.add(seg(gb(x.used) + " / " + fmt(x.total), 12, WHITE, MED, 7, 0));
        l.add(seg(pct(x), 12, x.accent, BOLD, 8, 0));
        if (x.swap) l.add(seg(swapStr(x), 11, MUTED, REG, 8, 0));
        return l;
    }

    private static List<Seg> capsuleSegs(Data x) {
        List<Seg> l = new ArrayList<>();
        l.add(seg("RAM", 10.5f, 0xFFD0D4DC, MED, 0, 0.12f));
        l.add(seg(pct(x), 12.5f, WHITE, BOLD, 7, 0));
        l.add(seg(fmt(x.used), 11, 0xFFD0D4DC, REG, 7, 0));
        if (x.swap) l.add(seg(swapStr(x), 11, 0xFFD0D4DC, REG, 7, 0));
        return l;
    }

    private static List<Seg> badgeSegs(Data x) {
        List<Seg> l = new ArrayList<>();
        l.add(seg("RAM", 9.5f, MUTED, MED, 0, 0.12f));
        l.add(seg(pct(x), 11, x.accent, BOLD, 5, 0));
        return l;
    }

    private static List<Seg> textSegs(Data x) {
        List<Seg> l = new ArrayList<>();
        l.add(seg("RAM", 10.5f, 0xCCFFFFFF, MED, 0, 0.12f));
        l.add(seg(gb(x.used) + " / " + fmt(x.total), 12, WHITE, MED, 6, 0));
        if (x.swap) l.add(seg(swapStr(x), 11, 0xCCFFFFFF, REG, 6, 0));
        return l;
    }

    private static List<Seg> chipSegs(Data x) {
        List<Seg> l = new ArrayList<>();
        l.add(seg(pct(x), 12, x.accent, BOLD, 0, 0));
        l.add(seg(fmt(x.used), 12, WHITE, MED, 7, 0));
        l.add(seg("used", 11, MUTED, REG, 4, 0));
        if (x.swap) l.add(seg(swapStr(x), 11, MUTED, REG, 7, 0));
        return l;
    }

    private static List<Seg> segTail(Data x) {
        List<Seg> l = new ArrayList<>();
        l.add(seg(pct(x), 12, x.accent, BOLD, 0, 0));
        if (x.swap) l.add(seg(swapStr(x), 11, MUTED, REG, 7, 0));
        return l;
    }

    private static List<Seg> termTail(Data x) {
        List<Seg> l = new ArrayList<>();
        l.add(seg(pct(x), 11, x.accent, MONO, 0, 0));
        l.add(seg(gb(x.used) + "G", 11, 0xFFB8C4BA, MONO, 6, 0));
        if (x.swap) l.add(seg("sw " + gb(x.swapUsed) + "G", 11, 0xFF8A968C, MONO, 6, 0));
        return l;
    }

    // ------------------------------------------------------------------ drawing
    private static void background(Canvas c, Paint p, RectF r, float w, float h, float rad,
                                   int opacity, float d, int fill) {
        int a = Math.max(10, Math.min(100, opacity)) * 255 / 100;
        p.setStyle(Paint.Style.FILL);
        p.setColor((fill & 0x00FFFFFF) | (a << 24));
        r.set(0, 0, w, h);
        c.drawRoundRect(r, rad, rad, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(d);
        p.setColor(0x22FFFFFF);
        r.set(d / 2, d / 2, w - d / 2, h - d / 2);
        c.drawRoundRect(r, rad, rad, p);
        p.setStyle(Paint.Style.FILL);
    }

    private static void ring(Canvas c, Paint p, RectF r, float cx, float cy, float rad,
                             float stroke, float frac, int accent) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(stroke);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(0x2EFFFFFF);
        r.set(cx - rad, cy - rad, cx + rad, cy + rad);
        c.drawArc(r, 0, 360, false, p);
        if (frac > 0f) {
            p.setColor(accent);
            c.drawArc(r, -90, 360f * frac, false, p);
        }
        p.setStrokeCap(Paint.Cap.BUTT);
        p.setStyle(Paint.Style.FILL);
    }

    private static void bar(Canvas c, Paint p, RectF r, float x, float y, float w, float h,
                            float frac, int accent) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x26FFFFFF);
        r.set(x, y, x + w, y + h);
        c.drawRoundRect(r, h / 2, h / 2, p);
        if (frac > 0f) {
            float fw = Math.max(h, w * frac);
            p.setColor(accent);
            r.set(x, y, x + fw, y + h);
            c.drawRoundRect(r, h / 2, h / 2, p);
        }
    }

    private static void cells(Canvas c, Paint p, RectF r, float x, float y, int n, float cw,
                              float cg, float ch, float frac, int accent) {
        int on = Math.round(frac * n);
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < n; i++) {
            p.setColor(i < on ? accent : 0x2EFFFFFF);
            float cx = x + i * (cw + cg);
            r.set(cx, y, cx + cw, y + ch);
            c.drawRoundRect(r, Math.min(cw, ch) * 0.3f, Math.min(cw, ch) * 0.3f, p);
        }
    }

    static void draw(Canvas c, Paint p, RectF r, int look, float d, float w, float h,
                     int opacity, Data x) {
        boolean flat = flat(look);
        int layer = -1;
        if (flat) {
            layer = c.saveLayerAlpha(0, 0, w, h, Math.max(10, Math.min(100, opacity)) * 255 / 100);
        }
        p.setShader(null);
        p.clearShadowLayer();
        p.setStyle(Paint.Style.FILL);
        float rad = radius(look, d, h);
        switch (look) {
            case 0:
                drawClassic(c, p, r, d, w, h, opacity, x);
                break;
            case 1: {
                background(c, p, r, w, h, rad, opacity, d, 0xFF1C1E25);
                List<Seg> s = pillSegs(x);
                drawRow(c, p, s, 14 * d, textBase(p, h - 2 * d, 12, d), d);
                // thin bar along the bottom edge, clipped to the pill
                c.save();
                Path clip = new Path();
                r.set(0, 0, w, h);
                clip.addRoundRect(r, rad, rad, Path.Direction.CW);
                c.clipPath(clip);
                p.setColor(0x22FFFFFF);
                c.drawRect(0, h - 2.5f * d, w, h, p);
                p.setColor(x.accent);
                c.drawRect(0, h - 2.5f * d, w * x.frac, h, p);
                c.restore();
                break;
            }
            case 2: {
                c.save();
                Path clip = new Path();
                r.set(0, 0, w, h);
                clip.addRoundRect(r, rad, rad, Path.Direction.CW);
                c.clipPath(clip);
                int a = Math.max(10, Math.min(100, opacity)) * 255 / 100;
                p.setColor(0x1C1E25 | (a << 24));
                c.drawRect(0, 0, w, h, p);
                p.setColor((x.accent & 0x00FFFFFF) | (0x99 << 24));
                c.drawRect(0, 0, w * x.frac, h, p);
                c.restore();
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(d);
                p.setColor(0x22FFFFFF);
                r.set(d / 2, d / 2, w - d / 2, h - d / 2);
                c.drawRoundRect(r, rad, rad, p);
                p.setStyle(Paint.Style.FILL);
                drawRow(c, p, capsuleSegs(x), 14 * d, textBase(p, h, 12, d), d);
                break;
            }
            case 3: {
                List<Seg> left = new ArrayList<>();
                left.add(seg("RAM", 10.5f, 0xCCFFFFFF, MED, 0, 0.12f));
                left.add(seg(pct(x), 11.5f, x.accent, BOLD, 6, 0));
                drawRow(c, p, left, 2 * d, 12 * d, d);
                String right = gb(x.used) + " / " + fmt(x.total) + (x.swap ? "  " + swapStr(x) : "");
                p.setTypeface(REG);
                p.setTextSize(10.5f * d);
                p.setTextAlign(Paint.Align.RIGHT);
                p.setColor(0xCCFFFFFF);
                c.drawText(right, w - 2 * d, 12 * d, p);
                p.setTextAlign(Paint.Align.LEFT);
                bar(c, p, r, 2 * d, 19 * d, w - 4 * d, 3 * d, x.frac, x.accent);
                break;
            }
            case 4: {
                p.setStyle(Paint.Style.FILL);
                p.setColor((x.accent & 0x00FFFFFF) | (0x30 << 24));
                int a = Math.max(10, Math.min(100, opacity)) * 255 / 100;
                background(c, p, r, w, h, rad, opacity, d, 0xFF1C1E25);
                p.setColor((x.accent & 0x00FFFFFF) | (0x26 << 24));
                r.set(0, 0, w, h);
                c.drawRoundRect(r, rad, rad, p);
                drawRow(c, p, badgeSegs(x), 10 * d, textBase(p, h, 11, d), d);
                break;
            }
            case 5: {
                p.setShadowLayer(3 * d, 0, d, 0xAA000000);
                drawRow(c, p, textSegs(x), 4 * d, textBase(p, h, 12, d), d);
                p.clearShadowLayer();
                break;
            }
            case 6: {
                background(c, p, r, w, h, rad, opacity, d, 0xFF1C1E25);
                ring(c, p, r, 8 * d + 10 * d, h / 2f, 8 * d, 3 * d, x.frac, x.accent);
                drawRow(c, p, chipSegs(x), 8 * d + 20 * d + 8 * d, textBase(p, h, 12, d), d);
                break;
            }
            case 7: {
                background(c, p, r, w, h, rad, opacity, d, 0xFF1C1E25);
                float rr = 22 * d;
                ring(c, p, r, 14 * d + rr, h / 2f, rr - 2 * d, 4 * d, x.frac, x.accent);
                p.setTypeface(BOLD);
                p.setTextSize(13 * d);
                p.setTextAlign(Paint.Align.CENTER);
                p.setColor(WHITE);
                c.drawText(pct(x), 14 * d + rr, h / 2f + 4.6f * d, p);
                String[] labs = {"Used", "Free", "Total", "Swap"};
                String[] vals = {fmt(x.used), fmt(x.avail), fmt(x.total),
                        x.swapTotal > 0 ? fmt(x.swapUsed) : "none"};
                int rows = x.swap ? 4 : 3;
                float gap = 17 * d;
                float y0 = h / 2f - (rows - 1) * gap / 2f + 4 * d;
                float lx = 14 * d + 2 * rr + 14 * d;
                for (int i = 0; i < rows; i++) {
                    p.setTextAlign(Paint.Align.LEFT);
                    p.setTypeface(REG);
                    p.setTextSize(10.5f * d);
                    p.setColor(MUTED);
                    c.drawText(labs[i], lx, y0 + i * gap, p);
                    p.setTextAlign(Paint.Align.RIGHT);
                    p.setTypeface(MED);
                    p.setTextSize(11.5f * d);
                    p.setColor(i == 0 ? x.accent : WHITE);
                    c.drawText(vals[i], w - 14 * d, y0 + i * gap, p);
                }
                p.setTextAlign(Paint.Align.LEFT);
                break;
            }
            case 8: {
                background(c, p, r, w, h, rad, opacity, d, 0xFF1C1E25);
                List<Seg> lab = listOf(seg("RAM", 10.5f, MUTED, MED, 0, 0.12f));
                float xx = 12 * d;
                drawRow(c, p, lab, xx, textBase(p, h, 12, d), d);
                xx += rowWidth(p, lab, d) + 8 * d;
                cells(c, p, r, xx, (h - 10 * d) / 2f, 10, 5 * d, 2.5f * d, 10 * d, x.frac, x.accent);
                xx += (10 * 5 + 9 * 2.5f) * d + 8 * d;
                drawRow(c, p, segTail(x), xx, textBase(p, h, 12, d), d);
                break;
            }
            case 9: {
                background(c, p, r, w, h, rad, opacity, d, 0xFF1C1E25);
                int cols = x.swap ? 3 : 2;
                String[] labs = {"USED", "FREE", "SWAP"};
                String[] vals = {fmt(x.used), fmt(x.avail),
                        x.swapTotal > 0 ? fmt(x.swapUsed) : "none"};
                for (int i = 0; i < cols; i++) {
                    float cx = 12 * d + i * 72 * d + 36 * d;
                    p.setTextAlign(Paint.Align.CENTER);
                    p.setTypeface(MED);
                    p.setTextSize(9 * d);
                    p.setLetterSpacing(0.14f);
                    p.setColor(MUTED);
                    c.drawText(labs[i], cx, 17 * d, p);
                    p.setLetterSpacing(0f);
                    p.setTypeface(BOLD);
                    p.setTextSize(13.5f * d);
                    p.setColor(i == 0 ? x.accent : WHITE);
                    c.drawText(vals[i], cx, 34 * d, p);
                    if (i > 0) {
                        p.setColor(0x22FFFFFF);
                        c.drawRect(12 * d + i * 72 * d - 0.5f * d, 10 * d,
                                12 * d + i * 72 * d + 0.5f * d, h - 10 * d, p);
                    }
                }
                p.setTextAlign(Paint.Align.LEFT);
                break;
            }
            case 10: {
                background(c, p, r, w, h, rad, opacity, d, 0xFF0B0F0C);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(d);
                p.setColor((x.accent & 0x00FFFFFF) | (0x66 << 24));
                r.set(d / 2, d / 2, w - d / 2, h - d / 2);
                c.drawRoundRect(r, rad, rad, p);
                p.setStyle(Paint.Style.FILL);
                List<Seg> lab = listOf(seg("RAM", 11, x.accent, MONO, 0, 0));
                float xx = 12 * d;
                drawRow(c, p, lab, xx, textBase(p, h, 11, d), d);
                xx += rowWidth(p, lab, d) + 8 * d;
                cells(c, p, r, xx, (h - 9 * d) / 2f, 10, 6 * d, 1.5f * d, 9 * d, x.frac, x.accent);
                xx += (10 * 6 + 9 * 1.5f) * d + 8 * d;
                drawRow(c, p, termTail(x), xx, textBase(p, h, 11, d), d);
                break;
            }
            case 11: {
                background(c, p, r, w, h, rad, opacity, d, 0xFF1C1E25);
                float cx = w / 2f, cy = 52 * d, rr = 40 * d;
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(7 * d);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setColor(0x2EFFFFFF);
                r.set(cx - rr, cy - rr, cx + rr, cy + rr);
                c.drawArc(r, 180, 180, false, p);
                if (x.frac > 0f) {
                    p.setColor(x.accent);
                    c.drawArc(r, 180, 180f * x.frac, false, p);
                }
                p.setStrokeCap(Paint.Cap.BUTT);
                p.setStyle(Paint.Style.FILL);
                p.setTextAlign(Paint.Align.CENTER);
                p.setTypeface(BOLD);
                p.setTextSize(18 * d);
                p.setColor(WHITE);
                c.drawText(pct(x), cx, cy - 4 * d, p);
                p.setTypeface(MED);
                p.setTextSize(9 * d);
                p.setLetterSpacing(0.14f);
                p.setColor(MUTED);
                c.drawText("RAM", cx, cy - 22 * d, p);
                p.setLetterSpacing(0f);
                p.setTypeface(REG);
                p.setTextSize(10.5f * d);
                c.drawText(gb(x.used) + " / " + fmt(x.total), cx, cy + 16 * d, p);
                if (x.swap) c.drawText(swapStr(x), cx, cy + 30 * d, p);
                p.setTextAlign(Paint.Align.LEFT);
                break;
            }
            case 12: {
                background(c, p, r, w, h, rad, opacity, d, 0xFF1C1E25);
                float pad = 14 * d, bw = w - 2 * pad, bh = 8 * d, by = 14 * d;
                p.setStyle(Paint.Style.FILL);
                r.set(pad, by, pad + bw, by + bh);
                p.setColor(0x6064B5F6);
                c.drawRoundRect(r, bh / 2, bh / 2, p);
                p.setColor(x.accent);
                r.set(pad, by, pad + Math.max(bh, bw * x.frac), by + bh);
                c.drawRoundRect(r, bh / 2, bh / 2, p);
                float ty = by + bh + 16 * d;
                p.setTextSize(11 * d);
                p.setTypeface(MED);
                p.setTextAlign(Paint.Align.LEFT);
                p.setColor(x.accent);
                c.drawCircle(pad + 3 * d, ty - 3.8f * d, 3 * d, p);
                p.setColor(WHITE);
                c.drawText("Used " + fmt(x.used), pad + 10 * d, ty, p);
                p.setTextAlign(Paint.Align.RIGHT);
                String free = "Free " + fmt(x.avail);
                c.drawText(free, w - pad, ty, p);
                float fw = p.measureText(free);
                p.setColor(0xFF64B5F6);
                c.drawCircle(w - pad - fw - 7 * d, ty - 3.8f * d, 3 * d, p);
                if (x.swap) {
                    p.setTextAlign(Paint.Align.CENTER);
                    p.setTypeface(REG);
                    p.setTextSize(10.5f * d);
                    p.setColor(MUTED);
                    c.drawText(swapStr(x), w / 2f, ty + 15 * d, p);
                }
                p.setTextAlign(Paint.Align.LEFT);
                break;
            }
            default: {
                background(c, p, r, w, h, rad, opacity, d, 0xFF1C1E25);
                List<Seg> lab = listOf(seg("RAM", 10.5f, MUTED, MED, 0, 0.12f));
                float xx = 12 * d;
                drawRow(c, p, lab, xx, textBase(p, h, 12, d), d);
                xx += rowWidth(p, lab, d) + 8 * d;
                int on = Math.round(x.frac * 12);
                p.setStyle(Paint.Style.FILL);
                for (int i = 0; i < 12; i++) {
                    p.setColor(i < on ? x.accent : 0x2EFFFFFF);
                    c.drawCircle(xx + 2.6f * d + i * 8.6f * d, h / 2f, 2.6f * d, p);
                }
                xx += (12 * 5.2f + 11 * 3.4f) * d + 8 * d;
                drawRow(c, p, listOf(seg(pct(x), 12, x.accent, BOLD, 0, 0)), xx,
                        textBase(p, h, 12, d), d);
                break;
            }
        }
        if (layer >= 0) c.restoreToCount(layer);
        p.setTypeface(Typeface.DEFAULT);
        p.setLetterSpacing(0f);
        p.setTextAlign(Paint.Align.LEFT);
        p.setStyle(Paint.Style.FILL);
        p.setShader(null);
    }

    /** The original card: title, percentage, bar and three stats. */
    private static void drawClassic(Canvas c, Paint p, RectF r, float d, float w, float h,
                                    int opacity, Data x) {
        float pad = 18 * d;
        int a = Math.max(10, Math.min(100, opacity)) * 255 / 100;
        r.set(0, 0, w, h);
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, 0, 0, h, (a << 24) | 0x30323C, (a << 24) | 0x18191F,
                Shader.TileMode.CLAMP));
        c.drawRoundRect(r, 22 * d, 22 * d, p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(d);
        p.setColor(0x33FFFFFF);
        r.set(d / 2, d / 2, w - d / 2, h - d / 2);
        c.drawRoundRect(r, 22 * d, 22 * d, p);

        p.setStyle(Paint.Style.FILL);
        p.setTypeface(MED);
        p.setTextAlign(Paint.Align.LEFT);
        p.setTextSize(12 * d);
        p.setLetterSpacing(0.14f);
        p.setColor(0xFFB8BCC8);
        c.drawText("MEMORY", pad, 27 * d, p);
        p.setLetterSpacing(0f);
        p.setTextAlign(Paint.Align.RIGHT);
        p.setTextSize(15 * d);
        p.setTypeface(BOLD);
        p.setColor(x.accent);
        c.drawText(pct(x), w - pad, 28 * d, p);

        float barW = w - 2 * pad;
        bar(c, p, r, pad, 38 * d, barW, 10 * d, x.frac, x.accent);

        String[] values = {fmt(x.used), fmt(x.avail), fmt(x.total)};
        String[] labels = {"Used", "Free", "Total"};
        int[] dots = {x.accent, 0xFF64B5F6, 0xFFE0E3EB};
        for (int i = 0; i < 3; i++) {
            float cx = pad + barW * (i * 2 + 1) / 6f;
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(BOLD);
            p.setTextSize(16 * d);
            p.setColor(WHITE);
            c.drawText(values[i], cx, 72 * d, p);
            p.setTypeface(REG);
            p.setTextSize(11 * d);
            p.setColor(0xFF9EA3AE);
            c.drawText(labels[i], cx + 5 * d, 87 * d, p);
            float tw = p.measureText(labels[i]);
            p.setColor(dots[i]);
            c.drawCircle(cx + 5 * d - tw / 2 - 7 * d, 83.5f * d, 3.2f * d, p);
        }
        if (x.swap) {
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(REG);
            p.setTextSize(11 * d);
            p.setColor(0xFF9EA3AE);
            c.drawText(x.swapTotal > 0
                    ? "Swap  " + fmt(x.swapUsed) + " / " + fmt(x.swapTotal)
                    : "Swap  none", w / 2f, 108 * d, p);
        }
        p.setTextAlign(Paint.Align.LEFT);
    }
}
