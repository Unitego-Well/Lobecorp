---
name: lobecorp-development-rules
description: Lobecorp 的 Java、注册、资源与领域约定。按涉及的代码和问题查询。
---

# Lobecorp 代码规范技能

Java 修改遵照 [Java 25 与代码风格](../../../docs/standards/java-and-architecture.md#java-25-与代码风格)和[项目 EditorConfig](../../../.editorconfig)。只查涉及的约定，复用仍有效的证据。IDEA 诊断或连接问题见本页专项，Rider 的结果不能替代 IDEA。

## 按领域选择

| 任务涉及 | 对应约定 |
|---|---|
| 注册声明、注册项引用、延迟包装或定义扩展 | [注册设计与审查](../lobecorp-registration-design/SKILL.md)、[注册与 API 复用](../../../docs/standards/java-and-architecture.md#注册与-api-复用) |
| 翻译键、名称与 DataGen 翻译 | [项目 DataGen 规则](../../../AGENTS.md)。涉及 Encounter 时另读[领域契约](../../../docs/standards/domain-contracts.md) |
| Encounter、Horde、具体玩法及其归属 | [Encounter 结构规范](../../../docs/standards/domain-contracts.md) |
| 实体、AI、技能、动画、同步或星束命中 | [实体、技能与表现契约](../../../docs/standards/domain-contracts.md)的相关章节 |
| 事件订阅、监听或分发 | [事件监听规范](../../../docs/systems/core/events.md#订阅规则) |
| 新增或调整 API、系统、抽象、接口或依赖 | [接口与依赖复用](../../../docs/standards/java-and-architecture.md) |
| Bench、Mixin 或相关辅助类 | [系统索引](../../../docs/systems/README.md)中的对应契约 |
| IDEA 连接、索引或工具缺失 | [连接核对与恢复后验证](references/idea-validation.md#连接核对与恢复后验证) |
| IDEA 代码检查、Java 诊断或语义验证 | [诊断与规范检查](references/idea-validation.md#诊断与规范检查) |
| IDEA 外部修改后的链接或配置核对 | [工具与状态核对](references/idea-validation.md#工具与状态核对) |

## 按需读取

- [开发规范索引](../../../docs/standards/README.md)按主题列出正文；[代码规范示例](../../../docs/standards/code-examples.md)提供对应源码片段与路径，按需要查阅。示例只说明局部写法，不代表整个文件符合规范。
- 从[系统索引](../../../docs/systems/README.md)选择与任务相关的系统契约，并核对实际源码；目标规范不等于迁移完成。
- 工具、运行或过程文档按[项目入口](../../../AGENTS.md)选择。涉及游戏开发启动与测试窗口时，读取[日志与游戏控制](../../../docs/standards/validation-and-testing.md#日志与游戏控制)。

## 项目专项约定

- 通用贴图、GeckoLib 专用贴图、模型和动画遵循[资源目录规则](../../../docs/standards/java-and-architecture.md#资源目录规则)。
- 镜像动画显式声明，依赖非镜像注册项并在注册阶段处理缓存。Molang 自定义查询和函数注册到 GeckoLib，每次播放使用独立求值上下文。首次播放或追踪发送全量动画状态，后续只同步字段变化，正常时钟推进无需发包。
- 武器共用一个物品类并映射到实体技能系统。攻击碰撞经服务端骨骼与附件链路判定。SDF 切割体与虚拟实体通过可选适配层接入，保持核心独立。字体特效接入原版 Minecraft 字体体系并保留原版功能。
- 异想体收容优先实现玩家亲自管理，员工派遣留作扩展。注册模型避免字符串判断和膨胀的 `record`，声明注册项时可传自身 ID。优先避免 `ThreadLocal`。
- 仅在明确的全项目硬编码专项审查中扩大到项目范围。日常检查聚焦本次改动及受影响的取值来源。

## IDEA 代码验证流程

涉及未保存内容、类型或引用歧义时，核实实际项目与 IDE，再按需查[IDEA 连接与代码检查](references/idea-validation.md)。语义结果与文本匹配分开，排除字符串、资源标识、包和导入声明、序列化边界及必要消歧。只读审查不触发构建、格式化或启动游戏。
