# Luminara OS — Pixel 9 Pro (caiman)

**Luminara OS** = un système complet pour **Google Pixel 9 Pro** (`caiman`, Tensor G4), en **deux livrables** :

1. **ROM Linux (kernel + rootfs)** — boot mainline, UI tactile Python/SDL2, flashable via OrangeFox + AnyKernel3.
2. **Suite Android Luminara (APK)** — launcher + 25 apps système originales, installable sur **Evolution X Android 16** (ou LineageOS / AOSP) et intégrable en `priv-app` dans une ROM.

> **Design 100 % original, inspiré d'iOS 27.** Verre dépoli, ressorts amortis, icônes squircle dégradées dessinées en code, Dynamic Island, Spotlight — le langage visuel est **inspiré d'iOS 27**, mais **aucun asset, icône, police ou marque tierce n'est copié** : tout est dessiné nativement dans le code (Canvas + Views Android), sans bitmap externe ni dépendance.

---

## 1. Suite Android Luminara (recommandée, utilisable dès maintenant)

Un seul APK (`org.luminara.launcher`) contient le launcher **et** les 25 apps système. Aucune ROM à compiler pour l'utiliser.

### Launcher
- Accueil paginé 4×5, widget Aujourd'hui en verre, dock, barre d'état interne, **Dynamic Island** (pilule centrale extensible → recherche).
- **App Library** (glisser vers le haut) + **Spotlight** (recherche globale via l'île) + **Centre de notifications** (widget Aujourd'hui) + **Centre de contrôle** (glisser vers le bas, sliders réels, torche réelle).
- Écran de verrouillage de démonstration, menus d'app (appui long), pagination avec inertie.
- **Animations natives Android** : fenêtres zoom+fondu (`windowAnimationStyle` + `ActivityOptions`), ressorts amortis (`Easing.spring`), flou GPU (`RenderEffect`), retour prédictif.

### Apps système Luminara (25, design original inspiré d'iOS 27)
| App | Fonctions |
|---|---|
| **Réglages** | Wi-Fi/BT/avion (panneaux système), luminosité + volume réels, batterie, confidentialité, À propos, redémarrer/éteindre |
| **Téléphone** | Clavier, appel, récents (`CallLog`), contacts |
| **Messages** | Envoi SMS réel (`SmsManager`), conversations (`Telephony.Sms`) |
| **Photos** | Galerie `MediaStore` (thumbnails), visionneuse système |
| **Horloge** | Heure mondiale, chronomètre, alarmes/minuteur système |
| **Calculatrice** | + − × ÷ % ±, virgule |
| **Notes** | CRUD local persistant (JSON) |
| **Rappels** | Listes de tâches cochées, persistées |
| **Journal** | Entrées datées avec humeur, persistées |
| **Météo** | Démo hors-ligne (Open-Meteo pour du réel) |
| **Musique** | Bibliothèque `MediaStore.Audio`, lecture `MediaPlayer` |
| **Podcasts** | Épisodes podcast du MediaStore, lecture réelle |
| **Appareil photo** | Photo/vidéo via app système, galerie |
| **Fichiers** | Exploration stockage interne, ouverture par type |
| **Boutique** | Liste apps installées, infos, Play Store |
| **Portefeuille** | Cartes démo locales (aucun paiement réel) |
| **Cartes** | Recherche `geo:` / OpenStreetMap |
| **Santé** | Démo (Health Connect pour du réel) |
| **Maison** | Pièces et appareils (état local, démo) |
| **Boussole** | Cap réel via capteur rotation-vector, cadran Canvas |
| **Navigateur** | Vrai WebView : barre d'adresse, favoris, historique |
| **Mail** | Webmail (Gmail/Outlook/Yahoo/Proton) + compose via app Mail système |
| **Raccourcis** | Torche, luminosité, volume, rotation, alarmes, apps (actions réelles) |
| **Traduire** | Dictionnaire FR/EN hors-ligne + traduction mot à mot |
| **Astuces** | Conseils d'usage du système |

Icônes : `AppIcons.java` — squircle dégradé + glyphe géométrique dessiné en Canvas, 15 variantes.

### Installer (Pixel 9 Pro sous Evolution X A16)
```bash
adb install -r luminara-launcher.apk
adb shell cmd package set-home-activity org.luminara.launcher/.MainActivity
# ou : Paramètres → Applications → Applications par défaut → Accueil → Luminara
```
Build CI : onglet **Actions** → *Build Luminara Launcher* → artifact `luminara-launcher` (`app-debug.apk`).
Tag `launcher-v*` → Release GitHub.

