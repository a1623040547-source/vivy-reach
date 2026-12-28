# 来源和权利

本仓原创实现沿用 Vivy 与 Fluorite 的 [MITNC-1.0 条款](LICENSE)，属于自定义许可。仓库为私有。调试包不可作为正式发行包。与宿主一起编译或分发时，另行保留 Vivy 的 LICENSE、THIRD_PARTY.md 和其依赖要求。

| 核对对象 | 取舍 |
| --- | --- |
| [Vivy 629.1](https://github.com/a1623040547-source/Vivy/tree/af91ac2)、[旧基线 72722d2](https://github.com/a1623040547-source/Vivy/tree/72722d2c95d6bfebdb8366b30ccd9bedcd14f6b0) 与 [Fluorite](https://github.com/a1623040547-source/vivy-fluorite) | 参照外部包、SkillModule 和 Creator 契约，复用宿主的页面、工具发现、授权交互及构建。两者均采用 MITNC-1.0。仓内没有宿主、主题素材或签名材料。 |
| [MaaFramework v6.0.0](https://github.com/MaaXYZ/MaaFramework/releases/tag/v6.0.0) · [LGPL-3.0](https://github.com/MaaXYZ/MaaFramework/blob/v6.0.0/LICENSE) | ADB 控制器需设备调试授权，图像识别和自定义控制器可供另行研究。普通无 Root 应用不能因引用框架获得 ADB 权限。此版不链接、不复制、不分发。 |
| [MaaAssistantArknights v6.23.5](https://github.com/MaaAssistantArknights/MaaAssistantArknights/releases/tag/v6.23.5) · [AGPL-3.0](https://github.com/MaaAssistantArknights/MaaAssistantArknights/blob/v6.23.5/LICENSE) | 特定游戏自动化不属于本任务。未使用代码、模型、模板或二进制。 |

普通执行端只用 Android 平台 API 和系统 TLS。Gradle 8.13、Android Gradle Plugin 8.13.2、JDK 和 Android SDK 是构建工具，仓内不打包这些工具。Skill 使用宿主提供的 Kotlin、Compose、org.json 和网络权限。测试应用是本仓编写的离线控件样例。

## 可选增强版

仅 enhanced 使用 Maven Central 的 dev.rikka.shizuku API、provider、shared、aidl 13.1.5。上游 [Shizuku-API](https://github.com/RikkaApps/Shizuku-API) 使用 [MIT](enhanced/src/main/assets/Shizuku-API-LICENSE.txt)，版权归 RikkaW。AndroidX Annotation 1.3.0 按 [Apache 2.0](enhanced/src/main/assets/AndroidX-Apache-2.0.txt) 处理。许可文本随增强版 assets 提供。未打包 Shizuku 管理器或服务。官方 API 版本、管理器版本和服务协议版本独立。
