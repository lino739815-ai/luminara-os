package org.luminara.launcher;

import android.content.ContentUris;
import android.database.Cursor;
import android.graphics.Typeface;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.net.Uri;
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
 * Podcasts Luminara : episodes du MediaStore (balises podcast) + lectures
 * demo, lecture reelle via MediaPlayer. Design original.
 */
public class PodcastsActivity extends LuminaraActivity {

    private LinearLayout listCol;
    private MediaPlayer player;
    private TextView nowPlaying;

    @Override
    protected String title() { return "Podcasts"; }

    @Override
    protected View buildContent() {
        LinearLayout col = Ui.column(this);

        FrameLayout playerCard = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout pCol = Ui.column(this);
        pCol.setPadding(dp(16), dp(12), dp(16), dp(12));
        playerCard.addView(pCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        nowPlaying = Ui.text(this, "Aucune lecture en cours", 15f, Ui.C_TEXT, Ui.TF_MED, Typeface.NORMAL);
        pCol.addView(nowPlaying);
        pCol.addView(Ui.primaryButton(this, "Ecouter les emissions en attente", v -> playPending()));
        col.addView(playerCard);

        col.addView(Ui.sectionTitle(this, "Vos emissions"));
        FrameLayout box = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        listCol = Ui.column(this);
        box.addView(listCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(box);

        refresh();
        return col;
    }

    private void refresh() {
        listCol.removeAllViews();
        List<Episode> eps = loadEpisodes();
        if (eps.isEmpty()) {
            TextView empty = Ui.text(this,
                    "Aucun podcast trouve sur l'appareil. Vos emissions apparaissent ici des que le systeme les indexe.",
                    14f, Ui.C_SUB, Ui.TF_REG, Typeface.NORMAL);
            empty.setPadding(dp(16), dp(14), dp(16), dp(14));
            listCol.addView(empty);
        } else {
            for (final Episode e : eps) {
                LinearLayout row = Ui.column(this);
                row.setPadding(dp(16), dp(12), dp(16), dp(12));
                TextView t = Ui.text(this, e.title, 15f, Ui.C_TEXT, Ui.TF_MED, Typeface.BOLD);
                t.setMaxLines(2);
                row.addView(t);
                TextView s = Ui.text(this, e.artist, 13f, Ui.C_SUB, Ui.TF_REG, Typeface.NORMAL);
                row.addView(s);
                TextView play = Ui.text(this, "▶ Lire", 14f, Ui.C_ACCENT, Ui.TF_MED, Typeface.NORMAL);
                play.setClickable(true);
                play.setPadding(0, dp(8), 0, 0);
                play.setOnClickListener(v -> play(e));
                row.addView(play);
                listCol.addView(row);
                listCol.addView(Ui.divider(this));
            }
        }

        // emissions de demonstration
        listCol.addView(Ui.sectionTitle(this, "Decouvrir"));
        String[][] demo = {
                {"Le Signal", "Science et technologies, chaque mardi."},
                {"Cafe Numerique", "Actualites et debats, chaque matin."},
                {"Carnet de bord", "Recits et vagabondage sonore."},
        };
        for (String[] d : demo) {
            LinearLayout row = Ui.column(this);
            row.setPadding(dp(16), dp(12), dp(16), dp(12));
            row.addView(Ui.text(this, d[0], 15f, Ui.C_TEXT, Ui.TF_MED, Typeface.BOLD));
            row.addView(Ui.text(this, d[1], 13f, Ui.C_SUB, Ui.TF_REG, Typeface.NORMAL));
            listCol.addView(row);
            listCol.addView(Ui.divider(this));
        }
    }

    private void playPending() {
        List<Episode> eps = loadEpisodes();
        if (eps.isEmpty()) {
            toast("Aucun episode disponible sur l'appareil");
            return;
        }
        play(eps.get(0));
    }

    private void play(Episode e) {
        try {
            stopPlayer();
            player = MediaPlayer.create(this, e.uri);
            if (player == null) {
                toast("Lecture impossible");
                return;
            }
            player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build());
            player.setOnCompletionListener(mp -> {
                if (nowPlaying != null) nowPlaying.setText("Lecture terminee");
            });
            player.start();
            if (nowPlaying != null) nowPlaying.setText("▶ " + e.title);
        } catch (Exception ex) {
            toast("Lecture impossible : " + ex.getMessage());
        }
    }

    private void stopPlayer() {
        try {
            if (player != null) {
                if (player.isPlaying()) player.stop();
                player.release();
                player = null;
            }
        } catch (Exception ignored) {
        }
    }

    private List<Episode> loadEpisodes() {
        List<Episode> out = new ArrayList<>();
        Cursor c = null;
        try {
            c = getContentResolver().query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    new String[]{
                            MediaStore.Audio.Media._ID,
                            MediaStore.Audio.Media.TITLE,
                            MediaStore.Audio.Media.ARTIST},
                    MediaStore.Audio.Media.IS_PODCAST + " != 0",
                    null,
                    MediaStore.Audio.Media.DATE_ADDED + " DESC LIMIT 40");
            if (c != null) {
                while (c.moveToNext() && out.size() < 40) {
                    long id = c.getLong(0);
                    String title = c.getString(1);
                    String artist = c.getString(2);
                    out.add(new Episode(title == null ? "Episode" : title,
                            artist == null ? "Podcast" : artist,
                            ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)));
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) {
                try { c.close(); } catch (Exception ignored) { }
            }
        }
        return out;
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopPlayer();
    }

    private static final class Episode {
        final String title;
        final String artist;
        final Uri uri;
        Episode(String t, String a, Uri u) { title = t; artist = a; uri = u; }
    }
}
