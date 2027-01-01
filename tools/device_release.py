"""Legacy identity checks. Standalone distribution is disabled."""
import json
import re
import sys
from pathlib import Path

def verify(condition, reason):
    if not condition:
        raise SystemExit(reason)

PUBLIC_HOST_CERT = "b3e4551bee3a815fee6ccde8167b6058df6d8c27d78d7604ea32de6cede1ee9c"

def check_signer(certs, expected):
    verify("android debug" not in certs.lower(), "Debug signing identity is not a release identity")
    verify(expected != PUBLIC_HOST_CERT, "Do not sign Reach with the public host identity")
    verify(re.findall(r"Signer #\d+ certificate SHA-256 digest: ([a-f0-9]{64})", certs) == [expected],
           "Expected one approved signer")

def manifest(apk, tag, expected):
    raise SystemExit("Built-in only: no independent release manifest")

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
