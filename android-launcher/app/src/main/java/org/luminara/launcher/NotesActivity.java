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
 * Notes Luminara : creation, edition, suppression, persistance locale.
 * Design original.
 */
public class NotesActivity extends LuminaraActivity {

    private static final String PREFS = "luminara_notes";
    private static final String KEY = "notes_json";
    private LinearLayout listCol;

    @Override
    protected String title() { return "Notes"; }

    @Override
    protected View buildContent() {
        LinearLayout col = Ui.column(this);

        FrameLayout compose = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout compCol = Ui.column(this);
        compCol.setPadding(dp(16), dp(12), dp(16), dp(12));
        compose.addView(compCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        EditText title = new EditText(this);
        title.setHint("Titre");
        title.setHintTextColor(0x80E9E7F6);
        title.setTextColor(Ui.C_TEXT);
        title.setSingleLine(true);
        compCol.addView(title);
        EditText body = new EditText(this);
        body.setHint("Votre note...");
        body.setHintTextColor(0x80E9E7F6);
        body.setTextColor(Ui.C_TEXT);
        body.setMinLines(3);
        compCol.addView(body);
        compCol.addView(Ui.primaryButton(this, "Ajouter la note", v -> {
            String t = title.getText().toString().trim();
            String b = body.getText().toString().trim();
            if (t.isEmpty() && b.isEmpty()) { toast("Note vide"); return; }
            List<Note> notes = load();
            notes.add(0, new Note(t.isEmpty() ? "Sans titre" : t, b, System.currentTimeMillis()));
            save(notes);
            title.setText("");
            body.setText("");
            refresh();
            toast("Note enregistrée");
        }));
        col.addView(compose);

        col.addView(Ui.sectionTitle(this, "Vos notes"));
        FrameLayout list = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        listCol = Ui.column(this);
        list.addView(listCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(list);
        refresh();
        return col;
    }

    private void refresh() {
        listCol.removeAllViews();
        List<Note> notes = load();
        if (notes.isEmpty()) {
            TextView empty = Ui.text(this, "Aucune note pour le moment.", 14f, Ui.C_SUB, Ui.TF_REG, Typeface.NORMAL);
            empty.setPadding(dp(16), dp(14), dp(16), dp(14));
            listCol.addView(empty);
            return;
        }
        for (int i = 0; i < notes.size(); i++) {
            final int idx = i;
            Note n = notes.get(i);
            LinearLayout row = Ui.column(this);
            row.setPadding(dp(16), dp(12), dp(16), dp(12));
            row.addView(Ui.text(this, n.title, 16f, Ui.C_TEXT, Ui.TF_MED, Typeface.BOLD));
            if (!n.body.isEmpty()) {
                TextView b = Ui.text(this, n.body, 14f, Ui.C_DIM, Ui.TF_REG, Typeface.NORMAL);
                b.setMaxLines(3);
                row.addView(b);
            }
            TextView del = Ui.text(this, "Supprimer", 13f, Ui.C_RED, Ui.TF_REG, Typeface.NORMAL);
            del.setClickable(true);
            del.setPadding(0, dp(6), 0, 0);
            del.setOnClickListener(v -> {
                List<Note> cur = load();
                if (idx < cur.size()) { cur.remove(idx); save(cur); refresh(); }
            });
            row.addView(del);
            listCol.addView(row);
            listCol.addView(Ui.divider(this));
        }
    }

    private List<Note> load() {
        List<Note> out = new ArrayList<>();
        try {
            SharedPreferences p = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            String json = p.getString(KEY, "[]");
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                out.add(new Note(o.optString("t", ""), o.optString("b", ""), o.optLong("d", 0)));
            }
        } catch (Exception ignored) {}
        return out;
    }

    private void save(List<Note> notes) {
        try {
            JSONArray arr = new JSONArray();
            for (Note n : notes) {
                JSONObject o = new JSONObject();
                o.put("t", n.title);
                o.put("b", n.body);
                o.put("d", n.date);
                arr.put(o);
            }
            getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply();
        } catch (Exception ignored) {}
    }

    private static final class Note {
        final String title;
        final String body;
        final long date;
        Note(String t, String b, long d) { title = t; body = b; date = d; }
    }
}
