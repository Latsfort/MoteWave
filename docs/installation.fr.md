# Installer MoteWave

[English](installation.md)

Télécharge l’APK ARM64 et l’archive de profils depuis [la publication GitHub](https://github.com/Latsfort/MoteWave/releases/latest). Sur l’AYN Thor, Android doit pouvoir exposer les entrées de la manette au relais. L’association Bluetooth seule ne suffit pas.

## Connecter une manette

1. Ouvre MoteWave et autorise les appareils à proximité. Les notifications servent aux batteries et au contrôle du relais.
2. Pour une nouvelle association, trouve l’adresse Bluetooth de **la console** dans les informations système Android. Dans **Connexion**, active le mode SYNC, saisis l’adresse et enregistre-la. Ne publie pas cette adresse.
3. Appuie sur le bouton rouge SYNC de la Wiimote puis lance la recherche. Choisis la manette correspondante. Associe une seule manette à la fois. Une nouvelle association peut remplacer celle avec la Wii.
4. Si les voyants s’éteignent après l’association, appuie sur A. Essaie **Écouter** ou sélectionne la manette dans les réglages Bluetooth si nécessaire.
5. Connecte J1 avant J2. Pose les manettes à plat, bouton A visible. Touche **Démarrer** et attends trois secondes. Vérifie les appuis et les moteurs dans **Joueurs**.

## Configurer Dolphin

Sauvegarde le dossier utilisateur de Dolphin et quitte le jeu avant toute modification. Utilise l’import de profils de ta version ou copie les fichiers avec Dolphin fermé. Sur Android, l’accès au dossier utilisateur peut nécessiter un PC ou les outils d’import de Dolphin.

- Dans les réglages des sources de manettes, active le client DSU. Ajoute le serveur local nommé exactement `MoteWave`, hôte `127.0.0.1`, port UDP `26760`. L’exemple [DSUClient.ini](../dolphin/Config/DSUClient.ini) contient cette entrée. Conserve les autres serveurs en cas de configuration existante.
- Les fichiers de profils se placent dans `Config/Profiles/Wiimote/` du répertoire utilisateur. Évite de remplacer le dossier Config en entier.
- Dans les entrées Wii, choisis **Emulated Wii Remote** pour chaque place utilisée, puis **More Settings → Profiles**. Charge le numéro du joueur correspondant. Désactive les places inutilisées.

**Version 0.14** — Charge une fois le profil **MoteWave J1 Universal** pour J1 et le numéro correspondant pour chaque autre joueur. Change ensuite de visée dans **Joueurs → Visée**. Le mode automatique privilégie la barre IR, puis MotionPlus, puis l’inclinaison.

Choisis **Barre IR** pour une barre alimentée, **MotionPlus** pour viser sans barre, **Inclinaison** pour incliner la manette ou **Désactivée** pour conserver uniquement les boutons et les gestes. Le choix est mémorisé par identifiant de manette. J3 et J4 ont été testés en simulation.

## Calibrage facultatif

Choisis **Test et calibrage → Calibrer → Mesurer**. Laisse la manette immobile trois secondes. Pour chaque geste, repars à plat, touche **Mesurer**, puis fais le mouvement demandé. L’aperçu affiche le gyro ou la paire IR. A recentre l’aperçu gyro.

Pour ajuster la visée, place-toi à ta distance habituelle. Vise le centre puis les quatre coins dans l’ordre indiqué et presse A à chaque cible. Vérifie le résultat avant **Enregistrer**. **Fermer** annule les mesures en cours. **Retirer** supprime le calibrage et réactive les réglages manuels.

Le calibrage suit la manette si son identifiant Bluetooth est disponible. Les réglages manuels suivent le même identifiant. La 0.14.1 oublie les anciennes inversions par place. Règle-les à nouveau si nécessaire. En mode inclinaison ou sans données gyro, lève la pointe puis incline le bord droit vers le bas. Maintiens chaque position une seconde.

**Joueurs → Détails → Réinitialiser** efface les axes, la visée et le calibrage d’une seule manette. **Effacer les manettes mémorisées** retire les réglages de toutes les manettes et leurs places. **Réglages → Tout réinitialiser** arrête aussi le relais et efface les préférences, y compris l’adresse Bluetooth de la console. Les associations Android et les profils Dolphin restent intacts.

Dans Dolphin, vise le centre et maintiens 1 + 2 une seconde pour recentrer le pointeur gyro. Les touches sont également reçues par le jeu.

## Dépannage

- **Manette associée, aucun bouton** — Vérifie que le relais fonctionne. Si les tentatives de connexion échouent, sauvegarde le jeu et redémarre la console. Essaie de te reconnecter après le démarrage. Un pilote absent ou inaccessible peut empêcher toute utilisation.
- **Sans IR** — La caméra n’a pas pu être ouverte. Recalibrer relance les essais. Essaie le mode gyro avec MotionPlus.
- **Un seul point** — Vérifie l’alimentation de la barre, limite les reflets et essaie à environ deux mètres.
- **Dérive** — Pose la manette quelques secondes, puis recentre-la. Dans Réglages, tu peux choisir un raccourci différent pour J1 et J2 ou désactiver la correction au repos.
- **Vibration sur la mauvaise manette** — Quitte le jeu et reconnecte les Wiimotes dans l’ordre J1 puis J2. Les sorties de Dolphin suivent l’ordre des périphériques Android.
- **Après une veille** — Le relais actif recherche les entrées à nouveau. Réveille la Wiimote avec A. Le système peut demander une reconnexion.
- **Fin de partie** — Touche Arrêter pour libérer les boutons. Les autres applications locales peuvent interroger le relais pendant son activité.
