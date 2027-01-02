# luminara

**Luminara OS** = un **Linux avec interface graphique tactile** pour le **Google Pixel 9 Pro** (`caiman`, Tensor G4 / zumapro), installé **comme une custom ROM** : recovery custom flashable en un clic, puis un `.zip` à sideload depuis le recovery.

> v0.2 = **Luminara UI** : écran verrouillé, home screen, centre de contrôle, volet notifications, app Réglages, Horloge, Calculette, Terminal, clavier AZERTY tactile, animations. Pas d'Android.

## Le principe

Le Pixel 9 Pro n'a pas de partition `recovery` : le recovery vit dans la partition **`vendor_boot`** (A/B). Le kernel lui vit dans **`boot`**, et le device tree dans **`vendor_kernel_boot`**. Le **système** Luminara (rootfs Alpine + Luminara UI en Python/SDL2) est écrit **sur la partition `userdata`** par le zip — exactement comme une custom ROM remplace l'OS.

| Livrable | Partition | Comment |
|---|---|---|
| **Recovery OrangeFox R11.3 RC5 (zumapro)** | `vendor_boot` (les 2 slots) | `flash_recovery.bat` |
| **Kernel + dtb Luminara** | `boot` + `vendor_kernel_boot` (les 2 slots) | zip AnyKernel3 → `adb sideload` |
| **Luminara OS (rootfs complet + UI)** | `userdata` | même zip (image ext4 écrite par dd) |

Au boot : kernel → initramfs minimal (embarqué dans le kernel) → `switch_root` sur le rootfs userdata → **session graphique Luminara UI** plein écran (SDL2/kmsdrm, tactile). Si le rootfs est absent : mode de secours shell + telnet USB.

## Écrans (design original, pas une copie d'iOS)

