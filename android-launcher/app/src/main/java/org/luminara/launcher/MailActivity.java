package org.luminara.launcher;

import android.annotation.SuppressLint;
import android.content.Intent;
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
 * Mail Luminara : boite mail web (fournisseurs au choix) + composition
 * vers l'app Mail du systeme. Design original.
 */
public class MailActivity extends LuminaraActivity {

    private FrameLayout host;
    private WebView web;

    @Override
    protected String title() { return "Mail"; }

    @Override
    protected boolean fillsScreen() { return true; }

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected View buildContent() {
        host = new FrameLayout(this);
        showList();
        return host;
    }

    private void showList() {
        host.removeAllViews();
        LinearLayout col = Ui.column(this);
        col.setPadding(dp(16), dp(8), dp(16), dp(24));

        FrameLayout compose = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout cCol = Ui.column(this);
        cCol.setPadding(dp(16), dp(12), dp(16), dp(12));
        compose.addView(cCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        EditText to = new EditText(this);
        to.setHint("Destinataire");
        to.setHintTextColor(0x80E9E7F6);
        to.setTextColor(Ui.C_TEXT);
        to.setSingleLine(true);
        cCol.addView(to);
        EditText subject = new EditText(this);
        subject.setHint("Objet");
        subject.setHintTextColor(0x80E9E7F6);
        subject.setTextColor(Ui.C_TEXT);
        subject.setSingleLine(true);
        cCol.addView(subject);
        EditText body = new EditText(this);
        body.setHint("Message");
        body.setHintTextColor(0x80E9E7F6);
        body.setTextColor(Ui.C_TEXT);
        body.setMinLines(3);
        cCol.addView(body);
        cCol.addView(Ui.primaryButton(this, "Envoyer avec l'app Mail système", v -> {
            String addr = to.getText().toString().trim();
            if (addr.isEmpty()) { toast("Destinataire requis"); return; }
            Intent i = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + addr));
            i.putExtra(Intent.EXTRA_SUBJECT, subject.getText().toString().trim());
            i.putExtra(Intent.EXTRA_TEXT, body.getText().toString());
            try {
                startActivity(i);
            } catch (Exception e) {
                toast("Aucune app Mail installee");
            }
        }));
        col.addView(compose);

        col.addView(Ui.sectionTitle(this, "Boites mail"));
        FrameLayout box = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout bCol = Ui.column(this);
        box.addView(bCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        String[][] providers = {
                {"Gmail", "https://mail.google.com"},
                {"Outlook", "https://outlook.live.com/mail"},
                {"Yahoo Mail", "https://mail.yahoo.com"},
                {"Proton Mail", "https://mail.proton.me"},
        };
        for (String[] p : providers) {
            bCol.addView(Ui.listRow(this, p[0], "Web", v -> openWeb(p[1])));
            bCol.addView(Ui.divider(this));
        }
        col.addView(box);
        host.addView(col, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void openWeb(String url) {
        host.removeAllViews();
        LinearLayout col = Ui.column(this);

        LinearLayout bar = Ui.row(this);
        bar.setPadding(dp(12), dp(6), dp(12), dp(6));
        TextView back = Ui.text(this, "‹ Boîtes mail", 15f, Ui.C_ACCENT, Ui.TF_REG, Typeface.NORMAL);
        back.setClickable(true);
        back.setPadding(0, dp(8), dp(8), dp(8));
        back.setOnClickListener(v -> showList());
        Easing.attachPress(back);
        bar.addView(back);
        TextView urlLabel = Ui.text(this, url.replaceFirst("^https://", ""), 13f, Ui.C_SUB, Ui.TF_REG, Typeface.NORMAL);
        urlLabel.setSingleLine(true);
        bar.addView(urlLabel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        web = new WebView(this);
        web.setBackgroundColor(0xFF0B0722);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.setWebViewClient(new WebViewClient());
        web.loadUrl(url);
        col.addView(web, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        host.addView(col, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) {
            web.goBack();
            return;
        }
        if (web != null) {
            web = null;
            showList();
            return;
        }
        super.onBackPressed();
    }
}
