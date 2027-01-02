# Luminara — Suite Android (launcher + 25 apps) pour Pixel 9 Pro

> Design **inspiré d'iOS 27**, 100 % original : toutes les icônes et tous les visuels sont dessinés en code (Canvas Android), aucun asset tiers.

Un **APK autonome** (`org.luminara.launcher`) qui contient le launcher **et** les apps système Luminara, en **design original** (verre dépoli, ressorts, squircles dessinés en code). Aucun asset tiers, aucune dépendance externe.

Cible : **Evolution X Android 16** (Pixel 9 Pro `caiman`) ou tout Android 12+.

**APK prêt à installer :** [luminara-launcher.apk v1.2.0](https://github.com/lino739815-ai/luminara-os/releases/download/launcher-v1.2.0/luminara-launcher.apk)

```
android-launcher/
├── app/src/main/java/org/luminara/launcher/
│   ├── MainActivity.java       Accueil, Library, Centre de contrôle, Island, Spotlight, Notifications
│   ├── LuminaraActivity.java   Base des apps (aurora, entête, ressorts)
│   ├── SettingsActivity.java   Réglages (listes groupées, sliders réels, À propos)
│   ├── BrowserActivity.java    Navigateur WebView (adresse, favoris, historique)
│   ├── MailActivity.java       Mail (webmail + compose via app système)
│   ├── RemindersActivity.java  Rappels (tâches cochées, persistées)
│   ├── JournalActivity.java    Journal (entrées datées + humeur)
│   ├── PodcastsActivity.java   Podcasts (épisodes MediaStore, lecture réelle)
│   ├── HomeActivity.java       Maison (pièces et appareils, démo)
│   ├── CompassActivity.java    Boussole (cap réel, cadran Canvas)
│   ├── TipsActivity.java       Astuces
│   ├── ShortcutsActivity.java  Raccourcis (torche, luminosité, volume…)
│   ├── TranslateActivity.java  Traduire (dictionnaire FR/EN hors-ligne)
│   ├── PhoneActivity.java      Téléphone (clavier, appel, récents, contacts)
│   ├── MessagesActivity.java   Messages (envoi SMS réel, conversations)
│   ├── PhotosActivity.java     Photos (MediaStore, visionneuse)
│   ├── ClockActivity.java      Horloge (monde, chrono, alarmes)
│   ├── CalculatorActivity.java Calculatrice
│   ├── NotesActivity.java      Notes (CRUD local)
│   ├── WeatherActivity.java    Météo (démo hors-ligne)
│   ├── MusicActivity.java      Musique (MediaStore, MediaPlayer)
│   ├── CameraActivity.java     Appareil photo (délègue au système)
│   ├── FilesActivity.java      Fichiers (exploration stockage)
│   ├── StoreActivity.java      Boutique (apps installées, Play Store)
│   ├── WalletActivity.java     Portefeuille (cartes démo locales)
│   ├── MapsActivity.java       Cartes (geo: / OpenStreetMap)
│   ├── HealthActivity.java     Santé (démo)
│   ├── AppIcons.java           Icônes squircle originales (Canvas, 25 variantes)
│   ├── Ui.java                 Helpers UI partagés
│   ├── GlassView.java          Verre dépoli (Canvas natif)
│   ├── AuroraWallpaper.java    Fond aurora dessiné à la volée
│   ├── BackdropView.java       Flou GPU (RenderEffect)
│   ├── Easing.java             Ressorts amortis + courbes système
│   └── LuminaraNotifications.java Écouteur de notifications (optionnel)
└── app/src/main/res/anim/      Animations de fenêtres natives (zoom + fondu)
```

---

## 1. Launcher

### Accueil
- Barre d'état interne (heure à gauche, réseau/Wi-Fi/batterie à droite), barre système masquée.
- **Dynamic Island** : pilule centrale noire, tap → expansion → Spotlight.
- Widget « Aujourd'hui » en verre (jour, date, lecture réelle) → tap = **Centre de notifications**.
- Grille **4×5 paginée** : 25 apps Luminara épinglées en tête (icônes `AppIcons`), puis toutes les apps installées (`queryIntentActivities`).
- Dock de verre : Téléphone, Messages, Navigateur, Appareil photo (apps Luminara).
- Appui long → menu (infos, désinstaller).

### App Library / Spotlight / Notifications / Centre de contrôle
- **Library** : glisser vers le haut, recherche, pagination.
- **Spotlight** : via l'île, recherche globale (apps Luminara + installées).
- **Notifications** : via le widget, liste des dernières notifications (si écouteur activé dans les réglages système).
- **Centre de contrôle** : glisser vers le bas, Wi-Fi/BT/avion/torche/rotation/focus, sliders luminosité/volume réels, torche réelle, boutons Réglages (Luminara) / Verrouiller / Fermer.
- **Verrouillage** : démo interne (horloge géante, widgets, torche, photo, glisser vers le haut).

## 2. Apps système (fonctions réelles sauf mention)

25 apps : Réglages, Téléphone, Messages, Photos, Horloge, Calculatrice, Notes, Rappels, Journal, Météo (démo), Musique, Podcasts, Appareil photo, Fichiers, Boutique, Portefeuille (démo), Cartes, Santé (démo), Maison (démo), Boussole, Navigateur, Mail, Raccourcis, Traduire, Astuces.

Détail par app dans le `README.md` racine.

## 3. Animations : 100 % natives

| Effet | Mécanisme |
|---|---|
| Ouverture/fermeture d'app | `windowAnimationStyle` + `ActivityOptions.makeCustomAnimation` (zoom 92→100 %, accueil 100→95 %) |
| Verre dépoli | `RenderEffect.createBlurEffect` sur `BackdropView` (GPU, API 31+) |
| Ressorts | `Easing.spring(t, ζ, ω)` via `ViewPropertyAnimator` (RenderThread, 120 Hz) |
| Gestes | suivi 1:1 + projection de vitesse (`VelocityTracker`) puis ressort |
| Retour | retour prédictif (`OnBackInvokedCallback`) |
| Squircles | `ViewOutlineProvider` + `Outline.setRoundRect` |

Deux couches pour l'ouverture d'app : système (custom animation) + accueil (recul 96 % + ressort, garanti car RenderNodes propres).

## 4. Compiler / installer

```bash
adb install -r luminara-launcher.apk
adb shell cmd package set-home-activity org.luminara.launcher/.MainActivity
```

CI : Actions → *Build Luminara Launcher* → artifact `luminara-launcher`. Tag `launcher-v*` → Release.

Local : JDK 17 + SDK 35, `./gradlew :app:assembleDebug` (aucune dépendance externe).

Autorisations : réglages système (luminosité/rotation), Bluetooth, téléphone/SMS/contacts/photos/audio/caméra/position/notifications selon les apps utilisées.

## 5. Diagnostic sans PC

- Plantages écrits dans `Android/data/org.luminara.launcher/files/luminara-crash.txt`, affichés au démarrage suivant (copier / mode sans échec / réessayer).
- Démarrage en étapes isolées : si une étape casse, le launcher s'ouvre quand même avec un bandeau indiquant l'étape.

```bash
adb logcat -b crash -d
adb logcat | grep -i luminara
```

## 6. Limites honnêtes (APK non privilégié)

| Limite | Pourquoi |
|---|---|
| Vrai écran de verrouillage système | vit dans `SystemUI` (Keyguard) |
| Vrai QS / volet notifications système | `SystemUI` |
| Wi-Fi/BT/avion en un tap | permissions signature (`WRITE_SECURE_SETTINGS`, etc.) → on ouvre le panneau système |
| Éteindre/redémarrer | permission `REBOOT` signature |
| Gestes « récents » système | Launcher3/QuickStep de la ROM |

Contourner = ROM compilée avec priv-app platform-signée + fork SystemUI (voir `docs/EVOLUTIONX-LUMINARA.md` §6).

## 7. Personnaliser

- `MainActivity` : `GRID_COLS/ROWS`, couleurs `C_*`, `BLUR_*`, `Easing.SPRING_*`.
- `AppIcons.forId()` : couleurs + glyphes des 25 apps.
- `AuroraWallpaper` : halos (couleurs, positions, respiration).
