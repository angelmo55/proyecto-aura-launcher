package com.aura.launcher;

import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import java.text.Collator;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class AppCatalog {
    enum Folder {
        SOCIAL("Social", "Chat"), GAMES("Juegos", "Play"),
        MEDIA("Multimedia", "Media"), TOOLS("Herramientas", "Tools");
        final String label, subtitle;
        Folder(String label, String subtitle) { this.label = label; this.subtitle = subtitle; }
    }

    static final class App {
        final ComponentName component;
        final ResolveInfo info;
        final String label;
        final String search;
        Drawable.ConstantState iconState;

        App(ResolveInfo info, PackageManager pm) {
            this.info = info;
            component = new ComponentName(info.activityInfo.packageName, info.activityInfo.name);
            label = info.loadLabel(pm).toString();
            search = normalize(label + " " + component.getPackageName());
        }

        Drawable icon(PackageManager pm) {
            if (iconState != null) return iconState.newDrawable().mutate();
            Drawable icon = info.loadIcon(pm);
            iconState = icon.getConstantState();
            return icon;
        }

        Folder folder() {
            String pkg = component.getPackageName();
            if (info.activityInfo.applicationInfo.category == ApplicationInfo.CATEGORY_GAME || pkg.equals("com.android.vending")
                || (info.activityInfo.applicationInfo.flags & ApplicationInfo.FLAG_IS_GAME) != 0) return Folder.GAMES;
            if (info.activityInfo.applicationInfo.category == ApplicationInfo.CATEGORY_SOCIAL
                || pkg.contains("whatsapp") || pkg.contains("instagram") || pkg.contains("messaging")
                || pkg.contains("telegram") || pkg.contains("facebook") || pkg.contains("discord")) return Folder.SOCIAL;
            int kind = info.activityInfo.applicationInfo.category;
            if (kind == ApplicationInfo.CATEGORY_AUDIO || kind == ApplicationInfo.CATEGORY_VIDEO
                || kind == ApplicationInfo.CATEGORY_IMAGE || pkg.contains("youtube") || pkg.contains("spotify")
                || pkg.contains("gallery") || pkg.contains("camera") || pkg.contains("netflix")) return Folder.MEDIA;
            return Folder.TOOLS;
        }
    }

    private final PackageManager pm;
    private final String self;
    private final Map<String, App> components = new LinkedHashMap<>();
    private final Map<String, App> packages = new LinkedHashMap<>();
    boolean loaded;

    AppCatalog(PackageManager pm, String self) {
        this.pm = pm;
        this.self = self;
    }

    void refresh() {
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<App> items = new ArrayList<>();
        for (ResolveInfo info : pm.queryIntentActivities(main, 0)) {
            if (info.activityInfo != null && !self.equals(info.activityInfo.packageName)) items.add(new App(info, pm));
        }
        Collator collator = Collator.getInstance();
        items.sort((a, b) -> collator.compare(a.label, b.label));
        components.clear();
        packages.clear();
        for (App app : items) {
            components.put(app.component.flattenToString(), app);
            packages.putIfAbsent(app.component.getPackageName(), app);
        }
        loaded = true;
    }

    App byId(String component) { return component == null ? null : components.get(component); }

    App first(String... ids) {
        for (String pkg : ids) {
            App item = packages.get(pkg);
            if (item != null) return item;
        }
        return null;
    }

    List<App> list(String query, Folder folder) {
        String key = normalize(query);
        List<App> found = new ArrayList<>();
        for (App app : packages.values()) {
            if ((folder == null || folder == app.folder()) && app.search.contains(key)) found.add(app);
        }
        return found;
    }

    static String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
            .toLowerCase(Locale.ROOT).trim();
    }
}
