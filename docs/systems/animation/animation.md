# 实体动画与视觉同步

## 2026-11-27 统一动画过渡与单通道触发标准

- **单一触发通道**：禁止对同一动作同时走“服务端 GeckoLib 触发包 + 客户端 `EntitySkillSyncPayload` 本地触发”。由技能同步驱动的实体动作统一只在客户端技能回调中本地触发与停止；无技能同步的纯服务端 AI 动作（如女皇待机 `REST` / `TOSS`）与服务端光束起手清理使用独立的服务端广播入口（`TheQueenOfHatred#playServerActionAnimation` / `stopServerActionAnimation`）。
- **全阶段统一旋转过渡**：`AnimationControllerMaskMixin` 的默认 `fadeInRotationTransitionMode` 修正为与淡出一致的 `SHORTEST_PATH`；`LcAnimationControllerBuilder#shortestRotationTransitions()` 提供与玩家侧 `LcPlayerAnimationPolicy#withShortestRotationTransitions()` 对齐的三段（淡入、淡出、层内切换）统一配置入口，已统一接入女皇、清道夫与理解的果实控制器。仅在动画明确要求按原始 Euler 多圈插值时显式声明 `NORMAL`。
- **战斗动作层切换模式**：战斗/连段类动作控制器（如女皇 `action`）统一使用 `OVERLAP`，避免连段与衔接期间暂停时间线并走“淡出回待机 → 再淡入”的顿挫路径；清道夫仍保留其按动作区分 `OVERLAP` / `SEQUENTIAL` 的既有策略。

## 2026-11-16 注册引用与客户端边界

