package com.example.clearallbottom;

/**
 * Layout math for the newer Recents styles (List, Grid, Stack, Tilt stack, Vertical list,
 * Slim list). Shared by the launcher hook and the in-app preview so both always agree.
 *
 * Conventions: t is the card's position relative to the focused card in card steps
 * (negative = left = older, positive = right = newer). Results are offsets from where the
 * launcher itself would put the focused card: dx/dy move the card's centre, sx/sy are scale
 * factors on the card's natural size.
 */
final class Layouts {
    private Layouts() {}

    static boolean isLayoutStyle(int s) {
        return s >= Prefs.STYLE_LIST && s <= Prefs.STYLE_ZOOM;
    }

    /** Vertical list / slim list only show the top strip of each card. */
    static boolean usesClip(int s) {
        return s == Prefs.STYLE_VLIST || s == Prefs.STYLE_SLIM || s == Prefs.STYLE_WHEEL;
    }

    /** One adjustable option of a style's own settings page. */
    static final class Opt {
        final String key, label, unit;
        final int min, max, def;
        final boolean toggle;

        Opt(String key, String label, int min, int max, int def, String unit) {
            this.key = key;
            this.label = label;
            this.min = min;
            this.max = max;
            this.def = def;
            this.unit = unit;
            this.toggle = false;
        }

        Opt(String key, String label, boolean def) {
            this.key = key;
            this.label = label;
            this.min = 0;
            this.max = 1;
            this.def = def ? 1 : 0;
            this.unit = "";
            this.toggle = true;
        }
    }

    private static final Opt[] NO_OPTS = new Opt[0];
    private static final Opt[] WHEEL = {
            new Opt("wheel_curve", "Curve per card", 10, 60, 35, "\u00B0"),
            new Opt("wheel_window", "Visible part of each card", 8, 100, 30, "%"),
            new Opt("wheel_width", "Row width", 50, 100, 80, "%"),
            new Opt("wheel_gap", "Space between rows", -20, 40, 10, " dp"),
            new Opt("wheel_scale", "Shrink towards the edges", 0, 80, 45, "%"),
            new Opt("wheel_dim", "Dimming towards the edges", 0, 100, 100, "%"),
            new Opt("wheel_round", "Corner roundness", 0, 48, 18, " dp"),
            new Opt("wheel_top", "Newest at the top", false)};
    private static final Opt[] VLIST = {
            new Opt("vl_window", "Visible part of each card", 8, 100, 34, "%"),
            new Opt("vl_width", "Card width", 50, 100, 80, "%"),
            new Opt("vl_gap", "Space between cards", -40, 40, 10, " dp"),
            new Opt("vl_round", "Corner roundness", 0, 48, 18, " dp"),
            new Opt("vl_top", "Newest at the top", false)};
    private static final Opt[] SLIM = {
            new Opt("sl_width", "Row width", 50, 100, 86, "%"),
            new Opt("sl_pad", "Row padding", 0, 24, 10, " dp"),
            new Opt("sl_round", "Corner roundness", 0, 40, 24, " dp"),
            new Opt("sl_tint", "App color in the background", 0, 100, 70, "%"),
            new Opt("sl_gap", "Space between rows", -20, 30, 8, " dp"),
            new Opt("sl_x", "Show close (X) button", true),
            new Opt("sl_top", "Newest at the top", false)};
    private static final Opt[] STAIRS = {
            new Opt("st_dx", "Horizontal step", -100, 100, 40, "%"),
            new Opt("st_dy", "Vertical step", -30, 30, 8, "%"),
            new Opt("st_top", "Newer cards on top", false)};
    private static final Opt[] ZOOM = {
            new Opt("z_min", "Size at the ends", 20, 90, 40, "%"),
            new Opt("z_max", "Size in the middle", 40, 120, 92, "%"),
            new Opt("z_spread", "Zoom spread", 10, 300, 45, "%"),
            new Opt("z_space", "Spacing", 30, 150, 66, "%"),
            new Opt("z_lift", "Move row down", -30, 40, 8, "%"),
            new Opt("z_bottom", "Line up the bottoms", true)};
    private static final Opt[] TILT_STACK = {
            new Opt("ts_peek", "Older cards peek out", 0, 60, 18, "%"),
            new Opt("ts_sweep", "Newer cards sweep away", 20, 150, 78, "%"),
            new Opt("ts_cap", "Tilt builds up over", 1, 5, 1, " cards")};

