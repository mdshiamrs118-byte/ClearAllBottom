package com.example.clearallbottom;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Settings app for Recents Styler. Soft-card look: a pinned live preview of the Recents
 * screen at the top, tabs below, and every setting grouped into rounded cards.
 */
public class MainActivity extends Activity {

    /** The Xposed hook replaces this to return true when the module is active. */
    static boolean isModuleActive() {
        return false;
    }

    // ---- palette ----
    private static final int BG = 0xFF1C1B1F;
    private static final int CARD = 0xFF2B2930;
    private static final int CARD_HI = 0xFF36343B;
    private static final int TEXT = 0xFFE6E1E5;
    private static final int SUB = 0xFFCAC4D0;
    private static final int MUTED = 0xFF938F99;
    private static final int ACCENT = 0xFF4FD8B4;
    private static final int ON_ACCENT = 0xFF00382B;
    private static final int TRACK = 0xFF49454F;
    private static final int DANGER = 0xFFFF8A80;
    private static final int WARN = 0xFFFFB74D;

    private static final String[] TABS = {"Style", "Cards", "Button", "Root", "RAM", "Presets"};
    /** Indexed by style id (see Prefs.STYLE_*). */
    private static final String[] STYLE_NAMES = {"Original", "Stack (old)", "Cover flow",
            "iPhone style", "List", "Grid", "Stack", "Tilt stack", "Vertical list", "Slim list",
            "Carousel", "Fan", "Stairs", "Wheel", "Dock zoom"};
    private static final String[] STYLE_DESC = {
            "The launcher's stock Recents, not customizable",
            "Cards pile up behind each other",
            "Tilted 3D cards on both sides",
            "Pile on the left, swipe away to the right",
            "Stock-like row of cards you can fully customize",
            "Four cards per page, swipe for more",
            "Overlapping deck, older apps peek out behind",
            "Deck with an angled 3D fan",
            "Cards stacked top to bottom, newest at the bottom",
            "Compact strips with app icon and name",
            "Cards swing around a ring",
            "Fanned out like a hand of cards",
            "Cards step down diagonally",
            "A rolling drum of cards, newest at the bottom",
            "Small cards that grow towards the middle"};
    /** Order the tiles are shown in (style ids). */
    private static final int[] STYLE_ORDER = {Prefs.STYLE_ORIGINAL, Prefs.STYLE_LIST,
            Prefs.STYLE_GRID, Prefs.STYLE_DECK, Prefs.STYLE_TILT, Prefs.STYLE_VLIST,
            Prefs.STYLE_SLIM, Prefs.STYLE_CAROUSEL, Prefs.STYLE_FAN, Prefs.STYLE_STAIRS,
            Prefs.STYLE_WHEEL, Prefs.STYLE_ZOOM, Prefs.STYLE_STACK, Prefs.STYLE_COVERFLOW,
            Prefs.STYLE_IPHONE};

    private SharedPreferences sp;
    private SharedPreferences meta;
    private boolean shared = true;
    private RecentsPreview preview;
    private RamView ramPreview;
    private TextView styleLabel;
    private LinearLayout content;
    private ScrollView contentScroll;
    private final List<TextView> tabViews = new ArrayList<>();
    private final List<View> styleTiles = new ArrayList<>();
    private int tab = 0;
    private Spinner presetSpinner;
    private final List<String> presetNames = new ArrayList<>();
    private static final int REQ_EXPORT = 41;
    private static final int REQ_IMPORT = 42;
    private static final int REQ_BACKUP = 43;
    private static final int REQ_RESTORE = 44;
    private static final String[] BUILTIN = {"Stock", "Stack (old)", "Cover flow", "iPhone style",
            "List", "Grid", "Stack", "Tilt stack", "Vertical list", "Slim list", "Carousel", "Fan",
            "Stairs", "Wheel", "Dock zoom"};
    private SharedPreferences.OnSharedPreferenceChangeListener prefListener;

    @SuppressWarnings({"deprecation", "WorldReadableFiles"})
    private SharedPreferences openPrefs() {
        try {
            return getSharedPreferences(Prefs.NAME, MODE_WORLD_READABLE);
        } catch (SecurityException e) {
            shared = false;
            return getSharedPreferences(Prefs.NAME, MODE_PRIVATE);
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    // ================================================================ screen
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sp = openPrefs();
        meta = getSharedPreferences("meta", MODE_PRIVATE);
        tab = Math.max(0, Math.min(TABS.length - 1, meta.getInt("tab", 0)));
        if (sp.getString(Prefs.K_TOKEN, null) == null) {
            sp.edit().putString(Prefs.K_TOKEN, UUID.randomUUID().toString()).apply();
        }
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(BG);
        page.setPadding(dp(12), dp(10), dp(12), 0);
        setContentView(page);

        // ---- title row ----
        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        titleRow.setPadding(dp(6), 0, dp(2), dp(10));
        TextView title = text("Recents Styler", 22, TEXT, true);
        titleRow.addView(title, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView adv = text("Advanced", 12, TEXT, true);
        adv.setPadding(dp(12), dp(6), dp(12), dp(6));
        adv.setBackground(round(CARD, 16));
        adv.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAdvancedDialog();
            }
        });
        LinearLayout.LayoutParams advLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        advLp.rightMargin = dp(8);
        titleRow.addView(adv, advLp);
        titleRow.addView(statusChip());
        page.addView(titleRow);

        // ---- live preview card ----
        page.addView(buildPreviewCard());

