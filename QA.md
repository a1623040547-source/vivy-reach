# Testing Reach

Use an empty Android 15 ARM64 API 35 emulator and the [sample apps](INTEGRATION.md). HOST points to Vivy `af91ac2` (629.1), J to org.json 20240303, APK to the base host and INSTALLED to the updated APK or a ZIP containing its extracted assets/source.json. Check the installation through Creator and inspect the active grant on the device.

```sh
python3 tools/package.py --check
node tools/contract.cjs "$HOST"
python3 -B tools/check_catalog.py "$HOST"
python3 "$HOST/bench/skill_discovery.py" "$J" "$APK" dist/reach_shizuku.patch.txt
python3 "$HOST/bench/skill_discovery.py" "$J" "$APK" dist/reach.patch.txt "$INSTALLED"
```

## Local model

On an isolated Mac, use MLX, mlx_lm, local Qwen3 4B quantized WEIGHTS and the host's bench/local-mlx.py. Use disposable certificates only. Never connect personal chats or accounts.

```sh
umask 077
mkdir -p .lab
openssl req -newkey rsa:2048 -x509 -nodes -days 2 -subj /CN=10.0.2.2 -addext subjectAltName=IP:10.0.2.2 -keyout .lab/qa.key -out .lab/qa.crt
openssl x509 -in .lab/qa.crt -outform DER | shasum -a 256
python3 -B tools/model_probe.py "$HOST" "$WEIGHTS" .lab/qa.crt .lab/qa.key >.lab/model.log
```

Create a test Custom connection to `https://10.0.2.2:39739/v1/chat/completions`, model Qwen3, a dummy credential and the certificate digest in Advanced. Start a fresh chat for each case. Follow the [Maple task](README.md) and inspect the target independently. Validate a single trace with `python3 tools/check_model.py .lab/model.log Maple`.

The test adapter narrows the prompt, exposes gestures separately and binds generated IDs and the latest revision. The model chooses the app, actions, nodes and text. This tests real execution with assisted tool selection. It does not test unassisted discovery. Earlier attempts fabricated a lookup ID and reused stale nodes. Keep both failure cases and reject stale writes.

## Scripted transport

Use separate test keys and the matching loopback certificate. Set the host path in the final command.

```sh
umask 077
mkdir -p .lab
openssl req -newkey rsa:2048 -x509 -nodes -days 2 -subj /CN=127.0.0.1 -addext subjectAltName=IP:127.0.0.1 -keyout .lab/qa.key -out .lab/qa.crt
openssl x509 -in .lab/qa.crt -outform DER | shasum -a 256
adb -s "$SERIAL" reverse tcp:39738 tcp:39738
python3 -B tools/chat_probe.py "$HOST" .lab/qa.crt .lab/qa.key
```

Use `--drop-once` with `adb -s "$SERIAL" reverse tcp:39738 tcp:39740` for a disconnect. Send once. Run `python3 tools/check_chat.py TRACE --drop-once` on the isolated trace. Check for duplicate writes. Stop providers, remove test connections, forwarding and keys, and revoke system grants after testing.

## Reference evidence for 0.3.0

- [Import](evidence/import629.png) on a fresh emulator produced local build 630. All 313 embedded entries matched. SHA-256 for assets/source.json was `9da8de0d1a7f739948bbce66c1fd829f999c5721e05b7bd653e54e1e8dd5e952`. An older interrupted emulator could not reread the source after restart. Recovery there remains unresolved.
- The [Amber grant](evidence/grant630.png) allowed Color and Show color for one hour. Seven calls covered session, launch, observation, input, observation, click and verification. The [result label](evidence/maple630.png) displayed Color Maple. The [chat reply](evidence/model630.png) incorrectly called it field content. [Stop](evidence/stopped630.png) returned inactive without exposing stale scope.
- The [enhanced Jade grant](evidence/enhanced630.png) had no writable controls and reported missing Shizuku. [Reboot](evidence/reboot630.png) cleared the grant without replay. The [optional guide](evidence/guide630.png) installed separately.
- Physical devices, PIN lock, commercial apps, multi-hour load, two-device operation and active Shizuku recovery remain outside this model run.

Historical controller instrumentation and scripted results are preserved at [0.1](https://github.com/a1623040547-source/vivy-reach/blob/3a90525a5d9e1507f4c4feb79c9c5a09d3313515/QA-0.1.md) and [0.2](https://github.com/a1623040547-source/vivy-reach/blob/3a90525a5d9e1507f4c4feb79c9c5a09d3313515/QA.md).