    /** The settings of a style's own page (empty if it has none). */
    static Opt[] options(int style) {
        switch (style) {
            case Prefs.STYLE_WHEEL: return WHEEL;
            case Prefs.STYLE_VLIST: return VLIST;
            case Prefs.STYLE_SLIM: return SLIM;
            case Prefs.STYLE_STAIRS: return STAIRS;
            case Prefs.STYLE_ZOOM: return ZOOM;
            case Prefs.STYLE_TILT: return TILT_STACK;
            default: return NO_OPTS;
        }
    }

    private static final java.util.HashMap<String, Opt> DEFS = new java.util.HashMap<>();

    static {
        for (Opt[] list : new Opt[][]{WHEEL, VLIST, SLIM, STAIRS, ZOOM, TILT_STACK}) {
            for (Opt o : list) DEFS.put(o.key, o);
        }
    }

    static final class Params {
        float spacing, shrink, fade, gap;
        /** Horizontal tilt (around the vertical axis), vertical tilt, rotation: degrees at full effect. */
        float tilt, tiltV, rot;
        /** Where the rotation happens horizontally, -100 (left edge) .. 100 (right edge). */
        float rotPos;
        /** Same, vertically: -100 (top edge) .. 100 (bottom edge). */
        float rotPosV;
        /** Lift of back cards, px. */
        float lift;
        int depth;
        boolean flat;
        /** Values of the current style's own options, by key (missing = default). */
        java.util.Map<String, Integer> opt = new java.util.HashMap<>();
    }

    /** A style option's value (toggles are 0 / 1). */
    static float v(Params p, String key) {
        Integer i = p.opt.get(key);
        if (i != null) return i;
        Opt o = DEFS.get(key);
        return o != null ? o.def : 0f;
    }

    /** Corner radius of the visible window of the strip styles, dp. */
    static float windowRadiusDp(int style, Params p) {
        switch (style) {
            case Prefs.STYLE_WHEEL: return v(p, "wheel_round");
            case Prefs.STYLE_VLIST: return v(p, "vl_round");
            case Prefs.STYLE_SLIM: return v(p, "sl_round");
            default: return 0f;
        }
    }

    static final class Tilt {
        float rotX, rotY, rotZ, squeeze = 1f, ddx, ddy, pivot, pivotY;
    }

    /**
     * Tilt / rotation of a card, shared by every style. Positive horizontal tilt turns the cards
     * on each side toward the middle (like cover flow), negative turns them away.
     *
     * @param vertical the cards run top to bottom (Vertical / Slim list), so the sides are up/down
     * @param k        strength 0..1 (how far the card is from the focused one)
     * @param s        side: -1 older / left or up, +1 newer / right or down
     * @param sx       the card's horizontal scale after the style's own sizing
     */
    static Tilt tilt(Params p, boolean vertical, float k, float s, float sx, float sy,
                     float w0, float h0) {
        Tilt r = new Tilt();
        if (vertical) {
            r.rotX = -s * p.tiltV * k;
            r.rotY = p.tilt * k;
        } else {
            r.rotY = -s * p.tilt * k;
            r.rotX = p.tiltV * k;
        }
        r.rotZ = -s * p.rot * k;
        if (p.flat && r.rotY != 0f) {
            r.squeeze = (float) Math.cos(Math.toRadians(Math.abs(r.rotY)));
            r.rotY = 0f;
        }
        r.pivot = p.rotPos / 100f * w0 / 2f;
        r.pivotY = p.rotPosV / 100f * h0 / 2f;
        if (r.pivot != 0f || r.pivotY != 0f) {
            // the card turns around a point away from its centre: keep its centre where it was
            float sxe = sx * r.squeeze * (r.rotY != 0f
                    ? (float) Math.cos(Math.toRadians(r.rotY)) : 1f);
            float sye = sy * (r.rotX != 0f ? (float) Math.cos(Math.toRadians(r.rotX)) : 1f);
            double z = Math.toRadians(r.rotZ);
            float cz = (float) Math.cos(z), sz = (float) Math.sin(z);
            float a = -r.pivot * sxe, b = -r.pivotY * sye;
            r.ddx = a * cz - b * sz + r.pivot;
            r.ddy = a * sz + b * cz + r.pivotY;
        }
        return r;
    }

