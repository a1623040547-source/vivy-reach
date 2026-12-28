# Reach for Vivy

Reach lets a Vivy chat interact with visible Android controls on a device you own. You choose the apps, buttons, fields and duration. The Vivy Skill handles chat requests. A separate Android app checks permissions and performs each action.

**Use an unlocked Android 14+ test device without personal data.** Visible labels and the approved scope can reach the configured model and remain in chat history. Avoid accounts, messaging, financial apps, authentication and system permissions. Filtering can miss sensitive text.

| Mode | Transport | Approval |
| --- | --- | --- |
| Same device | Local Android IPC, no listening port | Choose a scope for 1, 4 or 8 hours. |
| Second device | Private IPv4 network with pinned TLS 1.3 | Confirm each step on the target for up to 15 minutes. |

[Skill source](application/skills/reach/) · [Install from a project chat](INTEGRATION.md)

## Try the sample

1. [Build and install](INTEGRATION.md) the Android app, offline samples and Vivy Skill. The standard build needs no Shizuku service.
2. Open **Skills → Reach → 选择应用并授权** in Vivy. Enable Reach in Android Accessibility settings yourself, read the disclosure and return. Stop if device policy blocks access.
3. Select only `dev.sample.amber`. Allow the button `Show color` and the field `Color` for one hour. Empty lists deny those writes. Multiple names are comma-separated, case-insensitive full labels shared by all selected apps.
4. In chat, ask “Open the only approved app, enter Maple in Color, tap Show color and verify the result.” Check for **Color Maple** on the [sample screen](evidence/maple630.png), then return to the [conversation](evidence/model630.png). A request receipt alone cannot establish the result.
5. Tap **Reach · 停止** to end access. Turning off the display, losing the service or ending the process also ends the grant. Unlocking will not resume it. Disable the Accessibility service separately in Android settings when finished.

Authorized chats in the same Vivy process share the grant. **管理或续时** adds an hour without expanding its scope. Choosing apps again ends the old grant. Cancelling a chat or losing the network may leave an issued request pending. Stop it on the target device.

## Second device

Launch Reach directly on the target, choose the apps and open a short session. Use only a trusted LAN or private VPN. Keep TCP 47831 off the public internet. In Vivy, expand **另一台手机** and enter the address, full fingerprint and temporary passphrase shown by Reach. Keep pairing details out of chat and logs. Verify the app and action on the target before approving each request. Stop there if uncertain.

[Integration and limits](INTEGRATION.md) · [Optional Shizuku checks](SHIZUKU.md) · [Testing](QA.md) · [License](LICENSE) · [Notices](NOTICE.md)

For private testing with consent. This project makes no claim of eligibility for Google Play distribution. Review the [Accessibility API policy](https://support.google.com/googleplay/android-developer/answer/10964491?hl=en).

## License

Original work is available under [MITNC-1.0](LICENSE). It excludes certain parties and is not OSI-approved. Third-party terms still apply.
