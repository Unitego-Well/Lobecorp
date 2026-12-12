# Photon 需求与设计

范围：本目录所属正文；维护：2026-11-10。需求、设计和执行方案按原状态读取，待验收项未因归类完成。

部分历史方案引用的自建模型源码已在提交 `71ab0197` 中删除；原路径及恢复方式见[历史源码定位](../../records/photon/README.md#历史源码定位)，不能将旧计划视为现有功能。

| 留存依据 | 入口 |
|---|---|
| 性能归属口径、测量设计及优化候选 | [特效逐对象性能检测与关键优化计划](photon-detailed-performance-plan.md) |
| 运行时分层、迁移及等价性设计 | [特效运行时底层重构方案（EffectAsset / EffectInstance）](photon-effect-architecture-rewrite-20261026.md) |
| 历史执行顺序、实测与交接边界 | [特效底层重构执行计划（交接版）](photon-effect-rewrite-execution-plan-20261026.md) |
| 极端场景执行步骤和阶段记录 | [Photon 极端优化执行文档（供 GPT 编码代理）](photon-extreme-execution-gpt-20261025.md) |
| 极端负载定义、预算与优化路线 | [Photon 极端场景优化计划（最坏情况）](photon-extreme-optimization-plan-20261025.md) |
| 激光测试账本、诊断与优化设计 | [真实激光架构级诊断与优化方案（含光影）](photon-laser-architecture-20261024.md) |
| 已移除模型扩展的设计和验收目标 | [模型特效与高级特性重设计方案](photon-model-redesign.md) |
| 历史重写需求及资源兼容边界 | [特效系统重写需求与现有文件兼容契约](photon-rewrite-requirements.md) |
