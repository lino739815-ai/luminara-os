package org.luminara.launcher;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.util.ArrayList;
import java.util.List;

/**
 * Ecouteur de notifications Luminara (optionnel, a activer dans les
 * parametres systeme). Stocke les dernieres notifications en memoire
 * pour le centre de notifications du launcher.
 */
public class LuminaraNotifications extends NotificationListenerService {

    public static final class Entry {
        public final String app;
        public final String title;
        public final String text;
        public final long time;

        Entry(String app, String title, String text, long time) {
            this.app = app;
            this.title = title;
            this.text = text;
            this.time = time;
        }
    }

    private static final List<Entry> RECENT = new ArrayList<>();

    public static List<Entry> recent() {
        synchronized (RECENT) {
            return new ArrayList<>(RECENT);
        }
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        try {
            String app = sbn.getPackageName();
            String title = "";
            String text = "";
            try {
                android.app.Notification n = sbn.getNotification();
                if (n.extras != null) {
                    CharSequence t = n.extras.getCharSequence(android.app.Notification.EXTRA_TITLE);
                    CharSequence x = n.extras.getCharSequence(android.app.Notification.EXTRA_TEXT);
                    if (t != null) title = t.toString();
                    if (x != null) text = x.toString();
                }
            } catch (Exception ignored) {}
            synchronized (RECENT) {
                RECENT.add(0, new Entry(app, title, text, System.currentTimeMillis()));
                while (RECENT.size() > 30) RECENT.remove(RECENT.size() - 1);
            }
        } catch (Exception ignored) {}
    }
}
