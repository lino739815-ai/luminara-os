# Luminara sur Evolution X (Android 16) — launcher APK

> **Décision de projet (v4).** On abandonne la piste « système / ROM compilée »
> pour ce dépôt et on se concentre sur **un seul livrable : un launcher en APK**
> qui reproduit iOS 27 (Liquid Glass) sur une **Evolution X Android 16**, en
> s'appuyant sur les animations natives d'Android.
>
> Conséquence : rien à compiler côté ROM, rien à flasher. L'APK s'installe et
> se choisit comme application d'accueil.

---

## 1. Pourquoi un APK suffit (et où sont les limites)

Un launcher, c'est l'application qui répond à `Intent.CATEGORY_HOME`. Elle
dessine l'accueil, la bibliothèque d'apps, et lance les applications. C'est
exactement l'expérience « écran d'accueil iOS » : on peut la reproduire
fidèlement en APK, **avec les vraies animations du framework**.

Ce qu'un APK ne possède pas, parce que ça appartient au système :

- l'écran de verrouillage (Keyguard → `SystemUI`) ;
- le panneau de réglages rapides et le volet notifications (`SystemUI`) ;
- les gestes « récents » (QuickStep, fourni par Launcher3 du système) ;
- les bascules matérielles privilégiées (Wi-Fi/BT/avion en un tap, reboot).

Le launcher embarqué ici **assume** ces limites : il masque la barre d'état
système pour dessiner la sienne (style iOS), propose son propre centre de
contrôle et un écran de verrouillage de démonstration, et délègue au système
ce qui doit l'être (panneaux Wi-Fi/Bluetooth, désinstallation, infos d'app).

## 2. Cible : Evolution X, Android 16

- Appareil de référence : Pixel 9 Pro (`caiman`), ROM Evolution X A16.
- `minSdk 31` (Android 12, premier niveau avec le flou d'arrière-plan natif),
  `targetSdk 35`, testé côté build avec l'AGP 8.7.3 / Gradle 8.9 de la CI.
- Sur Android 16 (API 36), toutes les API utilisées existent : flou
  `RenderNode`, retour prédictif, insets edge-to-edge, `OnBackInvokedCallback`.
- Fonctionne aussi sur LineageOS 23, PixelOS, ou AOSP : aucune dépendance à
  une surcouche.

## 3. Installation

```bash
# récupérer l'APK (artifact CI ou release)
adb install -r luminara-launcher.apk

# le définir comme accueil par défaut
adb shell cmd package set-home-activity org.luminara.launcher/.MainActivity
# ou à la main : Paramètres → Applications → Applications par défaut
```

Au premier lancement, le système demande de choisir l'application d'accueil :
sélectionner **Luminara**, puis « Toujours ».

## 4. Ce que contient l'APK

Voir `android-launcher/README.md` (détail complet). En résumé :

| Écran | Contenu |
|---|---|
| Accueil | barre d'état iOS, widget Aujourd'hui (verre), grille 4×5 paginée, dock de verre |
| App Library | glissement vers le haut, recherche, pagination |
| Centre de contrôle | glissement vers le bas, tuiles, sliders luminosité/volume réels, torche |
| Verrouillage | horloge géante, widgets, torche, appareil photo, glissement vers le haut |
| Menu d'app | appui long : infos, désinstaller |

## 5. Animations : natives, pas simulées

- **Ouverture/fermeture d'app** : `ActivityOptions.makeCustomAnimation` +
  `windowAnimationStyle` du thème (`res/anim/ios_*.xml`) — la fenêtre entre en
  zoom 92 % → 100 % et l'accueil recule à 95 %, exactement le mouvement iOS.
- **Verre dépoli** : `RenderEffect.createBlurEffect` sur un calque
  `BackdropView` (le fond redessiné à la position de la carte) — le GPU floute
  réellement, et le flou est suspendu pendant les transitions (comme le fait
  le système) pour rester fluide.
- **Ressorts** : `Easing.spring(t, ζ, ω)` implémente la réponse d'un ressort
  amorti sous-amorti, appliquée par `ViewPropertyAnimator` (RenderThread).
- **Gestes** : suivi 1:1 du doigt + projection de vitesse (`VelocityTracker`),
  puis convergence par ressort — la même mécanique que le panneau iOS.

## 6. Si un jour on veut aller plus loin (hors périmètre)

Un remplacement *complet* (écran verrou + QS + gestes système) exigerait :

1. une ROM compilée avec nos clés (`Evolution-X/manifest`, branche `bka`) ;
2. le launcher en `priv-app` signé plateforme
   (`rom/privapp-permissions-org.luminara.launcher.xml`) ;
3. un fork de `SystemUI` pour Keyguard et QS ;
4. un overlay `config_defaultHomeApp`.

C'est un chantier de plusieurs semaines et il n'apporte rien à l'objectif
« avoir un accueil iOS 27 utilisable » : l'APK le fait déjà.

## 7. Reste à faire

- [ ] Tester l'APK sur un caiman réel sous Evolution X A16 (retours d'écran)
- [ ] Régler les éventuels décalages de densité sur écrans très hauts
- [ ] Widgets d'apps réels (`AppWidgetHost`) pour remplacer les widgets internes
- [ ] Raccourcis dynamiques (appui long → actions de l'app via `ShortcutManager`)
