package org.luminara.launcher;

import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Astuces Luminara : conseils d'usage du systeme, en francais.
 * Design original.
 */
public class TipsActivity extends LuminaraActivity {

    private static final String[][] TIPS = {
            {"Glissez vers le haut", "Sur l'accueil, un glissement vers le haut ouvre l'App Library avec sa recherche."},
            {"Tirez le centre de controle", "Un glissement vers le bas ouvre le centre de controle : luminosite, volume, torche, Wi-Fi, Bluetooth, mode avion."},
            {"Dynamic Island", "Touchez la pilule noire en haut de l'ecran : elle s'ouvre en recherche globale (Spotlight)."},
            {"Notifications", "Touchez le widget Aujourd'hui pour retrouver vos notifications."},
            {"Appui long", "Un appui long sur une icone ouvre le menu contextuel : infos de l'app, desinstallation."},
            {"Raccourcis systeme", "L'app Reglages pilote la luminosite et le volume reels de l'appareil."},
            {"Apps Luminara", "Les 25 apps Luminara sont epinglees en premiere page d'accueil ; faites-les glisser pour changer l'ordre."},
            {"Economie d'energie", "Fermez les apps que vous n'utilisez plus : le launcher redessine l'accueil en permanence."},
    };

    @Override
    protected String title() { return "Astuces"; }

    @Override
    protected View buildContent() {
        LinearLayout col = Ui.column(this);
        col.addView(Ui.sectionTitle(this, "Bien utiliser Luminara"));

        FrameLayout box = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout list = Ui.column(this);
        box.addView(list, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        for (String[] tip : TIPS) {
            LinearLayout row = Ui.column(this);
            row.setPadding(dp(16), dp(12), dp(16), dp(12));
            TextView t = Ui.text(this, tip[0], 16f, Ui.C_TEXT, Ui.TF_MED, Typeface.BOLD);
            row.addView(t);
            TextView s = Ui.text(this, tip[1], 14f, Ui.C_DIM, Ui.TF_REG, Typeface.NORMAL);
            row.addView(s);
            list.addView(row);
            list.addView(Ui.divider(this));
        }
        col.addView(box);
        return col;
    }
}
