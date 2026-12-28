当前版本见 [0.3.0 · 629.1 验收](MODEL-QA.md)。以下为历史基线及当时的分发物。

# Reach 0.2.0 · 同机验收

目标是在用户授权的同一台 Android 上，从 Vivy 普通聊天驱动外部应用，回读结果，确认范围、续时、停止、熄屏和中断行为。隔离设备为独立 ReachQA AVD，Android 15 API 35、ARM64、720×1440，未登录个人账号。使用两个离线示例。未对其他 AVD 或用户手机授权。

## 584.1 · 指南 0.2.0 与基础包 0.2.0

使用独立 Vivy 889b63e 检出与 ReachQA。团队发布 APK 584 与下载副本 SHA-256 一致，为 `8311ad2ffd544aea2c73b3bf94473b433f9084cb5e50f1ddfdb78723e7eab722`。未改动宿主工作树。584.1 预检复现旧指南 members 被拒绝。新指南 SHA-256 为 `99cfe20b049c9b8c3a909b0c4b6b5d2cd9eb20800d8e612fd2b60caaccadfa99`，dataOnly=true、hostChanges=false、2 文件。基础包未改，dataOnly=false、hostChanges=false、3 文件。

1. 在 584 的 Skills → Skill Creator → Import and manage skills → Choose file 导入指南并核对信任。[指南单独启用](evidence/guide584.png)。新聊天输入 ReachQA Catalog，本地协议测试端先以 core_info 查看指南，再以 skill_call 读取 setup 三项，然后查询 reach，返回 no_matching_member，停在手动说明。
2. 从同一文件入口选 reach.patch.txt，核对后点 Verify and build update。隔离系统设置允许 Vivy 安装更新。[安装回执](evidence/updated585.png)及系统回读均确认本机自构建 585，安装者 app.vivy.android.dev。回读 APK SHA-256 为 `d5aa65f983db280f4a13bb05b385e2b6d98d8f027079857072b852b6ae25cc61`。用宿主 bench/skill_discovery.py 校验 Installed source matched 303。585 为测试机本地版本号。
3. 新聊天再测 ReachQA Catalog。指南与资源仍可读，core_info 对 reach 返回 available=true、0.2.0、operations 含 lookup 且 effect=read。未授权无障碍，测试到能力发现为止。此检查由测试端执行，未证明真实模型遵循指引。
4. Creator 停用指南后，原页重选同一文件替换遇到一次[项目已变更](evidence/review585.png)。取消并退出到 Skills，重进 Creator 重新审核成功，[仍停用](evidence/disabled585.png)。此项仅为同版本重装。再启用，点 Remove 并确认。[管理页已移除](evidence/removed585.png)，新聊天查询 reach_shizuku 返回 no_matching_member，[基础包仍在](evidence/base585.png)。未卸载编译型基础包。收尾确认允许安装来源为 deny，已启用无障碍为空，关闭测试端与 AVD。未安装 Shizuku 服务或测试真机。

复核时将 HOST 指向该独立源码目录，J 指向 org.json 20240303 JAR，APK 为干净 584，INSTALLED 为从测试机回读的本机更新包。聊天测试端配置沿用下文，每轮新建聊天。

```sh
python3 tools/package.py --check
node tools/contract.cjs "$HOST"
python3 -B tools/check_catalog.py "$HOST"
python3 "$HOST/bench/skill_discovery.py" "$J" "$APK" dist/reach_shizuku.patch.txt
python3 "$HOST/bench/skill_discovery.py" "$J" "$APK" dist/reach.patch.txt "$INSTALLED"
```

## 历史基线 535.1 · 可重现的安装

1. 依 README 安装 phone 和两个 sample 调试包。使用基线 Vivy dev 72722d2、Gradle 8.13、SDK 36。私有仓通过系统文件选择器打开原始 Git 补丁。用 `python3 tools/package.py --check` 核对分发内容，`node tools/contract.cjs ../vivy` 检查 Worker 对成功、未知、拒绝、状态和观察回执的解释。
2. 单独编译无 Reach 的基线 563。在可信 Vivy 克隆运行 `python3 bench/skill_discovery.py JSON_JAR BASE_APK /absolute/path/dist/reach.patch.txt`。实测确认 535.1、8 项规范资源。补丁 SHA-256 为 `58fe2e5c1615dde0d29faef066aa4b279c1cec51a54e8908b1320f878228115e`，Creator 接受 3 个文件，hostChanges=false，拒绝重复 ID、错误的 hostApi 和损坏的 HTTP 资源。
3. 从[无 Reach 的 Skills](evidence/before.png)进入 Creator 选文件，在[审核页](evidence/import2.png)核对版本、摘要、两份技能源码与工程引用，信任后在手机上构建。没有使用脚本改写安装源和系统权限。

## 普通聊天测试方法

测试端点只可用于空白模拟器，不能用于真实会话。它使用宿主 bench/device/steer_provider.py 作为本地 Chat Completions 传输。模型回复由脚本给出，节点编号和修订来自实际工具结果，缺少目标文字或控件则停止。生产源码不包含测试端、答案、设备编号或密钥。

```sh
umask 077
mkdir -p .lab
openssl req -newkey rsa:2048 -x509 -nodes -days 2 -subj /CN=127.0.0.1 -addext subjectAltName=IP:127.0.0.1 -keyout .lab/qa.key -out .lab/qa.crt
openssl x509 -in .lab/qa.crt -outform DER | shasum -a 256
adb -s "$SERIAL" reverse tcp:39738 tcp:39738
python3 -B tools/chat_probe.py ../vivy .lab/qa.crt .lab/qa.key
```

