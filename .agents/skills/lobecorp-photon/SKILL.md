---
name: lobecorp-photon
description: Lobecorp Photon 特效制作、编辑器与资源事务、命名动画、运行排查、视觉验收及性能入口。通用游戏输入与接管交给游戏操控技能。
---

# Lobecorp Photon

先明确目标是资源制作、系统实现还是已有结果核查。输入为当前工作区、目标工程或资源、预期表现与授权范围。涉及 MCP 编辑时必读[事务顺序](../../../docs/tooling/photon/photon-effect-mcp-api.md#使用顺序)，实际连接须核对 `effect_capabilities` 和 `effect_state`。涉及运行实例、截图、输入或 Debug 时转到[游戏操控技能](../lobecorp-game-control/SKILL.md)准备目标环境。

| 当前任务 | 按需读取 |
|---|---|
| 特效设计、分层、复刻参考或渲染问题 | [制作经验](../../../docs/reference/effects/effect-authoring-lessons.md)、[具体特效契约](../../../docs/systems/effects/README.md) |
| 原生和扩展编辑器、发射器、命名动画、运行实例 | [Photon 系统契约](../../../docs/systems/photon/README.md) |
| 普通 FX 分段、释放段与速度曲线 | 先暂停并读取工程版本，通过编辑事务保存时间轴，再播放并回读实际切段位置。参数见[分段与速度曲线](../../../docs/tooling/photon/photon-effect-mcp-api.md#分段与速度曲线)，改动验证见[Photon 专项回归](../../../docs/standards/workflow/game-testing.md#photon-专项回归)。 |
| 工程事务、资源路径、保存导出与 MCP 调试 | [Photon 工具手册](../../../docs/tooling/photon/README.md)，写入按实际能力、工程身份和 revision 执行 |
| 视觉对照及性能证据 | [性能工具](../../../docs/tooling/photon/photon-performance-tool.md)、[采集与离线分析脚本](../../../tools/photon/performance/README.md) |
| 规划或追溯 | [Photon 设计](../../../docs/design/photon/README.md)、[Photon 历史与证据](../../../docs/records/photon/README.md) |

制作与视觉对照使用透视视角，核对比例、方向、阶段与实际运行对象。保存、导出、运行表现和性能分别验收。常规采集优先复用已核对的脚本入口，先按手册识别预览、离线审计与显式运行参数。游戏启动、采集、编辑和写入须在本轮授权内。遇到缺失能力、未知参数或未约定变更，按[停问规则](../../../docs/standards/workflow/preparation.md#开始任务前)暂停相关操作。
