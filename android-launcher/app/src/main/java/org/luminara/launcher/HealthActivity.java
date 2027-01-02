package org.luminara.launcher;

import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Sante Luminara : resume original, donnees de demonstration.
 * Aucune donnee medicale reelle.
 */
public class HealthActivity extends LuminaraActivity {

    @Override
    protected String title() { return "Santé"; }

    @Override
    protected View buildContent() {
        LinearLayout col = Ui.column(this);

        FrameLayout hero = Ui.glassCard(this, 24f, 0x2BFFFFFF);
        LinearLayout heroCol = Ui.column(this);
        heroCol.setGravity(Gravity.CENTER_HORIZONTAL);
        heroCol.setPadding(dp(16), dp(20), dp(16), dp(20));
        hero.addView(heroCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        heroCol.addView(Ui.text(this, "Aujourd'hui", 15f, Ui.C_SUB, Ui.TF_MED, Typeface.BOLD));
        heroCol.addView(Ui.text(this, "6 420 pas", 36f, Ui.C_TEXT, Ui.TF_LIGHT, Typeface.NORMAL));
        heroCol.addView(Ui.text(this, "Objectif : 10 000 pas", 14f, Ui.C_DIM, Ui.TF_REG, Typeface.NORMAL));
        col.addView(hero);

        col.addView(Ui.sectionTitle(this, "Activité"));
        FrameLayout act = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout actCol = Ui.column(this);
        act.addView(actCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        actCol.addView(Ui.listRow(this, "Pas", "6 420", null));
        actCol.addView(Ui.divider(this));
        actCol.addView(Ui.listRow(this, "Distance", "4,8 km", null));
        actCol.addView(Ui.divider(this));
        actCol.addView(Ui.listRow(this, "Calories", "312 kcal", null));
        actCol.addView(Ui.divider(this));
        actCol.addView(Ui.listRow(this, "Minutes actives", "42 min", null));
        col.addView(act);

        col.addView(Ui.sectionTitle(this, "Bien-être"));
        FrameLayout well = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout wellCol = Ui.column(this);
        well.addView(wellCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        wellCol.addView(Ui.listRow(this, "Sommeil (nuit dernière)", "7 h 12", null));
        wellCol.addView(Ui.divider(this));
        wellCol.addView(Ui.listRow(this, "Fréquence cardiaque", "72 bpm", null));
        col.addView(well);

        col.addView(Ui.spacer(this, 12));
        TextView note = Ui.text(this,
                "Données de démonstration. Connectez une source Health Connect pour du réel.",
                13f, Ui.C_SUB, Ui.TF_REG, Typeface.NORMAL);
        note.setGravity(Gravity.CENTER);
        col.addView(note);
        return col;
    }
}