本节依据当前注册与客户端源码核对，主代码和 Bench 编译、资源处理及 Data 通过；已核对编译后七个原版目标均具有 `interfaces.json` 声明的对应接口，并只读核对两种语言的新增 UI 文案。Data 日志记录了 CommonHooksDamage、Incoming、Pre、Post Mixin 加载，未逐条验证 DamageContainerMixin 及客户端入口实际加载；游戏、视觉与性能未验证。验证详情见[修改记录](../../records/changes.md#2026-11-16注册引用配置能力与客户端归属整改)。

- 六个 imported 动画定义恢复为 `equipment/solemn_lament/single_fire_1`、`equipment/solemn_lament/double_fire_1`、`equipment/love_and_hate/staff_to_pistol`、`equipment/magic_bullet/fire`、`equipment/magic_bullet/aim_double`、`equipment/magic_bullet/fire_loop`，均属 `lobecorp` 命名空间；不为错误的新 ID 保留别名。武器动画由组件持有类型化引用，悬钟 Motion 显式关联动画，不拼接动作路径。
- `interfaces.json` 补齐既有 `IEquipmentDamageSource`、`ConductorChunkCacheAccess`、`IPhotonPerformanceInstrumentation`，并登记 `IClientInputAccess`、`IItemInHandRendererAccess` 两个 default 桥；`ClientInputAccessor`、`ItemInHandRendererAccessor` 继承桥接口并保留抽象生成方法。NeoForge 类型仍通过 Mixin 与显式强转接入。
- 本轮七个 Photon 翻译声明类通过 IDEA 语义移动至根 `registry.translation`；配置界面实现归 `client.config`，两条资源同步文案归 `VisualTranslationKeys`。`PhotonEditorShortcut` 以枚举 `scope`／`requiresDrag` 声明快捷键作用域和拖拽资格。
- Horde 资源重载依赖复用 `LcClientAnimationResourceRegistration.RELOAD_ID`，不重复拼写动画重载 ID。

## 分块重组与首次服务初始化（2026-11-03）

连接PENDING改为显式收齐计数、槽位与总字节，仅全部到齐时按序拼接一次；乱序、空块和同index替换保持，重复块不增加计数。完整后仍同步JSON解析、内容版本校验、CONTENT发布、pending移除和contentReady，失败不发布且可替换块重试，断连clear释放全部版本。没有worker、消息协议或可见时序改变。8项纯重组测试通过，不能替代完整ready实机集成。

客户端setup通过官方Gecko服务入口初始化EVENTS/ITEM_RENDERING，未增加反射类型清单或预播放；R2功能与性能分别见[工作入口](../../records/photon/photon-workspace.md#2026-11-02-通用性能重构候选与统一验证)。模型采样布局仅设计，尚未实施。

## 本地资源代次与服务器内容准备（2026-11-02）

当前分支通过既有客户端 reload 注册入口建立 LC 本地索引。先向 preparation barrier 报告准备并等待前序 Gecko 应用，再在后台读取已发布的新 BakedModelCache/BakedAnimationCache 并构建 CPU 索引，最后在应用线程发布。发布检查请求 revision 和两份原生缓存身份；旧结果不能覆盖新代次。不能在 barrier 前读取旧 Gecko 缓存后，仍声称索引绑定新资源。

本地模型/动画/骨架/片段按资源代次复用，缺文件和失败也保存完成态并在代次变化时失效；已准备骨架先查索引再读源文件。标准 Gecko 烘焙和 LC 自有片段编译分阶段，共用解析定义并隔离编译失败，不以标准烘焙替换 LC 查询与采样语义。

服务器收包仍立即发布内容并通知 contentReady，不在回调中同步整份烘焙。真正需要时按完整 content version 单次准备模型、骨架、标准动画与 LC 片段，各 getter 复用同一结果；缺名和已失败片段不再次解析整份文件。首次准备成本仍存在，不能称为零成本。断连只清服务器准备，保留世界无关的本地索引；实例控制器、姿态、动画点与时钟不共享。当前仅为实现契约，真实 reload、游戏与性能证据见[工作入口](../../records/photon/photon-workspace.md#2026-11-02-通用性能重构候选与统一验证)。


> 初次核对：2026-10-05。基线按 IDEA 读取的迁移前源码说明；2026-10-10 飞扑更新见对应段落，均不代表游戏运行验收。
> 包迁移按[已批准方案](../../records/java-package-organization-plan.md)完成，链接已按实际源码路径核对；结果见[修改记录](../../records/changes.md)。

## 真实接口与职责边界

玩家第一／第三人称使用同一服务端播放快照与 GeckoLib 原生求值，并接入原版动作来源。第三人称保留皮肤外层和原版盔甲，第一人称只提交独立玩家模型的双臂／袖层及随手物品。覆盖／混合、代码策略、淡入淡出及第一人称边界见[玩家动画](player-animation.md)。

既有视觉控制器系统在 GeckoLib 原生 `AnimationController` 上增加过渡、遮罩和姿态混合能力。没有要求使用名为 `LcAnimationController`
的替代控制器；新增代码应以当前接口和 IDEA 解析为准。

既有视觉控制器的动画表现不决定服务端技能时序或伤害。持续实体事实来自同步数据，技能动作来自技能生命周期回调，设置载荷只传递动画过渡配置。相关服务端机制见[实体与 AI](../entities/entities-ai.md)、[实体技能](../entities/entity-skills.md)。

新的显式服务端运行态从完整模型／动画内容及代码包装采样，只有声明根运动、空间附着或回调时才产生对应实际行为；客户端资源覆盖仅改变视觉。它提供基础 API 与适配，女皇激光与星束已迁移，其他既有技能未迁移，资源路径、内容版本和生命周期见[服务端动画、根运动与空间附着](animation-runtime.md)。

| 职责                 | 核对入口                                                                                                                                                                                                                                             |
|----------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| 播放、停止和设置     | [ILcCustomAnimatable](../../../src/main/java/org/unitego/lobecorp/animation/ILcCustomAnimatable.java)                                                                                                                                                   |
| 原生控制器构造       | [LcAnimationControllerBuilder](../../../src/main/java/org/unitego/lobecorp/animation/LcAnimationControllerBuilder.java)                                                                                                                                 |
| 遮罩能力             | [LcAnimationControllerMask](../../../src/main/java/org/unitego/lobecorp/animation/LcAnimationControllerMask.java)                                                                                                                                       |
| 过渡能力与参数       | [LcAnimationControllerTransitions](../../../src/main/java/org/unitego/lobecorp/animation/LcAnimationControllerTransitions.java)、[LcAnimationTransitionSettings](../../../src/main/java/org/unitego/lobecorp/animation/LcAnimationTransitionSettings.java) |
| 运行时权重及姿态缓存 | [LcAnimationControllerRuntime](../../../src/main/java/org/unitego/lobecorp/animation/LcAnimationControllerRuntime.java)、[LcAnimationPose](../../../src/main/java/org/unitego/lobecorp/animation/LcAnimationPose.java)                                     |
| 渲染集成             | [LcAnimationControllerIntegration](../../../src/main/java/org/unitego/lobecorp/animation/LcAnimationControllerIntegration.java)                                                                                                                         |
| Mixin 接入           | [AnimationControllerMaskMixin](../../../src/main/java/org/unitego/lobecorp/mixin/geckolib/AnimationControllerMaskMixin.java)、[RenderPassInfoMixin](../../../src/main/java/org/unitego/lobecorp/mixin/geckolib/client/RenderPassInfoMixin.java)            |
| 过渡设置同步         | [LcCustomAnimationSettingsSyncPayload](../../../src/main/java/org/unitego/lobecorp/network/tc/LcCustomAnimationSettingsSyncPayload.java)                                                                                                                |

`ILcCustomAnimatable` 继承 GeoEntity，播放和停止复用 `triggerAnim`、`stopTriggeredAnim`
。包含设置的版本先应用或同步设置，再调用原生触发接口。客户端通过实体动画管理器查找控制器并应用设置；服务端只向跟踪玩家发送设置载荷。

## 动画层、遮罩与过渡

控制器按注册顺序参与姿态处理。混合类型为 `ADDITIVE`、`OVERRIDE` 和 `MASK`，它们分别用于叠加、覆盖和限定通道的混合；实际骨骼与通道范围由姿态提取及遮罩共同决定。

遮罩接口可以设置启用骨骼、锁定骨骼及删除这些限制。控制器由 Mixin 实现扩展接口，使用 `of` 访问；不要把此能力强制转给没有相应
Mixin 的其他依赖版本控制器。

动画定义和 GeckoLib 控制器构建器均通过 `boneMask` 声明动态骨骼遮罩。`LcBoneMask` 接收骨骼名称集合、读取本次渲染状态的条件，以及压低和恢复当前层贡献所用的刻数。多个规则作用在同一骨骼时取最低权重。镜像定义按登记的骨骼映射派生遮罩。玩家提供 `LcPlayerBoneGroups.LEGS`、`HEAD`、`UPPER_BODY` 三组名称，其他模型使用自己的骨骼名。圣宣瞄准、射击和收手在移动时用 2 刻将腿部交给下层，停步时用 2 刻恢复。

过渡分为两层：

- 控制器进入和退出时的权重，决定该层对整体姿态的影响。
- 当前动画与新动画之间的姿态权重，决定同一层内部如何切换。

`OVERLAP` 支持交叠混合，`SEQUENTIAL` 按退出再进入处理。`NORMAL` 保留资源 Euler 数值路径及完整圈数；`SHORTEST_PATH` 首次选择最短四元数路径，后续采样保持与上一旋转向量临近的等价分支，避免移动目标跨 180° 时重新选路。设置记录集中描述进入/退出时间、过渡模式、旋转模式与混合类型。

连续分支计算集中在 [LcRotationTransitionUtil](../../../src/main/java/org/unitego/lobecorp/util/animation/LcRotationTransitionUtil.java)。源姿态和目标姿态仍取当前帧；多轴整圈奇点无法延续同一旋转向量分支时，以局部最短增量重建有界修正，并随权重向 0／1 衰减，端点仍精确返回当前源／目标。只有 `SHORTEST_PATH` 输出选择临近的等价 Euler 表示，防止后续普通层或冻结姿态再次读到表示分支跳变；不改写 `NORMAL` 输入。

每个骨骼只保存固定数量的旋转状态，不积累轨迹列表。相邻采样相对转动超过半圈时，单凭四元数无法推断中间圈数；资源要求的完整转圈应继续使用其 Euler 路径。数学回归入口为 [LcRotationTransitionRegression](../../../src/test/java/org/unitego/lobecorp/util/animation/LcRotationTransitionRegression.java)，本轮编译、Data 与回归执行结果以[修改记录](../../records/changes.md)为准，本文不把代码落盘当作运行通过。

姿态提取处理位置、旋转和缩放通道，结合骨骼遮罩；覆盖模式还会处理受影响的默认通道。更改模式前必须核对骨骼默认姿态、父子关系和前层作用范围，不能仅根据动画名称推断效果。

## 渲染执行链与缓存清理

`RenderPassInfoMixin` 在 GeoEntityRenderer 存在显式服务端动画帧时优先接入 `LcAnimationBoneAdapter`，应用权威／本地视觉覆盖后的姿态。没有此运行态时，动画对象实现 `ILcCustomAnimatable` 才接入下述既有视觉控制器集成，其余对象保留原路径；服务器完整模型的渲染器需显式使用 `LcServerGeoModel`，详见[新运行态](animation-runtime.md#内容同步与客户端视觉覆盖)。

1. 从渲染状态取得动画管理器，使用管理器 DataTicket 保存本对象的运行容器。
2. 依据渲染年龄和控制器状态更新进入、退出与动画切换权重。
3. 提取、缓存并混合控制器姿态，再将结果应用到骨骼。
4. 控制器停止但权重未归零时继续完成退出；归零后重置运行数据。
5. 重置清除上一姿态、待切换姿态、权重、触发修订及旋转分支状态，并恢复相关暂停状态。

触发修订用于识别同一动画再次触发。缓存属于具体动画管理器和控制器，不是实体服务端技能数据；替换控制器、移除实体或切换资源时，需核对缓存所属对象及依赖本身的销毁行为。

同一控制器的动画切换与层权重各自保存按骨骼隔离的旋转历史。每个渲染年龄冻结上一帧状态，同一时刻重复渲染从同一份旧状态纯计算，不额外推进分支。新动画或触发修订、新权重阶段、模式／叠加方式变化、时间倒退及重置会清理对应历史；动画内部切换结束清理其独立历史，层权重历史仍用于后续移动目标与静态部分权重。

## 远距离姿态采样

`LcAnimationControllerUtil.withDistanceLod(controller)` 显式接入距离采样，只给女皇与清道夫的 5 个控制器启用。原生时间和关键帧事件继续推进，只缓存本层姿态贡献；首次呈现、切换、重新触发及循环边界重采样。距离、采样 FPS、逐实体和逐控制器豁免配置见[动态视觉精细度](../client/visual-quality.md)。

## 初始默认姿态免淡入

2026-10-18 已通过统一工具 [LcAnimationControllerUtil.withoutInitialFadeIn](../../../src/main/java/org/unitego/lobecorp/util/animation/LcAnimationControllerUtil.java) 接入女皇与清道夫的 locomotion 默认层。该工具配置控制器的首次呈现资格；每个控制器运行实例独立保存 `presented`，第一次获得有效姿态时直接使用完整层权重，停止／重新进入及后续切换仍使用原 `fadeInTicks`、淡出与过渡模式。`reset` 只重置过渡，不清除已呈现标记；新控制器或新运行容器重新取得首次资格。action 层与眼睛层保留原设置。

已确认原因：项目锁定 GeckoLib 5.5.2，`AnimationControllerMaskMixin` 对 `ILcCustomAnimatable` 的原生时间线已传入 0 过渡；首次淡入实际来自项目集成默认的 3 tick 层权重，单独设置原生 `transitionTicks(0)` 无法解决。直接把 `fadeInTicks` 永久设为 0 还会改变后续进入／切换。原生参数含义参见[GeckoLib 5 官方控制器说明](https://wiki.geckolib.com/docs/geckolib5/concepts/animation/controller/overview/)。

未修改动画 JSON、播放速度、技能时序或停止清理，不增加同步载荷。IDEA／编译／Data 结果见[修改记录](../../records/changes.md)；尚未做游戏首帧、停止重入或晚追踪的视觉验收。

## 女皇与清道夫实例

| 实例   | 动画层与表现入口                                                                                                                                                                                                                                                                                                                    |
|--------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| 女皇   | [TheQueenOfHatred](../../../src/main/java/org/unitego/lobecorp/world/entity/abnormalitie/the_queen_of_hatred/TheQueenOfHatred.java)：移动层 ADDITIVE，眼部 MASK，动作层 OVERRIDE；[TheQueenOfHatredAnim](../../../src/main/java/org/unitego/lobecorp/world/entity/abnormalitie/the_queen_of_hatred/TheQueenOfHatredAnim.java)管理动作名称 |
| 清道夫 | [Sweeper](../../../src/main/java/org/unitego/lobecorp/world/entity/ordeal/indigo/Sweeper.java)：移动层 ADDITIVE，动作层 OVERRIDE；[SweeperAnim](../../../src/main/java/org/unitego/lobecorp/world/entity/ordeal/indigo/SweeperAnim.java)管理动作名称                                                                                      |

移动层由原生状态处理器根据移动和实体状态选择待机、行走、跑动或坐姿。动作层默认停止，使用注册的可触发动作；具体动作的开始、结束和取消由技能回调配合处理。不能用每
tick 重播来维持当前动作。

清道夫、理解的果实与女皇的技能动作入口均带客户端守卫，由技能同步后的客户端生命周期回调本地触发与停止；女皇纯服务端 AI 待机动作（`REST` / `TOSS`）与服务端光束起手清理通过独立的 `playServerActionAnimation` / `stopServerActionAnimation` 走 GeckoLib 触发同步，不再与技能同步双重驱动。女皇 `action` 控制器采用 `OVERLAP`；清道夫清理与飞扑动作采用 `OVERLAP`，其他攻击动作仍采用 `SEQUENTIAL`。

清道夫、女皇、理解的果实和玩家手持物品共用 [LcMovementAnimationController](../../../src/main/java/org/unitego/lobecorp/animation/LcMovementAnimationController.java)。移动资格按最新游戏刻的实际水平位移判断，不等待渲染插值或播放倍率衰减。普通减速仍播移动；进入低速区且相邻刻明显减速时提前开始退场，持续减速的余速不反复触发起步。明显加速或稳定的低速移动可恢复。实体的动态倍率仍读取 `walkAnimation.speed(partialTick)`；手持播放倍率独立平滑并按部分刻插值。

原生控制器通过 `movement` 声明待机和移动片段，片段切换或无待机退出在 2 tick 内从现有混合结果过渡，退出片段继续进行视觉采样，不重放关键帧事件。女皇坐姿与果实技能仍按原控制器优先级处理。

玩家手持动画的服务端退场与视觉合成见[玩家动画](player-animation.md#过渡同步与生命周期)。上述为源码行为，游戏内切换、物品轨道和视觉效果尚未验收。

### 清道夫飞扑三阶段

2026-10-10 按已确认的 5 tick 前摇与低弧猛扑方案调整，仅复用既有技能生命周期同步：

- `WINDUP_START` 触发 `LEAP`：原蓄力段压到 0.25 秒，结束时保持下蹲，与 5 tick 前摇对齐。
- `ACTIVATE` 触发 `LEAP_FLIGHT`：0.2 秒内从下蹲过渡到腾空姿态，随后保持；这段资源长度不决定实际飞行时间。
- 原版碰撞确认实际落地后，`END` 触发 `LEAP2` 衔接落地动作。取消仍停止动作动画，不依赖动画回调结算落地伤害。

三个飞扑动作使用 `OVERLAP`，使新时间线在姿态过渡期间继续推进；其他攻击动作的过渡方式保留。
[SweeperRenderer](../../../src/main/java/org/unitego/lobecorp/client/entity/ordeal/indigo/renderer/SweeperRenderer.java) 保留普通头部转向；2026-10-11 按用户要求移除飞扑专属的 root 俯仰、动作权重过渡和头骨俯仰补偿，飞扑姿态由上述三阶段动作资源表现。前摇／后摇包含在 `LEAP` 实体状态中，因此不能单凭该状态判断腾空。没有新增表现状态或网络通道。

已确认的源码原因：旧 `leap` 长 1 秒，下蹲／起身关键段在约 0.5／0.75 秒，与 0.25 秒前摇不匹配；资源中 6.1 像素的 root 上移也会叠加真实实体位移。现已拆分动作并去掉腾空保持和落地开头的虚假上移。维护时应分别核对技能边沿、动画时间线和碰撞落地，不能用固定资源时间代替实际落地。

本次仅修改 [运行资产](../../../src/main/resources/assets/lobecorp/geckolib/animations/entity/sweeper_a.animation.json) 的飞扑段；`resources/entity/sweeper` 下的源素材及 `.bbmodel` 保留。后续从旧素材重导出时，必须同步保留 `leap`、`leap_flight`、`leap2` 分段与新时序，避免覆盖运行资产。本次编译、Data 和编辑器结果见[修改记录](../../records/changes.md)；未进行游戏视觉验收。

## 状态、设置与粒子的同步分工

- 同步实体状态列表、女皇整数阶段（1／2／3，渲染票据 `QUEEN_PHASE`）和清道夫变体用于持续姿态及模型选择；按本轮确认，女皇二、三阶段暂沿用现有癫狂纹理与表现。
- [EntitySkillSyncPayload](../../../src/main/java/org/unitego/lobecorp/network/tc/EntitySkillSyncPayload.java)
  传递施放阶段回调，客户端对应运行实例触发动作和短时表现。
- 过渡设置载荷只同步控制器配置，播放与停止仍复用 GeckoLib 原生接口。
- [LcDataTickets](../../../src/main/java/org/unitego/lobecorp/registry/client/animation/LcDataTickets.java)提供渲染状态数据；模型读取对应
  ticket，而不是自行复制一套实体业务状态。
- GeckoLib 动画切换与定位器 Mixin 对 Photon
  效果及锚点有集成；关联入口为 PhotonGeoEffects（历史路径：`../../src/main/java/org/unitego/lobecorp/client/photon/runtime/PhotonGeoEffects.java`；当前 dev 未保留）
  。切换、停止、取消和实体移除时必须核对效果是否清理，不假定动画结束一定清理所有独立粒子。

持续事实优先使用既有同步状态；瞬时触发复用既有生命周期与事件入口。新增网络同步前先检查已有能力，避免同一表现被状态、实体事件与自定义载荷重复驱动。

## 模型、动画及资源关系

模型入口为 [TheQueenOfHatredModel](../../../src/main/java/org/unitego/lobecorp/client/entity/abnormalitie/the_queen_of_hatred/model/TheQueenOfHatredModel.java)
与 [SweeperModel](../../../src/main/java/org/unitego/lobecorp/client/entity/ordeal/indigo/model/SweeperModel.java)。女皇模型使用阶段
ticket 选择纹理；清道夫模型保留当前变体映射和尸体处理。

当前运行资源入口：

- [女皇动画](../../../src/main/resources/assets/lobecorp/geckolib/animations/entity/the_queen_of_hatred.animation.json)。
- [清道夫 A 动画](../../../src/main/resources/assets/lobecorp/geckolib/animations/entity/sweeper_a.animation.json)。
- [女皇模型](../../../src/main/resources/assets/lobecorp/geckolib/models/entity/the_queen_of_hatred.geo.json)。
- [清道夫 A 模型](../../../src/main/resources/assets/lobecorp/geckolib/models/entity/sweeper_a.geo.json)。

控制器触发名称、动画枚举、资源动画名称、骨骼名、定位器和粒子资源引用需要一起检查。存在 A/B/C/D
等变体不代表每个变体都有独立模型或动画；当前模型映射以源码为准。

2026-10-05 的初次核对只检查资源入口及源码引用，没有格式化或编辑 JSON，也没有逐条核对资源内动画长度、触发名称和定位器。生成输出保持只读，资源生成问题应修改生成源。

## 修改前核对与尚未验收

修改前读取动画规范（历史路径：`../../.codex/skills/lobecorp-entity-animation/SKILL.md`；当前 dev 未保留）
和视觉同步规范（历史路径：`../../.codex/skills/lobecorp-entity-visual-sync/SKILL.md`；当前 dev 未保留），再用 IDEA 确认当前 GeckoLib 类型、Mixin
目标、控制器引用和调用侧。历史类名与文档不能替代当前解析结果。

核对动画层顺序、遮罩骨骼、默认姿态、暂停标记、重触发、移动倍率、服务端权威、晚加入同步，以及完成、取消、卸载后的姿态与粒子清理。不要改变技能前摇、后摇或碰撞时间来补偿纯视觉过渡。

2026-10-05 的初次核对检查了表列接口、姿态集成、Mixin、实体层配置、模型及同步入口。未做多人时序、资源重载、实体移除后的依赖缓存、全部资源名称匹配或游戏视觉验收；当时没有执行编译、Data
或运行游戏。维护记录见[系统维护记录](../../records/changes.md)。

## 女皇光束代码动画（2026-10-18）

LaserSkill 与 StarBeamSkill 现在由技能生命周期创建/更新/停止 LcAnimationInstance，不再触发原生 AIM action，也不通过技能事件单独启动特效。代码定义包装 aim/aim2，修饰上半身俯仰并声明 effectId；客户端从同一动画 UUID 的快照安装特效，头部不重复俯仰。其余女皇 action 与 locomotion 控制器保留。阶段、完整资源副本、清理及验收边界见[女皇技能特效](../effects/queen-beam-skill-effects.md#同步与清理)；不能把上文历史的原生动作触发说明套用于这两个已迁移技能。
