package org.luminara.launcher;

import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Environment;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Fichiers Luminara : exploration du stockage interne, ouverture reelle.
 * Design original.
 */
public class FilesActivity extends LuminaraActivity {

    private LinearLayout listCol;
    private File currentDir;

    @Override
    protected String title() { return "Fichiers"; }

    @Override
    protected View buildContent() {
        LinearLayout col = Ui.column(this);
        currentDir = Environment.getExternalStorageDirectory();

        FrameLayout list = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        listCol = Ui.column(this);
        list.addView(listCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(list);

        col.addView(Ui.spacer(this, 12));
        col.addView(Ui.primaryButton(this, "Ouvrir le gestionnaire système", v -> {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("content://com.android.externalstorage.documents/tree/primary/document/primary"))); }
            catch (Exception e) { toast("Gestionnaire système indisponible"); }
        }));
        refresh();
        return col;
    }

    private void refresh() {
        listCol.removeAllViews();
        TextView path = Ui.text(this, currentDir.getAbsolutePath(), 12f, Ui.C_SUB, Ui.TF_REG, Typeface.NORMAL);
        path.setPadding(dp(16), dp(12), dp(16), dp(4));
        listCol.addView(path);

        if (currentDir.getParentFile() != null) {
            listCol.addView(Ui.listRow(this, "‹ Dossier parent", "", v -> {
                currentDir = currentDir.getParentFile();
                refresh();
            }));
            listCol.addView(Ui.divider(this));
        }

        File[] files = currentDir.listFiles();
        List<File> entries = new ArrayList<>();
        if (files != null) {
            for (File f : files) entries.add(f);
        }
        entries.sort((a, b) -> {
            if (a.isDirectory() != b.isDirectory()) return a.isDirectory() ? -1 : 1;
            return a.getName().compareToIgnoreCase(b.getName());
        });
        if (entries.isEmpty()) {
            TextView empty = Ui.text(this, "Dossier vide", 14f, Ui.C_SUB, Ui.TF_REG, Typeface.NORMAL);
            empty.setPadding(dp(16), dp(14), dp(16), dp(14));
            listCol.addView(empty);
            return;
        }
        for (File f : entries) {
            final File file = f;
            String sub = f.isDirectory() ? "Dossier" : formatSize(f.length());
            listCol.addView(Ui.listRow(this, f.getName(), sub, v -> {
                if (file.isDirectory()) {
                    currentDir = file;
                    refresh();
                } else {
                    openFile(file);
                }
            }));
            listCol.addView(Ui.divider(this));
        }
    }

    private void openFile(File f) {
        try {
            Uri uri = Uri.fromFile(f);
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(uri, "*/*");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, "Ouvrir avec"));
        } catch (Exception e) { toast("Aucune app pour ce fichier"); }
    }

    private String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " o";
        if (bytes < 1024 * 1024) return (bytes / 1024) + " Ko";
        return (bytes / (1024 * 1024)) + " Mo";
    }
}
