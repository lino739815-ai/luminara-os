package org.luminara.launcher;

import android.annotation.SuppressLint;
import android.graphics.Typeface;
import android.net.Uri;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Navigateur Luminara : vrai moteur WebView, barre d'adresse, historique,
 * favoris locaux. Design original (barre de verre + touches rondes).
 */
public class BrowserActivity extends LuminaraActivity {

    private WebView web;
    private EditText address;
    private FrameLayout favourites;

    private static final String PREFS = "luminara_browser";
    private static final String KEY_FAV = "favourites";

    @Override
    protected String title() { return "Navigateur"; }

    @Override
    protected boolean fillsScreen() { return true; }

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected View buildContent() {
        LinearLayout col = Ui.column(this);

        // barre d'adresse
        LinearLayout bar = Ui.row(this);
        bar.setPadding(dp(12), dp(6), dp(12), dp(6));
        address = new EditText(this);
        address.setSingleLine(true);
        address.setHint("Rechercher ou adresse");
        address.setTextColor(Ui.C_TEXT);
        address.setHintTextColor(Ui.C_SUB);
        address.setBackground(Ui.roundRect(this, 0x22FFFFFF, 12f, 0x33FFFFFF));
        address.setPadding(dp(12), dp(8), dp(12), dp(8));
        address.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        bar.addView(address, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView go = Ui.text(this, "Aller", 14f, Ui.C_ACCENT, Ui.TF_MED, Typeface.BOLD);
        go.setClickable(true);
        go.setPadding(dp(12), dp(8), dp(4), dp(8));
        go.setOnClickListener(v -> navigate(address.getText().toString().trim()));
        bar.addView(go);
        col.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // page
        web = new WebView(this);
        web.setBackgroundColor(0xFF0B0722);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setBuiltInZoomControls(true);
        web.setWebViewClient(new WebViewClient());
        web.loadUrl("https://duckduckgo.com");
        col.addView(web, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // favoris
        favourites = Ui.glassCard(this, 16f, 0x2BFFFFFF);
        LinearLayout favCol = Ui.column(this);
        favCol.setPadding(dp(14), dp(10), dp(14), dp(10));
        favourites.addView(favCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(favourites, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // barre d'actions
        LinearLayout actions = Ui.row(this);
        actions.setPadding(dp(12), dp(8), dp(12), dp(14));
        actions.setGravity(Gravity.CENTER);
        actions.addView(round("◀", v -> {
            if (web.canGoBack()) web.goBack();
        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        actions.addView(round("＋", v -> addFavourite()), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        actions.addView(round("⟳", v -> web.reload()), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        actions.addView(round("▶", v -> {
            if (web.canGoForward()) web.goForward();
        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        actions.addView(round("⌂", v -> web.loadUrl("https://duckduckgo.com")),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(actions, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        refreshFavourites();
        return col;
    }

    private TextView round(String label, View.OnClickListener click) {
        TextView t = Ui.text(this, label, 17f, Ui.C_TEXT, Ui.TF_MED, Typeface.NORMAL);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(10), dp(10), dp(10), dp(10));
        t.setClickable(true);
        t.setOnClickListener(click);
        Easing.attachPress(t);
        return t;
    }

    private void navigate(String query) {
        if (query == null || query.isEmpty()) {
            return;
        }
        String url = query;
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            if (url.contains(".") && !url.contains(" ")) {
                url = "https://" + url;
            } else {
                url = "https://duckduckgo.com/?q=" + Uri.encode(query);
            }
        }
        web.loadUrl(url);
        address.setText(url);
    }

    private void addFavourite() {
        String url = web.getUrl();
        if (url == null || url.isEmpty()) {
            return;
        }
        java.util.List<String> favs = loadFavourites();
        if (!favs.contains(url)) {
            favs.add(0, url);
            saveFavourites(favs);
            refreshFavourites();
            toast("Ajouté aux favoris");
        }
    }

    private void refreshFavourites() {
        if (favourites == null) {
            return;
        }
        LinearLayout col = (LinearLayout) favourites.getChildAt(0);
        col.removeAllViews();
        java.util.List<String> favs = loadFavourites();
        if (favs.isEmpty()) {
            TextView t = Ui.text(this, "Aucun favori — touchez ＋ pour en ajouter un.",
                    13f, Ui.C_SUB, Ui.TF_REG, Typeface.NORMAL);
            col.addView(t);
            return;
        }
        for (String f : favs) {
            final String url = f;
            TextView t = Ui.text(this, shortName(url), 14f, Ui.C_ACCENT, Ui.TF_REG, Typeface.NORMAL);
            t.setSingleLine(true);
            t.setClickable(true);
            t.setPadding(0, dp(6), 0, dp(6));
            t.setOnClickListener(v -> {
                web.loadUrl(url);
                address.setText(url);
            });
            col.addView(t);
        }
    }

    private static String shortName(String url) {
        try {
            String u = url.replaceFirst("^https?://", "");
            int slash = u.indexOf('/');
            return slash > 0 ? u.substring(0, slash) : u;
        } catch (Exception e) {
            return url;
        }
    }

    private java.util.List<String> loadFavourites() {
        java.util.List<String> out = new java.util.ArrayList<>();
        try {
            String raw = getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
                    .getString(KEY_FAV, "");
            if (raw == null || raw.isEmpty()) {
                return out;
            }
            for (String s : raw.split("\n")) {
                if (!s.trim().isEmpty()) {
                    out.add(s.trim());
                }
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private void saveFavourites(java.util.List<String> favs) {
        try {
            StringBuilder sb = new StringBuilder();
            for (String s : favs) {
                if (sb.length() > 0) sb.append('\n');
                sb.append(s);
            }
            getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).edit()
                    .putString(KEY_FAV, sb.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) {
            web.goBack();
            return;
        }
        super.onBackPressed();
    }
}
