package org.luminara.launcher;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Helpers d'interface partages par toutes les apps Luminara.
 * Aucune dependance externe : vues natives uniquement.
 */
final class Ui {

    static final int C_TEXT = 0xFFFFFFFF;
    static final int C_DIM = 0xCCE9E7F6;
    static final int C_SUB = 0x99E9E7F6;
    static final int C_ACCENT = 0xFF0A84FF;
    static final int C_GREEN = 0xFF30D158;
    static final int C_RED = 0xFFFF453A;
    static final int C_CARD = 0x2BFFFFFF;

    static final Typeface TF_REG = Typeface.create("sans-serif", Typeface.NORMAL);
    static final Typeface TF_MED = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    static final Typeface TF_LIGHT = Typeface.create("sans-serif-light", Typeface.NORMAL);

    private Ui() {}

    static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    static TextView text(Context c, String value, float sizeSp, int color, Typeface tf, int style) {
        TextView t = new TextView(c);
        t.setText(value);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        t.setTextColor(color);
        t.setTypeface(tf, style);
        t.setIncludeFontPadding(false);
        return t;
    }

    static GradientDrawable roundRect(Context c, int fill, float radiusDp, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(fill);
        g.setCornerRadius(dp(c, radiusDp));
        if (stroke != 0) {
            g.setStroke(Math.max(1, dp(c, 0.8f)), stroke);
        }
        return g;
    }

    static FrameLayout glassCard(Context c, float radiusDp, int tint) {
        FrameLayout f = new FrameLayout(c);
        GlassView g = new GlassView(c);
        g.radius(radiusDp).tint(tint);
        f.addView(g, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        f.setClipChildren(false);
        return f;
    }

    static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    static View spacer(Context c, int hDp) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(c, hDp)));
        return v;
    }

    /** Ligne de liste groupee : icone + titre + sous-titre + chevron. */
    static View listRow(Context c, String title, String subtitle, View.OnClickListener click) {
        LinearLayout r = row(c);
        r.setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 12));
        TextView t = text(c, title, 15f, C_TEXT, TF_REG, Typeface.NORMAL);
        r.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (subtitle != null && !subtitle.isEmpty()) {
            TextView s = text(c, subtitle, 13f, C_SUB, TF_REG, Typeface.NORMAL);
            s.setGravity(Gravity.END);
            r.addView(s, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        if (click != null) {
            r.setClickable(true);
            r.setOnClickListener(click);
            Easing.attachPress(r);
        }
        return r;
    }

    static View sectionTitle(Context c, String title) {
        TextView t = text(c, title.toUpperCase(java.util.Locale.FRENCH), 12f, C_SUB, TF_MED, Typeface.BOLD);
        t.setLetterSpacing(0.06f);
        t.setPadding(dp(c, 20), dp(c, 18), dp(c, 20), dp(c, 6));
        return t;
    }

    static View divider(Context c) {
        View v = new View(c);
        v.setBackgroundColor(0x22FFFFFF);
        v.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(c, 0.5f))));
        return v;
    }

    static View primaryButton(Context c, String label, View.OnClickListener click) {
        FrameLayout f = glassCard(c, 16f, C_ACCENT);
        TextView t = text(c, label, 15f, Color.WHITE, TF_MED, Typeface.BOLD);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 16), dp(c, 14), dp(c, 16), dp(c, 14));
        f.addView(t, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        f.setClickable(true);
        f.setOnClickListener(click);
        Easing.attachPress(f);
        return f;
    }

    static View dangerButton(Context c, String label, View.OnClickListener click) {
        FrameLayout f = glassCard(c, 16f, 0x33FF453A);
        TextView t = text(c, label, 15f, 0xFFFF6961, TF_MED, Typeface.NORMAL);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 16), dp(c, 14), dp(c, 16), dp(c, 14));
        f.addView(t, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        f.setClickable(true);
        f.setOnClickListener(click);
        Easing.attachPress(f);
        return f;
    }

    static void attachPress(View v) {
        Easing.attachPress(v);
    }
}