在 Vivy 的 Connection 选 Custom，地址为 `https://127.0.0.1:39738/v1/chat/completions`，模型 Iris，口令用无价值测试字符串，Advanced 填上一步公钥证书摘要。选择 Show color 和 Color 作为授权控件，选中两个样例。新对话输入 `ReachQA Open dev.sample.amber tap Show color enter Amber in Color and tap Show color then verify`。仅在此无敏感数据样例使用。撤销授权后关闭测试端、删除测试连接并移除 adb reverse。

### 首轮同机实测 · 桌面集成的 Build 562

- 从真实 Skills 页面打开执行端。发现多选框只显示勾选但未写回范围，修复后重测确认列表显示两个包。经 Android 设置启用服务，允许一小时，返回[已授权页](evidence/paired.png)。未写系统授权数据库，未预置授权。首次同机测试时样例上沿有遮挡，后续样例修正了系统栏留白。
- [普通聊天](evidence/chat1.png)真实经历 8 次 skill_call。启动 → 观察 → 点击 → 观察 → 输入 → 观察 → 点击 → 观察。4 个动作均收到对应 ID，最后一份观察包含 Color Amber。过程中无逐步确认。本轮使用本地协议测试端，验证了聊天、Agent 工具、Binder、无障碍和结果回传，不能证明真实模型自主规划。
- 模拟按电源键进入 Asleep，唤醒后[配对已失效](evidence/slept.png)。重新发送同类任务，首个请求返回 unavailable，[聊天提示受阻](evidence/block1.png)，目标应用没有再次启动。测试机未设置 PIN，此项不覆盖安全锁屏认证。
- 初版远程传输的仪器测试和限制另见 [0.1 记录](QA-0.1.md)。它不替代同机验收。

### 从文件安装后的 Build 564

Build 563 未包含本技能。通过 Creator 核对文件后，在隔离系统设置中同意 Vivy 作为安装来源，在[系统安装界面](evidence/install.png)点更新。系统回读 Build 564，installerPackageName 为 app.vivy.android.dev。取回 APK 的 SHA-256 为 `0bdfe538e4fd69082a972d79aa7da9ff8e8bd0f8e20481e5de777e3ae086df57`。以基线 APK、补丁、已装 APK 运行宿主 bench/skill_discovery.py，输出 Installed source matched: 274。确认[安装后的技能目录](evidence/after.png)出现 Reach。

从新安装的技能页面再次授权 1 小时，手动点[续时 1 小时](evidence/renew.png)。未等待两小时到期。输入上述普通聊天，实测 8 次工具调用、4 个不同的操作编号、4 个不同的界面版本，[目标应用](evidence/amber.png)与[聊天结果](evidence/chat564.png)都出现 Color Amber。除初始配置和人工续时，步骤之间没有任何点按确认。重复测试在首次启动后收到回执时由测试端主动断开一次 HTTPS 连接。宿主重连携带相同的启动 ID，仍以 8 次调用完成，未再次发出该启动操作。此项验证了模型传输中断，不代表执行端重启后能自动恢复。

用 `--drop-once` 参数启动测试脚本时，端口改为 39740，在专用 AVD 执行 `adb -s "$SERIAL" reverse tcp:39738 tcp:39740`，新建空会话并只发送一次测试请求。每轮独立保存测试服务的标准输出，以 `python3 tools/check_chat.py TRACE` 或 `python3 tools/check_chat.py TRACE --drop-once` 检查回执编号和重试。不要收集真实会话。

**实际模型对照未通过**。使用本机已有 Qwen3 小型 MLX 量化权重和 Vivy 的 bench/local-mlx.py，将普通聊天请求交给本地模型，限制工具为 core_info 与 skill_call。第一轮拒绝，第二轮给出不存在的技能名，两轮都没有生成有效工具调用。没有用合成服务的成功覆盖真实模型失败。没有接入付费账户或使用用户密钥。

### 续时、停止和增强版

同一次本机授权经人工续时后，模拟器 uptime 从 690.82 秒到约 1609 秒，空闲超过 15 分钟，再次新建聊天完成全部 8 次调用并核对 Color Amber。点悬浮停止后下一次请求返回 unavailable。没有测试连续数小时负载、8 小时到期、真机省电策略或安全 PIN 锁屏。

随后在同一空白 AVD 将执行端升级到 enhanced，未安装 Shizuku。增强页显示“未安装 Shizuku · 普通 Reach 仍可用”。从 Build 564 重新只授权 dev.sample.slate，聊天测试端发送 ReachQA Status 得到 lookup 的 state=unknown、shizuku=missing。另开聊天发送 ReachQA Slate，成功启动设置 FLAG_SECURE 的应用，observe 返回 window_unavailable 且无 nodes。此轮覆盖最终增强版的启动、查询和拒绝路径，普通应用 8 步记录来自此前的普通版。收尾经系统设置关闭 Reach 无障碍，确认 Enabled services 为空，Vivy 安装来源恢复 deny，关闭测试端和专用模拟器。

以已安装的 Build 564 APK 为基线运行宿主 bench/skill_discovery.py，Creator 接受 reach_shizuku 0.1.0，hostChanges=false。补丁 SHA-256 为 c97514875593c31b505eb1e5db45d2990d196ff8cebcafa69874d543cfedc47a。Node 契约测试使用宿主 skillCatalog 检查单装基础包、组合加载、缺失成员拒绝和指南资源。未在手机安装指南补丁，真实服务授权和恢复仍待验证。
