# 命中框

## 2026-10-28 快照导入整理

HitboxSnapshot 将几何尺寸类型的通配导入改为显式导入；快照字段、StreamCodec 字段顺序、几何含义与服务端命中规则均未修改。本批未以静态 unused 或共享 Level 提示删除生命周期保护。

> 核对日期：2026-10-05。本文按 IDEA 读取的迁移前源码说明实际实现，不代表游戏运行验收。
> 包迁移按[已批准方案](../../records/java-package-organization-plan.md)完成，链接已按实际源码路径核对；结果见[修改记录](../../records/changes.md)。

## 职责与公开入口

命中框在服务端负责空间筛选和效果结算，客户端快照用于观察及调试。几何、模板、每次实例、管理与成功策略彼此分工；粒子和模型形状不自动决定实际命中范围。技能生命周期见[实体技能](entity-skills.md)。

| 职责             | 核对入口                                                                                                                                                                                                                                                                                                   |
|------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| 几何及尺寸类型   | [HitboxGeometry](../../../src/main/java/org/unitego/lobecorp/world/hitbox/geometry/HitboxGeometry.java)、[IHitboxSize](../../../src/main/java/org/unitego/lobecorp/world/hitbox/geometry/IHitboxSize.java)、[HitboxShapeType](../../../src/main/java/org/unitego/lobecorp/world/hitbox/geometry/HitboxShapeType.java) |
| 扫掠轨迹         | [HitboxSweep](../../../src/main/java/org/unitego/lobecorp/world/hitbox/geometry/HitboxSweep.java) |
| 共享定义         | [HitboxTemplate](../../../src/main/java/org/unitego/lobecorp/world/hitbox/HitboxTemplate.java)                                                                                                                                                                                                                |
| 每次运行数据     | [HitboxInstance](../../../src/main/java/org/unitego/lobecorp/world/hitbox/HitboxInstance.java)、[HitboxLevelData](../../../src/main/java/org/unitego/lobecorp/world/hitbox/HitboxLevelData.java)                                                                                                                 |
| 创建、结算和移除 | [HitboxManager](../../../src/main/java/org/unitego/lobecorp/world/hitbox/HitboxManager.java)                                                                                                                                                                                                                  |
| 成功与视线规则   | [HitboxHitPolicy](../../../src/main/java/org/unitego/lobecorp/world/hitbox/HitboxHitPolicy.java)、[HitboxHitMode](../../../src/main/java/org/unitego/lobecorp/world/hitbox/HitboxHitMode.java)、[HitboxLineOfSightMode](../../../src/main/java/org/unitego/lobecorp/world/hitbox/HitboxLineOfSightMode.java)        |
| 效果回调         | [IHitboxEffect](../../../src/main/java/org/unitego/lobecorp/world/hitbox/IHitboxEffect.java)、[HitboxEffectContext](../../../src/main/java/org/unitego/lobecorp/world/hitbox/HitboxEffectContext.java)                                                                                                           |
| 客户端镜像       | [HitboxSnapshot](../../../src/main/java/org/unitego/lobecorp/world/hitbox/HitboxSnapshot.java)、[HitboxDebugRenderer](../../../src/main/java/org/unitego/lobecorp/client/hitbox/HitboxDebugRenderer.java)                                                                                                        |
| 事件调度         | [WorldTickEvents](../../../src/main/java/org/unitego/lobecorp/events/WorldTickEvents.java)、[HitboxEvents](../../../src/main/java/org/unitego/lobecorp/events/HitboxEvents.java)                                                                                                                                 |

几何能力包括箱体、球体、椭球、圆柱、圆锥及环形、扇形和箱环柱体。尺寸类型及转换以具体 `IHitboxSize` 实现为准；`HitboxGeometry`
同时提供粗筛包围盒和精确相交判断，不应通过包围盒命中直接替代精确判断。

`HitboxTemplate` 固定初始尺寸、目标过滤、效果回调和用途。实例设置尺寸时不能更换模板的形状类型。模板没有单独的注册或网络协议；实例保存位置、旋转、局部偏移、旋转中心、来源、跟随、成功记录和生命周期。

## 创建、推进与清理

`HitboxManager.create` 给实例分配本维度内的编号并加入管理器。调用方随后配置来源、尺寸、朝向、动画绑定和激活窗口。第一次有效推进时，管理器才向对应观察者发送完整创建快照和已有的骨骼绑定。首次推进之前就移除的实例不会发布。寿命包括预览时间，单刻寿命的实例也会参与一次结算。

