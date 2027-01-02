package org.luminara.launcher;

import android.Manifest;
import android.content.ContentUris;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Typeface;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * Musique Luminara : liste audio via MediaStore, lecture reelle.
 * Design original.
 */
public class MusicActivity extends LuminaraActivity {

    private MediaPlayer player;
    private TextView nowPlaying;
    private String currentUri = null;

    @Override
    protected String title() { return "Musique"; }

    @Override
    protected View buildContent() {
        LinearLayout col = Ui.column(this);

        FrameLayout hero = Ui.glassCard(this, 24f, 0x2BFFFFFF);
        LinearLayout heroCol = Ui.column(this);
        heroCol.setGravity(Gravity.CENTER_HORIZONTAL);
        heroCol.setPadding(dp(16), dp(18), dp(16), dp(18));
        hero.addView(heroCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        nowPlaying = Ui.text(this, "Aucune lecture", 18f, Ui.C_TEXT, Ui.TF_MED, Typeface.NORMAL);
        nowPlaying.setGravity(Gravity.CENTER);
        heroCol.addView(nowPlaying);
        LinearLayout btns = Ui.row(this);
        btns.setGravity(Gravity.CENTER);
        btns.addView(Ui.primaryButton(this, "Lecture / Pause", v -> togglePlay()), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams stopLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        stopLp.leftMargin = dp(10);
        btns.addView(Ui.dangerButton(this, "Arrêter", v -> stop()), stopLp);
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        btnLp.topMargin = dp(12);
        heroCol.addView(btns, btnLp);
        col.addView(hero);

        col.addView(Ui.sectionTitle(this, "Bibliothèque"));
        FrameLayout list = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout listCol = Ui.column(this);
        list.addView(listCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(list);

        boolean granted = checkSelfPermission(Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED
                || (Build.VERSION.SDK_INT < 33 && checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED);
        if (!granted) {
            TextView empty = Ui.text(this, "Autorisez l'accès à l'audio pour voir la bibliothèque.", 14f, Ui.C_SUB, Ui.TF_REG, Typeface.NORMAL);
            empty.setPadding(dp(16), dp(14), dp(16), dp(14));
            listCol.addView(empty);
        } else {
            List<Track> tracks = loadTracks();
            if (tracks.isEmpty()) {
                TextView empty = Ui.text(this, "Aucun fichier audio trouvé.", 14f, Ui.C_SUB, Ui.TF_REG, Typeface.NORMAL);
                empty.setPadding(dp(16), dp(14), dp(16), dp(14));
                listCol.addView(empty);
            } else {
                for (Track t : tracks) {
                    listCol.addView(Ui.listRow(this, t.title, t.artist, v -> play(t)));
                    listCol.addView(Ui.divider(this));
                }
            }
        }
        return col;
    }

    private List<Track> loadTracks() {
        List<Track> out = new ArrayList<>();
        Cursor c = null;
        try {
            c = getContentResolver().query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    new String[]{MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST},
                    null, null, MediaStore.Audio.Media.TITLE + " ASC LIMIT 50");
            if (c != null) {
                while (c.moveToNext() && out.size() < 50) {
                    long id = c.getLong(0);
                    String title = c.getString(1);
                    String artist = c.getString(2);
                    Uri uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id);
                    out.add(new Track(title == null ? "Sans titre" : title,
                            artist == null ? "Artiste inconnu" : artist, uri.toString()));
                }
            }
        } catch (Exception ignored) {} finally { if (c != null) c.close(); }
        return out;
    }

    private void play(Track t) {
        try {
            if (player != null) { player.release(); player = null; }
            player = new MediaPlayer();
            player.setDataSource(this, Uri.parse(t.uri));
            player.prepare();
            player.start();
            currentUri = t.uri;
            if (nowPlaying != null) nowPlaying.setText(t.title + " — " + t.artist);
        } catch (Exception e) { toast("Lecture impossible"); }
    }

    private void togglePlay() {
        if (player == null) { toast("Choisissez un titre"); return; }
        try {
            if (player.isPlaying()) player.pause();
            else player.start();
        } catch (Exception ignored) {}
    }

    private void stop() {
        try {
            if (player != null) { player.stop(); player.release(); player = null; }
            if (nowPlaying != null) nowPlaying.setText("Aucune lecture");
        } catch (Exception ignored) {}
    }

    @Override
    protected void onDestroy() {
        try { if (player != null) { player.release(); player = null; } } catch (Exception ignored) {}
        super.onDestroy();
    }

    private static final class Track {
        final String title;
        final String artist;
        final String uri;
        Track(String t, String a, String u) { title = t; artist = a; uri = u; }
    }
}
