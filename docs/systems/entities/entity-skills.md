# 实体技能

## 独立模组技能边界

光之种 `CommandSkills` 暴露服务端可用技能和执行入口。独立收容的 `ConductorPanel` 校验一次性会话、队伍归属、单选、目标与冷却；实体仍拥有执行状态。异想体的 `QueenSkill`、`QueenCombat`、`QueenEffects` 分别负责 22 项技能的阶段与时序、决策、服务端效果。QueenCast 保存单次施放与光柱锁点，QueenBeams 按方块碰撞截断并逐目标判定。激光接触时冷却 200 刻，光柱实际伤害成功时冷却 160 刻，落空或中断均为 60 刻；`QueenLines` 按 22 刻冷却向追踪女皇的玩家发送实体编号、台词池和优先标记，重点事件可跳过冷却。客户端从资源包抽取台词，按女皇阶段选择文字和描边颜色，通过光之种的 `TextLayer.Outline` 绘制轮廓，重点台词加粗。每名女皇的台词独立交给[共享副窗](../../sub-windows.md)绘制。独立模式不加载下面的旧宿主控制器，近似的粒子和范围判定不视为骨骼级等价。

独立版由 `CommandSkills.provider` 优先查询实体本身，其余通过 `Lookup` 查找所属业务的适配器。收容接入监守者定向音爆及清道夫普攻、飞扑和清扫重组。出逃女皇第一阶段主动选择敌对生物和已记录的攻击者，第二阶段起可攻击盟友，重新收容即退出追击。指挥与自动决策仍分别核验施放资格，星陨、清道夫普攻和飞扑允许合法地面落点。普攻沿指向扇面结算，飞扑蓄力结束时复算弹道。

女皇演出沿用 `queen_skill_effect` 的维度、编号、位置、朝向和缩放字段。独立客户端通过光之种 `WorldEffects` 播放八种资源对应的九类指令。缺少正式特效或后端时跳过，锁定光柱落点的法阵和镜头震动仍按各自条件触发。光束采用服务端方块裁剪后的向量，每两刻更新。聚引的星形图集缺少同名源图，只显示已有的冲击波。


`QueenFlight` 负责独立女皇的战斗悬浮、横移与地面净空。第一阶段优先悬浮，第二阶段目标高出 2.5 格或远距滞留 30 刻时辅助浮空 70 刻，第三阶段不悬浮。二阶段三次连发后停顿 18 刻，前两阶段激光可选时间门槛分别为 240 和 80 刻。收容、丢失目标及阶段切换时清理临时飞行状态，不将战斗悬浮写入 `NoGravity`。

## 女皇二阶段目标选择

主目标固定在首位，次目标按距离升序填入剩余两个位置。每个候选只求一次距离，相同距离保留原遍历顺序，不改变服务端资格判定。[稳定排序对照](../../../src/test/java/org/unitego/lobecorp/util/entity/skill/QueenSkillUtilTest.java)

## 近战动作控制

近战动作统一在服务端使用一个非持久化移速修饰，取当前移动速度的 50%。武器技能和声明近战控制的实体技能在运行期间使用该效果，原版近战武器按挥击时长使用同一效果。连续或重叠的动作共享一次倍率。玩家身体随自由控制的头部朝向更新，水平近战框随来源的实时偏航更新。主动移动和飞扑弹道、根运动、受击位移各走自己的通道。

## 2026-11-15 玩家出招朝向与决死之心连击

近战控制统一前，玩家当前执行组和武器组的技能开始时，以当时的水平视角为身体朝向推入 `lock_body_yaw` 状态。其余施放仍沿用相应的朝向策略和状态同步。

决死之心普攻使用五段 `attack` 至 `attack4`。动画原始 tick 的命中窗口依次为 `[4,6)`、`[6,8)`、`[6,9)` 与 `[16,18)`、`[9,13)`、`[6,12)`；第三段保持持续阶段直到第二个窗口结束。进入后摇后允许续段；收到水平移动输入时提前完成后摇并释放动画。命中框尺寸为 `0.4 × 0.4 × 1.9` 格，局部 Z 偏移 `0.65` 格，原有后端保持不变、前端延长 `0.3` 格。特殊技能仍使用 `special_attack` 及其既有窗口。

