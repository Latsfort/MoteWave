# Build on Windows

Use Python 3.10 or later, JDK 17, Android SDK Platform 35, Android Build Tools 35.0.0 and Zig 0.13.0. No Gradle project is required. Run from the repository root in PowerShell.

```powershell
$env:JAVA_HOME = 'C:\path\to\jdk-17'
$env:ANDROID_SDK_ROOT = "$env:LOCALAPPDATA\Android\Sdk"
python -m pip install --target app/zigpkg ziglang==0.13.0
python build.py --test
python build.py
```

Set `ZIG_EXE`, `ANDROID_JAR` or `ANDROID_BUILD_TOOLS` to absolute paths if using other installation layouts. The build runs the Java tests, compiles the arm64 input helper, creates and signs the APK, verifies its signature and bundles the Dolphin profiles in `dist/`.

A local build generates a private signing key and password in `.signing/`. Keep both private and backed up. For a pre-existing signing identity, set `MOTEWAVE_SIGNING_DIR` to a directory containing `key.p12` and `secret`. A self-signed build cannot replace a release signed with another key. Uninstalling clears app data.

## Layout

- `app/Bridge.java` handles Android input devices, reconnection, notifications and local UDP.
- `app/Pad.java`, `Cal.java` and `IrPair.java` process motion, calibration, IR and DSU packets.
- `app/Main.java`, `Desk.java`, `Remote.java` and `Wizard.java` implement the French UI.
- `app/buttons.c` provides the Android arm64 input ioctls. The link-time stub in `compile_native.py` is never packaged.
- `app/Test.java` checks synthetic samples, slot isolation, button mapping and packet integrity. Hardware tests still require a compatible console and remotes.
- `dolphin/Config` contains example controller profiles and the local DSU client entry.

The Android package name and JNI symbols retain the original WiiLien identifier for update compatibility.
