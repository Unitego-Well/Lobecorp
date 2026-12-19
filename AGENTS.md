# Lobecorp 项目入口

本入口适用于当前 Lobecorp 工作树。遵循当前宿主的全局协议，按 `capability-index` 选择可用技能。接续和协作遵循[流程与工作区](docs/standards/workflow-and-workspace.md)，不从历史任务继承授权。

## 项目约束

- 有改动的阶段按风险核对结果后，单独提交 Git，优先使用 IDEA Git/MCP。提交内容使用相对链接或技能名，避免本机绝对路径和隐私内容。
- 按[验证与测试](docs/standards/validation-and-testing.md)自主选择足够的证据，不逐项跑。默认限于静态检查或无需启动游戏的测试。只需编译时不打包；游戏或无头游戏验证须用户明确要求，视觉效果由用户验收。
- 需要 Java 编辑器诊断时使用 IntelliJ IDEA。修改源码前使用下方开发规则技能。
- 目录、语言、标签、配方、战利品、维度、伤害类型、Curios 和常规物品定义等结构化 JSON 以 Java 强类型声明为真源，由 `runData` 生成至 `src/generated/resources`。模型、动画、着色器、特效、贴图、音频及加载器和 Mixin 元数据按资源规范豁免。

## 按任务进入

- [开发规则](.agents/skills/lobecorp-development-rules/SKILL.md)用于 Java、注册、资源及领域约定。
- [文档维护](.agents/skills/lobecorp-documentation/SKILL.md)用于项目资料、变更记录及代理材料。
- [工作区同步](.agents/skills/lobecorp-workspace-sync/SKILL.md)用于工作树准备、接续和同步。
- [技能索引](.agents/README.md)选择游戏、Photon 等专项流程。[系统索引](docs/systems/README.md)定位当前契约，[问题清单](docs/issues.md)和[变更记录](docs/records/changes.md)用于追溯。

## Rift Bench 工作区

- 大范围修改前按[流程与工作区](docs/standards/workflow-and-workspace.md)核对工作树并备份受影响的已提交和本地内容。任务接续及 DeepSeek-Harness 专项见[协作入口](docs/standards/collaboration/README.md)。
- 裂缝基准遵循[性能对照与采样开销](docs/standards/validation-and-testing.md#rift-bench-性能对照与采样开销)。
