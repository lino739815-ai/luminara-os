package org.luminara.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.view.View;

/**
 * Fond flou d'une carte de verre — le « backdrop » du Liquid Glass.
 *
 * Le launcher dessine lui-meme son fond d'ecran ({@link AuroraWallpaper}).
 * Cette vue redessine exactement la meme scene, decalee de facon a ce que le
 * fragment visible sous la carte corresponde a la zone de l'ecran ou se trouve
 * la carte, puis un {@link RenderEffect} de flou est applique par le
 * RenderThread. Resultat : un verre depoli reel, calcule par le GPU du
 * telephone, avec des API publiques uniquement (RenderEffect, API 31+).
 *
 * Aucune capture d'ecran, aucun bitmap, aucune librairie de blur.
 */
public class BackdropView extends View {

    private final AuroraWallpaper source;
    private final Path clipPath = new Path();
    private final int[] location = new int[2];
    private final RenderEffect effect;
    private float cornerRadiusPx = 0f;
    private boolean blurActive = true;

    public BackdropView(Context context, AuroraWallpaper source, float blurPx, float cornerPx) {
        super(context);
        this.source = source;
        this.cornerRadiusPx = cornerPx;
        RenderEffect created = null;
        if (blurPx > 0f) {
            try {
                created = RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP);
            } catch (Throwable t) {
                // certains GPU/ROM refusent le flou : on garde un verre teinte
                android.util.Log.e("Luminara", "RenderEffect indisponible", t);
                created = null;
            }
        }
        this.effect = created;
        if (effect != null) {
            try {
                setRenderEffect(effect);
            } catch (Throwable t) {
                android.util.Log.e("Luminara", "setRenderEffect refuse", t);
            }
        }
        setWillNotDraw(false);
    }

    /** Un flou par frame coute cher : on le coupe pendant les animations. */
    public void setBlurActive(boolean active) {
        if (blurActive == active) {
            return;
        }
        blurActive = active;
        setRenderEffect(active ? effect : null);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        try {
            drawBackdrop(canvas);
        } catch (Throwable t) {
            android.util.Log.e("Luminara", "BackdropView.onDraw", t);
        }
    }

    private void drawBackdrop(Canvas canvas) {
        if (source == null || getWidth() == 0 || getHeight() == 0) {
            return;
        }
        if (cornerRadiusPx > 0f) {
            clipPath.reset();
            clipPath.addRoundRect(0f, 0f, getWidth(), getHeight(),
                    cornerRadiusPx, cornerRadiusPx, Path.Direction.CW);
            canvas.clipPath(clipPath);
        }
        // position de la carte dans la fenetre -> on decale la scene pour
        // afficher la bonne portion de fond d'ecran
        getLocationInWindow(location);
        canvas.save();
        canvas.translate(-location[0] - source.getTranslationX(),
                -location[1] - source.getTranslationY());
        source.drawScene(canvas);
        canvas.restore();
    }
}
