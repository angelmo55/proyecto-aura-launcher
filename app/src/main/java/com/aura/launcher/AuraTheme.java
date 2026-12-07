package com.aura.launcher;

enum AuraTheme {
    MANGA("Viñetas manga", "Papel, tinta y dos tiras de aplicaciones", R.drawable.wall_manga, R.drawable.preview_manga,
        0xfff6e8d8, 0xff211910, 0xfff58a39, 0xeef8ecdf, 0xff231b19, 13, true),
    NIGHT("Aura nocturna", "Energía violeta, buscador y favoritos", R.drawable.wall_night, R.drawable.preview_night,
        0xff101b41, 0xfff5f4ff, 0xffbfa2ff, 0xea182450, 0xea152147, 22, false),
    CAMP("Campamento del cielo", "Islas flotantes, clima y acceso a música", R.drawable.wall_camp, R.drawable.preview_camp,
        0xff1d6f9c, 0xfff9fbff, 0xffffac57, 0xf3fff4dc, 0xf519304d, 23, false),
    DOJO("Dōjō de energía", "Agenda y bloques asimétricos de accesos", R.drawable.wall_dojo, R.drawable.preview_dojo,
        0xff231c1c, 0xfffff4e7, 0xffff7d30, 0xf42f2929, 0xff272121, 8, false),
    SKY("Ráfaga celeste", "Accesos verticales al alcance del pulgar", R.drawable.wall_sky, R.drawable.preview_sky,
        0xffb9dcec, 0xff133b60, 0xff2d92d6, 0xf0eaf7ff, 0xe8edf9ff, 26, true),
    ARCADE("Isla arcade", "Cuatro carpetas sobre un mundo en pixel art", R.drawable.wall_arcade, R.drawable.preview_arcade,
        0xff281538, 0xfffff1df, 0xffa3efbc, 0xf047274b, 0xff24182b, 5, false),
    OBSIDIAN("Obsidiana", "Roca volcánica, cobre y buscador", R.drawable.wall_obsidian, R.drawable.preview_obsidian,
        0xff201915, 0xfffff2e7, 0xffedac7a, 0xe2392b24, 0xed2a201b, 23, false),
    JADE("Jardín de Jade", "Montañas, cerámica botánica y clima", R.drawable.wall_jade, R.drawable.preview_jade,
        0xffc3d5c2, 0xff142c1b, 0xff466a42, 0xe8cadaae, 0xeddfebd3, 26, true),
    ORBIT("Órbita Violeta", "Eclipse, vidrio violeta y reloj", R.drawable.wall_orbit, R.drawable.preview_orbit,
        0xff200f33, 0xfffcf3ff, 0xffdcb0f7, 0xcc4c315f, 0xde372348, 25, false),
    INK("Barrio de Tinta", "Caricatura retro con tinta sobre papel", R.drawable.wall_ink, R.drawable.preview_ink,
        0xffeab763, 0xff1e1712, 0xffad3521, 0xf7ffebbd, 0xffffe6af, 18, true),
    GEL("Planeta Gelatina", "Espacio de caricatura y botones de caramelo", R.drawable.wall_gel, R.drawable.preview_gel,
        0xff64d7eb, 0xff0c2253, 0xff2957a1, 0xe8b8f5ff, 0xf1a6f4ff, 26, true);

    boolean hasIllustratedHome() {
        switch (this) {
            case OBSIDIAN: case JADE: case ORBIT: case INK: case GEL: return true;
            default: return false;
        }
    }

    final String title, description;
    final int wallpaper, preview, base, ink, accent, card, dock, radius;
    final boolean light;

    AuraTheme(String title, String description, int wallpaper, int preview, int base, int ink,
              int accent, int card, int dock, int radius, boolean light) {
        this.title = title;
        this.description = description;
        this.wallpaper = wallpaper;
        this.preview = preview;
        this.base = base;
        this.ink = ink;
        this.accent = accent;
        this.card = card;
        this.dock = dock;
        this.radius = radius;
        this.light = light;
    }

    static AuraTheme from(String value) {
        try {
            return valueOf(value);
        } catch (IllegalArgumentException | NullPointerException ignored) {
            return NIGHT;
        }
    }
}
