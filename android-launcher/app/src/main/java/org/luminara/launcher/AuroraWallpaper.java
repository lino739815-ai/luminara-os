package org.luminara.launcher;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;
import android.view.animation.LinearInterpolator;

/**
 * Fond d'ecran « Aurora » dessine nativement (aucune image, aucun asset).
 *
 * Un degrade profond + quatre halos lumineux qui respirent lentement,
 * pour donner aux cartes de verre quelque chose de colore a refracter.
 */
public class AuroraWallpaper extends View {

    private final Paint base = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint orb = new Paint(Paint.ANTI_ALIAS_FLAG);
    private Shader baseShader;
    private Shader violetShader;
    private Shader magentaShader;
    private Shader cyanShader;
    private Shader goldShader;

    private float phase = 0f;
    private float w = 0f;
    private float h = 0f;
    private ValueAnimator breathe;

    public AuroraWallpaper(Context context) {
        super(context);
        setWillNotDraw(false);
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldw, int oldh) {
        super.onSizeChanged(width, height, oldw, oldh);
        w = width;
        h = height;
        rebuild(width, height);
    }

    private void rebuild(int width, int height) {
        baseShader = new LinearGradient(0f, 0f, width * 0.35f, height,
                new int[]{0xFF2A1D62, 0xFF1A1244, 0xFF0B0722},
                new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP);
        float big = Math.max(width, height);
        violetShader = halo(width * 0.18f, height * 0.16f, big * 0.72f,
                0xFF7C5CFF, 0x003E2C99);
        magentaShader = halo(width * 0.92f, height * 0.26f, big * 0.55f,
                0xFFFF5EA8, 0x00FF5EA8);
        cyanShader = halo(width * 0.78f, height * 0.86f, big * 0.68f,
                0xFF22C8FF, 0x0022C8FF);
        goldShader = halo(width * 0.06f, height * 0.97f, big * 0.42f,
                0xFFFFC46B, 0x00FFC46B);
    }

    private Shader halo(float cx, float cy, float radius, int color, int transparent) {
        return new RadialGradient(cx, cy, radius,
                new int[]{color, transparent}, new float[]{0f, 1f}, Shader.TileMode.CLAMP);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        try {
            drawScene(canvas);
        } catch (Throwable t) {
            android.util.Log.e("Luminara", "AuroraWallpaper.onDraw", t);
        }
    }

    /**
     * Dessine la scene aurora complete dans le canvas fourni (coordonnees de
     * l'ecran). Utilise par {@link BackdropView} pour produire le fond flou
     * des cartes de verre : le meme dessin, vu a travers un RenderEffect.
     */
    public void drawScene(Canvas canvas) {
        if (w == 0f || h == 0f) {
            return;
        }
        base.setShader(baseShader);
        canvas.drawRect(0f, 0f, w, h, base);

        float p = phase;
        drawOrb(canvas, violetShader, (float) Math.sin(p) * w * 0.05f,
                (float) Math.cos(p * 0.8f) * h * 0.03f, 0.62f);
        drawOrb(canvas, magentaShader, (float) Math.cos(p * 0.65f) * w * 0.04f,
                (float) Math.sin(p * 1.1f) * h * 0.02f, 0.42f);
        drawOrb(canvas, cyanShader, (float) Math.sin(p * 0.9f + 1f) * w * 0.05f,
                (float) Math.cos(p * 0.7f) * h * 0.03f, 0.50f);
        drawOrb(canvas, goldShader, (float) Math.cos(p * 0.5f + 2f) * w * 0.03f,
                (float) Math.sin(p * 0.8f + 1f) * h * 0.02f, 0.55f);
    }

    private void drawOrb(Canvas canvas, Shader shader, float dx, float dy, float alpha) {
        orb.setShader(shader);
        orb.setAlpha((int) (255 * alpha));
        canvas.save();
        canvas.translate(dx, dy);
        canvas.drawPaint(orb);
        canvas.restore();
    }

    /** Respiration tres lente des halos (60 s aller-retour). */
    public void startBreathing() {
        if (breathe != null) {
            return;
        }
        breathe = ValueAnimator.ofFloat(0f, (float) (Math.PI * 2f));
        breathe.setDuration(60000L);
        breathe.setRepeatCount(ValueAnimator.INFINITE);
        breathe.setRepeatMode(ValueAnimator.RESTART);
        breathe.setInterpolator(new LinearInterpolator());
        breathe.addUpdateListener(a -> {
            phase = (float) a.getAnimatedValue();
            invalidate();
        });
        breathe.start();
    }

    public void stopBreathing() {
        if (breathe != null) {
            breathe.cancel();
            breathe = null;
        }
    }
}
