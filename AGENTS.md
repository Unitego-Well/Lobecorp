# Lobecorp 项目规则入口

通用规则见全局 `~/.agents/AGENTS.md`。本入口适用于 Lobecorp，嵌套仓库另按各自的 `AGENTS.md` 执行。

## 核心红线
- **每阶段自动提交**：AI 每个有改动的阶段完成验证后，须单独提交 Git（优先走 IDEA Git/MCP 接口），并通知用户查看或提供人工测试方法。
- **验证分层**：默认验证限于静态检查与无需启动游戏的代码测试（编译只跑编译不打包）；启动游戏或无头游戏验证须用户明确要求；视觉效果由用户本人验收。
- **禁止本机绝对路径**：提交的文档、脚本与配置一律使用相对路径或 `~/.agents/`，排除隐私内容。
- **Java 检查**：统一通过 IntelliJ IDEA 专属 MCP（`get_file_problems` / `ide_read_file_snapshot`）检查代码。
- **强制 DataGen**：目录、语言、标签、配方、战利品、维度、伤害类型、Curios 和常规物品定义等结构化 JSON，须以 Java 强类型声明为真源，由 `runData` 输出至 `src/generated/resources`。自动化单测拦截 `src/main/resources` 中手写的结构化 JSON，模型、动画、着色器、特效、贴图、音频及加载器和 Mixin 元数据按资源规范豁免。

## 项目规范（1 跳直达）
- [规范总表](docs/standards/README.md)
- [Java 与架构规范](docs/standards/java-and-architecture.md) · [代码示例](docs/standards/code-examples.md)
- [领域契约](docs/standards/domain-contracts.md)
- [流程与工作区](docs/standards/workflow-and-workspace.md)
- [验证与测试](docs/standards/validation-and-testing.md)
- [项目文档规范](docs/standards/documentation.md)

## 项目技能与系统入口
- [项目技能索引](.agents/README.md)
- [系统文档索引](docs/systems/README.md) · [问题清单](docs/issues.md) · [变更记录](docs/records/changes.md)
