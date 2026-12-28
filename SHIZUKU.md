# Reach 组合增强 · Shizuku

普通版和增强版二选一。增强版把 Shizuku 检查页放在 Reach 的应用选择页前部，不增加 Vivy 主工程依赖，不单独创建第二个 Agent。Shizuku 管理器与服务是外部前提，不在 Reach 安装包中。没有 Shizuku 仍可完成正常同机任务。

## 从手机操作

1. 打开增强版 Reach 的 **Shizuku · 可选增强与服务状态**。已授权且连接正常时直接检查，不重复要求授权。没有安装时仅提供[官方获取页面](https://shizuku.rikka.app/download/)和[官方指南](https://shizuku.rikka.app/guide/setup/)。自行核实安装来源与权限。无人代为安装或启用。
2. Shizuku 从 Android 11 起支持本机无线调试启动，本执行端仍要求 Android 14+。只在可信 Wi-Fi 和你自己管理的设备上选择是否开启开发者选项与无线调试。按 Shizuku 提示在系统配对页和 Shizuku 通知间完成配对。配对码只交给官方流程，勿发给聊天、日志或 Reach。回 Shizuku 点启动。厂商限制或管理策略阻止时停止。
3. 回到 Reach，确认连接后主动点请求授权。只在 Shizuku 的授权页面操作。拒绝后不自动重试，可在 Shizuku 管理已授权应用。系统重启后通常需手动重新启动，已有配对有效时无需重配。连接、断开和返回页面会刷新状态，失联不自动重放检查。
4. 在已解锁的手机上点 **只读检查 · 屏幕尺寸**。仅 ADB 身份可通过。结束后按需要撤销 Shizuku 对 Reach 的授权，退出不需要的调试环境。撤销无障碍和撤销 Shizuku 是两项独立操作。

## 权限和限制

- Android 无障碍授权支持可见控件操作，受可见性、敏感节点、窗口保护及锁屏限制。对指定应用的本机任务许可不授予 ADB 权限。Reach 排除 Shizuku 管理器和系统权限页，不能用自动点击为自身授权。
- [Shizuku API](https://github.com/RikkaApps/Shizuku-API) 允许获授权的应用通过服务使用更广泛的 Shell 能力。一次授权的系统权限范围大于本次屏幕检查，必须同时信任执行端代码和管理器。增强版关闭 Sui 自动初始化，拒绝 UID 不为 2000 的服务，要求服务 API 至少为 13。通过受 INTERACT_ACROSS_USERS_FULL 保护的 Provider 接收 Binder。服务存在与授权有效分别检测。
- 手动检查只绑定临时、非守护 UserService。只执行固定的 `/system/bin/wm size`，没有输入参数入口，限 3 秒，外层最多等 8 秒。结果只在手机展示。离开页面、断线或完成时解绑。未使用隐藏 API 绕过库、任意命令、调试密钥读取、静默授权、网络配置修改或自动解锁。
- 本机任务开启期间，`reach.session` 或 `reach.lookup` 的 data.shizuku 附带状态。可取 missing、offline、update、unsupported、permission、denied、ready。普通版没有此字段。使用已有请求 ID 查询，unknown 只代表该 ID 无记录。Agent 不能触发权限弹窗或执行尺寸命令。未就绪时引导用户返回增强页，不把就绪等同于任务成功。
- 普通版、增强版共享控件执行实现。同一机器构建调试包分别为 55,489 和 155,835 字节，差额 100,346 字节，约 98 KiB。体积未包含外部管理器。用 `python3 tools/check_apks.py` 复核。此版仅在无 Shizuku 的隔离设备检查缺失状态。没有安装或启动外部服务，未实测真实授权、Binder 恢复、远端 UserService 执行。普通 adb 读取样例尺寸 720×1440 只用于对照。
