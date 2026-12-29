# Standalone integration

Use JDK 17, Gradle 8.13, Android SDK 36 and Build Tools 36.0.0. Set ANDROID_HOME. Run from this repository.

```sh
gradle --max-workers 1 :phone:assembleRelease :phone:lintRelease
```

The output in `phone/build/outputs/apk/release/` is unsigned. Keep keys and binaries outside version control. The sample apps are optional, built with `:sample:assembleDebug` and used only on clean test devices.

## Device contract

The launcher and the single exported `app.vivy.action.OPEN_V1` entry use `dev.reach.Home`. The activity declares the ID `reach` and local session support. A plain open presents guidance. A compatible host uses an explicit start-for-result with a live `reach.return` Messenger. Reach checks the calling package, binds the control endpoint to its UID and requires visible consent. Package identity alone cannot authenticate a publisher. Verify the installed Vivy build separately.

The exported `STATUS_V1` service accepts a one-shot request from the host UID. It reports readiness or setup required. This response and the activity result never convey a grant. AccessibilityService requires Android's BIND_ACCESSIBILITY_SERVICE permission. Session scope is in memory. A local request must use the active UID and session. Revocation, expiry or Binder loss invalidates it. After an uncertain result, observe the target before deciding whether another action is needed.

## Prepare a release

Review an unsigned candidate, then have the release owner sign it with the approved private Reach identity outside this checkout. Preserve the package, activity, ID and signer across updates. Increment the version code. Never use a development or Vivy host identity. The device manifest belongs at `application/skills/reach/skill.json` in the release commit. There is no host patch.

```sh
python3 tools/device_release.py "$APK" "$TAG" "$REACH_CERT_SHA256" "$PREVIOUS_MANIFEST" > "$STAGING/skill.json"
```

Omit the final argument for the first public release. Use a fresh external staging directory. Only after successful validation, review and copy the generated file into the release commit. The tag must point to that commit, with the exact APK filename and bytes as a release asset in the same repository. Verify the public download and installation on a clean test phone before announcing availability. See [QA](QA.md).
