package org.luminara.launcher;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Reglages Luminara : listes groupees, bascules reelles, sliders reels,
 * infos appareil reelles. Design original, fonctionnel.
 */
public class SettingsActivity extends LuminaraActivity {

    @Override
    protected String title() { return "Réglages"; }

    @Override
    protected View buildContent() {
        LinearLayout col = Ui.column(this);

        // profil
        FrameLayout profile = Ui.glassCard(this, 24f, 0x2BFFFFFF);
        LinearLayout pr = Ui.row(this);
        pr.setPadding(dp(16), dp(14), dp(16), dp(14));
        FrameLayout avatar = new FrameLayout(this);
        avatar.setBackground(Ui.roundRect(this, Ui.C_ACCENT, 28f, 0));
        TextView av = Ui.text(this, "L", 22f, Color.WHITE, Ui.TF_MED, Typeface.BOLD);
        av.setGravity(Gravity.CENTER);
        avatar.addView(av, new FrameLayout.LayoutParams(dp(56), dp(56)));
        pr.addView(avatar);
        LinearLayout pt = Ui.column(this);
        LinearLayout.LayoutParams ptLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        ptLp.leftMargin = dp(14);
        pt.addView(Ui.text(this, "Utilisateur Luminara", 17f, Ui.C_TEXT, Ui.TF_MED, Typeface.BOLD));
        pt.addView(Ui.text(this, "Pixel 9 Pro · Luminara OS", 13f, Ui.C_SUB, Ui.TF_REG, Typeface.NORMAL));
        pr.addView(pt, ptLp);
        profile.addView(pr, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(profile);

        // Connexion
        col.addView(Ui.sectionTitle(this, "Connexion"));
        FrameLayout conn = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout connCol = Ui.column(this);
        conn.addView(connCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        connCol.addView(Ui.listRow(this, "Wi-Fi", wifiState(), v -> {
            try { startActivity(new Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)); }
            catch (Exception e) { startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS)); }
        }));
        connCol.addView(Ui.divider(this));
        connCol.addView(Ui.listRow(this, "Bluetooth", btState(), v ->
                startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS))));
        connCol.addView(Ui.divider(this));
        connCol.addView(Ui.listRow(this, "Mode avion", airplaneState(), v ->
                startActivity(new Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS))));
        connCol.addView(Ui.divider(this));
        connCol.addView(Ui.listRow(this, "Réseau mobile", "Données, itinérance", v ->
                startActivity(new Intent(Settings.ACTION_NETWORK_OPERATOR_SETTINGS))));
        col.addView(conn);

        // Affichage
        col.addView(Ui.sectionTitle(this, "Affichage"));
        FrameLayout disp = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout dispCol = Ui.column(this);
        dispCol.setPadding(dp(16), dp(12), dp(16), dp(12));
        disp.addView(dispCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        dispCol.addView(Ui.text(this, "Luminosité", 15f, Ui.C_TEXT, Ui.TF_REG, Typeface.NORMAL));
        SeekBar bright = new SeekBar(this);
        bright.setMax(255);
        bright.setProgressTintList(ColorStateList.valueOf(0xFFFFFFFF));
        bright.setThumbTintList(ColorStateList.valueOf(0xFFFFFFFF));
        bright.setProgressBackgroundTintList(ColorStateList.valueOf(0x33FFFFFF));
        try {
            bright.setProgress(Settings.System.getInt(getContentResolver(),
                    Settings.System.SCREEN_BRIGHTNESS, 128));
        } catch (Exception ignored) {}
        bright.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                if (!fromUser) return;
                if (!Settings.System.canWrite(SettingsActivity.this)) {
                    toast("Autorisez la modification des réglages système");
                    return;
                }
                try {
                    Settings.System.putInt(getContentResolver(),
                            Settings.System.SCREEN_BRIGHTNESS_MODE,
                            Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                    Settings.System.putInt(getContentResolver(),
                            Settings.System.SCREEN_BRIGHTNESS, Math.max(8, p));
                } catch (Exception ignored) {}
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        dispCol.addView(bright, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        dispCol.addView(Ui.listRow(this, "Fond d'écran", "Aurora Luminara", v ->
                toast("Fond Aurora intégré (aucun asset externe)")));
        dispCol.addView(Ui.listRow(this, "Taille du texte", "Par défaut", v ->
                startActivity(new Intent(Settings.ACTION_DISPLAY_SETTINGS))));
        col.addView(disp);

        // Sons
        col.addView(Ui.sectionTitle(this, "Sons"));
        FrameLayout sound = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout soundCol = Ui.column(this);
        soundCol.setPadding(dp(16), dp(12), dp(16), dp(12));
        sound.addView(soundCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        soundCol.addView(Ui.text(this, "Volume multimédia", 15f, Ui.C_TEXT, Ui.TF_REG, Typeface.NORMAL));
        SeekBar vol = new SeekBar(this);
        vol.setProgressTintList(ColorStateList.valueOf(0xFFFFFFFF));
        vol.setThumbTintList(ColorStateList.valueOf(0xFFFFFFFF));
        vol.setProgressBackgroundTintList(ColorStateList.valueOf(0x33FFFFFF));
        android.media.AudioManager am = (android.media.AudioManager) getSystemService(Context.AUDIO_SERVICE);
        if (am != null) {
            vol.setMax(am.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC));
            vol.setProgress(am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC));
            vol.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                    if (fromUser) am.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, p, 0);
                }
                @Override public void onStartTrackingTouch(SeekBar s) {}
                @Override public void onStopTrackingTouch(SeekBar s) {}
            });
        }
        soundCol.addView(vol, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        soundCol.addView(Ui.listRow(this, "Sons et vibrations", "Système", v ->
                startActivity(new Intent(Settings.ACTION_SOUND_SETTINGS))));
        col.addView(sound);

        // Batterie
        col.addView(Ui.sectionTitle(this, "Batterie"));
        FrameLayout batt = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout battCol = Ui.column(this);
        batt.addView(battCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        battCol.addView(Ui.listRow(this, "État de la batterie", batteryText(), v ->
                startActivity(new Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))));
        battCol.addView(Ui.divider(this));
        battCol.addView(Ui.listRow(this, "Économie d'énergie", "", v ->
                startActivity(new Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))));
        col.addView(batt);

        // Confidentialité
        col.addView(Ui.sectionTitle(this, "Confidentialité"));
        FrameLayout priv = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout privCol = Ui.column(this);
        priv.addView(privCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        privCol.addView(Ui.listRow(this, "Permissions des apps", "Caméra, micro, position", v ->
                startActivity(new Intent(Settings.ACTION_APPLICATION_SETTINGS))));
        privCol.addView(Ui.divider(this));
        privCol.addView(Ui.listRow(this, "Localisation", locationState(), v ->
                startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))));
        col.addView(priv);

        // Général
        col.addView(Ui.sectionTitle(this, "Général"));
        FrameLayout gen = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout genCol = Ui.column(this);
        gen.addView(genCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        genCol.addView(Ui.listRow(this, "À propos", Build.MODEL, v -> showAbout()));
        genCol.addView(Ui.divider(this));
        genCol.addView(Ui.listRow(this, "Date et heure", dateText(), v ->
                startActivity(new Intent(Settings.ACTION_DATE_SETTINGS))));
        genCol.addView(Ui.divider(this));
        genCol.addView(Ui.listRow(this, "Clavier", "Système", v ->
                startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))));
        col.addView(gen);

        // Système
        col.addView(Ui.sectionTitle(this, "Système"));
        FrameLayout sys = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout sysCol = Ui.column(this);
        sys.addView(sysCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        sysCol.addView(Ui.listRow(this, "Redémarrer", "", v -> {
            try {
                startActivity(new Intent(Intent.ACTION_REBOOT).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (Exception e) { toast("Redémarrage non autorisé sans privilèges"); }
        }));
        sysCol.addView(Ui.divider(this));
        sysCol.addView(Ui.listRow(this, "Éteindre", "", v -> {
            try {
                // ACTION_REQUEST_SHUTDOWN n'est pas une API publique du SDK :
                // on utilise donc l'action litterale du systeme.
                Intent shut = new Intent("android.intent.action.REQUEST_SHUTDOWN");
                shut.putExtra("android.intent.extra.REASON", "Luminara");
                startActivity(shut.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (Exception e) { toast("Extinction non autorisée sans privilèges"); }
        }));
        col.addView(sys);

        col.addView(Ui.spacer(this, 12));
        col.addView(Ui.primaryButton(this, "Ouvrir les réglages système", v ->
                startActivity(new Intent(Settings.ACTION_SETTINGS))));

        return col;
    }

    private String wifiState() {
        try {
            WifiManager wm = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            return wm != null && wm.isWifiEnabled() ? "Activé" : "Désactivé";
        } catch (Exception e) { return ""; }
    }

    private String btState() {
        try {
            BluetoothManager bm = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);
            BluetoothAdapter a = bm == null ? null : bm.getAdapter();
            return a != null && a.isEnabled() ? "Activé" : "Désactivé";
        } catch (Exception e) { return ""; }
    }

    private String airplaneState() {
        try {
            return Settings.Global.getInt(getContentResolver(),
                    Settings.Global.AIRPLANE_MODE_ON, 0) == 1 ? "Activé" : "Désactivé";
        } catch (Exception e) { return ""; }
    }

    private String locationState() {
        try {
            int m = Settings.Secure.getInt(getContentResolver(),
                    Settings.Secure.LOCATION_MODE, Settings.Secure.LOCATION_MODE_OFF);
            return m != Settings.Secure.LOCATION_MODE_OFF ? "Activé" : "Désactivé";
        } catch (Exception e) { return ""; }
    }

    private String batteryText() {
        return "Voir les détails";
    }

    private String dateText() {
        return new SimpleDateFormat("EEEE d MMMM yyyy", Locale.FRENCH).format(new Date());
    }

    private void showAbout() {
        String info = "Luminara OS\n"
                + "Appareil : " + Build.MANUFACTURER + " " + Build.MODEL + "\n"
                + "Android : " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")\n"
                + "Build : " + Build.DISPLAY + "\n"
                + "Sécurité : " + Build.VERSION.SECURITY_PATCH + "\n"
                + "Design original inspiré des codes modernes (verre, ressorts).\n"
                + "Aucun asset tiers. Aucune marque reproduite.";
        toast(info);
        try {
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("text/plain");
            send.putExtra(Intent.EXTRA_TEXT, info);
            startActivity(Intent.createChooser(send, "À propos de Luminara"));
        } catch (Exception ignored) {}
    }

}
