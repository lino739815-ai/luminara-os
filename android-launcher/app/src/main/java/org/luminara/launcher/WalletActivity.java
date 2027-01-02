package org.luminara.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Portefeuille Luminara : cartes stockees localement (demonstration).
 * Aucun paiement reel, aucune donnee bancaire. Design original.
 */
public class WalletActivity extends LuminaraActivity {

    private static final String PREFS = "luminara_wallet";
    private static final String KEY = "cards_json";
    private LinearLayout listCol;

    @Override
    protected String title() { return "Portefeuille"; }

    @Override
    protected View buildContent() {
        LinearLayout col = Ui.column(this);

        TextView intro = Ui.text(this,
                "Cartes de démonstration stockées uniquement sur cet appareil. Aucun paiement réel.",
                14f, Ui.C_DIM, Ui.TF_REG, Typeface.NORMAL);
        col.addView(intro);
        col.addView(Ui.spacer(this, 8));

        FrameLayout list = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        listCol = Ui.column(this);
        list.addView(listCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(list);

        col.addView(Ui.sectionTitle(this, "Ajouter une carte (démo)"));
        FrameLayout add = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout addCol = Ui.column(this);
        addCol.setPadding(dp(16), dp(12), dp(16), dp(12));
        add.addView(addCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        EditText name = new EditText(this);
        name.setHint("Nom de la carte");
        name.setHintTextColor(0x80E9E7F6);
        name.setTextColor(Ui.C_TEXT);
        name.setSingleLine(true);
        addCol.addView(name);
        EditText last = new EditText(this);
        last.setHint("4 derniers chiffres");
        last.setHintTextColor(0x80E9E7F6);
        last.setTextColor(Ui.C_TEXT);
        last.setSingleLine(true);
        addCol.addView(last);
        addCol.addView(Ui.primaryButton(this, "Ajouter", v -> {
            String n = name.getText().toString().trim();
            String l = last.getText().toString().trim();
            if (n.isEmpty()) { toast("Nom requis"); return; }
            List<Card> cards = load();
            cards.add(new Card(n, l));
            save(cards);
            name.setText("");
            last.setText("");
            refresh();
        }));
        col.addView(add);
        refresh();
        return col;
    }

    private void refresh() {
        listCol.removeAllViews();
        List<Card> cards = load();
        if (cards.isEmpty()) {
            TextView empty = Ui.text(this, "Aucune carte. Ajoutez-en une ci-dessous.", 14f, Ui.C_SUB, Ui.TF_REG, Typeface.NORMAL);
            empty.setPadding(dp(16), dp(14), dp(16), dp(14));
            listCol.addView(empty);
            return;
        }
        for (int i = 0; i < cards.size(); i++) {
            final int idx = i;
            Card c = cards.get(i);
            LinearLayout row = Ui.column(this);
            row.setPadding(dp(16), dp(12), dp(16), dp(12));
            row.addView(Ui.text(this, c.name, 16f, Ui.C_TEXT, Ui.TF_MED, Typeface.BOLD));
            row.addView(Ui.text(this, "•••• " + (c.last.isEmpty() ? "0000" : c.last), 14f, Ui.C_DIM, Ui.TF_REG, Typeface.NORMAL));
            TextView del = Ui.text(this, "Retirer", 13f, Ui.C_RED, Ui.TF_REG, Typeface.NORMAL);
            del.setClickable(true);
            del.setPadding(0, dp(6), 0, 0);
            del.setOnClickListener(v -> {
                List<Card> cur = load();
                if (idx < cur.size()) { cur.remove(idx); save(cur); refresh(); }
            });
            row.addView(del);
            listCol.addView(row);
            listCol.addView(Ui.divider(this));
        }
    }

    private List<Card> load() {
        List<Card> out = new ArrayList<>();
        try {
            SharedPreferences p = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            JSONArray arr = new JSONArray(p.getString(KEY, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                out.add(new Card(o.optString("n", ""), o.optString("l", "")));
            }
        } catch (Exception ignored) {}
        return out;
    }

    private void save(List<Card> cards) {
        try {
            JSONArray arr = new JSONArray();
            for (Card c : cards) {
                JSONObject o = new JSONObject();
                o.put("n", c.name);
                o.put("l", c.last);
                arr.put(o);
            }
            getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply();
        } catch (Exception ignored) {}
    }

    private static final class Card {
        final String name;
        final String last;
        Card(String n, String l) { name = n; last = l; }
    }
}
