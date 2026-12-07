package com.aura.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;
import android.util.LruCache;

import java.util.Locale;

final class AuraIcon extends View {
    private final AuraTheme theme;
    private final String symbol, initials;
    private final int color, ink;
    private static final LruCache<Integer, Bitmap> ARTWORK = new LruCache<>(56);
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Bitmap illustration;
    private final Path tile = new Path();
    private final RectF box = new RectF(3, 3, 61, 61);

    AuraIcon(Context context, AuraTheme theme, String key, String label) {
        super(context);
        this.theme = theme;
        this.symbol = symbol(key);
        this.initials = initials(label);
        this.color = palette(theme, key);
        this.ink = theme == AuraTheme.CAMP ? 0xfffff7ee : theme.ink;
        this.illustration = findIllustration(context);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        switch (theme) {
            case OBSIDIAN:
                polygon(tile, 32,3, 58,17, 58,47, 32,61, 6,47, 6,17);
                break;
            case JADE:
                tile.addOval(box, Path.Direction.CW);
                break;
            case GEL:
                tile.addOval(3, 8, 61, 56, Path.Direction.CW);
                break;
            case INK:
                tile.moveTo(13, 6);
                tile.cubicTo(18, 1, 25, 1, 31, 6);
                tile.cubicTo(39, 0, 48, 1, 52, 8);
                tile.cubicTo(61, 8, 63, 16, 58, 23);
                tile.cubicTo(63, 28, 63, 37, 58, 42);
                tile.cubicTo(63, 49, 59, 57, 52, 56);
                tile.cubicTo(47, 63, 39, 63, 32, 58);
                tile.cubicTo(25, 63, 17, 63, 12, 57);
                tile.cubicTo(4, 58, 1, 50, 6, 42);
                tile.cubicTo(1, 36, 1, 29, 6, 23);
                tile.cubicTo(1, 16, 4, 8, 13, 6);
                tile.close();
                break;
            case CAMP:
                tile.addRoundRect(box, 26, 26, Path.Direction.CW);
                break;
            case DOJO:
                polygon(tile, 12,3, 61,3, 61,51, 51,61, 3,61, 3,12);
                break;
            case ARCADE:
                polygon(tile, 12,3, 52,3, 52,7, 57,7, 57,12, 61,12, 61,52, 57,52, 57,57,
                    52,57, 52,61, 12,61, 12,57, 7,57, 7,52, 3,52, 3,12, 7,12, 7,7, 12,7);
                break;
            default:
                int radius = theme == AuraTheme.MANGA ? 13 : theme == AuraTheme.NIGHT ? 18 : 20;
                tile.addRoundRect(box, radius, radius, Path.Direction.CW);
                break;
        }
    }

    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        float scale = Math.min(getWidth(), getHeight()) / 64f;
        c.save();
        c.translate((getWidth() - 64 * scale) / 2, (getHeight() - 64 * scale) / 2);
        c.scale(scale, scale);
        if (illustration != null) {
            c.clipPath(tile);
            c.drawBitmap(illustration, null, box, paint);
            c.restore();
            return;
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(theme == AuraTheme.MANGA || theme == AuraTheme.ARCADE ? null
            : new LinearGradient(7, 4, 56, 64, mix(color, Color.WHITE, theme.light ? .35f : .20f),
                mix(color, 0xff11152a, theme.light ? .04f : .40f), Shader.TileMode.CLAMP));
        paint.setColor(color);
        c.drawPath(tile, paint);
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(theme == AuraTheme.MANGA ? 2.7f : 1.5f);
        paint.setColor(theme == AuraTheme.MANGA || theme == AuraTheme.INK ? 0xff1e1710
            : theme == AuraTheme.ARCADE || theme.hasIllustratedHome() ? theme.accent : mix(color, Color.WHITE, .50f));
        c.drawPath(tile, paint);
        if (theme == AuraTheme.DOJO) {
            line(c, theme.accent, 2, 8,53, 19,53);
            line(c, theme.accent, 2, 47,10, 55,10);
        } else if (theme == AuraTheme.ARCADE) {
            fill(c, theme.accent, 9, 9, 13, 13);
            fill(c, theme.accent, 51, 51, 55, 55);
        } else if (theme == AuraTheme.MANGA) {
            for (int i = 0; i < 4; i++) line(c, 0x74423224, 1, 7+i*4,51, 15+i*4,59);
        } else if (theme == AuraTheme.INK) {
            line(c, theme.accent, 2.7f, 44,14, 46,10);
            line(c, theme.accent, 2.7f, 49,16, 53,14);
        } else if (theme == AuraTheme.NIGHT || theme == AuraTheme.SKY || theme == AuraTheme.CAMP) {
            line(c, mix(color, Color.WHITE, .55f), 1.7f, 20,10, 43,10);
        }

        paint.setColor(ink);
        paint.setStrokeWidth(3f);
        paint.setStyle(Paint.Style.STROKE);
        switch (symbol) {
            case "chat":
                c.drawRoundRect(17, 17, 47, 41, 8, 8, paint);
                path(c, false, 24,41, 19,47, 28,43);
                line(c, ink, 2.6f, 24,26, 40,26);
                line(c, ink, 2.6f, 24,32, 35,32);
                break;
            case "camera":
                c.drawRoundRect(15, 22, 49, 45, 5, 5, paint);
                path(c, false, 23,22, 26,17, 38,17, 42,22);
                c.drawCircle(32, 33, 6.5f, paint);
                break;
            case "play":
                c.drawRoundRect(15, 19, 49, 45, 6, 6, paint);
                path(c, true, 28,25, 40,32, 28,39);
                break;
            case "map":
                Path pin = new Path();
                pin.moveTo(32, 49);
                pin.cubicTo(26, 42, 19, 34, 19, 28);
                pin.cubicTo(19, 12, 45, 12, 45, 28);
                pin.cubicTo(45, 34, 38, 42, 32, 49);
                pin.close();
                c.drawPath(pin, paint);
                c.drawCircle(32, 28, 4.3f, paint);
                break;
            case "photo":
                c.drawRoundRect(15, 17, 49, 47, 5, 5, paint);
                c.drawCircle(38, 25, 3.5f, paint);
                path(c, false, 18,41, 27,31, 34,38, 39,34, 46,41);
                break;
            case "settings":
                Path gear = new Path();
                for (int i = 0; i < 32; i++) {
                    double angle = Math.PI * i / 16;
                    float radius = i % 4 == 1 || i % 4 == 2 ? 15 : 12.2f;
                    float x = 32 + (float)Math.cos(angle)*radius, y = 32 + (float)Math.sin(angle)*radius;
                    if (i == 0) gear.moveTo(x,y); else gear.lineTo(x,y);
                }
                gear.close();
                c.drawPath(gear,paint);
                c.drawCircle(32,32,5.3f,paint);
                break;
            case "phone":
                path(c, false, 23,16, 17,21, 18,29, 23,37, 32,44, 41,48, 47,43,
                    42,36, 35,39, 26,30, 29,23, 23,16);
                break;
            case "browser":
                c.drawCircle(32,32,16,paint);
                c.drawOval(25,16,39,48,paint);
                line(c,ink,2.7f,17,32,47,32);
                break;
            case "drawer":
                for (int row = 0; row < 3; row++) for (int col = 0; col < 3; col++)
                    fill(c, ink, 19+col*11, 19+row*11, 24+col*11, 24+row*11);
                break;
            case "music":
                path(c, false, 28,42, 28,21, 45,17, 45,37);
                paint.setStyle(Paint.Style.FILL);
                c.drawOval(18,38,30,47,paint);
                c.drawOval(35,33,47,42,paint);
                break;
            case "mail":
                c.drawRoundRect(15, 20, 49, 44, 5, 5, paint);
                path(c,false,17,23,32,35,47,23);
                break;
            case "clock":
                c.drawCircle(32, 32, 15, paint);
                path(c, false, 32, 22, 32, 32, 40, 36);
                break;
            case "files":
                path(c, false, 17, 45, 17, 20, 28, 20, 33, 25, 47, 25, 47, 45, 17, 45);
                break;
            case "calendar":
                c.drawRoundRect(17, 20, 47, 47, 4, 4, paint);
                path(c, false, 18, 28, 46, 28);
                path(c, false, 24, 17, 24, 23);
                path(c, false, 40, 17, 40, 23);
                c.drawPoint(27, 35, paint);
                c.drawPoint(37, 35, paint);
                c.drawPoint(27, 41, paint);
                c.drawPoint(37, 41, paint);
                break;
            case "calculator":
                c.drawRoundRect(21, 15, 43, 49, 3, 3, paint);
                path(c, false, 25, 25, 39, 25);
                for (int y = 32; y <= 42; y += 5) {
                    c.drawPoint(27, y, paint);
                    c.drawPoint(37, y, paint);
                }
                break;
            default:
                paint.setStyle(Paint.Style.FILL);
                paint.setTypeface(Typeface.create(theme == AuraTheme.DOJO ? "sans-serif-condensed" : "sans-serif-medium", Typeface.BOLD));
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setTextSize(initials.codePointCount(0, initials.length()) > 1 ? 24 : 29);
                c.drawText(initials, 32, 32 - (paint.ascent() + paint.descent()) / 2, paint);
                paint.setTextAlign(Paint.Align.LEFT);
                break;
        }
        c.restore();
    }

