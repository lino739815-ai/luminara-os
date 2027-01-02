package org.luminara.launcher;

import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Appareil photo Luminara : delegue a l'app camera systeme (reelle),
 * avec raccourcis galerie et video. Design original.
 */
public class CameraActivity extends LuminaraActivity {

    @Override
    protected String title() { return "Appareil photo"; }

    @Override
    protected View buildContent() {
        LinearLayout col = Ui.column(this);

        FrameLayout hero = Ui.glassCard(this, 24f, 0x2BFFFFFF);
        LinearLayout heroCol = Ui.column(this);
        heroCol.setGravity(Gravity.CENTER_HORIZONTAL);
        heroCol.setPadding(dp(16), dp(24), dp(16), dp(24));
        hero.addView(heroCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        heroCol.addView(Ui.text(this, "Photo", 28f, Ui.C_TEXT, Ui.TF_LIGHT, Typeface.NORMAL));
        heroCol.addView(Ui.text(this, "L'appareil photo système est utilisé pour la prise de vue.", 14f, Ui.C_DIM, Ui.TF_REG, Typeface.NORMAL));
        col.addView(hero);

        col.addView(Ui.spacer(this, 12));
        col.addView(Ui.primaryButton(this, "Prendre une photo", v -> {
            try { startActivity(new Intent(MediaStore.ACTION_IMAGE_CAPTURE)); }
            catch (Exception e) { toast("Appareil photo indisponible"); }
        }));
        col.addView(Ui.spacer(this, 8));
        col.addView(Ui.primaryButton(this, "Enregistrer une vidéo", v -> {
            try { startActivity(new Intent(MediaStore.ACTION_VIDEO_CAPTURE)); }
            catch (Exception e) { toast("Caméra vidéo indisponible"); }
        }));
        col.addView(Ui.spacer(this, 8));
        col.addView(Ui.primaryButton(this, "Ouvrir la galerie", v -> {
            try { startActivity(new Intent(Intent.ACTION_VIEW, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)); }
            catch (Exception ignored) {}
        }));

        col.addView(Ui.sectionTitle(this, "Modes"));
        FrameLayout modes = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout modesCol = Ui.column(this);
        modes.addView(modesCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        modesCol.addView(Ui.listRow(this, "Photo", "Mode par défaut", v -> {
            try { startActivity(new Intent(MediaStore.ACTION_IMAGE_CAPTURE)); } catch (Exception ignored) {}
        }));
        modesCol.addView(Ui.divider(this));
        modesCol.addView(Ui.listRow(this, "Vidéo", "Enregistrement", v -> {
            try { startActivity(new Intent(MediaStore.ACTION_VIDEO_CAPTURE)); } catch (Exception ignored) {}
        }));
        modesCol.addView(Ui.divider(this));
        modesCol.addView(Ui.listRow(this, "Panorama / Nuit", "Selon l'app système", v ->
                toast("Disponible dans l'app appareil photo système")));
        col.addView(modes);

        return col;
    }
}