相关状态机和动画按攻速缩放，前摇以第一伤害窗口为边界，服务端先结算跨过最后窗口末端的刀路，再于同刻进入后摇。第一段连续连接右手定位点的五个姿态样本，武器伤害实际生效后才记为一次成功命中；后摇固定基础 4 tick，移动可提前完成。第三至五段动画资源尾部已延长至覆盖指定窗口。实际游戏中的视角、伤害时刻、两段间隔、移动取消与多人同步仍需运行验收。

## 2026-11-15 近战起手一次性靠近

非远程武器的普攻（`isBasicAttack` 或通用 `WeaponAttackSkill`）成功启动时，`cast` 与 `castEntry` 共用靠近入口。`MeleeApproachUtil` 按本次输入的水平视角，在正前方 45 度、3 格水平距离内挑选夹角最小且视线可达的目标，只有本次操作包带前进键时才执行。靠近量按包围盒表面间隙折算，默认移动速度下最多 1.1 格并随当前水平速度比例提升至 2.5 倍，停在目标表面外 0.05 格；距离不足或已贴身时不出手。缓存输入保存自己的前进键与朝向，避免释放攻击或其他输入覆盖它。

服务端选定目标及朝向目标的一次水平速度，通过 `MeleeApproachPayload` 发给操作者；客户端在下一次 `Entity.move(SELF, …)` 将它加到该次移动速度向量，随后立即消费，不写坐标，也不改变后续惯性。它不再依赖多 tick 摩擦衰减补足距离，不受根运动先前覆盖速度字段影响；既有移动仍会叠加，合成后允许越过目标。合成向量继续经过抓取限制和原版碰撞，实际玩家位置由原版移动包交回服务端并同步旁观者。空中起手、骑乘或不可见目标不触发，队列超过 2 tick 未消费即丢弃。

## 2026-11-14 动作逻辑与动态包装

`ISkillAction` 提供动作过程、条件、控制与运行快照；`EntitySkill` 是现有动作实现的基类，不保存冷却、分组等配置。`ConfiguredSkill` 实现对外的 `IEntitySkill`，组合动作、`SkillSettings`、`ISkillConfiguration` 和效果。注册阶段构造动作后包装，注册项不保存单次运行状态。

物品技能使用 `LcDataComponents.ITEM_SKILLS`，值为不可变的 `ItemSkills`，含天生、常规两个列表。`ItemSkillEntry` 保存稳定条目标识、安装身份、修订、逻辑 ID、参数、效果及动态接法；天生通过专用接口修改，常规增删不改变天生列表。解码按已注册 `logic` 选择配置 Codec，未知逻辑拒绝解码。动态配置在启动时固定，进行中的动作不会回读新配置；缓存目标发生实质修改则失效。

