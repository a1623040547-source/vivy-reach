"""Offline release contract check. Use only an unsigned local release APK."""
from pathlib import Path
import os
import re
import subprocess
import sys
import tempfile
from device_release import manifest, check_update, check_signer, PUBLIC_HOST_CERT

def reject(fn, *args):
    try:
        fn(*args)
    except SystemExit:
        return
    raise AssertionError("Unsafe release accepted")

with tempfile.TemporaryDirectory() as folder:
    apk = Path(folder) / "test.apk"
    key = Path(folder) / "test.jks"
    signer = Path(os.environ["ANDROID_HOME"]) / "build-tools" / os.getenv("BUILD_TOOLS", "36.0.0") / "apksigner"
    subprocess.run(["keytool", "-genkeypair", "-alias", "test", "-keystore", key,
                    "-storepass", "fixture", "-keyalg", "RSA", "-validity", "1",
                    "-dname", "CN=Disposable Test"], check=True)
    subprocess.run([signer, "sign", "--ks", key, "--ks-pass", "pass:fixture",
                    "--out", apk, sys.argv[1]], check=True)
    certs = subprocess.check_output([signer, "verify", "--print-certs", apk], text=True)
    digest = re.search(r"certificate SHA-256 digest: ([0-9a-f]{64})", certs)[1]
    reject(check_signer, certs.replace(digest, PUBLIC_HOST_CERT), PUBLIC_HOST_CERT)
    reject(check_signer, certs + "\nSigner #1 certificate DN: CN=Android Debug", digest)
    current = manifest(apk, "test-current", digest)
    assert len(current) == 10 and current["runtime"] == "device"
    reject(manifest, apk, "test-current", "0" * 64)
    previous = dict(current, tag="test-old", versionCode=current["versionCode"] - 1)
    check_update(previous, current)
    for mismatch in (dict(package="dev.other"), dict(signerSha256="0"*64),
                     dict(versionCode=current["versionCode"]), dict(tag=current["tag"])):
        reject(check_update, dict(previous, **mismatch), current)
    print("Device manifest and update contract passed", current["versionCode"])
