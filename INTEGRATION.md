# 与 Vivy 主项目的接口交接

对应需求 #002。基线为 Vivy 72722d2、Skill 规范 535.1。无需新增 Core 能力、路由、网络权限、专用提示或第二套 Agent。

- 使用工程范围的 schema 2 / hostApi 1，Creator 从文件安装。SkillPages 提供 device 页面，SkillModule 在现有回合内执行，SkillGuide 交回状态。Vivy 保持自己的工程授权和写入策略。完全访问时沿用宿主的现有授权策略。更严格设置仍然适用。
- 普通 APK 拥有无障碍设置入口。Skill 原生清单只允许私有组件，系统绑定无障碍服务需要受 BIND_ACCESSIBILITY_SERVICE 保护的服务和 XML 能力声明。拆分 APK 使服务可独立关闭和卸载。同机只通过显式 Activity 与 Messenger 通信，另一设备才使用 TLS。安装包身份 app.vivy.android.dev 只用于执行端核对调用者，不以公开开发签名作为信任根。
- 本机授权绑定调用 UID、应用范围和控件名称。会话许可对同一 Vivy 进程中有权使用该技能的回合生效。若业务要求绑定到单一聊天，建议先评估通用的稳定会话引用与取消通知，不要求宿主给 Reach 开特例。
- 可重复核对 `node tools/contract.cjs ../vivy` 和 `python3 tools/package.py --check`。交接时以 QA.md 和实测版本为准，测试服务的脚本调用不能证明模型规划效果。测试服务只在空白模拟器使用。

## 组合依赖建议

- 可选安装单元 `reach_shizuku` 采用 runtime、ui=false、members=["reach"]、resources.setup 和双语 agentGuide。仅选装时才要求已有 Reach。反向依赖为空。宿主按原有目录和资源机制发现，动作仍归 reach。members 只声明组合关系，不约束成员版本。
- Agent 运行时按需读取现有 lookup 回执。没有 shizuku 字段表示无法判断，不应假定已经安装。未声明虚构的 Core 服务或把 Android 包名写进 requires。普通任务不探测或请求调试权限。
- 工程依赖只在 enhanced APK 使用 API/provider，外部管理器、服务及其授权另行由用户管理。Skill 不下载 APK，不写入宿主源码。更新沿用 Creator 的版本和冲突检查，不能把同 ID 补丁当成首次安装。需要移除时先移除指南，保留 Reach 即可。涉及已编译代码的变更沿用宿主构建安装过程。没有自建下载、更新或卸载机制。
- 待主组确认的通用问题是组合成员版本约束和缺失成员提示。现阶段记录已测版本并让宿主检查图，不要求 Core 新接口。