2026-11-16 参数契约：`SkillParameters` 只保存 `windup/duration/recovery/cooldown` 四项 timing；`ISkillConfiguration.timing()` 暴露公共时序，`IConfigurableSkill` 声明配置类型、Codec 与缺省配置。悬钟使用 `SuspendedBellParameters(timing, motion, range)`，序列化结构为 `parameters={timing:{windup,duration,recovery,cooldown},motion,range}`，`SuspendedBellMotion` 显式引用动画。配置错类型拒绝，default 仅用于参数缺省；不兼容旧平铺 `action/range`，不保留 Unknown／Legacy 配置分支。本节依据当前源码核对，主代码和 Bench 编译、资源处理及 Data 通过，游戏行为未验证；验证详情见[修改记录](../../records/changes.md#2026-11-16注册引用配置能力与客户端归属整改)。

伤害、治疗和武器结算由已注册的 `SkillEffects` 执行。命中框通过 `SkillContactUtil` 把本次接触上下文放入 `SkillFact`，结算按需传给独立伤害来源。装备技能由有效手上的 `IEquipmentSkillProvider` 收集，E.G.O 武器按实际栈上的技能组件和使用资格提供技能，随后应用实体技能增删配置。独立飞行对象保存自身来源与配置。

触发、条件与动作过程双端处理；操作者先执行可撤回表现，服务端确认同一输入，不重播启动。权威世界效果只在服务端执行；其他客户端通过权威动作与基线运行。实体 AI 直接请求包装，无须模拟按键。具体操作、测试物品和 HUD 见[装备迁移](../core/equipment-migration.md#动态技能物品操作与测试物品)，网络身份见[同步契约](../core/network.md)。

多段整套冷却配置归包装的 `SkillSettings.sequenceCooldown`；激光和光柱的完成/取消冷却、清道夫清理技能的取消冷却由注册包装决定。技能动作仍报告接触、成功和结束事实，不自行读写这些冷却规则。

## 2026-10-28 资格查询与状态机整理

EntitySkillUtil 的 canCast 与 cast 复用所有权、冷却、互斥和分组资格判定；事件回调后的眩晕/容量复验和 isCurrent 检查保留。EntitySkillAttachmentAccess.canCast 先调用可覆盖的 supports，再进入状态机，保留扩展判定和初始化顺序。

查询会初始化必要附件与分组，但不推进冷却、不注册施放实例或取消已有动作。带目标及物品来源的请求使用 `canRequest` 预检，提交仍会复验；`canCast(skill)` 是无目标入口。

> 核对日期：2026-10-05。本文按 IDEA 读取的迁移前源码说明实际实现，不代表游戏运行验收。
> 包迁移按[已批准方案](../../records/java-package-organization-plan.md)完成，链接已按实际源码路径核对；结果见[修改记录](../../records/changes.md)。

## 公共边界与注册

技能的公共操作通过 [IEntitySkillAccess](../../../src/main/java/org/unitego/lobecorp/world/entity/skill/IEntitySkillAccess.java)
提供，[EntitySkillAttachmentAccess](../../../src/main/java/org/unitego/lobecorp/world/entity/skill/EntitySkillAttachmentAccess.java)
接入附件并委托同一 [EntitySkillUtil](../../../src/main/java/org/unitego/lobecorp/util/entity/skill/EntitySkillUtil.java)
状态机。新增使用方复用这个入口，不复制生命周期推进逻辑。

| 职责                 | 核对入口                                                                                                                                                                                                                                          |
|----------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| 技能定义与一次性配置 | [IEntitySkill](../../../src/main/java/org/unitego/lobecorp/world/entity/skill/IEntitySkill.java)、[EntitySkill](../../../src/main/java/org/unitego/lobecorp/world/entity/skill/EntitySkill.java)                                                        |
| 每次施放数据         | [EntitySkillRuntime](../../../src/main/java/org/unitego/lobecorp/world/entity/skill/EntitySkillRuntime.java)、[EntitySkillRuntimeData](../../../src/main/java/org/unitego/lobecorp/world/entity/skill/EntitySkillRuntimeData.java)                      |
| 请求与结果           | [EntitySkillCastRequest](../../../src/main/java/org/unitego/lobecorp/world/entity/skill/EntitySkillCastRequest.java)、[EntitySkillCastResult](../../../src/main/java/org/unitego/lobecorp/world/entity/skill/EntitySkillCastResult.java)                |
| 注册生命周期参数     | [TheQueenOfHatredSkills](../../../src/main/java/org/unitego/lobecorp/registry/world/entity/skill/TheQueenOfHatredSkills.java)、[SweeperSkills](../../../src/main/java/org/unitego/lobecorp/registry/world/entity/skill/SweeperSkills.java)                          |
| 多段技能             | [MultiStageSkill](../../../src/main/java/org/unitego/lobecorp/world/entity/skill/MultiStageSkill.java)、[MultiStageBasicSkill](../../../src/main/java/org/unitego/lobecorp/world/entity/skill/MultiStageBasicSkill.java)                                |
| 手动方向控制         | [EntitySkillManualControl](../../../src/main/java/org/unitego/lobecorp/world/entity/skill/EntitySkillManualControl.java)、[LaserSkill](../../../src/main/java/org/unitego/lobecorp/world/entity/abnormalitie/the_queen_of_hatred/skill/LaserSkill.java) |
| 生命周期同步         | [EntitySkillSyncPayload](../../../src/main/java/org/unitego/lobecorp/network/tc/EntitySkillSyncPayload.java)                                                                                                                                         |
| 服务端推进与卸载清理 | [LivingEntityEvents](../../../src/main/java/org/unitego/lobecorp/events/LivingEntityEvents.java)                                                                                                                                                     |

`EntitySkill.Properties` 在注册阶段构造外包装的 ID、生命周期、冷却、技能组、互斥、替换和移动限制。逻辑实例不保存这份配置；动态条目可以覆盖自己的参数与效果。物品构造只读取延迟注册引用的 ID，不在绑定前调用 `get()`。

技能定义是共享的配置与行为；`EntitySkillRuntime` 是一次施放的数据，保存实体、技能、运行
ID、阶段计时、目标、成功标记、连段序号和类型化附加数据。活动实例及续段状态不序列化，不作为跨世界迁移数据。

## 开始施放与时间推进

当前阶段枚举只有 `WINDUP → ACTIVE → RECOVERY`。冷却是独立的剩余 tick，不是第四个活动阶段。

当前武器来源的技能进入 `RECOVERY` 时统一使用普通后摇。站立时按声明时长播放收招，已有水平移动输入则在进入当刻结束后摇，后续起步则在首次检测到输入的游戏刻结束。新技能通过施放检查后可以接替任意组的普通武器后摇，结束回调负责动画淡出和连段收尾。圣宣持续瞄准和双持第二枪属于攻击流程，放下武器的收枪片段才进入恢复阶段。

开始施放的顺序：

1. 初始化及检查续段状态、技能归属、冷却、互斥和技能组容量。
2. 创建本次运行数据，设置目标并检查具体技能资格及替换资格。
3. 先瞄准；未到位时返回瞄准结果，不开始前摇和默认冷却。
4. 通过可取消的服务端施放事件，重新检查必要条件并处理被允许的旧技能替换。
5. 加入活动实例，启动默认冷却，应用移动约束，调用前摇开始并发送开始事件。
6. 推进为零的阶段，允许同一次调用立即进入下一阶段。

服务端 `EntityTick.Post` 通过能力或既有工具入口推进活动技能。每次推进执行移动限制、计时及当前阶段回调；回调后再次确认运行实例是否仍然存在，避免已经取消的实例继续执行。

| 配置      | 当前含义                                   |
|-----------|--------------------------------------------|
| 前摇为 0  | 立即激活                                   |
| 持续为 0  | 激活后立即结束持续                         |
| 持续为 -1 | 保持 ACTIVE，等待明确结束或取消            |
| 后摇为 0  | 持续结束后立即完成                         |
| 导航锁定  | 停止导航；不等同于所有实体运动钩子         |
| 移动锁定  | 工具入口限制运动，实体自身移动钩子仍需配合 |

默认冷却在成功开始时应用倍率并登记剩余 tick，和动作阶段同时推进。失败、瞄准中或事件拒绝不启动真实冷却；完成和取消不重启默认冷却。包装明确声明的完成或取消覆盖单独应用。预测被拒时以服务端完整冷却快照纠正客户端镜像。

### 冷却速度（2026-10-07）

`ENTITY_SKILL_COOLDOWN_SPEED` 表示每 tick 推进的冷却量，默认 1、范围 0～1024；0 暂停已有冷却，0.75 与 0.5 分别推进正常速度的 75% 与 50%。该属性与施放时应用的 `ENTITY_SKILL_COOLDOWN_MULTIPLIER` 独立，不改变前摇、持续和后摇的注册配置。

实体属性通过 `LobecorpEvents` 的唯一 `EntityAttributeCreationEvent` 入口登记，`EntityAttributeCreation.register` 根据注册时提供的实体实现类判断 `IEntitySkillHolder`，补齐缺失的冷却速度及原版攻击速度，已手动注册的值保持原样；其他实体可在属性创建入口手动 `.add(LcAttributes.ENTITY_SKILL_COOLDOWN_SPEED)`。没有该属性的实体按正常冷却速度推进，不对所有 LivingEntity 全局添加属性。

自动补齐不再使用 `LivingEntity` 构造 Mixin。NeoForge 属性事件仅提供实体类型，`EntityType.getBaseClass()` 固定返回 `Entity.class`，不能用于识别技能接口；新增项目实体需在属性注册辅助方法中提供实际实体类，不在注册阶段构造实体或提前读取注册对象。

[EntitySkillCooldownClock](../../../src/main/java/org/unitego/lobecorp/world/entity/skill/EntitySkillCooldownClock.java) 仅保存本次加载的去重 tick 与小数余量，不持久化。`ENTITY_SKILL_COOLDOWNS` 保存冷却键到剩余 tick 的映射；查询不递减，实体 tick 每轮最多推进一次，卸载间隔不补算。玩家死亡重生复制剩余冷却，运行与输入会话不复制。新格式不读取旧的到期时间数据。

实体技能默认以注册 ID 为冷却键；物品技能默认以物品类型与具体逻辑为键，显式 `cooldownGroup` 可声明共享/独立身份。安装身份与参数修订不参与冷却键；悬钟的不同招式显式区分。设置、清除和到期同步变化，倒计时镜像在客户端推进并周期校正，不每 tick 重发全部数据。

三级及以上眩晕在施放检查、事件通过后的复查和阶段推进入口拒绝新技能，并立即强制取消已有技能；保留技能自身取消清理及显式冷却覆盖规则。眩晕的统一动作判定为 `StunMobEffect.preventsActions`，不要仅依赖 AI 暂停或 HUD 灰显。飞扑的接触伤害及独立抓取见[实体抓取](entity-grab.md)。

## 结束、取消与清理

`end` 结束 ACTIVE、执行持续结束回调并进入 RECOVERY；后摇为正时仍然存在活动实例。`finish`
执行后摇结束、处理续段状态、移除绑定效果及命中框、应用显式冷却覆盖、移除活动实例并发送完成事件。

普通取消遵守技能的可取消条件；强制取消可以绕过该条件。取消回调之后，同样移除绑定的轻量效果与命中框，再移除运行实例并处理显式冷却覆盖和取消事件。

`clearRuntimeState` 强制结束活动运行、清除续段并重置相关临时记忆，保留技能归属和现有冷却。`clearTemporaryState`
还会清除冷却，尸体及复原路径使用这种临时状态重置。改变清理入口前应核对死亡、卸载、世界切换和指挥家解除关系。

具体技能持有的状态、属性修饰符、动画及粒子仍由对应终止回调清理；框架绑定清理不能自动替代未绑定资源的清理。具体实例见[命中框](hitbox.md)
和[动画](../animation/animation.md)。

## 连段与手动控制

`MultiStageSkill` 为每个实体、每个技能保存独立序列。当前段号在开始前写入运行实例；上一段完成后进入续段窗口，等待期间不占用活动技能组或移动锁。完成最后一段或窗口到期时重置段号，并开始整套冷却；取消不会自动推进段号。

`MultiStageBasicSkill` 的默认续段窗口为 10 tick，允许空挥续段，并支持在上一段后摇中接下一段。不能用其他场景的
`ATTACK_COMBO` 替代自身序列状态。AI 与指挥家施放复用同一入口，不能各自保存一套段数。

`EntitySkillManualControl` 是单次运行实例上的控制数据，包含准备、手动接管和恢复自动目标的模式。接管可更新目标、位置或冻结方向；释放后读取
Mob 当前有效攻击目标，没有目标时保持当前朝向。它不重启阶段、不重置冷却，也不建立独立同步协议。

手动能力需要具体技能接入；当前核对了激光技能的准备、更新与释放入口，不能推断全部技能默认支持手动控制。请求权限与指挥家选择资格在相应服务端控制入口检查。

## 女皇激光与瞬时星束的客户端表现

激光与星束使用现有 EntitySkillSyncPayload 派发的 Started／Activated／RecoveryStarted／Completed／Cancelled，客户端独占 Photon 播放实例，不新增 Payload。激光从实体包围盒中心发射，命中框、截断与预览共享 LaserSkill.origin；星束保留原法杖起点和激活当刻的单次伤害，注册 ACTIVE 为 2t 以显示闪光。全部阶段时长来自技能配置及同步快照，详见[技能特效](../effects/queen-beam-skill-effects.md)。

## 独立轻量技能效果

2026-11-14 起迁为注册类型驱动的[虚拟实体](virtual-entities.md)。[VirtualEntity](../../../src/main/java/org/unitego/lobecorp/world/virtualentity/VirtualEntity.java)
拥有自己的位置、寿命和可选来源，使用 Level 数据附件及增量数据包，同时支持服务端权威对象和纯客户端对象。它不注册 Minecraft EntityType，不写入存档，也不等同于命中框。

[VirtualEntities](../../../src/main/java/org/unitego/lobecorp/api/virtualentity/VirtualEntities.java)
统一添加、推进与移除；技能侧使用 [SkillVirtualEntities](../../../src/main/java/org/unitego/lobecorp/api/virtualentity/SkillVirtualEntities.java) 绑定清理。来源失效与施放结束分别控制，移除回调幂等。旧效果容器和位置适配器已删除，虚拟实体直接支持空间变换。

[WorldTickEvents](../../../src/main/java/org/unitego/lobecorp/events/WorldTickEvents.java)在 LevelTick.Post
先推进技能效果，再推进命中框，使效果能够在本刻结算前更新或创建命中框。新增效果应组合既有命中框及快照能力，不另建平行伤害遍历。

[QueenStarfallEffect](../../../src/main/java/org/unitego/lobecorp/world/entity/abnormalitie/the_queen_of_hatred/skill/effect/QueenStarfallEffect.java)
在固定区域独立生成星星；其构造绑定来源不可用清理，不绑定施放运行结束。因此技能结束不意味着区域效果立即结束。生成的星星是另外的投射物实体，具有自己的飞行参数和生命周期。

## 权威同步与持久化边界

- 服务端回调发送运行 ID、技能 ID、阶段、计时、连段与目标信息；客户端按 ID 查找或创建运行镜像，再执行对应表现回调。
- 客户端在后摇结束或取消回调后移除镜像；服务端是施放资格、计时和伤害的权威。
- 技能归属、技能组和冷却由 [LcAttachmentTypes](../../../src/main/java/org/unitego/lobecorp/registry/world/LcAttachmentTypes.java)
  中的相应附件持久化，由 [EntitySkillDataSyncPayload](../../../src/main/java/org/unitego/lobecorp/network/tc/EntitySkillDataSyncPayload.java) 同步；活动实例和续段不持久化。
- [EntitySkillDataSyncUtil](../../../src/main/java/org/unitego/lobecorp/util/entity/skill/EntitySkillDataSyncUtil.java) 在首次追踪／玩家本人生命周期发送完整快照，修改入口直接发送三类 Map 的变化与删除。资格 `false` 保留显式禁用，删除覆盖恢复默认；冷却速度、小数余量和运行态不加入数据包，也不引入脏记录。
- 同步回调与实体持续同步状态各有职责，不再添加重复 Payload 驱动同一动画或粒子。
- 参数修改需同时核对注册 Properties、具体技能规则、附件 Codec、同步载荷及调用方。动画和粒子资源关联见表现文档，生成资源保持只读。

## 修改前核对与尚未验收

修改前检查施放结果、事件拒绝、瞄准门槛、替换规则、移动锁、零阶段推进、无限持续、默认与覆盖冷却、续段失败与过期、所有终止回调。新增公共操作优先复用能力接口及类型化数据，保留唯一状态机。

2026-10-05 的初次文档核对未逐个覆盖所有具体技能、指挥家完整请求校验或多人网络时序，也未执行编译／Data。2026-10-10 的复杂附件同步改动已通过 IDEA 编译及 Data，首次追踪与本人登录／复活／换维度的完整快照已接入并核对依赖时序；没有执行游戏或多人同步验收。实际诊断及资源对比见[系统维护记录](../../records/changes.md)。
