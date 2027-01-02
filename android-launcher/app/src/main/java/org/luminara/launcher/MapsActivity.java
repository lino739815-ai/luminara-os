package org.luminara.launcher;

import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Cartes Luminara : recherche d'adresse via l'app cartes systeme.
 * Design original.
 */
public class MapsActivity extends LuminaraActivity {

    @Override
    protected String title() { return "Cartes"; }

    @Override
    protected View buildContent() {
        LinearLayout col = Ui.column(this);

        FrameLayout search = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout searchCol = Ui.column(this);
        searchCol.setPadding(dp(16), dp(12), dp(16), dp(12));
        search.addView(searchCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        EditText q = new EditText(this);
        q.setHint("Rechercher une adresse, un lieu...");
        q.setHintTextColor(0x80E9E7F6);
        q.setTextColor(Ui.C_TEXT);
        q.setSingleLine(true);
        searchCol.addView(q);
        searchCol.addView(Ui.primaryButton(this, "Rechercher", v -> {
            String query = q.getText().toString().trim();
            if (query.isEmpty()) { toast("Entrez une recherche"); return; }
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(query))));
            } catch (Exception e) {
                try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.openstreetmap.org/search?query=" + Uri.encode(query)))); }
                catch (Exception ignored) {}
            }
        }));
        col.addView(search);

        col.addView(Ui.sectionTitle(this, "Lieux rapides"));
        FrameLayout places = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout placesCol = Ui.column(this);
        places.addView(placesCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        String[][] quick = {
                {"Paris", "Paris, France"},
                {"Tour Eiffel", "Tour Eiffel, Paris"},
                {"Gare du Nord", "Gare du Nord, Paris"},
                {"Aéroport CDG", "Aéroport Charles de Gaulle"},
        };
        for (String[] p : quick) {
            final String query = p[1];
            placesCol.addView(Ui.listRow(this, p[0], query, v -> {
                try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(query)))); }
                catch (Exception ignored) {}
            }));
            placesCol.addView(Ui.divider(this));
        }
        col.addView(places);

        col.addView(Ui.spacer(this, 12));
        col.addView(Ui.primaryButton(this, "Ouvrir OpenStreetMap", v -> {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.openstreetmap.org"))); }
            catch (Exception ignored) {}
        }));
        return col;
    }
}
