package com.example.clearallbottom;

/** Setting keys and defaults, shared by the settings app and the Xposed hook. */
public final class Prefs {
    private Prefs() {}

    public static final String PKG = "com.example.clearallbottom";
    public static final String NAME = "settings";

    public static final int STYLE_ORIGINAL = 0;
    public static final int STYLE_STACK = 1;
    public static final int STYLE_COVERFLOW = 2;
    public static final int STYLE_IPHONE = 3;
    /** Newer layouts (see Layouts.java). STYLE_STACK is kept as "Stack (old)". */
    public static final int STYLE_LIST = 4;
    public static final int STYLE_GRID = 5;
    public static final int STYLE_DECK = 6;      // shown as "Stack"
    public static final int STYLE_TILT = 7;
    public static final int STYLE_VLIST = 8;
    public static final int STYLE_SLIM = 9;
    public static final int STYLE_CAROUSEL = 10;
    public static final int STYLE_FAN = 11;
    public static final int STYLE_STAIRS = 12;
    public static final int STYLE_WHEEL = 13;
    public static final int STYLE_ZOOM = 14;

    public static final String K_STYLE = "style";
    public static final String K_WIDTH = "width_pct";
    public static final String K_HEIGHT = "height_pct";
    public static final String K_RADIUS = "radius_dp";
    public static final String K_YOFF = "y_offset_dp";
    public static final String K_SPACING = "spacing_pct";
    public static final String K_SHRINK = "shrink_pct";
    public static final String K_FADE = "fade_pct";
    public static final String K_TILT = "tilt_deg";
    public static final String K_DEPTH = "depth";
    public static final String K_LIFT = "lift_dp";
    public static final String K_INVERT = "invert_tilt";
    public static final String K_FLAT = "flat_tilt";
    public static final String K_TAP_HOME = "tap_home";
    public static final String K_BTN_ON = "btn_custom";
    public static final String K_BTN_TEXT = "btn_text";
    public static final String K_BTN_TEXT_COLOR = "btn_text_color";
    public static final String K_BTN_TEXT_SIZE = "btn_text_size";
    public static final String K_BTN_BOLD = "btn_bold";
    public static final String K_BTN_BG = "btn_bg";
    public static final String K_BTN_RADIUS = "btn_radius";
    public static final String K_BTN_W = "btn_w";
    public static final String K_BTN_H = "btn_h";
    public static final String K_BTN_PADX = "btn_padx";
    public static final String K_BTN_STROKE = "btn_stroke";
    public static final String K_BTN_STROKE_COLOR = "btn_stroke_color";
    public static final String K_BTN_SHADOW = "btn_shadow";
    public static final String K_PROTECTED = "protected_pkgs";
    public static final String K_ROOT_ON = "root_on";
    public static final String K_ROOT_FORCE = "root_force_stop";
    public static final String K_ROOT_KILLBG = "root_kill_bg";
    public static final String K_ROOT_DROP = "root_drop_caches";
    public static final String K_TOKEN = "token";
    public static final String ACTION_CLEAN = "com.example.clearallbottom.CLEAN";
    public static final String K_ICON_POPUP = "icon_popup";
    public static final String K_TRANS_ON = "trans_on";
    public static final String K_TRANS_MS = "trans_ms";
    public static final String ACTION_LOCK = "com.example.clearallbottom.LOCK";
    public static final String K_RAM_ON = "ram_on";
    public static final String K_RAM_BOTTOM = "ram_bottom";
    public static final String K_RAM_OFFSET = "ram_offset_dp";
    public static final String K_RAM_OPACITY = "ram_opacity";
    public static final String K_RAM_SWAP = "ram_swap";
    public static final String K_RAM_LOOK = "ram_look";
    public static final String K_RAM_AUTO = "ram_auto_color";
    public static final String K_RAM_COLOR = "ram_color";
    public static final String K_PIN = "pin_clear_all";
    public static final String K_CLEAR_BOTTOM = "clear_bottom_dp";
    public static final String K_GAP = "gap_pct";
    public static final String K_TILT_V = "tilt_v_deg";
    public static final String K_ROT = "rot_deg";
    public static final String K_ROT_POS = "rot_pos_pct";
    public static final String K_ROT_POS_V = "rot_pos_v_pct";