    private Bitmap findIllustration(Context context) {
        if (!theme.hasIllustratedHome() || symbol.isEmpty()) return null;
        String name = "icon_" + theme.name().toLowerCase(Locale.ROOT) + "_" + symbol;
        int id = context.getResources().getIdentifier(name, "drawable", context.getPackageName());
        if (id == 0) return null;
        Bitmap image = ARTWORK.get(id);
        if (image == null) {
            image = BitmapFactory.decodeResource(context.getResources(), id);
            if (image != null) ARTWORK.put(id, image);
        }
        return image;
    }

    static String initials(String label) {
        String[] tokens = label.trim().split("[^\\p{L}\\p{N}]+");
        StringBuilder result = new StringBuilder(4);
        for (String token : tokens) {
            if (token.isEmpty()) continue;
            result.appendCodePoint(token.codePointAt(0));
            if (result.codePointCount(0, result.length()) == 2) break;
        }
        return result.length() == 0 ? "·" : result.toString().toUpperCase(Locale.ROOT);
    }

    static String symbol(String key) {
        if (key.startsWith("aura.")) return key.substring(5);
        if (key.contains("whatsapp") || key.contains("messaging") || key.contains("telegram")) return "chat";
        if (key.contains("camera")) return "camera";
        if (key.contains("music") || key.contains("spotify") || key.contains("deezer")) return "music";
        if (key.contains("youtube") || key.contains("netflix")) return "play";
        if (key.contains("maps") || key.contains("waze")) return "map";
        if (key.contains("photos") || key.contains("gallery")) return "photo";
        if (key.equals("com.android.settings")) return "settings";
        if (key.contains("dialer") || key.equals("com.android.contacts")) return "phone";
        if (key.contains("chrome") || key.contains("firefox") || key.contains("browser")) return "browser";
        if (key.contains("gmail") || key.contains("outlook") || key.contains("email") || key.endsWith(".gm")) return "mail";
        if (key.contains("clock")) return "clock";
        if (key.contains("calendar")) return "calendar";
        if (key.contains("documentsui") || key.contains("filemanager") || key.endsWith(".files") || key.endsWith(".nbu.files")) return "files";
        if (key.contains("calculator")) return "calculator";
        return "";
    }

