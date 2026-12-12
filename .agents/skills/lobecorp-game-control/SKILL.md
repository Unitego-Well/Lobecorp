---
name: lobecorp-game-control
description: Lobecorp 游戏连接、测试世界、后台接管、输入、截图、Debug 与 Java 冒烟测试的统一入口，适用于实际游戏操作与故障恢复。
---

# Lobecorp 游戏操控

必读[后台输入与测试边界](../../../docs/standards/validation-and-testing.md#后台输入与测试边界)。输入为本轮授权、真实工作区、目标实例、操作对象和验证目标。窗口、端口、PID、gameDir 和世界以实际状态为准。核对 Photon 截图时，先确认目标工程及当前标签所在窗口；弹出、停靠或切换标签后，重新读取视图状态。操作见[截图输出](../../../docs/tooling/minecraft-mcp/minecraft-mcp.md#截图输出)。

| 当前任务 | 按需读取 |
|---|---|
| MCP 连接、实例确认与发行制品 | [Minecraft MCP 手册](../../../docs/tooling/minecraft-mcp/README.md) |
| 界面、玩家、实体、方块或截图 | [结构化操控](../../../docs/tooling/minecraft-mcp/minecraft-mcp-controls.md)、[截图输出](../../../docs/tooling/minecraft-mcp/minecraft-mcp.md#截图输出) |
| 后台接管、鼠标释放、限帧与退出恢复 | [后台控制流程](references/background-control.md) |
| 启动、进入世界、短时冒烟与保存退出 | [Java 冒烟流程](references/java-smoke-test.md)、[结果模板](references/report-template.md) |
| 调试开关、日志与断点 | [项目调试入口](../../../docs/tooling/debugging.md)，断点使用指向本轮实例的 IDEA Debug |
| Horde 标准测试 | [Horde 标准脚本](../../../tools/horde-standard-test/README.md) |
| Photon 工程和性能采集 | [Photon 技能](../lobecorp-photon/SKILL.md) |

1. 先只读确认连接、实例和场景。确需新世界时，在授权的独立测试目录复用 Create Test World，合批准备及进入。已在目标世界时继续操作。
2. 固定重复步骤优先复用现有脚本或结构化批处理。调用前核对工具 schema，写操作后回读实际结果。超时先查状态，再判断是否重试。
3. 收尾释放本轮持续输入，显式退出接管并回读。按本轮范围交付截图路径、运行日志或验证结果，指出未覆盖的场景。仅编译、静态检查和只读测试规划按其各自流程处理。

实例身份、操作依据或验证路径无法确认时，按[停问规则](../../../docs/standards/workflow-and-workspace.md#开始任务前)暂停相关步骤。
