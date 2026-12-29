# Reach

Reach is a standalone Android app for inspecting and operating visible controls on a phone you own. A compatible Vivy chat can ask Reach to launch an approved app, observe visible labels, scroll, tap a named button or fill a named field. You choose the scope in Reach.

**Use an unlocked Android 14+ test phone without personal data.** Visible labels, selected apps and allowed controls can reach your model provider and remain in chat history. Filtering can miss sensitive content. Avoid accounts, purchases, messaging, authentication and system permissions.

## Install

Use a [reviewed release](https://github.com/a1623040547-source/vivy-reach/releases) of the standard app (`dev.reach`). A host with device-release support can also inspect the repository at a pinned release commit. Check the publisher, digest and device app identity, then complete Android installation yourself. If there is no signed release and matching device manifest yet, use the [source build guide](INTEGRATION.md) on a clean test device.

Older revisions offered a source patch for Vivy and required a separate phone app. Keep an existing installation intact if the signing identity differs. A built-in Skill with the same ID can prevent discovery. Resolve that conflict in Vivy before binding. Opening Reach alone never grants access.

## Try a local task

1. In Vivy, select the installed Reach app and verify the binding. Start a task that requires Reach. A launch-only host cannot establish a control session.
2. Read the disclosure in Reach. Enable the service in Android Accessibility settings yourself and return. Stop if device policy blocks the service.
3. Select only the offline sample `dev.sample.amber`. Allow the button `Show color` and field `Color` for one hour. Empty lists deny those writes. Full labels are case insensitive and apply across selected apps.
4. Return to Vivy. Ask it to enter Maple in Color, tap Show color, then verify **Color Maple** on the sample screen. A submitted action alone does not prove the result.
5. Tap **Reach · Stop** to end access. Use **Turn off Accessibility for Reach** to disable the service. Screen off, loss of the service or process death also ends the session.

Local actions use Android IPC without a network listener. For a separate remote session, open Reach directly on the target phone. This app provides the target service only. The earlier in-host pairing client is available in Git history at `408ca58`. Remote use requires a separate compatible client on a trusted private network. Confirm each action on the target for up to 15 minutes. Keep TCP 47831 private and never paste pairing details into a chat.

[Integration](INTEGRATION.md) · [Verification](QA.md) · [Optional enhancement](SHIZUKU.md) · [License](LICENSE) · [Notices](NOTICE.md)

Original work uses MITNC-1.0, a custom license with eligibility restrictions. Review Android's [Accessibility API policy](https://support.google.com/googleplay/android-developer/answer/10964491?hl=en) before distribution.
