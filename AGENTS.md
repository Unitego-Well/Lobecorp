# Lobecorp 项目规则入口

通用沟通、授权、执行、验证、协作与清理以共享全局工作协议（`~/.agents/AGENTS.md`）为唯一正文；文档分层遵循通用文档管理（`~/.agents/standards/document-management.md`）。项目只维护自身技术约束；历史快照中的通用条款与共享协议不一致时，以共享协议为准。

本入口适用于当前仓库；嵌套仓库（例如 `run/client/*`）内部的 AGENTS.md 仅对其自身仓库生效。

AI 每个有改动的阶段都须验证、单独提交 Git，并通知用户查看或提供人工测试方法。大范围修改前须按[工作区与备份](docs/standards/workflow/tools-and-workspaces.md#大范围修改的工作区与备份)完成准备。默认验证限于静态检查与无需启动游戏的代码测试，游戏及无头游戏验证须用户明确要求。详见[阶段验证与提交](docs/standards/workflow/validation-and-delivery.md#阶段验证与提交)。

按当前请求选择读取范围：问候、闲聊、简单确认及与项目无关的问题直接回复，不调用工具或加载本入口链接。工作目录位于本仓库不代表已经开始开发任务。已注入或已读且未变化的规则不重复读取。

涉及项目时，先定位当前问题，只读取下表与当前动作直接相关的正文或章节；表格是可选导航，不是开工清单。新增或修改本项目 Java 源码前，必须读取[项目开发规则技能](.agents/skills/lobecorp-development-rules/SKILL.md)，并按照其中的必读、条件必读和按需入口选择规范。文档编辑不自动加载 Java、游戏、特效或 DS 流程；简单操作不额外生成计划、报告或交接。

根据任务意图主动发现并使用匹配的技能和工具，无需用户记忆或点名；只加载当前任务需要的入口，并按实际可用性选择。常用操作按[快捷脚本规则](docs/standards/workflow/tools-and-workspaces.md#常用操作脚本化)使用；遇到约定未覆盖的操作或影响执行的问题，按[停问规则](docs/standards/workflow/preparation.md#开始任务前)处理。

| 当前任务 | 适用正文 |
|---|---|
| 功能定位、当前契约与项目工具链 | [系统索引](docs/systems/README.md)、[工具手册](docs/tooling/README.md)及其中匹配入口；智能路由（`~/.agents/skills/windows-jvm-smart-routing/SKILL.md`） |
| 符号和调用关系、架构分析或工具选择 | [工具选择](docs/tooling/README.md#按任务选择工具)；架构建图及增量维护另读 [Normify 技能](.agents/skills/lobecorp-normify/SKILL.md) |
| Java、接口、常量、包分类、注册、翻译、Bench/Mixin 边界 | [项目开发规则技能](.agents/skills/lobecorp-development-rules/SKILL.md)；[开发规范索引与示例](docs/standards/development/README.md) |
| Encounter、Horde、具体玩法归属、玩法常量与翻译登记 | [Encounter 结构规范](docs/standards/development/encounter-structure.md) |
| 工作树、外部制品、测试场景、模型格式、资源命名、接口复用、项目收尾 | [工作流程](docs/standards/workflow/README.md)中的对应专项章节 |
| 实体、AI、技能、动画、同步或星束命中 | [实体契约](docs/standards/development/entity-contracts.md)对应章节及实际可用专项 Skill |
| 游戏连接、输入、截图、后台接管、Debug 或冒烟 | [游戏操控技能](.agents/skills/lobecorp-game-control/SKILL.md) |
| Photon 特效制作、编辑器、资源事务、调试与验收 | [Photon 技能](.agents/skills/lobecorp-photon/SKILL.md) |
| 文档、技能、索引、报告、计划、记忆与交接 | [项目文档维护技能](.agents/skills/lobecorp-documentation/SKILL.md)。编辑技能另读共享技能编写规范（`~/.agents/standards/skill-authoring.md`） |
| DS 委派或接续 | 共享 DS 协作（`~/.agents/standards/ds-collaboration.md`）；项目版本化[协作入口](docs/standards/collaboration/ds-collaboration.md)及 [DS 执行规则](docs/standards/collaboration/ds-execution-rules.md)，仅适用 DS 专属部分 |
| 子代理配置与项目分工 | [子代理模型、渠道与最低推理档位](docs/standards/collaboration/subagents.md)及[工作区入口](docs/tooling/workspaces/workspace-layout.md) |

项目共用报告、经验及分支专属材料按代理文档正文归属；原始项目只链接各工作入口，不复制其他工作的进度与问题。公共规范随 Git 提交同步，保留分支专属补充与冲突；共享协议及专项工具能力以当前实际入口为准。

已知目标路径时直接读取所需正文；仅在无法定位时使用[文档总览](docs/README.md)或[技能导航](.agents/README.md)查找匹配入口，找到即停止展开。不要递归读取链接、默认加载全部技能，或为“准备可能用到”而预加载历史、记忆和参考。
