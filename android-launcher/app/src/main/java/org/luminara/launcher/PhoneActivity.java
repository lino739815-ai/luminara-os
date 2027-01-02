package org.luminara.launcher;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Typeface;
import android.net.Uri;
import android.provider.CallLog;
import android.provider.ContactsContract;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * Telephone Luminara : clavier numerique, appel, recents, contacts.
 * Design original, fonctions reelles via intents systeme.
 */
public class PhoneActivity extends LuminaraActivity {

    private TextView numberView;
    private final StringBuilder number = new StringBuilder();

    @Override
    protected String title() { return "Téléphone"; }

    @Override
    protected View buildContent() {
        LinearLayout col = Ui.column(this);

        FrameLayout card = Ui.glassCard(this, 24f, 0x2BFFFFFF);
        LinearLayout inner = Ui.column(this);
        inner.setPadding(dp(16), dp(16), dp(16), dp(16));
        card.addView(inner, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        numberView = Ui.text(this, "", 34f, Ui.C_TEXT, Ui.TF_LIGHT, Typeface.NORMAL);
        numberView.setGravity(Gravity.CENTER);
        numberView.setMinHeight(dp(52));
        inner.addView(numberView);

        // clavier 3x4
        String[] keys = {"1","2","3","4","5","6","7","8","9","*","0","#"};
        for (int r = 0; r < 4; r++) {
            LinearLayout row = Ui.row(this);
            row.setGravity(Gravity.CENTER);
            for (int c = 0; c < 3; c++) {
                String k = keys[r * 3 + c];
                FrameLayout key = Ui.glassCard(this, 20f, 0x1FFFFFFF);
                TextView kt = Ui.text(this, k, 24f, Ui.C_TEXT, Ui.TF_REG, Typeface.NORMAL);
                kt.setGravity(Gravity.CENTER);
                kt.setPadding(dp(8), dp(14), dp(8), dp(14));
                key.addView(kt, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                key.setClickable(true);
                key.setOnClickListener(v -> {
                    number.append(k);
                    updateNumber();
                });
                Easing.attachPress(key);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                if (c > 0) lp.leftMargin = dp(8);
                row.addView(key, lp);
            }
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (r > 0) rlp.topMargin = dp(8);
            inner.addView(row, rlp);
        }

        // actions
        LinearLayout actions = Ui.row(this);
        actions.setGravity(Gravity.CENTER);
        FrameLayout callBtn = Ui.glassCard(this, 22f, Ui.C_GREEN);
        TextView callT = Ui.text(this, "Appeler", 16f, 0xFFFFFFFF, Ui.TF_MED, Typeface.BOLD);
        callT.setGravity(Gravity.CENTER);
        callT.setPadding(dp(16), dp(14), dp(16), dp(14));
        callBtn.addView(callT, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        callBtn.setClickable(true);
        callBtn.setOnClickListener(v -> call());
        Easing.attachPress(callBtn);
        actions.addView(callBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        FrameLayout delBtn = Ui.glassCard(this, 22f, 0x2BFFFFFF);
        TextView delT = Ui.text(this, "Effacer", 16f, Ui.C_TEXT, Ui.TF_MED, Typeface.NORMAL);
        delT.setGravity(Gravity.CENTER);
        delT.setPadding(dp(16), dp(14), dp(16), dp(14));
        delBtn.addView(delT, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        delBtn.setClickable(true);
        delBtn.setOnClickListener(v -> {
            if (number.length() > 0) number.deleteCharAt(number.length() - 1);
            updateNumber();
        });
        Easing.attachPress(delBtn);
        LinearLayout.LayoutParams delLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        delLp.leftMargin = dp(10);
        actions.addView(delBtn, delLp);
        LinearLayout.LayoutParams actLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actLp.topMargin = dp(12);
        inner.addView(actions, actLp);

        col.addView(card);

        // recents
        col.addView(Ui.sectionTitle(this, "Récents"));
        FrameLayout recents = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout recCol = Ui.column(this);
        recents.addView(recCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        List<String> recent = loadRecents();
        if (recent.isEmpty()) {
            TextView empty = Ui.text(this, "Aucun appel récent", 14f, Ui.C_SUB, Ui.TF_REG, Typeface.NORMAL);
            empty.setPadding(dp(16), dp(14), dp(16), dp(14));
            recCol.addView(empty);
        } else {
            for (String r : recent) {
                recCol.addView(Ui.listRow(this, r, "", v -> {
                    number.setLength(0);
                    number.append(r);
                    updateNumber();
                }));
                recCol.addView(Ui.divider(this));
            }
        }
        col.addView(recents);

        // contacts
        col.addView(Ui.sectionTitle(this, "Contacts"));
        FrameLayout contacts = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout conCol = Ui.column(this);
        contacts.addView(conCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        List<String> cons = loadContacts();
        if (cons.isEmpty()) {
            TextView empty = Ui.text(this, "Aucun contact (autorisation requise)", 14f, Ui.C_SUB, Ui.TF_REG, Typeface.NORMAL);
            empty.setPadding(dp(16), dp(14), dp(16), dp(14));
            conCol.addView(empty);
        } else {
            for (String cname : cons) {
                conCol.addView(Ui.listRow(this, cname, "", v -> {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI)); }
                    catch (Exception ignored) {}
                }));
                conCol.addView(Ui.divider(this));
            }
        }
        col.addView(contacts);

        col.addView(Ui.spacer(this, 12));
        col.addView(Ui.primaryButton(this, "Ouvrir le téléphone système", v -> {
            try { startActivity(new Intent(Intent.ACTION_DIAL)); } catch (Exception ignored) {}
        }));

        return col;
    }

    private void updateNumber() {
        if (numberView != null) numberView.setText(number.toString());
    }

    private void call() {
        if (number.length() == 0) { toast("Composez un numéro"); return; }
        String num = number.toString();
        if (checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
            try { startActivity(new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + Uri.encode(num)))); return; }
            catch (Exception ignored) {}
        }
        try { startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(num)))); }
        catch (Exception e) { toast("Appel indisponible"); }
    }

    private List<String> loadRecents() {
        List<String> out = new ArrayList<>();
        if (checkSelfPermission(Manifest.permission.READ_CALL_LOG) != PackageManager.PERMISSION_GRANTED) return out;
        Cursor c = null;
        try {
            c = getContentResolver().query(CallLog.Calls.CONTENT_URI,
                    new String[]{CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME},
                    null, null, CallLog.Calls.DATE + " DESC LIMIT 8");
            if (c != null) {
                while (c.moveToNext() && out.size() < 8) {
                    String name = c.getString(1);
                    String num = c.getString(0);
                    out.add(name != null && !name.isEmpty() ? name : (num == null ? "Inconnu" : num));
                }
            }
        } catch (Exception ignored) {} finally { if (c != null) c.close(); }
        return out;
    }

    private List<String> loadContacts() {
        List<String> out = new ArrayList<>();
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return out;
        Cursor c = null;
        try {
            c = getContentResolver().query(ContactsContract.Contacts.CONTENT_URI,
                    new String[]{ContactsContract.Contacts.DISPLAY_NAME},
                    null, null, ContactsContract.Contacts.DISPLAY_NAME + " ASC LIMIT 10");
            if (c != null) {
                while (c.moveToNext() && out.size() < 10) {
                    String n = c.getString(0);
                    if (n != null) out.add(n);
                }
            }
        } catch (Exception ignored) {} finally { if (c != null) c.close(); }
        return out;
    }
}
