# 任务协作与 DS 专项

现行协作分级与执行策略使用当前宿主全局工作协议及 `strict-execution-workflow`。需要项目接续时查阅[任务提示词与接续](task-briefs.md)。

## DS 项目专项

- 涉及 DS 时用当前宿主的 `dsh-call` 连接官方 DeepSeek-Harness Desktop Host。DS 会话仅通过 DSH；同名 Codex 聊天、Codex 子代理和直连 API 不作为备用入口。以当前配置和实际工具返回核对模型、渠道及能力，缺口按实回报。
- 会话名为 `DS-工作区名称-当前任务`，名称对应实际目标工作树，接续新任务时同步更新。任务所需代码、问题和证据按该工作树的[项目入口](../../../AGENTS.md)及[系统索引](../../systems/README.md)查阅。
- DS 的推理与正文使用 DSH 自身通道。正文使用简体中文，代码、命令、标识符、路径和引文保留原样。客户端将推理混入正文时，按客户端问题记入[问题清单](../../issues.md)。
- 需要接续或保留独有证据时，按[文档管理](../documentation/agent-docs.md)更新所属记录。涉及 Minecraft 时先用[游戏操控技能](../../../.agents/skills/lobecorp-game-control/SKILL.md)核对工作树、实例与端口，并遵守[后台输入与测试边界](../workflow/game-testing.md#后台输入与测试边界)。

## 历史资料

[DS 中转](ds-collaboration.md)、[DS 执行流程](ds-execution-rules.md)及[子代理与 DS 路由](subagents.md)保留作历史追溯。当前协作、授权及选路以宿主协议和技能为准。
