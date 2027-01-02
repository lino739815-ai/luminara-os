package org.luminara.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/**
 * Icones originales Luminara : squircle degrade + glyphe geometrique
 * dessine en code (aucun asset tiers, aucun bitmap).
 *
 * Chaque app a sa couleur et son glyphe simple (cercle, lignes, croix...).
 * Le rendu est vectoriel, net a toutes les densites, et coherent avec le
 * verre depoli du launcher.
 */
final class AppIcons {

    private AppIcons() {}

    enum Kind {
        SETTINGS, PHONE, MESSAGES, PHOTOS, CLOCK, CALCULATOR, NOTES,
        WEATHER, MUSIC, CAMERA, FILES, STORE, WALLET, MAPS, HEALTH,
        BROWSER, MAIL, REMINDERS, PODCASTS, HOME, COMPASS, TIPS,
        JOURNAL, SHORTCUTS, TRANSLATE, GENERIC
    }

    static final class Spec {
        final Kind kind;
        final int top;
        final int bottom;
        final String label;

        Spec(Kind kind, int top, int bottom, String label) {
            this.kind = kind;
            this.top = top;
            this.bottom = bottom;
            this.label = label;
        }
    }

    static Spec forId(String id) {
        switch (id) {
            case "settings":   return new Spec(Kind.SETTINGS,   0xFF8E8E93, 0xFF3A3A3C, "Réglages");
            case "phone":      return new Spec(Kind.PHONE,      0xFF30D158, 0xFF0B7A2E, "Téléphone");
            case "messages":   return new Spec(Kind.MESSAGES,   0xFF30D158, 0xFF0B7A2E, "Messages");
            case "photos":     return new Spec(Kind.PHOTOS,     0xFFFFF6E0, 0xFFFFB340, "Photos");
            case "clock":      return new Spec(Kind.CLOCK,      0xFF1C1C1E, 0xFF000000, "Horloge");
            case "calculator": return new Spec(Kind.CALCULATOR, 0xFFFF9F0A, 0xFFB25E00, "Calculatrice");
            case "notes":      return new Spec(Kind.NOTES,      0xFFFFF8E1, 0xFFFFD60A, "Notes");
            case "weather":    return new Spec(Kind.WEATHER,    0xFF64D2FF, 0xFF0A84FF, "Météo");
            case "music":      return new Spec(Kind.MUSIC,      0xFFFF6482, 0xFFD0004B, "Musique");
            case "camera":     return new Spec(Kind.CAMERA,     0xFF8E8E93, 0xFF48484A, "Appareil photo");
            case "files":      return new Spec(Kind.FILES,      0xFF64D2FF, 0xFF0A84FF, "Fichiers");
            case "store":      return new Spec(Kind.STORE,      0xFF0A84FF, 0xFF5E5CE6, "Boutique");
            case "wallet":     return new Spec(Kind.WALLET,     0xFF1C1C1E, 0xFF000000, "Portefeuille");
            case "maps":       return new Spec(Kind.MAPS,       0xFF7ED321, 0xFF0A84FF, "Cartes");
            case "health":     return new Spec(Kind.HEALTH,     0xFFFF6482, 0xFFD0004B, "Santé");
            case "browser":    return new Spec(Kind.BROWSER,    0xFF64D2FF, 0xFF0A84FF, "Navigateur");
            case "mail":       return new Spec(Kind.MAIL,       0xFF64D2FF, 0xFF0A84FF, "Mail");
            case "reminders":  return new Spec(Kind.REMINDERS,  0xFFFF453A, 0xFFB3261E, "Rappels");
            case "podcasts":   return new Spec(Kind.PODCASTS,   0xFFBF5AF2, 0xFF7D2AE8, "Podcasts");
            case "home":       return new Spec(Kind.HOME,       0xFFFF9F0A, 0xFFE07C00, "Maison");
            case "compass":    return new Spec(Kind.COMPASS,    0xFF2C2C2E, 0xFF000000, "Boussole");
            case "tips":       return new Spec(Kind.TIPS,       0xFF40C8E0, 0xFF0A84FF, "Astuces");
            case "journal":    return new Spec(Kind.JOURNAL,    0xFFFF6482, 0xFFD0004B, "Journal");
            case "shortcuts":  return new Spec(Kind.SHORTCUTS,  0xFF5E5CE6, 0xFF3A3A8C, "Raccourcis");
            case "translate":  return new Spec(Kind.TRANSLATE,  0xFF0A84FF, 0xFF0040DD, "Traduire");
            default:           return new Spec(Kind.GENERIC,    0xFF5E5CE6, 0xFF2A1B5E, "App");
        }
    }