**Télécharger la dernière version :** [luminara-launcher.apk (v1.2.0)](https://github.com/lino739815-ai/luminara-os/releases/download/launcher-v1.2.0/luminara-launcher.apk) — ~250 Ko.

Détails : `android-launcher/README.md`, `docs/EVOLUTIONX-LUMINARA.md`.

### Intégration ROM (priv-app)
```xml
<!-- vendor/luminara/privapp-permissions-org.luminara.launcher.xml -->
<permissions>
  <privapp-permissions package="org.luminara.launcher">
    <permission name="android.permission.REBOOT" />
    <permission name="android.permission.EXPAND_STATUS_BAR" />
    <permission name="android.permission.STATUS_BAR" />
    <permission name="android.permission.WRITE_SETTINGS" />
  </privapp-permissions>
</permissions>
```
Voir `rom/` et `docs/EVOLUTIONX-LUMINARA.md` §6. Remplacer Keyguard/QS système demande des patchs SystemUI (hors APK).

---

## 2. ROM Linux Luminara (kernel + rootfs, expérimental)

Le Pixel 9 Pro n'a pas de partition `recovery` : recovery dans **`vendor_boot`** (A/B), kernel dans **`boot`**, device tree dans **`vendor_kernel_boot`**. Le système (rootfs Alpine + UI Python/SDL2) est écrit sur **`userdata`** par le zip.

| Livrable | Partition | Comment |
|---|---|---|
| Recovery OrangeFox R11.3 RC5 (zumapro) | `vendor_boot` (2 slots) | `flash_recovery.bat` |
| Kernel + dtb Luminara | `boot` + `vendor_kernel_boot` | zip AnyKernel3 → `adb sideload` |
| Luminara OS (rootfs + UI) | `userdata` | même zip (ext4 via dd) |

Boot : kernel → initramfs → `switch_root` userdata → session graphique SDL2/kmsdrm. Secours : NCM + telnet USB (`192.168.237.1`).

### Démarrage rapide (Windows)
1. `adb reboot bootloader` → `fastboot flashing unlock` (efface tout, une fois).
2. Double-clique `flash_recovery.bat` → OrangeFox.
3. OrangeFox → ADB Sideload → `adb sideload luminara-caiman-*.zip`.
4. Reboot System → Luminara UI.

### État (kernel mainline)
✅ Boot, CPU, écran 60/120 Hz, tactile, UFS, USB gadget, GPU Panthor, haut-parleurs, modem LTE/SMS.
🛠️ Pas encore : audio en appel, caméra principale, BT, NFC, Wi-Fi à configurer.
⚠️ Appels d'urgence non testés.

---

## Structure du dépôt
```
android-launcher/         Suite Android : launcher + 25 apps (APK, design inspiré d'iOS 27)
  app/src/main/java/org/luminara/launcher/
    MainActivity.java     Accueil, Library, Centre de contrôle, Island, Spotlight, Notifications
    LuminaraActivity.java Base des apps (fond aurora, entête, ressorts)
    SettingsActivity.java … TranslateActivity.java  (25 apps)
    AppIcons.java         Icônes squircle originales dessinées en code (25 variantes)
    Ui.java               Helpers UI partagés
    GlassView.java / AuroraWallpaper.java / BackdropView.java / Easing.java
flash_recovery.bat        Flash OrangeFox (Windows)
gui-overlay/              UI Linux (shell.py) + session graphique
rootfs-overlay/           Overlay rootfs (initramfs, inittab, udhcpd)
anykernel/anykernel.sh    Recette zip : boot + vendor_kernel_boot + userdata
scripts/                  build_rootfs.sh / build_kernel.sh / build_zip.sh / build_all.sh
.github/workflows/        CI : launcher APK, rootfs/kernel/zip
docs/                     INSTALL.md, BUILD.md, EVOLUTIONX-LUMINARA.md
rom/                      Intégration priv-app Evolution X
```

## Build
CI GitHub (Actions) : APK launcher + kernel `Image`, `caiman.dtb`, `rootfs.ext4`, `.zip` flashable. Local : `docs/BUILD.md`.

## Crédits
- Kernel : [WoodenWillis/Tensor-mainline](https://github.com/WoodenWillis/Tensor-mainline) (GPL-2.0)
- Recovery : [OrangeFox](https://orangefox.download) — zumapro par [leegarchat](https://github.com/leegarchat/twrp_device_google_pixels/releases) (RC5)
- Zip : [AnyKernel3](https://github.com/osm0sis/AnyKernel3) — config d'après [Ante0/AnyKernel3](https://github.com/Ante0/AnyKernel3)
- Rootfs : [Alpine Linux](https://alpinelinux.org) ; UI Python + pygame/SDL2
