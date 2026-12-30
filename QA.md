# Release checks

1. Build and lint the standard release following [Integration](INTEGRATION.md). Inspect package, adaptive icon, exported activity, metadata, protected Accessibility service, status service and requested permissions. Standard Reach must contain no Shizuku dependency.
2. Run `python3 tools/test_device_release.py "$UNSIGNED_APK"`. The offline fixture creates a disposable certificate and temporary APK, then discards both. It tests metadata and update policy only. It never establishes a release identity.
3. Check the signed asset against the approved fingerprint. Compare its size and SHA-256 with the device manifest and public download. Refuse a signer change, a lower or equal revision, or an ambiguous installed ID. Never replace an unrelated installation.
4. On an isolated Android 14+ test device use a host with device import and local session support. Check repository inspection, Android confirmation, binding, launcher icon, plain opening, authorization and cancellation. Verify that a denied request does not retry. Use the sample task in the README and observe the resulting control. Test an unselected app, a disallowed label, stale UI, locked screen, process loss and explicit stop. Check that none can continue the previous authorization.
5. On a separate, clean test installation, use the optional sample and phone instrumentation with a trusted private network. Confirm remote actions manually. Never automate Accessibility consent. Separate fixture evidence, model responses and device observations.

Historical screenshots under `evidence/` predate the standalone release flow. They do not certify this revision.

## Optional offline image check

Use [MaaFramework](https://github.com/MaaXYZ/MaaFramework/tree/v6.0.0) on a QA workstation to check a visible outcome. This tool has no device connection. It accepts PNG files from a disposable test environment, never a live display. Do not use personal screenshots.

Capture a reference result, a fresh successful repeat, the unchanged screen, a near miss and an unrelated screen. Keep orientation, density, locale, display and font size fixed. Measure the rectangle around the **result**, excluding the input field. For the sample at 1080 × 2340 and 440 dpi, the result was at left 24, top 416, width 260, height 53. Adjust to the actual screen.

```sh
python3 -m venv /tmp/reach-qa-env
/tmp/reach-qa-env/bin/python -m pip install --only-binary=:all: maafw==6.0.0 Pillow
/tmp/reach-qa-env/bin/python tools/check_frames.py maple.png --region 24 416 260 53 \
    --hit repeat.png --miss ready.png short.png other.png
```

Use a separate frame with “Color Map” for short.png. At a threshold of 0.70 this near miss matched “Color Maple” in our sample. At 0.95 it was correctly rejected. Recalibrate against negative examples for each new target. A successful recognition job can report a miss. Inspect the hit flag and check actual text where available.

For the Applications list, use the Reach row as the reference, a return and a reinstall as hits, and the removed state as a miss. Compare the installed host digest before and after. Keep the chat receipt and the target application's state separately. A visual match cannot identify who performed an action or establish authorization.

Run `python3 tools/test_picker.py` with JDK 17+ for the app picker lifecycle. This exercises the actual dialog callbacks and revocation method with simulated Android views and tasks. On an authorized test device, cancel a changed selection and verify the same session still responds. Save a different scope and verify the old session is revoked without automatically authorizing the new scope.
