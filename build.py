"""Build MoteWave on Windows with Python 3.10+, JDK 17, Android SDK 35 and Zig 0.13."""
from pathlib import Path
import hashlib
import os
import secrets
import subprocess as sp
import sys
import zipfile

root = Path(__file__).resolve().parent
app = root / "app"
out = root / "dist"
out.mkdir(exist_ok=True)
os.chdir(out)
jdk = Path(os.environ["JAVA_HOME"]) / "bin"
sdk = Path(os.environ["ANDROID_SDK_ROOT"])
tools = Path(os.environ.get("ANDROID_BUILD_TOOLS", sdk / "build-tools/35.0.0"))
jar = Path(os.environ.get("ANDROID_JAR", sdk / "platforms/android-35/android.jar"))
version = "0.14.1"

def run(exe, *args):
    folder = tools if exe in ("zipalign", "aapt2") else jdk
    sp.run([folder / (exe + ".exe"), *args], check=True)

def compile_java(folder, *names):
    run("javac", "-encoding", "UTF-8", "--release", "8", "-cp", jar, "-d", folder, *names)

compile_java("tests", *(app / (n + ".java") for n in ("Test", "Aim", "AimTest", "RemotePrefs", "RemotePrefsTest", "IrPair", "Pad", "Cal", "Pin")))
run("java", "-cp", "tests", "fr.thor.wiilien.Test")
if "--test" in sys.argv:
    sys.exit(0)

sp.run([sys.executable, app / "compile_native.py"], check=True)
compile_java("classes", *(p for p in app.glob("*.java") if not p.name.endswith("Test.java")))
run("java", "-cp", tools / "lib/d8.jar", "com.android.tools.r8.D8", "--min-api", "31",
    "--lib", jar, *Path("classes").rglob("*.class"))
run("aapt2", "compile", "--dir", app / "res", "-o", "assets.zip")
run("aapt2", "link", "assets.zip", "-I", jar, "--manifest", app / "AndroidManifest.xml", "-o", "base.apk")
with zipfile.ZipFile("base.apk", "a") as z:
    z.write("classes.dex")
    z.write(app / "libwiibuttons.so", "lib/arm64-v8a/libwiibuttons.so", compress_type=zipfile.ZIP_DEFLATED)
run("zipalign", "-f", "4", "base.apk", "aligned.apk")

keys = Path(os.environ.get("MOTEWAVE_SIGNING_DIR", root / ".signing"))
keys.mkdir(exist_ok=True)
key, password = keys / "key.p12", keys / "secret"
if not key.exists():
    if "MOTEWAVE_SIGNING_DIR" in os.environ:
        raise FileNotFoundError("No existing signing key in MOTEWAVE_SIGNING_DIR")
    password.write_text(secrets.token_hex(24))
    run("keytool", "-genkeypair", "-keystore", key, "-storepass:file", password,
        "-alias", "motewave", "-dname", "CN=MoteWave local build", "-keyalg", "RSA",
        "-keysize", "3072", "-validity", "7300")
apk = Path(f"MoteWave-{version}.apk")
signer = ["-jar", tools / "lib/apksigner.jar"]
run("java", *signer, "sign", "--ks", key, "--ks-pass", "file:" + str(password),
    "--v4-signing-enabled", "false", "--out", apk, "aligned.apk")
run("java", *signer, "verify", "--verbose", apk)
run("aapt2", "dump", "badging", apk)
profiles = Path(f"MoteWave-Dolphin-{version}.zip")
with zipfile.ZipFile(profiles, "w", zipfile.ZIP_DEFLATED) as z:
    z.write(root / "dolphin/Config/DSUClient.ini", "Config/DSUClient.ini")
    for p in sorted((root / "dolphin").rglob("*Universal.ini")):
        z.write(p, p.relative_to(root / "dolphin"))
Path("SHA256SUMS.txt").write_text("".join(
    f"{hashlib.sha256(p.read_bytes()).hexdigest()}  {p.name}\n" for p in (apk, profiles)), encoding="ascii")

