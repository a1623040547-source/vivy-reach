"""Offline release contract check. No device access required."""
from pathlib import Path
import json
import xml.etree.ElementTree as ET
from device_release import manifest, check_signer, PUBLIC_HOST_CERT

def reject(fn, *args):
    try:
        fn(*args)
    except SystemExit:
        return
    raise AssertionError("Unsafe release accepted")

root = Path(__file__).resolve().parents[1]
policy = json.loads((root / "distribution.json").read_text())

def validate(record, android=None, outputs=()):
    if record != {"id":"reach","distribution":"builtin","available":False,"legacyPackage":"dev.reach"}:
        raise SystemExit("Unexpected capability or release declaration")
    if any(p.suffix in (".apk",".aab") for p in outputs):
        raise SystemExit("Unexpected standalone artifact")
    if android is not None:
        key = "{http://schemas.android.com/apk/res/android}name"
        if any(node.get(key) == "android.intent.category.LAUNCHER" for node in ET.parse(android).iter("category")):
            raise SystemExit("Unexpected launcher entry")

validate(policy, outputs=list(root.glob("release/**/*")))
assert not (root / "application/skills/reach/skill.json").exists()
old = json.loads((root / "tests/fixtures/legacy-device.json").read_text())
reject(validate, old)
reject(validate, dict(policy, available=True))
reject(validate, policy, root / "phone/src/main/AndroidManifest.xml")
reject(validate, policy, None, [Path(old["asset"])])
reject(manifest, Path(old["asset"]), old["tag"], old["signerSha256"])
reject(check_signer, "", PUBLIC_HOST_CERT)
print("Reserved built-in: legacy catalog, false availability, launcher, APK and release rejected")
