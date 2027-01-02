package org.luminara.launcher;

import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Meteo Luminara : ecran original, donnees de demonstration hors-ligne.
 * Pour des donnees reelles, brancher une API (Open-Meteo sans cle, etc.).
 */
public class WeatherActivity extends LuminaraActivity {

    @Override
    protected String title() { return "Météo"; }

    @Override
    protected View buildContent() {
        LinearLayout col = Ui.column(this);

        FrameLayout hero = Ui.glassCard(this, 24f, 0x2BFFFFFF);
        LinearLayout heroCol = Ui.column(this);
        heroCol.setGravity(Gravity.CENTER_HORIZONTAL);
        heroCol.setPadding(dp(16), dp(24), dp(16), dp(24));
        hero.addView(heroCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        heroCol.addView(Ui.text(this, "Paris", 22f, Ui.C_TEXT, Ui.TF_MED, Typeface.NORMAL));
        heroCol.addView(Ui.text(this, "21°", 72f, Ui.C_TEXT, Ui.TF_LIGHT, Typeface.NORMAL));
        heroCol.addView(Ui.text(this, "Ensoleillé · Ressenti 22°", 15f, Ui.C_DIM, Ui.TF_REG, Typeface.NORMAL));
        heroCol.addView(Ui.text(this, "H: 24°  L: 15°", 14f, Ui.C_SUB, Ui.TF_REG, Typeface.NORMAL));
        col.addView(hero);

        col.addView(Ui.sectionTitle(this, "Heures suivantes"));
        FrameLayout hours = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout hoursCol = Ui.column(this);
        hours.addView(hoursCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        String[] h = {"Maintenant", "13h", "14h", "15h", "16h", "17h", "18h"};
        String[] t = {"21°", "22°", "23°", "23°", "22°", "20°", "19°"};
        for (int i = 0; i < h.length; i++) {
            hoursCol.addView(Ui.listRow(this, h[i], t[i], null));
            hoursCol.addView(Ui.divider(this));
        }
        col.addView(hours);

        col.addView(Ui.sectionTitle(this, "Prochains jours"));
        FrameLayout days = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout daysCol = Ui.column(this);
        days.addView(daysCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        String[] d = {"Aujourd'hui", "Demain", "Après-demain", "Dans 3 jours", "Dans 4 jours"};
        String[] dt = {"24° / 15°", "22° / 14°", "19° / 12°", "20° / 13°", "23° / 16°"};
        for (int i = 0; i < d.length; i++) {
            daysCol.addView(Ui.listRow(this, d[i], dt[i], null));
            daysCol.addView(Ui.divider(this));
        }
        col.addView(days);

        col.addView(Ui.spacer(this, 12));
        TextView note = Ui.text(this,
                "Données de démonstration hors-ligne. Branchez Open-Meteo (sans clé) pour du réel.",
                13f, Ui.C_SUB, Ui.TF_REG, Typeface.NORMAL);
        note.setGravity(Gravity.CENTER);
        col.addView(note);
        col.addView(Ui.spacer(this, 8));
        col.addView(Ui.primaryButton(this, "Ouvrir la météo système", v -> {
            try {
                android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_VIEW,
                        android.net.Uri.parse("https://open-meteo.com"));
                startActivity(i);
            } catch (Exception ignored) {}
        }));
        return col;
    }
}
