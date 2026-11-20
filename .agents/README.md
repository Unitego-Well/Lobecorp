# 项目技能导航

维护：2026-11-19。按任务选择入口，在技能内阅读必读正文和需要的专项章节。项目规则见[项目规范](../docs/standards/README.md)，快捷命令见[脚本索引](../tools/README.md)。

| 分类 | 入口 |
|---|---|
| 代码规范、必读规则与示例入口 | [lobecorp-development-rules](skills/lobecorp-development-rules/SKILL.md) |
| 注册设计与审查 | [lobecorp-registration-design](skills/lobecorp-registration-design/SKILL.md) |
| 架构建图 | [lobecorp-normify](skills/lobecorp-normify/SKILL.md) |
| Photon 制作、编辑、运行调试、视觉与性能 | [lobecorp-photon](skills/lobecorp-photon/SKILL.md) |
| 游戏连接、后台接管、输入、截图、Debug 与冒烟 | [lobecorp-game-control](skills/lobecorp-game-control/SKILL.md) |
| 文档与技能归属、维护、合并及引用检查 | [lobecorp-documentation](skills/lobecorp-documentation/SKILL.md) |
| 工作区同步 | [lobecorp-workspace-sync](skills/lobecorp-workspace-sync/SKILL.md) |

## 自然语言定位

新增或修改本项目 Java 源码时，先读取开发规则技能，并按其必读和条件必读入口读取规范；需要 IDEA 连接恢复、代码验证或代码检查时，继续按技能中的 IDEA 专项入口读取；只需查找示例时按需进入[代码规范示例](../docs/standards/development/code-examples.md)。

涉及注册包重设计、通过字符串或 ID 引用注册项、延迟注册提前取值、名称判断行为或公共定义扩展性时，读取上表的注册设计与审查技能；普通资源命名问题不因此自动进入注册审查。

当前游戏改动的“进游戏看看”“测一下能不能正常玩”“做个冒烟测试”等请求，从游戏操控技能进入冒烟流程。旧名 `lobecorp-java-smoke-test` 和 `lobecorp-mcp-background-control` 可显式调用并转发到对应流程。