    public static final int D_STYLE = STYLE_STACK;
    public static final int D_WIDTH = 100;
    public static final int D_HEIGHT = 100;
    public static final int D_RADIUS = 0;      // 0 = leave launcher's own corners
    public static final int D_YOFF = 0;
    public static final int D_SPACING = 32;
    public static final int D_SHRINK = 7;
    public static final int D_FADE = 0;
    public static final int D_TILT = 45;
    public static final int D_DEPTH = 3;
    public static final int D_LIFT = 10;
    public static final boolean D_INVERT = false;
    public static final boolean D_FLAT = false;
    public static final boolean D_TAP_HOME = true;
    public static final boolean D_BTN_ON = true;
    public static final String D_BTN_TEXT = "";            // empty = launcher's own label
    public static final int D_BTN_TEXT_COLOR = 0xFFFFFFFF;
    public static final int D_BTN_TEXT_SIZE = 14;          // sp, 0 = stock
    public static final boolean D_BTN_BOLD = true;
    public static final int D_BTN_BG = 0xCC202020;
    public static final int D_BTN_RADIUS = 24;             // dp
    public static final int D_BTN_W = 0;                   // dp, 0 = auto
    public static final int D_BTN_H = 44;                  // dp, 0 = auto
    public static final int D_BTN_PADX = 24;               // dp, 0 = stock
    public static final int D_BTN_STROKE = 0;              // dp
    public static final int D_BTN_STROKE_COLOR = 0x66FFFFFF;
    public static final int D_BTN_SHADOW = 4;              // dp
    public static final boolean D_ROOT_ON = false;
    public static final boolean D_ROOT_FORCE = true;
    public static final boolean D_ROOT_KILLBG = false;
    public static final boolean D_ROOT_DROP = false;
    public static final boolean D_ICON_POPUP = true;
    public static final boolean D_TRANS_ON = true;
    public static final int D_TRANS_MS = 260;
    public static final boolean D_RAM_ON = true;
    public static final boolean D_RAM_BOTTOM = false;
    public static final int D_RAM_OFFSET = 12;
    public static final int D_RAM_OPACITY = 80;
    public static final boolean D_RAM_SWAP = false;
    public static final int D_RAM_LOOK = 1;
    public static final boolean D_RAM_AUTO = true;
    public static final int D_RAM_COLOR = 0xFF3DDC97;
    public static final boolean D_PIN = true;
    public static final int D_CLEAR_BOTTOM = 72;
    public static final int D_TILT_V = 0;
    public static final int D_ROT = 0;
    public static final int D_ROT_POS = 0;
    public static final int D_ROT_POS_V = 0;
    public static final int D_GAP = 100;       // % of the style's recommended gap between cards

    /**
     * Per-style defaults for settings that only some styles use out of the box. A setting the
     * user never touched falls back to these; every style can still be tuned freely.
     */
    public static int defTilt(int style) {
        return style == STYLE_COVERFLOW ? 45 : style == STYLE_TILT ? 25 : 0;
    }

    public static int defRot(int style) {
        return style == STYLE_TILT ? 7 : 0;
    }

    public static int defLift(int style) {
        return style == STYLE_STACK ? D_LIFT : 0;
    }

    /** Keys that belong to the app itself, not to a look: never saved in / changed by presets. */
    public static boolean isGlobalKey(String k) {
        return K_PROTECTED.equals(k) || K_ROOT_ON.equals(k) || K_ROOT_FORCE.equals(k)
                || K_ROOT_KILLBG.equals(k) || K_ROOT_DROP.equals(k) || K_TOKEN.equals(k);
    }
}
