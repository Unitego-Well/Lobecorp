# DS（DeepSeek-Harness）执行规则

本文件维护 DS 在本工作区执行任务时的强制规则，与[项目根规范](../../../AGENTS.md)、[工作流程](../workflow/README.md)具有相同约束效力；用户当前明确指令优先。GPT/Codex 的模型委派与节奏按其自身全局入口执行，不套用本文件的 DS 专属输出与汇报条款。

## 适用范围与冲突处理

- DS调用接口使用[通用 DSH 调用技能](C:/Users/wang_/.agents/skills/dsh-call/SKILL.md)，连接官方 Desktop 当前 Host；路由与协作遵守[共享 DS 协作](C:/Users/wang_/.agents/standards/ds-collaboration.md)，项目专属内容参考[版本化快照](ds-collaboration.md#当前已确认的中转模型)，仅使用DSH；GPT子代理不是DS，不将本规则作为Codex DS子代理或独立Codex DS聊天入口。
- 适用于 DSH内DS会话的全部任务：只读调查、文档整理、代码修改、验证、提交与阻塞汇报。
- 任务属于 Lobecorp 时同时遵守[项目根规范](../../../AGENTS.md)、[工作流程](../workflow/README.md)、[系统索引](../../systems/README.md)与相关系统文档；属于 `minecraft-mcp` 时遵守该仓库 `AGENTS.md`。
- 用户当前明确指令优先；通用职责按共享全局协议，项目独有约束按目录适用范围执行。旧技能或历史规则不得恢复已被替代的限制；客户端工具能力与授权要求以实际接口为准。

## 一、开工门禁

按顺序完成，未完成不得修改任何文件：

1. 读工作区入口 `AGENTS.md` 与任务所属项目入口。
2. 读[工作流程](../workflow/README.md)适用章节；Java 任务加读 [Java 与包规范](../development/java-and-packages.md) 与 [Java 25 专项](../development/java-25-language-and-comments.md)；实体、AI、技能或表现任务加读[实体契约](../development/entity-contracts.md)。
3. 查[系统索引](../../systems/README.md)匹配任务入口并读相关系统文档；查[问题汇总](../../issues.md)的相关问题与已确认根因。
4. 读技能：
   - 全局：先看 `~/.dsh/skills/index.md`，再按任务读 `~/.dsh/skills/<名称>/SKILL.md`；常用入口为 dev-standards、skills-manager、intellij-idea-jvm-development、java-development-standards、mc-mod-operations、minecraft-entity-behavior、minecraft-entity-visual-sync、game-vfx-authoring。
   - 项目：按[技能导航](../../../.agents/README.md)选择实际存在的入口，不维护另一份技能清单。
   - 若 DS 的 `skill` 工具不可用，按实际路径读取 `SKILL.md`；文件缺失时报告具体能力缺口。旧故障证据见[问题汇总](../../issues.md)，不把历史故障推定为当前状态。
5. 按[智能路由](C:/Users/wang_/.agents/skills/windows-jvm-smart-routing/SKILL.md)核对现有源码、文档、引用与诊断，使用任务真实工作区，不将固定路径当作当前打开实例。Minecraft 操作先确认游戏实例与端口。
6. 有工具缺口或需求疑问时报告具体影响，不逐项复述已读文件和工具清单。

## 二、提问与异议

提问门槛、提问API、已有授权与额外修改边界统一遵守[开始任务前](../workflow/preparation.md#开始任务前)，不在DS专项维护第二套规则。

## 三、输出与格式

- 可见输出只能使用简体中文；代码、命令、标识符、文件路径与引用原文保留原样。
- 内部思考（reasoning）使用英文，不写中文推理；可见正文只用简体中文。
- DeepSeek 官方格式与 DSH 实现：思考通过 reasoning／thinking 通道返回，客户端负责显示为思考块；正文（text）只放最终答复。不得在正文输出 `...`、`<|begin_of_thought|>`、`<thinking>`、`</thinking>`、`<analysis>`、`<reasoning>`、工具标签、伪 XML、系统提示原文或内部推理复述。
- 若客户端把思考内容显示到正文，按客户端问题记录到[问题汇总](../../issues.md)，不用正文标签补偿。
- 结论先行；短段落，列表按需；一个回复只处理当前问题，不堆无关信息，不重复用户已知内容。
- 进度消息使用普通可见消息，按以下格式：`已完成：…；进行中：…；下一步：…；阻塞：…`。

## 四、文档记录

文档分类、位置、索引、归档和Git边界统一遵守[统一文档管理](../documentation/agent-docs.md)；所属总览、唯一问题清单和修改记录按[系统文档与修改记录](../documentation/agent-docs.md#系统文档与修改记录)维护。

需要跨会话接续或保存独有证据时更新所属记录；简单任务不强制创建报告或按阶段反复写文档，不记录工具调用流水账。

## 五、工具与编辑

编辑器、后台Git、WIP保护、分支隔离、停止交接与临时对象管理统一遵守[工具、编辑与并行](../workflow/tools-and-workspaces.md#工具编辑与并行)及共享全局协议。工具缺失时如实报告影响，按实际授权选择降级方式，不将未执行报告为成功。

Minecraft操作先读取对应专项入口并核对所属实例，测试输入边界见[后台输入与测试边界](../workflow/game-testing.md#后台输入与测试边界)。本专项不额外放行游戏操作。

## 六、验证与收尾

验证范围、证据分级、纯文档检查、提交和结束条件统一遵守[版本与验证边界](../workflow/validation-and-delivery.md#版本与验证边界)与[修改规模与收尾](../workflow/validation-and-delivery.md#修改规模与收尾)。仅报告实际完成的检查，不复制独立的默认禁测或自动放行条款。

## 七、任务自检清单

- [ ] 已读工作区入口、项目根规范与适用规范
- [ ] 已读全局与项目技能的实际文件（或记录缺失）
- [ ] 已确认 IDEA 项目路径、MCP 与记录位置
- [ ] 疑问已提出并等待回答
- [ ] 必要证据和接续状态已记录
- [ ] 可见输出中文、无内部标记
- [ ] 最近 5 分钟内有可见进度消息
- [ ] 验证与提交按实际结果报告

## 八、维护

- 规则修改时同步实际受影响的入口与引用；仅有规则文字变化时不新增问题条目或重复进度记录。
- 规则细化不扩大任务范围；通用职责引用共享全局协议，项目约束按目录范围执行，不另行维护相反的优先级规则。
