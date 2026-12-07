package com.aura.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.role.RoleManager;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.CalendarContract;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;

public final class MainActivity extends Activity {
    private static final int HOME = 0, DRAWER = 1, SETTINGS = 2, THEMES = 3;
    private static final int HOME_REQUEST = 42;
    private static final int PANEL = 0xff19192b, PANEL_ALT = 0xff24243a, UI_TEXT = 0xfff6f3ff;
    private static final int UI_MUTED = 0xffc7bfd6, UI_ACCENT = 0xffffab60;
    private static final String[] SLOT_NAMES = {"WhatsApp", "Cámara", "YouTube", "Mapas", "Fotos", "Ajustes"};
    private static final String[] SLOT_ICONS = {"chat", "camera", "play", "map", "photo", "settings"};
    private static final String[] ILLUSTRATED_NAMES = {"Teléfono", "Mensajes", "Cámara", "Música", "Mapas", "Ajustes"};
    private static final String[] ILLUSTRATED_ICONS = {"phone", "chat", "camera", "music", "map", "settings"};
    private static final String[][] DEFAULT_APPS = {
        {"com.whatsapp", "com.whatsapp.w4b"},
        {"com.motorola.camera3", "com.motorola.camera2", "com.android.camera", "com.android.camera2", "com.google.android.GoogleCamera"},
        {"com.google.android.youtube"},
        {"com.google.android.apps.maps", "com.waze"},
        {"com.google.android.apps.photos", "com.android.gallery3d", "com.motorola.gallery"},
        {"com.android.settings"}
    };
    private static final String[][] ILLUSTRATED_APPS = {
        {"com.google.android.dialer", "com.android.dialer"},
        {"com.google.android.apps.messaging", "com.android.messaging"},
        DEFAULT_APPS[1],
        {"com.google.android.apps.youtube.music", "com.spotify.music", "com.android.music"},
        DEFAULT_APPS[3],
        DEFAULT_APPS[5]
    };
    private AuraTheme theme;
    private SharedPreferences prefs;
    private AppCatalog apps;
    private Weather weather;
    private FrameLayout root;
    private TextView weatherTile;
    private AppCatalog.Folder activeFolder;
    private int page = HOME;
    private float firstX, firstY;
    private boolean handlingSwipe, swiping, drawerSearch;
    private final AppPages appPages = new AppPages();
    private String drawerQuery = "";
    private FrameLayout pageFrame;
    private LinearLayout pageIndicators;
    private List<AppCatalog.App> pageApps;
    private int pageColumns = 4, pageRows = 6;
    private int restoredPage = -1;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("aura", MODE_PRIVATE);
        theme = AuraTheme.from(prefs.getString("theme", "NIGHT"));
        apps = new AppCatalog(getPackageManager(), getPackageName());
        weather = new Weather(prefs);
        if (state != null) {
            page = state.getInt("page", HOME);
            String folder = state.getString("folder");
            if (folder != null) activeFolder = AppCatalog.Folder.valueOf(folder);
            drawerQuery = state.getString("query", "");
            drawerSearch = state.getBoolean("drawerSearch", false);
            restoredPage = state.getInt("appPage", 0);
        }
        if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(0xff131323);
        root = new FrameLayout(this);
        setContentView(root);
        if (Build.VERSION.SDK_INT >= 30) {
            root.setOnApplyWindowInsetsListener((view, insets) -> {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                android.graphics.Insets ime = insets.getInsets(WindowInsets.Type.ime());
                root.setPadding(bars.left, bars.top, bars.right, Math.max(bars.bottom, ime.bottom));
                return insets;
            });
        }
    }

    @Override protected void onResume() {
        super.onResume();
        apps.refresh();
        render();
    }

    @Override protected void onDestroy() {
        weather.close();
        super.onDestroy();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("page", page);
        if (activeFolder != null) state.putString("folder", activeFolder.name());
        state.putString("query", drawerQuery);
        state.putBoolean("drawerSearch", drawerSearch);
        state.putInt("appPage", appPages.index());
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent.hasCategory(Intent.CATEGORY_HOME)) navigate(HOME);
    }

    @Override public void onBackPressed() {
        if (page == THEMES) navigate(SETTINGS);
        else if (page != HOME) navigate(HOME);
        else if (!isDefaultLauncher()) super.onBackPressed();
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        if (page != HOME && page != DRAWER) return super.dispatchTouchEvent(event);
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            firstX = event.getX();
            firstY = event.getY();
            handlingSwipe = true;
            swiping = false;
        } else if (action == MotionEvent.ACTION_MOVE && handlingSwipe) {
            float dx = event.getX() - firstX;
            float dy = event.getY() - firstY;
            if (!swiping && Math.abs(dx) > dp(18) && Math.abs(dx) > Math.abs(dy) * 1.35f) {
                swiping = true;
                MotionEvent cancel = MotionEvent.obtain(event);
                cancel.setAction(MotionEvent.ACTION_CANCEL);
                super.dispatchTouchEvent(cancel);
                cancel.recycle();
            }
            if (swiping) return true;
            if (Math.abs(dy) > dp(28)) handlingSwipe = false;
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            handlingSwipe = false;
            if (swiping) {
                swiping = false;
                float dx = event.getX() - firstX;
                if (action == MotionEvent.ACTION_UP && Math.abs(dx) >= dp(48)) {
                    if (page == HOME && dx < 0) drawer(null, false);
                    else if (page == DRAWER) {
                        if (dx > 0 && appPages.index() == 0) navigate(HOME);
                        else turnPage(appPages.index() + (dx < 0 ? 1 : -1));
                    }
                }
                return true;
            }
        } else if (action == MotionEvent.ACTION_POINTER_DOWN && !swiping) {
            handlingSwipe = false;
        }
        return super.dispatchTouchEvent(event);
    }

    private void navigate(int target) {
        if (page == DRAWER) {
            InputMethodManager manager = getSystemService(InputMethodManager.class);
            if (manager != null) manager.hideSoftInputFromWindow(root.getWindowToken(), 0);
        }
        page = target;
        render();
    }

    private void render() {
        if (!apps.loaded) return;
        root.removeAllViews();
        weatherTile = null;
        pageFrame = null;
        pageIndicators = null;
        boolean styled = page == HOME || page == DRAWER;
        root.setBackgroundColor(styled ? theme.base : PANEL);
        setStatusAppearance(styled && theme.light);
        if (page == HOME) homeScreen();
        else if (page == DRAWER) appDrawer(false);
        else if (page == SETTINGS) settingsScreen();
        else themesScreen();
    }

    private void setStatusAppearance(boolean light) {
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) controller.setSystemBarsAppearance(light ? WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS : 0,
                WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS);
        } else {
            getWindow().setStatusBarColor(light ? theme.base : PANEL);
            getWindow().getDecorView().setSystemUiVisibility(light ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR : 0);
        }
    }

    private void homeScreen() {
        ImageView wallpaper = picture(theme.wallpaper);
        root.addView(wallpaper, frame(-1, -1, Gravity.CENTER));
        View gradient = new View(this);
        int end = theme.light ? 0xc0eaf5fc : 0xec111527;
        if (theme == AuraTheme.MANGA) end = 0xecf5e8d8;
        gradient.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{theme.light ? 0x2cffffff : 0x37050a19, 0x00000000, theme.hasIllustratedHome() ? 0x15707070 : end}));
        root.addView(gradient, frame(-1, -1, Gravity.CENTER));
        switch (theme) {
            case MANGA: manga(); break;
            case NIGHT: night(); break;
            case CAMP: camp(); break;
            case DOJO: dojo(); break;
            case SKY: sky(); break;
            case ARCADE: arcade(); break;
            default: illustratedHome(); break;
        }
        TextView gear = text("⚙", 22, theme.ink, true);
        gear.setContentDescription("Ajustes de Aura");
        gear.setGravity(Gravity.CENTER);
        gear.setBackground(surface(theme.card, 20, 0));
        gear.setOnClickListener(v -> navigate(SETTINGS));
        FrameLayout.LayoutParams gearPosition = frame(dp(42), dp(42), Gravity.TOP | Gravity.END);
        gearPosition.setMargins(0, dp(12), dp(15), 0);
        root.addView(gear, gearPosition);
    }

    private LinearLayout homeColumn() {
        LinearLayout column = column();
        column.setPadding(dp(16), dp(17), dp(16), dp(10));
        root.addView(column, frame(-1, -1, Gravity.TOP));
        return column;
    }

    private void illustratedHome() {
        LinearLayout layout = homeColumn();
        gap(layout, 52);
        if (theme == AuraTheme.OBSIDIAN) {
            layout.addView(button("⌕   Buscar apps", theme.ink, theme.card, theme.radius,
                () -> drawer(null, true)), lp(-1, dp(48)));
        } else if (theme == AuraTheme.JADE) {
            weatherTile = button(weather.caption(), theme.ink, theme.card, theme.radius, this::editCity);
            weatherTile.setMaxLines(2);
            layout.addView(weatherTile, lp(dp(225), dp(64)));
            weather.request(false, () -> { if (weatherTile != null) weatherTile.setText(weather.caption()); });
        } else {
            LinearLayout time = clock(false, theme.ink, theme == AuraTheme.ORBIT ? 32 : 49);
            time.setPadding(dp(17), dp(9), dp(17), dp(9));
            time.setBackground(surface(theme.card, theme.radius, theme.accent));
            layout.addView(time, lp(-2, -2));
        }
        flex(layout);
        favoriteRow(layout, new int[]{0, 1, 2});
        gap(layout, 5);
        favoriteRow(layout, new int[]{3, 4, 5});
        gap(layout, 20);
        TextView allApps = button("⠿   Todas las apps", theme.ink, theme.dock, theme.radius,
            () -> drawer(null, false));
        LinearLayout.LayoutParams position = lp(-2, dp(46));
        position.gravity = Gravity.CENTER_HORIZONTAL;
        layout.addView(allApps, position);
        gap(layout, 10);
    }

    private void manga() {
        LinearLayout page = homeColumn();
        page.addView(clock(false, theme.ink, 52));
        flex(page);
        for (int start = 0; start <= 3; start += 3) {
            LinearLayout strip = row();
            strip.setPadding(dp(5), dp(5), dp(5), dp(5));
            strip.setBackground(surface(0xeef7ecdf, 7, 0xff231b19));
            page.addView(strip, lp(-1, dp(91)));
            for (int i = start; i < start + 3; i++) strip.addView(favorite(i, true), weight(1));
            gap(page, 8);
        }
        dock(page);
    }

    private void night() {
        LinearLayout page = homeColumn();
        page.addView(clock(false, theme.ink, 55));
        flex(page);
        TextView search = button("⌕   Buscar apps", theme.ink, theme.card, 25, () -> drawer(null, true));
        search.setGravity(Gravity.CENTER_VERTICAL);
        search.setPadding(dp(18), 0, dp(10), 0);
        page.addView(search, lp(-1, dp(48)));
        gap(page, 10);
        favoriteRow(page, new int[]{0, 2, 1, 3});
        gap(page, 9);
        dock(page);
    }

    private void camp() {
        LinearLayout page = homeColumn();
        page.addView(clock(false, theme.ink, 54));
        gap(page, 16);
        weatherTile = button(weather.caption(), 0xff24334a, theme.card, 17, this::editCity);
        weatherTile.setMaxLines(2);
        weatherTile.setTextSize(15);
        page.addView(weatherTile, lp(dp(166), dp(61)));
        gap(page, 8);
        TextView music = button("♫  Música", 0xff24334a, theme.card, 17, this::openMusic);
        page.addView(music, lp(dp(166), dp(55)));
        flex(page);
        favoriteRow(page, new int[]{0, 1, 3, 5});
        gap(page, 9);
        dock(page);
        weather.request(false, () -> { if (weatherTile != null) weatherTile.setText(weather.caption()); });
        weatherTile.setText(weather.caption());
    }

    private void dojo() {
        LinearLayout page = homeColumn();
        LinearLayout tiles = row();
        page.addView(tiles, lp(-1, -2));
        LinearLayout time = clock(false, theme.ink, 43);
        time.setPadding(dp(10), dp(7), 0, dp(7));
        time.setBackground(surface(theme.card, 9, theme.accent));
        tiles.addView(time, new LinearLayout.LayoutParams(0, -2, 1.35f));
        gapH(tiles, 7);
        TextView agenda = button("▦  Agenda", theme.ink, theme.card, 9, this::openCalendar);
        tiles.addView(agenda, new LinearLayout.LayoutParams(0, dp(72), 1));
        flex(page);
        LinearLayout main = row();
        page.addView(main, lp(-1, dp(148)));
        main.addView(favorite(0, true), new LinearLayout.LayoutParams(0, -1, 1.27f));
        gapH(main, 7);
        LinearLayout two = column();
        main.addView(two, new LinearLayout.LayoutParams(0, -1, 1));
        two.addView(favorite(1, true), new LinearLayout.LayoutParams(-1, 0, 1));
        gap(two, 7);
        two.addView(button("♫  Música", theme.ink, theme.card, theme.radius, this::openMusic),
            new LinearLayout.LayoutParams(-1, 0, 1));
        gap(page, 8);
        favoriteRow(page, new int[]{3, 4, 5});
        gap(page, 6);
        dock(page);
    }

    private void sky() {
        LinearLayout page = homeColumn();
        LinearLayout heading = clock(true, theme.ink, 53);
        heading.setPadding(0, dp(37), 0, 0);
        page.addView(heading);
        flex(page);
        LinearLayout bottom = row();
        bottom.setGravity(Gravity.BOTTOM);
        page.addView(bottom, lp(-1, -2));
        TextView drawer = button("▦  Todas las apps", theme.ink, theme.card, 24, () -> drawer(null, false));
        bottom.addView(drawer, lp(-2, dp(48)));
        bottom.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        LinearLayout rail = column();
        rail.setPadding(dp(5), dp(5), dp(5), dp(5));
        rail.setBackground(surface(theme.dock, 27, 0x70ffffff));
        bottom.addView(rail, lp(dp(78), -2));
        for (int index : new int[]{0, 1, 2, 3}) rail.addView(favorite(index, false), lp(-1, dp(69)));
    }

    private void arcade() {
        LinearLayout page = homeColumn();
        LinearLayout clock = clock(false, theme.ink, 54);
        clock.setGravity(Gravity.CENTER_HORIZONTAL);
        page.addView(clock, lp(-1, -2));
        flex(page);
        AppCatalog.Folder[] groups = AppCatalog.Folder.values();
        for (int i = 0; i < groups.length; i += 2) {
            LinearLayout strip = row();
            page.addView(strip, lp(-1, dp(79)));
            strip.addView(folderTile(groups[i]), weight(1));
            gapH(strip, 9);
            strip.addView(folderTile(groups[i + 1]), weight(1));
            gap(page, 8);
        }
        dock(page);
    }

    private LinearLayout folderTile(AppCatalog.Folder folder) {
        LinearLayout tile = column();
        tile.setGravity(Gravity.CENTER_VERTICAL);
        tile.setPadding(dp(10), dp(5), dp(9), dp(5));
        tile.setBackground(surface(theme.card, 5, theme.accent));
        LinearLayout icons = row();
        tile.addView(icons, lp(-1, dp(34)));
        List<AppCatalog.App> group = apps.list("", folder);
        for (int i = 0; i < Math.min(2, group.size()); i++) {
            View icon = appIcon(group.get(i));
            icons.addView(icon, lp(dp(27), dp(27)));
            gapH(icons, 6);
        }
        if (group.isEmpty()) icons.addView(text("▦", 20, theme.accent, true));
        tile.addView(text(folder.label + "  ›", 16, theme.ink, true));
        tile.setContentDescription("Abrir carpeta " + folder.label);
        tile.setOnClickListener(v -> drawer(folder, false));
        return tile;
    }

    private void favoriteRow(LinearLayout parent, int[] indexes) {
        LinearLayout row = row();
        parent.addView(row, lp(-1, dp(theme.hasIllustratedHome() ? 91 : 74)));
        for (int index : indexes) row.addView(favorite(index, theme == AuraTheme.DOJO), weight(1));
    }

    private View favorite(int slot, boolean tile) {
        AppCatalog.App app = favoriteApp(slot);
        String caption = favoriteLabel(slot);
        LinearLayout wrapper = column();
        wrapper.setGravity(Gravity.CENTER);
        wrapper.setPadding(dp(3), dp(4), dp(3), dp(4));
        if (tile && theme == AuraTheme.DOJO) {
            wrapper.setBackground(surface(slot == 0 ? 0xebbf4117 : theme.card, 9, 0xffb15b37));
        }
        String symbol = (theme.hasIllustratedHome() ? ILLUSTRATED_ICONS : SLOT_ICONS)[slot];
        boolean defaultIllustration = theme.hasIllustratedHome() && themedIcons() && customFavorite(slot) == null;
        View icon = app == null || defaultIllustration
            ? new AuraIcon(this, theme, "aura." + symbol, caption) : appIcon(app);
        int iconSize = theme.hasIllustratedHome() ? 65 : slot == 0 && theme == AuraTheme.DOJO ? 57 : 44;
        wrapper.addView(icon, lp(dp(iconSize), dp(iconSize)));
        TextView label = text(caption, theme.hasIllustratedHome() ? 13 : 12, theme.ink, true);
        label.setSingleLine(true);
        label.setEllipsize(TextUtils.TruncateAt.END);
        label.setGravity(Gravity.CENTER);
        label.setPadding(0, dp(4), 0, 0);
        label.setShadowLayer(dp(1), 0, dp(1), theme.light ? 0x40ffffff : 0xc0000000);
        wrapper.addView(label, lp(-1, -2));
        wrapper.setContentDescription(caption);
        wrapper.setOnClickListener(v -> openFavorite(slot, app));
        wrapper.setOnLongClickListener(v -> { chooseFavorite(slot); return true; });
        return wrapper;
    }

    private AppCatalog.App favoriteApp(int slot) {
        AppCatalog.App selected = customFavorite(slot);
        String[][] defaults = theme.hasIllustratedHome() ? ILLUSTRATED_APPS : DEFAULT_APPS;
        return selected == null ? apps.first(defaults[slot]) : selected;
    }

    private AppCatalog.App customFavorite(int slot) {
        return apps.byId(prefs.getString("favorite:" + slot, null));
    }

    private void openFavorite(int slot, AppCatalog.App app) {
        if (app != null) {
            launch(app);
            return;
        }
        if (theme.hasIllustratedHome()) {
            if (slot == 0 && start(new Intent(Intent.ACTION_DIAL))) return;
            if (slot == 1 && start(new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")))) return;
            if (slot == 3) { openMusic(); return; }
        }
        if (slot == (theme.hasIllustratedHome() ? 2 : 1)
                && start(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))) return;
        if (slot == 5 && start(new Intent(Settings.ACTION_SETTINGS))) return;
        chooseFavorite(slot);
    }

    private void dock(LinearLayout parent) {
        LinearLayout dock = row();
        dock.setGravity(Gravity.CENTER);
        dock.setPadding(dp(8), dp(6), dp(8), dp(6));
        dock.setBackground(surface(theme.dock, theme.radius + 3, 0x33ffffff));
        parent.addView(dock, lp(-1, dp(58)));
        dockItem(dock, "phone", "Teléfono", () -> startOrMessage(new Intent(Intent.ACTION_DIAL)));
        dockItem(dock, "chat", "Mensajes",
            () -> startOrMessage(new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"))));
        dockItem(dock, "browser", "Navegador",
            () -> startOrMessage(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/"))));
        dockItem(dock, "drawer", "Todas las apps", () -> drawer(null, false));
    }

    private void dockItem(LinearLayout dock, String symbol, String caption, Runnable action) {
        FrameLayout touch = new FrameLayout(this);
        AuraIcon icon = new AuraIcon(this, theme, "aura." + symbol, caption);
        touch.addView(icon, frame(dp(41), dp(41), Gravity.CENTER));
        touch.setContentDescription(caption);
        touch.setOnClickListener(v -> action.run());
        dock.addView(touch, weight(1));
    }

    private LinearLayout clock(boolean right, int color, int size) {
        LinearLayout time = column();
        if (right) time.setGravity(Gravity.END);
        TextClock hour = new TextClock(this);
        hour.setFormat12Hour("h:mm");
        hour.setFormat24Hour("HH:mm");
        hour.setTextColor(color);
        hour.setTextSize(size);
        hour.setTypeface(Typeface.create(theme == AuraTheme.DOJO ? "sans-serif-condensed" : "sans-serif-medium", Typeface.NORMAL));
        hour.setIncludeFontPadding(false);
        hour.setShadowLayer(dp(1), 0, dp(1), theme.light ? 0x40ffffff : 0x85000000);
        time.addView(hour);
        TextClock date = new TextClock(this);
        date.setFormat12Hour("EEE, d MMMM");
        date.setFormat24Hour("EEE, d MMMM");
        date.setTextColor(color);
        date.setTextSize(14);
        date.setShadowLayer(dp(1), 0, dp(1), theme.light ? 0x40ffffff : 0x85000000);
        time.addView(date);
        return time;
    }

    private void openCalendar() {
        Uri day = android.content.ContentUris.withAppendedId(
            Uri.withAppendedPath(CalendarContract.CONTENT_URI, "time"), System.currentTimeMillis());
        if (start(new Intent(Intent.ACTION_VIEW, day))) return;
        AppCatalog.App calendar = apps.first("com.google.android.calendar", "com.android.calendar");
        if (calendar != null) launch(calendar);
        else toast("No hay una app de calendario disponible.");
    }

    private void openMusic() {
        AppCatalog.App music = apps.byId(prefs.getString("musicApp", null));
        if (music == null) music = apps.first("com.spotify.music", "com.google.android.apps.youtube.music",
            "com.android.music", "deezer.android.app", "com.apple.android.music");
        if (music != null) launch(music);
        else if (!start(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC))) {
            chooseMusic();
        }
    }

    private void drawer(AppCatalog.Folder folder, boolean keyboard) {
        drawerQuery = "";
        activeFolder = folder;
        drawerSearch = keyboard;
        appPages.reset();
        restoredPage = -1;
        page = DRAWER;
        root.removeAllViews();
        weatherTile = null;
        root.setBackgroundColor(theme.base);
        setStatusAppearance(theme.light);
        appDrawer(keyboard);
    }

    private void appDrawer(boolean keyboard) {
        ImageView wallpaper = picture(theme.wallpaper);
        wallpaper.setAlpha(theme.hasIllustratedHome() ? .92f : .68f);
        root.addView(wallpaper, frame(-1, -1, Gravity.CENTER));
        View tint = new View(this);
        tint.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{theme.base & 0x00ffffff | 0x3a000000,
                theme.base & 0x00ffffff | 0x15000000, theme.base & 0x00ffffff | 0x66000000}));
        root.addView(tint, frame(-1, -1, Gravity.CENTER));

        LinearLayout body = column();
        body.setPadding(dp(13), dp(6), dp(13), dp(8));
        body.setFocusableInTouchMode(true);
        root.addView(body, frame(-1, -1, Gravity.TOP));
        LinearLayout bar = row();
        body.addView(bar, lp(-1, dp(51)));
        TextView previous = button("‹", theme.ink, theme.card, 13, () -> navigate(HOME));
        previous.setTextSize(27);
        previous.setContentDescription("Volver al inicio");
        bar.addView(previous, lp(dp(40), dp(40)));
        gapH(bar, 9);
        TextView title = text(activeFolder == null ? "Todas las apps" : activeFolder.label, 23, theme.ink, true);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        bar.setBackground(surface(theme.card, theme.radius, 0x30ffffff));
        bar.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        gapH(bar, 7);
        TextView settings = button("⚙", theme.ink, theme.card, 13, () -> navigate(SETTINGS));
        settings.setContentDescription("Ajustes de Aura");
        bar.addView(settings, lp(dp(41), dp(41)));

        gap(body, 9);
        EditText query = new EditText(this);
        query.setSingleLine(true);
        query.setTextColor(theme.ink);
        query.setHintTextColor(theme.ink);
        query.setHint("Buscar apps");
        query.setText(drawerQuery);
        query.setTextSize(16);
        query.setPadding(dp(14), 0, dp(12), 0);
        query.setBackground(surface(theme.card, theme.radius, theme.accent));
        body.addView(query, lp(-1, dp(43)));
        gap(body, 9);

        pageFrame = new FrameLayout(this);
        pageFrame.setBackground(surface(theme.dock, theme.radius, theme.accent));
        body.addView(pageFrame, new LinearLayout.LayoutParams(-1, 0, 1));
        pageIndicators = row();
        pageIndicators.setGravity(Gravity.CENTER);
        body.addView(pageIndicators, lp(-1, dp(40)));
        if (!theme.hasIllustratedHome()) dock(body);

        pageApps = apps.list(drawerQuery, activeFolder);
        pageFrame.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            if (page != DRAWER || view != pageFrame || bottom <= top || right <= left) return;
            int columns = right - left >= dp(550) ? 5 : theme.hasIllustratedHome() ? 3 : 4;
            int cellHeight = theme.hasIllustratedHome() ? 86 : AppPages.MIN_CELL_HEIGHT;
            int rows = Math.max(1, Math.min(theme.hasIllustratedHome() ? 4 : 7, (bottom - top) / dp(cellHeight)));
            if (columns != pageColumns || rows != pageRows || pageFrame.getChildCount() == 0) {
                pageColumns = columns;
                pageRows = rows;
                appPages.resize(columns * rows);
                if (restoredPage >= 0) {
                    appPages.goTo(restoredPage, pageApps.size());
                    restoredPage = -1;
                }
                drawAppPage(0);
            }
        });

        body.requestFocus();
        query.setOnFocusChangeListener((view, focused) -> drawerSearch = focused);
        query.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence value, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence value, int start, int before, int count) {
                drawerQuery = value.toString();
                pageApps = apps.list(drawerQuery, activeFolder);
                appPages.reset();
                drawAppPage(0);
            }
            @Override public void afterTextChanged(Editable value) {}
        });
        if (keyboard) {
            query.requestFocus();
            query.post(() -> {
                InputMethodManager manager = getSystemService(InputMethodManager.class);
                if (manager != null && query.hasFocus()) manager.showSoftInput(query, InputMethodManager.SHOW_IMPLICIT);
            });
        }
    }

    private void turnPage(int index) {
        if (pageFrame == null || pageApps == null) return;
        int previous = appPages.index();
        if (appPages.goTo(index, pageApps.size())) drawAppPage(Integer.compare(appPages.index(), previous));
    }

    private void drawAppPage(int direction) {
        if (pageFrame == null || pageApps == null) return;
        appPages.goTo(appPages.index(), pageApps.size());
        pageFrame.removeAllViews();
        if (pageApps.isEmpty()) {
            TextView empty = text("No hay apps que coincidan.", 16, theme.ink, false);
            empty.setGravity(Gravity.CENTER);
            pageFrame.addView(empty, frame(-1, dp(70), Gravity.TOP));
        } else {
            LinearLayout sheet = column();
            pageFrame.addView(sheet, frame(-1, -1, Gravity.TOP));
            int cursor = appPages.first();
            for (int r = 0; r < pageRows; r++) {
                LinearLayout line = row();
                sheet.addView(line, new LinearLayout.LayoutParams(-1, 0, 1));
                for (int col = 0; col < pageColumns; col++) {
                    View cell = cursor >= pageApps.size() ? new View(this) : drawerCell(pageApps.get(cursor));
                    cursor++;
                    line.addView(cell, new LinearLayout.LayoutParams(0, -1, 1));
                }
            }
            if (direction != 0) {
                sheet.setTranslationX(direction * Math.min(dp(110), pageFrame.getWidth() * .29f));
                sheet.setAlpha(.45f);
                sheet.animate().translationX(0).alpha(1).setDuration(170).start();
            }
        }
        drawIndicators();
    }

    private View drawerCell(AppCatalog.App app) {
        LinearLayout cell = column();
        cell.setGravity(Gravity.CENTER);
        cell.setPadding(dp(2), dp(3), dp(2), dp(2));
        int iconSize = theme.hasIllustratedHome() ? 61 : 51;
        cell.addView(appIcon(app), lp(dp(iconSize), dp(iconSize)));
        TextView label = text(app.label, 12, theme.ink, true);
        label.setGravity(Gravity.CENTER);
        label.setSingleLine(true);
        label.setEllipsize(TextUtils.TruncateAt.END);
        label.setPadding(dp(2), dp(3), dp(2), 0);
        cell.addView(label, lp(-1, -2));
        cell.setContentDescription(app.label);
        cell.setOnClickListener(v -> launch(app));
        cell.setOnLongClickListener(v -> {
            String[] choices = new String[SLOT_NAMES.length];
            for (int i = 0; i < choices.length; i++) choices[i] = "Acceso " + (i + 1) + " · " + favoriteLabel(i);
            new AlertDialog.Builder(this).setTitle("Fijar " + app.label)
                .setItems(choices, (dialog, slot) -> saveFavorite(slot, app))
                .setNegativeButton("Cancelar", null).show();
            return true;
        });
        return cell;
    }

    private void drawIndicators() {
        pageIndicators.removeAllViews();
        int total = appPages.count(pageApps.size());
        int current = appPages.index();
        TextView previous = button("‹", theme.ink, theme.card, 12, () -> turnPage(appPages.index() - 1));
        previous.setContentDescription("Página anterior");
        previous.setEnabled(current > 0);
        previous.setAlpha(current > 0 ? 1f : .35f);
        pageIndicators.addView(previous, lp(dp(39), dp(36)));
        gapH(pageIndicators, 9);
        if (total <= 7) {
            for (int i = 0; i < total; i++) {
                final int target = i;
                FrameLayout touch = new FrameLayout(this);
                View dot = new View(this);
                dot.setBackground(surface(i == current ? theme.accent : theme.ink, 5, 0));
                dot.setAlpha(i == current ? 1f : .48f);
                touch.addView(dot, frame(dp(i == current ? 15 : 6), dp(6), Gravity.CENTER));
                touch.setContentDescription("Página " + (i + 1) + " de " + total);
                touch.setSelected(i == current);
                touch.setOnClickListener(v -> turnPage(target));
                pageIndicators.addView(touch, lp(dp(25), dp(38)));
            }
        } else {
            TextView number = text((current + 1) + " / " + total, 14, theme.ink, true);
            number.setGravity(Gravity.CENTER);
            pageIndicators.addView(number, lp(dp(72), dp(38)));
        }
        gapH(pageIndicators, 9);
        TextView next = button("›", theme.ink, theme.card, 12, () -> turnPage(appPages.index() + 1));
        next.setContentDescription("Página siguiente");
        next.setEnabled(current + 1 < total);
        next.setAlpha(current + 1 < total ? 1f : .35f);
        pageIndicators.addView(next, lp(dp(39), dp(36)));
    }

    private void settingsScreen() {
        LinearLayout list = screenWithScroll("Ajustes", () -> navigate(HOME));
        option(list, "Temas", theme.title, () -> navigate(THEMES));
        option(list, "Iconos de las apps", themedIcons() ? "Adaptados al tema" : "Originales de Android", this::chooseIconStyle);
        option(list, "Launcher predeterminado", isDefaultLauncher() ? "Aura está activo" : "Elegir Aura como pantalla de inicio",
            this::pickDefaultLauncher);
        option(list, "Apps favoritas", "Edita los accesos de la pantalla de inicio", this::showFavoriteSlots);
        option(list, "Ciudad del clima", weather.city(), this::editCity);
        option(list, "App de música", musicLabel(), this::chooseMusic);
        gap(list, 12);
        TextView about = text("Aura 1.2 · Clima de Open-Meteo", 13, UI_MUTED, false);
        about.setPadding(dp(3), dp(8), dp(3), dp(8));
        list.addView(about);
    }

    private void themesScreen() {
        LinearLayout list = screenWithScroll("Temas", () -> navigate(SETTINGS));
        AuraTheme[] designs = AuraTheme.values();
        for (int index = 0; index < designs.length; index += 2) {
            LinearLayout pair = row();
            pair.setGravity(Gravity.TOP);
            list.addView(pair, lp(-1, -2));
            for (int i = index; i < Math.min(designs.length, index + 2); i++) {
                if (i > index) gapH(pair, 10);
                AuraTheme design = designs[i];
                LinearLayout card = column();
                card.setPadding(dp(7), dp(7), dp(7), dp(8));
                card.setBackground(surface(PANEL_ALT, 14, theme == design ? UI_ACCENT : 0));
                ImageView sample = picture(design.preview);
                sample.setBackground(surface(design.base, 9, 0));
                sample.setClipToOutline(true);
                card.addView(sample, lp(-1, dp(186)));
                gap(card, 6);
                TextView title = text(design.title, 14, UI_TEXT, true);
                title.setMaxLines(2);
                card.addView(title, lp(-1, dp(38)));
                TextView active = text(theme == design ? "Activo" : "Ver tema", 12, theme == design ? UI_ACCENT : UI_MUTED, true);
                card.addView(active, lp(-1, -2));
                card.setContentDescription(design.title + (theme == design ? ", activo" : ""));
                card.setOnClickListener(v -> previewTheme(design));
                pair.addView(card, new LinearLayout.LayoutParams(0, -2, 1));
            }
            gap(list, 10);
        }
    }

    private void previewTheme(AuraTheme design) {
        LinearLayout preview = column();
        preview.setPadding(dp(17), dp(7), dp(17), 0);
        ImageView image = picture(design.preview);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int max = Math.max(180, getResources().getConfiguration().screenHeightDp - 220);
        int drawerPreview = getResources().getIdentifier(
            "drawer_" + design.name().toLowerCase(java.util.Locale.ROOT), "drawable", getPackageName());
        if (drawerPreview != 0) {
            LinearLayout tabs = row();
            tabs.addView(button("Inicio", UI_TEXT, PANEL, 15,
                () -> image.setImageResource(design.preview)), new LinearLayout.LayoutParams(0, dp(40), 1));
            gapH(tabs, 8);
            tabs.addView(button("Todas las apps", UI_TEXT, PANEL, 15,
                () -> image.setImageResource(drawerPreview)), new LinearLayout.LayoutParams(0, dp(40), 1));
            preview.addView(tabs, lp(-1, -2));
            gap(preview, 8);
            max -= 48;
        }
        preview.addView(image, lp(-1, dp(Math.min(430, max))));
        gap(preview, 10);
        TextView caption = text(design.description, 14, 0xff28213b, false);
        caption.setGravity(Gravity.CENTER);
        preview.addView(caption, lp(-1, -2));
        new AlertDialog.Builder(this).setTitle(design.title).setView(preview)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton(theme == design ? "Ver inicio" : "Aplicar tema", (dialog, which) -> {
                theme = design;
                prefs.edit().putString("theme", design.name()).apply();
                navigate(HOME);
            }).show();
    }

    private String favoriteLabel(int slot) {
        if (theme.hasIllustratedHome() && customFavorite(slot) == null) return ILLUSTRATED_NAMES[slot];
        AppCatalog.App app = favoriteApp(slot);
        return app == null ? SLOT_NAMES[slot] : app.label;
    }

    private void showFavoriteSlots() {
        String[] choices = new String[SLOT_NAMES.length];
        for (int i = 0; i < choices.length; i++) choices[i] = (i + 1) + " · " + favoriteLabel(i);
        new AlertDialog.Builder(this).setTitle("Apps favoritas").setItems(choices, (dialog, which) -> chooseFavorite(which))
            .setNegativeButton("Cerrar", null).show();
    }

    private void chooseFavorite(int slot) {
        List<AppCatalog.App> installed = apps.list("", null);
        if (installed.isEmpty()) { toast("No se encontraron apps instaladas."); return; }
        String[] names = new String[installed.size()];
        for (int i = 0; i < names.length; i++) names[i] = installed.get(i).label;
        new AlertDialog.Builder(this).setTitle("Cambiar acceso " + (slot + 1))
            .setItems(names, (dialog, which) -> saveFavorite(slot, installed.get(which)))
            .setNeutralButton("Restaurar", (dialog, which) -> {
                prefs.edit().remove("favorite:" + slot).apply();
                if (page == HOME) render();
            }).setNegativeButton("Cancelar", null).show();
    }

    private void saveFavorite(int slot, AppCatalog.App selected) {
        prefs.edit().putString("favorite:" + slot, selected.component.flattenToString()).apply();
        if (page == HOME) render();
        toast("Acceso guardado");
    }

    private String musicLabel() {
        AppCatalog.App selected = apps.byId(prefs.getString("musicApp", null));
        return selected == null ? "Elegir app para el acceso Música" : selected.label;
    }

    private void chooseMusic() {
        List<AppCatalog.App> installed = apps.list("", null);
        if (installed.isEmpty()) { toast("No hay apps para elegir."); return; }
        String[] names = new String[installed.size()];
        for (int i = 0; i < names.length; i++) names[i] = installed.get(i).label;
        new AlertDialog.Builder(this).setTitle("App de música")
            .setItems(names, (dialog, which) -> {
                prefs.edit().putString("musicApp", installed.get(which).component.flattenToString()).apply();
                if (page == SETTINGS) render();
            }).setNegativeButton("Cancelar", null).show();
    }

    private void editCity() {
        EditText name = new EditText(this);
        name.setSingleLine(true);
        name.setHint("Nombre de la ciudad");
        name.setText(weather.city());
        LinearLayout body = column();
        body.setPadding(dp(17), 0, dp(17), 0);
        body.addView(name, lp(-1, -2));
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Ciudad del clima").setView(body)
            .setPositiveButton("Guardar", null).setNegativeButton("Cancelar", null).create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            String city = name.getText().toString().trim();
            if (city.length() < 2 || city.length() > 80) {
                name.setError("Escribe un nombre de ciudad válido.");
                return;
            }
            weather.setCity(city);
            dialog.dismiss();
            render();
            if (page == HOME && theme == AuraTheme.CAMP) {
                weather.request(true, () -> { if (weatherTile != null) weatherTile.setText(weather.caption()); });
            }
        }));
        dialog.show();
    }

    private boolean isDefaultLauncher() {
        if (Build.VERSION.SDK_INT >= 29) {
            RoleManager roles = getSystemService(RoleManager.class);
            if (roles != null && roles.isRoleAvailable(RoleManager.ROLE_HOME)) return roles.isRoleHeld(RoleManager.ROLE_HOME);
        }
        android.content.pm.ResolveInfo home = getPackageManager().resolveActivity(
            new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), android.content.pm.PackageManager.MATCH_DEFAULT_ONLY);
        return home != null && home.activityInfo != null && getPackageName().equals(home.activityInfo.packageName);
    }

    private void pickDefaultLauncher() {
        if (Build.VERSION.SDK_INT >= 29) {
            RoleManager roles = getSystemService(RoleManager.class);
            if (roles != null && roles.isRoleAvailable(RoleManager.ROLE_HOME) && !roles.isRoleHeld(RoleManager.ROLE_HOME)) {
                try {
                    startActivityForResult(roles.createRequestRoleIntent(RoleManager.ROLE_HOME), HOME_REQUEST);
                    return;
                } catch (ActivityNotFoundException | SecurityException ignored) {
                    // OEMs can expose the selector in Android Settings instead.
                }
            }
        }
        startOrMessage(new Intent(Settings.ACTION_HOME_SETTINGS));
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == HOME_REQUEST && result == RESULT_OK) navigate(HOME);
    }

    private void launch(AppCatalog.App app) {
        Intent enter = Intent.makeMainActivity(app.component)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        startOrMessage(enter);
    }

    private boolean start(Intent intent) {
        try {
            startActivity(intent);
            return true;
        } catch (ActivityNotFoundException | SecurityException ignored) {
            return false;
        }
    }

    private void startOrMessage(Intent intent) {
        if (!start(intent)) toast("No hay una app disponible para abrir este acceso.");
    }

    private void toast(String message) { Toast.makeText(this, message, Toast.LENGTH_SHORT).show(); }

    private LinearLayout screenWithScroll(String caption, Runnable back) {
        LinearLayout body = column();
        body.setPadding(dp(16), dp(8), dp(16), 0);
        root.addView(body, frame(-1, -1, Gravity.TOP));
        header(body, caption, back);
        ScrollView scroll = new ScrollView(this);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        body.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout list = column();
        list.setPadding(0, 0, 0, dp(14));
        scroll.addView(list, new ScrollView.LayoutParams(-1, -2));
        return list;
    }

    private LinearLayout header(LinearLayout parent, String caption, Runnable back) {
        LinearLayout bar = row();
        parent.addView(bar, lp(-1, dp(57)));
        TextView previous = button("‹", UI_TEXT, PANEL_ALT, 13, back);
        previous.setTextSize(29);
        previous.setContentDescription("Volver");
        bar.addView(previous, lp(dp(40), dp(43)));
        gapH(bar, 12);
        TextView title = text(caption, 23, UI_TEXT, true);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        bar.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        return bar;
    }

    private void option(LinearLayout parent, String name, String detail, Runnable action) {
        LinearLayout tile = column();
        tile.setGravity(Gravity.CENTER_VERTICAL);
        tile.setPadding(dp(13), dp(9), dp(13), dp(9));
        tile.setBackground(surface(PANEL_ALT, 13, 0));
        tile.addView(text(name + "  ›", 17, UI_TEXT, true));
        gap(tile, 3);
        tile.addView(text(detail, 13, UI_MUTED, false));
        tile.setOnClickListener(v -> action.run());
        parent.addView(tile, lp(-1, -2));
        gap(parent, 8);
    }

    private boolean themedIcons() { return prefs.getBoolean("themedIcons", true); }

    private void chooseIconStyle() {
        String[] labels = {"Adaptados al tema", "Originales de Android"};
        new AlertDialog.Builder(this).setTitle("Iconos de las apps").setSingleChoiceItems(labels, themedIcons() ? 0 : 1,
            (dialog, choice) -> {
                prefs.edit().putBoolean("themedIcons", choice == 0).apply();
                dialog.dismiss();
                render();
            }).setNegativeButton("Cancelar", null).show();
    }

    private View appIcon(AppCatalog.App app) {
        if (themedIcons()) return new AuraIcon(this, theme, app.component.getPackageName(), app.label);
        ImageView image = new ImageView(this);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setImageDrawable(app.icon(getPackageManager()));
        return image;
    }

    private ImageView picture(int id) {
        ImageView image = new ImageView(this);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setImageResource(id);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return image;
    }

    private TextView text(String copy, int size, int ink, boolean bold) {
        TextView text = new TextView(this);
        text.setText(copy);
        text.setTextSize(size);
        text.setTextColor(ink);
        text.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        text.setIncludeFontPadding(false);
        return text;
    }

    private TextView button(String copy, int ink, int fill, int radius, Runnable action) {
        TextView view = text(copy, 16, ink, true);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(10), 0, dp(10), 0);
        view.setBackground(surface(fill, radius, 0x22ffffff));
        view.setOnClickListener(v -> action.run());
        return view;
    }

    private GradientDrawable surface(int color, int radius, int border) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(radius));
        if (border != 0) shape.setStroke(dp(1), border);
        return shape;
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        return row;
    }

    private LinearLayout column() {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        return column;
    }

    private int dp(float amount) { return Math.round(amount * getResources().getDisplayMetrics().density); }
    private FrameLayout.LayoutParams frame(int w, int h, int gravity) { return new FrameLayout.LayoutParams(w, h, gravity); }
    private LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }
    private LinearLayout.LayoutParams weight(float amount) { return new LinearLayout.LayoutParams(0, -1, amount); }
    private void flex(LinearLayout parent) { parent.addView(new View(this), new LinearLayout.LayoutParams(1, 0, 1)); }
    private void gap(LinearLayout parent, int size) { parent.addView(new View(this), lp(1, dp(size))); }
    private void gapH(LinearLayout parent, int size) { parent.addView(new View(this), lp(dp(size), 1)); }
}
