# Luminara Launcher — APK « iOS 27 / Liquid Glass » pour Evolution X (Android 16)

Un **launcher Android autonome**, installable comme n'importe quel APK, qui
reproduit le style et les animations d'iOS 27 (Liquid Glass) en utilisant
**les animations natives d'Android** plutôt que de les réinventer.

Pas de ROM à compiler, pas de root obligatoire : l'APK s'installe sur une
**Evolution X Android 16** (Pixel 9 Pro `caiman` ou n'importe quel appareil
A12+) et se choisit comme application d'accueil.

```
android-launcher/
├── app/src/main/java/org/luminara/launcher/
│   ├── MainActivity.java     écrans, gestes, matériel, animations
│   ├── GlassView.java        le matériau « Liquid Glass » (Canvas natif)
│   ├── AuroraWallpaper.java  fond d'écran aurora dessiné à la volée
│   └── Easing.java           ressorts amortis + courbes système
└── app/src/main/res/anim/    animations de fenêtres natives (style iOS)
```

---

## 1. Ce que fait le launcher

### Accueil
- Barre d'état **interne façon iOS** (heure à gauche, réseau / Wi-Fi / batterie
  à droite) — la barre système est masquée pour éviter le doublon.
- Widget « Aujourd'hui » en verre : jour, date et état de lecture (données
  **réelles**, pas de démo codée en dur).
- Grille de **4 × 5 icônes paginée** : toutes les applications installées sont
  détectées dynamiquement (`queryIntentActivities`), triées, icônes réelles.
- Dock de verre avec 4 raccourcis résolus à l'exécution (téléphone, messages,
  navigateur, appareil photo) ; repli vectoriel si l'app est absente.
- Appui long sur une icône → menu contextuel (infos de l'app, désinstaller).

### App Library
- Glisser **vers le haut** n'importe où sur l'accueil : la bibliothèque monte
  en suivant le doigt (le fond est flouté par le compositeur).
- Recherche instantanée + pagination horizontale, mêmes gestes que l'accueil.

### Centre de contrôle
- Glisser **vers le bas** (ou bouton sur le widget) : panneau qui suit le doigt.
- Wi-Fi / Bluetooth / mode avion / torche / rotation / focus.
- Sliders **réels** : luminosité (`Settings.System`) et volume (`AudioManager`).
- Torche **réelle** via `CameraManager.setTorchMode`.
- Boutons Réglages / Verrouiller / Fermer.

### Écran de verrouillage
- Démo visuelle interne au launcher (horloge géante, widgets, torche, appareil
  photo, glissement vers le haut pour ouvrir) — accessible par *Verrouiller*
  dans le centre de contrôle.

---

## 2. Les animations : 100 % natives

Trois couches, toutes exécutées par le framework Android :

| Effet | Mécanisme natif |
|---|---|
| Ouverture / fermeture d'app (zoom + fondu arrière) | `android:windowAnimationStyle` + `ActivityOptions.makeCustomAnimation` |
| Verre dépoli derrière les cartes | `RenderEffect.createBlurEffect()` sur un calque `BackdropView` (API 31+, GPU) |
| Rebond des panneaux, des icônes, pagination | `ViewPropertyAnimator` / `ValueAnimator` + ressorts amortis (`Easing`) |
| Glissement du centre de contrôle | suivi 1:1 du doigt puis ressort (`SPRING_SOFT`) |
| Pagination avec inertie | projection de vitesse (`VelocityTracker`) puis ressort |
| Retour | retour prédictif du framework (`OnBackInvokedCallback`) |
| Icônes arrondies « squircle » | `ViewOutlineProvider` + `Outline.setRoundRect` |

### Ouverture / fermeture d'app : deux couches, dont une garantie

C'est le point sensible, parce qu'Android 14+ peut ignorer les transitions de
fenêtre d'une app selon la config du système (retour prédictif, transitions du
shell).

