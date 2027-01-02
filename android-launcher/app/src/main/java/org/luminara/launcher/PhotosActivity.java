package org.luminara.launcher;

import android.Manifest;
import android.content.ContentUris;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * Photos Luminara : grille des images via MediaStore, visionneuse.
 * Design original.
 */
public class PhotosActivity extends LuminaraActivity {

    private GridLayout grid;

    @Override
    protected String title() { return "Photos"; }

    @Override
    protected View buildContent() {
        LinearLayout col = Ui.column(this);
        TextView info = Ui.text(this, "Vos photos récentes", 14f, Ui.C_SUB, Ui.TF_REG, Typeface.NORMAL);
        col.addView(info);
        col.addView(Ui.spacer(this, 8));

        grid = new GridLayout(this);
        grid.setColumnCount(3);
        grid.setUseDefaultMargins(false);
        col.addView(grid, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        col.addView(Ui.spacer(this, 12));
        col.addView(Ui.primaryButton(this, "Ouvrir la galerie système", v -> {
            try { startActivity(new Intent(Intent.ACTION_VIEW, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)); }
            catch (Exception ignored) {}
        }));

        loadPhotos();
        return col;
    }

    private void loadPhotos() {
        grid.removeAllViews();
        boolean granted = checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED
                || (Build.VERSION.SDK_INT < 33 && checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED);
        if (!granted) {
            TextView t = Ui.text(this, "Autorisez l'accès aux photos pour voir la galerie.", 14f, Ui.C_SUB, Ui.TF_REG, Typeface.NORMAL);
            grid.addView(t);
            return;
        }
        List<Uri> uris = new ArrayList<>();
        Cursor c = null;
        try {
            c = getContentResolver().query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    new String[]{MediaStore.Images.Media._ID},
                    null, null, MediaStore.Images.Media.DATE_ADDED + " DESC LIMIT 30");
            if (c != null) {
                while (c.moveToNext() && uris.size() < 30) {
                    long id = c.getLong(0);
                    uris.add(ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id));
                }
            }
        } catch (Exception ignored) {} finally { if (c != null) c.close(); }

        if (uris.isEmpty()) {
            TextView t = Ui.text(this, "Aucune photo trouvée.", 14f, Ui.C_SUB, Ui.TF_REG, Typeface.NORMAL);
            grid.addView(t);
            return;
        }
        int size = dp(108);
        for (Uri uri : uris) {
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setBackgroundColor(0x22FFFFFF);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = size;
            lp.height = size;
            lp.setMargins(dp(3), dp(3), dp(3), dp(3));
            iv.setLayoutParams(lp);
            iv.setClickable(true);
            iv.setOnClickListener(v -> open(uri));
            Easing.attachPress(iv);
            grid.addView(iv);
            loadThumb(iv, uri);
        }
    }

    private void loadThumb(final ImageView iv, final Uri uri) {
        new Thread(() -> {
            try {
                Bitmap bmp = getContentResolver().loadThumbnail(uri, new android.util.Size(dp(216), dp(216)), null);
                runOnUiThread(() -> iv.setImageBitmap(bmp));
            } catch (Exception e) {
                try {
                    Bitmap bmp = BitmapFactory.decodeStream(getContentResolver().openInputStream(uri));
                    if (bmp != null) runOnUiThread(() -> iv.setImageBitmap(bmp));
                } catch (Exception ignored) {}
            }
        }, "luminara-thumb").start();
    }

    private void open(Uri uri) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri, "image/*");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(i);
        } catch (Exception e) { toast("Visionneuse indisponible"); }
    }
}
