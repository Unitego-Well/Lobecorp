# 流程与工作区

## 开始任务前
- 明确目标、范围与约束，先查 `docs/systems/README.md` 与 `docs/issues.md` 确认现状。
- 涉及 JVM / Gradle 路由或环境问题时，按需查阅 Magpie 现役技能 `windows-jvm-smart-routing` 与 `idea-refresh-and-run-configs`。
- 大范围修改前先确认工作区状态，必要时使用独立 worktree 或备份分支保护主工作区。

## Git 与提交规则
- **工具优先**：Git 操作优先走 IntelliJ IDEA 的 Git/MCP 接口；确有能力缺口时先说明具体缺口再回退原生 Git。
- **每阶段自动提交**：AI 每个有改动的阶段完成验证后，须单独提交 Git（按功能拆分，剔除不应提交的文件），并通知用户查看或提供人工测试方法。
- **提交脱敏**：提交前核对不得包含本机绝对路径或隐私信息。

## 接续与多工作区
- 接续任务需写明目标工作区、已验证结果与剩余事项。
- 多工作区同步按 `.agents/skills/lobecorp-workspace-sync/SKILL.md` 执行；普通文档整理不触发同步或安装钩子。
