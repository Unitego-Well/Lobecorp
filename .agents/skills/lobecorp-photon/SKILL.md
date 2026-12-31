---
name: lobecorp-photon
description: Lobecorp Photon 特效制作、编辑器与资源事务、命名动画、运行排查、视觉验收及性能入口。通用游戏输入与接管交给游戏操控技能。
---

# Lobecorp Photon

先明确目标是资源制作、系统实现还是已有结果核查。输入为当前工作区、目标工程或资源、预期表现与授权范围。涉及 MCP 编辑时必读[事务顺序](../../../docs/tooling/photon/photon-effect-mcp-api.md#使用顺序)，实际连接须核对 `effect_capabilities` 和 `effect_state`。涉及运行实例、截图、输入或 Debug 时转到[游戏操控技能](../lobecorp-game-control/SKILL.md)准备目标环境。

## 编辑器入口与现行边界

- **原生入口** `/photon_editor`：保留 Photon 原生界面，隐藏项目扩展对象与命名动画专用轨道。
- **扩展入口** `/lobecorp photon_editor`：
  - `视图`：`命名动画工作区`（含工程预览轨道 `lobecorp_animation_preview`，发布 FX 时排除），开启性能诊断属性时附带 `性能分析`。
  - `工具`：按 **曲线与关键帧**、**预览与播放控制**（支持动态一键关闭区间循环/独显/临时参数覆盖，含 `BeamEmitter` 宽度与长度预览及左上角状态徽标）、**发射器批处理与诊断**（分组批量修改、9 类本地化模块剪贴板与预设库、材质/渲染诊断）、**快捷键与使用指南** 分组。
  - **上下文与检视器**：`ActivatorTrack` 右键与右侧检视器直达激活行为配置；`RendererSetting` 保留原生 `Layer` / `Order` 并提供 `视线深度排序` 与 `不透明像素遮挡`；内部形状 `lobecorp_spacetime_rift_rim` 在普通粒子下拉菜单隐藏。
  - 原激光组合工作区、`.mfxlib` 特效库面板、重复工程预览弹窗与裸 `"NBT"` 规则弹窗已移除，不再向通用编辑器添加单一实体硬编码。

## 按需读取

| 当前任务 | 按需读取 |
|---|---|
| 084 风格构思、跨场景参考、分层时序与观感复审 | [084 特效设计](../lobecorp-084-vfx/SKILL.md)与[参考对照](../lobecorp-084-vfx/references/catalog/README.md) |
| 特效设计、分层、武器刀光与战斗反馈、复刻参考或渲染问题 | [制作经验](../../../docs/reference/effects/effect-authoring-lessons.md)（含[武器刀光与战斗反馈](../../../docs/reference/effects/effect-authoring-lessons.md#武器刀光与战斗反馈2026-11-28)）、[具体特效契约](../../../docs/systems/effects/README.md) |
| 原生和扩展编辑器、发射器、命名动画、运行实例 | [Photon 系统契约](../../../docs/systems/photon/README.md)、[光子编辑器](../../../docs/systems/photon/photon-editor.md) |
| 普通 FX 分段、释放段与速度曲线 | 先暂停并读取工程版本，通过编辑事务保存时间轴，再播放并回读实际切段位置。参数见[分段与速度曲线](../../../docs/tooling/photon/photon-effect-mcp-api.md#分段与速度曲线)，验证按下方验收规则和[项目验证与测试](../../../docs/standards/validation-and-testing.md)执行。 |
| 工程事务、资源路径、保存导出与 MCP 调试 | [Photon 工具手册](../../../docs/tooling/photon/README.md)，写入按实际能力、工程身份和 revision 执行 |
| 视觉对照及性能证据 | [性能工具](../../../docs/tooling/photon/photon-performance-tool.md)、[采集与离线分析脚本](../../../tools/photon/performance/README.md) |
| 规划或追溯 | [Photon 设计](../../../docs/design/photon/README.md)、[Photon 历史与证据](../../../docs/records/photon/README.md) |

## 验收与约束

制作与视觉对照使用透视视角，核对比例、方向、阶段与实际运行对象。按目标选用静态诊断、编译（不打包）、DataGen、纯 JVM 测试、保存/导出或实机视觉证据；不逐项执行，也不互相替代。游戏启动、采集、编辑和写入须在本轮授权内。遇到缺失能力、未知参数或未约定变更，按[停问规则](../../../docs/standards/workflow-and-workspace.md#开始任务前)暂停相关操作。

## 制作标准与前置约束（持续生效）

- 一次只推进一个特效。动工前从多个渠道查找参考（含二创和 B 站），提供贴近游戏内表现的视觉预览，经用户确认后制作。像素风特效保留像素间混合过渡。
- Photon 刀光使用无贴图特效，兼顾原生着色器与移动实体平滑跟随。研究固化成框架或技能前，先完成轻量实机预览。调校优先复用 Photon 可视化工作台和 MCP，使用已获授权的客户端与截图能力提供实机证据供用户验收。

- **先摸透再动手**：修改或新建 Photon 特效前，须先掌握 Photon 原生机制与本项目扩展（重点核对 `laser_spell` 的分层与持续做法、非动画进度的周期动画扩展，以及防止多次循环后粒子消失或重置的处理方式），禁止盲目硬写。
- **纹理复用优先**：优先盘点并直接复用项目现有纹理资产（如 `assets/lobecorp/textures/particle/` 下已有素材），能复用/组合则不另造新贴图；动工前必须先提供视觉预览经用户确认。
- **084 画风基准**：以《边狱巴士》（084）高对比锐利发光/矢量光效为标准，远离甜腻霓虹糊团与笨重 3D 实心曲面块。
- **入场 / 持续 / 出场三段硬分离**：所有持续类特效统一实行 `enter`（入场）/ `loop`（持续循环）/ `exit`（出场释放）三段分离，结合 Photon2 原生 Timeline `Sections`（`Control: AUTO` / `DRAIN`）与项目扩展，确保跨循环不重置、多次循环不消失、退场自然消散。
- **改完留档与独立提交**：每轮调研与实机修改须同步记录到 `docs/records/` 工作日志，验收后按功能做独立 Git 提交。
