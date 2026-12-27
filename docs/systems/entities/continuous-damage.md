# 持续伤害模板、实例与行为触发

独立装备的 `PeriodicDamage` 按目标和装备键记录凝视、因乐癫狂、爱慕三种周期伤害，支持旧附件、离线暂停、到期、同键刷新和死亡清理。凝视的追击按武器栈单独计时。原整合项目的 `ACTION_TRIGGERED` 是开放给外部调用者的通用模板，当前三种内置武器只创建 `PERIODIC`。独立装备原样保留未识别条目，不执行未知模板。


## 注册与公共入口

系统复用现有服务端伤害流程，数据附件负责持久化和NeoForge原生同步，没有独立伤害扣值管线或载荷合并队列。

- `LcRegistrieKeys.CONTINUOUS_DAMAGE_TYPE` 注册行为模板；内置 `ContinuousDamageTypes.PERIODIC`（周期触发型）与 `ACTION_TRIGGERED`（行为触发型）。模板不保存某次施加的运行状态，也不固定为灼烧／流血伤害。
- `LcRegistrieKeys.DAMAGE_ACTION_TYPE` 注册可选行为。外部模组可以使用自身命名空间的DeferredRegister注册 `DamageActionType`，声明是否允许客户端报告、是否按字符数量批量计数。
- `api.damage.continuous.ContinuousDamages` 提供 `builder/apply/snapshot/view/remove/clear/report`。API对任意LivingEntity生效，实际变更只在服务端处理。
- `api.client.damage.DamageActionReports` 提供客户端 `report/textInput/textSubmitted`，其他GUI与输入实现可显式接入；不发送文本正文。

模板实现为 `ContinuousDamageType`，可扩展默认参数与纯行为筛选 `accepts`。两个内置模板默认伤害为0，默认间隔20tick；调用方需明确给出真实伤害参数。灼烧／流血等具体名称可以用作实例共存键，不是硬编码伤害规则。

## DamageTypeStack

不可变record保存：注册模板Holder、DamageSourceSpec、单次伤害、Lifetime、TriggerBudget、TriggerSchedule。附件使用 `Map<Identifier, DamageTypeStack>`；键负责共存，相同键完整覆盖且重置触发冷却，不同键独立结算。

| 部分 | 内容 |
|---|---|
| DamageSourceSpec | Minecraft伤害类型ResourceKey、明确的四色通道列表、可选施加者UUID、是否绕过无敌帧 |

新建的内置武器持续伤害以 `lobecorp:continuous_damage` 为基础键，触发时按通道构造带静态颜色标签的独立来源。既有实例和外部定义保留原有伤害类型键。旧的多色列表按首次出现顺序去重后同刻派发，空列表仍发送一次无显式颜色的伤害。一次触发共用一份次数预算。
| Lifetime | 剩余实体tick，-1不限时，0到期 |
| TriggerBudget | 剩余次数，-1不限次；ATTEMPT触发消耗，ACTUAL_DAMAGE实际资源损失才消耗 |
| TriggerSchedule | 间隔（至少1tick）、行为条件、共享或按行为类型独立冷却、剩余冷却 |

来源只保存UUID，不保存实体引用；伤害时解析当前维度已加载来源实体，暂不可用时使用无实体来源，但保存的UUID不丢失。四色列表与无敌帧开关覆盖本次DamageSource的对应标签，不修改共享DamageType或其他伤害来源。

`builder`从模板取默认值，实例可覆盖伤害和间隔，配置持续时间、次数、消耗方式及触发规则。所有实例与容器的查询快照不可变；修改通过API重新施加实现。

```java
var source = new DamageSourceSpec(DamageTypes.GENERIC,
        List.of(LcDamageType.PHYSICS), Optional.of(attacker.getUUID()), true);
var stack = ContinuousDamages.builder(ContinuousDamageTypes.PERIODIC, source)
        .damage(2).interval(20).duration(100)
        .charges(5, TriggerBudget.Consumption.ATTEMPT).build();
ContinuousDamages.apply(target, Lobecorp.id("example/burning"), stack);

var actionStack = ContinuousDamages.builder(ContinuousDamageTypes.ACTION_TRIGGERED, source)
        .damage(1).interval(10).duration(200)
        .charges(20, TriggerBudget.Consumption.ACTUAL_DAMAGE)
        .triggers(TriggerSchedule.CooldownMode.INDEPENDENT,
                new TriggerRule(DamageActions.TEXT_CHARACTER, ""),
                new TriggerRule(DamageActions.JUMP, "")).build();
ContinuousDamages.apply(target, Lobecorp.id("example/action_damage"), actionStack);
```

以上是接入示例，不会自动给现有实体或饰品施加效果。

## 触发与计时

服务端 `EntityTickEvent.Post` 沿用既有唯一入口推进。每次先推进时长与冷却，再结算本tick到期的周期伤害与移动／转向等行为，最后移除到期实例；持续时间与触发间隔同时耗尽时仍结算最后一次伤害。周期型首次等完整间隔，行为型首次匹配立即触发。

