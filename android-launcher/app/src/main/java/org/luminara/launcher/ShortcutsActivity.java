package org.luminara.launcher;

import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.provider.AlarmClock;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Raccourcis Luminara : actions systeme executables en un geste
 * (torche, luminosite, volume, rotation, alarmes, apps Luminara).
 */
public class ShortcutsActivity extends LuminaraActivity {

    @Override
    protected String title() { return "Raccourcis"; }

    @Override
    protected View buildContent() {
        LinearLayout col = Ui.column(this);

        col.addView(Ui.sectionTitle(this, "Systeme"));
        FrameLayout sys = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout sysCol = Ui.column(this);
        sys.addView(sysCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        sysCol.addView(Ui.listRow(this, "Torche", "Allumer / eteindre", v -> toggleTorch()));
        sysCol.addView(Ui.divider(this));
        sysCol.addView(Ui.listRow(this, "Luminosite +", "Brighter", v -> brightness(20)));
        sysCol.addView(Ui.divider(this));
        sysCol.addView(Ui.listRow(this, "Luminosite -", "Dimmer", v -> brightness(-20)));
        sysCol.addView(Ui.divider(this));
        sysCol.addView(Ui.listRow(this, "Volume +", "Plus fort", v -> volume(2)));
        sysCol.addView(Ui.divider(this));
        sysCol.addView(Ui.listRow(this, "Volume -", "Moins fort", v -> volume(-2)));
        sysCol.addView(Ui.divider(this));
        sysCol.addView(Ui.listRow(this, "Rotation automatique", "Basculer", v -> toggleRotation()));
        sysCol.addView(Ui.divider(this));
        sysCol.addView(Ui.listRow(this, "Regler une alarme", "Horloge", v -> {
            try {
                startActivity(new Intent(AlarmClock.ACTION_SET_ALARM));
            } catch (Exception e) {
                toast("Aucune app Alarme installee");
            }
        }));
        col.addView(sys);

        col.addView(Ui.sectionTitle(this, "Apps Luminara"));
        FrameLayout apps = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout appsCol = Ui.column(this);
        apps.addView(appsCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        appsCol.addView(Ui.listRow(this, "Reglages", "Réglages Luminara",
                v -> startActivity(new Intent(this, SettingsActivity.class))));
        appsCol.addView(Ui.divider(this));
        appsCol.addView(Ui.listRow(this, "Navigateur", "WebView Luminara",
                v -> startActivity(new Intent(this, BrowserActivity.class))));
        appsCol.addView(Ui.divider(this));
        appsCol.addView(Ui.listRow(this, "Messages", "Envoyer un SMS",
                v -> startActivity(new Intent(this, MessagesActivity.class))));
        appsCol.addView(Ui.divider(this));
        appsCol.addView(Ui.listRow(this, "Appareil photo", "Lancer l'appareil photo",
                v -> startActivity(new Intent(this, CameraActivity.class))));
        appsCol.addView(Ui.divider(this));
        appsCol.addView(Ui.listRow(this, "Musique", "Ecouter",
                v -> startActivity(new Intent(this, MusicActivity.class))));
        appsCol.addView(Ui.divider(this));
        appsCol.addView(Ui.listRow(this, "Boussole", "Cap reel",
                v -> startActivity(new Intent(this, CompassActivity.class))));
        col.addView(apps);
        return col;
    }

    private boolean torchOn = false;

    private void toggleTorch() {
        try {
            CameraManager cm = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
            if (cm == null) {
                toast("Camera indisponible");
                return;
            }
            for (String id : cm.getCameraIdList()) {
                CameraCharacteristics ch = cm.getCameraCharacteristics(id);
                Boolean hasFlash = ch.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                if (hasFlash != null && hasFlash) {
                    // CameraManager n'expose pas la lecture de l'etat en API
                    // publique : on suit l'etat localement.
                    torchOn = !torchOn;
                    cm.setTorchMode(id, torchOn);
                    toast(torchOn ? "Torche allumee" : "Torche eteinte");
                    return;
                }
            }
            toast("Aucune torche disponible");
        } catch (CameraAccessException | SecurityException | IllegalArgumentException e) {
            toast("Torche indisponible : autorisation camera requise");
        }
    }

    private void brightness(int delta) {
        try {
            if (!Settings.System.canWrite(this)) {
                toast("Autorisation 'Modifier les reglages systeme' requise");
                return;
            }
            int cur = Settings.System.getInt(getContentResolver(),
                    Settings.System.SCREEN_BRIGHTNESS, 128);
            Settings.System.putInt(getContentResolver(),
                    Settings.System.SCREEN_BRIGHTNESS_MODE,
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
            Settings.System.putInt(getContentResolver(),
                    Settings.System.SCREEN_BRIGHTNESS, Math.max(8, Math.min(255, cur + delta)));
        } catch (Exception e) {
            toast("Luminosite non modifiable");
        }
    }

    private void volume(int delta) {
        try {
            AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            if (am == null) {
                return;
            }
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, delta,
                    AudioManager.FLAG_SHOW_UI);
        } catch (Exception e) {
            toast("Volume non modifiable");
        }
    }

    private void toggleRotation() {
        try {
            if (!Settings.System.canWrite(this)) {
                toast("Autorisation 'Modifier les reglages systeme' requise");
                return;
            }
            int cur = Settings.System.getInt(getContentResolver(),
                    Settings.System.ACCELEROMETER_ROTATION, 0);
            Settings.System.putInt(getContentResolver(),
                    Settings.System.ACCELEROMETER_ROTATION, cur == 1 ? 0 : 1);
            toast(cur == 1 ? "Rotation automatique desactivee" : "Rotation automatique activee");
        } catch (Exception e) {
            toast("Rotation non modifiable");
        }
    }
}
