package com.example.clearallbottom;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Camera;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.DecelerateInterpolator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * A miniature phone screen that draws the Recents screen with the current settings:
 * card style, size, spacing, corner roundness, the Clear all button and the RAM card.
 * It reads the same SharedPreferences as the Xposed hook and uses the same formulas, so
 * what you see here is what the launcher does.
 */
public class RecentsPreview extends View {

    private static final int[] ACCENTS = {
            0xFF4FD8B4, 0xFFFF8A65, 0xFF7C9CFF, 0xFFFFD54F, 0xFFBA8CFF, 0xFFF06292, 0xFF81C784};
    private static final String[] NAMES = {"Chrome", "Photos", "Notes", "Maps", "Music", "Mail",
            "Files", "Camera", "Clock", "Settings", "Calendar", "Messages"};

    private final SharedPreferences sp;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Camera camera = new Camera();
    private final Matrix m = new Matrix();
    private final float d;
    private final float screenW, screenH;
    /** Which card is in focus; fractional while swiping. 0 = first card. */
    private float scroll = 0f;
    private ValueAnimator anim;
    private VelocityTracker vt;
    private float downX, lastX;
    private boolean dragging;
    private final int slop;

    public RecentsPreview(Context c, SharedPreferences sp) {
        super(c);
        this.sp = sp;
        d = c.getResources().getDisplayMetrics().density;
        screenW = c.getResources().getDisplayMetrics().widthPixels;
        screenH = c.getResources().getDisplayMetrics().heightPixels;
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
    }

    public float getScroll() {
        return scroll;
    }

    public void setScroll(float v) {
        scroll = Math.max(-0.35f, Math.min(NAMES.length - 1 + 0.35f, v));
        invalidate();
    }

    /** Distance between two neighbouring cards, in view pixels. */
    private float stepView() {
        return screenW * 0.69f * 1.1f * (getWidth() / screenW);
    }

