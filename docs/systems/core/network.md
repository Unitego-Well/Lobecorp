# 网络协议与同步

协议 `65` 为特殊档案终端追加站点编号 `3`，保留原有站点编号 `0…2`。绿宝石兑换、痕迹签发、造访审批和档案挑战沿用站点快照与操作通道，服务器按当前会话、设施权限和快照修订号核验。造访的真实定义键留在服务端，客户端只显示伪装文本。

2026-12-12 核对：[LcPayloads](../../../src/main/java/org/unitego/lobecorp/registry/LcPayloads.java) 的 `NETWORK_VERSION` 为 `67`。本轮未改变字段、顺序或协议号。

动画同步按服务端世界、当前同步轮次构建一次物品描述索引。每名玩家仍有自己的可见集和上次已发状态，不允许用当前玩家的可见集裁剪共享索引。首次空基线和最后一次移除仍要发送，稳定空帧无需构造差异。[双玩家回归](../../../src/test/java/org/unitego/lobecorp/network/tc/animation/AttachmentVisibilityTest.java)

协议 64 的整数枚举按显式冻结表读写，新增或重排枚举常量时保留既有编号。保持原有 VarInt 布局、字段顺序与位掩码。伤害通道红、白、黑、蓝固定为 `0/1/2/3`，对应滤镜位 `1/2/4/8`，无通道使用 `-1`。技能空手沿用 `-1`。其他非法网络枚举编号在解码时拒绝。清道夫变体与星弹等实体旧档继续使用原整数键和原容错规则。 [冻结编号表](../../../src/main/java/org/unitego/lobecorp/network/LcWireEnums.java)

协议 63 提供收容终端、总控和研发台的分页快照。场站由服务端交互打开，操作携带会话和修订号。服务端重查维度、距离、主管、场站绑定和当前页，每条快照只接受一次操作。可执行操作与解锁文案由服务端生成，切换界面后到达的旧响应不会覆盖当前页面。室内工作快照包含当前机会编号、目标、正负能量盒、有效历时及暂停状态。客户端按键只提交工作会话与机会编号，服务端判定时机、距离、工具与姿态。

命中框同步包含所属维度，玩家持物动画携带播放时确定的来源。服务端和客户端须使用相同协议。手势由客户端按实际按住时间分类，服务端校验会话、来源和技能资格。[命中框](../entities/hitbox.md) · [玩家动画](../animation/player-animation.md)

`horde_state` 的事件头可携带真实遭遇定义 `encounter`。指挥家 `SNAPSHOT.units` 发送完整的当前观察集合，空集合撤销能力订阅。[遭遇](../encounters/encounters.md) · [指挥家](../encounters/conductor.md)

协议 58 的 `warp_anchor_rift` 同步迁跃锚使用者、出发维度、脚部位置、阶段和服务端游戏刻。实际传送成功与取消分别驱动完整闭合和中途收回。参见[迁跃锚](warp-anchor.md)。

协议 57 的 `spacetime_rift` 由服务端发送给正在追踪锚点区块的客户端，包含维度、方块坐标和开启、停留、闭合的刻数。停留为 `-1` 时循环保持，手动关闭复用 Photon 的 `section block … release`。分段时钟和粒子模拟由每个客户端实例推进。

协议 51 通过实体状态同步增加明确的攻击相机接管标志。客户端对强制朝向平滑过渡，近战头身锁定单独生效。

协议 50 在伤害数字 S2C 载荷中增加服务端发生刻 `gameTick`。客户端用它判断同刻并排，服务端和客户端需要使用相同版本。参见[屏幕伤害粒子](../client/screen-damage-particles.md)。

协议 43 新增 S2C `MeleeApproachPayload`，仅向操作者发送服务端算出的单次水平速度分量。客户端在下一次自身移动中消费，不回传自定义坐标；实际位置及旁观者同步沿用原版移动协议。C2S 操作包的 `forward` 与朝向在缓存攻击中保留各自快照。

