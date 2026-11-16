---
name: lobecorp-development-rules
description: Lobecorp的Java、Definition常量注册、registry.translation翻译、Encounter/Horde及Bench规范入口；只在当前任务实际属于该项目时使用。
---

# Lobecorp 开发规则导航

用于 Lobecorp 的 Java 开发、包职责整理、登记、Encounter/Horde、翻译及 Bench/Mixin 边界工作。这里只定位项目规则正文，不维护第二套规则。

由[项目入口](../../../AGENTS.md)进入本技能；已读且未变化的入口不重复读取。按当前任务选择：

- Java、接口、常量、包分类、登记、翻译或 Bench/Mixin：[Java 与包规范](../../../docs/standards/development/java-and-packages.md)的对应章节；Java 写法另读 [Java 25 专项](../../../docs/standards/development/java-25-language-and-comments.md)。
- 注册对象引用、延迟包装、名称控制行为或定义扩展设计：[注册设计与审查](../lobecorp-registration-design/SKILL.md)。
- Encounter 玩法、Horde 公共层、玩法常量或业务翻译：[Encounter 结构规范](../../../docs/standards/development/encounter-structure.md)。
- 系统行为与当前实现：[系统索引](../../../docs/systems/README.md)中匹配的契约，再核对实际源码；目标规范不等于迁移完成。
- 工具、运行或过程文档：按项目入口链接读取对应专项正文。
- 游戏开发启动与测试窗口：读取[测试窗口原生最大化](../../../docs/standards/workflow/game-testing.md#测试窗口原生最大化)，按该正文使用开关和执行时机；不在技能复制第二套规则。

通用授权与执行按[项目入口](../../../AGENTS.md)所指共享协议执行。本文件只提供导航。

## 输入、输出与边界

输入：真实项目目录与本次修改领域。输出：适用规范与系统页的位置；不独立定义规范，不自动构建或启动游戏。
