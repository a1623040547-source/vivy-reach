# Reach 0.1.0 验证记录

**目标**　用户从 Vivy Skills 配对无敏感数据的 Android，回聊天要求查看样例、输入颜色、点击、滚动并切到另一应用。用户在执行手机逐项授权。操作完成需有应用可见结果。

**反例**　未授权包、范围外前台、拒绝、重复 ID、过期控件、锁屏、受保护窗口或断线后结果未知时，不能自动执行或重试。排除 Root、调试权限作为生产能力、授权绕过、金融身份场景和游戏自动化。

## 可复查的构建与契约

使用独立的 Vivy dev 72722d2 克隆，Skill 规范 535.1。未修改主工作树。JDK 来自 Android Studio，Gradle 8.13 离线、单 worker。测试机为专用 Android 15 API 35 ARM64 AVD ReachQA。禁止对个人设备或其他团队 AVD 运行仪器测试。

- `python3 tools/package.py --check` 校验发布包。补丁 SHA-256 为 `cab512773eb540808bda7fab91100fc2bc308d4679be06969132e51b49bb3140`。
- `node tools/contract.cjs ../vivy` 使用真实宿主 JS 校验发现、观察、回执、拒绝、状态与不确定分支。它是契约测试，不操作手机。
- 宿主 bench/SkillReleaseCheck.java 用候选的 seed 去除 reach 和测试工程引用作为基线，Creator 接受补丁，hostChanges=false，含引用共 3 个文件。导入结果和构建输入 274 项相符，拒绝重复 ID 与 hostApi 2。构建中的 verifyAgent 验证了 22 个 Worker 模块、31 个桥接调用、177 个场景。
- 若具备同一宿主基线的干净 APK 和候选 APK，可在可信 Vivy 克隆执行 `python3 bench/skill_discovery.py JSON_JAR BASE_APK /absolute/path/dist/reach.patch.txt CANDIDATE_APK` 做完整对照。

## 专用模拟器操作

按 README 安装执行端和两个样例，执行下列命令，在 Android 系统设置中由测试人员确认启用 Reach。测试 APK 只放在隔离 AVD，不能随产品分发。测试进程调用本应用的开放按钮，预选两个样例，通过设备私网地址建立真实 TLS，针对本应用内的确认面板调用按钮，完全不操作系统授权界面。测试后停止并撤销授权。

```sh
adb -s "$SERIAL" install -r -t phone/build/outputs/apk/androidTest/debug/phone-debug-androidTest.apk
adb -s "$SERIAL" shell am force-stop dev.sample.amber
adb -s "$SERIAL" shell am force-stop dev.sample.jade
adb -s "$SERIAL" shell am instrument -w dev.reach.test/dev.reach.Probe
```

仪器启动会重启被测进程，系统可能标记已启用的服务为异常。在仪器启动后的 90 秒内，经系统设置关闭并重新开启 Reach，确认 Android 授权弹窗。样例要从初始位置启动，上次滚动后的旧任务可能没有可见输入框。

查看 report 中的拒绝、重复、查询、重新观察输入后的 Color Amber、切换及撤权结果。只有最终 revoked 且无 failure 才算该段通过。它不覆盖 Vivy 聊天或两台物理设备之间的实际网络。

## 已执行

- 隔离宿主 Release 构建通过，安装到 ReachQA。解包检查 assets/source.json 与 274 项构建输入一致，scope 为 reach 0.1.0。实际打开 Vivy 侧栏 → Skills → Reach，检查[配对页](evidence/reach-api35.png)。对已停止的执行端使用无效测试数据，看到核对网络、指纹、口令的失败提示。
- 执行端调试 APK SHA-256 为 `3286a833776256c5da6961dfd8f0316f1acd0bf6ac6e382c238969e049a6d651`。测试期间人工步骤由测试端经系统 UI 操作，包括授权、重启后重新启用服务。初测发现系统 TLS 栈需签名预计算的摘要，已按 [KeyGenParameterSpec.Builder](https://developer.android.com/reference/android/security/keystore/KeyGenParameterSpec.Builder#setDigests(java.lang.String...)) 修正密钥用途。快速截图被系统拒绝时停止，测试按钮间隔 800 毫秒。
- 使用独立 Android 仪器客户端通过设备私网地址和固定证书访问真实服务。下列为最后一次干净样例运行的脱敏状态，已断言点击后显示 Color Amber，切换 Jade 后能观察且不能读 Amber。滚动仅验证节点接受请求。停止时立即清除授权，TCP 连接关闭有短暂延迟，未收到撤权后的有效回执。测完从系统设置关闭服务，确认 Enabled services 为空并关闭专用模拟器。

```text
observe=denied launch=rejected launch=requested launch=duplicate status=requested
observe=observed input=requested input=blocked_or_stale observe=observed
click=requested observe=observed forward=requested launch=requested
observe=observed observe=blocked_or_stale revoked socketClosedMs=107
INSTRUMENTATION_CODE: -1
```

## 尚未完成的真实使用验收

从 Creator 文件导入、安装更新、重开会话、在页面录入设备信息，完成 README 的自然语言任务。需逐步核对执行机的应用、动作和最终界面。拒绝一次并核实界面未变化。断网后按原 ID 查询，锁屏再解锁应要求重新开放。用带 FLAG_SECURE 的无数据窗口核对拒绝。长时间测试另记录电量、过热、网络切换、休眠及系统回收。产品会话最长 15 分钟，持续可用性必须另行验证。
