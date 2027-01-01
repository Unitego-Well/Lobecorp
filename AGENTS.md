# Lobecorp 项目入口

按当前任务确定目标仓库和分支。接续或跨工作树操作见[流程与工作区](docs/standards/workflow-and-workspace.md)，历史任务不传递授权。

## 项目约束

- 按独立改动提交。提交内容使用相对链接或技能名，避免本机绝对路径和隐私信息。
- 按[验证与测试](docs/standards/validation-and-testing.md)自主选择足够的证据，不逐项跑。默认限于静态检查或无需启动游戏的测试。只需编译时不打包；游戏或无头游戏验证须用户明确要求，视觉效果由用户验收。
- 需要 Java 编辑器诊断时使用 IntelliJ IDEA，具体技术约定按下方入口查询。
- 目录、语言、标签、配方、战利品、维度、伤害类型、Curios 和常规物品定义等结构化 JSON 以 Java 强类型声明为真源，由 `runData` 生成至 `src/generated/resources`。模型、动画、着色器、特效、贴图、音频及加载器和 Mixin 元数据按资源规范豁免。

## 按任务进入

- [开发规则](.agents/skills/lobecorp-development-rules/SKILL.md)用于 Java、注册、资源及领域约定。
- [文档维护](.agents/skills/lobecorp-documentation/SKILL.md)用于项目资料、变更记录及代理材料。
- [工作区同步](.agents/skills/lobecorp-workspace-sync/SKILL.md)只用于明确的工作树同步任务。
- [技能索引](.agents/README.md)选择游戏、Photon 等专项流程。[系统索引](docs/systems/README.md)定位当前契约，[问题清单](docs/issues.md)和[变更记录](docs/records/changes.md)用于追溯。

## 专项操作

- 反复调试 LDLib2 UI 时，先按 [Live UI Test](docs/standards/validation-and-testing.md#ldlib2-live-ui-test) 核对版本与启动参数，支持时复用后台客户端。
- 大范围修改前按[流程与工作区](docs/standards/workflow-and-workspace.md)核对工作树并备份受影响的已提交和本地内容。任务接续及 DeepSeek-Harness 专项见[协作入口](docs/standards/collaboration/README.md)。
- 裂缝基准遵循[性能对照与采样开销](docs/standards/validation-and-testing.md#rift-bench-性能对照与采样开销)。