        // ---- tabs ----
        HorizontalScrollView tabScroll = new HorizontalScrollView(this);
        tabScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout tabRow = new LinearLayout(this);
        tabRow.setPadding(0, dp(12), 0, dp(10));
        for (int i = 0; i < TABS.length; i++) {
            final int idx = i;
            TextView t = text(TABS[i], 14, TEXT, false);
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(16), dp(9), dp(16), dp(9));
            t.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectTab(idx);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(8);
            tabRow.addView(t, lp);
            tabViews.add(t);
        }
        tabScroll.addView(tabRow);
        page.addView(tabScroll);

        // ---- tab content ----
        contentScroll = new ScrollView(this);
        contentScroll.setVerticalScrollBarEnabled(false);
        contentScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, 0, 0, dp(28));
        contentScroll.addView(content);
        page.addView(contentScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        prefListener = new SharedPreferences.OnSharedPreferenceChangeListener() {
            @Override
            public void onSharedPreferenceChanged(SharedPreferences p, String key) {
                if (preview != null) preview.invalidate();
                if (ramPreview != null) refreshRamPreview();
                updateStyleLabel();
            }
        };
        sp.registerOnSharedPreferenceChangeListener(prefListener);

        selectTab(tab);
    }

    private View statusChip() {
        boolean active = isModuleActive();
        final TextView chip = text(active ? "\u25CF  Active" : "\u25CF  Not active", 12,
                active ? ACCENT : WARN, true);
        chip.setPadding(dp(12), dp(6), dp(12), dp(6));
        chip.setBackground(round(CARD, 16));
        if (!active) {
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    new AlertDialog.Builder(MainActivity.this)
                            .setTitle("Module not active")
                            .setMessage("Enable it in LSPosed (scope: Trebuchet + this app), "
                                    + "then restart the launcher.")
                            .setPositiveButton("OK", null)
                            .show();
                }
            });
        }
        return chip;
    }

    private View buildPreviewCard() {
        LinearLayout card = new LinearLayout(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(round(CARD, 24));
        card.setPadding(dp(12), dp(12), dp(14), dp(12));

        preview = new RecentsPreview(this, sp);
        int h = dp(250);
        int w = Math.round(h / preview.aspect());
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(w, h);
        card.addView(preview, plp);

        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);
        right.setPadding(dp(14), 0, 0, 0);
        TextView cap = text("LIVE PREVIEW", 11, ACCENT, true);
        cap.setLetterSpacing(0.12f);
        right.addView(cap);
        styleLabel = text("", 18, TEXT, true);
        styleLabel.setPadding(0, dp(4), 0, dp(4));
        right.addView(styleLabel);
        right.addView(text("Swipe to browse the cards. Tap the phone for full screen.",
                12, MUTED, false));

        Button restart = makeButton("Restart launcher", false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                runRoot("am force-stop com.android.launcher3", "Restarting launcher...");
            }
        });
        LinearLayout.LayoutParams rb = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(42));
        rb.topMargin = dp(14);
        right.addView(restart, rb);
        card.addView(right, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        preview.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openBigPreview();
            }
        });
        updateStyleLabel();
        return card;
    }


    /** Full-screen preview. Swipe works here too; the card position carries back. */
    private void openBigPreview() {
        final Dialog dlg = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xF2101014);
        final RecentsPreview big = new RecentsPreview(this, sp);
        big.setScroll(preview.getScroll());
        android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
        int h = dm.heightPixels - dp(110);
        int w = Math.round(h / big.aspect());
        if (w > dm.widthPixels - dp(24)) {
            w = dm.widthPixels - dp(24);
            h = Math.round(w * big.aspect());
        }
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(w, h, Gravity.CENTER);
        root.addView(big, lp);

        TextView hint = text("Swipe left or right to browse the cards", 12, SUB, false);
        FrameLayout.LayoutParams hlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        hlp.bottomMargin = dp(28);
        root.addView(hint, hlp);

        TextView close = text("\u2715", 18, TEXT, true);
        close.setGravity(Gravity.CENTER);
        close.setBackground(round(CARD, 22));
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(dp(44), dp(44),
                Gravity.TOP | Gravity.END);
        clp.topMargin = dp(32);
        clp.rightMargin = dp(16);
        root.addView(close, clp);
        View.OnClickListener dismiss = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
            }
        };
        close.setOnClickListener(dismiss);
        root.setOnClickListener(dismiss);

        dlg.setContentView(root);
        dlg.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(android.content.DialogInterface d) {
                preview.setScroll(big.getScroll());
            }
        });
        dlg.show();
    }

    private void updateStyleLabel() {
        if (styleLabel == null) return;
        int s = sp.getInt(Prefs.K_STYLE, Prefs.D_STYLE);
        if (s < 0 || s >= STYLE_NAMES.length) s = 0;
        styleLabel.setText(STYLE_NAMES[s]);
    }

    /** The style whose own settings page is open (-1 = none). */
    private int subStyle = -1;

    private static String styleHint(int id) {
        switch (id) {
            case Prefs.STYLE_WHEEL:
                return "Cards roll around a drum. The curve sets how quickly rows bend away; "
                        + "shrinking and dimming fade the rows towards the edges.";
            case Prefs.STYLE_VLIST:
                return "Strips of each card stacked top to bottom. Choose how much of every card "
                        + "shows and how the strips are spaced; negative spacing overlaps them.";
            case Prefs.STYLE_SLIM:
                return "One row per app with only icon, name and a close button. The row takes "
                        + "a tint from the app's own color.";
            case Prefs.STYLE_STAIRS:
                return "Each card steps sideways and up or down from the one before it. Negative "
                        + "steps flip the direction.";
            case Prefs.STYLE_ZOOM:
                return "A dock of small cards that magnify towards the middle. Spread sets how "
                        + "many neighbours are enlarged.";
            case Prefs.STYLE_TILT:
                return "A deck whose cards turn away from the middle. Peek and sweep set how far "
                        + "older and newer cards sit from the front one; the tilt angles are in "
                        + "Card options.";
            default:
                return "";
        }
    }

    private void openStylePage(int id) {
        subStyle = id;
        ramPreview = null;
        presetSpinner = null;
        styleTiles.clear();
        content.removeAllViews();
        if (contentScroll != null) contentScroll.scrollTo(0, 0);
        buildStylePage(id);
    }

    private void buildStylePage(final int id) {
        LinearLayout c = newCard();
        TextView back = text("\u2039  Back to styles", 14, ACCENT, true);
        back.setPadding(0, dp(4), 0, dp(10));
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectTab(tab);
            }
        });
        c.addView(back);
        cardTitle(c, STYLE_NAMES[id] + " options");
        note(c, styleHint(id));
        Layouts.Opt[] opts = Layouts.options(id);
        for (Layouts.Opt o : opts) {
            if (o.toggle) toggle(c, o.key, o.label, null, o.def == 1);
            else slider(c, o.key, o.label, o.min, o.max, o.def, o.unit, null);
        }
        c = newCard();
        addButton(c, makeButton("Reset these options", false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                SharedPreferences.Editor ed = sp.edit();
                for (Layouts.Opt o : Layouts.options(id)) ed.remove(o.key);
                ed.apply();
                openStylePage(id);
            }
        }));
    }

    @Override
    public void onBackPressed() {
        if (subStyle >= 0) {
            selectTab(tab);
        } else {
            super.onBackPressed();
        }
    }

    private void selectTab(int idx) {
        subStyle = -1;
        tab = idx;
        meta.edit().putInt("tab", idx).apply();
        for (int i = 0; i < tabViews.size(); i++) {
            TextView t = tabViews.get(i);
            boolean on = i == idx;
            t.setBackground(round(on ? ACCENT : CARD, 18));
            t.setTextColor(on ? ON_ACCENT : TEXT);
            t.setTypeface(null, on ? Typeface.BOLD : Typeface.NORMAL);
        }
        ramPreview = null;
        presetSpinner = null;
        styleTiles.clear();
        content.removeAllViews();
        if (contentScroll != null) contentScroll.scrollTo(0, 0);
        addBanners();
        switch (idx) {
            case 0: buildStyleTab(); break;
            case 1: buildCardsTab(); break;
            case 2: buildButtonTab(); break;
            case 3: buildRootTab(); break;
            case 4: buildRamTab(); break;
            default: buildPresetsTab(); break;
        }
    }

    private void addBanners() {
        if (!shared) {
            LinearLayout c = newCard();
            c.addView(text("Settings can't be shared with the launcher yet", 14, DANGER, true));
            TextView t = text("Enable the module in LSPosed, reopen this app, and set things "
                    + "again.", 12, SUB, false);
            t.setPadding(0, dp(4), 0, 0);
            c.addView(t);
        }
        if (!isModuleActive()) {
            LinearLayout c = newCard();
            c.addView(text("Module not active", 14, WARN, true));
            TextView t = text("Enable it in LSPosed (scope: Trebuchet + this app), then "
                    + "restart the launcher.", 12, SUB, false);
            t.setPadding(0, dp(4), 0, 0);
            c.addView(t);
        }
    }

    // ================================================================ tabs
    private void buildStyleTab() {
        LinearLayout c = newCard();
        cardTitle(c, "Recents style");
        int current = sp.getInt(Prefs.K_STYLE, Prefs.D_STYLE);
        for (int row = 0; row < (STYLE_ORDER.length + 1) / 2; row++) {
            LinearLayout r = new LinearLayout(this);
            for (int col = 0; col < 2; col++) {
                if (row * 2 + col >= STYLE_ORDER.length) {
                    LinearLayout.LayoutParams fl = new LinearLayout.LayoutParams(0, 1, 1f);
                    fl.leftMargin = dp(5);
                    r.addView(new View(this), fl);
                    continue;
                }
                final int idx = STYLE_ORDER[row * 2 + col];
                LinearLayout tile = new LinearLayout(this);
                tile.setOrientation(LinearLayout.HORIZONTAL);
                tile.setPadding(dp(12), dp(12), dp(6), dp(12));
                LinearLayout texts = new LinearLayout(this);
                texts.setOrientation(LinearLayout.VERTICAL);
                texts.addView(text(STYLE_NAMES[idx], 15, TEXT, true));
                TextView d = text(STYLE_DESC[idx], 11, SUB, false);
                d.setPadding(0, dp(3), 0, 0);
                texts.addView(d);
                tile.addView(texts, new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                if (Layouts.options(idx).length > 0) {
                    // a pencil opens the style's own settings page
                    TextView pencil = text("\u270E", 18, TEXT, false);
                    pencil.setGravity(Gravity.CENTER);
                    pencil.setPadding(dp(10), dp(4), dp(10), dp(4));
                    pencil.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            sp.edit().putInt(Prefs.K_STYLE, idx).apply();
                            openStylePage(idx);
                        }
                    });
                    LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT, 0f);
                    pl.gravity = Gravity.TOP;
                    tile.addView(pencil, pl);
                }
                tile.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        sp.edit().putInt(Prefs.K_STYLE, idx).apply();
                        paintStyleTiles(idx);
                    }
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.MATCH_PARENT, 1f);
                if (col == 0) lp.rightMargin = dp(5); else lp.leftMargin = dp(5);
                r.addView(tile, lp);
                styleTiles.add(tile);
            }
            LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rl.topMargin = dp(10);
            c.addView(r, rl);
        }
        paintStyleTiles(current);

        c = newCard();
        cardTitle(c, "Touch");
        toggle(c, Prefs.K_TAP_HOME, "Tap empty space to go home", null, Prefs.D_TAP_HOME);
        toggle(c, Prefs.K_ICON_POPUP, "App icon popup",
                "Tap an app icon for freeform, split screen, app info and lock",
                Prefs.D_ICON_POPUP);
    }

    private void paintStyleTiles(int selected) {
        for (int i = 0; i < styleTiles.size(); i++) {
            View t = styleTiles.get(i);
            GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(dp(16));
            if (STYLE_ORDER[i] == selected) {
                g.setColor(0xFF1F4A3F);
                g.setStroke(dp(2), ACCENT);
            } else {
                g.setColor(CARD_HI);
                g.setStroke(dp(2), CARD_HI);
            }
            t.setBackground(g);
        }
    }

    private void buildCardsTab() {
        final int curStyle = sp.getInt(Prefs.K_STYLE, Prefs.D_STYLE);
        LinearLayout card = newCard();
        cardTitle(card, "Card options");

        LinearLayout c = section(card, "Size and shape", "Width, height, corners and position");
        slider(c, Prefs.K_WIDTH, "Card width", 50, 150, Prefs.D_WIDTH, "%", null);
        slider(c, Prefs.K_HEIGHT, "Card height", 50, 150, Prefs.D_HEIGHT, "%", null);
        slider(c, Prefs.K_RADIUS, "Corner roundness", 0, 64, Prefs.D_RADIUS, " dp", "Stock");
        slider(c, Prefs.K_YOFF, "Move cards up / down", -150, 150, Prefs.D_YOFF, " dp", null);

        c = section(card, "Transition", "Animation from the stock size");
        toggle(c, Prefs.K_TRANS_ON, "Smooth transition",
                "Animate from stock size to custom size (off = custom size right away)",
                Prefs.D_TRANS_ON);
        slider(c, Prefs.K_TRANS_MS, "Duration", 100, 800, Prefs.D_TRANS_MS, " ms", null);

        c = section(card, "Gaps", "Space between neighbouring cards");
        slider(c, Prefs.K_SPACING, "Horizontal gap", 0, 100, Prefs.D_SPACING, "%", null);
        slider(c, Prefs.K_GAP, "Vertical gap", 0, 250, Prefs.D_GAP, "%", null);
        note(c, "Horizontal gap spaces cards sideways, Vertical gap spaces them up and down. "
                + "They work in every style (32% and 100% are the designed defaults): for "
                + "example Horizontal gap widens a List or Carousel, Vertical gap spreads a "
                + "Vertical list, Wheel or Stairs.");

        c = section(card, "Stack layout", "How the cards behind the front one look");
        note(c, "Not used by the Original style. Lift is used by every style except Grid.");
        slider(c, Prefs.K_SHRINK, "Back cards shrink", 0, 25, Prefs.D_SHRINK, "% per step", null);
        slider(c, Prefs.K_FADE, "Back cards fade", 0, 50, Prefs.D_FADE, "% per step", null);
        slider(c, Prefs.K_DEPTH, "Cards visible each side", 1, 6, Prefs.D_DEPTH, "", null);
        slider(c, Prefs.K_LIFT, "Lift of back cards", 0, 40, Prefs.defLift(curStyle), " dp", null);

        c = section(card, "Tilt and rotation", "3D tilt and rotation of the cards, every style");
        note(c, "Angles go both ways: negative turns the cards the other way. "
                + "Cards further from the middle are turned more, up to the full angle.");
        slider(c, Prefs.K_TILT, "Horizontal tilt angle", -100, 100,
                Prefs.defTilt(curStyle), "\u00B0", null);
        slider(c, Prefs.K_TILT_V, "Vertical tilt angle", -100, 100, Prefs.D_TILT_V,
                "\u00B0", null);
        slider(c, Prefs.K_ROT, "Rotate angle", -100, 100, Prefs.defRot(curStyle), "\u00B0",
                null);
        slider(c, Prefs.K_ROT_POS, "Rotate horizontal position", -100, 100,
                Prefs.D_ROT_POS, "%", "Center");
        slider(c, Prefs.K_ROT_POS_V, "Rotate vertical position", -100, 100,
                Prefs.D_ROT_POS_V, "%", "Center");
        note(c, "Where the rotation turns around: horizontally from the left edge of the card "
                + "(-100) to its right edge (100), vertically from the top edge (-100) to the "
                + "bottom edge (100).");
        toggle(c, Prefs.K_FLAT, "Flat horizontal tilt, no 3D",
                "Use this if the side cards look black", Prefs.D_FLAT);
    }

    /**
     * A collapsible sub-section inside a card: a tappable header row and a body that starts
     * collapsed. Returns the body to add rows to.
     */
    private LinearLayout section(LinearLayout card, String title, String sub) {
        if (card.getChildCount() > 1) {
            View line = new View(this);
            line.setBackgroundColor(0x1FFFFFFF);
            LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
            ll.topMargin = dp(4);
            card.addView(line, ll);
        }
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(0, dp(12), 0, dp(12));
        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(text(title, 15, TEXT, true));
        if (sub != null) {
            TextView st = text(sub, 11, SUB, false);
            st.setPadding(0, dp(2), 0, 0);
            texts.addView(st);
        }
        head.addView(texts, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final TextView arrow = text("\u25B8", 18, SUB, true);
        head.addView(arrow);
        card.addView(head, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setVisibility(View.GONE);
        // placeholder so the first row gets no divider but the following ones do
        body.addView(new View(this), new LinearLayout.LayoutParams(1, 0));
        card.addView(body, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        head.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean open = body.getVisibility() != View.VISIBLE;
                body.setVisibility(open ? View.VISIBLE : View.GONE);
                arrow.setText(open ? "\u25BE" : "\u25B8");
            }
        });
        return body;
    }

    private void buildButtonTab() {
        LinearLayout c = newCard();
        cardTitle(c, "Position");
        toggle(c, Prefs.K_PIN, "Pin to bottom-center", "Always visible", Prefs.D_PIN);
        slider(c, Prefs.K_CLEAR_BOTTOM, "Distance from bottom", 0, 250,
                Prefs.D_CLEAR_BOTTOM, " dp", null);

        c = newCard();
        cardTitle(c, "Look");
        toggle(c, Prefs.K_BTN_ON, "Use custom look", null, Prefs.D_BTN_ON);
        textRow(c, Prefs.K_BTN_TEXT, "Label (empty = default)");
        colorRow(c, Prefs.K_BTN_TEXT_COLOR, "Text color", Prefs.D_BTN_TEXT_COLOR, false);
        slider(c, Prefs.K_BTN_TEXT_SIZE, "Text size", 0, 30, Prefs.D_BTN_TEXT_SIZE, " sp", "Stock");
        toggle(c, Prefs.K_BTN_BOLD, "Bold text", null, Prefs.D_BTN_BOLD);
        colorRow(c, Prefs.K_BTN_BG, "Background color and opacity", Prefs.D_BTN_BG, true);

        c = newCard();
        cardTitle(c, "Shape");
        slider(c, Prefs.K_BTN_RADIUS, "Corner roundness", 0, 60, Prefs.D_BTN_RADIUS, " dp", null);
        slider(c, Prefs.K_BTN_W, "Width", 0, 300, Prefs.D_BTN_W, " dp", "Auto");
        slider(c, Prefs.K_BTN_H, "Height", 0, 120, Prefs.D_BTN_H, " dp", "Auto");
        slider(c, Prefs.K_BTN_PADX, "Side padding", 0, 60, Prefs.D_BTN_PADX, " dp", "Stock");
        slider(c, Prefs.K_BTN_STROKE, "Border width", 0, 6, Prefs.D_BTN_STROKE, " dp", "None");
        colorRow(c, Prefs.K_BTN_STROKE_COLOR, "Border color", Prefs.D_BTN_STROKE_COLOR, true);
        slider(c, Prefs.K_BTN_SHADOW, "Shadow", 0, 16, Prefs.D_BTN_SHADOW, " dp", "None");
    }

    private void buildRootTab() {
        LinearLayout c = newCard();
        cardTitle(c, "Clear all actions");
        note(c, "These need root.");
        toggle(c, Prefs.K_ROOT_ON, "Root clean when clearing", null, Prefs.D_ROOT_ON);
        toggle(c, Prefs.K_ROOT_FORCE, "Force-stop cleared apps", null, Prefs.D_ROOT_FORCE);
        toggle(c, Prefs.K_ROOT_KILLBG, "Kill other background processes", null,
                Prefs.D_ROOT_KILLBG);
        toggle(c, Prefs.K_ROOT_DROP, "Free cached memory", "Drop caches", Prefs.D_ROOT_DROP);

        c = newCard();
        cardTitle(c, "Protected apps");
        final Button prot = makeButton("", false, null);
        setProtectedLabel(prot);
        prot.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showProtectedDialog(prot);
            }
        });
        addButton(c, prot);
        note(c, "Protected apps stay in Recents when you tap Clear all and are never "
                + "force-stopped. Swiping a protected card away still removes it.");

        c = newCard();
        cardTitle(c, "Tools");
        addButton(c, makeButton("Enable freeform windows (reboot after)", false,
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        runRoot("settings put global enable_freeform_support 1; "
                                        + "settings put global force_resizable_activities 1; "
                                        + "settings put global freeform_window_management 1",
                                "Freeform enabled. Reboot for it to take effect.");
                    }
                }));
        addButton(c, makeButton("Test root access", false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                testRoot();
            }
        }));
    }

    private List<RamView> ramDemos = new ArrayList<>();
    private List<View> ramRows = new ArrayList<>();

    private void buildRamTab() {
        ramDemos = new ArrayList<>();
        ramRows = new ArrayList<>();
        LinearLayout c = newCard();
        cardTitle(c, "RAM info on Recents");
        toggle(c, Prefs.K_RAM_ON, "Show RAM used / free / total", null, Prefs.D_RAM_ON);
        ramPreview = new RamView(this);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.gravity = Gravity.CENTER_HORIZONTAL;
        rlp.topMargin = dp(10);
        rlp.bottomMargin = dp(6);
        c.addView(ramPreview, rlp);
        toggle(c, Prefs.K_RAM_SWAP, "Also show swap / zram", null, Prefs.D_RAM_SWAP);

        c = newCard();
        cardTitle(c, "Look");
        note(c, "Tap a look to use it.");
        for (int i = 0; i < RamLooks.COUNT; i++) {
            final int look = i;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(dp(14), dp(12), dp(14), dp(12));
            row.addView(text(RamLooks.NAMES[i], 14, TEXT, true));
            TextView ds = text(RamLooks.DESCS[i], 11, SUB, false);
            ds.setPadding(0, dp(2), 0, dp(10));
            row.addView(ds);
            RamView demo = new RamView(this, true, i);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dlp.gravity = Gravity.CENTER_HORIZONTAL;
            row.addView(demo, dlp);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    sp.edit().putInt(Prefs.K_RAM_LOOK, look).apply();
                    refreshRamPreview();
                }
            });
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rowLp.topMargin = dp(10);
            c.addView(row, rowLp);
            ramDemos.add(demo);
            ramRows.add(row);
        }

        c = newCard();
        cardTitle(c, "Position and color");
        toggle(c, Prefs.K_RAM_BOTTOM, "Show at the bottom", "Instead of the top",
                Prefs.D_RAM_BOTTOM);
        slider(c, Prefs.K_RAM_OFFSET, "Distance from the edge", 0, 200, Prefs.D_RAM_OFFSET,
                " dp", null);
        slider(c, Prefs.K_RAM_OPACITY, "Background opacity", 10, 100, Prefs.D_RAM_OPACITY, "%",
                null);
        toggle(c, Prefs.K_RAM_AUTO, "Color by usage",
                "Green, amber or red depending on how full memory is", Prefs.D_RAM_AUTO);
        colorRow(c, Prefs.K_RAM_COLOR, "Fixed color (when the switch above is off)",
                Prefs.D_RAM_COLOR, false);
        refreshRamPreview();
    }

    private void buildPresetsTab() {
        LinearLayout c = newCard();
        cardTitle(c, "Presets");
        FrameLayout box = new FrameLayout(this);
        box.setBackground(round(CARD_HI, 14));
        presetSpinner = new Spinner(this);
        presetSpinner.setBackground(null);
        presetSpinner.setPadding(dp(8), 0, dp(36), 0);
        box.addView(presetSpinner, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48)));
        TextView arrow = text("\u25BE", 16, SUB, false);
        FrameLayout.LayoutParams alp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.END | Gravity.CENTER_VERTICAL);
        alp.rightMargin = dp(16);
        box.addView(arrow, alp);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = dp(8);
        c.addView(box, blp);
        refreshPresetList(null);

        LinearLayout row1 = buttonRow(c);
        row1.addView(rowButton("Load", true, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                loadSelectedPreset();
            }
        }), rowLp(true));
        row1.addView(rowButton("Save as...", false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveCurrentAsPreset();
            }
        }), rowLp(true));
        row1.addView(rowButton("Delete", false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                deleteSelectedPreset();
            }
        }), rowLp(false));

        LinearLayout row2 = buttonRow(c);
        row2.addView(rowButton("Export", false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("application/json");
                i.putExtra(Intent.EXTRA_TITLE, "recents-styler-presets.json");
                startActivityForResult(i, REQ_EXPORT);
            }
        }), rowLp(true));
        row2.addView(rowButton("Import", false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("*/*");
                startActivityForResult(i, REQ_IMPORT);
            }
        }), rowLp(false));

        c = newCard();
        cardTitle(c, "Backup");
        note(c, "Saves everything in one file: all settings, protected apps, your presets and "
                + "slider limits. Restoring replaces what is on this phone now.");
        LinearLayout row3 = buttonRow(c);
        row3.addView(rowButton("Back up all", true, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("application/json");
                i.putExtra(Intent.EXTRA_TITLE, "recents-styler-backup.json");
                startActivityForResult(i, REQ_BACKUP);
            }
        }), rowLp(true));
        row3.addView(rowButton("Restore", false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("*/*");
                startActivityForResult(i, REQ_RESTORE);
            }
        }), rowLp(false));

        c = newCard();
        cardTitle(c, "Reset");
        addButton(c, makeButton("Reset to defaults", false, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(MainActivity.this)
                        .setTitle("Reset to defaults?")
                        .setMessage("Your look and layout settings go back to their defaults. "
                                + "Protected apps and root options are kept.")
                        .setPositiveButton("Reset", new android.content.DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(android.content.DialogInterface d, int w) {
                                SharedPreferences.Editor ed = sp.edit();
                                for (String k : new ArrayList<>(sp.getAll().keySet())) {
                                    if (!Prefs.isGlobalKey(k)) ed.remove(k);
                                }
                                ed.apply();
                                recreate();
                            }
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            }
        }));
        note(c, "Changes apply live: just open Recents again. Corner roundness 'Stock' keeps "
                + "the launcher's own corners; values above stock round the cards more.");
    }

    // ================================================================ building blocks
    private TextView text(String s, int sizeSp, int color, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(s);
        tv.setTextSize(sizeSp);
        tv.setTextColor(color);
        if (bold) tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return tv;
    }

    private GradientDrawable round(int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    private LinearLayout newCard() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(round(CARD, 24));
        c.setPadding(dp(18), dp(16), dp(18), dp(16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        content.addView(c, lp);
        return c;
    }

    private void cardTitle(LinearLayout card, String s) {
        TextView t = text(s, 13, ACCENT, true);
        t.setPadding(0, 0, 0, dp(2));
        card.addView(t);
    }

    private void note(LinearLayout card, String s) {
        TextView t = text(s, 12, MUTED, false);
        t.setPadding(0, dp(8), 0, 0);
        card.addView(t);
    }

    /** Thin line between rows, except directly under the card title. */
    private void divider(LinearLayout card) {
        if (card.getChildCount() <= 1) return;
        View v = new View(this);
        v.setBackgroundColor(0x1FFFFFFF);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        lp.topMargin = dp(8);
        lp.bottomMargin = dp(8);
        card.addView(v, lp);
    }

    private Button makeButton(String label, boolean filled, View.OnClickListener l) {
        Button b = new Button(this);
        b.setAllCaps(false);
        b.setText(label);
        b.setTextSize(14);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        b.setTextColor(filled ? ON_ACCENT : TEXT);
        b.setStateListAnimator(null);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setPadding(dp(14), 0, dp(14), 0);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF),
                round(filled ? ACCENT : CARD_HI, 22), null));
        if (l != null) b.setOnClickListener(l);
        return b;
    }

    private void addButton(LinearLayout card, Button b) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(46));
        lp.topMargin = dp(10);
        card.addView(b, lp);
    }

    private LinearLayout buttonRow(LinearLayout card) {
        LinearLayout row = new LinearLayout(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(46));
        lp.topMargin = dp(10);
        card.addView(row, lp);
        return row;
    }

    private Button rowButton(String label, boolean filled, View.OnClickListener l) {
        return makeButton(label, filled, l);
    }

    private LinearLayout.LayoutParams rowLp(boolean gap) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        if (gap) lp.rightMargin = dp(8);
        return lp;
    }

    /** Slider ranges as built in the app, and their labels, filled in as the tabs are built. */
    private final Map<String, int[]> sliderRanges = new LinkedHashMap<>();
    private final Map<String, String> sliderLabels = new LinkedHashMap<>();

    private int rangeMin(String key, int def) {
        return meta.getInt("rmin_" + key, def);
    }

    private int rangeMax(String key, int def) {
        return meta.getInt("rmax_" + key, def);
    }

    private void slider(LinearLayout card, final String key, final String label,
                        final int origMin, int origMax, int def, final String unit,
                        final String zeroLabel) {
        sliderRanges.put(key, new int[]{origMin, origMax});
        sliderLabels.put(key, label);
        int lo = rangeMin(key, origMin), hi = rangeMax(key, origMax);
        if (hi <= lo) {
            lo = origMin;
            hi = origMax;
        }
        final int min = lo;
        int max = hi;
        divider(card);
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(text(label, 14, TEXT, false), new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final TextView val = text("", 13, ACCENT, true);
        val.setPadding(dp(10), dp(3), dp(10), dp(3));
        val.setBackground(round(0xFF1F4A3F, 12));
        head.addView(val);
        card.addView(head);

        SeekBar sb = new SeekBar(this);
        sb.setMax(max - min);
        int value = sp.getInt(key, def);
        sb.setProgress(Math.max(0, Math.min(max - min, value - min)));
        sb.setProgressTintList(ColorStateList.valueOf(ACCENT));
        sb.setThumbTintList(ColorStateList.valueOf(ACCENT));
        sb.setProgressBackgroundTintList(ColorStateList.valueOf(TRACK));
        val.setText(describe(value, unit, zeroLabel));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                int v = progress + min;
                val.setText(describe(v, unit, zeroLabel));
                if (fromUser) sp.edit().putInt(key, v).apply();
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
                sp.edit().putInt(key, bar.getProgress() + min).apply();
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(6);
        card.addView(sb, lp);
    }

    /** Builds every tab that has sliders once, off screen, so all of them are known. */
    private void collectSliders() {
        LinearLayout savedContent = content;
        RamView savedRam = ramPreview;
        List<RamView> savedDemos = ramDemos;
        List<View> savedRows = ramRows;
        content = new LinearLayout(this);
        try {
            buildCardsTab();
            buildButtonTab();
            buildRamTab();
            for (int st : STYLE_ORDER) {
                if (Layouts.options(st).length > 0) buildStylePage(st);
            }
        } finally {
            content = savedContent;
            ramPreview = savedRam;
            ramDemos = savedDemos;
            ramRows = savedRows;
        }
    }

    private void showAdvancedDialog() {
        collectSliders();
        final List<String> keys = new ArrayList<>(sliderRanges.keySet());
        final EditText[] mins = new EditText[keys.size()];
        final EditText[] maxs = new EditText[keys.size()];

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(8), dp(20), dp(8));
        TextView intro = text("Set the lowest and highest value of every slider. "
                + "Values you already saved are kept.", 12, SUB, false);
        intro.setPadding(0, 0, 0, dp(6));
        box.addView(intro);
        for (int i = 0; i < keys.size(); i++) {
            String k = keys.get(i);
            int[] o = sliderRanges.get(k);
            box.addView(text(sliderLabels.get(k), 14, TEXT, true));
            TextView orig = text("Default range " + o[0] + " to " + o[1], 11, SUB, false);
            box.addView(orig);
            LinearLayout row = new LinearLayout(this);
            row.setPadding(0, dp(4), 0, dp(12));
            mins[i] = rangeField("Min", rangeMin(k, o[0]));
            maxs[i] = rangeField("Max", rangeMax(k, o[1]));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.rightMargin = dp(8);
            row.addView(mins[i], lp);
            row.addView(maxs[i], new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            box.addView(row);
        }
        ScrollView sv = new ScrollView(this);
        sv.addView(box);

        AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle("Advanced: slider limits")
                .setView(sv)
                .setPositiveButton("Save", null)
                .setNeutralButton("Reset all", null)
                .setNegativeButton("Cancel", null)
                .create();
        dlg.show();
        final AlertDialog fd = dlg;
        dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                SharedPreferences.Editor ed = meta.edit();
                for (int i = 0; i < keys.size(); i++) {
                    String k = keys.get(i);
                    int[] o = sliderRanges.get(k);
                    int lo, hi;
                    try {
                        lo = Integer.parseInt(mins[i].getText().toString().trim());
                        hi = Integer.parseInt(maxs[i].getText().toString().trim());
                    } catch (NumberFormatException e) {
                        Toast.makeText(MainActivity.this, "\"" + sliderLabels.get(k)
                                + "\": enter whole numbers", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (hi <= lo) {
                        Toast.makeText(MainActivity.this, "\"" + sliderLabels.get(k)
                                + "\": max must be higher than min", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (lo == o[0]) ed.remove("rmin_" + k); else ed.putInt("rmin_" + k, lo);
                    if (hi == o[1]) ed.remove("rmax_" + k); else ed.putInt("rmax_" + k, hi);
                }
                ed.apply();
                fd.dismiss();
                selectTab(tab);
            }
        });
        dlg.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                SharedPreferences.Editor ed = meta.edit();
                for (String k : keys) {
                    ed.remove("rmin_" + k);
                    ed.remove("rmax_" + k);
                }
                ed.apply();
                fd.dismiss();
                selectTab(tab);
            }
        });
    }

    private EditText rangeField(String hint, int value) {
        EditText e = new EditText(this);
        e.setSingleLine(true);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED);
        e.setHint(hint);
        e.setText(String.valueOf(value));
        e.setTextSize(14);
        return e;
    }

    private String describe(int v, String unit, String zeroLabel) {
        if (v == 0 && zeroLabel != null) return zeroLabel;
        return v + unit;
    }

    private void toggle(LinearLayout card, final String key, String label, String desc,
                        boolean def) {
        divider(card);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.addView(text(label, 14, TEXT, false));
        if (desc != null) {
            TextView d = text(desc, 12, MUTED, false);
            d.setPadding(0, dp(2), 0, 0);
            labels.addView(d);
        }
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        llp.rightMargin = dp(12);
        row.addView(labels, llp);

        final Switch sw = new Switch(this);
        int[][] states = {{android.R.attr.state_checked}, {}};
        sw.setThumbTintList(new ColorStateList(states, new int[]{0xFFFFFFFF, 0xFFCAC4D0}));
        sw.setTrackTintList(new ColorStateList(states, new int[]{ACCENT, TRACK}));
        sw.setChecked(sp.getBoolean(key, def));
        sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton b, boolean checked) {
                sp.edit().putBoolean(key, checked).apply();
            }
        });
        row.addView(sw);
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sw.toggle();
            }
        });
        row.setMinimumHeight(dp(40));
        card.addView(row);
    }

    private void textRow(LinearLayout card, final String key, String label) {
        divider(card);
        card.addView(text(label, 14, TEXT, false));
        EditText et = new EditText(this);
        et.setSingleLine(true);
        et.setHint("Clear all");
        et.setHintTextColor(MUTED);
        et.setTextColor(TEXT);
        et.setTextSize(14);
        et.setBackground(round(CARD_HI, 14));
        et.setPadding(dp(14), dp(10), dp(14), dp(10));
        et.setText(sp.getString(key, ""));
        et.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable e) {
                sp.edit().putString(key, e.toString()).apply();
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        card.addView(et, lp);
    }

    private void colorRow(LinearLayout card, final String key, final String label,
                          final int def, final boolean alpha) {
        divider(card);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(40));
        row.addView(text(label, 14, TEXT, false), new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final View swatch = new View(this);
        paintSwatch(swatch, sp.getInt(key, def));
        row.addView(swatch, new LinearLayout.LayoutParams(dp(48), dp(30)));
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showColorDialog(key, label, def, alpha, swatch);
            }
        });
        card.addView(row);
    }

    private void refreshRamPreview() {
        if (ramPreview == null) return;
        int op = sp.getInt(Prefs.K_RAM_OPACITY, Prefs.D_RAM_OPACITY);
        boolean sw = sp.getBoolean(Prefs.K_RAM_SWAP, Prefs.D_RAM_SWAP);
        int look = sp.getInt(Prefs.K_RAM_LOOK, Prefs.D_RAM_LOOK);
        boolean auto = sp.getBoolean(Prefs.K_RAM_AUTO, Prefs.D_RAM_AUTO);
        int col = sp.getInt(Prefs.K_RAM_COLOR, Prefs.D_RAM_COLOR);
        ramPreview.configure(op, sw, look, auto, col);
        for (int i = 0; i < ramDemos.size(); i++) {
            ramDemos.get(i).configure(op, sw, i, auto, col);
            GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(dp(16));
            g.setColor(i == look ? 0xFF1F4A3F : CARD_HI);
            g.setStroke(dp(2), i == look ? ACCENT : CARD_HI);
            ramRows.get(i).setBackground(g);
        }
        ramPreview.setVisibility(sp.getBoolean(Prefs.K_RAM_ON, Prefs.D_RAM_ON)
                ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (ramPreview != null) ramPreview.refresh();
    }

    @Override
    protected void onDestroy() {
        if (sp != null && prefListener != null) {
            sp.unregisterOnSharedPreferenceChangeListener(prefListener);
        }
        super.onDestroy();
    }

    // ================================================================ color picker
    private void paintSwatch(View swatch, int color) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(6));
        g.setStroke(dp(1), 0xFF9E9E9E);
        swatch.setBackground(g);
    }

    private void showColorDialog(final String key, String label, int def, boolean alpha,
                                 final View swatch) {
        int cur = sp.getInt(key, def);
        final int[] c = {Color.alpha(cur), Color.red(cur), Color.green(cur), Color.blue(cur)};
        if (!alpha) c[0] = 255;

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(12), dp(20), dp(4));

        final View preview = new View(this);
        box.addView(preview, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48)));
        final TextView hex = new TextView(this);
        hex.setTextColor(0xFFBDBDBD);
        hex.setTextSize(12);
        hex.setPadding(0, dp(4), 0, dp(6));
        box.addView(hex);

        final Runnable update = new Runnable() {
            @Override
            public void run() {
                int col = Color.argb(c[0], c[1], c[2], c[3]);
                paintSwatch(preview, col);
                hex.setText(String.format("#%08X", col));
            }
        };

        final SeekBar[] bars = new SeekBar[4];
        String[] names = {"Opacity", "Red", "Green", "Blue"};
        for (int i = 0; i < 4; i++) {
            if (i == 0 && !alpha) continue;
            final int idx = i;
            TextView t = new TextView(this);
            t.setText(names[i]);
            t.setTextColor(Color.WHITE);
            t.setTextSize(13);
            box.addView(t);
            SeekBar sb = new SeekBar(this);
            sb.setMax(255);
            sb.setProgress(c[i]);
            sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar b, int progress, boolean fromUser) {
                    c[idx] = progress;
                    update.run();
                }

                @Override
                public void onStartTrackingTouch(SeekBar b) {
                }

                @Override
                public void onStopTrackingTouch(SeekBar b) {
                }
            });
            bars[i] = sb;
            box.addView(sb);
        }

        // quick presets
        int[] presets = {0xFFFFFFFF, 0xFF000000, 0xFF9E9E9E, 0xFFF44336, 0xFFFF9800, 0xFFFFEB3B,
                0xFF4CAF50, 0xFF009688, 0xFF2196F3, 0xFF9C27B0, 0xFFE91E63};
        LinearLayout strip = new LinearLayout(this);
        strip.setPadding(0, dp(10), 0, dp(6));
        for (final int pcol : presets) {
            View sw = new View(this);
            paintSwatch(sw, pcol);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(34), dp(34));
            lp.rightMargin = dp(8);
            sw.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    c[1] = Color.red(pcol);
                    c[2] = Color.green(pcol);
                    c[3] = Color.blue(pcol);
                    for (int k = 1; k < 4; k++) if (bars[k] != null) bars[k].setProgress(c[k]);
                    update.run();
                }
            });
            strip.addView(sw, lp);
        }
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.addView(strip);
        box.addView(hs);

        update.run();
        new AlertDialog.Builder(this)
                .setTitle(label)
                .setView(box)
                .setPositiveButton("OK", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int which) {
                        int col = Color.argb(c[0], c[1], c[2], c[3]);
                        sp.edit().putInt(key, col).apply();
                        paintSwatch(swatch, col);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ================================================================ presets
    private JSONObject loadPresets() {
        try {
            return new JSONObject(meta.getString("presets", "{}"));
        } catch (JSONException e) {
            return new JSONObject();
        }
    }

    private void storePresets(JSONObject o) {
        meta.edit().putString("presets", o.toString()).apply();
    }

    private boolean isBuiltin(String name) {
        for (String b : BUILTIN) if (b.equals(name)) return true;
        return false;
    }

    private JSONObject builtinPreset(String name) throws JSONException {
        JSONObject o = new JSONObject();
        if ("Stock".equals(name)) {
            o.put(Prefs.K_STYLE, Prefs.STYLE_ORIGINAL);
        } else if ("Stack (old)".equals(name)) {
            o.put(Prefs.K_STYLE, Prefs.STYLE_STACK);
        } else if ("List".equals(name)) {
            o.put(Prefs.K_STYLE, Prefs.STYLE_LIST);
        } else if ("Grid".equals(name)) {
            o.put(Prefs.K_STYLE, Prefs.STYLE_GRID);
        } else if ("Stack".equals(name)) {
            o.put(Prefs.K_STYLE, Prefs.STYLE_DECK);
        } else if ("Tilt stack".equals(name)) {
            o.put(Prefs.K_STYLE, Prefs.STYLE_TILT);
        } else if ("Vertical list".equals(name)) {
            o.put(Prefs.K_STYLE, Prefs.STYLE_VLIST);
        } else if ("Slim list".equals(name)) {
            o.put(Prefs.K_STYLE, Prefs.STYLE_SLIM);
        } else if ("Carousel".equals(name)) {
            o.put(Prefs.K_STYLE, Prefs.STYLE_CAROUSEL);
        } else if ("Fan".equals(name)) {
            o.put(Prefs.K_STYLE, Prefs.STYLE_FAN);
        } else if ("Stairs".equals(name)) {
            o.put(Prefs.K_STYLE, Prefs.STYLE_STAIRS);
        } else if ("Wheel".equals(name)) {
            o.put(Prefs.K_STYLE, Prefs.STYLE_WHEEL);
        } else if ("Dock zoom".equals(name)) {
            o.put(Prefs.K_STYLE, Prefs.STYLE_ZOOM);
        } else if ("Cover flow".equals(name)) {
            o.put(Prefs.K_STYLE, Prefs.STYLE_COVERFLOW);
            o.put(Prefs.K_SPACING, 40);
            o.put(Prefs.K_SHRINK, 10);
            o.put(Prefs.K_TILT, 45);
        } else if ("iPhone style".equals(name)) {
            o.put(Prefs.K_STYLE, Prefs.STYLE_IPHONE);
            o.put(Prefs.K_SPACING, 40);
            o.put(Prefs.K_SHRINK, 5);
        }
        return o;
    }

    private void refreshPresetList(String select) {
        presetNames.clear();
        for (String b : BUILTIN) presetNames.add(b);
        List<String> saved = new ArrayList<>();
        Iterator<String> it = loadPresets().keys();
        while (it.hasNext()) saved.add(it.next());
        Collections.sort(saved, new Comparator<String>() {
            @Override
            public int compare(String a, String b) {
                return a.compareToIgnoreCase(b);
            }
        });
        presetNames.addAll(saved);
        ArrayAdapter<String> ad = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, presetNames);
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        if (presetSpinner == null) return;
        presetSpinner.setAdapter(ad);
        if (select != null) {
            int idx = presetNames.indexOf(select);
            if (idx >= 0) presetSpinner.setSelection(idx);
        }
    }

    private String selectedPreset() {
        int pos = presetSpinner == null ? -1 : presetSpinner.getSelectedItemPosition();
        return pos >= 0 && pos < presetNames.size() ? presetNames.get(pos) : null;
    }

    private JSONObject snapshot() {
        JSONObject o = new JSONObject();
        for (Map.Entry<String, ?> e : sp.getAll().entrySet()) {
            if (Prefs.isGlobalKey(e.getKey())) continue;
            Object v = e.getValue();
            if (v instanceof Integer || v instanceof Boolean || v instanceof String) {
                try {
                    o.put(e.getKey(), v);
                } catch (JSONException ignored) {
                }
            }
        }
        return o;
    }

    private void applyPreset(JSONObject o) {
        SharedPreferences.Editor ed = sp.edit();
        for (String k : new ArrayList<>(sp.getAll().keySet())) {
            if (!Prefs.isGlobalKey(k)) ed.remove(k);
        }
        Iterator<String> it = o.keys();
        while (it.hasNext()) {
            String k = it.next();
            if (Prefs.isGlobalKey(k)) continue;
            Object v = o.opt(k);
            if (v instanceof Integer) ed.putInt(k, (Integer) v);
            else if (v instanceof Long) ed.putInt(k, (int) (long) (Long) v);
            else if (v instanceof Boolean) ed.putBoolean(k, (Boolean) v);
            else if (v instanceof String) ed.putString(k, (String) v);
        }
        ed.apply();
        recreate();
    }

    private void loadSelectedPreset() {
        String name = selectedPreset();
        if (name == null) return;
        try {
            JSONObject o = isBuiltin(name) ? builtinPreset(name) : loadPresets().getJSONObject(name);
            applyPreset(o);
            Toast.makeText(this, "Loaded \"" + name + "\"", Toast.LENGTH_SHORT).show();
        } catch (JSONException e) {
            Toast.makeText(this, "Couldn't load that preset", Toast.LENGTH_SHORT).show();
        }
    }

    private void saveCurrentAsPreset() {
        final EditText et = new EditText(this);
        et.setSingleLine(true);
        et.setHint("Preset name");
        new AlertDialog.Builder(this)
                .setTitle("Save current settings as")
                .setView(et)
                .setPositiveButton("Save", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int which) {
                        String name = et.getText().toString().trim();
                        if (name.length() == 0) return;
                        if (isBuiltin(name)) {
                            Toast.makeText(MainActivity.this, "That name is built in, pick another",
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                        try {
                            JSONObject all = loadPresets();
                            all.put(name, snapshot());
                            storePresets(all);
                            refreshPresetList(name);
                            Toast.makeText(MainActivity.this, "Saved \"" + name + "\"",
                                    Toast.LENGTH_SHORT).show();
                        } catch (JSONException e) {
                            Toast.makeText(MainActivity.this, "Couldn't save", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteSelectedPreset() {
        String name = selectedPreset();
        if (name == null) return;
        if (isBuiltin(name)) {
            Toast.makeText(this, "Built-in presets can't be deleted", Toast.LENGTH_SHORT).show();
            return;
        }
        JSONObject all = loadPresets();
        all.remove(name);
        storePresets(all);
        refreshPresetList(null);
        Toast.makeText(this, "Deleted \"" + name + "\"", Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onActivityResult(int req, int result, Intent data) {
        super.onActivityResult(req, result, data);
        if (result != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try {
            if (req == REQ_BACKUP) {
                OutputStream os = getContentResolver().openOutputStream(uri);
                if (os != null) {
                    os.write(buildBackup().toString(2).getBytes("UTF-8"));
                    os.close();
                }
                Toast.makeText(this, "Backup saved", Toast.LENGTH_SHORT).show();
            } else if (req == REQ_RESTORE) {
                InputStream is = getContentResolver().openInputStream(uri);
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                byte[] buf = new byte[4096];
                int n;
                while (is != null && (n = is.read(buf)) > 0) bos.write(buf, 0, n);
                if (is != null) is.close();
                final JSONObject in = new JSONObject(bos.toString("UTF-8"));
                if (!in.has("settings")) throw new Exception("not a backup file");
                new AlertDialog.Builder(this)
                        .setTitle("Restore this backup?")
                        .setMessage("All current settings, presets and slider limits are replaced "
                                + "by the ones in the file.")
                        .setPositiveButton("Restore",
                                new android.content.DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(android.content.DialogInterface dd, int w) {
                                        try {
                                            applyBackup(in);
                                            Toast.makeText(MainActivity.this, "Backup restored",
                                                    Toast.LENGTH_SHORT).show();
                                        } catch (Exception e) {
                                            Toast.makeText(MainActivity.this,
                                                    "That didn't work: " + e.getMessage(),
                                                    Toast.LENGTH_LONG).show();
                                        }
                                    }
                                })
                        .setNegativeButton("Cancel", null)
                        .show();
            } else if (req == REQ_EXPORT) {
                JSONObject out = new JSONObject();
                out.put("presets", loadPresets());
                OutputStream os = getContentResolver().openOutputStream(uri);
                if (os != null) {
                    os.write(out.toString(2).getBytes("UTF-8"));
                    os.close();
                }
                Toast.makeText(this, "Presets exported", Toast.LENGTH_SHORT).show();
            } else if (req == REQ_IMPORT) {
                InputStream is = getContentResolver().openInputStream(uri);
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                byte[] buf = new byte[4096];
                int n;
                while (is != null && (n = is.read(buf)) > 0) bos.write(buf, 0, n);
                if (is != null) is.close();
                JSONObject in = new JSONObject(bos.toString("UTF-8"));
                JSONObject incoming = in.has("presets") ? in.getJSONObject("presets") : null;
                JSONObject all = loadPresets();
                int count = 0;
                if (incoming != null) {
                    Iterator<String> it = incoming.keys();
                    while (it.hasNext()) {
                        String k = it.next();
                        if (isBuiltin(k)) continue;
                        all.put(k, incoming.getJSONObject(k));
                        count++;
                    }
                }
                storePresets(all);
                refreshPresetList(null);
                Toast.makeText(this, "Imported " + count + " preset(s)", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "That didn't work: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    // ================================================================ backup
    /** Every setting of the module plus presets and slider limits, in one JSON object. */
    private JSONObject buildBackup() throws Exception {
        JSONObject root = new JSONObject();
        root.put("app", "RecentsStyler");
        root.put("version", 1);
        JSONObject settings = new JSONObject();
        for (Map.Entry<String, ?> e : sp.getAll().entrySet()) {
            Object v = e.getValue();
            JSONObject o = new JSONObject();
            if (v instanceof Boolean) {
                o.put("t", "b");
            } else if (v instanceof Integer) {
                o.put("t", "i");
            } else if (v instanceof Long) {
                o.put("t", "l");
            } else if (v instanceof Float) {
                o.put("t", "f");
            } else if (v instanceof String) {
                o.put("t", "s");
            } else {
                continue;
            }
            o.put("v", v);
            settings.put(e.getKey(), o);
        }
        root.put("settings", settings);
        root.put("presets", loadPresets());
        JSONObject ranges = new JSONObject();
        for (Map.Entry<String, ?> e : meta.getAll().entrySet()) {
            if ((e.getKey().startsWith("rmin_") || e.getKey().startsWith("rmax_"))
                    && e.getValue() instanceof Integer) {
                ranges.put(e.getKey(), e.getValue());
            }
        }
        root.put("ranges", ranges);
        return root;
    }

    private void applyBackup(JSONObject in) throws Exception {
        JSONObject settings = in.getJSONObject("settings");
        SharedPreferences.Editor ed = sp.edit();
        ed.clear();
        Iterator<String> it = settings.keys();
        while (it.hasNext()) {
            String k = it.next();
            JSONObject o = settings.getJSONObject(k);
            String t = o.getString("t");
            if ("b".equals(t)) ed.putBoolean(k, o.getBoolean("v"));
            else if ("i".equals(t)) ed.putInt(k, o.getInt("v"));
            else if ("l".equals(t)) ed.putLong(k, o.getLong("v"));
            else if ("f".equals(t)) ed.putFloat(k, (float) o.getDouble("v"));
            else if ("s".equals(t)) ed.putString(k, o.getString("v"));
        }
        ed.apply();
        SharedPreferences.Editor me = meta.edit();
        for (String k : new ArrayList<>(meta.getAll().keySet())) {
            if (k.startsWith("rmin_") || k.startsWith("rmax_")) me.remove(k);
        }
        if (in.has("ranges")) {
            JSONObject r = in.getJSONObject("ranges");
            Iterator<String> ri = r.keys();
            while (ri.hasNext()) {
                String k = ri.next();
                me.putInt(k, r.getInt(k));
            }
        }
        me.apply();
        if (in.has("presets")) storePresets(in.getJSONObject("presets"));
        selectTab(tab);
    }

    // ================================================================ root + protected apps
    private Set<String> loadProtected() {
        Set<String> s = new HashSet<>();
        String raw = sp.getString(Prefs.K_PROTECTED, "");
        if (raw != null) {
            for (String p : raw.split(",")) if (p.trim().length() > 0) s.add(p.trim());
        }
        return s;
    }

    private void setProtectedLabel(Button b) {
        b.setText("Protected apps (" + loadProtected().size() + ")");
    }

    private void showProtectedDialog(final Button label) {
        PackageManager pm = getPackageManager();
        final Map<String, String> labels = new HashMap<>();
        final List<String> pkgs = new ArrayList<>();
        for (ApplicationInfo ai : pm.getInstalledApplications(0)) {
            if (ai.packageName.equals(getPackageName())) continue;
            if (pm.getLaunchIntentForPackage(ai.packageName) == null) continue;
            labels.put(ai.packageName, String.valueOf(pm.getApplicationLabel(ai)));
            pkgs.add(ai.packageName);
        }
        Collections.sort(pkgs, new Comparator<String>() {
            @Override
            public int compare(String a, String b) {
                return labels.get(a).compareToIgnoreCase(labels.get(b));
            }
        });

        final Set<String> current = loadProtected();
        final String[] names = new String[pkgs.size()];
        final boolean[] checked = new boolean[pkgs.size()];
        for (int i = 0; i < pkgs.size(); i++) {
            String pkg = pkgs.get(i);
            names[i] = labels.get(pkg) + "  (" + pkg + ")";
            checked[i] = current.contains(pkg);
        }
        new AlertDialog.Builder(this)
                .setTitle("Protected apps")
                .setMultiChoiceItems(names, checked,
                        new android.content.DialogInterface.OnMultiChoiceClickListener() {
                            @Override
                            public void onClick(android.content.DialogInterface d, int which,
                                                boolean isChecked) {
                                checked[which] = isChecked;
                            }
                        })
                .setPositiveButton("OK", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int which) {
                        Set<String> result = new HashSet<>(current);
                        result.removeAll(pkgs); // re-add the ones still checked below
                        for (int i = 0; i < pkgs.size(); i++) if (checked[i]) result.add(pkgs.get(i));
                        StringBuilder sb = new StringBuilder();
                        for (String p : result) {
                            if (sb.length() > 0) sb.append(',');
                            sb.append(p);
                        }
                        sp.edit().putString(Prefs.K_PROTECTED, sb.toString()).apply();
                        setProtectedLabel(label);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void runRoot(final String cmd, final String okMessage) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                String res;
                try {
                    Process p = Runtime.getRuntime().exec(new String[]{"su", "-c", cmd});
                    res = p.waitFor() == 0 ? okMessage : "Root command failed";
                } catch (Exception e) {
                    res = "No root: " + e.getMessage();
                }
                final String msg = res;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(MainActivity.this, msg, Toast.LENGTH_LONG).show();
                    }
                });
            }
        }).start();
    }

    private void testRoot() {
        Toast.makeText(this, "Asking for root...", Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                String res;
                try {
                    Process p = Runtime.getRuntime().exec(new String[]{"su", "-c", "id"});
                    BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()));
                    String line = br.readLine();
                    int code = p.waitFor();
                    res = code == 0 ? "Root OK: " + line : "Root denied (exit " + code + ")";
                } catch (Exception e) {
                    res = "No root: " + e.getMessage();
                }
                final String msg = res;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(MainActivity.this, msg, Toast.LENGTH_LONG).show();
                    }
                });
            }
        }).start();
    }
}