冷却中行为直接丢弃，不累计、不消耗次数。共享冷却覆盖实例全部行为；独立冷却按行为Identifier分别计时，指定不同按键仍属于同一种KEY_PRESS行为。多个实例分别调用伤害入口；遵守无敌帧的实例仍可能被先前实例建立的无敌帧阻挡，可通过实例配置绕过。

字符模式使用Unicode码点数，包括粘贴与输入法提交；同一输入在同一实例内只结算一次，伤害乘字符数，次数也按字符数扣除。次数不足按剩余数量截断，不跨实例合并。输入事件与按字符事件是两个可选触发条件，选择共享冷却时先到的事件占用冷却。

实际损失判定观察生命、额外生命、精神、灵魂和四色护盾各池的前后变化，任一池减少即算成功；不以 `hurtServer` 返回true替代实际损失。伤害处理过程中其他监听器主动覆盖／删除实例时，旧触发不会把过期状态写回。`ContinuousDamageEvent` 提供APPLIED、TRIGGERED、REMOVED通知。

## 内置行为接入

| 行为 | 接入 |
|---|---|
| GUI打开／关闭 | 客户端ScreenEvent；不发送界面文本 |
| 容器打开／关闭 | 服务端PlayerContainerEvent；玩家背包界面由客户端补充 |
| 切换物品 | 服务端实体tick检查选中快捷栏槽位及主手物品类型／组件变化，包含交换手持物品；单纯数量变化不算切换 |
| 丢弃物品 | ItemTossEvent，单次丢弃动作计1次 |
| 使用物品 | 现有使用开始／右键物品入口；同tick重复报告由实例冷却限制 |
| 物品通用行为 | 切换、丢弃与使用同时报告ITEM，调用方可单独选择 |
| 攻击 | 玩家AttackEntityEvent、非玩家实际攻击造成伤害；客户端补充挥空动作 |
| 挖掘 | 服务端左键方块开始／停止事件（排除ABORT）；客户端按住攻击键且瞄准方块时补持续报告 |
| 移动／转向 | 服务端实体tick比较实际位置与角度，加载后的首次采样不补历史行为 |
| 跳跃 | LivingJumpEvent |
| 按键 | 客户端InputEvent.Key，按下与重复；detail为GLFW十进制键码 |
| 文字输入／字符 | 标准EditBox、TextFieldHelper与MultilineTextField实际接受的插入文本，包括粘贴／输入法；删除只产生按键行为 |
| 文本提交 | 未取消的聊天／命令提交、书本保存、告示牌提交；其他自定义提交入口调用textSubmitted |
| 受伤 | 实际生命或精神／灵魂减少时报告HURT；持续伤害来源显式排除，防止递归 |

纯客户端行为无法由服务器证明物理输入真实性。客户端包只允许登记为可报告的行为，只作用于发送者本人，不含目标、伤害量或文字正文；服务端仍核对实体存活、行为注册、实例条件、冷却与剩余次数。客户端仅在有相关同步条件时发送，避免无效果时持续上报。

第三方自绘文本控件或自定义行为不会靠猜测自动接入，使用公开report API；标准输入插入若文本没有实际变化，不计新增字符。

## 持久化、同步和清理

`LcAttachmentTypes.CONTINUOUS_DAMAGE` 使用Codec保存整个实例Map及剩余冷却；不保存客户端采样位置等运行缓存。只按实体tick递减，卸载与停服期间暂停。死亡清空，取消死亡事件不清空，玩家重生不复制。

`ContinuousDamageAttachmentSync` 使用NeoForge内置附件数据包。新增、覆盖、触发改变、移除时调用syncData／removeData，直接复用Neo脏集合和广播；只有倒计时递减不发包。初次追踪与重新加载由Neo发送完整附件，不新增手动追踪队列。客户端 `view` 按本地实体tick预测时间，不造成伤害或自主删除权威实例。

独立的C2S `DamageActionPayload` 只报告行为；沿用IToServerPayload分类与现有注册入口，网络协议升为34。空的continuous_damage伤害标签通过既有DataGen登记，标记只动态加到当前DamageSource，不让所有同类基础伤害被误判为持续伤害。

## 验证

构建与静态检查结果收尾追加；没有启动游戏。持久化往返、初次追踪、多人生效、输入法以及混合四色边界仍需运行验收。


2026-11-12最终检查：Java25 `compileJava`、`processResources` 与 `runData` 通过，复用同版本Minecraft制品并跳过createMinecraftArtifacts。Data初次新增1份空伤害标签，最终229份输出written0/removed0；日志56条WARN、0条ERROR/FATAL。38份涉及Java文件IDE错误检查无错误，修正后的模板Codec与运行态文件已复核。Git差异空白检查通过。未运行单元测试、游戏、存档往返、联机同步或输入法验收，不能将Data启动视为这些行为已验证。未提交或推送。
