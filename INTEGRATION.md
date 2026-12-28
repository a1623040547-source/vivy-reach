# 与 Vivy 主项目的接口交接

对应需求 #002。基线为 Vivy 889b63e、Skill 规范 584.1。无需新增 Core 能力、路由、网络权限、专用提示或第二套 Agent。

- 使用工程范围的 schema 2 / hostApi 1，Creator 从文件安装。SkillPages 提供 device 页面，SkillModule 在现有回合内执行，SkillGuide 交回状态。Vivy 保持自己的工程授权和写入策略。完全访问时沿用宿主的现有授权策略。更严格设置仍然适用。
- 普通 APK 拥有无障碍设置入口。Skill 原生清单只允许私有组件，系统绑定无障碍服务需要受 BIND_ACCESSIBILITY_SERVICE 保护的服务和 XML 能力声明。拆分 APK 使服务可独立关闭和卸载。同机只通过显式 Activity 与 Messenger 通信，另一设备才使用 TLS。安装包身份 app.vivy.android.dev 只用于执行端核对调用者，不以公开开发签名作为信任根。
- 本机授权绑定调用 UID、应用范围和控件名称。会话许可对同一 Vivy 进程中有权使用该技能的回合生效。若业务要求绑定到单一聊天，建议先评估通用的稳定会话引用与取消通知，不要求宿主给 Reach 开特例。
- 可重复核对 `node tools/contract.cjs ../vivy` 和 `python3 tools/package.py --check`。交接时以 QA.md 和实测版本为准，测试服务的脚本调用不能证明模型规划效果。测试服务只在空白模拟器使用。

## #013 在 Reach 的应用

| 层次 | 归属与约束 |
| --- | --- |
| 编译安装 | reach 0.2.0 通过 Creator 导入并构建。以真实安装件、来源和摘要为准。项目通过 .skill/skills.json 引用确切版本。 |
| 可移除指南 | reach_shizuku 0.2.0 为 runtime 数据包。584.1 的 SkillImport 禁止数据包使用 members、hostTools、nativeEntry。保留独立帮助资源，缺少 Reach 时允许阅读。 |
| 当前任务能力 | 状态查询需要当前任务内可信的 Reach 0.2.0，core_info 精确匹配 id、available、version、operations、actionSpecs。查不到、只读检查模式无操作、被禁用或版本不符均停止查询。新装或替换后新开任务。 |
| Android 运行条件 | 另行检查本机已有授权、增强执行端和 Shizuku 服务状态。只有 enhanced 在 Gradle 引入 API/provider。系统授权仅由用户处理。 |

安装审核时核对来源与摘要。core_info 不提供可信来源证明。agentGuide 的检查约定由 Agent 执行，宿主仍掌握工具范围和访问控制。指南没有可执行入口，不能强制其他调用方遵循指引。仅对数据包使用 Creator 启停、替换、移除，不生成项目源码。更新保留停用状态，移除不级联。编译型 Reach 的撤回仍经工程引用、源码和构建流程。members 仅用于需要在构建时检查的组合，requires 描述宿主服务，不用它占位或下载包。未引入额外安装器或宿主接口。
