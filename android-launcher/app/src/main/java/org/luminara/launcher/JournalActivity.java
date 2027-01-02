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

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Journal Luminara : entrees de journal avec humeur, persistees localement.
 * Design original.
 */
public class JournalActivity extends LuminaraActivity {

    private static final String PREFS = "luminara_journal";
    private static final String KEY = "entries_json";
    private LinearLayout listCol;

    private static final String[] MOODS = {"🙂", "😌", "😐", "😕", "🔥"};

    @Override
    protected String title() { return "Journal"; }

    @Override
    protected View buildContent() {
        LinearLayout col = Ui.column(this);

        FrameLayout compose = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout cCol = Ui.column(this);
        cCol.setPadding(dp(16), dp(12), dp(16), dp(12));
        compose.addView(cCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout moodRow = Ui.row(this);
        final int[] mood = {0};
        for (int i = 0; i < MOODS.length; i++) {
            final int idx = i;
            TextView m = Ui.text(this, MOODS[i], 22f, Ui.C_TEXT, Ui.TF_REG, Typeface.NORMAL);
            m.setPadding(dp(10), dp(4), dp(10), dp(4));
            m.setClickable(true);
            m.setOnClickListener(v -> {
                mood[0] = idx;
                toast("Humeur : " + MOODS[idx]);
            });
            moodRow.addView(m);
        }
        cCol.addView(moodRow);

        EditText input = new EditText(this);
        input.setHint("Ce que vous avez en tete...");
        input.setHintTextColor(0x80E9E7F6);
        input.setTextColor(Ui.C_TEXT);
        input.setMinLines(3);
        cCol.addView(input);
        cCol.addView(Ui.primaryButton(this, "Enregistrer l'entree", v -> {
            String t = input.getText().toString().trim();
            if (t.isEmpty()) { toast("Entree vide"); return; }
            List<Entry> entries = load();
            entries.add(0, new Entry(t, mood[0], System.currentTimeMillis()));
            save(entries);
            input.setText("");
            refresh();
        }));
        col.addView(compose);

        col.addView(Ui.sectionTitle(this, "Vos entrees"));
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
        List<Entry> entries = load();
        if (entries.isEmpty()) {
            TextView empty = Ui.text(this, "Votre journal est vide. Ecrivez votre premiere entree.",
                    14f, Ui.C_SUB, Ui.TF_REG, Typeface.NORMAL);
            empty.setPadding(dp(16), dp(14), dp(16), dp(14));
            listCol.addView(empty);
            return;
        }
        SimpleDateFormat fmt = new SimpleDateFormat("d MMMM yyyy, HH:mm", Locale.FRENCH);
        for (int i = 0; i < entries.size(); i++) {
            final int idx = i;
            Entry en = entries.get(i);
            LinearLayout row = Ui.column(this);
            row.setPadding(dp(16), dp(12), dp(16), dp(12));

            LinearLayout head = Ui.row(this);
            TextView mood = Ui.text(this, MOODS[Math.max(0, Math.min(MOODS.length - 1, en.mood))],
                    20f, Ui.C_TEXT, Ui.TF_REG, Typeface.NORMAL);
            head.addView(mood);
            TextView date = Ui.text(this, fmt.format(new Date(en.date)), 12f, Ui.C_SUB, Ui.TF_REG, Typeface.NORMAL);
            head.addView(date, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView del = Ui.text(this, "✕", 15f, Ui.C_RED, Ui.TF_REG, Typeface.NORMAL);
            del.setClickable(true);
            del.setPadding(dp(12), 0, 0, 0);
            del.setOnClickListener(v -> {
                List<Entry> cur = load();
                if (idx < cur.size()) { cur.remove(idx); save(cur); refresh(); }
            });
            head.addView(del);
            row.addView(head);

            TextView body = Ui.text(this, en.text, 15f, Ui.C_DIM, Ui.TF_REG, Typeface.NORMAL);
            body.setMaxLines(6);
            row.addView(body);

            listCol.addView(row);
            listCol.addView(Ui.divider(this));
        }
    }

    private List<Entry> load() {
        List<Entry> out = new ArrayList<>();
        try {
            SharedPreferences p = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            JSONArray arr = new JSONArray(p.getString(KEY, "[]"));
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                out.add(new Entry(o.optString("t", ""), o.optInt("m", 0), o.optLong("ts", 0)));
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private void save(List<Entry> entries) {
        try {
            JSONArray arr = new JSONArray();
            for (Entry en : entries) {
                JSONObject o = new JSONObject();
                o.put("t", en.text);
                o.put("m", en.mood);
                o.put("ts", en.date);
                arr.put(o);
            }
            getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putString(KEY, arr.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    private static final class Entry {
        final String text;
        final int mood;
        final long date;
        Entry(String t, int m, long d) { text = t; mood = m; date = d; }
    }
}
