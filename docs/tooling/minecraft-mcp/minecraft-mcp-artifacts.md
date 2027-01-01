# Minecraft MCP 外部制品消费

更新于 2027-01-02。源码由同级的 `minecraft-mcp` 与 `photon-mcp` 独立仓库维护。消费方跟踪发行制品、许可证、第三方声明及 SHA-256 清单。升级时从各自的 `build/consumer-bridge` 取完整桥，并与发行清单核对。不要在 Lobecorp 安装 npm 依赖、重编桥或添加外部源码子项目。

| 制品 | Lobecorp 接入 |
|---|---|
| [Minecraft MCP 0.4.0](../../../lib/minecraft-mcp/artifacts.json) | `lib/minecraft-mcp-0.4.0.jar` 提供编译接口，普通客户端及需要 MCP 的 Photon 基准加载。Data、服务端和内测包排除该 JAR。通用桥入口为 `lib/minecraft-mcp/bridge/dist/cli.js`。 |
| [Photon MCP 1.0.0](../../../lib/photon-mcp/artifacts.json) | 独立桥入口为 `lib/photon-mcp/bridge/dist/cli.js`。使用项目已注册的 `effect_*` 扩展，保留模型工程和命名动画能力。无需额外加载 Photon MCP 游戏模组或启动代理。 |

在工作区配置中分别用 Node.js 20+ 启动两个入口，参数为 `mcp --no-discover`，工作目录为各自的 `bridge` 目录。两个进程的 `MC_MCP_PORT` 都指向同一目标客户端的 `mcp.port`。不同实例分别分配端口。不要给项目的 Photon 桥设置 `PHOTON_MCP_PORT`，它会优先选择独立原生后端。更新制品后重新连接已有桥进程。

`checkMinecraftMcpBridge` 检查通用 CLI。显式指定 `MC_MCP_PORT` 或使用本地工作区配置后，`probeBridge` 检查 Photon 工具发现。实机操作前，用通用桥的 `get_minecraft_status` 核对进程、端口和实例，再通过 Photon 桥调用 `effect_capabilities` 与 `effect_state` 核对工程。工具发现成功不能证明已连接游戏。

## 独立仓库迁移记录（历史）

2026-10-22 拆分阶段固定独立仓库提交 `aa8289a485cfaf2b90eca073f2ce1eb719328b6c`，当时分支为 `codex/standalone-minecraft-mcp`；完整来源与许可证以独立仓库 `SOURCE_PROVENANCE.md` 为准。旧方案通过各工作区源码快照消费，并保留 `modules/minecraft-mcp` 和 Gradle 子项目；该方式已被2026-10-23的制品模式替代，不能按历史说明恢复模块或共享 build、dist、node_modules 与 run。

旧工作区接入提交 `2403dea`、`2ad1e1e` 及112个文件一致性、10／11个文件静态检查等只作为当时证据，详细阶段见[修改记录](../../records/changes.md)，不代表各工作区当前业务或运行验收。原始拆分前引用为 `refs/backups/before-minecraft-mcp-extraction-20261022`；旧7903的快照与接入前备份分别为 `refs/backups/before-mcp-snapshot-7903-20261022`、`refs/backups/before-mcp-integration-7903-20261022`，旧90be为 `refs/backups/before-mcp-integration-90be-20261022`，均仅作追溯。

拆分阶段的鼠标修复及真人／模拟输入隔离统一见[后台控制与鼠标契约](minecraft-mcp-background-control.md#当前鼠标契约2026-10-22)，四类 direct／simulate 接口见[结构化操控](minecraft-mcp-controls.md)。源码一致、静态检查或制品提交都不能证明旧客户端进程已加载修复；运行验收仍须逐实例核对并具有对应授权。旧独立仓库过程页原文已备份至 `.git/docs-arrange-20261025-3c524a79/`。

备份：原始 Git common-dir 下 `mcp-externalization/20261023` 保留删除前源码与生成缓存；工作区迁移记录在 `workspace-relocations`。用户已有改动须先保存并比较，差异不能因删除源码而丢弃。冲突按内容合并，禁止直接选 ours/theirs。

Horde 旧90be接入时默认端口19876及既有运行配置、存档、MCP配置和 consts.ts 修改保持；wrapper JAR 直接复制并核对SHA256一致。接入前备份为 `refs/backups/before-mcp-integration-90be-20261022/{head,wip,index}`，通过独立Git索引保留业务暂存；当时仅做IDEA静态诊断与源码／配置差异核对，未构建、运行、安装或重连，不能证明旧客户端与bridge已加载修复。
