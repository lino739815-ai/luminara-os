package org.luminara.launcher;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.net.Uri;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Boutique Luminara : gestion des apps installees (infos, desinstallation,
 * mise a jour via Play Store si present). Design original, pas de copie
 * d'une boutique tierce.
 */
public class StoreActivity extends LuminaraActivity {

    private LinearLayout listCol;

    @Override
    protected String title() { return "Boutique"; }

    @Override
    protected View buildContent() {
        LinearLayout col = Ui.column(this);

        TextView intro = Ui.text(this,
                "Gérez vos applications installées. Pour installer de nouvelles apps, utilisez le Play Store ou un APK.",
                14f, Ui.C_DIM, Ui.TF_REG, Typeface.NORMAL);
        col.addView(intro);
        col.addView(Ui.spacer(this, 8));
        col.addView(Ui.primaryButton(this, "Ouvrir le Play Store", v -> {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q="))); }
            catch (Exception e) { toast("Play Store indisponible sur cette ROM"); }
        }));

        col.addView(Ui.sectionTitle(this, "Applications installées"));
        FrameLayout list = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        listCol = Ui.column(this);
        list.addView(listCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(list);
        loadApps();
        return col;
    }

    private void loadApps() {
        listCol.removeAllViews();
        new Thread(() -> {
            List<String[]> apps = new ArrayList<>();
            try {
                PackageManager pm = getPackageManager();
                Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
                List<ResolveInfo> infos = pm.queryIntentActivities(main, 0);
                for (ResolveInfo info : infos) {
                    try {
                        if (info.activityInfo == null) continue;
                        String label = info.loadLabel(pm).toString();
                        String pkg = info.activityInfo.packageName;
                        apps.add(new String[]{label, pkg});
                    } catch (Exception ignored) {}
                }
                Collections.sort(apps, (a, b) -> a[0].compareToIgnoreCase(b[0]));
            } catch (Exception ignored) {}
            runOnUiThread(() -> {
                if (apps.isEmpty()) {
                    TextView empty = Ui.text(this, "Aucune application trouvée.", 14f, Ui.C_SUB, Ui.TF_REG, Typeface.NORMAL);
                    empty.setPadding(dp(16), dp(14), dp(16), dp(14));
                    listCol.addView(empty);
                    return;
                }
                for (String[] a : apps) {
                    final String pkg = a[1];
                    listCol.addView(Ui.listRow(this, a[0], pkg, v -> {
                        try {
                            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.parse("package:" + pkg)));
                        } catch (Exception ignored) {}
                    }));
                    listCol.addView(Ui.divider(this));
                }
            });
        }, "luminara-store").start();
    }
}
