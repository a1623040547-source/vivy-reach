"""Print a Creator device manifest for the exact reviewed, signed GitHub asset."""
import hashlib
import json
import os
import re
import subprocess
import sys
from pathlib import Path

def verify(condition, reason):
    if not condition:
        raise SystemExit(reason)

def manifest(apk, tag, expected):
    tools = Path(os.environ["ANDROID_HOME"]) / "build-tools" / os.getenv("BUILD_TOOLS", "36.0.0")
    def run(tool, *args):
        return subprocess.check_output([tools / tool, *args], text=True)
    verify(re.fullmatch(r"[a-zA-Z0-9][a-zA-Z0-9._-]{0,79}", tag), "Invalid tag")
    verify(re.fullmatch(r"[a-zA-Z0-9][a-zA-Z0-9._-]{0,90}\.apk", apk.name), "Invalid asset name")
    verify(0 < apk.stat().st_size <= 128 * 1024**2, "Invalid size")
    certs = run("apksigner", "verify", "--print-certs", apk)
    verify("Android Debug" not in certs, "Debug signing identity is not a release identity")
    verify(re.findall(r"Signer #\d+ certificate SHA-256 digest: ([a-f0-9]{64})", certs) == [expected],
           "Expected one approved signer")
    badging = run("aapt2", "dump", "badging", apk)
    revision = re.search(r"package: name='dev.reach' versionCode='([1-9][0-9]*)' versionName='1\.0\.0'", badging)
    verify(revision and "application-debuggable" not in badging, "Wrong package, version or build type")
    tree = run("aapt2", "dump", "xmltree", apk, "--file", "AndroidManifest.xml")
    activities = re.findall(r"(?ms)^( +)E: activity .*?(?=^\1E: |\Z)", tree)
    verify(len(activities)==1 and '="dev.reach.Home"' in tree, "Expected only Reach Home")
    home = tree.split('="dev.reach.Home"', 1)[1].split("E: service",1)[0]
    verify(re.search(r'android:exported\([^)]*\)=true', home.split("E:", 1)[0]),
           "Reach entry must be exported")
    verify(any('="app.vivy.action.OPEN_V1"' in group and '="android.intent.category.DEFAULT"' in group
               for group in home.split("E: intent-filter")[1:]), "Missing default Vivy entry")
    metadata = [part.split("E:", 1)[0] for part in home.split("E: meta-data")[1:]]
    verify(any('="app.vivy.id"' in part and '="reach"' in part for part in metadata) and
           any('="app.vivy.localSession"' in part and re.search(r'android:value\([^)]*\)=true', part)
               for part in metadata),
           "Missing app metadata")
    return dict(id="reach", runtime="device", hostApi=1, package="dev.reach",
                versionCode=int(revision[1]), signerSha256=expected, bytes=apk.stat().st_size,
                tag=tag, asset=apk.name, sha256=hashlib.sha256(apk.read_bytes()).hexdigest())

def check_update(previous, current):
    for key in ("id", "runtime", "hostApi", "package", "signerSha256"):
        verify(previous.get(key) == current[key], "Incompatible update: " + key)
    verify(current["versionCode"] > previous["versionCode"], "Increment versionCode")
    verify(current["tag"] != previous["tag"], "Use a new release tag")

if __name__ == "__main__":
    verify(len(sys.argv) in (4, 5), "Usage: device_release.py APK TAG APPROVED_CERT_SHA256 [PREVIOUS_MANIFEST]")
    current = manifest(Path(sys.argv[1]), sys.argv[2], sys.argv[3])
    if len(sys.argv) == 5:
        check_update(json.loads(Path(sys.argv[4]).read_text()), current)
    print(json.dumps(current, indent=2))