2026-11-15：伤害数字通知新增服务端确认的 `damageChannel`，避免仅凭注册伤害类型丢失动态四色标签。新增反馈类别 7 区分非伤害理智减少；反馈数值允许零。客户端合并键增加通道，且零值独立显示；其余维度、来源、目标和固定发生点规则保持。

2026-10-18 女皇整数阶段与战斗关系重写同步更新协议版本，指挥家继续复用既有目录／实体附件快照，没有新增战斗关系 Payload；存档边界见[战斗关系](../entities/combat.md)。

## 方向与入口

2026-11-14 武器重构改用 `ItemOperationPayload`，服务端验证手别、来源、会话与操作阶段；旧 `EgoWeaponAttackPayload` 退役。`WEAPON_USE` 只提供蓄力显示，攻击计时由技能执行。虚拟实体状态按维度及接收者修订同步，独立瞬时事件不要求镜像已存在。新协议需双端一致，详情见[装备框架](equipment-migration.md)及[虚拟实体](../entities/virtual-entities.md)。

动态输入携带按压、输入序号、来源身份、客户端手势和对应边沿的潜行/朝向。服务端不按收包间隔重新判短长按，也不据此补算蓄力收益。`ItemOperationResultPayload` 区分收到、等待、接受、拒绝与失效；拒绝或等待时同步权威冷却，清理错误预测。客户端确认处理放在 `client.item.operation`，载荷在专服注册时不执行客户端逻辑。

`EntitySkillSyncPayload` 携带输入关联、来源身份、条目配置快照、阶段、动作附加状态与已过 tick。操作者将确认关联到预测实例，不重播启动；旁观者和中途追踪者接收当前基线。旁观者追踪变化不终止操作者会话。真实伤害、资源和权威对象由服务端决定，客户端执行可撤回表现。

[IToPayload](../../../src/main/java/org/unitego/lobecorp/network/IToPayload.java) 使用 context.enqueueWork
把处理转入正确线程。network.ts
的 [IToServerPayload](../../../src/main/java/org/unitego/lobecorp/network/ts/IToServerPayload.java) 校验
ServerPlayer；network.tc 的 [IToClientPayload](../../../src/main/java/org/unitego/lobecorp/network/tc/IToClientPayload.java)
面向客户端玩家。双向消息同样经 `IToPayload` 处理。

方向以 [LcPayloads.register](../../../src/main/java/org/unitego/lobecorp/registry/LcPayloads.java) 的 `server`、`client` 和 `clientAndServer` 为准。例如 [HitboxDebugSubscriptionPayload](../../../src/main/java/org/unitego/lobecorp/network/HitboxDebugSubscriptionPayload.java) 在 `clientAndServer` 中以 `playBidirectional` 注册。查具体行为时核对发送点、接收端和权限检查。

以下表格列举部分消息和职责，完整列表以注册代码为准。

