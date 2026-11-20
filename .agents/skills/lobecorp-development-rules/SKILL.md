---
name: lobecorp-development-rules
description: Lobecorp 项目代码规范统一入口；按必读、条件必读和按需示例定位 Java、注册、翻译及领域约束。
---

# Lobecorp 代码规范技能

范围：Lobecorp 的 Java 开发、代码结构和领域约束。新增或修改项目 Java 源码前使用本技能；代码审查、设计及规范查询按实际范围使用。项目规范只保留一份正文，本技能维护读取顺序和条件。

## 必读：Java 源码修改

1. 读取[Java 与包规范](../../../docs/standards/development/java-and-packages.md)中常量与可见性、成员排列、接口命名、注释、方法与代码块、包与职责分类，以及本次改动涉及的其他章节。
2. 读取[Java 25 语法与注释规范](../../../docs/standards/development/java-25-language-and-comments.md)，按本次代码适用范围执行；格式配置以[项目 EditorConfig](../../../.editorconfig)为准。
3. 已读且未变化的正文不重复读取；本技能、索引和示例不替代规范正文。
4. 代码检查、IDE 诊断或 IDEA 连接异常时，按下方 IDEA 专项流程读取对应宿主技能；不得用 Rider 结果替代 IDEA 结果。

## 条件必读

命中场景时，在上述基础上读取对应正文及相关章节；多个场景同时命中时分别读取。

| 任务涉及 | 必须补读 |
|---|---|
| 注册声明、注册项引用、延迟包装或定义扩展 | [注册设计与审查](../lobecorp-registration-design/SKILL.md)；[注册引用与定义设计](../../../docs/standards/development/java-and-packages.md#注册引用与定义设计) |
| 翻译键、名称与 DataGen 翻译 | [翻译归属](../../../docs/standards/development/java-and-packages.md#翻译归属)；涉及 Encounter 时另读其翻译登记章节 |
| Encounter、Horde、具体玩法及其归属 | [Encounter 结构规范](../../../docs/standards/development/encounter-structure.md) |
| 实体、AI、技能、动画、同步或星束命中 | [实体、技能与表现契约](../../../docs/standards/development/entity-contracts.md)的相关章节 |
| 事件订阅、监听或分发 | [事件监听规范](../../../docs/systems/core/events.md#订阅规则) |
| 新增或调整 API、系统、抽象、接口或依赖 | [接口与依赖复用](../../../docs/standards/development/api-reuse.md) |
| Bench、Mixin 或相关辅助类 | [Bench、Mixin 与辅助类](../../../docs/standards/development/java-and-packages.md#benchmixin-与辅助类) |
| IDEA 连接、索引或工具缺失 | [连接核对与恢复后验证](references/idea-validation.md#连接核对与恢复后验证) |
| IDEA 代码检查、Java 诊断或语义验证 | [诊断与规范检查](references/idea-validation.md#诊断与规范检查) |
| IDEA 外部修改后的链接或配置核对 | [工具与状态核对](references/idea-validation.md#工具与状态核对) |

## 按需读取

- [开发规范索引](../../../docs/standards/development/README.md)按主题列出正文；[代码规范示例](../../../docs/standards/development/code-examples.md)提供对应源码片段与路径，按需要查阅。示例只说明局部写法，不代表整个文件符合规范。
- 从[系统索引](../../../docs/systems/README.md)选择与任务相关的系统契约，并核对实际源码；目标规范不等于迁移完成。
- 工具、运行或过程文档按[项目入口](../../../AGENTS.md)选择；涉及游戏开发启动与测试窗口时，读取[测试窗口原生最大化](../../../docs/standards/workflow/game-testing.md#测试窗口原生最大化)。

## IDEA 代码验证流程

1. 先确认真实 `projectPath`、IDE 类型和当前任务可用的 IDEA 工具；IDEA 与 Rider 的连接、索引和诊断彼此独立。
2. 需要检查 Java 文件时，优先使用 IDEA 只读诊断工具（例如 `get_file_problems`），并记录文件路径、项目路径、错误/警告范围和工具实际返回；工具不可用时标明“IDE 诊断未执行”。
3. 对完整限定名规范，先在 Java 源码正文中进行文本筛查，再用 IDEA 类型解析或导入/引用诊断确认是否为可导入类型；不把字符串、资源 ID、`package`/`import`、序列化边界和必要消歧限定名误报为违规。
4. IDEA 检查通过只表示当前 IDE 诊断未报告问题，不代表规范、编译、运行、Data、视觉或性能验收全部通过。
5. 新增或修改 Java 源码的任务按[任务收尾](references/idea-validation.md#java-任务收尾)执行 IDEA 验证与局部格式化；纯代码检查保持只读。

通用授权与执行按[项目入口](../../../AGENTS.md)所指共享协议执行。本文件只提供导航。

## 输入、输出与边界

输入：真实项目目录、动作和代码领域。输出：必读及条件必读正文、按需示例与系统页；不复制规范正文，不自动构建或启动游戏。