每个服务端 LevelTick.Post 的处理顺序：

1. 技能效果先更新，再推进服务端动画并写入空间附着，然后命中框入口开始推进；动画快照在命中框处理后同步。
2. 从当前实例列表的副本遍历，移除寿命到期或来源无效的实例。
3. `HitboxInstance` 准备本刻窗口姿态，更新实体跟随的位置和朝向。动画绑定负责依据服务端骨骼附件更新姿态、激活状态和窗口采样。
4. `HitboxQuery` 为本刻窗口准备一次扫掠并按距离排序候选。每次执行前重新核对目标资格和接触，前一个回调改变的目标状态对本刻后续候选生效。`HitboxInstance` 负责执行效果与记录成功次数，固定无来源框耗尽时将剩余寿命设为一刻，再按原顺序同步和推进寿命。
5. 对仍存在的实例发布本刻的结果，再推进寿命。未发布的实例发送首次完整快照，普通实例随后逐刻更新，已绑定动画的实例在判定状态改变时更新。

寿命为 1 的实例可在一个管理器 tick 中结算，下一次到期检查移除。实例关联的来源、跟随与技能运行绑定分别设置；即使没有启用跟随，存在无效来源也会触发来源清理。来源死亡、移除或离开维度都需要核对。

跟随支持局部偏移和来源旋转，以及可选头部旋转。修改坐标系前同时检查局部偏移、旋转中心、几何长轴与客户端快照，不应仅旋转可视模型。

[HitboxAnimationTarget](../../../src/main/java/org/unitego/lobecorp/world/hitbox/HitboxAnimationTarget.java) 显式接收动画／附着的位置与旋转通道；首次实际写入调用 `stopFollowing()`，关闭来源位置、来源旋转与头部朝向跟随，避免管理器随后覆盖外部变换。它保留同一实例的 ID、来源引用、激活状态、寿命和命中记录，缩放不隐式换算成命中尺寸。解除空间绑定不会移除实例或自动恢复跟随，尺寸、跟随和技能结束移除仍由原系统显式控制；接口与同生命周期切锚见[服务端动画、根运动与空间附着](../animation/animation-runtime.md)。

技能结束或取消时通过 `removeForSkillRuntime` 移除绑定到该次运行的实例。手动 `remove`
从维度容器删除、标记移除，并为已发布实例发送移除载荷。达到总成功上限即停止继续结算。有来源的框保留到原寿命结束，无来源的框在本刻发布最后一次判定后，在下一次到期检查时移除。

## 目标筛选与成功策略

结算链为粗筛包围盒 → 模板及实例过滤 → 按目标中心距离排序 → 目标成功次数/间隔资格 → 精确相交 → 视线 → 效果回调 → 成功记账。

效果回调返回 `true` 才记录成功、消耗次数并影响下一次允许时间。被拒绝的伤害或失败效果不会自动算命中，因此伤害类回调应返回实际结算结果。

| 模式       | 重复处理含义                           |
|------------|----------------------------------------|
| ONCE       | 每个目标仅成功一次                     |
| EVERY_TICK | 每 tick 可以再次成功，仍受次数上限约束 |
| INTERVAL   | 按正数 tick 间隔再次成功               |

每目标上限与总成功上限独立。默认 `ONCE_PER_TARGET` 每个目标成功一次、总次数不限制。修改策略时同时核对失败回调、不同目标排序、间隔及耗尽路径，不能只检查枚举名称。

视线可选择不限制、从命中框位置检测或实体到实体检测。一般检测对目标包围盒取样，实体到实体模式也对来源包围盒取样；任意采样连线不被碰撞方块阻挡即满足资格，流体不作为该检测的遮挡。它不是纹理透明度或渲染深度判断。

命中回调收到目标 AABB 上的世界接触点。球体取首次接触位置，定向箱体在首次重叠时裁切相交棱，其他形状在命中区域内细分定位。旋转轨迹的接触点还受下文的旋转容差影响。伤害回调通过 `HitboxEffectContext.damageSource` 显式生成独立来源，携带接触点和 `MELEE` 标记并保留原伤害类型与动态标签。清道夫原版近战仅在目标匹配的首次受伤调用消费该接触。

## 快照、网络与调试

[HitboxSnapshot](../../../src/main/java/org/unitego/lobecorp/world/hitbox/HitboxSnapshot.java)
传递几何、变换、用途、阶段标记及调试关联信息；不会向客户端发送服务端过滤器或效果回调。

