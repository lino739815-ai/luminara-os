package org.luminara.launcher;

import android.animation.TimeInterpolator;
import android.view.View;
import android.view.animation.PathInterpolator;

/**
 * Physique d'animation : ressorts amortis et courbes systeme.
 *
 * Toutes les animations du launcher passent par ces interpolateurs, ce qui
 * donne le meme "feeling" que les animations natives d'design original Luminara (ouverture
 * d'app, centre de controle, app library) tout en restant executes par le
 * Choreographer / RenderThread d'Android (donc 100% natif, fluide 120 Hz).
 */
public final class Easing {

    private Easing() {
    }

    /** Courbe d'acceleration systeme Android "emphasized" (M3 / iOS-like). */
    public static final TimeInterpolator IOS = new PathInterpolator(0.32f, 0.72f, 0f, 1f);

    /** Variante plus seche pour les sorties. */
    public static final TimeInterpolator OUT = new PathInterpolator(0.22f, 0f, 0f, 1f);

    /** Entree/sortie symetrique. */
    public static final TimeInterpolator IN_OUT = new PathInterpolator(0.4f, 0f, 0.2f, 1f);

    /** Ressort amorti (rebond discret, comme les ouvertures d'app iOS). */
    public static final TimeInterpolator SPRING = t -> spring(t, 0.62f, 13f);

    /** Ressort plus souple pour les panneaux (centre de controle). */
    public static final TimeInterpolator SPRING_SOFT = t -> spring(t, 0.74f, 10f);

    /** Ressort vif pour les appuis sur icone. */
    public static final TimeInterpolator SPRING_SNAPPY = t -> spring(t, 0.52f, 17f);

    /**
     * Reponse d'un ressort amorti sous-amorti, normalisee sur [0,1].
     *
     * @param t     temps normalise
     * @param zeta  taux d'amortissement (0.5 = rebond marque)
     * @param omega pulsation
     */
    public static float spring(float t, float zeta, float omega) {
        if (t <= 0f) {
            return 0f;
        }
        if (t >= 1f) {
            return 1f;
        }
        double wd = omega * Math.sqrt(1d - (double) zeta * zeta);
        double decay = Math.exp(-zeta * omega * t);
        double osc = Math.cos(wd * t) + (zeta * omega / wd) * Math.sin(wd * t);
        return (float) (1d - decay * osc);
    }

    // ------------------------------------------------------------------
    // raccourcis d'animation "natives" (ViewPropertyAnimator -> RenderThread)
    // ------------------------------------------------------------------

    /** Appui sur une icone : legere contraction. */
    public static void press(View v) {
        v.animate().cancel();
        v.animate().scaleX(0.90f).scaleY(0.90f)
                .setDuration(160).setInterpolator(IOS).start();
    }

    /** Relachement d'une icone : retour elastique. */
    public static void release(View v) {
        v.animate().cancel();
        v.animate().scaleX(1f).scaleY(1f)
                .setDuration(420).setInterpolator(SPRING).start();
    }

    /** Entree d'un element (fondu + zoom depuis 0.92). */
    public static void appear(View v) {
        v.setAlpha(0f);
        v.setScaleX(0.92f);
        v.setScaleY(0.92f);
        v.animate().alpha(1f).scaleX(1f).scaleY(1f)
                .setDuration(340).setInterpolator(SPRING).start();
    }

    /** Entree d'un element depuis un decalage vertical. */
    public static void appearFrom(View v, float dy) {
        v.setAlpha(0f);
        v.setTranslationY(dy);
        v.animate().alpha(1f).translationY(0f)
                .setDuration(380).setInterpolator(SPRING_SOFT).start();
    }

    /** Attache le feedback d'appui (contraction + ressort) a une vue. */
    public static void attachPress(final View v) {
        v.setOnTouchListener((view, ev) -> {
            int a = ev.getActionMasked();
            if (a == android.view.MotionEvent.ACTION_DOWN) {
                press(view);
            } else if (a == android.view.MotionEvent.ACTION_UP
                    || a == android.view.MotionEvent.ACTION_CANCEL) {
                release(view);
            }
            return false;
        });
    }
}