    private void snapTo(float target) {
        final float to = Math.max(0, Math.min(NAMES.length - 1, Math.round(target)));
        if (anim != null) anim.cancel();
        anim = ValueAnimator.ofFloat(scroll, to);
        anim.setDuration(240);
        anim.setInterpolator(new DecelerateInterpolator());
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator a) {
                scroll = (Float) a.getAnimatedValue();
                invalidate();
            }
        });
        anim.start();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (anim != null) anim.cancel();
                downX = lastX = e.getX();
                dragging = false;
                if (vt != null) vt.recycle();
                vt = VelocityTracker.obtain();
                vt.addMovement(e);
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (vt != null) vt.addMovement(e);
                if (!dragging && Math.abs(e.getX() - downX) > slop) dragging = true;
                if (dragging) {
                    float dx = e.getX() - lastX;
                    setScroll(scroll - dx / Math.max(1f, stepView()));
                }
                lastX = e.getX();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (vt != null) vt.addMovement(e);
                if (dragging) {
                    float vx = 0f;
                    if (vt != null) {
                        vt.computeCurrentVelocity(1000);
                        vx = vt.getXVelocity();
                    }
                    snapTo(scroll - vx / Math.max(1f, stepView()) * 0.18f);
                } else if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                    performClick();
                }
                if (vt != null) {
                    vt.recycle();
                    vt = null;
                }
                return true;
            default:
                return true;
        }
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    /** Aspect ratio (height / width) of the real screen. */
    public float aspect() {
        return screenH / screenW;
    }

    private int i(String k, int def) {
        return sp.getInt(k, def);
    }

    private boolean b(String k, boolean def) {
        return sp.getBoolean(k, def);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float k = getWidth() / screenW;
        // clip to a rounded "screen"
        canvas.save();
        r.set(0, 0, getWidth(), getHeight());
        android.graphics.Path clip = new android.graphics.Path();
        float sr = getWidth() * 0.09f;
        clip.addRoundRect(r, sr, sr, android.graphics.Path.Direction.CW);
        canvas.clipPath(clip);

        // wallpaper
        p.setShader(new LinearGradient(0, 0, 0, getHeight(), 0xFF2B4A7A, 0xFF10203C,
                Shader.TileMode.CLAMP));
        p.setStyle(Paint.Style.FILL);
        canvas.drawRect(r, p);
        p.setShader(null);
        // dim layer like the real Recents scrim
        p.setColor(0x66000000);
        canvas.drawRect(r, p);

        canvas.scale(k, k);
        drawCards(canvas);
        drawClearAll(canvas);
        drawRam(canvas);
        canvas.restore();
    }

    // ------------------------------------------------------------------ cards
    private void drawCards(Canvas canvas) {
        final int style = i(Prefs.K_STYLE, Prefs.D_STYLE);
        float sizeX = i(Prefs.K_WIDTH, Prefs.D_WIDTH) / 100f;
        float sizeY = i(Prefs.K_HEIGHT, Prefs.D_HEIGHT) / 100f;
        int radiusDp = i(Prefs.K_RADIUS, Prefs.D_RADIUS);
        float yOff = i(Prefs.K_YOFF, Prefs.D_YOFF) * d;
        float spacing = i(Prefs.K_SPACING, Prefs.D_SPACING) / 100f;
        float shrink = i(Prefs.K_SHRINK, Prefs.D_SHRINK) / 100f;
        float fade = i(Prefs.K_FADE, Prefs.D_FADE) / 100f;
        int depth = i(Prefs.K_DEPTH, Prefs.D_DEPTH);
        final Layouts.Params lp = new Layouts.Params();
        lp.spacing = spacing;
        lp.shrink = shrink;
        lp.fade = fade;
        lp.gap = i(Prefs.K_GAP, Prefs.D_GAP);
        lp.depth = depth;
        lp.tilt = i(Prefs.K_TILT, Prefs.defTilt(style)) * (b(Prefs.K_INVERT, false) ? -1 : 1);
        lp.tiltV = i(Prefs.K_TILT_V, Prefs.D_TILT_V);
        lp.rot = i(Prefs.K_ROT, Prefs.defRot(style));
        lp.rotPos = i(Prefs.K_ROT_POS, Prefs.D_ROT_POS);
        lp.rotPosV = i(Prefs.K_ROT_POS_V, Prefs.D_ROT_POS_V);
        lp.lift = i(Prefs.K_LIFT, Prefs.defLift(style)) * d;
        lp.flat = b(Prefs.K_FLAT, Prefs.D_FLAT);

        float cardW = screenW * 0.69f;
        float cardH = screenH * 0.66f;
        float cx = screenW / 2f;
        float cy = screenH * 0.43f;
        float step = cardW * 1.1f;
        float maxDepth = depth + 0.6f;

        final int n = NAMES.length; // sample cards, swipe to browse them
        if (Layouts.isLayoutStyle(style)) {
            drawLayoutCards(canvas, style, lp, n, cardW, cardH, cx, cy, step, sizeX, sizeY,
                    radiusDp, yOff);
            return;
        }
        final float[] tArr = new float[n];
        List<Integer> order = new ArrayList<>();
        final float[] key = new float[n];
        for (int idx = 0; idx < n; idx++) {
            float t = idx - scroll;
            tArr[idx] = t;
            float tt = Math.abs(t);
            if (style == Prefs.STYLE_IPHONE) key[idx] = t < 0 ? -tt : tt + 0.0001f;
            else key[idx] = -tt;
            order.add(idx);
        }
        Collections.sort(order, new Comparator<Integer>() {
            @Override
            public int compare(Integer a, Integer b2) {
                return Float.compare(key[a], key[b2]);
            }
        });

        for (int idx : order) {
            float t = tArr[idx];
            float tt = Math.abs(t);
            float s = Math.signum(t);
            if (style != Prefs.STYLE_ORIGINAL && tt > maxDepth) continue;
            if (style == Prefs.STYLE_ORIGINAL && tt > 1.7f) continue;

            float eff = tt <= 1f ? tt : 1f + 0.35f * (tt - 1f);
            float scale = 1f, visual = t * step, dy = 0f, alpha = 1f, rot = 0f, squeeze = 1f;
            float curX = 1f, curY = 1f;

            if (style != Prefs.STYLE_ORIGINAL) {
                curX = sizeX;
                curY = sizeY;
            }
            switch (style) {
                case Prefs.STYLE_STACK:
                    scale = Math.max(0.5f, 1f - shrink * tt);
                    visual = s * step * spacing * eff;
                    alpha = Math.max(0f, 1f - fade * tt);
                    break;
                case Prefs.STYLE_COVERFLOW:
                    scale = Math.max(0.5f, 1f - shrink * tt);
                    visual = s * step * spacing * eff;
                    alpha = Math.max(0f, 1f - fade * tt);
                    break;
                case Prefs.STYLE_IPHONE:
                    if (t < 0f) {
                        float e = tt <= 1f ? tt : 1f + 0.25f * (tt - 1f);
                        scale = Math.max(0.5f, 1f - shrink * tt);
                        visual = -step * spacing * 0.7f * e;
                        alpha = Math.max(0f, 1f - fade * tt);
                    } else {
                        scale = 1f;
                        visual = t * step;
                    }
                    break;
                default:
                    break;
            }
            if (alpha <= 0.01f) continue;

            float pivot = 0f, pivotY = 0f, rotX = 0f, rotZ = 0f;
            if (style != Prefs.STYLE_ORIGINAL) {
                // lift, tilt and rotation work in every style
                dy -= lp.lift * Math.min(tt, 3f);
                Layouts.Tilt tl = Layouts.tilt(lp, false, Math.min(tt, 1f), s, scale * curX,
                        scale * curY, cardW, cardH);
                squeeze = tl.squeeze;
                rot = tl.rotY;
                rotX = tl.rotX;
                rotZ = tl.rotZ;
                pivot = tl.pivot;
                pivotY = tl.pivotY;
                visual += tl.ddx;
                dy += tl.ddy;
            }
            float sx = scale * curX * squeeze;
            float sy = scale * curY;
            float ccx = cx + visual;
            float ccy = cy + dy + (style == Prefs.STYLE_ORIGINAL ? 0f : yOff);
            float rad = (radiusDp > 0 && style != Prefs.STYLE_ORIGINAL ? radiusDp : 16) * d;

            canvas.save();
            canvas.translate(ccx, ccy);
            transformAround(canvas, cardW, rotX, rot, rotZ, pivot, pivotY);
            canvas.scale(sx, sy);
            canvas.translate(-pivot, -pivotY);
            // corner radius is in screen dp, so undo the card scale to keep it constant
            drawCard(canvas, cardW, cardH, rad / Math.max(0.1f, Math.min(sx, sy)),
                    idx, alpha);
            canvas.restore();
        }
    }

    /** The newer styles, through the same Layouts math the launcher hook uses. */
    private void drawLayoutCards(Canvas canvas, int style, Layouts.Params lp, int n, float cardW,
                                 float cardH, float cx, float cy, float step, float sizeX,
                                 float sizeY, int radiusDp, float yOff) {
        final float headerH = (style == Prefs.STYLE_SLIM ? 42 : 54) * d;
        for (Layouts.Opt op : Layouts.options(style)) {
            lp.opt.put(op.key, op.toggle ? (b(op.key, op.def == 1) ? 1 : 0) : i(op.key, op.def));
        }
        final Layouts.Out[] outs = new Layouts.Out[n];
        List<Integer> order = new ArrayList<>();
        for (int idx = 0; idx < n; idx++) {
            outs[idx] = Layouts.compute(style, lp, sizeX, sizeY, screenW, screenH, cardW, cardH,
                    step, idx - scroll, idx, n, scroll, d, headerH, cardH - headerH);
            if (outs[idx].visible && outs[idx].alpha > 0.01f) order.add(idx);
        }
        Collections.sort(order, new Comparator<Integer>() {
            @Override
            public int compare(Integer a, Integer b2) {
                int c = Float.compare(outs[a].z, outs[b2].z);
                return c != 0 ? c : Integer.compare(b2, a);
            }
        });
        for (int idx : order) {
            Layouts.Out o = outs[idx];
            float rad = (radiusDp > 0 ? radiusDp : 16) * d;
            canvas.save();
            canvas.translate(cx + o.dx, cy + o.dy + yOff);
            transformAround(canvas, cardW, o.rotX, o.rotY, o.rotZ, o.pivot, o.pivotY);
            canvas.scale(o.sx, o.sy);
            canvas.translate(-o.pivot, -o.pivotY);
            boolean slim = style == Prefs.STYLE_SLIM;
            RectF win = null;
            if (!Float.isNaN(o.clipBottom)) {
                float sAvg = Math.max(0.1f, (o.sx + o.sy) / 2f);
                win = new RectF(o.clipLeft - cardW / 2f, o.clipTop - cardH / 2f,
                        o.clipRight - cardW / 2f, o.clipBottom - cardH / 2f);
                float wr = Math.min(Layouts.windowRadiusDp(style, lp) * d / sAvg,
                        Math.min(win.width(), win.height()) / 2f);
                float tr = slim ? wr : Math.min(wr, 6 * d / sAvg);
                android.graphics.Path clip = new android.graphics.Path();
                clip.addRoundRect(win, new float[]{tr, tr, tr, tr, wr, wr, wr, wr},
                        android.graphics.Path.Direction.CW);
                canvas.clipPath(clip);
                if (slim) {
                    float tint = Layouts.v(lp, "sl_tint") / 100f;
                    int ac = ACCENTS[idx % ACCENTS.length];
                    int base = 0xFF15171C;
                    float tt = 0.45f * tint;
                    int col = 0xFF000000
                            | (Math.round((base >> 16 & 255) + ((ac >> 16 & 255) - (base >> 16 & 255)) * tt) << 16)
                            | (Math.round((base >> 8 & 255) + ((ac >> 8 & 255) - (base >> 8 & 255)) * tt) << 8)
                            | Math.round((base & 255) + ((ac & 255) - (base & 255)) * tt);
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(Color_a(col, Math.round(o.alpha * 255)));
                    canvas.drawRect(win, p);
                }
            }
            headerOnly = slim;
            drawCard(canvas, cardW, cardH, rad / Math.max(0.1f, Math.min(o.sx, o.sy)), idx,
                    o.alpha);
            headerOnly = false;
            if (slim && win != null && Layouts.v(lp, "sl_x") > 0f) {
                float xr = 0.32f * win.height();
                float xc = win.right - 1.25f * xr - 2f, yc = win.centerY();
                int al = Math.round(o.alpha * 255);
                p.setStyle(Paint.Style.FILL);
                p.setColor(Color_a(0x99101216, al));
                canvas.drawCircle(xc, yc, xr, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeWidth(xr * 0.12f);
                p.setColor(Color_a(0xFFFFFFFF, al));
                float hh2 = xr * 0.36f;
                canvas.drawLine(xc - hh2, yc - hh2, xc + hh2, yc + hh2, p);
                canvas.drawLine(xc - hh2, yc + hh2, xc + hh2, yc - hh2, p);
                p.setStyle(Paint.Style.FILL);
                p.setStrokeCap(Paint.Cap.BUTT);
            }
            canvas.restore();
        }
    }

    /** Rotation around a point `pivot` px to the right of the card centre (same as the launcher). */
    private void transformAround(Canvas canvas, float cardW, float rotX, float rotY, float rotZ,
                                 float pivot, float pivotY) {
        canvas.translate(pivot, pivotY);
        if (rotZ != 0f) canvas.rotate(rotZ);
        if (rotX != 0f || rotY != 0f) {
            camera.save();
            camera.setLocation(0f, 0f, -(cardW * 8f) / 72f);
            if (rotX != 0f) camera.rotateX(rotX);
            camera.rotateY(rotY);
            camera.getMatrix(m);
            camera.restore();
            canvas.concat(m);
        }
    }

    /** Slim list: only the icon and the name are drawn, no card. */
    private boolean headerOnly = false;

    private void drawCard(Canvas canvas, float w, float h, float rad, int idx, float alpha) {
        int a = Math.round(alpha * 255);
        int accent = ACCENTS[idx % ACCENTS.length];
        float l = -w / 2f, t = -h / 2f;
        if (headerOnly) {
            float hh0 = 54 * d;
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color_a(accent, a));
            canvas.drawCircle(l + 28 * d, t + hh0 / 2f, 12 * d, p);
            p.setColor(Color_a(0xFFFFFFFF, a));
            p.setTextSize(15 * d);
            p.setTextAlign(Paint.Align.LEFT);
            p.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            canvas.drawText(NAMES[idx % NAMES.length], l + 50 * d, t + hh0 / 2f + 5 * d, p);
            p.setTypeface(Typeface.DEFAULT);
            return;
        }

        // soft shadow
        p.setStyle(Paint.Style.FILL);
        r.set(l, t, l + w, t + h);
        p.setColor(Color_a(0xFF22252B, a));
        canvas.drawRoundRect(r, rad, rad, p);

        // header strip with fake app icon + title
        float hh = 54 * d;
        canvas.save();
        android.graphics.Path clip = new android.graphics.Path();
        clip.addRoundRect(r, rad, rad, android.graphics.Path.Direction.CW);
        canvas.clipPath(clip);
        p.setColor(Color_a(0xFF2C3038, a));
        canvas.drawRect(l, t, l + w, t + hh, p);
        p.setColor(Color_a(accent, a));
        canvas.drawCircle(l + 28 * d, t + hh / 2f, 12 * d, p);
        p.setColor(Color_a(0xFFD7DAE0, a));
        p.setTextSize(15 * d);
        p.setTextAlign(Paint.Align.LEFT);
        p.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        canvas.drawText(NAMES[idx % NAMES.length], l + 50 * d, t + hh / 2f + 5 * d, p);

        // fake content: a hero block and some lines
        p.setColor(Color_a((accent & 0x00FFFFFF) | 0x33000000, a));
        r.set(l + 16 * d, t + hh + 16 * d, l + w - 16 * d, t + hh + 16 * d + h * 0.30f);
        canvas.drawRoundRect(r, 10 * d, 10 * d, p);
        p.setColor(Color_a(0xFF3A3F49, a));
        float y = t + hh + 16 * d + h * 0.30f + 20 * d;
        for (int li = 0; li < 5; li++) {
            float lw = (li % 2 == 0 ? 0.86f : 0.6f) * (w - 32 * d);
            r.set(l + 16 * d, y, l + 16 * d + lw, y + 9 * d);
            canvas.drawRoundRect(r, 4.5f * d, 4.5f * d, p);
            y += 22 * d;
        }
        canvas.restore();
        p.setTypeface(Typeface.DEFAULT);
    }

    private static int Color_a(int color, int alpha) {
        int ca = (color >>> 24) & 0xFF;
        int na = ca * alpha / 255;
        return (na << 24) | (color & 0x00FFFFFF);
    }

    // ------------------------------------------------------------------ Clear all
    private void drawClearAll(Canvas canvas) {
        boolean pin = b(Prefs.K_PIN, Prefs.D_PIN);
        boolean custom = b(Prefs.K_BTN_ON, Prefs.D_BTN_ON);
        String label = sp.getString(Prefs.K_BTN_TEXT, Prefs.D_BTN_TEXT);
        if (label == null || label.length() == 0) label = "Clear all";

        int textColor = 0xFFFFFFFF;
        float textSp = 14f;
        boolean bold = true;
        int bg = 0x33FFFFFF;
        float radius = 18 * d;
        float padX = 16 * d;
        float wReq = 0f, hReq = 0f;
        int stroke = 0, strokeColor = 0;
        float shadow = 0f;
        if (custom) {
            textColor = i(Prefs.K_BTN_TEXT_COLOR, Prefs.D_BTN_TEXT_COLOR);
            int ts = i(Prefs.K_BTN_TEXT_SIZE, Prefs.D_BTN_TEXT_SIZE);
            textSp = ts > 0 ? ts : 14f;
            bold = b(Prefs.K_BTN_BOLD, Prefs.D_BTN_BOLD);
            bg = i(Prefs.K_BTN_BG, Prefs.D_BTN_BG);
            radius = i(Prefs.K_BTN_RADIUS, Prefs.D_BTN_RADIUS) * d;
            int px = i(Prefs.K_BTN_PADX, Prefs.D_BTN_PADX);
            padX = (px > 0 ? px : 16) * d;
            wReq = i(Prefs.K_BTN_W, Prefs.D_BTN_W) * d;
            hReq = i(Prefs.K_BTN_H, Prefs.D_BTN_H) * d;
            stroke = i(Prefs.K_BTN_STROKE, Prefs.D_BTN_STROKE);
            strokeColor = i(Prefs.K_BTN_STROKE_COLOR, Prefs.D_BTN_STROKE_COLOR);
            shadow = i(Prefs.K_BTN_SHADOW, Prefs.D_BTN_SHADOW) * d;
        }
        p.setTextSize(textSp * d);
        p.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        p.setTextAlign(Paint.Align.CENTER);
        float tw = p.measureText(label);
        float bw = wReq > 0 ? wReq : tw + 2 * padX;
        float bh = hReq > 0 ? hReq : p.getTextSize() + 22 * d;

        float cx, cy;
        float alpha = 1f;
        if (pin) {
            cx = screenW / 2f;
            float bottomInset = 16 * d;
            cy = screenH - bottomInset - i(Prefs.K_CLEAR_BOTTOM, Prefs.D_CLEAR_BOTTOM) * d - bh / 2f;
        } else {
            // stock: the button sits after the last card, off to the right
            cx = screenW - bw * 0.15f;
            cy = screenH * 0.43f;
            alpha = 0.6f;
        }
        int a = Math.round(alpha * 255);

        r.set(cx - bw / 2f, cy - bh / 2f, cx + bw / 2f, cy + bh / 2f);
        p.setStyle(Paint.Style.FILL);
        if (shadow > 0f) {
            p.setShadowLayer(shadow, 0f, shadow / 2f, 0x99000000);
        }
        p.setColor(Color_a(bg, a));
        canvas.drawRoundRect(r, radius, radius, p);
        p.clearShadowLayer();
        if (stroke > 0) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(stroke * d);
            p.setColor(Color_a(strokeColor, a));
            canvas.drawRoundRect(r, radius, radius, p);
            p.setStyle(Paint.Style.FILL);
        }
        p.setColor(Color_a(textColor, a));
        canvas.drawText(label, cx, cy + p.getTextSize() * 0.35f, p);
        p.setTypeface(Typeface.DEFAULT);
    }

    // ------------------------------------------------------------------ RAM card
    private void drawRam(Canvas canvas) {
        if (!b(Prefs.K_RAM_ON, Prefs.D_RAM_ON)) return;
        boolean swap = b(Prefs.K_RAM_SWAP, Prefs.D_RAM_SWAP);
        boolean bottom = b(Prefs.K_RAM_BOTTOM, Prefs.D_RAM_BOTTOM);
        int off = i(Prefs.K_RAM_OFFSET, Prefs.D_RAM_OFFSET);
        int opacity = Math.max(10, Math.min(100, i(Prefs.K_RAM_OPACITY, Prefs.D_RAM_OPACITY)));
        int look = Math.max(0, Math.min(RamLooks.COUNT - 1, i(Prefs.K_RAM_LOOK, Prefs.D_RAM_LOOK)));
        RamLooks.Data x = RamLooks.demo(swap, i(Prefs.K_RAM_COLOR, Prefs.D_RAM_COLOR),
                b(Prefs.K_RAM_AUTO, Prefs.D_RAM_AUTO));
        float[] sz = RamLooks.size(look, p, d, screenW, x);
        float left = (screenW - sz[0]) / 2f;
        float top = bottom ? screenH - 16 * d - off * d - sz[1] : 28 * d + off * d;
        canvas.save();
        canvas.translate(left, top);
        RamLooks.draw(canvas, p, r, look, d, sz[0], sz[1], opacity, x);
        canvas.restore();
    }
}
