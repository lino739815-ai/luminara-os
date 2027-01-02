# Luminara sur Evolution X (Android 16) — suite Android

> Design **inspiré d'iOS 27**, entièrement original (icônes et visuels dessinés en code).

> **Deux livrables.** (1) **APK** : launcher + 25 apps système, utilisable dès maintenant sur Evolution X. (2) **ROM Linux** : kernel + rootfs (voir `README.md` racine). Le présent doc couvre le livrable APK et son intégration ROM.

---

## 1. Pourquoi un APK suffit (et où sont les limites)

Un launcher répond à `Intent.CATEGORY_HOME` : il dessine l'accueil, la bibliothèque, Spotlight, notifications, centre de contrôle, et lance les apps. C'est l'expérience « écran d'accueil moderne » en APK, **avec les vraies animations du framework**.

Ce qu'un APK ne possède pas (système) :
- écran de verrouillage (Keyguard → `SystemUI`) ;
- QS / volet notifications système (`SystemUI`) ;
- gestes « récents » (QuickStep / Launcher3) ;
- bascules privilégiées (Wi-Fi/BT/avion en un tap, reboot).

Luminara assume ces limites : barre d'état interne, centre de contrôle et verrouillage de démo internes, délégation au système pour les panneaux et actions privilégiées.

## 2. Cible : Evolution X, Android 16

- Pixel 9 Pro (`caiman`), Evolution X A16. `minSdk 31`, `targetSdk 35`, AGP 8.7.3 / Gradle 8.9 (CI).
- Android 16 (API 36) : flou `RenderNode`, retour prédictif, insets edge-to-edge, `OnBackInvokedCallback`.
- Compatible LineageOS 23, PixelOS, AOSP : aucune dépendance surcouche.

## 3. Installation

```bash
adb install -r luminara-launcher.apk
adb shell cmd package set-home-activity org.luminara.launcher/.MainActivity
```
Choisir **Luminara** comme accueil (« Toujours ») au premier lancement.

## 4. Contenu de l'APK

Voir `android-launcher/README.md`. Résumé :

| Écran / App | Contenu |
|---|---|
| Accueil | barre d'état, Dynamic Island, widget Aujourd'hui, grille 4×5 (25 apps Luminara + installées), dock |
| App Library | glisser vers le haut, recherche, pagination |
| Spotlight | via l'île, recherche globale |
| Notifications | via le widget, dernières notifications (écouteur optionnel) |
| Centre de contrôle | glisser vers le bas, tuiles, sliders réels, torche réelle |
| Verrouillage | démo interne (horloge géante, widgets, torche, photo) |
| 25 apps | Réglages, Téléphone, Messages, Photos, Horloge, Calculatrice, Notes, Rappels, Journal, Météo, Musique, Podcasts, Appareil photo, Fichiers, Boutique, Portefeuille, Cartes, Santé, Maison, Boussole, Navigateur, Mail, Raccourcis, Traduire, Astuces |

## 5. Animations : natives

- **Ouverture/fermeture** : `ActivityOptions.makeCustomAnimation` + `windowAnimationStyle` (`res/anim/luminara_*.xml`, zoom 92→100 %, accueil 100→95 %) + recul accueil garanti (RenderNodes).
- **Verre dépoli** : `RenderEffect.createBlurEffect` sur `BackdropView`, suspendu pendant les transitions.
- **Ressorts** : `Easing.spring(t, ζ, ω)` via `ViewPropertyAnimator` (RenderThread, 120 Hz).
- **Gestes** : suivi 1:1 + projection de vitesse, convergence par ressort.

## 6. Intégration ROM complète (hors APK)

1. Compiler Evolution X A16 (`Evolution-X/manifest`, branche `bka`) avec nos clés.
2. Launcher en `priv-app` signé plateforme (`rom/privapp-permissions-org.luminara.launcher.xml` → `/system_ext/etc/permissions/`).
3. Fork `SystemUI` pour Keyguard + QS au design Luminara.
4. Overlay `config_defaultHomeApp` → `org.luminara.launcher`.

Chantier de plusieurs semaines ; l'APK couvre déjà l'usage quotidien.

## 7. Reste à faire

- [ ] Tester sur caiman réel sous Evolution X A16
- [ ] Météo réelle (Open-Meteo sans clé), Santé réelle (Health Connect)
- [ ] Widgets d'apps réels (`AppWidgetHost`)
- [ ] Raccourcis dynamiques (appui long → `ShortcutManager`)
- [ ] Badges d'icônes (notifications non lues)
