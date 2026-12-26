![MoteWave](docs/motewave.svg)

# MoteWave

Jouez à Dolphin sur Android avec de vraies Wiimotes et le Bluetooth intégré. MoteWave lit les entrées que le pilote Android expose et les transmet à Dolphin sur la console. L’interface est en français.

**[Télécharger l’APK](https://github.com/Latsfort/MoteWave/releases/download/v0.13.0/MoteWave-0.13.0.apk)** · [Profils Dolphin](https://github.com/Latsfort/MoteWave/releases/download/v0.13.0/MoteWave-Dolphin-0.13.0.zip) · [Guide en français](docs/installation.md) · [English quick start](#english-quick-start) · [Compilation](BUILD.md)

## Compatibilité

Le pilote de la **AYN Thor Pro sous Android 13** a permis de jouer à Wii Sports à deux, sans root ni DolphinBar. Cette configuration a été testée avant le changement de nom de WiiLien en MoteWave. La compilation cible Android 12 ou ultérieur sur ARM64. D’autres appareils peuvent empêcher la lecture des capteurs, même si la manette est associée.

| Fonction | Conditions |
| --- | --- |
| Boutons, gestes, MotionPlus | Entrées accessibles au pilote Wii Remote du système |
| Visée infrarouge | Deux points visibles, caméra accessible et barre alimentée |
| Visée gyro | MotionPlus et profil gyro, recentrage ponctuel |
| Multijoueur | Deux manettes physiques testées, quatre places prévues |
| Vibrations de jeu | Moteurs Android dans les profils J1 et J2, ordre de connexion important |
| Calibrage | Facultatif, mémorisé par identifiant de manette quand il est disponible |

Le haut-parleur physique et les extensions Nunchuk ne sont pas pris en charge. Aucun jeu, firmware ni émulateur n’est fourni.

## Première partie

1. Installe l’APK et autorise les appareils à proximité. Les notifications permettent de suivre les batteries.
2. Dans **Connexion**, suis [les étapes d’association](docs/installation.md) avec le bouton rouge SYNC.
3. Dans **Joueurs**, démarre le relais avec les manettes à plat, bouton A vers le plafond. Attends trois secondes.
4. Configure le serveur DSU local et charge [les profils](dolphin/Config/Profiles/Wiimote) dans Dolphin. Sélectionne une télécommande émulée par joueur.
5. Garde MoteWave actif pendant la partie. Touche **Arrêter** à la fin pour rendre les boutons à Android.

Si tu utilises déjà WiiLien, installe la version signée par-dessus. L’identifiant Android reste `fr.thor.wiilien`. Les anciens profils et leur nom de serveur peuvent rester en place ensemble. Pour passer aux nouveaux noms, remplace le nom du serveur et les profils en même temps.

## Données locales

Le relais écoute en UDP sur `127.0.0.1:26760`. D’autres applications locales peuvent lire le flux pendant son fonctionnement. Les adresses Bluetooth, préférences et calibrages sont conservés dans les données locales de l’application. Vérifie le contenu du journal avant de le partager. L’option de réponse automatique au PIN est limitée aux appareils mémorisés et peut être désactivée.

## English quick start

MoteWave connects Wii Remotes to Dolphin using Android’s built-in Bluetooth. The app is in French. Tested on an AYN Thor Pro running Android 13 with two remotes. Other devices need a compatible kernel driver and permission to read Nintendo input events.

1. Install the [signed APK](https://github.com/Latsfort/MoteWave/releases/latest). Grant Nearby Devices access. Under **Connexion**, enter the console’s Bluetooth address locally, press the remote’s red SYNC button, scan and select the remote. Wake an already paired remote with A.
2. Place the remotes face up. Tap **Joueurs → Démarrer** and wait three seconds.
3. Back up Dolphin’s user configuration. Import the profile files from the ZIP into `Config/Profiles/Wiimote/`. Enable a DSU server named `MoteWave` at `127.0.0.1:26760`. The included `DSUClient.ini` is a sample. Preserve any other server entries.
4. Select an emulated Wii Remote per player in Dolphin. Load **J1 IR** with a powered sensor bar or a gyro profile with MotionPlus. **J2 Visee** is tuned for the tested second remote. Press 1 + 2 to recenter gyro pointing. Connect player 1 before player 2 for rumble.
5. Leave the relay active while playing. Tap **Arrêter** when done. No PC is needed during gameplay.

Independent project. No affiliation with Nintendo, AYN or the Dolphin Emulator project.