| 方向  | 已登记 Payload                                                                                                                                                                                                                                                                                                | 职责                                           |
|-------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|------------------------------------------------|
| C → S | [ConductorCommandPayload](../../../src/main/java/org/unitego/lobecorp/network/ts/ConductorCommandPayload.java)                                                                                                                                                                                                   | 指挥家操作命令，服务端重新检查实体、资格和状态 |
| C → S | [ConductorViewPayload](../../../src/main/java/org/unitego/lobecorp/network/ts/ConductorViewPayload.java)                                                                                                                                                                                                         | 观察/控制会话相关请求                          |
| S → C | [ConductorSnapshotPayload](../../../src/main/java/org/unitego/lobecorp/network/tc/ConductorSnapshotPayload.java)                                                                                                                                                                                                 | 指挥家客户端快照                               |
| S → C | [EntitySkillSyncPayload](../../../src/main/java/org/unitego/lobecorp/network/tc/EntitySkillSyncPayload.java)                                                                                                                                                                                                     | 技能运行表现同步                               |
| S → C | [EntitySkillDataSyncPayload](../../../src/main/java/org/unitego/lobecorp/network/tc/EntitySkillDataSyncPayload.java)                                                                                                                                                                                             | 技能资格、技能组及冷却的完整／增量同步                            |
| S → C | [ConductorEntityDataSyncPayload](../../../src/main/java/org/unitego/lobecorp/network/tc/ConductorEntityDataSyncPayload.java)                                                                                                                                                                                     | 已加载实体的指挥单位字段及能力资格同步                            |
| S → C | [LcCustomAnimationSettingsSyncPayload](../../../src/main/java/org/unitego/lobecorp/network/tc/LcCustomAnimationSettingsSyncPayload.java)                                                                                                                                                                         | 自定义动画设置同步                             |
| S → C | [HitboxCreatePayload](../../../src/main/java/org/unitego/lobecorp/network/tc/HitboxCreatePayload.java)、[HitboxUpdatePayload](../../../src/main/java/org/unitego/lobecorp/network/tc/HitboxUpdatePayload.java)、[HitboxRemovePayload](../../../src/main/java/org/unitego/lobecorp/network/tc/HitboxRemovePayload.java) | 命中框客户端快照创建、更新与移除               |
| S → C | [LcAnimationContentPayload](../../../src/main/java/org/unitego/lobecorp/network/tc/animation/LcAnimationContentPayload.java) | 按版本分块传输完整模型与动画内容 |
| S → C | [LcAnimationStatePayload](../../../src/main/java/org/unitego/lobecorp/network/tc/animation/LcAnimationStatePayload.java) | 播放状态全量基线与增量，不含骨骼姿态 |
| C → S | [LcAnimationContentRequestPayload](../../../src/main/java/org/unitego/lobecorp/network/ts/animation/LcAnimationContentRequestPayload.java) | 请求限频重发当前可见实例的资源 |
| S → C | [LcAnimationRemovePayload](../../../src/main/java/org/unitego/lobecorp/network/tc/animation/LcAnimationRemovePayload.java) | 移除客户端播放帧，保留显式显示登记 |
| S → C | [LcAttachmentStatePayload](../../../src/main/java/org/unitego/lobecorp/network/tc/attachment/LcAttachmentStatePayload.java) | 通用绑定全量／更新／移除及物品显示描述 |
| S → C | [TextParticleStatePayload](../../../src/main/java/org/unitego/lobecorp/network/tc/text/TextParticleStatePayload.java) | 当前 Level 的文本展示实例全量／更新／移除 |
| S → C | [DamageParticlePayload](../../../src/main/java/org/unitego/lobecorp/network/tc/damage/DamageParticlePayload.java) | 一次已结算伤害的维度、来源／目标 UUID、类型、固定位置、数值及近战语义 |
| S → C | [PlayerDamageFilterPayload](../../../src/main/java/org/unitego/lobecorp/network/tc/damage/PlayerDamageFilterPayload.java) | 仅受击玩家接收的一次性四色通道滤镜通知，包含纯资源伤害 |

协议22新增群体事件的 `HordeStatePayload`（S2C）和 `HordeSnapshotRequestPayload`（C2S）。仅同步附近事件概要、分段路线和让行区域，客户端按种子计算虚拟位置；不逐个同步虚拟Entity。版本缺口请求当前订阅范围快照，服务端校验维度、距离并限制请求频率。详见[群体事件](../encounters/horde-events.md)。

## 状态权威与复用

协议23在群体事件概要中同步独立奔跑速度，并按空间范围覆盖闭环接缝两侧路段；不再按生成时长计算移动速度，载荷种类及方向数量不变。

服务端决定控制、技能和伤害；客户端提交请求与表现缓存。协议层负责 Codec 与派发，不能信任客户端参数替代服务器资格验证。

新增同步前先检查附件自动同步、SynchedEntityData、实体事件、已有技能同步和快照是否已经表达该状态。普通注册与世界同步复用原版/NeoForge，不添加重复通道。持续动画通过状态边沿切换，瞬时粒子按已有表现链触发。

