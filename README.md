![MoteWave](docs/motewave.svg)

# MoteWave

Use real Wii Remotes with Dolphin on Android over built-in Bluetooth. MoteWave reads buttons and motion sensors through Android’s Wii Remote driver and sends them to Dolphin on the same device.

**[Download the APK](https://github.com/Latsfort/MoteWave/releases/download/v0.14.1/MoteWave-0.14.1.apk)** · [Dolphin profiles](https://github.com/Latsfort/MoteWave/releases/download/v0.14.1/MoteWave-Dolphin-0.14.1.zip) · [Installation guide](docs/installation.md) · [Build from source](BUILD.md) · [Français](README.fr.md)

**New in 0.14** — Load **MoteWave J1 Universal** for player 1 and the matching Universal profile for each other player. Switch pointing modes in **Joueurs → Visée** (Players → Pointing). Auto prefers the IR bar, then MotionPlus, then tilt.

## Compatibility

Two players tested Wii Sports on an **AYN Thor Pro running Android 13** without root or a DolphinBar. These hardware tests took place before the project changed its name from WiiLien to MoteWave.

The APK targets ARM64 devices running Android 12 or later. Your device needs a compatible kernel driver that lets apps read Wii Remote input events. Bluetooth pairing can succeed even when Android blocks sensor access. The app interface is in French. The [English guide](docs/installation.md) explains the on-screen labels.

| Feature | What you need |
| --- | --- |
| Buttons, motion and MotionPlus | Access to the corresponding Android input devices |
| Infrared pointing | A working remote camera and a powered sensor bar with two visible points |
| Gyro pointing | MotionPlus, a gyro profile and occasional recentering |
| Multiplayer | Two physical remotes tested, four player slots available |
| In-game rumble | Android vibration outputs for players 1 and 2. Connect player 1 first. |
| Optional calibration | A stable Bluetooth identifier lets settings follow the remote between sessions |

MoteWave does not support the remote’s speaker or Nunchuk accessories. The download includes no games, firmware or emulator.

## English quick start

1. Install the signed APK and grant Nearby Devices access. Notifications show battery levels.
2. Open **Connexion** (Connection) and [pair a remote](docs/installation.md#pair-a-wii-remote) using the red SYNC button. Press A to wake an already paired remote.
3. Place the remotes face up. Tap **Joueurs → Démarrer** (Players → Start) and wait three seconds.
4. Back up your Dolphin settings. Import the [profiles](dolphin/Config/Profiles/Wiimote) and enable a DSU server named `MoteWave` at `127.0.0.1:26760`.
5. Select an emulated Wii Remote for each player. Load the matching **Universal** profile from the 0.14 ZIP. Press **1 + 2** to recenter gyro pointing.
6. Keep the relay active while playing. Tap **Arrêter** (Stop) when you finish to return control of the buttons to Android.

## Upgrading from WiiLien

Install the signed APK over WiiLien to keep your settings. The Android package name remains `fr.thor.wiilien`. For the new pointing modes, select the Universal profiles and use the matching MoteWave server name.

## Privacy

The relay listens on UDP at `127.0.0.1:26760`. Other apps on the same device can read the stream while the relay is active. MoteWave stores Bluetooth addresses, preferences and calibration data locally. Review diagnostic logs before sharing them. You can turn off automatic PIN responses for remembered remotes in Settings.

MoteWave is an independent project with no affiliation with Nintendo, AYN or the Dolphin Emulator project.
