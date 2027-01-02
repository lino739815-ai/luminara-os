package org.luminara.launcher;

import android.animation.TimeInterpolator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.ActivityOptions;
import android.app.Dialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import android.window.OnBackInvokedDispatcher;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Luminara Launcher — APK autonome : launcher + apps systeme originales,
 * design en verre depoli inspire d'iOS 27, optimise pour Evolution X (Android 16).
 *
 * Philosophie : aucune dependance, aucun asset bitmap, tout est dessine par
 * les primitives natives d'Android.
 *
 *   - verre : {@link GlassView} (flou d'arriere-plan RenderNode + reflets) ;
 *   - animations : interpolateurs ressort ({@link Easing}) executes par le
 *     RenderThread du framework + animations de fenetres natives declarees
 *     dans le theme (ouverture/fermeture d'app facon verre dépoli) ;
 *   - gestes : glissement vertical natif (centre de controle / app library),
 *     pagination horizontale, retour predictif du framework.
 *
 * Les applis installees sont listees dynamiquement : rien n'est code en dur.
 */
public class MainActivity extends Activity {

    // ------------------------------------------------------------------
    // constantes visuelles
    // ------------------------------------------------------------------
    private static final int C_TEXT = 0xFFFFFFFF;
    private static final int C_DIM = 0xCCE9E7F6;
    private static final int C_SUB = 0x99E9E7F6;
    private static final int C_GLASS = 0x2BFFFFFF;
    private static final int C_GLASS_SOFT = 0x1AFFFFFF;
    private static final int C_ACCENT = 0xFF0A84FF;
    private static final int C_GREEN = 0xFF32D74B;
    private static final int C_ORANGE = 0xFFFF9F0A;
    private static final int C_RED = 0xFFFF453A;
    private static final int C_PURPLE = 0xFFBF5AF2;
    private static final int C_DARK_SHEET = 0xE6140F2B;

    private static final float BLUR_SOFT = 20f;
    private static final float BLUR_CARD = 18f;
    private static final float BLUR_PANEL = 28f;

    private static final int GRID_COLS = 4;
    private static final int GRID_ROWS = 5;
    private static final int LIB_ROWS = 5;

    private static final String PREFS = "luminara";
    private static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    private static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    // ------------------------------------------------------------------
    // etat
    // ------------------------------------------------------------------
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final List<AppEntry> allApps = new ArrayList<>();

    private int insetTop = 0;
    private int insetBottom = 0;

    private AuroraWallpaper wallpaper;
    private AuroraWallpaper lockAurora;

    private HomeSurface home;
    /** conteneur de tout le contenu de l'accueil : anime a l'ouverture/fermeture d'app. */
    private View homeContent;
    private boolean launchedFromHome = false;
    private LinearLayout statusRow;
    private LinearLayout homePagerTrack;
    private Pager homePager;
    private LinearLayout indicators;
    private View dockBar;
    private TextView statusBattery;
    private ImageView statusBatteryIcon;
    private TextView widgetDay;
    private TextView widgetDate;
    private TextView widgetBattery;
    private TextView widgetMusic;

    private FrameLayout lockLayer;
    private LinearLayout lockContent;
    private TextView lockTime;
    private TextView lockDate;
    private TextView lockBattery;

    private FrameLayout libraryLayer;
    private LinearLayout libraryContent;
    private LinearLayout libraryTrack;
    private Pager libraryPager;
    private LinearLayout libraryIndicators;
    private EditText librarySearch;
    private final Runnable libraryRebuild = this::rebuildLibraryFromSearch;

    private FrameLayout ccLayer;
    private View ccScrim;
    private LinearLayout ccPanel;
    private LinearLayout ccInner;
    private SeekBar brightnessSeek;
    private SeekBar volumeSeek;

    // Dynamic Island + Spotlight + Notifications (design original Luminara)
    private FrameLayout island;
    private TextView islandText;
    private boolean islandExpanded = false;
    private FrameLayout spotlightLayer;
    private LinearLayout spotlightContent;
    private EditText spotlightSearch;
    private LinearLayout spotlightResults;
    private FrameLayout notifLayer;
    private LinearLayout notifContent;
    private float spotProgress = 0f;
    private float notifProgress = 0f;

    private Toggle twWifi;
    private Toggle twBluetooth;
    private Toggle twAirplane;
    private Toggle twTorch;
    private Toggle twRotation;
    private Toggle twDnd;

    private final List<BackdropView> ccBackdrops = new ArrayList<>();
    private final List<BackdropView> libraryBackdrops = new ArrayList<>();

    /** mode degrade : ni fond anime ni flou (diagnostic / appareils fragiles). */
    private boolean safeMode = false;
    private final List<String> stageErrors = new ArrayList<>();

    private float ccProgress = 0f;
    private float libProgress = 0f;
    private boolean torchOn = false;
    private int pageCount = 1;

    private CameraManager cameraManager;
    private AudioManager audioManager;

    // typographies (mises en cache)
    private static final Typeface TF_REG = Typeface.create("sans-serif", Typeface.NORMAL);
    private static final Typeface TF_MED = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private static final Typeface TF_LIGHT = Typeface.create("sans-serif-light", Typeface.NORMAL);

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            try {
                updateClocks();
                refreshToggleStates();
            } catch (Throwable t) {
                android.util.Log.e("Luminara", "ticker", t);
            }
            ui.postDelayed(this, 15000L);
        }
    };

    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            updateBattery(intent);
        }
    };

    // ==================================================================
    // cycle de vie
    // ==================================================================
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        CrashGuard.install(getApplicationContext());

        // plantage recent ? on montre le rapport au lieu de replanter en boucle
        String previous = CrashGuard.readRecent(this);
        if (previous != null) {
            showReportScreen(previous);
            return;
        }
        startUi();
    }

    /**
     * Demarrage en etapes isolees : si une sous-partie casse (flou du GPU,
     * fond anime, gestes, transitions...), le launcher s'ouvre quand meme et
     * affiche ce qui a echoue au lieu de fermer brutalement.
     */
    private void startUi() {
        try {
            safeMode = getSharedPreferences(PREFS, MODE_PRIVATE)
                    .getBoolean("safe_mode", false);

            stage("services", () -> {
                cameraManager = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
                audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            });
            stage("fenetre", this::setupWindow);
            stage("interface", () -> setContentView(buildRoot()));

            if (home == null) {
                showReportScreen(joinErrors());
                return;
            }
            stage("retour predictif", () -> {
                if (Build.VERSION.SDK_INT >= 33) {
                    getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                            OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                            () -> handleBack());
                }
            });
            stage("transition", () -> {
                if (Build.VERSION.SDK_INT >= 34) {
                    overrideActivityTransition(OVERRIDE_TRANSITION_OPEN,
                            R.anim.luminara_open_enter, R.anim.luminara_open_exit);
                }
            });
            stage("applications", this::loadApps);
            stage("horloge", this::updateClocks);
            ui.postDelayed(ticker, 15000L);

            if (!stageErrors.isEmpty()) {
                showStageBanner();
            }
        } catch (Throwable t) {
            CrashGuard.save(this, t);
            showReportScreen(report(t));
        }
    }

    // ------------------------------------------------------------------
    // DEMARRAGE DEFENSIF + RAPPORT DE CRASH
    // ------------------------------------------------------------------
    private interface Stage {
        void run() throws Throwable;
    }

    private void stage(String name, Stage body) {
        try {
            body.run();
        } catch (Throwable t) {
            android.util.Log.e("Luminara", "etape en echec : " + name, t);
            stageErrors.add(name + " → " + t.getClass().getSimpleName()
                    + (t.getMessage() == null ? "" : " : " + t.getMessage()));
        }
    }

    private String joinErrors() {
        StringBuilder sb = new StringBuilder("Etapes en echec :\n");
        for (int i = 0; i < stageErrors.size(); i++) {
            sb.append(" - ").append(stageErrors.get(i)).append('\n');
        }
        return sb.toString();
    }

    private String report(Throwable t) {
        StringWriter buffer = new StringWriter();
        PrintWriter out = new PrintWriter(buffer);
        if (!stageErrors.isEmpty()) {
            out.println(joinErrors());
        }
        if (t != null) {
            t.printStackTrace(out);
        }
        out.flush();
        return buffer.toString();
    }

    /** Bandeau discret quand une etape a echoue mais que le launcher fonctionne. */
    private void showStageBanner() {
        try {
            ViewGroup decor = (ViewGroup) getWindow().getDecorView();
            final String text = joinErrors();
            TextView banner = text("⚠ " + stageErrors.get(0) + "  (appuyer pour copier)",
                    11f, 0xFFFFD7D7, TF_MED, Typeface.NORMAL);
            banner.setBackground(roundRect(0xE6400A16, dp(14), 0x66FF8A8A));
            banner.setPadding(dp(14), dp(10), dp(14), dp(10));
            banner.setOnClickListener(v -> copyReport(text));
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(MATCH, WRAP);
            lp.gravity = Gravity.BOTTOM;
            lp.setMargins(dp(10), 0, dp(10), dp(10) + insetBottom);
            decor.addView(banner, lp);
        } catch (Throwable ignored) {
            // pas grave : c'est un simple bandeau
        }
    }

    private void copyReport(String text) {
        try {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard != null) {
                clipboard.setPrimaryClip(ClipData.newPlainText("rapport Luminara", text));
                toast("Rapport copié dans le presse-papiers");
            }
        } catch (Throwable ignored) {
            toast("Copie impossible");
        }
    }

    /** Ecran de diagnostic : lisible, selectionnable, copiable. */
    private void showReportScreen(String report) {
        try {
            ScrollView scroll = new ScrollView(this);
            scroll.setBackgroundColor(0xFF0B0616);

            LinearLayout column = column();
            column.setPadding(dp(20), dp(30), dp(20), dp(28));
            scroll.addView(column, new FrameLayout.LayoutParams(MATCH, WRAP));

            column.addView(text("Luminara n'a pas pu démarrer",
                    21f, 0xFFFF8A8A, TF_MED, Typeface.BOLD));
            TextView hint = text("Appuie sur « Copier le rapport » et envoie le texte : il contient "
                            + "la cause exacte. « Mode sans échec » désactive le fond animé et le flou.",
                    13f, C_DIM, TF_REG, Typeface.NORMAL);
            hint.setPadding(0, dp(10), 0, dp(16));
            column.addView(hint);

            TextView body = new TextView(this);
            body.setText(report);
            body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
            body.setTypeface(Typeface.MONOSPACE);
            body.setTextColor(0xFFDCD9EC);
            body.setTextIsSelectable(true);
            column.addView(body);

            LinearLayout buttons = row();
            buttons.setPadding(0, dp(18), 0, 0);
            column.addView(buttons);
            buttons.addView(reportButton("Copier le rapport", C_ACCENT, () -> copyReport(report)));
            buttons.addView(reportButton("Mode sans échec", C_ORANGE, () -> {
                getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                        .putBoolean("safe_mode", true).apply();
                CrashGuard.clear(this);
                recreate();
            }));
            buttons.addView(reportButton("Réessayer", 0xFF3A2E5E, () -> {
                getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                        .putBoolean("safe_mode", false).apply();
                CrashGuard.clear(this);
                recreate();
            }));

            setContentView(scroll);
        } catch (Throwable t) {
            // dernier recours : texte brut
            TextView fallback = text(report, 11f, 0xFFFFFFFF, Typeface.MONOSPACE, Typeface.NORMAL);
            fallback.setTextIsSelectable(true);
            setContentView(fallback);
        }
    }

    private View reportButton(String label, int background, Runnable action) {
        TextView button = text(label, 13f, C_TEXT, TF_MED, Typeface.BOLD);
        button.setGravity(Gravity.CENTER);
        button.setBackground(roundRect(background, dp(20), 0x33FFFFFF));
        button.setPadding(dp(14), dp(12), dp(14), dp(12));
        button.setClickable(true);
        button.setOnClickListener(v -> {
            try {
                action.run();
            } catch (Throwable ignored) {
                // rien a faire de plus
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, WRAP, 1f);
        lp.rightMargin = dp(8);
        button.setLayoutParams(lp);
        return button;
    }

    private LinearLayout column() {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        return column;
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        return row;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (launchedFromHome) {
            // on revient d'une application : l'accueil revient au premier plan,
            // anime par nos propres RenderNodes (aucune dependance au systeme)
            launchedFromHome = false;
            playHomeEnter();
        }
        if (wallpaper != null) {
            wallpaper.startBreathing();
        }
        try {
            IntentFilter f = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(batteryReceiver, f, Context.RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(batteryReceiver, f);
            }
        } catch (Throwable t) {
            android.util.Log.e("Luminara", "batterie", t);
        }
        stage("rafraichissement", () -> {
            updateClocks();
            refreshToggleStates();
        });
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (wallpaper != null) {
            wallpaper.stopBreathing();
        }
        try {
            unregisterReceiver(batteryReceiver);
        } catch (IllegalArgumentException ignored) {
            // deja desenregistre
        }
    }

    @Override
    protected void onDestroy() {
        ui.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        // retour a l'accueil : on referme tout
        closeOverlaysImmediate();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        // a l'accueil, "retour" ne ferme jamais le launcher (comportement Luminara)
        handleBack();
    }

    private boolean handleBack() {
        if (ccProgress > 0.01f) {
            animateControl(false);
            return true;
        }
        if (libProgress > 0.01f) {
            animateLibrary(false);
            return true;
        }
        if (spotProgress > 0.01f) {
            animateSpotlight(false);
            return true;
        }
        if (notifProgress > 0.01f) {
            animateNotifications(false);
            return true;
        }
        if (islandExpanded) {
            toggleIsland(false);
            return true;
        }
        return false;
    }

    private void setupWindow() {
        Window w = getWindow();
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(Color.TRANSPARENT);
        w.setDecorFitsSystemWindows(false);
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        if (Build.VERSION.SDK_INT >= 29) {
            w.setNavigationBarContrastEnforced(false);
            w.setStatusBarContrastEnforced(false);
        }
        // barre d'etat masquee : le launcher dessine la sienne, facon verre dépoli
        WindowInsetsController c = w.getInsetsController();
        if (c != null) {
            c.hide(WindowInsets.Type.statusBars());
            c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        }
    }

    // ==================================================================
    // construction de l'arbre de vues
    // ==================================================================
    private View buildRoot() {
        final FrameLayout root = new FrameLayout(this);

        // fond : aurora animee, ou simple degrade en mode sans echec
        stage("fond d'ecran", () -> {
            if (safeMode) {
                root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                        new int[]{0xFF2A1D62, 0xFF1A1244, 0xFF0B0722}));
                return;
            }
            wallpaper = new AuroraWallpaper(this);
            root.addView(wallpaper, new FrameLayout.LayoutParams(MATCH, MATCH));
        });

        stage("accueil", () -> {
            home = new HomeSurface(this);
            root.addView(home, new FrameLayout.LayoutParams(MATCH, MATCH));
            buildHomeContent();
        });

        stage("verrouillage", () -> {
            lockLayer = buildLockScreen();
            root.addView(lockLayer, new FrameLayout.LayoutParams(MATCH, MATCH));
        });

        stage("bibliotheque", () -> {
            libraryLayer = buildLibrary();
            root.addView(libraryLayer, new FrameLayout.LayoutParams(MATCH, MATCH));
            collectBackdrops(libraryLayer, libraryBackdrops);
        });

        stage("centre de controle", () -> {
            ccLayer = buildControlCenter();
            root.addView(ccLayer, new FrameLayout.LayoutParams(MATCH, MATCH));
            collectBackdrops(ccLayer, ccBackdrops);
        });

        stage("spotlight", () -> {
            spotlightLayer = buildSpotlight();
            root.addView(spotlightLayer, new FrameLayout.LayoutParams(MATCH, MATCH));
        });

        stage("notifications", () -> {
            notifLayer = buildNotifications();
            root.addView(notifLayer, new FrameLayout.LayoutParams(MATCH, MATCH));
        });

        stage("insets", () -> root.setOnApplyWindowInsetsListener((v, insets) -> {
            try {
                Insets bars = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                insetTop = bars.top;
                insetBottom = bars.bottom;
                applyInsets();
            } catch (Throwable t) {
                android.util.Log.e("Luminara", "insets", t);
            }
            return WindowInsets.CONSUMED;
        }));

        root.requestApplyInsets();
        return root;
    }

    private void applyInsets() {
        try {
            applyInsetsUnsafe();
        } catch (Throwable t) {
            android.util.Log.e("Luminara", "applyInsets", t);
        }
    }

    private void applyInsetsUnsafe() {
        if (statusRow != null) {
            statusRow.setPadding(dp(22), insetTop + dp(6), dp(22), 0);
        }
        if (dockBar != null) {
            ViewGroup.LayoutParams lp = dockBar.getLayoutParams();
            if (lp instanceof LinearLayout.LayoutParams) {
                ((LinearLayout.LayoutParams) lp).bottomMargin = dp(6) + insetBottom;
                dockBar.setLayoutParams(lp);
            }
        }
        if (lockContent != null) {
            lockContent.setPadding(dp(22), insetTop + dp(28), dp(22), dp(28) + insetBottom);
        }
        if (libraryContent != null) {
            libraryContent.setPadding(dp(18), insetTop + dp(16), dp(18), dp(14) + insetBottom);
        }
        if (ccInner != null) {
            ccInner.setPadding(dp(16), insetTop + dp(14), dp(16), dp(16) + insetBottom);
        }
    }

    // ------------------------------------------------------------------
    // ACCUEIL
    // ------------------------------------------------------------------
    private void buildHomeContent() {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setClipChildren(false);
        homeContent = column;
        home.addView(column, new FrameLayout.LayoutParams(MATCH, MATCH));

        // --- barre d'etat iOS (heure a gauche, icones a droite)
        statusRow = new LinearLayout(this);
        statusRow.setOrientation(LinearLayout.HORIZONTAL);
        statusRow.setGravity(Gravity.CENTER_VERTICAL);
        statusRow.setPadding(dp(6), dp(6), dp(6), dp(6));

        TextView statusTime = text("", 15.5f, C_TEXT, TF_MED, Typeface.BOLD);
        statusRow.addView(statusTime);
        statusTime.setTag("status-time");

        View spacer = new View(this);
        statusRow.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));

        ImageView signal = icon(R.drawable.ic_signal, 15);
        statusRow.addView(signal, glyphLp(15, 8));
        ImageView wifi = icon(R.drawable.ic_wifi, 15);
        statusRow.addView(wifi, glyphLp(15, 8));
        statusBattery = text("100 %", 13.5f, C_TEXT, TF_MED, Typeface.NORMAL);
        statusBatteryIcon = icon(R.drawable.ic_battery, 16);
        statusRow.addView(statusBatteryIcon, glyphLp(16, 5));
        statusRow.addView(statusBattery);

        column.addView(statusRow, new LinearLayout.LayoutParams(MATCH, WRAP));

        // --- Dynamic Island (pilule centrale, design original Luminara)
        island = buildIsland();
        LinearLayout islandWrap = new LinearLayout(this);
        islandWrap.setOrientation(LinearLayout.HORIZONTAL);
        islandWrap.setGravity(Gravity.CENTER);
        islandWrap.addView(island, new LinearLayout.LayoutParams(WRAP, WRAP));
        column.addView(islandWrap, topMargin(2));

        // --- widget "Aujourd'hui" (donnees reelles)
        column.addView(buildTodayWidget(), topMargin(10));

        // --- grille paginee
        homePager = new Pager(this);
        homePagerTrack = new LinearLayout(this);
        homePagerTrack.setOrientation(LinearLayout.HORIZONTAL);
        homePagerTrack.setClipChildren(false);
        homePager.addView(homePagerTrack, new FrameLayout.LayoutParams(MATCH, MATCH));
        homePager.setTrack(homePagerTrack);
        homePager.setListener((page, offsetPx) -> {
            // parallaxe discret du fond : profondeur facon verre dépoli, sans bord visible
            if (wallpaper != null) {
                float pageOffset = offsetPx / Math.max(1f, widthPx());
                wallpaper.setScaleX(1.08f);
                wallpaper.setScaleY(1.08f);
                wallpaper.setPivotX(widthPx() * 0.5f);
                wallpaper.setPivotY(getWindowHeightPx() * 0.5f);
                wallpaper.setTranslationX(-pageOffset * widthPx() * 0.02f);
            }
            updateIndicators(offsetPx);
        });
        LinearLayout.LayoutParams pagerLp = new LinearLayout.LayoutParams(MATCH, 0, 1f);
        pagerLp.topMargin = dp(12);
        column.addView(homePager, pagerLp);

        // --- pastilles de page
        indicators = new LinearLayout(this);
        indicators.setOrientation(LinearLayout.HORIZONTAL);
        indicators.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams indLp = new LinearLayout.LayoutParams(MATCH, WRAP);
        indLp.topMargin = dp(8);
        column.addView(indicators, indLp);

        // --- dock de verre
        dockBar = buildDock();
        LinearLayout.LayoutParams dockLp = new LinearLayout.LayoutParams(MATCH, WRAP);
        dockLp.topMargin = dp(8);
        column.addView(dockBar, dockLp);
    }

    private View buildTodayWidget() {
        FrameLayout card = glassBox(30f, 0x26FFFFFF, BLUR_CARD);
        card.setPadding(dp(18), dp(14), dp(16), dp(14));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(row, new FrameLayout.LayoutParams(MATCH, WRAP));

        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        row.addView(left, new LinearLayout.LayoutParams(0, WRAP, 1f));

        widgetDay = text("", 12f, C_SUB, TF_MED, Typeface.BOLD);
        widgetDay.setAllCaps(true);
        widgetDay.setLetterSpacing(0.06f);
        left.addView(widgetDay);

        widgetDate = text("", 26f, C_TEXT, TF_REG, Typeface.NORMAL);
        widgetDate.setLetterSpacing(-0.01f);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(WRAP, WRAP);
        dlp.topMargin = dp(2);
        left.addView(widgetDate, dlp);

        widgetMusic = text("", 12f, C_SUB, TF_REG, Typeface.NORMAL);
        left.addView(widgetMusic, topMargin(4));

        widgetBattery = text("", 13f, C_TEXT, TF_MED, Typeface.BOLD);
        widgetBattery.setGravity(Gravity.CENTER);
        widgetBattery.setBackground(roundRect(0x33FFFFFF, dp(18), 0x33FFFFFF));
        widgetBattery.setPadding(dp(12), dp(6), dp(12), dp(6));
        row.addView(widgetBattery);

        card.setClickable(true);
        card.setOnClickListener(v -> animateNotifications(true));
        return card;
    }

    // ------------------------------------------------------------------
    // DYNAMIC ISLAND (pilule centrale, design original)
    // ------------------------------------------------------------------
    private FrameLayout buildIsland() {
        FrameLayout pill = new FrameLayout(this);
        pill.setBackground(roundRect(0xFF000000, dp(20), 0x33FFFFFF));
        pill.setPadding(dp(16), dp(8), dp(16), dp(8));
        islandText = text("Luminara", 12f, C_TEXT, TF_MED, Typeface.NORMAL);
        islandText.setGravity(Gravity.CENTER);
        pill.addView(islandText, new FrameLayout.LayoutParams(WRAP, WRAP));
        pill.setClickable(true);
        pill.setOnClickListener(v -> {
            if (islandExpanded) {
                toggleIsland(false);
            } else {
                toggleIsland(true);
            }
        });
        attachPressScale(pill);
        return pill;
    }

    private void toggleIsland(boolean expand) {
        islandExpanded = expand;
        if (island == null) return;
        if (expand) {
            islandText.setText("Rechercher  ·  Notifications  ·  Centre de contrôle");
            island.animate().scaleX(1.25f).scaleY(1.25f)
                    .setDuration(320).setInterpolator(Easing.SPRING).start();
            // ouvre Spotlight apres l'expansion
            ui.postDelayed(() -> {
                if (islandExpanded) {
                    toggleIsland(false);
                    animateSpotlight(true);
                }
            }, 380);
        } else {
            islandText.setText("Luminara");
            island.animate().scaleX(1f).scaleY(1f)
                    .setDuration(320).setInterpolator(Easing.SPRING).start();
        }
        updateIslandText();
    }

    private void updateIslandText() {
        if (islandText == null || islandExpanded) return;
        boolean playing = audioManager != null && audioManager.isMusicActive();
        islandText.setText(playing ? "♪ En lecture" : "Luminara");
    }

    // ------------------------------------------------------------------
    // SPOTLIGHT (recherche globale, design original)
    // ------------------------------------------------------------------
    private FrameLayout buildSpotlight() {
        FrameLayout layer = new FrameLayout(this);
        layer.setVisibility(View.GONE);
        layer.setClickable(true);
        View scrim = new View(this);
        scrim.setBackgroundColor(0xB3000000);
        scrim.setOnClickListener(v -> animateSpotlight(false));
        layer.addView(scrim, new FrameLayout.LayoutParams(MATCH, MATCH));

        spotlightContent = new LinearLayout(this);
        spotlightContent.setOrientation(LinearLayout.VERTICAL);
        spotlightContent.setPadding(dp(16), dp(16), dp(16), dp(16));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(MATCH, WRAP);
        lp.gravity = Gravity.TOP;
        lp.setMargins(dp(10), dp(10), dp(10), 0);
        layer.addView(spotlightContent, lp);

        FrameLayout searchWrap = glassBox(22f, 0x2BFFFFFF, BLUR_SOFT);
        searchWrap.setPadding(dp(14), 0, dp(14), 0);
        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        searchWrap.addView(searchRow, new FrameLayout.LayoutParams(MATCH, WRAP));
        searchRow.addView(icon(R.drawable.ic_search, 17));
        spotlightSearch = new EditText(this);
        spotlightSearch.setHint("Rechercher une app");
        spotlightSearch.setSingleLine(true);
        spotlightSearch.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        spotlightSearch.setTextColor(C_TEXT);
        spotlightSearch.setHintTextColor(0x80E9E7F6);
        spotlightSearch.setBackground(null);
        spotlightSearch.setPadding(dp(10), dp(12), dp(4), dp(12));
        spotlightSearch.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { refreshSpotlight(); }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });
        searchRow.addView(spotlightSearch, new LinearLayout.LayoutParams(0, WRAP, 1f));
        spotlightContent.addView(searchWrap, new LinearLayout.LayoutParams(MATCH, WRAP));

        spotlightResults = new LinearLayout(this);
        spotlightResults.setOrientation(LinearLayout.VERTICAL);
        spotlightResults.setPadding(0, dp(10), 0, 0);
        spotlightContent.addView(spotlightResults, new LinearLayout.LayoutParams(MATCH, WRAP));
        return layer;
    }

    private void refreshSpotlight() {
        if (spotlightResults == null) return;
        spotlightResults.removeAllViews();
        String q = spotlightSearch == null ? "" : spotlightSearch.getText().toString().trim().toLowerCase(Locale.FRENCH);
        List<AppEntry> pinned = pinnedApps();
        int shown = 0;
        for (AppEntry e : pinned) {
            if (q.isEmpty() || e.label.toLowerCase(Locale.FRENCH).contains(q)) {
                View row = spotlightRow(e);
                spotlightResults.addView(row, new LinearLayout.LayoutParams(MATCH, WRAP));
                shown++;
                if (shown >= 8) break;
            }
        }
        for (AppEntry e : allApps) {
            if (shown >= 8) break;
            if (q.isEmpty() || e.label.toLowerCase(Locale.FRENCH).contains(q)) {
                View row = spotlightRow(e);
                spotlightResults.addView(row, new LinearLayout.LayoutParams(MATCH, WRAP));
                shown++;
            }
        }
        if (shown == 0) {
            TextView empty = text("Aucun résultat", 14f, C_SUB, TF_REG, Typeface.NORMAL);
            empty.setPadding(dp(8), dp(12), dp(8), dp(12));
            spotlightResults.addView(empty);
        }
    }

    private View spotlightRow(final AppEntry entry) {
        FrameLayout card = glassBox(18f, 0x2BFFFFFF, BLUR_SOFT);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(10), dp(12), dp(10));
        card.addView(row, new FrameLayout.LayoutParams(MATCH, WRAP));
        View tile = iconTile(entry, 36);
        row.addView(tile, new LinearLayout.LayoutParams(dp(36), dp(36)));
        TextView t = text(entry.label, 15f, C_TEXT, TF_MED, Typeface.NORMAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, WRAP, 1f);
        lp.leftMargin = dp(12);
        row.addView(t, lp);
        card.setClickable(true);
        card.setOnClickListener(v -> {
            animateSpotlight(false);
            ui.postDelayed(() -> launch(entry), 120);
        });
        attachPressScale(card);
        LinearLayout.LayoutParams outer = new LinearLayout.LayoutParams(MATCH, WRAP);
        outer.topMargin = dp(6);
        card.setLayoutParams(outer);
        return card;
    }

    private void applySpotlightProgress(float p) {
        spotProgress = Math.max(0f, Math.min(1f, p));
        if (spotlightLayer == null) return;
        spotlightLayer.setVisibility(spotProgress > 0.001f ? View.VISIBLE : View.GONE);
        spotlightContent.setAlpha(spotProgress);
        spotlightContent.setTranslationY((1f - spotProgress) * -dp(40));
    }

    private void animateSpotlight(boolean open) {
        if (open) {
            refreshSpotlight();
            ui.postDelayed(() -> {
                if (spotlightSearch != null) spotlightSearch.requestFocus();
            }, 200);
        } else {
            hideSpotlightKeyboard();
        }
        animateOverlay(open, spotProgress, this::applySpotlightProgress, () -> {});
    }

    private void hideSpotlightKeyboard() {
        if (spotlightSearch == null) return;
        android.view.inputmethod.InputMethodManager imm =
                (android.view.inputmethod.InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(spotlightSearch.getWindowToken(), 0);
        spotlightSearch.clearFocus();
    }

    // ------------------------------------------------------------------
    // CENTRE DE NOTIFICATIONS (design original)
    // ------------------------------------------------------------------
    private FrameLayout buildNotifications() {
        FrameLayout layer = new FrameLayout(this);
        layer.setVisibility(View.GONE);
        layer.setClickable(true);
        View scrim = new View(this);
        scrim.setBackgroundColor(0xB3000000);
        scrim.setOnClickListener(v -> animateNotifications(false));
        layer.addView(scrim, new FrameLayout.LayoutParams(MATCH, MATCH));

        notifContent = new LinearLayout(this);
        notifContent.setOrientation(LinearLayout.VERTICAL);
        notifContent.setPadding(dp(16), dp(16), dp(16), dp(16));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(MATCH, WRAP);
        lp.gravity = Gravity.TOP;
        lp.setMargins(dp(10), dp(10), dp(10), 0);
        layer.addView(notifContent, lp);

        TextView title = text("Notifications", 22f, C_TEXT, TF_LIGHT, Typeface.NORMAL);
        notifContent.addView(title, new LinearLayout.LayoutParams(MATCH, WRAP));

        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setTag("notif-list");
        notifContent.addView(list, new LinearLayout.LayoutParams(MATCH, WRAP));

        FrameLayout clear = glassBox(18f, 0x2BFFFFFF, BLUR_SOFT);
        TextView clearT = text("Fermer", 14f, C_TEXT, TF_MED, Typeface.NORMAL);
        clearT.setGravity(Gravity.CENTER);
        clearT.setPadding(dp(12), dp(12), dp(12), dp(12));
        clear.addView(clearT, new FrameLayout.LayoutParams(MATCH, WRAP));
        clear.setClickable(true);
        clear.setOnClickListener(v -> animateNotifications(false));
        attachPressScale(clear);
        LinearLayout.LayoutParams clearLp = new LinearLayout.LayoutParams(MATCH, WRAP);
        clearLp.topMargin = dp(10);
        notifContent.addView(clear, clearLp);
        return layer;
    }

    private void refreshNotifications() {
        if (notifContent == null) return;
        View listView = notifContent.findViewWithTag("notif-list");
        if (!(listView instanceof LinearLayout)) return;
        LinearLayout list = (LinearLayout) listView;
        list.removeAllViews();
        List<LuminaraNotifications.Entry> entries = LuminaraNotifications.recent();
        if (entries.isEmpty()) {
            TextView empty = text("Aucune notification récente.\nActivez l'écoute des notifications dans les réglages système pour les voir ici.",
                    14f, C_SUB, TF_REG, Typeface.NORMAL);
            empty.setPadding(dp(4), dp(12), dp(4), dp(12));
            list.addView(empty);
        } else {
            for (LuminaraNotifications.Entry e : entries) {
                FrameLayout card = glassBox(18f, 0x2BFFFFFF, BLUR_SOFT);
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.VERTICAL);
                row.setPadding(dp(14), dp(10), dp(14), dp(10));
                card.addView(row, new FrameLayout.LayoutParams(MATCH, WRAP));
                String head = e.title.isEmpty() ? e.app : e.title;
                row.addView(text(head, 14f, C_TEXT, TF_MED, Typeface.BOLD));
                if (!e.text.isEmpty()) row.addView(text(e.text, 13f, C_DIM, TF_REG, Typeface.NORMAL));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH, WRAP);
                lp.topMargin = dp(6);
                card.setLayoutParams(lp);
                list.addView(card);
            }
        }
    }

    private void applyNotificationsProgress(float p) {
        notifProgress = Math.max(0f, Math.min(1f, p));
        if (notifLayer == null) return;
        notifLayer.setVisibility(notifProgress > 0.001f ? View.VISIBLE : View.GONE);
        notifContent.setAlpha(notifProgress);
        notifContent.setTranslationY((1f - notifProgress) * -dp(40));
    }

    private void animateNotifications(boolean open) {
        if (open) refreshNotifications();
        animateOverlay(open, notifProgress, this::applyNotificationsProgress, () -> {});
    }

    // ------------------------------------------------------------------
    // APPS SYSTEME LUMINARA (epinglees en tete de grille)
    // ------------------------------------------------------------------
    private List<AppEntry> pinnedApps() {
        List<AppEntry> out = new ArrayList<>();
        out.add(new AppEntry("Réglages", getPackageName(),
                AppIcons.create(this, AppIcons.forId("settings")),
                new Intent(this, SettingsActivity.class)));
        out.add(new AppEntry("Téléphone", getPackageName(),
                AppIcons.create(this, AppIcons.forId("phone")),
                new Intent(this, PhoneActivity.class)));
        out.add(new AppEntry("Messages", getPackageName(),
                AppIcons.create(this, AppIcons.forId("messages")),
                new Intent(this, MessagesActivity.class)));
        out.add(new AppEntry("Photos", getPackageName(),
                AppIcons.create(this, AppIcons.forId("photos")),
                new Intent(this, PhotosActivity.class)));
        out.add(new AppEntry("Horloge", getPackageName(),
                AppIcons.create(this, AppIcons.forId("clock")),
                new Intent(this, ClockActivity.class)));
        out.add(new AppEntry("Calculatrice", getPackageName(),
                AppIcons.create(this, AppIcons.forId("calculator")),
                new Intent(this, CalculatorActivity.class)));
        out.add(new AppEntry("Notes", getPackageName(),
                AppIcons.create(this, AppIcons.forId("notes")),
                new Intent(this, NotesActivity.class)));
        out.add(new AppEntry("Météo", getPackageName(),
                AppIcons.create(this, AppIcons.forId("weather")),
                new Intent(this, WeatherActivity.class)));
        out.add(new AppEntry("Musique", getPackageName(),
                AppIcons.create(this, AppIcons.forId("music")),
                new Intent(this, MusicActivity.class)));
        out.add(new AppEntry("Appareil photo", getPackageName(),
                AppIcons.create(this, AppIcons.forId("camera")),
                new Intent(this, CameraActivity.class)));
        out.add(new AppEntry("Fichiers", getPackageName(),
                AppIcons.create(this, AppIcons.forId("files")),
                new Intent(this, FilesActivity.class)));
        out.add(new AppEntry("Boutique", getPackageName(),
                AppIcons.create(this, AppIcons.forId("store")),
                new Intent(this, StoreActivity.class)));
        out.add(new AppEntry("Portefeuille", getPackageName(),
                AppIcons.create(this, AppIcons.forId("wallet")),
                new Intent(this, WalletActivity.class)));
        out.add(new AppEntry("Cartes", getPackageName(),
                AppIcons.create(this, AppIcons.forId("maps")),
                new Intent(this, MapsActivity.class)));
        out.add(new AppEntry("Santé", getPackageName(),
                AppIcons.create(this, AppIcons.forId("health")),
                new Intent(this, HealthActivity.class)));
        out.add(new AppEntry("Navigateur", getPackageName(),
                AppIcons.create(this, AppIcons.forId("browser")),
                new Intent(this, BrowserActivity.class)));
        out.add(new AppEntry("Mail", getPackageName(),
                AppIcons.create(this, AppIcons.forId("mail")),
                new Intent(this, MailActivity.class)));
        out.add(new AppEntry("Rappels", getPackageName(),
                AppIcons.create(this, AppIcons.forId("reminders")),
                new Intent(this, RemindersActivity.class)));
        out.add(new AppEntry("Podcasts", getPackageName(),
                AppIcons.create(this, AppIcons.forId("podcasts")),
                new Intent(this, PodcastsActivity.class)));
        out.add(new AppEntry("Maison", getPackageName(),
                AppIcons.create(this, AppIcons.forId("home")),
                new Intent(this, HomeActivity.class)));
        out.add(new AppEntry("Boussole", getPackageName(),
                AppIcons.create(this, AppIcons.forId("compass")),
                new Intent(this, CompassActivity.class)));
        out.add(new AppEntry("Journal", getPackageName(),
                AppIcons.create(this, AppIcons.forId("journal")),
                new Intent(this, JournalActivity.class)));
        out.add(new AppEntry("Astuces", getPackageName(),
                AppIcons.create(this, AppIcons.forId("tips")),
                new Intent(this, TipsActivity.class)));
        out.add(new AppEntry("Raccourcis", getPackageName(),
                AppIcons.create(this, AppIcons.forId("shortcuts")),
                new Intent(this, ShortcutsActivity.class)));
        out.add(new AppEntry("Traduire", getPackageName(),
                AppIcons.create(this, AppIcons.forId("translate")),
                new Intent(this, TranslateActivity.class)));
        return out;
    }

    private View buildDock() {
        FrameLayout dock = glassBox(34f, 0x33FFFFFF, 26f);
        dock.setPadding(dp(8), dp(10), dp(8), dp(10));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setClipChildren(false);
        dock.addView(row, new FrameLayout.LayoutParams(MATCH, WRAP));

        AppEntry phone = new AppEntry("Téléphone", getPackageName(),
                AppIcons.create(this, AppIcons.forId("phone")),
                new Intent(this, PhoneActivity.class));
        AppEntry messages = new AppEntry("Messages", getPackageName(),
                AppIcons.create(this, AppIcons.forId("messages")),
                new Intent(this, MessagesActivity.class));
        AppEntry browser = new AppEntry("Navigateur", getPackageName(),
                AppIcons.create(this, AppIcons.forId("browser")),
                new Intent(this, BrowserActivity.class));
        AppEntry camera = new AppEntry("Appareil photo", getPackageName(),
                AppIcons.create(this, AppIcons.forId("camera")),
                new Intent(this, CameraActivity.class));

        addDockIcon(row, phone);
        addDockIcon(row, messages);
        addDockIcon(row, browser);
        addDockIcon(row, camera);
        return dock;
    }

    private void addDockIcon(LinearLayout row, final AppEntry entry) {
        FrameLayout slot = new FrameLayout(this);
        row.addView(slot, new LinearLayout.LayoutParams(0, WRAP, 1f));

        View tile = iconTile(entry, 56);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(60), dp(60));
        lp.gravity = Gravity.CENTER;
        slot.addView(tile, lp);

        attachPress(tile, () -> launch(entry));
        tile.setOnLongClickListener(v -> {
            Easing.release(tile);
            showAppMenu(entry);
            return true;
        });
    }

    // ------------------------------------------------------------------
    // APP LIBRARY (toutes les apps, recherche, pagination)
    // ------------------------------------------------------------------
    private FrameLayout buildLibrary() {
        FrameLayout layer = new FrameLayout(this);
        layer.setVisibility(View.GONE);

        // verre plein ecran : le fond floute par le GPU + une teinte profonde
        if (wallpaper != null) {
            layer.addView(new BackdropView(this, wallpaper,
                            dp(BLUR_PANEL + 12f), 0f),
                    new FrameLayout.LayoutParams(MATCH, MATCH));
        }
        GlassView glass = new GlassView(this);
        glass.radius(0f).tint(0xCC0B0818);
        layer.addView(glass, new FrameLayout.LayoutParams(MATCH, MATCH));

        libraryContent = new LinearLayout(this);
        libraryContent.setOrientation(LinearLayout.VERTICAL);
        layer.addView(libraryContent, new FrameLayout.LayoutParams(MATCH, MATCH));

        // recherche
        FrameLayout searchWrap = glassBox(22f, 0x26FFFFFF, BLUR_SOFT);
        searchWrap.setPadding(dp(14), 0, dp(14), 0);
        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        searchWrap.addView(searchRow, new FrameLayout.LayoutParams(MATCH, WRAP));
        ImageView sIcon = icon(R.drawable.ic_search, 17);
        searchRow.addView(sIcon);
        librarySearch = new EditText(this);
        librarySearch.setHint("Rechercher");
        librarySearch.setSingleLine(true);
        librarySearch.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        librarySearch.setTextColor(C_TEXT);
        librarySearch.setHintTextColor(0x80E9E7F6);
        librarySearch.setBackground(null);
        librarySearch.setPadding(dp(10), dp(12), dp(4), dp(12));
        librarySearch.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                ui.removeCallbacks(libraryRebuild);
                ui.postDelayed(libraryRebuild, 140L);
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
            }
        });
        searchRow.addView(librarySearch, new LinearLayout.LayoutParams(0, WRAP, 1f));
        libraryContent.addView(searchWrap, new LinearLayout.LayoutParams(MATCH, WRAP));

        // grille paginee
        libraryPager = new Pager(this);
        libraryTrack = new LinearLayout(this);
        libraryTrack.setOrientation(LinearLayout.HORIZONTAL);
        libraryTrack.setClipChildren(false);
        libraryPager.addView(libraryTrack, new FrameLayout.LayoutParams(MATCH, MATCH));
        libraryPager.setTrack(libraryTrack);
        libraryPager.setListener((page, offsetPx) -> updateLibraryIndicators(offsetPx));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH, 0, 1f);
        lp.topMargin = dp(14);
        libraryContent.addView(libraryPager, lp);

        libraryIndicators = new LinearLayout(this);
        libraryIndicators.setOrientation(LinearLayout.HORIZONTAL);
        libraryIndicators.setGravity(Gravity.CENTER);
        libraryContent.addView(libraryIndicators, new LinearLayout.LayoutParams(MATCH, WRAP));

        return layer;
    }

    private void rebuildLibraryFromSearch() {
        String q = librarySearch == null ? "" : librarySearch.getText().toString()
                .trim().toLowerCase(Locale.FRENCH);
        List<AppEntry> src = new ArrayList<>();
        for (AppEntry e : libraryEntries()) {
            if (q.isEmpty() || e.label.toLowerCase(Locale.FRENCH).contains(q)) {
                src.add(e);
            }
        }
        buildLibraryPages(src, false);
    }

    /** Apps Luminara (systeme) + apps installees : la bibliotheque complete. */
    private List<AppEntry> libraryEntries() {
        List<AppEntry> out = new ArrayList<>();
        out.addAll(pinnedApps());
        out.addAll(allApps);
        return out;
    }

    private void buildLibraryPages(List<AppEntry> src, boolean withHeaders) {
        libraryTrack.removeAllViews();
        int per = GRID_COLS * LIB_ROWS;
        int count = Math.max(1, (src.size() + per - 1) / per);
        for (int p = 0; p < count; p++) {
            LinearLayout page = new LinearLayout(this);
            page.setOrientation(LinearLayout.VERTICAL);
            for (int r = 0; r < LIB_ROWS; r++) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setClipChildren(false);
                for (int c = 0; c < GRID_COLS; c++) {
                    int idx = p * per + r * GRID_COLS + c;
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, WRAP, 1f);
                    if (idx < src.size()) {
                        View tile = appCell(src.get(idx), 54);
                        row.addView(tile, lp);
                    } else {
                        row.addView(new View(this), lp);
                    }
                }
                page.addView(row, new LinearLayout.LayoutParams(MATCH, WRAP));
            }
            libraryTrack.addView(page, new LinearLayout.LayoutParams(widthPx(), MATCH));
        }
        libraryPager.setPageCount(count);
        buildIndicatorDots(libraryIndicators, count, 0);
    }

    private void updateLibraryIndicators(float offsetPx) {
        float pages = offsetPx / Math.max(1f, widthPx());
        highlightDots(libraryIndicators, pages);
    }

    // ------------------------------------------------------------------
    // CENTRE DE CONTROLE
    // ------------------------------------------------------------------
    private FrameLayout buildControlCenter() {
        FrameLayout layer = new FrameLayout(this);
        layer.setVisibility(View.GONE);
        layer.setClickable(true);

        // voile de verre : le fond floute par le GPU + une teinte sombre
        FrameLayout scrim = new FrameLayout(this);
        scrim.setAlpha(0f);
        if (wallpaper != null) {
            scrim.addView(new BackdropView(this, wallpaper, dp(34f), 0f),
                    new FrameLayout.LayoutParams(MATCH, MATCH));
        }
        GlassView scrimTint = new GlassView(this);
        scrimTint.radius(0f).tint(0xE605030E);
        scrim.addView(scrimTint, new FrameLayout.LayoutParams(MATCH, MATCH));
        scrim.setOnClickListener(v -> animateControl(false));
        ccScrim = scrim;
        layer.addView(ccScrim, new FrameLayout.LayoutParams(MATCH, MATCH));

        ccPanel = new LinearLayout(this);
        ccPanel.setOrientation(LinearLayout.VERTICAL);
        FrameLayout.LayoutParams panelLp = new FrameLayout.LayoutParams(MATCH, WRAP);
        panelLp.gravity = Gravity.TOP;
        panelLp.setMargins(dp(10), dp(6), dp(10), 0);
        layer.addView(ccPanel, panelLp);

        ccInner = new LinearLayout(this);
        ccInner.setOrientation(LinearLayout.VERTICAL);
        ccPanel.addView(ccInner, new LinearLayout.LayoutParams(MATCH, WRAP));

        // --- rangee 1 : connectivite (2x2) + 2 tuiles empilees
        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        ccInner.addView(row1, new LinearLayout.LayoutParams(MATCH, WRAP));

        LinearLayout connect = new LinearLayout(this);
        connect.setOrientation(LinearLayout.VERTICAL);
        connect.setPadding(dp(8), dp(8), dp(8), dp(8));
        FrameLayout connectCard = glassBox(30f, 0x2BFFFFFF, BLUR_CARD);
        connectCard.addView(connect, new FrameLayout.LayoutParams(MATCH, WRAP));
        row1.addView(connectCard, new LinearLayout.LayoutParams(0, WRAP, 1.55f));

        LinearLayout connectTop = new LinearLayout(this);
        connectTop.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout connectBottom = new LinearLayout(this);
        connectBottom.setOrientation(LinearLayout.HORIZONTAL);
        connect.addView(connectTop, new LinearLayout.LayoutParams(MATCH, WRAP));
        connect.addView(connectBottom, topMargin(4));

        twWifi = makeToggle(R.drawable.ic_wifi, "Wi-Fi", C_ACCENT,
                () -> openPanel(Settings.Panel.ACTION_INTERNET_CONNECTIVITY,
                        Settings.ACTION_WIFI_SETTINGS));
        twBluetooth = makeToggle(R.drawable.ic_bluetooth, "Bluetooth", C_ACCENT,
                () -> launch(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)));
        twAirplane = makeToggle(R.drawable.ic_airplane, "Avion", C_ORANGE,
                () -> launch(new Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)));
        twTorch = makeToggle(R.drawable.ic_flashlight, "Torche", C_DIM, this::toggleTorch);

        connectTop.addView(twWifi.root, new LinearLayout.LayoutParams(0, WRAP, 1f));
        connectTop.addView(twBluetooth.root, new LinearLayout.LayoutParams(0, WRAP, 1f));
        connectBottom.addView(twAirplane.root, new LinearLayout.LayoutParams(0, WRAP, 1f));
        connectBottom.addView(twTorch.root, new LinearLayout.LayoutParams(0, WRAP, 1f));

        LinearLayout rightColumn = new LinearLayout(this);
        rightColumn.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams rcLp = new LinearLayout.LayoutParams(0, WRAP, 1f);
        rcLp.leftMargin = dp(10);
        row1.addView(rightColumn, rcLp);

        twRotation = makeToggle(R.drawable.ic_moon, "Rotation", C_PURPLE, this::toggleRotation);
        twDnd = makeToggle(R.drawable.ic_sun, "Focus", C_PURPLE,
                () -> launch(new Intent("android.settings.ZEN_MODE_SETTINGS")));
        FrameLayout rotCard = glassBox(28f, 0x2BFFFFFF, BLUR_CARD);
        rotCard.addView(twRotation.root, new FrameLayout.LayoutParams(MATCH, WRAP));
        FrameLayout dndCard = glassBox(28f, 0x2BFFFFFF, BLUR_CARD);
        dndCard.addView(twDnd.root, new FrameLayout.LayoutParams(MATCH, WRAP));
        // hauteurs fixes : un LinearLayout WRAP ne mesure pas les poids verticaux
        rightColumn.addView(rotCard, new LinearLayout.LayoutParams(MATCH, dp(76)));
        LinearLayout.LayoutParams dndLp = new LinearLayout.LayoutParams(MATCH, dp(76));
        dndLp.topMargin = dp(10);
        rightColumn.addView(dndCard, dndLp);

        // --- rangee 2 : luminosite + volume (sliders reels)
        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams row2Lp = new LinearLayout.LayoutParams(MATCH, WRAP);
        row2Lp.topMargin = dp(10);
        ccInner.addView(row2, row2Lp);
        row2.addView(buildSliderCard(R.drawable.ic_sun, "Luminosité", true),
                new LinearLayout.LayoutParams(0, WRAP, 1f));
        LinearLayout.LayoutParams volLp = new LinearLayout.LayoutParams(0, WRAP, 1f);
        volLp.leftMargin = dp(10);
        row2.addView(buildSliderCard(R.drawable.ic_volume, "Volume", false), volLp);

        // --- rangee 3 : lecture en cours
        FrameLayout music = glassBox(28f, 0x2BFFFFFF, BLUR_CARD);
        music.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout musicRow = new LinearLayout(this);
        musicRow.setOrientation(LinearLayout.HORIZONTAL);
        musicRow.setGravity(Gravity.CENTER_VERTICAL);
        music.addView(musicRow, new FrameLayout.LayoutParams(MATCH, WRAP));
        ImageView mIcon = icon(R.drawable.ic_music, 20);
        musicRow.addView(mIcon);
        TextView mText = text("Lecture en cours", 14f, C_TEXT, TF_MED, Typeface.NORMAL);
        LinearLayout.LayoutParams mTextLp = new LinearLayout.LayoutParams(0, WRAP, 1f);
        mTextLp.leftMargin = dp(12);
        musicRow.addView(mText, mTextLp);
        TextView mSub = text("", 12f, C_SUB, TF_REG, Typeface.NORMAL);
        mSub.setTag("music-sub");
        musicRow.addView(mSub);
        music.setClickable(true);
        music.setOnClickListener(v -> launchMusic());
        LinearLayout.LayoutParams musicLp = new LinearLayout.LayoutParams(MATCH, WRAP);
        musicLp.topMargin = dp(10);
        ccInner.addView(music, musicLp);

        // --- rangee 4 : actions
        LinearLayout row4 = new LinearLayout(this);
        row4.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams row4Lp = new LinearLayout.LayoutParams(MATCH, WRAP);
        row4Lp.topMargin = dp(10);
        ccInner.addView(row4, row4Lp);

        row4.addView(actionPill("Réglages", R.drawable.ic_sun,
                v -> launch(new Intent(this, SettingsActivity.class))),
                new LinearLayout.LayoutParams(0, WRAP, 1f));
        LinearLayout.LayoutParams lockLp2 = new LinearLayout.LayoutParams(0, WRAP, 1f);
        lockLp2.leftMargin = dp(10);
        row4.addView(actionPill("Verrouiller", R.drawable.ic_lock,
                v -> {
                    animateControl(false);
                    ui.postDelayed(this::showLock, 220L);
                }), lockLp2);
        LinearLayout.LayoutParams closeLp = new LinearLayout.LayoutParams(0, WRAP, 1f);
        closeLp.leftMargin = dp(10);
        row4.addView(actionPill("Fermer", R.drawable.ic_close,
                v -> animateControl(false)), closeLp);

        return layer;
    }

    private View buildSliderCard(int iconRes, String label, boolean brightness) {
        FrameLayout card = glassBox(28f, 0x2BFFFFFF, BLUR_CARD);
        card.setPadding(dp(14), dp(14), dp(14), dp(10));

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        card.addView(column, new FrameLayout.LayoutParams(MATCH, WRAP));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        column.addView(header, new LinearLayout.LayoutParams(MATCH, WRAP));
        header.addView(icon(iconRes, 16));
        TextView t = text(label, 13f, C_DIM, TF_MED, Typeface.NORMAL);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(0, WRAP, 1f);
        tLp.leftMargin = dp(8);
        header.addView(t, tLp);

        SeekBar seek = new SeekBar(this);
        seek.setProgressTintList(ColorStateList.valueOf(0xFFFFFFFF));
        seek.setThumbTintList(ColorStateList.valueOf(0xFFFFFFFF));
        seek.setProgressBackgroundTintList(ColorStateList.valueOf(0x33FFFFFF));
        seek.setSplitTrack(false);
        seek.setPadding(0, dp(6), 0, 0);
        column.addView(seek, new LinearLayout.LayoutParams(MATCH, WRAP));

        if (brightness) {
            brightnessSeek = seek;
            seek.setMax(255);
            seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                    if (!fromUser) {
                        return;
                    }
                    if (!Settings.System.canWrite(MainActivity.this)) {
                        requestWriteSettings();
                        return;
                    }
                    try {
                        Settings.System.putInt(getContentResolver(),
                                Settings.System.SCREEN_BRIGHTNESS_MODE,
                                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                        Settings.System.putInt(getContentResolver(),
                                Settings.System.SCREEN_BRIGHTNESS, Math.max(8, p));
                    } catch (Exception ignored) {
                        // certains builds refusent : on ignore proprement
                    }
                }

                @Override
                public void onStartTrackingTouch(SeekBar s) {
                }

                @Override
                public void onStopTrackingTouch(SeekBar s) {
                }
            });
        } else {
            volumeSeek = seek;
            if (audioManager != null) {
                seek.setMax(audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
                seek.setProgress(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC));
            }
            seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                    if (fromUser && audioManager != null) {
                        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, p, 0);
                    }
                }

                @Override
                public void onStartTrackingTouch(SeekBar s) {
                }

                @Override
                public void onStopTrackingTouch(SeekBar s) {
                }
            });
        }
        return card;
    }

    private View actionPill(String label, int iconRes, View.OnClickListener click) {
        FrameLayout pill = glassBox(24f, 0x2BFFFFFF, BLUR_SOFT);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setPadding(dp(6), dp(12), dp(6), dp(12));
        pill.addView(row, new FrameLayout.LayoutParams(MATCH, WRAP));
        row.addView(icon(iconRes, 15));
        TextView t = text(label, 12.5f, C_TEXT, TF_MED, Typeface.NORMAL);
        LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(WRAP, WRAP);
        tLp.leftMargin = dp(6);
        row.addView(t, tLp);
        pill.setClickable(true);
        pill.setOnClickListener(click);
        attachPressScale(pill);
        return pill;
    }

    // --- tuile bascule du centre de controle
    private static final class Toggle {
        FrameLayout root;
        GlassView glass;
        View circle;
        ImageView icon;
        TextView label;
        boolean on;
        int accent;
        Runnable action;
    }

    private Toggle makeToggle(int iconRes, String label, int accent, Runnable action) {
        Toggle t = new Toggle();
        t.accent = accent;
        t.action = action;

        t.root = glassBox(24f, C_GLASS_SOFT, 0f);
        t.glass = (GlassView) t.root.getChildAt(0);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(dp(4), dp(12), dp(4), dp(10));
        t.root.addView(box, new FrameLayout.LayoutParams(MATCH, WRAP));

        FrameLayout circle = new FrameLayout(this);
        t.circle = circle;
        box.addView(circle, new LinearLayout.LayoutParams(dp(30), dp(30)));

        t.icon = new ImageView(this);
        t.icon.setImageResource(iconRes);
        circle.addView(t.icon, new FrameLayout.LayoutParams(MATCH, MATCH));

        t.label = text(label, 10.5f, C_SUB, TF_MED, Typeface.NORMAL);
        t.label.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(MATCH, WRAP);
        lLp.topMargin = dp(5);
        box.addView(t.label, lLp);

        t.root.setClickable(true);
        t.root.setOnClickListener(v -> {
            t.action.run();
            refreshToggleStates();
        });
        attachPressScale(t.root);
        styleToggle(t);
        return t;
    }

    private void styleToggle(Toggle t) {
        if (t == null) {
            return;
        }
        if (t.on) {
            t.circle.setBackground(oval(t.accent));
            t.icon.setColorFilter(Color.WHITE);
            t.glass.tint(0x1FFFFFFF);
            t.label.setTextColor(C_TEXT);
        } else {
            t.circle.setBackground(oval(0x26FFFFFF));
            t.icon.setColorFilter(Color.WHITE);
            t.glass.tint(0x0DFFFFFF);
            t.label.setTextColor(C_SUB);
        }
    }

    private void refreshToggleStates() {
        boolean wifiOn = false;
        try {
            WifiManager wm = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            wifiOn = wm != null && wm.isWifiEnabled();
        } catch (Exception ignored) {
        }
        if (twWifi != null && twWifi.on != wifiOn) {
            twWifi.on = wifiOn;
            styleToggle(twWifi);
        }

        boolean btOn = false;
        try {
            BluetoothManager bm = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);
            BluetoothAdapter adapter = bm == null ? null : bm.getAdapter();
            btOn = adapter != null && adapter.isEnabled();
        } catch (Exception ignored) {
        }
        if (twBluetooth != null && twBluetooth.on != btOn) {
            twBluetooth.on = btOn;
            styleToggle(twBluetooth);
        }

        boolean air = false;
        try {
            air = Settings.Global.getInt(getContentResolver(),
                    Settings.Global.AIRPLANE_MODE_ON, 0) == 1;
        } catch (Exception ignored) {
        }
        if (twAirplane != null && twAirplane.on != air) {
            twAirplane.on = air;
            styleToggle(twAirplane);
        }

        if (twTorch != null && twTorch.on != torchOn) {
            twTorch.on = torchOn;
            styleToggle(twTorch);
        }

        boolean rot = false;
        try {
            rot = Settings.System.getInt(getContentResolver(),
                    Settings.System.ACCELEROMETER_ROTATION, 0) == 1;
        } catch (Exception ignored) {
        }
        if (twRotation != null && twRotation.on != rot) {
            twRotation.on = rot;
            styleToggle(twRotation);
        }

        if (brightnessSeek != null) {
            try {
                brightnessSeek.setProgress(Settings.System.getInt(getContentResolver(),
                        Settings.System.SCREEN_BRIGHTNESS, 128));
            } catch (Exception ignored) {
            }
        }
        if (volumeSeek != null && audioManager != null) {
            volumeSeek.setProgress(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC));
        }

        // statut lecture (reel : AudioManager.isMusicActive)
        boolean playing = audioManager != null && audioManager.isMusicActive();
        View musicRow = findTagged(ccInner, "music-sub");
        if (musicRow instanceof TextView) {
            ((TextView) musicRow).setText(playing ? "En lecture" : "Aucune lecture");
        }
        if (widgetMusic != null) {
            widgetMusic.setText(playing ? "En lecture" : "Aucune lecture");
        }
    }

    private View findTagged(ViewGroup parent, String tag) {
        if (parent == null) {
            return null;
        }
        for (int i = 0; i < parent.getChildCount(); i++) {
            View c = parent.getChildAt(i);
            if (tag.equals(c.getTag())) {
                return c;
            }
            if (c instanceof ViewGroup) {
                View found = findTagged((ViewGroup) c, tag);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    // ------------------------------------------------------------------
    // ECRAN DE VERROUILLAGE (visuel, interne au launcher)
    // ------------------------------------------------------------------
    private FrameLayout buildLockScreen() {
        FrameLayout layer = new FrameLayout(this);
        layer.setVisibility(View.GONE);
        layer.setClickable(true);

        lockAurora = new AuroraWallpaper(this);
        layer.addView(lockAurora, new FrameLayout.LayoutParams(MATCH, MATCH));

        View dim = new View(this);
        dim.setBackground(dimGradient());
        layer.addView(dim, new FrameLayout.LayoutParams(MATCH, MATCH));

        lockContent = new LinearLayout(this);
        lockContent.setOrientation(LinearLayout.VERTICAL);
        layer.addView(lockContent, new FrameLayout.LayoutParams(MATCH, MATCH));

        lockDate = text("", 15f, C_DIM, TF_MED, Typeface.NORMAL);
        lockDate.setGravity(Gravity.CENTER);
        lockContent.addView(lockDate, new LinearLayout.LayoutParams(MATCH, WRAP));

        // widgets internes (iOS 26/27 : au-dessus de l'heure)
        LinearLayout widgets = new LinearLayout(this);
        widgets.setOrientation(LinearLayout.HORIZONTAL);
        widgets.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams wLp = new LinearLayout.LayoutParams(WRAP, WRAP);
        wLp.topMargin = dp(16);
        wLp.gravity = Gravity.CENTER_HORIZONTAL;
        lockContent.addView(widgets, wLp);

        FrameLayout w1 = glassBox(26f, 0x1FFFFFFF, BLUR_SOFT);
        w1.setPadding(dp(16), dp(10), dp(16), dp(10));
        LinearLayout w1Row = new LinearLayout(this);
        w1Row.setOrientation(LinearLayout.HORIZONTAL);
        w1Row.setGravity(Gravity.CENTER_VERTICAL);
        w1.addView(w1Row, new FrameLayout.LayoutParams(WRAP, WRAP));
        w1Row.addView(icon(R.drawable.ic_battery, 16));
        lockBattery = text("100 %", 13f, C_TEXT, TF_MED, Typeface.NORMAL);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(WRAP, WRAP);
        blp.leftMargin = dp(8);
        w1Row.addView(lockBattery, blp);
        widgets.addView(w1, new LinearLayout.LayoutParams(WRAP, WRAP));

        FrameLayout w2 = glassBox(26f, 0x1FFFFFFF, BLUR_SOFT);
        w2.setPadding(dp(16), dp(10), dp(16), dp(10));
        LinearLayout w2Row = new LinearLayout(this);
        w2Row.setOrientation(LinearLayout.HORIZONTAL);
        w2Row.setGravity(Gravity.CENTER_VERTICAL);
        w2.addView(w2Row, new FrameLayout.LayoutParams(WRAP, WRAP));
        w2Row.addView(icon(R.drawable.ic_music, 16));
        TextView track = text("Luminara", 13f, C_TEXT, TF_MED, Typeface.NORMAL);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(WRAP, WRAP);
        tl.leftMargin = dp(8);
        w2Row.addView(track, tl);
        LinearLayout.LayoutParams w2Lp = new LinearLayout.LayoutParams(WRAP, WRAP);
        w2Lp.leftMargin = dp(10);
        widgets.addView(w2, w2Lp);

        lockTime = text("--:--", 92f, C_TEXT, TF_LIGHT, Typeface.NORMAL);
        lockTime.setGravity(Gravity.CENTER);
        lockTime.setLetterSpacing(-0.03f);
        lockTime.setShadowLayer(dp(24), 0f, dp(6), 0x66000000);
        LinearLayout.LayoutParams timeLp = new LinearLayout.LayoutParams(MATCH, WRAP);
        timeLp.topMargin = dp(6);
        lockContent.addView(lockTime, timeLp);

        View spacer = new View(this);
        lockContent.addView(spacer, new LinearLayout.LayoutParams(MATCH, 0, 1f));

        // boutons ronds : torche + appareil photo (fonctions reelles)
        LinearLayout quickRow = new LinearLayout(this);
        quickRow.setOrientation(LinearLayout.HORIZONTAL);
        quickRow.setGravity(Gravity.CENTER);
        lockContent.addView(quickRow, new LinearLayout.LayoutParams(MATCH, WRAP));

        View torchBtn = roundGlassButton(R.drawable.ic_flashlight, v -> toggleTorch());
        quickRow.addView(torchBtn, new LinearLayout.LayoutParams(dp(54), dp(54)));

        View spacer2 = new View(this);
        quickRow.addView(spacer2, new LinearLayout.LayoutParams(0, 1, 1f));

        View camBtn = roundGlassButton(R.drawable.ic_camera, v -> launch(new Intent(
                "android.media.action.STILL_IMAGE_CAMERA")));
        quickRow.addView(camBtn, new LinearLayout.LayoutParams(dp(54), dp(54)));

        // pastille de deverrouillage
        FrameLayout unlock = glassBox(26f, 0x33FFFFFF, BLUR_SOFT);
        unlock.setPadding(dp(26), dp(12), dp(26), dp(12));
        LinearLayout unlockRow = new LinearLayout(this);
        unlockRow.setOrientation(LinearLayout.HORIZONTAL);
        unlockRow.setGravity(Gravity.CENTER);
        unlock.addView(unlockRow, new FrameLayout.LayoutParams(WRAP, WRAP));
        unlockRow.addView(icon(R.drawable.ic_chevron_up, 15));
        TextView unlockText = text("Glisser pour ouvrir", 13f, C_TEXT, TF_MED, Typeface.NORMAL);
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(WRAP, WRAP);
        ulp.leftMargin = dp(8);
        unlockRow.addView(unlockText, ulp);
        LinearLayout.LayoutParams unlockLp = new LinearLayout.LayoutParams(WRAP, WRAP);
        unlockLp.gravity = Gravity.CENTER_HORIZONTAL;
        unlockLp.topMargin = dp(22);
        lockContent.addView(unlock, unlockLp);
        unlock.setClickable(true);
        unlock.setOnClickListener(v -> hideLock(true));

        attachLockGestures(layer);
        return layer;
    }

    private void attachLockGestures(View layer) {
        layer.setOnTouchListener(new View.OnTouchListener() {
            private float downY = 0f;
            private VelocityTracker vt;

            @Override
            public boolean onTouch(View v, MotionEvent ev) {
                switch (ev.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        downY = ev.getY();
                        if (vt == null) {
                            vt = VelocityTracker.obtain();
                        }
                        vt.clear();
                        vt.addMovement(ev);
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        if (vt != null) {
                            vt.addMovement(ev);
                        }
                        float dy = ev.getY() - downY;
                        if (dy < 0f) {
                            lockContent.setTranslationY(dy);
                            lockContent.setAlpha(1f + dy / (getWindowHeightPx() * 0.7f));
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        float d = ev.getY() - downY;
                        float vel = 0f;
                        if (vt != null) {
                            vt.computeCurrentVelocity(1000);
                            vel = vt.getYVelocity();
                            vt.recycle();
                            vt = null;
                        }
                        if (d < -dp(120) || vel < -900f) {
                            hideLock(true);
                        } else {
                            lockContent.animate().translationY(0f).alpha(1f)
                                    .setDuration(420).setInterpolator(Easing.SPRING).start();
                        }
                        return true;
                    default:
                        return true;
                }
            }
        });
    }

    private void showLock() {
        closeOverlaysImmediate();
        updateClocks();
        lockLayer.setVisibility(View.VISIBLE);
        lockLayer.setAlpha(0f);
        lockLayer.animate().alpha(1f).setDuration(220).start();
        lockContent.setTranslationY(0f);
        lockContent.setAlpha(1f);
        Easing.appearFrom(lockTime, -dp(16));
        lockAurora.startBreathing();
    }

    private void hideLock(boolean animated) {
        if (lockLayer.getVisibility() != View.VISIBLE) {
            return;
        }
        lockAurora.stopBreathing();
        if (!animated) {
            lockLayer.setVisibility(View.GONE);
            lockContent.setTranslationY(0f);
            lockContent.setAlpha(1f);
            return;
        }
        lockContent.animate().translationY(-getWindowHeightPx() * 0.6f).alpha(0f)
                .setDuration(340).setInterpolator(Easing.IOS)
                .withEndAction(() -> {
                    lockLayer.setVisibility(View.GONE);
                    lockContent.setTranslationY(0f);
                    lockContent.setAlpha(1f);
                }).start();
    }

    // ==================================================================
    // INTERACTIONS GLOBALES : gestes, ouvertures/fermetures
    // ==================================================================
    private final class HomeSurface extends FrameLayout {
        private static final int UNDECIDED = 0;
        private static final int VERTICAL = 1;
        private static final int DELEGATED = 2;

        private float downX;
        private float downY;
        private int state = UNDECIDED;
        private boolean pullDown;
        private float startProgress;
        private VelocityTracker tracker;
        private final int slop;

        HomeSurface(Context context) {
            super(context);
            slop = ViewConfiguration.get(context).getScaledTouchSlop();
            setClipChildren(false);
        }

        @Override
        public boolean dispatchTouchEvent(MotionEvent ev) {
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = ev.getX();
                    downY = ev.getY();
                    state = UNDECIDED;
                    if (tracker == null) {
                        tracker = VelocityTracker.obtain();
                    }
                    tracker.clear();
                    tracker.addMovement(ev);
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (tracker != null) {
                        tracker.addMovement(ev);
                    }
                    if (state == UNDECIDED) {
                        float dx = ev.getX() - downX;
                        float dy = ev.getY() - downY;
                        if (Math.abs(dy) > slop * 1.4f && Math.abs(dy) > Math.abs(dx) * 1.2f) {
                            state = VERTICAL;
                            pullDown = dy > 0f;
                            startProgress = pullDown ? ccProgress : libProgress;
                            // annule le geste en cours des enfants (clic, pagination)
                            MotionEvent cancel = MotionEvent.obtain(ev);
                            cancel.setAction(MotionEvent.ACTION_CANCEL);
                            super.dispatchTouchEvent(cancel);
                            cancel.recycle();
                        }
                    }
                    if (state == VERTICAL) {
                        float dy = ev.getY() - downY;
                        float span = pullDown ? dp(420) : dp(340);
                        float p = startProgress + (pullDown ? dy : -dy) / span;
                        applyGesture(pullDown, Math.max(0f, Math.min(1.15f, p)));
                        return true;
                    }
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    float vy = 0f;
                    if (tracker != null) {
                        tracker.addMovement(ev);
                        tracker.computeCurrentVelocity(1000);
                        vy = tracker.getYVelocity();
                        tracker.recycle();
                        tracker = null;
                    }
                    if (state == VERTICAL) {
                        float dy = ev.getY() - downY;
                        float span = pullDown ? dp(420) : dp(340);
                        float p = startProgress + (pullDown ? dy : -dy) / span;
                        boolean open;
                        if (pullDown) {
                            open = p > 0.34f || vy > 900f;
                        } else {
                            open = p > 0.28f || vy < -820f;
                        }
                        if (pullDown) {
                            animateControl(open);
                        } else {
                            animateLibrary(open);
                        }
                        state = DELEGATED;
                        return true;
                    }
                    break;
                default:
                    if (tracker != null) {
                        tracker.addMovement(ev);
                    }
                    break;
            }
            return super.dispatchTouchEvent(ev);
        }
    }

    private void applyGesture(boolean down, float p) {
        if (down) {
            applyControlProgress(p);
        } else {
            applyLibraryProgress(p);
        }
    }

    private void applyControlProgress(float p) {
        ccProgress = Math.max(0f, Math.min(1f, p));
        ccLayer.setVisibility(ccProgress > 0.001f ? View.VISIBLE : View.GONE);
        ccScrim.setAlpha(ccProgress * 0.55f);
        float h = ccPanel.getHeight() > 0 ? ccPanel.getHeight() : dp(680);
        ccPanel.setTranslationY(-h + ccProgress * h);
        ccPanel.setAlpha(0.15f + 0.85f * ccProgress);
        setBackdropsActive(ccBackdrops, ccProgress > 0.995f);
    }

    private void applyLibraryProgress(float p) {
        libProgress = Math.max(0f, Math.min(1f, p));
        libraryLayer.setVisibility(libProgress > 0.001f ? View.VISIBLE : View.GONE);
        float h = getWindowHeightPx();
        libraryContent.setTranslationY((1f - libProgress) * h * 0.22f);
        libraryContent.setAlpha(libProgress);
        libraryLayer.setAlpha(Math.min(1f, libProgress * 1.4f));
        setBackdropsActive(libraryBackdrops, libProgress > 0.995f);
    }

    private void animateControl(boolean open) {
        animateOverlay(open, ccProgress, this::applyControlProgress, () -> {
            if (open) {
                refreshToggleStates();
            }
        });
    }

    private void animateLibrary(boolean open) {
        if (open) {
            hideKeyboard();
        }
        animateOverlay(open, libProgress, this::applyLibraryProgress, () -> {
            // rien : applyXxxProgress gere la visibilite finale
        });
    }

    private void animateOverlay(boolean open, float from, ProgressSink sink, Runnable done) {
        ValueAnimator a = ValueAnimator.ofFloat(from, open ? 1f : 0f);
        a.setDuration(open ? 460L : 320L);
        a.setInterpolator(open ? Easing.SPRING_SOFT : (TimeInterpolator) Easing.OUT);
        a.addUpdateListener(anim -> sink.set((float) anim.getAnimatedValue()));
        a.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                sink.set(open ? 1f : 0f);
                if (done != null) {
                    done.run();
                }
            }
        });
        a.start();
    }

    private interface ProgressSink {
        void set(float p);
    }

    private void closeOverlaysImmediate() {
        ccProgress = 0f;
        libProgress = 0f;
        spotProgress = 0f;
        notifProgress = 0f;
        islandExpanded = false;
        if (ccLayer != null) {
            ccLayer.setVisibility(View.GONE);
            ccPanel.setTranslationY(0f);
            ccScrim.setAlpha(0f);
        }
        if (libraryLayer != null) {
            libraryLayer.setVisibility(View.GONE);
            libraryContent.setTranslationY(0f);
            libraryContent.setAlpha(1f);
        }
        if (spotlightLayer != null) {
            spotlightLayer.setVisibility(View.GONE);
            spotlightContent.setAlpha(1f);
            spotlightContent.setTranslationY(0f);
        }
        if (notifLayer != null) {
            notifLayer.setVisibility(View.GONE);
            notifContent.setAlpha(1f);
            notifContent.setTranslationY(0f);
        }
        hideKeyboard();
        hideSpotlightKeyboard();
    }

    private void hideKeyboard() {
        if (librarySearch == null) {
            return;
        }
        android.view.inputmethod.InputMethodManager imm =
                (android.view.inputmethod.InputMethodManager)
                        getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(librarySearch.getWindowToken(), 0);
        }
        librarySearch.clearFocus();
    }

    // ==================================================================
    // APPLICATIONS
    // ==================================================================
    private static final class AppEntry {
        final String label;
        final String pkg;
        final Drawable icon;
        final Intent intent;

        AppEntry(String label, String pkg, Drawable icon, Intent intent) {
            this.label = label;
            this.pkg = pkg;
            this.icon = icon;
            this.intent = intent;
        }
    }

    private void loadApps() {
        new Thread(() -> {
            // ATTENTION : une exception non rattrapee dans ce thread tue tout
            // le process. Sur une custom ROM, une app cassee peut faire lever
            // Resources$NotFoundException a loadLabel()/loadIcon() : chaque
            // entree est donc isolee, et le thread entier est protege.
            List<AppEntry> list = new ArrayList<>();
            try {
                PackageManager pm = getPackageManager();
                Intent main = new Intent(Intent.ACTION_MAIN)
                        .addCategory(Intent.CATEGORY_LAUNCHER);
                List<ResolveInfo> infos = pm.queryIntentActivities(main, 0);
                String self = getPackageName();
                for (ResolveInfo info : infos) {
                    try {
                        if (info.activityInfo == null
                                || self.equals(info.activityInfo.packageName)) {
                            continue;
                        }
                        String label = null;
                        try {
                            CharSequence cs = info.loadLabel(pm);
                            label = cs == null ? null : cs.toString().trim();
                        } catch (Throwable ignored) {
                            // libelle illisible : on prend le nom du paquet
                        }
                        if (label == null || label.isEmpty()) {
                            label = info.activityInfo.packageName;
                        }
                        Drawable icon = null;
                        try {
                            icon = info.loadIcon(pm);
                        } catch (Throwable ignored) {
                            // icone illisible : on affichera une initiale
                        }
                        ComponentName cn = new ComponentName(
                                info.activityInfo.packageName, info.activityInfo.name);
                        Intent launch = new Intent(Intent.ACTION_MAIN)
                                .addCategory(Intent.CATEGORY_LAUNCHER)
                                .setComponent(cn)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                                        | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
                        list.add(new AppEntry(label, info.activityInfo.packageName, icon, launch));
                    } catch (Throwable ignored) {
                        // une app problematique ne doit pas casser la liste
                    }
                }
                Collections.sort(list, (a, b) -> a.label.compareToIgnoreCase(b.label));
            } catch (Throwable t) {
                android.util.Log.e("Luminara", "chargement des applications", t);
                CrashGuard.save(getApplicationContext(), t);
            }

            final List<AppEntry> result = list;
            ui.post(() -> {
                try {
                    allApps.clear();
                    allApps.addAll(result);
                    buildHomePages();
                    buildLibraryPages(libraryEntries(), true);
                } catch (Throwable t) {
                    android.util.Log.e("Luminara", "construction de la grille", t);
                    CrashGuard.save(MainActivity.this, t);
                }
            });
        }, "luminara-apps").start();
    }

    private void buildHomePages() {
        homePagerTrack.removeAllViews();
        // apps systeme Luminara epinglees en tete, puis apps installees
        List<AppEntry> combined = new ArrayList<>();
        combined.addAll(pinnedApps());
        combined.addAll(allApps);
        int per = GRID_COLS * GRID_ROWS;
        pageCount = Math.max(1, (combined.size() + per - 1) / per);
        for (int p = 0; p < pageCount; p++) {
            LinearLayout page = new LinearLayout(this);
            page.setOrientation(LinearLayout.VERTICAL);
            for (int r = 0; r < GRID_ROWS; r++) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setClipChildren(false);
                for (int c = 0; c < GRID_COLS; c++) {
                    int idx = p * per + r * GRID_COLS + c;
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, WRAP, 1f);
                    if (idx < combined.size()) {
                        row.addView(appCell(combined.get(idx), 54), lp);
                    } else {
                        row.addView(new View(this), lp);
                    }
                }
                page.addView(row, new LinearLayout.LayoutParams(MATCH, WRAP));
            }
            homePagerTrack.addView(page, new LinearLayout.LayoutParams(widthPx(), MATCH));
        }
        homePager.setPageCount(pageCount);
        buildIndicatorDots(indicators, pageCount, 0);

        // apparition en cascade de la premiere page (facon verre dépoli)
        if (homePagerTrack.getChildCount() > 0) {
            View firstPage = homePagerTrack.getChildAt(0);
            if (firstPage instanceof ViewGroup) {
                int index = 0;
                ViewGroup pageGroup = (ViewGroup) firstPage;
                for (int r = 0; r < pageGroup.getChildCount(); r++) {
                    View row = pageGroup.getChildAt(r);
                    if (!(row instanceof ViewGroup)) {
                        continue;
                    }
                    ViewGroup rowGroup = (ViewGroup) row;
                    for (int c = 0; c < rowGroup.getChildCount(); c++) {
                        View cell = rowGroup.getChildAt(c);
                        // les cases vides sont de simples View sans enfant
                        if (cell instanceof ViewGroup
                                && ((ViewGroup) cell).getChildCount() > 0) {
                            reveal(cell, index);
                        }
                        index++;
                    }
                }
            }
        }
    }

    /** Petite entree en cascade : fondu + glissement, ressort amorti. */
    private void reveal(View v, int index) {
        v.setAlpha(0f);
        v.setTranslationY(dp(16));
        v.animate().alpha(1f).translationY(0f)
                .setStartDelay(index * 16L)
                .setDuration(420L)
                .setInterpolator(Easing.SPRING_SOFT)
                .start();
    }

    private View appCell(final AppEntry entry, int iconDp) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        cell.setPadding(0, dp(6), 0, dp(6));

        View icon = iconTile(entry, iconDp);
        LinearLayout.LayoutParams ic = new LinearLayout.LayoutParams(dp(iconDp), dp(iconDp));
        cell.addView(icon, ic);

        TextView label = text(entry.label, 11f, C_TEXT, TF_MED, Typeface.NORMAL);
        label.setGravity(Gravity.CENTER);
        label.setMaxLines(1);
        label.setEllipsize(TextUtils.TruncateAt.END);
        label.setShadowLayer(dp(6), 0f, dp(1), 0x99000000);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(MATCH, WRAP);
        llp.topMargin = dp(6);
        cell.addView(label, llp);

        attachPress(cell, () -> launch(entry));
        cell.setOnLongClickListener(v -> {
            Easing.release(cell);
            showAppMenu(entry);
            return true;
        });
        return cell;
    }

    /** Icône avec masque continu (squircle) natif via un Outline. */
    private View iconTile(final AppEntry entry, int sizeDp) {
        FrameLayout wrap = new FrameLayout(this);
        wrap.setClipToOutline(true);
        wrap.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline outline) {
                float r = Math.min(v.getWidth(), v.getHeight()) * 0.235f;
                outline.setRoundRect(0, 0, v.getWidth(), v.getHeight(), r);
            }
        });

        if (entry.icon != null) {
            ImageView iv = new ImageView(this);
            iv.setImageDrawable(entry.icon);
            iv.setScaleType(ImageView.ScaleType.FIT_XY);
            wrap.addView(iv, new FrameLayout.LayoutParams(MATCH, MATCH));
        } else {
            TextView letter = text(entry.label.substring(0, 1).toUpperCase(Locale.FRENCH),
                    22f, C_TEXT, TF_MED, Typeface.BOLD);
            letter.setGravity(Gravity.CENTER);
            letter.setBackground(roundRect(0x33FFFFFF, dp(16), 0x33FFFFFF));
            wrap.addView(letter, new FrameLayout.LayoutParams(MATCH, MATCH));
        }
        // leger reflet superieur pour l'effet "verre" des icônes
        View sheen = new View(this);
        sheen.setBackground(sheenDrawable());
        wrap.addView(sheen, new FrameLayout.LayoutParams(MATCH, MATCH));
        return wrap;
    }

    private void attachPress(final View v, final Runnable action) {
        v.setOnTouchListener((view, ev) -> {
            int a = ev.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                Easing.press(view);
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                Easing.release(view);
            }
            return false;
        });
        v.setClickable(true);
        v.setOnClickListener(view -> action.run());
    }

    private void attachPressScale(final View v) {
        v.setOnTouchListener((view, ev) -> {
            int a = ev.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                Easing.press(view);
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                Easing.release(view);
            }
            return false;
        });
    }

    private void launch(AppEntry entry) {
        launch(entry.intent);
    }

    private void launch(Intent intent) {
        closeOverlaysImmediate();
        playHomeExit();
        try {
            // makeCustomAnimation reste honore sur toutes les versions d'Android
            // (contrairement a overrideActivityTransition, qui ne peut etre
            // impose qu'a sa propre activite) : zoom + fondu facon verre dépoli.
            Bundle opts = ActivityOptions
                    .makeCustomAnimation(this, R.anim.luminara_open_enter, R.anim.luminara_open_exit)
                    .toBundle();
            startActivity(intent, opts);
        } catch (ActivityNotFoundException | SecurityException e) {
            playHomeEnter();
            toast("Action indisponible sur cette ROM");
        }
    }

    // ------------------------------------------------------------------
    // ANIMATION D'OUVERTURE / FERMETURE D'APP (cote accueil)
    // ------------------------------------------------------------------
    /**
     * L'accueil recule (echelle 0.94 + fondu) pendant que l'application
     * s'ouvre : le mouvement est dessine par notre fenetre, il ne depend donc
     * ni du theme de l'app lancee ni des transitions du shell.
     */
    private void playHomeExit() {
        launchedFromHome = true;
        if (homeContent == null) {
            return;
        }
        homeContent.animate().cancel();
        homeContent.animate()
                .scaleX(0.96f).scaleY(0.96f)
                .alpha(0.45f)
                .setDuration(240L)
                .setInterpolator(Easing.IOS)
                .start();
    }

    /** Retour a l'accueil : ressort amorti (le mouvement inverse, facon verre dépoli). */
    private void playHomeEnter() {
        if (homeContent == null) {
            return;
        }
        homeContent.animate().cancel();
        homeContent.animate()
                .scaleX(1f).scaleY(1f)
                .alpha(1f)
                .setDuration(440L)
                .setInterpolator(Easing.SPRING)
                .start();
    }

    private void launchMusic() {
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setType("audio/*");
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        launch(Intent.createChooser(i, "Ouvrir la musique"));
    }

    private AppEntry resolve(Intent probe, String fallbackLabel, int fallbackIcon, int tint) {
        try {
            ResolveInfo ri = getPackageManager().resolveActivity(probe, 0);
            if (ri != null && ri.activityInfo != null) {
                Intent intent = new Intent(probe)
                        .setComponent(new ComponentName(ri.activityInfo.packageName,
                                ri.activityInfo.name))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                                | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
                return new AppEntry(fallbackLabel, ri.activityInfo.packageName,
                        ri.loadIcon(getPackageManager()), intent);
            }
        } catch (Exception ignored) {
            // on retombe sur l'icone vectorielle
        }
        Drawable fallback = vectorTile(fallbackIcon, tint);
        return new AppEntry(fallbackLabel, "", fallback, probe);
    }

    // ------------------------------------------------------------------
    // menu contextuel d'app (appui long, facon verre dépoli)
    // ------------------------------------------------------------------
    private void showAppMenu(final AppEntry entry) {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        FrameLayout content = new FrameLayout(this);

        View scrim = new View(this);
        scrim.setBackgroundColor(0xB3000000);
        scrim.setOnClickListener(v -> dialog.dismiss());
        content.addView(scrim, new FrameLayout.LayoutParams(MATCH, MATCH));

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(MATCH, WRAP);
        clp.gravity = Gravity.BOTTOM;
        clp.setMargins(dp(12), 0, dp(12), dp(12) + insetBottom);
        content.addView(column, clp);

        FrameLayout sheet = glassBox(34f, C_DARK_SHEET, BLUR_PANEL);
        sheet.setPadding(dp(16), dp(16), dp(16), dp(12));
        column.addView(sheet, new LinearLayout.LayoutParams(MATCH, WRAP));

        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        sheet.addView(inner, new FrameLayout.LayoutParams(MATCH, WRAP));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        inner.addView(head, new LinearLayout.LayoutParams(MATCH, WRAP));
        View icon = iconTile(entry, 46);
        head.addView(icon, new LinearLayout.LayoutParams(dp(46), dp(46)));
        LinearLayout headText = new LinearLayout(this);
        headText.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams htp = new LinearLayout.LayoutParams(0, WRAP, 1f);
        htp.leftMargin = dp(14);
        head.addView(headText, htp);
        headText.addView(text(entry.label, 16f, C_TEXT, TF_MED, Typeface.BOLD));
        headText.addView(text(entry.pkg.isEmpty() ? "application" : entry.pkg,
                11f, C_SUB, TF_REG, Typeface.NORMAL));

        inner.addView(sheetRow(R.drawable.ic_sun, "Infos de l'application", () -> {
            if (!entry.pkg.isEmpty()) {
                launch(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + entry.pkg)));
            }
            dialog.dismiss();
        }));
        inner.addView(sheetRow(R.drawable.ic_close, "Désinstaller", () -> {
            if (!entry.pkg.isEmpty()) {
                launch(new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + entry.pkg)));
            }
            dialog.dismiss();
        }));

        FrameLayout cancel = glassBox(30f, C_DARK_SHEET, BLUR_PANEL);
        LinearLayout.LayoutParams cancelLp = new LinearLayout.LayoutParams(MATCH, WRAP);
        cancelLp.topMargin = dp(8);
        column.addView(cancel, cancelLp);
        TextView cancelText = text("Annuler", 15f, C_TEXT, TF_MED, Typeface.BOLD);
        cancelText.setGravity(Gravity.CENTER);
        cancelText.setPadding(0, dp(16), 0, dp(16));
        cancel.addView(cancelText, new FrameLayout.LayoutParams(MATCH, WRAP));
        cancel.setClickable(true);
        cancel.setOnClickListener(v -> dialog.dismiss());

        dialog.setContentView(content);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawableResource(android.R.color.transparent);
            w.setLayout(MATCH, MATCH);
        }
        dialog.show();
        Easing.appearFrom(column, dp(60));
    }

    private View sheetRow(int iconRes, String label, Runnable action) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(14), 0, dp(14));
        row.addView(icon(iconRes, 18));
        TextView t = text(label, 15f, C_TEXT, TF_REG, Typeface.NORMAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, WRAP, 1f);
        lp.leftMargin = dp(14);
        row.addView(t, lp);
        row.setClickable(true);
        row.setOnClickListener(v -> action.run());
        return row;
    }

    // ==================================================================
    // OUTILS MATERIELS
    // ==================================================================
    private void toggleTorch() {
        if (cameraManager == null) {
            toast("Torche indisponible");
            return;
        }
        try {
            String flash = null;
            for (String id : cameraManager.getCameraIdList()) {
                Boolean has = cameraManager.getCameraCharacteristics(id)
                        .get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                if (Boolean.TRUE.equals(has)) {
                    flash = id;
                    break;
                }
            }
            if (flash == null) {
                toast("Aucun flash détecté");
                return;
            }
            torchOn = !torchOn;
            cameraManager.setTorchMode(flash, torchOn);
            refreshToggleStates();
        } catch (CameraAccessException e) {
            torchOn = false;
            toast("Torche occupée par une autre app");
        }
    }

    private void toggleRotation() {
        if (!Settings.System.canWrite(this)) {
            requestWriteSettings();
            return;
        }
        try {
            int cur = Settings.System.getInt(getContentResolver(),
                    Settings.System.ACCELEROMETER_ROTATION, 0);
            Settings.System.putInt(getContentResolver(),
                    Settings.System.ACCELEROMETER_ROTATION, cur == 1 ? 0 : 1);
        } catch (Exception ignored) {
        }
        refreshToggleStates();
    }

    private void requestWriteSettings() {
        toast("Autoriser la modification des réglages système");
        try {
            startActivity(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    Uri.parse("package:" + getPackageName())));
        } catch (Exception ignored) {
        }
    }

    private void openPanel(String panel, String fallback) {
        try {
            startActivity(new Intent(panel).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return;
        } catch (Exception ignored) {
        }
        launch(new Intent(fallback));
    }

    // ==================================================================
    // HORLOGE / BATTERIE
    // ==================================================================
    private void updateClocks() {
        try {
            updateClocksUnsafe();
        } catch (Throwable t) {
            android.util.Log.e("Luminara", "horloge", t);
        }
    }

    private void updateClocksUnsafe() {
        Date now = new Date();
        String hhmm = new SimpleDateFormat("HH:mm", Locale.FRENCH).format(now);
        String dayName = new SimpleDateFormat("EEEE", Locale.FRENCH).format(now);
        String dateLong = new SimpleDateFormat("d MMMM", Locale.FRENCH).format(now);
        String dateFull = new SimpleDateFormat("EEEE d MMMM", Locale.FRENCH).format(now);

        View t = findTagged(statusRow, "status-time");
        if (t instanceof TextView) {
            ((TextView) t).setText(hhmm);
        }
        if (widgetDay != null) {
            widgetDay.setText(dayName);
        }
        if (widgetDate != null) {
            widgetDate.setText(dateLong);
        }
        if (lockTime != null) {
            lockTime.setText(hhmm);
        }
        if (lockDate != null) {
            lockDate.setText(dateFull);
        }
        updateIslandText();
    }

    private void updateBattery(Intent intent) {
        if (intent == null) {
            return;
        }
        int level = intent.getIntExtra("level", -1);
        int scale = intent.getIntExtra("scale", 100);
        int status = intent.getIntExtra("status", 0);
        if (level < 0 || scale <= 0) {
            return;
        }
        int pct = Math.round(level * 100f / scale);
        boolean charging = status == 2 || status == 5;
        String txt = pct + " %" + (charging ? " ⚡" : "");
        if (statusBattery != null) {
            statusBattery.setText(txt);
        }
        if (widgetBattery != null) {
            widgetBattery.setText("🔋 " + txt);
        }
        if (lockBattery != null) {
            lockBattery.setText("Batterie " + txt);
        }
        if (statusBatteryIcon != null) {
            statusBatteryIcon.setColorFilter(pct <= 15 ? C_RED : C_TEXT);
        }
    }

    // ==================================================================
    // PAGINATION (personnalisee, ressort natif)
    // ==================================================================
    private void buildIndicatorDots(LinearLayout container, int count, int active) {
        if (container == null) {
            return;
        }
        container.removeAllViews();
        for (int i = 0; i < count; i++) {
            View dot = new View(this);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(i == active ? C_TEXT : 0x66FFFFFF);
            dot.setBackground(g);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(6), dp(6));
            lp.setMargins(dp(4), 0, dp(4), 0);
            container.addView(dot, lp);
        }
    }

    private void highlightDots(LinearLayout container, float pageFloat) {
        if (container == null) {
            return;
        }
        int n = container.getChildCount();
        if (n == 0) {
            return;
        }
        for (int i = 0; i < n; i++) {
            View dot = container.getChildAt(i);
            float dist = Math.abs(i - pageFloat);
            float a = Math.max(0f, 1f - dist);
            int alpha = 0x66 + Math.round((0xFF - 0x66) * a);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor((alpha << 24) | 0x00FFFFFF);
            dot.setBackground(g);
        }
    }

    private void updateIndicators(float offsetPx) {
        highlightDots(indicators, offsetPx / Math.max(1f, widthPx()));
    }

    /** Conteneur de pages horizontal : glissement + projection de vitesse. */
    private static final class Pager extends FrameLayout {

        interface Listener {
            void onPageChanged(int page, float offsetPx);
        }

        private final int slop;
        private final int fling;
        private View track;
        private Listener listener;
        private int pageWidth = 1;
        private int pageCount = 1;
        private int currentPage = 0;

        private float downX;
        private float downY;
        private float startOffset;
        private boolean dragging;
        private VelocityTracker tracker;
        private ValueAnimator settleAnim;

        Pager(Context context) {
            super(context);
            slop = ViewConfiguration.get(context).getScaledTouchSlop();
            fling = (int) (ViewConfiguration.get(context).getScaledMinimumFlingVelocity() * 1.2f);
            setClipChildren(false);
            setClipToPadding(false);
        }

        void setTrack(View v) {
            track = v;
        }

        void setListener(Listener l) {
            listener = l;
        }

        void setPageCount(int count) {
            pageCount = Math.max(1, count);
            applyOffset(offset());
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            if (w > 0) {
                pageWidth = w;
            }
        }

        private float offset() {
            return track == null ? 0f : -track.getTranslationX();
        }

        private void applyOffset(float px) {
            if (track == null) {
                return;
            }
            float max = (pageCount - 1) * (float) pageWidth;
            float clamped;
            if (px < 0f) {
                clamped = px * 0.30f;                       // resistance elastique
            } else if (px > max) {
                clamped = max + (px - max) * 0.30f;
            } else {
                clamped = px;
            }
            track.setTranslationX(-clamped);
            currentPage = Math.round(clamped / pageWidth);
            if (listener != null) {
                listener.onPageChanged(currentPage, clamped);
            }
        }

        @Override
        public boolean onInterceptTouchEvent(MotionEvent ev) {
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = ev.getX();
                    downY = ev.getY();
                    startOffset = offset();
                    dragging = false;
                    if (tracker == null) {
                        tracker = VelocityTracker.obtain();
                    }
                    tracker.clear();
                    tracker.addMovement(ev);
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (tracker != null) {
                        tracker.addMovement(ev);
                    }
                    float dx = ev.getX() - downX;
                    float dy = ev.getY() - downY;
                    if (!dragging && Math.abs(dx) > slop && Math.abs(dx) > Math.abs(dy) * 1.25f) {
                        dragging = true;
                        return true;
                    }
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    dragging = false;
                    break;
                default:
                    break;
            }
            return dragging;
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = ev.getX();
                    startOffset = offset();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (tracker != null) {
                        tracker.addMovement(ev);
                    }
                    applyOffset(startOffset + (downX - ev.getX()));
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    float velocity = 0f;
                    if (tracker != null) {
                        tracker.addMovement(ev);
                        tracker.computeCurrentVelocity(1000);
                        velocity = tracker.getXVelocity();
                        tracker.recycle();
                        tracker = null;
                    }
                    // projection de la vitesse : inertie naturelle
                    float projected = offset() - velocity * 0.14f;
                    int target = Math.round(projected / pageWidth);
                    target = Math.max(0, Math.min(pageCount - 1, target));
                    settleTo(target);
                    return true;
                default:
                    return super.onTouchEvent(ev);
            }
        }

        private void settleTo(final int targetPage) {
            if (track == null) {
                return;
            }
            final float from = offset();
            final float to = targetPage * (float) pageWidth;
            if (Math.abs(to - from) < 1f) {
                applyOffset(to);
                return;
            }
            if (settleAnim != null) {
                settleAnim.cancel();
            }
            ValueAnimator anim = ValueAnimator.ofFloat(from, to);
            anim.setDuration(420L);
            anim.setInterpolator(Easing.SPRING_SOFT);
            anim.addUpdateListener(a -> applyOffset((float) a.getAnimatedValue()));
            settleAnim = anim;
            anim.start();
        }
    }

    // ==================================================================
    // FABRIQUES DE VUES
    // ==================================================================
    private FrameLayout glassBox(float radiusDp, int tint, float blurDp) {
        FrameLayout frame = new FrameLayout(this);
        if (blurDp > 0f && wallpaper != null && !safeMode) {
            // verre depoli : la scene du fond, floutee par le GPU, sous la teinte
            frame.addView(new BackdropView(this, wallpaper, dp(blurDp), dp(radiusDp)),
                    new FrameLayout.LayoutParams(MATCH, MATCH));
        }
        GlassView glass = new GlassView(this);
        glass.radius(radiusDp).tint(tint);
        frame.addView(glass, new FrameLayout.LayoutParams(MATCH, MATCH));
        frame.setClipChildren(false);
        return frame;
    }

    private void collectBackdrops(View root, List<BackdropView> out) {
        if (root instanceof BackdropView) {
            out.add((BackdropView) root);
        }
        if (root instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) root;
            for (int i = 0; i < group.getChildCount(); i++) {
                collectBackdrops(group.getChildAt(i), out);
            }
        }
    }

    /** Un flou par frame coute cher : suspendu pendant les transitions. */
    private void setBackdropsActive(List<BackdropView> list, boolean active) {
        for (int i = 0; i < list.size(); i++) {
            list.get(i).setBlurActive(active);
        }
    }

    private TextView text(String value, float sizeSp, int color, Typeface tf, int style) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        t.setTextColor(color);
        t.setTypeface(tf, style);
        t.setIncludeFontPadding(false);
        return t;
    }

    private ImageView icon(int res, int sizeDp) {
        ImageView iv = new ImageView(this);
        iv.setImageResource(res);
        iv.setColorFilter(C_TEXT);
        int px = dp(sizeDp);
        iv.setLayoutParams(new LinearLayout.LayoutParams(px, px));
        return iv;
    }

    private LinearLayout.LayoutParams glyphLp(int sizeDp, int marginStartDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp));
        lp.leftMargin = dp(marginStartDp);
        return lp;
    }

    private LinearLayout.LayoutParams topMargin(int dpValue) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH, WRAP);
        lp.topMargin = dp(dpValue);
        return lp;
    }

    private View roundGlassButton(int iconRes, View.OnClickListener click) {
        FrameLayout f = glassBox(27f, 0x26FFFFFF, BLUR_SOFT);
        ImageView iv = icon(iconRes, 20);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(dp(20), dp(20));
        lp.gravity = Gravity.CENTER;
        f.addView(iv, lp);
        f.setClickable(true);
        f.setOnClickListener(click);
        attachPressScale(f);
        return f;
    }

    private GradientDrawable roundRect(int fill, int radiusPx, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setColor(fill);
        g.setCornerRadius(radiusPx);
        if (stroke != 0) {
            g.setStroke(Math.max(1, dp(0.8f)), stroke);
        }
        return g;
    }

    private GradientDrawable oval(int fill) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(fill);
        return g;
    }

    private GradientDrawable dimGradient() {
        return new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x66000000, 0x22000000, 0x99000000});
    }

    /** Reflet superieur des icônes (voile tres clair, non intrusif). */
    private GradientDrawable sheenDrawable() {
        return new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x1FFFFFFF, 0x00FFFFFF});
    }

    /** Tuile vectorielle de secours si une app systeme n'est pas resolvable. */
    private Drawable vectorTile(int res, int tint) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{tint, 0xFF2A1B5E});
        g.setCornerRadius(dp(16));
        Drawable d = getDrawable(res);
        if (d == null) {
            return g;
        }
        d = d.mutate();
        d.setTint(Color.WHITE);
        android.graphics.drawable.LayerDrawable layers = new android.graphics.drawable.LayerDrawable(
                new Drawable[]{g, d});
        layers.setLayerInset(1, dp(14), dp(14), dp(14), dp(14));
        return layers;
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private int widthPx() {
        return getResources().getDisplayMetrics().widthPixels;
    }

    private int getWindowHeightPx() {
        return getResources().getDisplayMetrics().heightPixels;
    }
}