## 简单附件与复杂状态

2026-10-19：`LC_RESOURCES` 使用现有 Neo 附件同步四个固定基础值（精神／灵魂当前值及上次上限），不增加业务 Payload；资源属性使用原版属性同步。生命周期见[四色伤害](../entities/four-color-damage.md)。

简单值或几个固定基础值沿用 Neo `.sync(codec)`：当前为 `ATTACK_COMBO` 和 `ENTITY_GRAB` 的客户端移动约束投影。复杂附件保留持久化及业务入口，通过所属功能域载荷发送；不拆分为多个附件，也不维护脏容器。

`EntitySkillDataSyncPayload` 首次完整替换技能资格、技能组和冷却，后续只携带变化键及删除键。资格的 `false` 为显式禁用，删除键为恢复实体默认资格，两者不可混用。冷却仍发送原 Long 到期时间，速度和小数计时仅在服务端推进。

`ConductorEntityDataSyncPayload` 首次发送完整单位状态与能力资格；后续发送单位变化字段、单位移除或能力变化键。单位修订号随修改提交，允许清空可空目标、原点和技能意图。能力的显式启用／禁用与删除覆盖保持原语义。远程目录仍由 `ConductorSnapshotPayload` 按各玩家基线同步。

修改入口向实体追踪者及玩家本人发送增量。`PlayerEvent.StartTracking` 在生成 bundle 发送之后向新追踪者发送完整快照；本人在登录、复活、换维度后补发完整快照，不在较早的 Clone 事件发送。完整快照读取已有附件或空默认，不触发编队、技能运行态创建或历史技能回放。现有 `EntitySkillSyncPayload` 继续按顺序发送生命周期边沿。

## 服务端动画内容与状态帧

`LcAnimationSync` 对远程连接按版本分块发送模型和动画定义，集成服内存连接直接交接独立定义副本，不发送资源载荷。状态帧首次发送全量基线，后续只发送变化字段组；正常播放时间推进不触发状态包。客户端等待资源期间先合并增量，准备失败可按实例请求重发。两端独立采样骨骼，不传输姿态、回调、伤害过滤器或服务端目标引用。

实体播放按追踪关系和玩家本人发送，无来源实体的通用 owner 播放发送给同 Level 玩家；新追踪者读取当前快照，不重放历史事件。发送缓存归当前连接所有，玩家重生替换 ServerPlayer 时保留实例历史，以便清理旧帧。运行中实例固定内容版本，数据包重载不自动替换；显式 `editContent` 只生成该实例的新版本。客户端同 ID 资源可以覆盖视觉，不反向改变服务端位置、碰撞或命中，纹理不在新增内容传输内。

协议 14 在同一 state/remove 通道增加玩家姿态策略、播放修订、服务器／阶段／终止时刻、终止原因和代码修饰骨骼绝对结果。玩家软停止保留终止快照直到淡出结束；停止追踪、来源失效和世界清理立即删除。第一／第三人称共用这些状态，没有增加第二种玩家动画触发同步，详见[玩家动画](../animation/player-animation.md)。

协议 44 在动画状态中增加视觉退场标记、开始时刻和物品轨道适用的物理手，供仍使用服务端播放的玩家片段保持既有入场权重并继续视觉采样；玩法行为在退场开始时结束。手持武器的待机／移动循环改由客户端本地处理，不再为其新增状态帧。不新增载荷类型或旧协议兼容。

remove 载荷不注销独立模型／物品显示；重追踪后可恢复原登记。显示接入方须明确调用 `LcAnimationDisplays.remove(targetId)` 结束登记，否则到 `clearWorld` 统一清理。现有技能生命周期同步继续使用原载荷，未迁移技能。内容路径、显式行为、显示 API 和清理顺序见[服务端动画、根运动与空间附着](../animation/animation-runtime.md)。