    static final class Out {
        float sx = 1f, sy = 1f, dx, dy, alpha = 1f, rotX, rotY, rotZ, pivot, pivotY, z;
        boolean visible = true;
        /** Visible window in the card's own coordinates (top may be above the card). NaN = whole card. */
        float clipTop, clipBottom = Float.NaN, clipLeft, clipRight;
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    /**
     * @param sizeX,sizeY  user width / height multipliers (already animated by the caller)
     * @param w0,h0        the card's natural size in px
     * @param step         distance between neighbouring cards in the launcher, px
     * @param rank         card's position from the left, 0..n-1
     * @param u            scroll position in rank units (rank - t of any card)
     * @param thumbTop     top of the thumbnail inside the card, px (header sits above it)
     */
    static Out compute(int style, Params p, float sizeX, float sizeY, float W, float H,
                       float w0, float h0, float step, float t, int rank, int n, float u,
                       float d, float thumbTop, float thumbH) {
        Out o = new Out();
        float tt = Math.abs(t);
        float s = Math.signum(t);
        float maxDepth = p.depth + 0.6f;
        // horizontal gap (the slider's 32% is "as designed") and vertical gap (100% is as designed)
        float hF = p.spacing / 0.32f;
        float vF = p.gap / 100f;
        o.z = -tt;

        switch (style) {
            case Prefs.STYLE_LIST: {
                float scale = Math.max(0.5f, 1f - p.shrink * Math.min(tt, 2f));
                o.sx = scale * sizeX;
                o.sy = scale * sizeY;
                o.dx = t * step * hF;
                o.alpha = clamp(1f - p.fade * tt, 0f, 1f);
                o.visible = tt <= maxDepth;
                break;
            }
            case Prefs.STYLE_DECK:
            case Prefs.STYLE_TILT: {
                boolean ts = style == Prefs.STYLE_TILT;
                float peek = ts ? v(p, "ts_peek") / 100f : 0.176f;
                float sweep = ts ? v(p, "ts_sweep") / 100f : 0.78f;
                float eff = tt <= 1f ? tt : 1f + 0.35f * (tt - 1f);
                float scale = Math.max(0.6f, 1f - p.shrink * Math.min(tt, 3f));
                o.sx = scale * sizeX;
                o.sy = scale * sizeY;
                // older cards peek out behind on the left, newer ones sweep off to the right
                o.dx = t < 0f ? -step * peek * hF * eff : t * step * sweep * hF;
                o.alpha = clamp(1f - Math.max(0f, tt - 1f) * 0.25f - p.fade * tt, 0f, 1f);
                o.visible = tt <= maxDepth;
                break;
            }
            case Prefs.STYLE_GRID: {
                float gapX = 0.03f * W * hF, gapY = 0.03f * W * vF;
                float fit = Math.min((0.92f * W - gapX) / (2f * w0 * sizeX),
                        (0.74f * H - gapY) / (2f * h0 * sizeY));
                fit = Math.min(fit, 0.62f);
                o.sx = fit * sizeX;
                o.sy = fit * sizeY;
                float cw = w0 * o.sx, ch = h0 * o.sy;
                // newest card first, reading order; pages of 4
                int last = n - 1;
                int L = last - rank;
                float uL = last - u;
                int page = L / 4, slot = L % 4;
                int col = slot % 2, row = slot / 2;
                float k = (float) Math.floor(uL / 4f);
                float fr = clamp(uL - 4f * k - 3f, 0f, 1f);
                fr = fr * fr * (3f - 2f * fr);
                float pf = clamp(k + fr, 0f, (float) (last / 4));
                float po = page - pf; // positive = older page, which lives on the left
                o.dx = (col - 0.5f) * (cw + gapX) - po * W;
                o.dy = (row - 0.5f) * (ch + gapY);
                o.alpha = clamp(1f - Math.abs(po) * 0.5f, 0f, 1f);
                o.visible = Math.abs(po) < 1f;
                break;
            }
            case Prefs.STYLE_VLIST:
            case Prefs.STYLE_SLIM:
            case Prefs.STYLE_WHEEL: {
                boolean slim = style == Prefs.STYLE_SLIM;
                boolean wheel = style == Prefs.STYLE_WHEEL;
                float widthF = (slim ? v(p, "sl_width") : wheel ? v(p, "wheel_width")
                        : v(p, "vl_width")) / 100f;
                float gapDp = slim ? v(p, "sl_gap") : wheel ? v(p, "wheel_gap") : v(p, "vl_gap");
                boolean top = v(p, slim ? "sl_top" : wheel ? "wheel_top" : "vl_top") > 0f;
                float padX = slim ? 12f * d : 0f;
                float base = widthF * W / (w0 + 2f * padX);
                float scale = Math.max(0.5f, 1f - p.shrink * Math.min(tt, 2f));
                float winTop, winBottom;
                if (slim) {
                    // just the header row (icon, name) around its centre
                    float centre = thumbTop - 15f * d;
                    float half = (13f + v(p, "sl_pad")) * d;
                    winTop = centre - half;
                    winBottom = centre + half;
                } else {
                    float frac = (wheel ? v(p, "wheel_window") : v(p, "vl_window")) / 100f;
                    winTop = Math.min(0f, thumbTop) - 48f * d;
                    winBottom = thumbTop + frac * thumbH;
                }
                float winH = (winBottom - winTop) * base * sizeY;
                float pitch = winH * (0.4f + 0.6f * vF) + gapDp * d;
                float wc = (winTop + winBottom) / 2f - h0 / 2f;
                float pos = t * pitch;
                o.alpha = clamp(1f - p.fade * tt, 0f, 1f);
                o.visible = tt <= maxDepth;
                if (wheel) {
                    // a drum: rows get closer together, smaller and dimmer towards the edges
                    float k = (float) Math.toRadians(v(p, "wheel_curve"));
                    float ang = clamp(t * k, -1.45f, 1.45f);
                    float cs = (float) Math.cos(ang);
                    pos = (float) Math.sin(ang) / k * pitch;
                    scale *= 1f - v(p, "wheel_scale") / 100f * (1f - cs);
                    o.alpha *= 1f - v(p, "wheel_dim") / 100f * (1f - cs * cs);
                    o.visible = o.visible && Math.abs(t * k) < 1.4f;
                }
                if (top) pos = -pos;
                o.sx = base * sizeX * scale;
                o.sy = base * sizeY * scale;
                o.dy = pos - wc * o.sy;
                o.clipTop = winTop;
                o.clipBottom = winBottom;
                o.clipLeft = slim ? -padX : 0f;
                o.clipRight = slim ? w0 + padX : w0;
                o.visible = o.visible && Math.abs(pos) <= H * 0.6f;
                break;
            }
            case Prefs.STYLE_CAROUSEL: {
                // cards on a ring seen from the front: sideways swing, small and dim at the back
                float ang = (float) Math.toRadians(t * 36f);
                float cs = (float) Math.cos(ang), sn = (float) Math.sin(ang);
                float front = (1f + cs) / 2f;
                float scale = 0.55f + 0.45f * front;
                o.sx = scale * sizeX;
                o.sy = scale * sizeY;
                o.dx = sn * 0.62f * W * hF;
                o.dy = -(1f - front) * 0.06f * H * vF;
                o.alpha = clamp(0.25f + 0.75f * front - p.fade * tt, 0f, 1f);
                o.z = cs;
                o.visible = tt <= maxDepth + 1f && cs > -0.35f;
                break;
            }
            case Prefs.STYLE_FAN: {
                // like a hand of cards: fanned out around a point below them
                float a = t * 11f * hF;
                double ar = Math.toRadians(a);
                float radius = h0 * 0.95f * vF;
                float scale = Math.max(0.6f, 1f - p.shrink * Math.min(tt, 3f));
                o.sx = scale * sizeX;
                o.sy = scale * sizeY;
                o.dx = radius * (float) Math.sin(ar);
                o.dy = radius * (1f - (float) Math.cos(ar));
                o.rotZ = a;
                o.alpha = clamp(1f - p.fade * tt, 0f, 1f);
                o.visible = tt <= maxDepth;
                break;
            }
            case Prefs.STYLE_STAIRS: {
                float scale = Math.max(0.6f, 1f - p.shrink * Math.min(tt, 3f));
                o.sx = scale * sizeX;
                o.sy = scale * sizeY;
                o.dx = t * step * v(p, "st_dx") / 100f * hF;
                o.dy = t * H * v(p, "st_dy") / 100f * vF;
                o.alpha = clamp(1f - p.fade * tt, 0f, 1f);
                if (v(p, "st_top") > 0f) o.z = t;
                o.visible = tt <= maxDepth;
                break;
            }
            case Prefs.STYLE_ZOOM: {
                // a dock: small cards in a row that grow towards the middle
                float b = v(p, "z_min") / 100f, pk = v(p, "z_max") / 100f;
                float spread = Math.max(0.05f, v(p, "z_spread") / 100f);
                float space = v(p, "z_space") / 100f * hF;
                float x = 0f;
                int steps = 12;
                for (int i = 0; i < steps; i++) {
                    float tau = (i + 0.5f) / steps * tt;
                    float sc = b + (pk - b) * (float) Math.exp(-tau * tau / spread);
                    x += tt / steps * w0 * sc * space;
                }
                float sc = b + (pk - b) * (float) Math.exp(-tt * tt / spread);
                o.sx = sc * sizeX;
                o.sy = sc * sizeY;
                o.dx = s * x;
                o.dy = (v(p, "z_bottom") > 0f ? h0 * sizeY * (pk - sc) / 2f : 0f)
                        + v(p, "z_lift") / 100f * H * vF;
                o.alpha = clamp(1f - p.fade * tt, 0f, 1f);
                o.visible = tt <= maxDepth + 3f;
                break;
            }
            default:
                break;
        }
        // lift of back cards, tilt and rotation work in every style
        if (style != Prefs.STYLE_GRID) o.dy -= p.lift * Math.min(tt, 3f);
        boolean grid = style == Prefs.STYLE_GRID;
        float side = grid ? Math.signum(o.dx) : s;
        float cap = style == Prefs.STYLE_TILT ? v(p, "ts_cap") : 1f;
        float k = grid ? 1f : Math.min(tt, cap);
        Tilt tl = tilt(p, usesClip(style), k, side, o.sx, o.sy, w0, h0);
        o.sx *= tl.squeeze;
        o.rotX = tl.rotX;
        o.rotY = tl.rotY;
        o.rotZ += tl.rotZ;
        o.pivot = tl.pivot;
        o.pivotY = tl.pivotY;
        o.dx += tl.ddx;
        o.dy += tl.ddy;
        return o;
    }
}
