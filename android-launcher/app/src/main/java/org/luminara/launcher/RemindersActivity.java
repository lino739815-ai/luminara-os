package org.luminara.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.view.Gravity;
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
 * Rappels Luminara : listes de taches cochees, persistees localement.
 * Design original (cartes de verre, coche verte).
 */
public class RemindersActivity extends LuminaraActivity {

    private static final String PREFS = "luminara_reminders";
    private static final String KEY = "items_json";
    private LinearLayout listCol;

    @Override
    protected String title() { return "Rappels"; }

    @Override
    protected View buildContent() {
        LinearLayout col = Ui.column(this);

        FrameLayout compose = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout cCol = Ui.column(this);
        cCol.setPadding(dp(16), dp(12), dp(16), dp(12));
        compose.addView(cCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        EditText input = new EditText(this);
        input.setHint("Nouveau rappel...");
        input.setHintTextColor(0x80E9E7F6);
        input.setTextColor(Ui.C_TEXT);
        input.setSingleLine(true);
        cCol.addView(input);
        cCol.addView(Ui.primaryButton(this, "Ajouter", v -> {
            String t = input.getText().toString().trim();
            if (t.isEmpty()) { toast("Rappel vide"); return; }
            List<Item> items = load();
            items.add(0, new Item(t, false, System.currentTimeMillis()));
            save(items);
            input.setText("");
            refresh();
        }));
        col.addView(compose);

        col.addView(Ui.sectionTitle(this, "Vos rappels"));
        FrameLayout box = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        listCol = Ui.column(this);
        box.addView(listCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(box);
        refresh();
        return col;
    }

    private void refresh() {
        listCol.removeAllViews();
        List<Item> items = load();
        if (items.isEmpty()) {
            TextView empty = Ui.text(this, "Aucun rappel. Ajoutez une tache ci-dessus.",
                    14f, Ui.C_SUB, Ui.TF_REG, Typeface.NORMAL);
            empty.setPadding(dp(16), dp(14), dp(16), dp(14));
            listCol.addView(empty);
            return;
        }
        int done = 0;
        for (int i = 0; i < items.size(); i++) {
            final int idx = i;
            Item it = items.get(i);
            if (it.done) done++;
            LinearLayout row = Ui.row(this);
            row.setPadding(dp(16), dp(12), dp(16), dp(12));

            TextView check = Ui.text(this, it.done ? "☑" : "☐", 18f,
                    it.done ? Ui.C_GREEN : Ui.C_DIM, Ui.TF_REG, Typeface.NORMAL);
            check.setClickable(true);
            check.setPadding(0, 0, dp(12), 0);
            check.setOnClickListener(v -> {
                List<Item> cur = load();
                if (idx < cur.size()) {
                    cur.get(idx).done = !cur.get(idx).done;
                    save(cur);
                    refresh();
                }
            });
            row.addView(check);

            TextView label = Ui.text(this, it.text, 15f,
                    it.done ? Ui.C_SUB : Ui.C_TEXT, Ui.TF_REG, Typeface.NORMAL);
            label.setMaxLines(2);
            row.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView del = Ui.text(this, "✕", 15f, Ui.C_RED, Ui.TF_REG, Typeface.NORMAL);
            del.setClickable(true);
            del.setPadding(dp(12), 0, 0, 0);
            del.setOnClickListener(v -> {
                List<Item> cur = load();
                if (idx < cur.size()) { cur.remove(idx); save(cur); refresh(); }
            });
            row.addView(del);

            listCol.addView(row);
            listCol.addView(Ui.divider(this));
        }
        TextView summary = Ui.text(this, done + " / " + items.size() + " termines",
                13f, Ui.C_SUB, Ui.TF_REG, Typeface.NORMAL);
        summary.setPadding(dp(16), dp(12), dp(16), dp(12));
        listCol.addView(summary);
    }

    private List<Item> load() {
        List<Item> out = new ArrayList<>();
        try {
            SharedPreferences p = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            JSONArray arr = new JSONArray(p.getString(KEY, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                out.add(new Item(o.optString("t", ""), o.optBoolean("d", false),
                        o.optLong("ts", 0)));
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private void save(List<Item> items) {
        try {
            JSONArray arr = new JSONArray();
            for (Item it : items) {
                JSONObject o = new JSONObject();
                o.put("t", it.text);
                o.put("d", it.done);
                o.put("ts", it.date);
                arr.put(o);
            }
            getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putString(KEY, arr.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    private static final class Item {
        final String text;
        boolean done;
        final long date;
        Item(String t, boolean d, long ts) { text = t; done = d; date = ts; }
    }
}
