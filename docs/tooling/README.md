# 工具与工作区

维护：2026-11-10。按操作目标选读；读取手册不执行命令，工具源码及随包说明保持原位。

| 分类 | 入口 |
|---|---|
| 开发 | [通用脚本](dev-scripts.md) |
| 验证 | [验证范围与测试入口](testing.md) |
| 基准夹具 | [BenchMod](benchmod.md) |
| 游戏调试 | [调试开关](debugging.md) |
| 游戏操控 | [游戏操控技能](../../.agents/skills/lobecorp-game-control/SKILL.md)、[Minecraft MCP 手册](minecraft-mcp/README.md) |
| 工作区 | [布局与同步](workspaces/README.md) |
| Photon | [Photon 技能](../../.agents/skills/lobecorp-photon/SKILL.md)、[制作 MCP、API 与性能工具](photon/README.md) |
| 代码工具 | [工具目录](../../tools/README.md) |
| 架构建图 | [Normify](../../tools/lobecorp-normify/README.md) |

## 项目工具链

外部终端常用读查与语义操作入口见[通用开发脚本](dev-scripts.md)，实际可用范围与受阻能力在手册中分别标明。

## 按任务选择工具

先判断任务需要的证据，再选择工具；项目工具是否注册、连接和指向当前工作区须以实际结果为准。工具不可用时说明缺口，不把文本搜索、编译或历史结果冒充语义分析或运行验收。

| 任务 | 优先入口 |
|---|---|
| 文件、文本、Git 和普通补丁 | CLI；需要批量有界查询时使用[通用开发脚本](dev-scripts.md) |
| 类型、引用、调用关系、语义重构、IDE 诊断或未保存文档 | IDEA MCP；按智能路由（`~/.agents/skills/windows-jvm-smart-routing/SKILL.md`）选具体能力 |
| 架构模块、依赖分析和图谱维护 | [Normify 技能](../../.agents/skills/lobecorp-normify/SKILL.md)；先确认当前仓库已有结构数据，缺失时不能将空结果当成架构结论。生成或更新数据按实际任务范围执行 |
| 运行、截图和交互 | [游戏操控技能](../../.agents/skills/lobecorp-game-control/SKILL.md) |
| 游戏场景验证、性能或调试 | 分别选择 [BenchMod](benchmod.md)、spark、IDEA Debug；仅在相应场景和验证范围需要时使用 |
| Photon 编辑或资源接口 | [Photon 技能](../../.agents/skills/lobecorp-photon/SKILL.md)，按任务选择工具并查询实际能力 |

下列工具各司其职：

- **spark**：性能剖析基线，`lib/spark-1.10.172-neoforge.jar`。用于帧耗时、GPU 阶段与热点采样；剖析链接与本地 profile 分别记录，本地文件不能冒充已上传链接，不代表任意第三方模组组合。
- **BenchMod**：项目内基准夹具（`src/bench`），通过 IDEA 的 `BenchClient`、`BenchServer`、`BenchPairedServer`、`BenchRemoteClient` 运行配置启动；场景、门禁与历史数据见 [BenchMod](benchmod.md)。
- **mc mcp**：Minecraft MCP 桥接（`lib/minecraft-mcp`，端口以当前工作区配置为准，隔离约定见[制品规范](minecraft-mcp/minecraft-mcp-artifacts.md)），负责 `ping`、`screenshot`、`enumerate_widgets`、`execute_command` 与输入控制；接入与限制见 [Minecraft MCP 外部制品消费](minecraft-mcp/minecraft-mcp-artifacts.md)。
- **idea mcp**：IDEA MCP（JetBrains 插件，`http://127.0.0.1:64342/stream`），负责符号语义、引用与调用关系、语义重构、未保存 Document、诊断及调试相关能力；普通文件读写、Git 与构建使用 CLI，按需使用 IDE 专属运行配置。
- **debug**：IDEA Debug 会话，负责断点、栈帧与表达式求值，并与 mc mcp 共同完成进游戏、控制与截图。

静态诊断、编译、Data、无游戏测试、实机画面与性能分别记录，不能互相代替。Sodium 与 BenchMod 只对应当前构建与夹具配置；换包、关光影或改窗口后的结果须重新记录。
