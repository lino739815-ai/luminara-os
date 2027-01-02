package org.luminara.launcher;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Base des apps Luminara : fond aurora, barre d'etat, entete avec retour,
 * animations d'entree au ressort. Aucune dependance externe.
 */
abstract class LuminaraActivity extends Activity {

    protected FrameLayout root;
    protected LinearLayout content;
    protected AuroraWallpaper wallpaper;

    protected abstract String title();

    protected abstract View buildContent();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        CrashGuard.install(getApplicationContext());
        setupWindow();

        root = new FrameLayout(this);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF2A1D62, 0xFF1A1244, 0xFF0B0722}));
        wallpaper = new AuroraWallpaper(this);
        root.addView(wallpaper, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        root.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        content = Ui.column(this);
        int pad = Ui.dp(this, 16);
        content.setPadding(pad, Ui.dp(this, 8), pad, Ui.dp(this, 28));
        scroll.addView(content, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // entete
        LinearLayout header = Ui.row(this);
        header.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        TextView back = Ui.text(this, "‹ Retour", 16f, Ui.C_ACCENT, Ui.TF_REG, Typeface.NORMAL);
        back.setClickable(true);
        back.setPadding(0, Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 6));
        back.setOnClickListener(v -> finish());
        Easing.attachPress(back);
        header.addView(back);
        TextView t = Ui.text(this, title(), 28f, Ui.C_TEXT, Ui.TF_LIGHT, Typeface.NORMAL);
        t.setLetterSpacing(-0.02f);
        header.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        content.addView(header);

        View body = buildContent();
        if (body != null) {
            content.addView(body);
        }

        setContentView(root);
        Easing.appearFrom(content, Ui.dp(this, 24));
    }

    private void setupWindow() {
        Window w = getWindow();
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(Color.TRANSPARENT);
        w.setDecorFitsSystemWindows(false);
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            w.setNavigationBarContrastEnforced(false);
            w.setStatusBarContrastEnforced(false);
        }
        WindowInsetsController c = w.getInsetsController();
        if (c != null) {
            c.hide(WindowInsets.Type.statusBars());
            c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (wallpaper != null) wallpaper.startBreathing();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (wallpaper != null) wallpaper.stopBreathing();
    }

    protected void toast(String msg) {
        android.widget.Toast.makeText(this, msg, android.widget.Toast.LENGTH_SHORT).show();
    }

    protected int dp(float v) {
        return Ui.dp(this, v);
    }
}
