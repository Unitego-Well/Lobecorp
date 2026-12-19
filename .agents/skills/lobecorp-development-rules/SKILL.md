---
name: lobecorp-development-rules
description: Lobecorp 项目代码规范统一入口；按必读、条件必读和按需示例定位 Java、注册、翻译及领域约束。
---

# Lobecorp 代码规范技能

范围：Lobecorp 的 Java 开发、代码结构和领域约束。新增或修改项目 Java 源码前使用本技能；代码审查、设计及规范查询按实际范围使用。项目规范只保留一份正文，本技能维护读取顺序和条件。

## 必读：Java 源码修改

1. 读取[Java 25 与代码风格](../../../docs/standards/java-and-architecture.md#java-25-与代码风格)，按本次代码适用范围执行。格式配置以[项目 EditorConfig](../../../.editorconfig)为准。
2. 按下表选择与当前工作相关的系统和领域约定。
3. 已读且未变化的正文不重复读取；本技能、索引和示例不替代规范正文。
4. 需要 IDE 诊断或排查 IDEA 连接时，按下方 IDEA 专项流程读取对应宿主技能；不得用 Rider 结果替代 IDEA 结果。

## 条件必读

命中场景时，在上述基础上读取对应正文及相关章节；多个场景同时命中时分别读取。

| 任务涉及 | 必须补读 |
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

1. 先确认真实 `projectPath`、IDE 类型和当前任务可用的 IDEA 工具；IDEA 与 Rider 的连接、索引和诊断彼此独立。
2. 需要检查 Java 文件时，优先使用 IDEA 只读诊断工具（例如 `get_file_problems`），并记录文件路径、项目路径、错误/警告范围和工具实际返回；工具不可用时标明“IDE 诊断未执行”。
3. 对完整限定名规范，先在 Java 源码正文中进行文本筛查，再用 IDEA 类型解析或导入/引用诊断确认是否为可导入类型；不把字符串、资源 ID、`package`/`import`、序列化边界和必要消歧限定名误报为违规。
4. IDEA 检查通过只表示当前 IDE 诊断未报告问题，不代表规范、编译、运行、Data、视觉或性能验收全部通过。
5. Java 任务按[验证与测试](../../../docs/standards/validation-and-testing.md)选择证据。需要 IDE 检查或局部格式化时参考[任务收尾](references/idea-validation.md#java-任务收尾)；纯代码检查保持只读。

通用授权与执行按[项目入口](../../../AGENTS.md)所指共享协议执行。

## 输入、输出与边界

输入：真实项目目录、动作和代码领域。输出：必读及条件必读正文、按需示例与系统页；不复制规范正文，不自动构建或启动游戏。
