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
        return s >= Prefs.STYLE_LIST && s <= Prefs.STYLE_SLIM;
    }

    /** Vertical list / slim list only show the top strip of each card. */
    static boolean usesClip(int s) {
        return s == Prefs.STYLE_VLIST || s == Prefs.STYLE_SLIM;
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
        float clipTop, clipBottom = Float.NaN;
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
        float gapF = p.gap / 100f;
        o.z = -tt;

        switch (style) {
            case Prefs.STYLE_LIST: {
                float scale = Math.max(0.5f, 1f - p.shrink * Math.min(tt, 2f));
                o.sx = scale * sizeX;
                o.sy = scale * sizeY;
                o.dx = t * step * gapF;
                o.alpha = clamp(1f - p.fade * tt, 0f, 1f);
                o.visible = tt <= maxDepth;
                break;
            }
            case Prefs.STYLE_DECK:
            case Prefs.STYLE_TILT: {
                float eff = tt <= 1f ? tt : 1f + 0.35f * (tt - 1f);
                float scale = Math.max(0.6f, 1f - p.shrink * Math.min(tt, 3f));
                o.sx = scale * sizeX;
                o.sy = scale * sizeY;
                // older cards peek out behind on the left, newer ones sweep off to the right
                o.dx = t < 0f ? -step * p.spacing * 0.55f * eff * gapF : t * step * 0.78f * gapF;
                o.alpha = clamp(1f - Math.max(0f, tt - 1f) * 0.25f - p.fade * tt, 0f, 1f);
                o.visible = tt <= maxDepth;
                break;
            }
            case Prefs.STYLE_GRID: {
                float gapPx = 0.03f * W * gapF;
                float fit = Math.min((0.92f * W - gapPx) / (2f * w0 * sizeX),
                        (0.74f * H - gapPx) / (2f * h0 * sizeY));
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
                o.dx = (col - 0.5f) * (cw + gapPx) - po * W;
                o.dy = (row - 0.5f) * (ch + gapPx);
                o.alpha = clamp(1f - Math.abs(po) * 0.5f, 0f, 1f);
                o.visible = Math.abs(po) < 1f;
                break;
            }
            case Prefs.STYLE_VLIST:
            case Prefs.STYLE_SLIM: {
                boolean slim = style == Prefs.STYLE_SLIM;
                float base = (slim ? 0.86f : 0.80f) * W / w0;
                float scale = Math.max(0.5f, 1f - p.shrink * Math.min(tt, 2f));
                o.sx = base * sizeX * scale;
                o.sy = base * sizeY * scale;
                float frac = slim ? 0.10f : 0.34f;
                float winTop = Math.min(0f, thumbTop) - 48f * d;
                float winBottom = thumbTop + frac * thumbH;
                float winH = (winBottom - winTop) * base * sizeY;
                float pitch = winH + (slim ? 8f : 10f) * d * gapF;
                float wc = (winTop + winBottom) / 2f - h0 / 2f;
                // newest at the bottom, close to the thumb; older cards stack upwards
                o.dy = t * pitch - wc * o.sy;
                o.clipTop = winTop;
                o.clipBottom = winBottom;
                o.alpha = clamp(1f - p.fade * tt, 0f, 1f);
                o.visible = tt <= maxDepth && Math.abs(t * pitch) <= H * 0.6f;
                break;
            }
            default:
                break;
        }
        // lift of back cards, tilt and rotation work in every style
        if (style != Prefs.STYLE_GRID) o.dy -= p.lift * Math.min(tt, 3f);
        boolean grid = style == Prefs.STYLE_GRID;
        float side = grid ? Math.signum(o.dx) : s;
        float k = grid ? 1f : Math.min(tt, 1f);
        Tilt tl = tilt(p, usesClip(style), k, side, o.sx, o.sy, w0, h0);
        o.sx *= tl.squeeze;
        o.rotX = tl.rotX;
        o.rotY = tl.rotY;
        o.rotZ = tl.rotZ;
        o.pivot = tl.pivot;
        o.pivotY = tl.pivotY;
        o.dx += tl.ddx;
        o.dy += tl.ddy;
        return o;
    }
}
