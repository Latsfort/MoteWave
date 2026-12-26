![MoteWave](docs/motewave.svg)

# MoteWave

Jouez à Dolphin sur Android avec de vraies Wiimotes et le Bluetooth intégré. MoteWave lit les entrées que le pilote Android expose et les transmet à Dolphin sur la console. L’interface est en français.

**[Télécharger l’APK](https://github.com/Latsfort/MoteWave/releases/download/v0.14.0/MoteWave-0.14.0.apk)** · [Profils Dolphin](https://github.com/Latsfort/MoteWave/releases/download/v0.14.0/MoteWave-Dolphin-0.14.0.zip) · [Guide en français](docs/installation.fr.md) · [English](README.md) · [Compilation](BUILD.md)

**Version 0.14** — Charge une fois le profil **MoteWave J1 Universal** pour J1 et le numéro correspondant pour chaque autre joueur. Change ensuite de visée dans **Joueurs → Visée**. Le mode automatique privilégie la barre IR, puis MotionPlus, puis l’inclinaison.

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
2. Dans **Connexion**, suis [les étapes d’association](docs/installation.fr.md) avec le bouton rouge SYNC.
3. Dans **Joueurs**, démarre le relais avec les manettes à plat, bouton A vers le plafond. Attends trois secondes.
4. Configure le serveur DSU local et charge [les profils](dolphin/Config/Profiles/Wiimote) dans Dolphin. Sélectionne une télécommande émulée par joueur.
5. Garde MoteWave actif pendant la partie. Touche **Arrêter** à la fin pour rendre les boutons à Android.

Si tu utilises déjà WiiLien, installe la version signée par-dessus. L’identifiant Android reste `fr.thor.wiilien`. Utilise les profils Universal avec le serveur nommé MoteWave pour les nouveaux modes.

## Données locales

Le relais écoute en UDP sur `127.0.0.1:26760`. D’autres applications locales peuvent lire le flux pendant son fonctionnement. Les adresses Bluetooth, préférences et calibrages sont conservés dans les données locales de l’application. Vérifie le contenu du journal avant de le partager. L’option de réponse automatique au PIN est limitée aux appareils mémorisés et peut être désactivée.

Projet indépendant sans affiliation avec Nintendo, AYN ou Dolphin.
