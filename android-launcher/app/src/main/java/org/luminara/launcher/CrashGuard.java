package org.luminara.launcher;

import android.content.Context;
import android.os.Build;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Filet de securite du launcher.
 *
 * Un launcher d'accueil qui plante est tres penalisant (il revient en boucle),
 * donc :
 *  - toute exception non rattrapee est ecrite dans un fichier lisible par
 *    l'application elle-meme (aucun ADB necessaire) ;
 *  - au demarrage suivant, le rapport est affiche a l'ecran, copiable et
 *    accompagné d'un bouton « mode sans echec ».
 */
final class CrashGuard {

    private static final String TAG = "Luminara";
    private static final String FILE_NAME = "luminara-crash.txt";
    private static final long RECENT_MS = 10 * 60 * 1000L;
    private static boolean installed = false;

    private CrashGuard() {
    }

    static void install(final Context appContext) {
        if (installed) {
            return;
        }
        installed = true;
        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            save(appContext, error);
            if (previous != null) {
                previous.uncaughtException(thread, error);
            }
        });
    }

    static File file(Context context) {
        File dir = context.getExternalFilesDir(null);
        if (dir == null) {
            dir = context.getFilesDir();
        }
        return new File(dir, FILE_NAME);
    }

    static void save(Context context, Throwable error) {
        try {
            StringWriter buffer = new StringWriter();
            PrintWriter out = new PrintWriter(buffer);
            buffer.write("Luminara Launcher — rapport de plantage\n");
            buffer.write(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.FRANCE)
                    .format(new Date()) + "\n");
            buffer.write("Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT
                    + "), " + Build.MANUFACTURER + " " + Build.MODEL + "\n");
            buffer.write("Build : " + Build.DISPLAY + "\n\n");
            error.printStackTrace(out);
            out.flush();
            Writer writer = new OutputStreamWriter(
                    new FileOutputStream(file(context)), StandardCharsets.UTF_8);
            try {
                writer.write(buffer.toString());
            } finally {
                writer.close();
            }
            Log.e(TAG, "rapport de plantage enregistre", error);
        } catch (Throwable ignored) {
            // si meme ca echoue, on ne peut rien faire de plus
        }
    }

    /** Rapport recent (moins de 10 min) : on l'affiche au demarrage. */
    static String readRecent(Context context) {
        try {
            File f = file(context);
            if (!f.exists()) {
                return null;
            }
            if (System.currentTimeMillis() - f.lastModified() > RECENT_MS) {
                f.delete();
                return null;
            }
            byte[] bytes = Files.readAllBytes(f.toPath());
            return new String(bytes, StandardCharsets.UTF_8);
        } catch (Throwable t) {
            return null;
        }
    }

    static void clear(Context context) {
        try {
            file(context).delete();
        } catch (Throwable ignored) {
            // rien
        }
    }
}
