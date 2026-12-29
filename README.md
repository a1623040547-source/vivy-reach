# Reach

Reach is a standalone Android app for inspecting and operating visible controls on a phone you own. A compatible Vivy chat can ask Reach to launch an approved app, observe visible labels, scroll, tap a named button or fill a named field. You choose the scope in Reach.

**Use an unlocked Android 14+ test phone without personal data.** Visible labels, selected apps and allowed controls can reach your model provider and remain in chat history. Filtering can miss sensitive content. Avoid accounts, purchases, messaging, authentication and system permissions.

## Install

In a Vivy build that supports device apps, ask to install Reach from [this repository](https://github.com/a1623040547-source/vivy-reach). Check the app identity and complete installation in Android. Alternatively, install the [standard APK](https://github.com/a1623040547-source/vivy-reach/releases/download/v1.0.0-r11/Reach-1.0.0-r11.apk) on the same device. Open Applications in Vivy to check the binding. Opening the app grants no access.

The [device manifest](application/skills/reach/skill.json) pins the package, signing certificate and file digest. Updates replace only `dev.reach`. Removing it in Android ends access. Neither operation rebuilds Vivy.

**Existing users.** A host with the original source extension needs a one-time migration. A compatible host can retire an unchanged copy after verifying the installed app. Keep local edits and resolve conflicts first. Android cannot update a debug-signed installation with the release certificate. Keep that installation intact until you have decided how to preserve its data. Permissions never transfer.

## Try a local task

1. In Vivy, select the installed Reach app and verify the binding. Start a task that requires Reach. A launch-only host cannot establish a control session.
2. Read the disclosure in Reach. Enable the service in Android Accessibility settings yourself and return. Stop if device policy blocks the service.
3. Select only the offline sample `dev.sample.amber`. Allow the button `Show color` and field `Color` for one hour. Empty lists deny those writes. Full labels are case insensitive and apply across selected apps.
4. Return to Vivy. Ask it to enter Maple in Color, tap Show color, then verify **Color Maple** on the sample screen. A submitted action alone does not prove the result.
5. Tap **Reach · Stop** to end access. Use **Turn off Accessibility for Reach** to disable the service. Screen off, loss of the service or process death also ends the session.

Local actions use Android IPC without a network listener. For a separate remote session, open Reach directly on the target phone. This app provides the target service only. The earlier in-host pairing client is available in Git history at `408ca58`. Remote use requires a separate compatible client on a trusted private network. Confirm each action on the target for up to 15 minutes. Keep TCP 47831 private and never paste pairing details into a chat.

[Integration](INTEGRATION.md) · [Verification](QA.md) · [Optional enhancement](SHIZUKU.md) · [License](LICENSE) · [Notices](NOTICE.md)

Original work uses MITNC-1.0, a custom license with eligibility restrictions. Review Android's [Accessibility API policy](https://support.google.com/googleplay/android-developer/answer/10964491?hl=en) before distribution.
