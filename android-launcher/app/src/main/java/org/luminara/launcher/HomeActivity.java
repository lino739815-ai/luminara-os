package org.luminara.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Maison Luminara : pieces et appareils connectes (etat local persiste,
 * aucune donnee bancaire ou domotique tierce).
 * Design original.
 */
public class HomeActivity extends LuminaraActivity {

    private static final String PREFS = "luminara_home";
    private LinearLayout listCol;

    private static final String[][] ROOMS = {
            {"Salon", "Lampe", "TV", "Enceinte"},
            {"Cuisine", "Plafonnier", "Cafetiere"},
            {"Chambre", "Lampe de chevet", "Volets"},
    };

    @Override
    protected String title() { return "Maison"; }

    @Override
    protected View buildContent() {
        LinearLayout col = Ui.column(this);

        col.addView(Ui.sectionTitle(this, "Vos pieces"));
        FrameLayout box = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        listCol = Ui.column(this);
        box.addView(listCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(box);

        col.addView(Ui.spacer(this, 12));
        col.addView(Ui.primaryButton(this, "Ouvrir les reglages systeme", v ->
                startActivity(new android.content.Intent(android.provider.Settings.ACTION_SETTINGS))));

        refresh();
        return col;
    }

    private void refresh() {
        listCol.removeAllViews();
        for (String[] room : ROOMS) {
            TextView title = Ui.text(this, room[0].toUpperCase(java.util.Locale.FRENCH), 12f,
                    Ui.C_SUB, Ui.TF_MED, Typeface.BOLD);
            title.setLetterSpacing(0.06f);
            title.setPadding(dp(16), dp(16), dp(16), dp(6));
            listCol.addView(title);

            for (int i = 1; i < room.length; i++) {
                final String key = room[0] + "/" + room[i];
                LinearLayout row = Ui.row(this);
                row.setPadding(dp(16), dp(12), dp(16), dp(12));

                TextView name = Ui.text(this, room[i], 15f, Ui.C_TEXT, Ui.TF_REG, Typeface.NORMAL);
                row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                final TextView state = Ui.text(this, isOn(key) ? "Allumé" : "Éteint", 14f,
                        isOn(key) ? Ui.C_GREEN : Ui.C_SUB, Ui.TF_REG, Typeface.NORMAL);
                state.setClickable(true);
                state.setPadding(dp(12), 0, 0, 0);
                state.setOnClickListener(v -> {
                    setOn(key, !isOn(key));
                    refresh();
                });
                row.addView(state);

                listCol.addView(row);
                listCol.addView(Ui.divider(this));
            }
        }
        TextView note = Ui.text(this,
                "Les appareils affiches sont des Models de demonstration : l'etat est enregistre sur l'appareil.",
                13f, Ui.C_SUB, Ui.TF_REG, Typeface.NORMAL);
        note.setPadding(dp(16), dp(14), dp(16), dp(14));
        listCol.addView(note);
    }

    private boolean isOn(String key) {
        try {
            return getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(key, false);
        } catch (Exception e) {
            return false;
        }
    }

    private void setOn(String key, boolean value) {
        try {
            getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(key, value).apply();
        } catch (Exception ignored) {
        }
    }
}