协议 15 将绑定移到独立附着帧，支持无动画来源及客户端本地绑定。绑定引用原动画 UUID 而非复制播放事实；先发送所需动画内容／状态，再发送绑定。首次全量仅替换服务端镜像分区，后续传当前可见绑定及移除差集；每次更新绑定的物品描述缺席表示注销该显示。服务器移除、全量与停止追踪不清客户端自行创建的绑定。逻辑偏移与最终渲染节点偏移分开，客户端矩阵仅影响视觉。详细契约与清理见[通用空间附着](../animation/attachments.md)。

协议 16 在 `LcAnimationStatePayload` 既有玩家策略中编解码 `firstPersonArms` 布尔值，默认关闭；本帧存在显式开启且策略权重大于 0 的层时才接管第一人称双臂。软停止沿用原视觉尾部与时刻，淡出结束后恢复原版手臂持物流程。没有增加载荷类型、另一套播放事实或客户端触发通道，也不提供旧协议读取兼容。

## 文本展示实例

协议 17 新增 `TextParticleStatePayload`，由 `TextParticles` 向同一 Level 的所有玩家发送。创建和修改立即发送指定实例，移除立即发送 ID；每 20 tick 补发当前 Level 的完整集合，供新加入玩家恢复并清除已经不存在的实例。它管理可修改实例，普通一次性粒子仍沿用原版 `sendParticles`。

客户端按当前 Level 和实例 UUID 保存粒子，只接收更高修订号的更新；相同修订号的周期补发不会重建粒子或重置进度。`startedTick` 用于首次安装和显式重启时定位进度，逐字与单字动画在客户端 tick 推进，不逐 tick 回传或同步。`Component` 保留样式与翻译结构，在各客户端本地解析；登录、注销和世界卸载清理实例缓存。接口、渲染缓存与已知限制见[文本展示粒子](../client/text-particles.md)。

## 屏幕伤害通知

协议 18 新增 `DamageParticlePayload`。服务端唯一 `LivingDamageEvent.Post` 入口读取有限且大于零的 `getHealthDamage()`，向发生位置周围 32 格、同维度玩家发送一次通知；数值不含吸收，但包含超过目标剩余生命的伤害，不是前后生命差。来源 UUID 用于严格区分攻击者，不能将所有非玩家来源归成同一合并键。

客户端校验当前维度，并仅在 `melee` 且攻击者 UUID 等于本地玩家 UUID 时使用屏幕中心；其他玩家的近战同样投影服务端给出的世界发生位置。合并与动画在客户端推进，不增加周期包、客户端回传或服务器粒子实例。精确碰撞点、估算点和中心回退的来源及限制见[屏幕伤害粒子](../client/screen-damage-particles.md)。

## 修改前与收尾检查

2026-10-21：协议 21 新增受击玩家滤镜通知，仅发给本人，校验维度和 UUID；护盾的八个固定值走 Neo
附件自动同步，不增加护盾状态包。理智滤镜直接读取既有同步资源，不额外发包。
本轮未运行编译、Data、测试或联机；资源与实施状态见[玩家 HUD、滤镜与护盾](../client/player-hud-shields.md)。

检查 LcPayloads 的版本和登记方向、具体
TYPE/STREAM_CODEC、双方处理器、发送点、缓存失效和世界卸载。变更结构或协议需按大型修改验证，并同步 [注册与数据](registration-data.md)
、对应业务页及 [修改记录](../../records/changes.md)。包迁移只改变 Java 类型位置，协议 ID 和编码保持不变。


## 2026-11-12 持续伤害同步

协议版本升为34，新增C2S `DamageActionPayload`，只报告行为Identifier、详情标识与数量，不包含目标、伤害量或文本。持续伤害状态使用NeoForge附件内置数据包与脏合并，初始追踪自动全量同步，没有另建自定义S2C合并队列。持久化及行为口径见[持续伤害](../entities/continuous-damage.md)。
