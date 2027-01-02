package org.luminara.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

/**
 * Carte « verre dépoli » rendue nativement (Canvas + RenderNode).
 *
 * Reproduit le materiau de design original Luminara :
 *  - le flou d'arriere-plan est fourni par {@link BackdropView} (RenderEffect),
 *    place sous cette vue : ici on ne dessine que la teinte, le bord et le reflet,
 *  - teinte de verre multicouche,
 *  - bord lumineux (rim light) en degrade diagonal,
 *  - reflet speculaire en haut de la carte,
 *  - rayon d'angle "squircle" proche des formes continues d'iOS.
 *
 * Toutes les valeurs sont modifiables a chaud pour animer le verre.
 */
public class GlassView extends View {

    private final RectF box = new RectF();
    private final Path clip = new Path();
    private final Paint glassPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint specPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private float radiusPx = 0f;
    private int tint = Color.argb(38, 255, 255, 255);
    private int tintTop = 0;
    private float borderAlpha = 0.34f;
    private float specAlpha = 0.16f;
    private boolean specular = true;
    private boolean coloredBorder = false;
    private int borderColor = Color.WHITE;

    public GlassView(Context context) {
        this(context, null);
    }

    public GlassView(Context context, AttributeSet attrs) {
        super(context, attrs);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(Math.max(1.2f, dp(0.9f)));
        specPaint.setStyle(Paint.Style.FILL);
        setWillNotDraw(false);
    }

    // ------------------------------------------------------------------
    // reglages du verre
    // ------------------------------------------------------------------

    public GlassView radius(float dip) {
        this.radiusPx = dp(dip);
        invalidate();
        return this;
    }

    public GlassView tint(int color) {
        this.tint = color;
        invalidate();
        return this;
    }

    /** degrade vertical optionnel de la teinte (verre plus lumineux en haut). */
    public GlassView tintGradient(int top, int bottom) {
        this.tint = bottom;
        this.tintTop = top;
        invalidate();
        return this;
    }

    public float getTintRadius() {
        return radiusPx;
    }

    public Paint getGlassPaint() {
        return glassPaint;
    }

    public GlassView borderAlpha(float a) {
        this.borderAlpha = a;
        invalidate();
        return this;
    }

    public GlassView specular(boolean enabled) {
        this.specular = enabled;
        invalidate();
        return this;
    }

    public GlassView borderColor(int color) {
        this.borderColor = color;
        this.coloredBorder = true;
        invalidate();
        return this;
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        box.set(0f, 0f, w, h);
        // rayon explicite : 0 = carte rectangulaire (plein ecran), sinon coins arrondis
        float r = Math.max(0f, radiusPx);
        clip.reset();
        clip.addRoundRect(box, r, r, Path.Direction.CW);
        buildShaders(w, h);
    }

    private void buildShaders(int w, int h) {
        if (tintTop != 0) {
            glassPaint.setShader(new LinearGradient(0f, 0f, 0f, h,
                    tintTop, tint, Shader.TileMode.CLAMP));
        } else {
            glassPaint.setShader(null);
        }
        int edge = ((int) (255 * borderAlpha)) << 24 | (borderColor & 0x00FFFFFF);
        int edgeSoft = 0x00000000 | (borderColor & 0x00FFFFFF);
        borderPaint.setShader(new LinearGradient(0f, 0f, w, h,
                edge, edgeSoft, Shader.TileMode.CLAMP));
        specPaint.setShader(new LinearGradient(0f, 0f, 0f, h * 0.55f,
                0x44FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        try {
            drawGlass(canvas);
        } catch (Throwable t) {
            // un souci de rendu ne doit jamais fermer le launcher
            android.util.Log.e("Luminara", "GlassView.onDraw", t);
        }
    }

    private void drawGlass(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w == 0 || h == 0) {
            return;
        }
        if (clip.isEmpty()) {
            onSizeChanged(w, h, 0, 0);
        }
        canvas.save();
        canvas.clipPath(clip);

        // verre teinte
        glassPaint.setColor(tint);
        canvas.drawRect(box, glassPaint);

        // reflet superieur : donne la sensation de volume du liquide
        if (specular && specAlpha > 0f) {
            specPaint.setAlpha((int) (255 * Math.min(1f, specAlpha * 2.2f)));
            canvas.drawRect(0f, 0f, w, h, specPaint);
        }
        canvas.restore();

        // bord lumineux
        if (borderAlpha > 0f) {
            canvas.drawPath(clip, borderPaint);
        }
    }
}