    private int palette(AuraTheme design, String key) {
        int n = Math.floorMod(key.hashCode(), 4);
        switch (design) {
            case MANGA: return new int[]{0xfff5d5ac,0xfff4e1c9,0xffffab60,0xfff7ead7}[n];
            case NIGHT: return new int[]{0xff39266a,0xff20397b,0xff582c81,0xff422b63}[n];
            case DOJO: return new int[]{0xff54251c,0xff303039,0xff8c391e,0xff36415a}[n];
            case ARCADE: return new int[]{0xff48336c,0xff2c4c59,0xff783953,0xff403256}[n];
            case SKY: return new int[]{0xffc7eaff,0xffe9f5ff,0xffa9d7f4,0xffd7f5fb}[n];
            case CAMP: return new int[]{0xff8e3c29,0xff27546c,0xff99602b,0xff1d6175}[n];
            case OBSIDIAN: return 0xff392b24;
            case JADE: return 0xffe0dab8;
            case ORBIT: return 0xff624486;
            case INK: return 0xffffe5a9;
            case GEL: return new int[]{0xffa9ee75,0xffff94ce,0xffffd363,0xffb8a0ff}[n];
            default: return design.card;
        }
    }

    private static int mix(int a, int b, float t) {
        return Color.rgb((int)(Color.red(a)*(1-t)+Color.red(b)*t),
            (int)(Color.green(a)*(1-t)+Color.green(b)*t), (int)(Color.blue(a)*(1-t)+Color.blue(b)*t));
    }

    private static void polygon(Path p, float... pts) {
        p.moveTo(pts[0], pts[1]);
        for (int i = 2; i < pts.length; i += 2) p.lineTo(pts[i], pts[i+1]);
        p.close();
    }

    private void path(Canvas c, boolean closed, float... pts) {
        Path line = new Path();
        line.moveTo(pts[0], pts[1]);
        for (int i = 2; i < pts.length; i += 2) line.lineTo(pts[i], pts[i+1]);
        if (closed) {
            line.close();
            paint.setStyle(Paint.Style.FILL);
        }
        c.drawPath(line, paint);
    }

    private void line(Canvas c, int color, float thick, float x, float y, float toX, float toY) {
        paint.setColor(color);
        paint.setStrokeWidth(thick);
        paint.setStyle(Paint.Style.STROKE);
        c.drawLine(x,y,toX,toY,paint);
    }

    private void fill(Canvas c, int color, float x, float y, float toX, float toY) {
        paint.setColor(color);
        paint.setStyle(Paint.Style.FILL);
        c.drawRect(x,y,toX,toY,paint);
    }
}
