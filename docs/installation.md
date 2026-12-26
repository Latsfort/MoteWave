# Install MoteWave

[Français](installation.fr.md) · [Download the APK and Dolphin profiles](https://github.com/Latsfort/MoteWave/releases/latest)

Install the ARM64 APK on Android 12 or later. MoteWave needs access to the Wii Remote input devices exposed by the Android kernel. The app uses French labels, shown in bold below alongside their English meanings.

## Pair a Wii Remote

1. Open MoteWave and allow Nearby Devices access. Enable notifications to see battery levels and control the relay.
2. Find **your Android device’s Bluetooth address** in Android’s system information. In **Connexion** (Connection), enable SYNC mode, enter the address and tap **Enregistrer l’adresse** (Save address). Keep this address private.
3. Press the remote’s red SYNC button. Tap **Ajouter une Wiimote** (Add a Wii Remote), start the scan and select your remote. Pair one remote at a time. Pairing may replace a previous connection to a Wii console.
4. If the LEDs go out after pairing, press A. If necessary, tap **Écouter** (Listen) or select the remote in Android’s Bluetooth settings while the LEDs flash.
5. Connect player 1 before player 2. Lay the remotes flat with the A buttons facing up. Open **Joueurs** (Players), tap **Démarrer** (Start) and wait three seconds. Check the buttons under **Test et calibrage** (Test and calibration). Tap **Vibrer** (Vibrate) to identify each remote.

## Set up Dolphin

Exit your game and back up Dolphin’s user folder. Use Dolphin’s profile import tools if available. If you copy files manually, close Dolphin first. Android may require a PC to access the user folder.

1. Enable the DSU client in Dolphin’s controller input settings. Name the server exactly `MoteWave`, set the host to `127.0.0.1` and use UDP port `26760`. The [sample DSUClient.ini](../dolphin/Config/DSUClient.ini) shows the entry. Preserve any existing servers.
2. Extract the profile files into `Config/Profiles/Wiimote/` inside Dolphin’s user folder. Keep the rest of your existing configuration.
3. In Wii Input, select **Emulated Wii Remote** for each active player, then **More Settings → Profiles**. Load a matching profile. J1 means player 1, J2 means player 2, and so on. Disable unused slots.

**New in 0.14** — Load **MoteWave J1 Universal** for player 1 and the matching Universal profile for each other player. Switch pointing modes in **Joueurs → Visée** (Players → Pointing). Auto prefers the IR bar, then MotionPlus, then tilt.

Choose **Barre IR** for a powered sensor bar, **MotionPlus** for gyro pointing without a bar, **Inclinaison** for tilt or **Désactivée** to keep buttons and gestures without a pointer. MoteWave remembers the selection by remote identifier. Slots 3 and 4 were tested in simulation.

## Calibrate a remote (optional)

Open **Test et calibrage → Calibrer → Mesurer** (Test and calibration → Calibrate → Measure). Hold the remote still for three seconds. Before each gesture, return to a level position, tap **Mesurer**, then follow the prompt.

With MotionPlus, follow all three prompts. In tilt mode or when gyro data is unavailable, skip the middle gesture and hold each of the other two positions for a second.

| Prompt | Gesture |
| --- | --- |
| Lève la pointe | Raise the front of the remote. |
| Tourne la pointe à droite | Point to the right. |
| Incline le bord droit vers le bas | Roll the remote so its right edge moves down. |

Press A to recenter the gyro preview. To adjust pointing, stand at your usual playing distance and aim at the center, then at each corner in the order shown. Press A at each target.

Check the preview before tapping **Enregistrer** (Save). **Fermer** (Close) cancels the current measurements. **Retirer** (Remove) clears the saved calibration and restores manual settings.

Calibration follows the remote when Android provides a stable Bluetooth identifier. Manual axis settings now follow the same identifier. Version 0.14.1 drops old slot overrides. Reapply any manual inversions once. Without a stable identifier, changes are temporary.

To start over with one remote, open **Joueurs → Détails → Réinitialiser** (Players → Details → Reset). This clears its calibration, axes and pointing mode. **Effacer les manettes mémorisées** (Forget remembered remotes) clears all remote settings and player assignments. **Réglages → Tout réinitialiser** (Settings → Reset all) also stops the relay and clears app preferences, including the console’s Bluetooth address. Android Bluetooth pairings and Dolphin profiles stay intact.

In Dolphin, aim at the center and hold **1 + 2** for one second to recenter gyro pointing. The game also receives those button presses.

## Troubleshooting

| Symptom | What to try |
| --- | --- |
| Paired but no button input | Check that the relay is running. Save your game, restart Android and reconnect after startup. If Android blocks the input devices, pairing alone cannot make them available. |
| **Sans IR** (No IR) | Tap **Recalibrer** (Recalibrate) to retry opening the camera. Use MotionPlus mode if MotionPlus is available. |
| Only one IR point | Check sensor bar power, reduce reflections and try standing about two meters away. |
| Pointer drift | Rest the remote for a few seconds, then recenter. In **Réglages** (Settings), you can change the recenter shortcut for J1 and J2 or disable drift correction. |
| Wrong remote vibrates | Exit the game and reconnect player 1 before player 2. Dolphin follows Android’s device order. |
| Remote stops responding after sleep | Press A to wake it. The relay checks for input devices again, but Android may require reconnection. |

When you finish playing, tap **Arrêter** (Stop) to release the buttons. Other local apps can query the relay while it runs.
