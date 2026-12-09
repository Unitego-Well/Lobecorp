# Lobecorp Rift Bench 项目入口

本入口适用于 Rift Bench 工作树。消费或嵌套仓库使用各自入口。通用规则使用 Magpie 为当前宿主加载的全局工作协议。开发、编写技能和协作分别按需使用 `dev-standards`、`skill-creator` 和 `strict-execution-workflow`，以当前宿主全局工作协议为准。

## 项目约束

- 有改动的阶段完成最小相关验证后，单独提交 Git，优先使用 IDEA Git/MCP。
- 默认验证限于静态检查及无需启动游戏的代码测试。游戏或无头游戏、性能采集须获授权，视觉效果由用户验收。
- 项目 Java 诊断使用 IntelliJ IDEA。修改源码前使用下方开发规则技能。
- 大范围代码修改前，读取并按[工作区与备份](docs/standards/workflow/tools-and-workspaces.md#大范围修改的工作区与备份)完成准备。
- 目录、语言、标签、配方、战利品、维度、伤害类型、Curios 和常规物品定义等结构化 JSON 由 DataGen 生成。模型、动画、着色器、特效、贴图、音频及加载器和 Mixin 元数据按资源规范豁免。

## 按任务进入

- [开发规则](.agents/skills/lobecorp-development-rules/SKILL.md)用于 Java、注册、翻译、Encounter、实体与 Bench/Mixin 边界。
- [文档维护](.agents/skills/lobecorp-documentation/SKILL.md)用于项目资料、变更记录及分支专属材料。
- [工作区同步](.agents/skills/lobecorp-workspace-sync/SKILL.md)用于工作树准备、接续和同步。
- 涉及 DeepSeek-Harness 时，读取 [DS 项目专项](docs/standards/collaboration/README.md#ds-项目专项)。
- [技能索引](.agents/README.md)选择 Normify、游戏、Photon 等专项流程。[系统索引](docs/systems/README.md)和[工具手册](docs/tooling/README.md)用于定位契约和工具。
