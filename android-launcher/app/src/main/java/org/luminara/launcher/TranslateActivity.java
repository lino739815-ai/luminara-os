package org.luminara.launcher;

import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.HashMap;
import java.util.Map;

/**
 * Traduire Luminara : mini dictionnaire hors-ligne FR/EN + traduction
 * phrase par phrase. Aucune requete reseau, aucune donnee envoyee.
 */
public class TranslateActivity extends LuminaraActivity {

    private final Map<String, String> fr = new HashMap<>();
    private final Map<String, String> en = new HashMap<>();

    private EditText input;
    private TextView result;
    private TextView hint;

    @Override
    protected String title() { return "Traduire"; }

    @Override
    protected View buildContent() {
        loadDictionary();

        LinearLayout col = Ui.column(this);

        FrameLayout card = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout cCol = Ui.column(this);
        cCol.setPadding(dp(16), dp(12), dp(16), dp(12));
        card.addView(cCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        input = new EditText(this);
        input.setHint("Ecrire en francais...");
        input.setHintTextColor(0x80E9E7F6);
        input.setTextColor(Ui.C_TEXT);
        input.setSingleLine(true);
        cCol.addView(input);

        cCol.addView(Ui.primaryButton(this, "Traduire", v -> translate()));
        col.addView(card);

        FrameLayout out = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout oCol = Ui.column(this);
        oCol.setPadding(dp(16), dp(14), dp(16), dp(14));
        out.addView(oCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        result = Ui.text(this, "Votre traduction apparaitra ici.", 16f, Ui.C_TEXT, Ui.TF_MED, Typeface.NORMAL);
        oCol.addView(result);
        hint = Ui.text(this, "Dictionnaire local : environ 90 mots courants, sans connexion.",
                12f, Ui.C_SUB, Ui.TF_REG, Typeface.NORMAL);
        hint.setPadding(0, dp(10), 0, 0);
        oCol.addView(hint);
        col.addView(out);

        col.addView(Ui.spacer(this, 12));
        col.addView(Ui.listRow(this, "Exemple", "bonjour -> hello", v -> {
            input.setText("bonjour");
            translate();
        }));
        return col;
    }

    private void translate() {
        String raw = input.getText().toString().trim();
        if (raw.isEmpty()) {
            result.setText("Saisissez un mot a traduire.");
            return;
        }
        String lower = raw.toLowerCase(java.util.Locale.FRENCH);
        String direct = fr.get(lower);
        if (direct != null) {
            result.setText(raw + "  →  " + direct);
            return;
        }
        String back = en.get(lower);
        if (back != null) {
            result.setText(raw + "  →  " + back);
            return;
        }
        // phrase : mot a mot
        String[] words = lower.split("[^a-zA-Z']+");
        StringBuilder sb = new StringBuilder();
        boolean known = false;
        for (String w : words) {
            if (w.isEmpty()) {
                continue;
            }
            String tr = fr.get(w);
            if (tr == null) {
                tr = en.get(w);
            }
            if (tr == null) {
                sb.append(w).append(' ');
            } else {
                known = true;
                sb.append(tr).append(' ');
            }
        }
        if (known) {
            result.setText(sb.toString().trim());
        } else {
            result.setText("Mot introuvable dans le dictionnaire local.");
        }
    }

    private void loadDictionary() {
        String[][] pairs = {
                {"bonjour", "hello"}, {"bonsoir", "good evening"}, {"merci", "thank you"},
                {"salut", "hi"}, {"oui", "yes"}, {"non", "no"}, {"amour", "love"},
                {"maison", "home"}, {"voiture", "car"}, {"travail", "work"}, {"eau", "water"},
                {"pain", "bread"}, {"chat", "cat"}, {"chien", "dog"}, {"lune", "moon"},
                {"soleil", "sun"}, {"ciel", "sky"}, {"ami", "friend"}, {"femme", "woman"},
                {"homme", "man"}, {"enfant", "child"}, {"jour", "day"}, {"nuit", "night"},
                {"temps", "time"}, {"maison", "house"}, {"porte", "door"}, {"fenetre", "window"},
                {"table", "table"}, {"chaise", "chair"}, {"livre", "book"}, {"ecran", "screen"},
                {"telephone", "phone"}, {"photo", "photo"}, {"video", "video"},
                {"musique", "music"}, {"ville", "city"}, {"pays", "country"}, {"monde", "world"},
                {"route", "road"}, {"train", "train"}, {"avion", "plane"}, {"velo", "bike"},
                {"argent", "money"}, {"prix", "price"}, {"magasin", "store"}, {"restaurant", "restaurant"},
                {"ecole", "school"}, {"hopital", "hospital"}, {"bureau", "office"},
                {"laisser", "leave"}, {"venir", "come"}, {"aller", "go"}, {"voir", "see"},
                {"aimer", "like"}, {"vouloir", "want"}, {"pouvoir", "can"}, {"devoir", "must"},
                {"faire", "do"}, {"prendre", "take"}, {"donner", "give"}, {"mettre", "put"},
                {"dire", "say"}, {"savoir", "know"}, {"croire", "believe"}, {"sentir", "feel"},
                {"vivre", "live"}, {"travailler", "work"}, {"manger", "eat"}, {"boire", "drink"},
                {"dormir", "sleep"}, {"marcher", "walk"}, {"courir", "run"}, {"nager", "swim"},
                {"rire", "laugh"}, {"pleurer", "cry"}, {"chanter", "sing"}, {"lire", "read"},
                {"ecrire", "write"}, {"apprendre", "learn"}, {"comprendre", "understand"},
                {"parler", "speak"}, {"ecouter", "listen"}, {"regarder", "watch"},
                {"grand", "big"}, {"petit", "small"}, {"beau", "beautiful"}, {"bon", "good"},
                {"mauvais", "bad"}, {"nouveau", "new"}, {"vieux", "old"}, {"jeune", "young"},
                {"rapide", "fast"}, {"lent", "slow"}, {"chaud", "hot"}, {"froid", "cold"},
                {"travail", "job"}, {"argent", "cash"}, {"vie", "life"}, {"main", "hand"},
                {"tete", "head"}, {"coeur", "heart"}, {"ville", "town"}, {"route", "street"},
                {"ecole", "college"}, {"café", "coffee"}, {"the", "tea"}, {"sucre", "sugar"},
                {"sel", "salt"}, {"fromage", "cheese"}, {"pomme", "apple"}, {"orange", "orange"},
        };
        for (String[] p : pairs) {
            fr.put(p[0], p[1]);
            en.put(p[1], p[0]);
        }
    }
}
