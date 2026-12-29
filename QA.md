# Release checks

1. Build and lint the standard release following [Integration](INTEGRATION.md). Inspect package, adaptive icon, exported activity, metadata, protected Accessibility service, status service and requested permissions. Standard Reach must contain no Shizuku dependency.
2. Run `python3 tools/test_device_release.py "$UNSIGNED_APK"`. The offline fixture creates a disposable certificate and temporary APK, then discards both. It tests metadata and update policy only. It never establishes a release identity.
3. Check the signed asset against the approved fingerprint. Compare its size and SHA-256 with the device manifest and public download. Refuse a signer change, a lower or equal revision, or an ambiguous installed ID. Never replace an unrelated installation.
4. On an isolated Android 14+ test device use a host with device import and local session support. Check repository inspection, Android confirmation, binding, launcher icon, plain opening, authorization and cancellation. Verify that a denied request does not retry. Use the sample task in the README and observe the resulting control. Test an unselected app, a disallowed label, stale UI, locked screen, process loss and explicit stop. Check that none can continue the previous authorization.
5. On a separate, clean test installation, use the optional sample and phone instrumentation with a trusted private network. Confirm remote actions manually. Never automate Accessibility consent. Separate fixture evidence, model responses and device observations.

Historical screenshots under `evidence/` predate the standalone release flow. They do not certify this revision.
