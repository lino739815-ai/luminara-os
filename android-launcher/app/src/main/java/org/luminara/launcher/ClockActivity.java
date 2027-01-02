package org.luminara.launcher;

import android.content.Intent;
import android.graphics.Typeface;
import android.provider.AlarmClock;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Horloge Luminara : heure mondiale, chronometre, minuteur, alarmes.
 * Design original.
 */
public class ClockActivity extends LuminaraActivity {

    private TextView bigTime;
    private TextView bigDate;
    private TextView chronoView;
    private long chronoStart = 0;
    private boolean chronoRunning = false;
    private final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            updateTime();
            if (chronoRunning && chronoView != null) {
                long elapsed = System.currentTimeMillis() - chronoStart;
                chronoView.setText(formatElapsed(elapsed));
            }
            handler.postDelayed(this, 500);
        }
    };

    @Override
    protected String title() { return "Horloge"; }

    @Override
    protected View buildContent() {
        LinearLayout col = Ui.column(this);

        FrameLayout hero = Ui.glassCard(this, 24f, 0x2BFFFFFF);
        LinearLayout heroCol = Ui.column(this);
        heroCol.setGravity(Gravity.CENTER_HORIZONTAL);
        heroCol.setPadding(dp(16), dp(20), dp(16), dp(20));
        hero.addView(heroCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        bigTime = Ui.text(this, "--:--", 64f, Ui.C_TEXT, Ui.TF_LIGHT, Typeface.NORMAL);
        bigTime.setLetterSpacing(-0.03f);
        heroCol.addView(bigTime);
        bigDate = Ui.text(this, "", 15f, Ui.C_DIM, Ui.TF_REG, Typeface.NORMAL);
        heroCol.addView(bigDate);
        col.addView(hero);

        // heure mondiale
        col.addView(Ui.sectionTitle(this, "Heure mondiale"));
        FrameLayout world = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout worldCol = Ui.column(this);
        world.addView(worldCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        String[][] zones = {
                {"Paris", "Europe/Paris"},
                {"Londres", "Europe/London"},
                {"New York", "America/New_York"},
                {"Tokyo", "Asia/Tokyo"},
                {"Sydney", "Australia/Sydney"},
        };
        for (String[] z : zones) {
            String t = formatZone(z[1]);
            worldCol.addView(Ui.listRow(this, z[0], t, null));
            worldCol.addView(Ui.divider(this));
        }
        col.addView(world);

        // chronometre
        col.addView(Ui.sectionTitle(this, "Chronomètre"));
        FrameLayout chrono = Ui.glassCard(this, 20f, 0x2BFFFFFF);
        LinearLayout chronoCol = Ui.column(this);
        chronoCol.setGravity(Gravity.CENTER_HORIZONTAL);
        chronoCol.setPadding(dp(16), dp(16), dp(16), dp(16));
        chrono.addView(chronoCol, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        chronoView = Ui.text(this, "00:00.0", 40f, Ui.C_TEXT, Ui.TF_LIGHT, Typeface.NORMAL);
        chronoCol.addView(chronoView);
        LinearLayout btns = Ui.row(this);
        btns.setGravity(Gravity.CENTER);
        btns.addView(Ui.primaryButton(this, "Démarrer / Arrêter", v -> {
            if (chronoRunning) { chronoRunning = false; }
            else { chronoStart = System.currentTimeMillis(); chronoRunning = true; }
        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams resetLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        resetLp.leftMargin = dp(10);
        btns.addView(Ui.dangerButton(this, "Réinitialiser", v -> {
            chronoRunning = false;
            chronoStart = 0;
            if (chronoView != null) chronoView.setText("00:00.0");
        }), resetLp);
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        btnLp.topMargin = dp(12);
        chronoCol.addView(btns, btnLp);
        col.addView(chrono);

        col.addView(Ui.spacer(this, 12));
        col.addView(Ui.primaryButton(this, "Régler une alarme", v -> {
            try { startActivity(new Intent(AlarmClock.ACTION_SET_ALARM)); }
            catch (Exception e) { toast("Horloge système indisponible"); }
        }));
        col.addView(Ui.spacer(this, 8));
        col.addView(Ui.primaryButton(this, "Minuteur système", v -> {
            try { startActivity(new Intent(AlarmClock.ACTION_SET_TIMER)); }
            catch (Exception e) { toast("Minuteur système indisponible"); }
        }));

        updateTime();
        handler.post(ticker);
        return col;
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(ticker);
        super.onDestroy();
    }

    private void updateTime() {
        Date now = new Date();
        if (bigTime != null) bigTime.setText(new SimpleDateFormat("HH:mm", Locale.FRENCH).format(now));
        if (bigDate != null) bigDate.setText(new SimpleDateFormat("EEEE d MMMM", Locale.FRENCH).format(now));
    }

    private String formatZone(String id) {
        try {
            SimpleDateFormat f = new SimpleDateFormat("HH:mm", Locale.FRENCH);
            f.setTimeZone(TimeZone.getTimeZone(id));
            return f.format(new Date());
        } catch (Exception e) { return ""; }
    }

    private String formatElapsed(long ms) {
        long s = ms / 1000;
        long m = s / 60;
        long h = m / 60;
        long tenths = (ms % 1000) / 100;
        if (h > 0) return String.format(Locale.FRENCH, "%d:%02d:%02d.%d", h, m % 60, s % 60, tenths);
        return String.format(Locale.FRENCH, "%02d:%02d.%d", m, s % 60, tenths);
    }
}