1. **Couche système** — `ActivityOptions.makeCustomAnimation()` (honoré à tous
   les niveaux d'API, contrairement à `overrideActivityTransition()` qui ne
   peut être imposé qu'à sa *propre* activité) : la fenêtre de l'app entre en
   zoom 92 % → 100 % et l'accueil recule à 95 %.
2. **Couche accueil (garantie)** — quel que soit le bon vouloir du système,
   notre fenêtre anime **son propre contenu** : recul 96 % + fondu à
   l'ouverture, puis ressort amorti au retour. Ce sont nos RenderNodes, donc
   l'effet est toujours là, calé sur le Choreographer (120 Hz).

Le retour depuis une app utilise en plus le **retour prédictif** du framework
(`OnBackInvokedCallback`) : le geste est animé par le système, notre accueil
finit sa course au ressort.

Aucune librairie d'animation tierce, aucun Lottie, aucune vidéo : l'APK fait
**~111 Ko** et tourne à la fréquence de l'écran (120 Hz sur le Pixel).

Le choix « animations natives » est exactement ce qui rend ce projet réaliste :
on ne simule pas un spring physique en JavaScript, on demande au RenderThread
d'Android de le faire.

---

## 3. Compiler / installer

### Télécharger directement l'APK

**[luminara-launcher.apk (v1.0.1)](https://github.com/lino739815-ai/luminara-os/releases/download/launcher-v1.0.1/luminara-launcher.apk)**
— ~110 Ko, signé avec la clé debug (installation par `adb`, ou en ouvrant le
fichier sur le téléphone après avoir autorisé les sources inconnues).

```bash
adb install -r luminara-launcher.apk
```

### Depuis GitHub Actions (recommandé pour recompiler)
Le workflow **Build Luminara Launcher** compile l'APK à chaque modification de
`android-launcher/` :

1. onglet **Actions** → *Build Luminara Launcher* → dernier run ;
2. télécharger l'artefact **luminara-launcher** (`app-debug.apk`) ;
3. `adb install -r app-debug.apk`.

Un tag `launcher-v1.0.0` crée une Release avec `luminara-launcher.apk`.

### En local
```bash
cd android-launcher
gradle wrapper --gradle-version 8.9 --distribution-type bin   # une seule fois
./gradlew :app:assembleDebug
# APK : app/build/outputs/apk/debug/app-debug.apk
```
JDK 17 + SDK Android 35. Aucune dépendance externe (pas d'AndroidX, pas de
Compose) : le build reste reproductible et rapide.

### Après installation sur Evolution X
*Paramètres → Applications → Applications par défaut → Application d'accueil
→ Luminara.*

Autorisations utiles (demandées par le système, jamais contournées) :
- **Modifier les réglages système** — pour les sliders luminosité et la
  rotation automatique ;
- **Appareils à proximité (Bluetooth)** — pour lire l'état du Bluetooth.

---

## 4. Si le launcher plante (diagnostic sans PC)

Une app d'accueil qui plante renvoie en boucle sur l'accueil : le launcher est
donc conçu pour **se diagnostiquer lui-même**.

1. Chaque exception non rattrapée est écrite dans
   `Android/data/org.luminara.launcher/files/luminara-crash.txt`.
2. Au démarrage suivant, ce rapport est **affiché à l'écran**, en monospace,
   avec trois boutons :
   - **Copier le rapport** → presse-papiers (à coller ici) ;
   - **Mode sans échec** → relance sans fond animé ni flou GPU ;
   - **Réessayer** → relance normalement.
3. Le démarrage est découpé en **étapes isolées** (fond, accueil, verrou,
   bibliothèque, centre de contrôle, insets). Si une étape casse, le launcher
   s'ouvre quand même et affiche un **bandeau rouge** avec l'étape fautive
   (appuyer dessus le copie).

Avec un PC, la version courte :

```bash
adb logcat -b crash -d            # la pile d'appels du dernier plantage
adb logcat | grep -i luminara     # ou en direct
```

## 5. Ce qui marche / ce qui ne peut pas marcher en APK

### Marche
- Lancement de toutes les apps, iconographie réelle, menus d'app.
- Torche, volume, luminosité, rotation (après autorisation), lecture audio
  détectée, niveau de batterie, date/heure.
- Animations d'ouverture/fermeture, ressorts, flou de verre.

### Ne peut pas marcher sans toucher à la ROM (honnête)
| Limite | Pourquoi |
|---|---|
| Remplacer l'écran de verrouillage système | il vit dans `SystemUI` (Keyguard), pas dans le launcher. Notre écran verrou est une démo interne. |
| Remplacer le panneau de réglages rapides (QS) | idem, `SystemUI`. Notre centre de contrôle est interne, il ne remplace pas QS. |
| Activer/désactiver Wi-Fi, Bluetooth ou mode avion en un tap | API réservées aux apps système (`WRITE_SECURE_SETTINGS`, `BLUETOOTH_PRIVILEGED`). On ouvre donc le panneau système correspondant. |
| Éteindre / redémarrer | permission `REBOOT` signature. |
| Navigation gestuelle « récents » de la ROM | elle appartient à Launcher3/QuickStep du système ; notre APK ne prend pas le dessus. |
| Barre d'état système avec notifications | masquée volontairement (style iOS) ; un glissement depuis le haut la fait réapparaître temporairement. |

Ces points ne sont pas des bugs : ce sont les frontières d'une application
non privilégiée. Les contourner demanderait de compiler une ROM avec un
launcher en `priv-app` signé plateforme + un fork de `SystemUI`.

---

## 6. Personnaliser

Tout est centralisé dans `MainActivity` :

```java
GRID_COLS / GRID_ROWS      taille de la grille
C_ACCENT, C_PURPLE,...     couleurs d'accent
BLUR_CARD / BLUR_PANEL     intensité du verre dépoli
Easing.SPRING_*            « raideur » des rebonds
```

`AuroraWallpaper` contient les quatre halos (couleurs, positions, vitesse de
respiration) : modifier les `0xFF7C5CFF` etc. suffit à changer l'ambiance.

**Appareils sans flou natif** (API < 31) : `minSdk` est volontairement à 31,
le launcher cible Android 12+ et surtout Android 16. En dessous, le verre
reste teinté mais n'est plus dépoli.