- [HitboxCreatePayload](../../../src/main/java/org/unitego/lobecorp/network/tc/HitboxCreatePayload.java)建立客户端镜像。
- [HitboxUpdatePayload](../../../src/main/java/org/unitego/lobecorp/network/tc/HitboxUpdatePayload.java)更新快照和最后更新时间。
- [HitboxBindingPayload](../../../src/main/java/org/unitego/lobecorp/network/tc/HitboxBindingPayload.java)传递动画实例与骨骼绑定。
- [HitboxRemovePayload](../../../src/main/java/org/unitego/lobecorp/network/tc/HitboxRemovePayload.java)按维度和编号删除镜像。

创建、更新、绑定和移除四种载荷都携带实例所属维度。客户端先核对当前维度，再按编号修改该维度的镜像。来源有效时发送给跟踪它的玩家及其自身，无来源时按框中心选择附近玩家。来源换维度或已移除时，清理包发往框原属维度。普通快照另有过期清理。

动画绑定框使用客户端本帧的骨骼姿态。攻击框的红色表示它在服务端这一刻有资格参与判定。恰在命中后达到成功上限时，该刻仍标红，下一刻停止标红或移除。这样一个仅持续一刻且成功命中的窗口也能在调试画面中显示。检测用途的有效框沿用黄色。

Level 数据由 [LcAttachmentTypes](../../../src/main/java/org/unitego/lobecorp/registry/world/LcAttachmentTypes.java)
注册，不作为世界存档中的持续命中框数据。改变快照或绑定信息时，应一起核对四类载荷的编解码、追踪补发、客户端缓存和调试渲染。新旧载荷布局要求服务端和客户端使用一致的协议版本。

[HitboxDimensionPayloadTest](../../../src/test/java/org/unitego/lobecorp/network/tc/HitboxDimensionPayloadTest.java) 在普通 JVM 中往返编解码四类载荷并调用客户端接收入口。用例覆盖本维度的创建、激活、绑定和移除，以及两个维度编号相同时，旧包不会访问当前维度的命中框数据。

## 女皇星束的已确认约束

[StarBeamSkill](../../../src/main/java/org/unitego/lobecorp/world/entity/abnormalitie/the_queen_of_hatred/skill/StarBeamSkill.java)
复用现有管理器结算，规则为：

- 射程 15 格，完整直径 0.5 格；圆柱半径由直径的一半确定。
- 先通过方块碰撞截断终点，再以实际长度构造单 tick 命中框。
- 穿透多个有效敌人，每个目标最多成功一次，不用第一个实体截断光束。
- 使用技能自身敌对资格及实际伤害结果，成功后记录运行实例成功。
- 已进行终点方块截断，因此该实例使用不额外限制视线的模式。

发射位置、终点计算和旋转来自技能及 [QueenSkillUtil](../../../src/main/java/org/unitego/lobecorp/util/entity/skill/QueenSkillUtil.java)
；粒子广播显示光束，服务端圆柱负责命中。修改射程、直径、方块截断、穿透、瞬时结算及重复规则前必须得到明确授权。

## 复用与修改前核对

新增空间效果优先组合模板、实例、成功策略与技能绑定。轻量技能效果可以持有或更新命中框，但两者不是同一对象；详情见[实体技能](entity-skills.md)
。持续场需要选择明确的正数寿命与刷新策略，不能无依据把无限技能的 -1 直接传入命中框。

修改前核对尺寸类型、坐标单位、旋转方向、中心偏移、激活时刻、预览计时、跟随、来源失效、技能结束、所有成功上限和视线。几何或快照变化还需核对客户端显示和实际服务端判断的一致性。

本轮没有修改命中框配置、网络协议、资源或生成输出。资源特效参数与伤害范围没有自动绑定关系；若需要绑定，应先检查已有公开能力和项目锁定版本。

## 核对范围与尚未验收

已通过 IDEA
核对核心模板、实例、管理器、几何入口、策略、快照、载荷、调度与星束实现。未逐种形状核验数值精度、旋转边界、服务器性能、多玩家观察切换或网络丢包；也没有游戏运行验收。迁移后链接仍需统一检查。维护记录见[系统维护记录](../../records/changes.md)。

## Java 25 维护

2026-10-09 的规范整理在 `HitboxSnapshot.encodeSize` 中使用 record 模式绑定已有尺寸分量，保持形状分支及 double 编码字段的原写入顺序，不改变快照协议、几何含义或命中结算。其余注释、常量说明和格式整理遵循 [Java 25 专项规范](../../standards/development/java-25-language-and-comments.md)；实际检查结果见 [修改记录](../../records/changes.md)。


