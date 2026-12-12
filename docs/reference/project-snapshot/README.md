# Lobecorp 历史资料与研究索引

盘点时间：2026-09-30（历史快照）。当前原始工作入口见[文档总览](../../README.md)，开放问题见[问题汇总](../../issues.md)。本目录保留当时证据，旧版本、目录、工具和验收结论不能视为当前状态。

## 文档目录

| 文档 | 留存价值 |
| --- | --- |
| [01-project-baseline.md](01-project-baseline.md) | 当时版本、目录与工作区基线 |
| [03-architecture-and-data.md](03-architecture-and-data.md) | 当时包职责、注册和数据流 |
| [04-api-registries-resources.md](04-api-registries-resources.md) | 当时 API、注册表、协议与依赖 |
| [05-ide-mcp-skills.md](05-ide-mcp-skills.md) | 当时 IDE、MCP 和技能配置 |
| [06-local-mcp-reference.md](06-local-mcp-reference.md) | 旧内嵌 MCP 的架构与能力资料 |
| [07-evidence-and-gaps.md](07-evidence-and-gaps.md) | 原检查、验证与未完成事项 |
| [08-external-development-reference.md](08-external-development-reference.md) | 官方参考来源，使用时需复核版本 |
| [09-particle-effects-research.md](09-particle-effects-research.md) | 当时锁定依赖的粒子接入研究 |

## 当前使用边界

本目录的01、03至07为历史快照及页内补录，08保留一手外部资料入口，09保留版本敏感的粒子接入研究；它们都不能替代当前规范、版本目录、系统契约或运行状态。旧 `.codex`／`.claude` Skill、内嵌 MCP 路径与工具清单仅用于溯源，不代表当前已安装能力。

日常变更使用[系统契约](../../systems/README.md)、[工作流程](../../standards/workflow/README.md)和[问题汇总](../../issues.md)，不将旧快照同步成第二套现状台账。

## 已退役正文

2026-11-14 移除 `02-rules-and-workflow.md`：它重复了现行的[项目规范](../../standards/README.md)、[文档治理](../../standards/documentation/agent-docs.md)与[事件规则](../../systems/core/events.md#订阅规则)，且旧 IDE 优先编辑、固定备份目录和验证顺序已被替代。原规则来源可在提交 `df34d9a0` 的同路径追溯；原独有的实际检查仍保留在本目录 05、06、07 中。