    static Drawable create(Context ctx, Spec spec) {
        return new SquircleDrawable(spec);
    }

    static final class SquircleDrawable extends Drawable {
        private final Spec spec;
        private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glyph = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glyphDark = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint sheen = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF box = new RectF();

        SquircleDrawable(Spec spec) {
            this.spec = spec;
            glyph.setColor(Color.WHITE);
            glyph.setStyle(Paint.Style.STROKE);
            glyph.setStrokeCap(Paint.Cap.ROUND);
            glyph.setStrokeJoin(Paint.Join.ROUND);
            glyphDark.setColor(0xFF1C1C1E);
            glyphDark.setStyle(Paint.Style.STROKE);
            glyphDark.setStrokeCap(Paint.Cap.ROUND);
            glyphDark.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override
        public void draw(Canvas canvas) {
            int w = getBounds().width();
            int h = getBounds().height();
            if (w <= 0 || h <= 0) return;
            box.set(0, 0, w, h);
            float r = Math.min(w, h) * 0.235f;
            bg.setShader(new LinearGradient(0, 0, w, h, spec.top, spec.bottom, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(box, r, r, bg);
            // reflet superieur
            sheen.setShader(new LinearGradient(0, 0, 0, h * 0.5f, 0x33FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(box, r, r, sheen);
            sheen.setShader(null);

            float cx = w * 0.5f;
            float cy = h * 0.5f;
            float s = Math.min(w, h);
            float sw = s * 0.055f;
            glyph.setStrokeWidth(sw);
            glyphDark.setStrokeWidth(sw);
            Paint p = (spec.kind == Kind.PHOTOS || spec.kind == Kind.NOTES) ? glyphDark : glyph;

            switch (spec.kind) {
                case SETTINGS: {
                    // trois curseurs horizontaux
                    line(canvas, p, cx - s*0.22f, cy - s*0.16f, cx + s*0.22f, cy - s*0.16f);
                    line(canvas, p, cx - s*0.22f, cy, cx + s*0.22f, cy);
                    line(canvas, p, cx - s*0.22f, cy + s*0.16f, cx + s*0.22f, cy + s*0.16f);
                    dot(canvas, p, cx - s*0.08f, cy - s*0.16f, s*0.055f);
                    dot(canvas, p, cx + s*0.10f, cy, s*0.055f);
                    dot(canvas, p, cx - s*0.02f, cy + s*0.16f, s*0.055f);
                    break;
                }
                case PHONE: {
                    // combine simplifie (arc + deux bouts)
                    p.setStyle(Paint.Style.STROKE);
                    canvas.drawArc(new RectF(cx - s*0.20f, cy - s*0.20f, cx + s*0.20f, cy + s*0.20f), 135, 270, false, p);
                    dot(canvas, p, cx - s*0.14f, cy + s*0.14f, s*0.06f);
                    dot(canvas, p, cx + s*0.14f, cy - s*0.14f, s*0.06f);
                    break;
                }
                case MESSAGES: {
                    // bulle
                    Path path = new Path();
                    path.addRoundRect(new RectF(cx - s*0.22f, cy - s*0.18f, cx + s*0.22f, cy + s*0.12f), s*0.10f, s*0.10f, Path.Direction.CW);
                    canvas.drawPath(path, p);
                    line(canvas, p, cx - s*0.10f, cy + s*0.12f, cx - s*0.10f, cy + s*0.20f);
                    break;
                }
                case PHOTOS: {
                    // fleur geometrique : 8 petales en cercles
                    for (int i = 0; i < 8; i++) {
                        double a = i * Math.PI / 4.0;
                        float px = (float) (cx + Math.cos(a) * s * 0.11f);
                        float py = (float) (cy + Math.sin(a) * s * 0.11f);
                        canvas.drawCircle(px, py, s * 0.07f, p);
                    }
                    canvas.drawCircle(cx, cy, s * 0.05f, p);
                    break;
                }
                case CLOCK: {
                    canvas.drawCircle(cx, cy, s * 0.22f, p);
                    line(canvas, p, cx, cy, cx, cy - s*0.13f);
                    line(canvas, p, cx, cy, cx + s*0.09f, cy);
                    break;
                }
                case CALCULATOR: {
                    // grille 3x3 points
                    for (int row = 0; row < 3; row++) {
                        for (int col = 0; col < 3; col++) {
                            float px = cx + (col - 1) * s * 0.14f;
                            float py = cy + (row - 1) * s * 0.14f;
                            canvas.drawCircle(px, py, s * 0.035f, p);
                        }
                    }
                    break;
                }
                case NOTES: {
                    line(canvas, p, cx - s*0.16f, cy - s*0.12f, cx + s*0.16f, cy - s*0.12f);
                    line(canvas, p, cx - s*0.16f, cy, cx + s*0.16f, cy);
                    line(canvas, p, cx - s*0.16f, cy + s*0.12f, cx + s*0.05f, cy + s*0.12f);
                    break;
                }
                case WEATHER: {
                    // soleil + nuage simplifie
                    canvas.drawCircle(cx - s*0.08f, cy - s*0.08f, s*0.09f, p);
                    Path cloud = new Path();
                    cloud.moveTo(cx - s*0.20f, cy + s*0.14f);
                    cloud.lineTo(cx + s*0.20f, cy + s*0.14f);
                    cloud.arcTo(new RectF(cx - s*0.05f, cy - s*0.02f, cx + s*0.20f, cy + s*0.14f), 180, 180, false);
                    cloud.lineTo(cx - s*0.20f, cy + s*0.14f);
                    canvas.drawPath(cloud, p);
                    break;
                }
                case MUSIC: {
                    line(canvas, p, cx + s*0.08f, cy - s*0.18f, cx + s*0.08f, cy + s*0.08f);
                    canvas.drawCircle(cx - s*0.02f, cy + s*0.10f, s*0.09f, p);
                    line(canvas, p, cx - s*0.02f, cy + s*0.10f, cx + s*0.08f, cy + s*0.02f);
                    break;
                }
                case CAMERA: {
                    Path body = new Path();
                    body.addRoundRect(new RectF(cx - s*0.22f, cy - s*0.14f, cx + s*0.22f, cy + s*0.18f), s*0.06f, s*0.06f, Path.Direction.CW);
                    canvas.drawPath(body, p);
                    canvas.drawCircle(cx, cy + s*0.02f, s*0.09f, p);
                    line(canvas, p, cx - s*0.10f, cy - s*0.14f, cx - s*0.04f, cy - s*0.20f);
                    break;
                }
                case FILES: {
                    Path folder = new Path();
                    folder.moveTo(cx - s*0.22f, cy - s*0.14f);
                    folder.lineTo(cx - s*0.06f, cy - s*0.14f);
                    folder.lineTo(cx - s*0.02f, cy - s*0.08f);
                    folder.lineTo(cx + s*0.22f, cy - s*0.08f);
                    folder.lineTo(cx + s*0.22f, cy + s*0.16f);
                    folder.lineTo(cx - s*0.22f, cy + s*0.16f);
                    folder.close();
                    canvas.drawPath(folder, p);
                    break;
                }
                case STORE: {
                    // sac
                    Path bag = new Path();
                    bag.moveTo(cx - s*0.18f, cy - s*0.08f);
                    bag.lineTo(cx + s*0.18f, cy - s*0.08f);
                    bag.lineTo(cx + s*0.14f, cy + s*0.18f);
                    bag.lineTo(cx - s*0.14f, cy + s*0.18f);
                    bag.close();
                    canvas.drawPath(bag, p);
                    canvas.drawArc(new RectF(cx - s*0.10f, cy - s*0.20f, cx + s*0.10f, cy - s*0.02f), 180, 180, false, p);
                    break;
                }
                case WALLET: {
                    Path card = new Path();
                    card.addRoundRect(new RectF(cx - s*0.22f, cy - s*0.14f, cx + s*0.22f, cy + s*0.14f), s*0.05f, s*0.05f, Path.Direction.CW);
                    canvas.drawPath(card, p);
                    line(canvas, p, cx - s*0.22f, cy - s*0.04f, cx + s*0.22f, cy - s*0.04f);
                    break;
                }
                case MAPS: {
                    // pin
                    canvas.drawCircle(cx, cy - s*0.06f, s*0.12f, p);
                    Path pin = new Path();
                    pin.moveTo(cx - s*0.10f, cy + s*0.02f);
                    pin.lineTo(cx, cy + s*0.22f);
                    pin.lineTo(cx + s*0.10f, cy + s*0.02f);
                    canvas.drawPath(pin, p);
                    break;
                }
                case HEALTH: {
                    // coeur
                    Path heart = new Path();
                    heart.moveTo(cx, cy + s*0.16f);
                    heart.cubicTo(cx - s*0.28f, cy - s*0.02f, cx - s*0.16f, cy - s*0.20f, cx, cy - s*0.06f);
                    heart.cubicTo(cx + s*0.16f, cy - s*0.20f, cx + s*0.28f, cy - s*0.02f, cx, cy + s*0.16f);
                    canvas.drawPath(heart, p);
                    break;
                }
                case BROWSER: {
                    canvas.drawCircle(cx, cy, s*0.20f, p);
                    line(canvas, p, cx - s*0.20f, cy, cx + s*0.20f, cy);
                    canvas.drawArc(new RectF(cx - s*0.10f, cy - s*0.20f, cx + s*0.10f, cy + s*0.20f), 0, 360, false, p);
                    break;
                }
                case MAIL: {
                    Path env = new Path();
                    env.addRoundRect(new RectF(cx - s*0.22f, cy - s*0.14f, cx + s*0.22f, cy + s*0.14f), s*0.04f, s*0.04f, Path.Direction.CW);
                    canvas.drawPath(env, p);
                    line(canvas, p, cx - s*0.22f, cy - s*0.10f, cx, cy + s*0.04f);
                    line(canvas, p, cx + s*0.22f, cy - s*0.10f, cx, cy + s*0.04f);
                    break;
                }
                case REMINDERS: {
                    // liste a cocher
                    dot(canvas, p, cx - s*0.20f, cy - s*0.14f, s*0.035f);
                    line(canvas, p, cx - s*0.06f, cy - s*0.14f, cx + s*0.20f, cy - s*0.14f);
                    dot(canvas, p, cx - s*0.20f, cy, s*0.035f);
                    line(canvas, p, cx - s*0.06f, cy, cx + s*0.20f, cy);
                    dot(canvas, p, cx - s*0.20f, cy + s*0.14f, s*0.035f);
                    line(canvas, p, cx - s*0.06f, cy + s*0.14f, cx + s*0.20f, cy + s*0.14f);
                    break;
                }
                case PODCASTS: {
                    // micro
                    canvas.drawRoundRect(new RectF(cx - s*0.07f, cy - s*0.20f, cx + s*0.07f, cy + s*0.04f),
                            s*0.07f, s*0.07f, p);
                    canvas.drawArc(new RectF(cx - s*0.15f, cy - s*0.06f, cx + s*0.15f, cy + s*0.16f),
                            0, 180, false, p);
                    line(canvas, p, cx, cy + s*0.14f, cx, cy + s*0.20f);
                    break;
                }
                case HOME: {
                    // maison
                    Path roof = new Path();
                    roof.moveTo(cx - s*0.22f, cy - s*0.02f);
                    roof.lineTo(cx, cy - s*0.20f);
                    roof.lineTo(cx + s*0.22f, cy - s*0.02f);
                    canvas.drawPath(roof, p);
                    canvas.drawRoundRect(new RectF(cx - s*0.15f, cy - s*0.02f, cx + s*0.15f, cy + s*0.20f),
                            s*0.03f, s*0.03f, p);
                    break;
                }
                case COMPASS: {
                    canvas.drawCircle(cx, cy, s*0.21f, p);
                    Path needle = new Path();
                    needle.moveTo(cx, cy - s*0.15f);
                    needle.lineTo(cx + s*0.07f, cy);
                    needle.lineTo(cx, cy + s*0.15f);
                    needle.lineTo(cx - s*0.07f, cy);
                    needle.close();
                    canvas.drawPath(needle, p);
                    break;
                }
                case TIPS: {
                    // ampoule
                    canvas.drawCircle(cx, cy - s*0.06f, s*0.13f, p);
                    line(canvas, p, cx - s*0.06f, cy + s*0.10f, cx + s*0.06f, cy + s*0.10f);
                    line(canvas, p, cx - s*0.05f, cy + s*0.16f, cx + s*0.05f, cy + s*0.16f);
                    line(canvas, p, cx - s*0.10f, cy - s*0.14f, cx + s*0.10f, cy - s*0.14f);
                    break;
                }
                case JOURNAL: {
                    // carnet
                    canvas.drawRoundRect(new RectF(cx - s*0.16f, cy - s*0.20f, cx + s*0.16f, cy + s*0.20f),
                            s*0.04f, s*0.04f, p);
                    line(canvas, p, cx - s*0.06f, cy - s*0.08f, cx + s*0.08f, cy - s*0.08f);
                    line(canvas, p, cx - s*0.06f, cy, cx + s*0.08f, cy);
                    line(canvas, p, cx - s*0.06f, cy + s*0.08f, cx + s*0.02f, cy + s*0.08f);
                    break;
                }
                case SHORTCUTS: {
                    // eclairs
                    Path bolt = new Path();
                    bolt.moveTo(cx + s*0.06f, cy - s*0.20f);
                    bolt.lineTo(cx - s*0.10f, cy + s*0.02f);
                    bolt.lineTo(cx, cy + s*0.02f);
                    bolt.lineTo(cx - s*0.06f, cy + s*0.20f);
                    bolt.lineTo(cx + s*0.12f, cy - s*0.04f);
                    bolt.lineTo(cx + s*0.02f, cy - s*0.04f);
                    bolt.close();
                    canvas.drawPath(bolt, p);
                    break;
                }
                case TRANSLATE: {
                    // deux bulles
                    canvas.drawRoundRect(new RectF(cx - s*0.22f, cy - s*0.20f, cx + s*0.08f, cy + s*0.06f),
                            s*0.06f, s*0.06f, p);
                    canvas.drawRoundRect(new RectF(cx - s*0.08f, cy - s*0.04f, cx + s*0.22f, cy + s*0.20f),
                            s*0.06f, s*0.06f, p);
                    break;
                }
                default: {
                    canvas.drawCircle(cx, cy, s*0.16f, p);
                    break;
                }
            }
        }

        private void line(Canvas c, Paint p, float x1, float y1, float x2, float y2) {
            c.drawLine(x1, y1, x2, y2, p);
        }

        private void dot(Canvas c, Paint p, float x, float y, float r) {
            Paint old = new Paint(p);
            old.setStyle(Paint.Style.FILL);
            c.drawCircle(x, y, r, old);
        }

        @Override
        public void setAlpha(int alpha) {}

        @Override
        public void setColorFilter(android.graphics.ColorFilter colorFilter) {}

        @Override
        public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }
}