- **Écran verrouillé** : heure géante, date française, batterie, glisser vers le haut pour déverrouiller.
- **Home** : wallpaper dégradé lumen, icônes dégradées, widget horloge analogique, dock translucide, pagination.
- **Centre de contrôle** (glisser depuis le coin haut-droit) : tuiles Wi-Fi / avion / rotation / torche, sliders luminosité (sysfs backlight) et volume, boutons Éteindre / Réglages / Verrouiller.
- **Volet notifications** (glisser depuis le coin haut-gauche).
- **Apps** : Réglages (À propos, Affichage + couleur d'accent, Son, Batterie, Réseau, Système + reboot/éteindre), Horloge analogique, Calculette, **Terminal** (exécute des commandes shell réelles), À propos.
- **Clavier tactile AZERTY** complet dans le Terminal.
- Animations : transitions d'ouverture d'app, sliders réactifs, respawn de session.

## Android dans Luminara (Waydroid, expérimental)

Le kernel est compilé avec le **driver binder Android** (Rust, `WITH_ANDROID=binder`, build LLVM) et le rootfs inclut **Waydroid + cage**. Depuis l'app **Android** (ou Réglages → Android) :

1. **Installer Android** — télécharge les images (~1 Go, réseau requis) sur le téléphone.
2. **Ouvrir Android** — la session Android s'affiche en plein écran (compositeur cage). Installe tes APK avec `waydroid app install fichier.apk` (Terminal Luminara) ou via adb.
3. Ferme la fenêtre Android pour revenir à Luminara UI.

> ⚠️ **Limites honnêtes** : Play Integrity (l'attestation Google) ne passe pas sur un environnement non certifié. Les **apps bancaires** et **Snapchat** ont de fortes chances d'être bloquées, même si Android démarre. Beaucoup d'autres apps fonctionnent.

## Nouvelles apps (v0.3)

Téléphone (composeur + écran d'appel démo), Messages (conversations + clavier), Photos (galerie procédurale), Notes (avec clavier tactile), Météo (hors-ligne démo), Android/Waydroid. Le centre de contrôle et les cartes utilisent un effet **verre dépoli original** (« Lumen Glass »), et l'écran verrouillé affiche des widgets météo/batterie + raccourcis torche/appareil photo.

## Démarrage rapide (Windows)

1. **Déverrouille le bootloader** (une fois) — ça efface tout : `adb reboot bootloader` → `fastboot flashing unlock`.
2. **Double-clique sur `flash_recovery.bat`** → OrangeFox installé et lancé.
3. OrangeFox → **ADB Sideload** → sur le PC : `adb sideload luminara-caiman-*.zip` (le zip écrit kernel+dtb **et** le système sur userdata).
4. **Reboot System** → Luminara UI démarre.

## Shell de secours

Branche le câble USB : réseau NCM + DHCP (`192.168.237.1`) + **telnetd** → PuTTY Telnet = shell root. Le telnet marche même en mode secours (rootfs absent).

## Ce qui marche / pas (kernel mainline Sovereign)

✅ Boot, CPU, écran (60/120 Hz), tactile Synaptics, UFS, USB (gadget), GPU Panthor, haut-parleurs, modem LTE/SMS.
🛠️ Pas encore : audio en appel, caméra principale, BT, NFC, WiFi à configurer.
⚠️ **Appels d'urgence non testés** — ne compte pas sur ce téléphone pour appeler.

## Structure du dépôt

```
android-launcher/         Luminara Launcher Android (APK, style iOS 27 Liquid Glass)
flash_recovery.bat        Script Windows : flash OrangeFox sur vendor_boot (2 slots)
gui-overlay/              Interface Luminara UI (shell.py) + session graphique
rootfs-overlay/           Overlay rootfs de base (initramfs /init, inittab, udhcpd…)
anykernel/anykernel.sh    Recette du zip : boot + vendor_kernel_boot + userdata
scripts/                  build_rootfs.sh / build_kernel.sh / build_zip.sh / build_all.sh
.github/workflows/        CI : launcher APK (build-launcher.yml), rootfs/kernel/zip (build.yml)
docs/                     INSTALL.md, BUILD.md, EVOLUTIONX-LUMINARA.md
```

## Deuxième livrable : Luminara Launcher (APK Android, style iOS 27)

Le sous-projet Android a été **simplifié** : plus de ROM à compiler, plus de
système à maintenir. Le livrable est un **launcher APK autonome** qui copie le
style iOS 27 « Liquid Glass » et utilise **les animations natives d'Android**
(fenêtres, ressorts, flou RenderNode, retour prédictif). Il s'installe sur une
**Evolution X Android 16** (Pixel 9 Pro `caiman`) ou n'importe quel appareil
Android 12+, puis se choisit comme application d'accueil.

- Accueil paginé, widget Aujourd'hui en verre, dock, barre d'état iOS ;
- **App Library** (glisser vers le haut) avec recherche ;
- **Centre de contrôle** (glisser vers le bas) : sliders luminosité/volume
  réels, torche, Wi-Fi/Bluetooth/avion, rotation ;
- écran de verrouillage de démonstration, menus d'app (appui long) ;
- aucune dépendance externe, aucun asset bitmap : tout est dessiné nativement.

Code : `android-launcher/` — doc d'installation et détails des animations :
`android-launcher/README.md` et `docs/EVOLUTIONX-LUMINARA.md`. L'APK est
compilé par la CI (workflow **Build Luminara Launcher**) et publié en artifact,
ou en Release sur un tag `launcher-v*`.

## Build

CI GitHub (onglet **Actions**) : tout est construit automatiquement et publié en Release — kernel `Image`, `caiman.dtb`, `rootfs.ext4` (système) et le `.zip` flashable. Local : `docs/BUILD.md`.

## Crédits

- Kernel : [WoodenWillis/Tensor-mainline](https://github.com/WoodenWillis/Tensor-mainline) (GPL-2.0)
- Recovery : [OrangeFox Recovery Project](https://orangefox.download) — build zumapro par [leegarchat](https://github.com/leegarchat/twrp_device_google_pixels/releases) (RC5)
- Zip flashable : [AnyKernel3](https://github.com/osm0sis/AnyKernel3) par osm0sis — config zumapro d'après [Ante0/AnyKernel3](https://github.com/Ante0/AnyKernel3) (branche `sultan-17-zumapro`)
- Rootfs : [Alpine Linux](https://alpinelinux.org) minirootfs (aarch64) ; UI en Python + pygame/SDL2