## 2026-11-12 动画绑定与扫掠

新增 `api.hitbox.AnimationHitboxes.bind(animation, hitbox, bone, locator, offset, startSeconds, endSeconds)`，绑定已有命中框到本次动画骨骼或定位点，局部偏移单位为格；`locator=null` 表示直接使用骨骼。尺寸仍由命中框声明，动画缩放不隐式改尺寸。

窗口按播放实例累计秒数计算，采用 `[startSeconds, endSeconds)`，允许正无穷结束时间；按服务端tick离散判定，短于采样间隔且被单次推进完全跨过的窗口不补发历史攻击。返回 `AnimationHitboxBinding` 可显式关闭或切锚；关闭会释放空间绑定并移除该命中框。原有单独 `HitboxAnimationTarget` 的非拥有语义不变。

世界帧末在空间附着之后、命中框结算之前更新绑定窗口和可用性。动画停止、空间绑定释放或目标失效时移除绑定拥有的命中框；命中框提前到期后下次维护清理绑定。世界卸载和服务器停止清理运行表。

新入口显式开启扫掠，未绑定的旧命中框默认保持静态相交。首次生效、重新激活、切锚、显式seek、内容修订或循环边界丢弃旧扫掠历史，避免把瞬移和不连续动作当成攻击。命中成功仍经过原过滤、视线、效果回调和成功记账，不建立第二套伤害或去重逻辑。调试快照仍显示当前姿态，不传输完整扫掠轨迹。

`AnimationHitboxes.bindScaled` 显式以初始 `BoxSize` 为模型局部尺寸，按完整骨骼与偏移矩阵计算当前箱体；非均匀缩放产生剪切时，尺寸采用该矩阵变换后模型盒在选定方向上的保守包围。`setTrajectorySamples(count, true)` 还会检测真实上一帧与相邻动画采样之间的轨迹；箱体中心与三轴边长在相邻样本间线性插值，旋转按各欧拉轴的最短角插值。普通 `bind` 和单参数采样保留原尺寸及离散采样行为。绑定载荷携带缩放选项和基础尺寸，客户端调试使用服务端内容和相同尺寸规则。

开始追踪来源实体时，服务端按框编号补发仍存活的动画绑定和最近发布的激活状态；停止追踪时逐框移除客户端镜像。服务端伤害结算不依赖客户端调试画面。

### 连续扫掠的数值边界

服务端为一次结算准备一条轨迹，各候选实体共用区间包围盒、旋转基和按需展开的子区间。离散采样逐个检测样本，连续采样按顺序连接历史与各样本。普通扫掠遇到尺寸变化时只检测新姿态，显式连续采样的箱体可插值尺寸。

固定方向下，箱体在 15 条分离轴上求共同的接触时间区间，球体按球心到目标 AABB 的距离求首次接触。环柱和箱环柱将目标扫过的体积裁切到环的高度范围，再检查投影是否进入环壁。圆柱、圆锥、椭球与扇形柱继续使用 GJK 检测连续平移，沿用 32 次迭代上限。

旋转时从两端包围盒及表面偏离端点连线的上界构造粗筛。候选进入区间后，以中点方向冻结形状，并按该区间内最大旋转位移向外扩张目标。只有可能接触的区间才继续二分，按时间从早到晚查询。表面旋转位移降到 0.0001 格后，箱体在候选接触时刻复核真实姿态，其他形状通过内缩目标或真实姿态确认命中。外扩目标仅用于排除区间。仍有歧义的擦边继续细分到 0.000001 格，再核对端点；仅在这些姿态之间发生的极短切触仍受这一分辨率限制。需要细分定位时，接触区域最长边的目标为 0.001 格，最多细分 36 次。姿态端点只描述各轴最短转动，骨骼路径的曲率和超过 180 度的真实转动仍依赖调用方提供中间动画样本。


调用示例（已有播放实例与命中框）：

```java
var binding = AnimationHitboxes.bind(animation, hitbox, "right_hand", null,
        LcTransform.identity(), 0.2, 0.6);
// 提前中断时释放绑定及其拥有的命中框。
binding.close();
```

2026-11-12 的动画绑定通过 Java 25 编译和 9 个 Java 文件的 IDEA 错误检查。扫掠重构的几何回归与耗时对比见[系统修改记录](../../records/changes.md#2026-11-18-命中框连续扫掠)。
