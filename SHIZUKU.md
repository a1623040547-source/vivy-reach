# Optional Shizuku integration

The enhanced executor adds a manual screen-size check. Ordinary Reach actions work without it. The [official manager](https://shizuku.rikka.app/download/) and service are separate. Granting Shizuku access confers broader shell privileges than this check uses. Trust both the code and the manager before proceeding.

## Install on a test device

```sh
gradle --max-workers 1 :enhanced:assembleDebug
adb -s "$SERIAL" install -r enhanced/build/outputs/apk/debug/enhanced-debug.apk
python3 tools/check_apks.py
```

The enhanced build replaces the standard executor and interrupts active tasks. Debug version codes are 5 and 4 respectively. To return, build the standard variant with the same signature and a compatible version code. Preserve user data.

Follow the [official setup](https://shizuku.rikka.app/guide/setup/) on your own trusted device. Keep pairing codes within the official flow. Respect device restrictions. Open **Shizuku · 可选增强与服务状态** in Reach. When connected, request access manually through Shizuku. A denial ends the request. Recheck service availability after reboot.

On the unlocked phone, choose **只读检查 · 屏幕尺寸**. Revoke Shizuku access separately from Accessibility and turn off debugging when finished.

## Runtime limits

The enhanced build disables Sui auto-initialization, requires UID 2000 and service API 13 or later, and receives Binder through a protected provider. A temporary UserService runs only `/system/bin/wm size` with a three-second limit and eight-second outer timeout. Leaving the page, disconnection or completion unbinds it. Results stay on the device.

During a local grant, `session` or `lookup` may include `data.shizuku` with missing, offline, update, unsupported, permission, denied or ready. Standard builds omit the field. The Agent cannot open a permission prompt or execute the command. Prior emulator testing covered a missing service only. Live Shizuku authorization, recovery and execution remain unverified.
