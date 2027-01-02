package org.luminara.launcher;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Typeface;
import android.net.Uri;
import android.provider.Telephony;
import android.telephony.SmsManager;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * Messages Luminara : liste des conversations SMS, envoi reelle.
 * Design original.
 */
public class MessagesActivity extends LuminaraActivity {

    @Override
    protected String title() { return "Messages"; }

    @Override
    protected View buildContent() {
        LinearLayout col = Ui.column(this);

        // compose
        FrameLayout compose = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout compCol = Ui.column(this);
        compCol.setPadding(dp(16), dp(12), dp(16), dp(12));
        compose.addView(compCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        EditText to = new EditText(this);
        to.setHint("Destinataire (numéro)");
        to.setHintTextColor(0x80E9E7F6);
        to.setTextColor(Ui.C_TEXT);
        to.setSingleLine(true);
        compCol.addView(to);
        EditText body = new EditText(this);
        body.setHint("Votre message");
        body.setHintTextColor(0x80E9E7F6);
        body.setTextColor(Ui.C_TEXT);
        body.setMinLines(2);
        compCol.addView(body);
        compCol.addView(Ui.primaryButton(this, "Envoyer", v -> send(to.getText().toString().trim(), body.getText().toString())));
        col.addView(compose);

        col.addView(Ui.sectionTitle(this, "Conversations récentes"));
        FrameLayout list = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout listCol = Ui.column(this);
        list.addView(listCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        List<String[]> convs = loadConversations();
        if (convs.isEmpty()) {
            TextView empty = Ui.text(this, "Aucune conversation (autorisation SMS requise)", 14f, Ui.C_SUB, Ui.TF_REG, Typeface.NORMAL);
            empty.setPadding(dp(16), dp(14), dp(16), dp(14));
            listCol.addView(empty);
        } else {
            for (String[] c : convs) {
                listCol.addView(Ui.listRow(this, c[0], c[1], v -> {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("sms:" + Uri.encode(c[0])))); }
                    catch (Exception ignored) {}
                }));
                listCol.addView(Ui.divider(this));
            }
        }
        col.addView(list);

        col.addView(Ui.spacer(this, 12));
        col.addView(Ui.primaryButton(this, "Ouvrir l'app Messages système", v -> {
            try {
                String pkg = Telephony.Sms.getDefaultSmsPackage(this);
                Intent i = new Intent(Intent.ACTION_MAIN);
                if (pkg != null) i.setPackage(pkg);
                i.addCategory(Intent.CATEGORY_LAUNCHER);
                startActivity(i);
            }
            catch (Exception e) {
                try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("sms:"))); }
                catch (Exception ignored) {}
            }
        }));
        return col;
    }

    private void send(String to, String body) {
        if (to.isEmpty() || body.isEmpty()) { toast("Destinataire et message requis"); return; }
        if (checkSelfPermission(Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            toast("Autorisation d'envoi SMS requise");
            try { startActivity(new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(to)))); } catch (Exception ignored) {}
            return;
        }
        try {
            SmsManager.getDefault().sendTextMessage(to, null, body, null, null);
            toast("Message envoyé");
        } catch (Exception e) {
            toast("Envoi impossible : " + e.getMessage());
        }
    }

    private List<String[]> loadConversations() {
        List<String[]> out = new ArrayList<>();
        if (checkSelfPermission(Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED) return out;
        Cursor c = null;
        try {
            c = getContentResolver().query(Telephony.Sms.CONTENT_URI,
                    new String[]{Telephony.Sms.ADDRESS, Telephony.Sms.BODY},
                    null, null, Telephony.Sms.DATE + " DESC LIMIT 12");
            if (c != null) {
                while (c.moveToNext() && out.size() < 12) {
                    String addr = c.getString(0);
                    String b = c.getString(1);
                    if (addr != null) out.add(new String[]{addr, b == null ? "" : b});
                }
            }
        } catch (Exception ignored) {} finally { if (c != null) c.close(); }
        return out;
    }
}
