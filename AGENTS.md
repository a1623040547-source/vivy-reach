# Working on Reach

Work on dev in a separate checkout. Check local changes first. Use a read-only host clone and an isolated build. Follow [integration boundaries](INTEGRATION.md).

Test only on your own clean devices. Verify the AVD and target an explicit serial. Never automate credentials, pairing, protected content, unlocking or system consent. Leave authorization databases alone. Revoke access in Settings and stop test providers after each run.

Only enhanced may depend on Shizuku. Keep both normal modes independent. Do not add arbitrary commands, paths or Binder forwarding. Stop on denial. Never replay an uncertain write.

Use one Gradle worker. Generate a device manifest only from a reviewed, approved signed release. Verify the installed source and follow [QA](QA.md) through Skills, Android authorization, chat and the target screen. Report protocol, model and device outcomes separately. Review licenses and staged paths. Exclude certificates, APKs, real chats and personal logs.
