# 629.1 · 自然语言、授权与恢复

## 隔离环境

自有 Android 15 API 35 ARM64 空白模拟器 Reach629。Vivy 独立源码 af91ac2、发布包 629，宿主规范 629.1。使用 Android Studio JDK、Gradle 8.13 单 worker、SDK 36。无付费账号、个人会话或用户数据。主工作树未改。

- 首次在原 ReachQA 测试时连接中断后模拟器退出，重启显示 Interrupted。原任务和新聊天在该历史工程重新选择同一文件仍提示无法读取来源。没有抹掉工程或改版本绕过检查。未确认具体原因，作为宿主中断恢复待查。
- 换用新空白 AVD 后，在 Skills → Skill Creator → Installed skills and sources → Review source manually 选择补丁，核对信任，手机内编译并经系统安装来源页确认。回读 app.vivy.android.dev 作为安装者，630 为本机构建号。设备端解出已安装 APK 的 assets/source.json，设备与 Mac 的 SHA-256 均为 `9da8de0d1a7f739948bbce66c1fd829f999c5721e05b7bd653e54e1e8dd5e952`，用实际源码 ZIP 作为 bench/skill_discovery.py 最后一项输入，得到 Installed source matched 313。
- reach.patch.txt SHA-256 为 `485f23c5e13d1f5c102e918f87f0fb14f7672e36f43ba421b88d60e02eabb7ac`。reach_shizuku.patch.txt 为 `9226acb05abff3bc74ea4f9fa97e899c40cfed0c03a87b46bb2f942f4afa759a`。均通过 629.1 宿主导入预检。增强指南是数据包，基础包不要求安装指南。预检不等同于使用 Shizuku 服务。
- 初次由 Skills → Reach 进入执行端，通过 Android 无障碍设置启用 Reach 并阅读系统披露。只选 dev.sample.amber、Show color 和 Color，一小时。返回[配对页](evidence/grant630.png)。没有修改权限数据库、安装调试服务、自动配对或解锁。

## 模型复核方法

使用现有本地 Qwen3 4B MLX 量化权重、mlx_lm 及宿主 bench/local-mlx.py。以下只在无数据模拟器和受信任的本机测试。测试端仅监听主机回环，Android 模拟器使用专用宿主地址。不要连接真实会话或凭据。提供者不上传模型或会话。模型、Python 环境和宿主检出均不随包分发。

```sh
umask 077
mkdir -p .lab
openssl req -newkey rsa:2048 -x509 -nodes -days 2 -subj /CN=10.0.2.2 -addext subjectAltName=IP:10.0.2.2 -keyout .lab/qa.key -out .lab/qa.crt
openssl x509 -in .lab/qa.crt -outform DER | shasum -a 256
python3 -B tools/model_probe.py "$HOST" "$WEIGHTS" .lab/qa.crt .lab/qa.key >.lab/model.log
```

在测试机用 Custom 连接 https://10.0.2.2:39739/v1/chat/completions，模型名 Qwen3、无价值测试字符串，Advanced 填上述证书摘要。每轮新建聊天。工具仅允许已核准的两个离线样例，审查结果还须独立检查实际应用。

该评测接入 Vivy 普通聊天及实际 skill_call 执行链。为隔离小模型，测试端使用当前轮用户文本、独立精简系统提示和按手势分开的工具，未加载整个开发工作区提示，未评估自动发现。模型选择应用、操作、节点和文字，适配器生成请求 ID、将最后一次同包观察的版本绑定到节点操作。版本消耗后不提供节点工具，要求重新观察。没有按任务文本匹配预设步骤。此辅助只存在于验收脚本。不能据此承诺其他提供者有相同表现。

## 真实推理结果

前两项作为反例，限定相同隔离设备与模型。初次将清单原始动作映射给模型，模型读到 active 后错误地查询虚构历史 ID，未启动就观察，返回 blocked_or_stale。改用分开的手势函数后，模型完成启动、观察、输入 Cedar，随后试图沿用失效版本点击。测试端因缺少匹配观察终止，未发出点击。未放宽执行端校验。

最终按可用的观察版本限制节点工具，在回执中提示版本已消耗。新聊天使用不同内容，完整输入如下。

> Open the only approved app and enter Maple in the Color field then tap Show color and verify the result

没有提供包名、节点、编号和版本。模型先查询 session，再启动 dev.sample.amber、观察、在节点 1 输入 Maple、重新观察、点击节点 2、再次观察。最后一份观察节点 3 为 Color Maple。7 次实际 Skill 调用，3 个不同写请求和 3 个不同观察版本。由测试人员在完成后返回聊天查看结果，操作期间没有人工补点。[目标页](evidence/maple630.png)与[聊天页](evidence/model630.png)均可核对。模型回复把结果描述成字段内容，实际工具返回的是结果标签，输入框只返回提示。单轮独立日志可用 `python3 tools/check_model.py .lab/model.log Maple` 检查。

点悬浮停止后新建聊天询问是否仍授权，模型调用 session 得到 inactive，没有返回任何包名或控件，且没有启动应用。[停止后的答复](evidence/stopped630.png)。此时系统服务仍启用。停止任务和撤销系统权限独立。

## 可选增强与重启

应用内更新执行端到增强构建后，未安装 Shizuku 的页面提示普通操作仍可用。此次仅授权 dev.sample.jade，按钮和输入栏留空。新聊天要求核对授权与增强状态，不打开应用。真实模型调用 session，返回 active、packages 只有 dev.sample.jade、buttons 与 fields 都为空、shizuku 为 missing。[任务状态](evidence/enhanced630.png)与手机一致。

在该授权仍有效时重启专用 AVD，核对 boot ID 已变化。系统仍启用并绑定 Reach，无 PIN。新建聊天要求检查当前授权，session 仅返回 inactive。[重启后回执](evidence/reboot630.png)。未自动恢复会话或重放任务。测试后在 Creator 实际安装[可选指南 0.3.0](evidence/guide630.png)，无需重新编译。指南改用只读 session 核对，安装与连接服务相互独立。

清理时停止模型进程，确认删除测试连接、系统设置中撤销无障碍并回读 Enabled services 为空，安装来源为 deny，关闭专用 AVD。未在真机、PIN 锁屏、第三方商业应用、连续数小时负载或真实 Shizuku 授权与重连场景测试。没有获得 Shizuku 服务权限，未执行 Shell 检查。
