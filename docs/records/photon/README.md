# Photon 阶段记录

范围：本目录所属正文；维护：2026-11-10。旧阶段报告及交接中的当前、下一步受原日期和分支限制，不替代女皇工作区进度。

部分报告引用已删除的自建模型源码；这些路径保留为历史定位，不是当前可用入口。源码删除于提交 `71ab0197`，可在其父提交中按原路径追溯；具体验收结论仍以各报告及当时证据为准。

| 留存依据 | 入口 |
|---|---|
| 释放瞬间实测、对照及未完成目标 | [女皇激光释放瞬间实测与优化](laser-release-profile.md) |
| 依赖版本变化与适配证据 | [Photon、LDLib2 与 KilaGraph 依赖升级](photon-dependency-upgrade.md) |
| 编辑器设计来源、接入及验证 | [Photon 原始编辑器设计恢复（2026-10-22）](photon-editor-design-restore-20261022.md) |
| 制作故障、性能和验收历史 | [Photon 制作、故障与验收历史](photon-effect-authoring-history.md) |
| 重构阶段交接和阴性结果 | [特效重构交接文档（2026-10-27 版）](photon-effect-rewrite-handoff-20261027.md) |
| G1 编写范围、接口与检查 | [G1 全部代码优先实施记录](photon-g1-code-stage-20261021.md) |
| 激光运行账本、数据与优化 | [真实女皇激光测试与优化方案](photon-laser-optimization-20261024.md) |
| 性能对照、假设、失败及未完成验证 | [历史性能审查与优化计划](photon-performance-audit.md) |
| 历史采样数据与优化证据 | [Photon 性能优化与采样](photon-performance.md) |
| 重设计各阶段实施与缺口 | [Photon 重设计实施进度](photon-redesign-progress.md) |
| 移除范围、兼容保护与回退来源 | [Photon 自建系统移除实施记录](photon-removal-result.md) |
| 渲染成本、架构候选与实测 | [Photon 渲染架构优化报告（含 Mixin 方案）](photon-render-architecture-mixin-20261024.md) |
| 资源往返、失败样本及未完成验收 | [G1 全量资源往返与独立包验收](photon-resource-acceptance-20261021.md) |
| 静态修复、测试及待验证风险 | [Photon 静态审查修复与完整轨道接线](photon-static-fixes-20261021.md) |
| 原工作区进度、实验与恢复来源 | [Photon 历史工作区记录](photon-workspace.md) |
| 同条件世界特效前后测量 | [世界特效性能前后对比（2026-10-18）](photon-world-performance-comparison.md) |

## 历史源码定位

以下源码已在提交 `71ab0197` 删除，使用 `git show 71ab0197^:<原路径>` 可读取删除前版本。报告中的行号属于报告原日期的检出，不保证与删除前版本一致；复核数值时须同时核对该报告记录的基线提交。

| 历史类型 | 仓库内原路径 |
|---|---|
| `PhotonModelOutput` | `src/main/java/org/unitego/lobecorp/client/photon/model/PhotonModelOutput.java` |
| `PhotonModelProject` | `src/main/java/org/unitego/lobecorp/client/photon/model/project/PhotonModelProject.java` |
| `PhotonModelWorkspace` | `src/main/java/org/unitego/lobecorp/client/photon/model/project/PhotonModelWorkspace.java` |
| `LcPhotonModelOutputTypes` | `src/main/java/org/unitego/lobecorp/registry/client/photon/LcPhotonModelOutputTypes.java` |
| `PhotonModelWorkspaceMesh` | `src/main/java/org/unitego/lobecorp/client/photon/model/project/PhotonModelWorkspaceMesh.java` |
| `PhotonModelEditUtil` | `src/main/java/org/unitego/lobecorp/util/photon/model/editor/PhotonModelEditUtil.java` |
| `PhotonModelWorkspaceResources` | `src/main/java/org/unitego/lobecorp/client/photon/model/project/PhotonModelWorkspaceResources.java` |
| `PhotonModelPoseSampler` | `src/main/java/org/unitego/lobecorp/util/photon/model/PhotonModelPoseSampler.java` |
| `PhotonModelGeometryUtil` | `src/main/java/org/unitego/lobecorp/util/photon/model/PhotonModelGeometryUtil.java` |
| `PhotonModelClipUtil` | `src/main/java/org/unitego/lobecorp/util/photon/model/PhotonModelClipUtil.java` |
| `PhotonModelBindings` | `src/main/java/org/unitego/lobecorp/client/photon/model/PhotonModelBindings.java` |
| `PhotonModelRenderScenario` | `src/bench/java/org/unitego/lobecorp/client/bench/PhotonModelRenderScenario.java` |
