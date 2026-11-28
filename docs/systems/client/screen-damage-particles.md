# 屏幕伤害粒子

## 2026-11-18 灵魂数字与同刻布局

带灵魂通道的命中在伤害提交后统一显示实际变化。实际扣魂使用灵魂样式，实际扣血单独显示，灵魂造成的生命伤害使用红色生命数字和 `full_reduce.png` 图标。扣魂压低生命上限时，实际被压掉的生命也计入扣血。只发生一种变化时只显示该项；两项都未扣除且无实际恢复时显示一个灵魂 `0`。生命与灵魂的恢复各自显示实际增加量，生命恢复使用 `full_add.png` 图标。其他伤害按各自既有反馈规则结算。

生成伤害数字时沿首次提取帧的相机左、上方向形成的平面随机偏移，方向覆盖整周，半径为 0 至 0.12 格。偏移只影响显示。合并使用原始命中坐标，更新到最近命中的显示锚点并从起点重新上浮，保留首次弹出年龄和该实例的随机偏移。

横向槽位以服务端命中刻分组。本人居中数字在同刻共享中心槽位，世界定位的数字还按目标分组。近战仍使用独立数字和原首次居中规则。载荷新增 `gameTick`，使用 [协议 50](../core/network.md)。

## 2026-11-15 伤害数字覆盖顺序

活跃实例保留原有创建先后顺序，用于容量回收；独立绘制顺序按最近一次命中的先后从旧到新提交。新建数字追加到末尾，伤害合并到旧数字时也将该数字移到绘制队列末尾，因此后发生的伤害显示在先发生的伤害上方；同一 tick 按接收顺序处理。现有命中位置、合并、寿命和近战横向槽位规则不变。各数字的实际边界继续交由原版 GUI 层处理，不逐个强制新增 stratum。

## 2026-11-15 类型、零值与恢复反馈

服务端通知额外携带 `damageChannel`，按本次实际 `DamageSource` 动态四色标签或结算通道决定；没有四色标签时仅将 NeoForge 物理标签归为物理，其余归魔法／未知。生命结算中的侵蚀保留侵蚀图标，不再由客户端仅凭原始注册伤害类型猜测。协议版本为 41，客户端和服务端必须一致。

已接受并完成结算的零伤害仍显示独立的 `0`，不合并进已有正数。精神正伤害按经过抵消、护盾和饰品处理后的请求扣值显示，不因理智下限截断而消失；完全抵消显示 `0`。纯资源命中不再附带一个无关的生命 `0`。负系数造成的实际生命、灵魂恢复使用无图标的绿色恢复数字；理智恢复无论来源都使用独立蓝色配色。非伤害引起的理智变化从现有资源变更事件发送，避免重复发送带伤害来源的资源反馈。

数字与图标整体基础倍率为 `0.575`，并排布局同步使用该倍率，通用自定义内容保持原尺寸。在此基础上按相机到世界发生点的距离施加 `2 − clamp(距离/10,0,1)` 倍率：近处最多再放大两倍，5 格为 1.5 倍，10 格及更远保持基础大小；并排槽位使用同样倍率，本人近战以实际命中点而非居中反投影点计算距离。描边配置为零时仍关闭描边，其余值启用下表的分类型描边；表内颜色为 RGB，实际写入不透明 ARGB：

| 类型 | 描边 | 文本 |
|---|---|---|
| 非伤害理智减少 | `3e1010` | `d3211d` |
| 生命／灵魂恢复，无图标 | `279f24` | `a2ea5f` |
| 理智增加 | `003594` | `a8f9ff` |
| 侵蚀 | `1d002d` | `7218ba` |
| 魔法／未知 | `1d002d` | `c33ed9` |
| 物理 | `3e1010` | `d3211d` |
| 精神伤害 | `b02f73` | `ffddef` |
| 灵魂伤害 | `004264` | `60f5fa` |

## 2026-11-07 吸收、恢复与近战并排

原damage_particle载荷仅新增feedbackKind展示类别，不增加攻击batch或独立资源字段：0生命伤害、1四色盾消耗、2生命恢复、3理智恢复、4灵魂恢复、5理智伤害、6灵魂伤害。恢复数额仍传正数，客户端绿色+数值；护盾/恢复不套用受伤数字震动。合并键保留攻击者/目标/来源，再加入类别，禁止跨目标或跨资源/损益混加。

本人近战的现有活跃数字按队列顺序、实际内容尺寸、弹出峰值与震动上界计算横向槽位，每个数字使用自身命中的世界锚点（2026-11-14 调整）；不区分某一剑的网络批次，不新增管理器。真实命中位置继续用于原合并半径，槽位偏移不替换它；普通投射物及自定义非伤害内容沿用原定位。数字变长或条目到期时槽位重新计算，极多条目不保证全部落在视口内。

Java源码旧八参构造保留默认普通伤害；线格式最后用VarInt打包原melee位与类别（低位melee，其余位kind）。统一网络协议23升24，客户端与服务器须同时更新，不宣称旧端兼容。构建/静态检查通过，未运行测试或游戏，不标实际合并、颜色、抖动/布局画面验收。


源码核对日期：2026-10-13。当前版本为 Minecraft 26.1.2、NeoForge 26.1.2.100、Java 25。实际编辑器、编译和 Data 结果见[修改记录](../../records/changes.md)，不以源码检查代替游戏视觉或性能验收。

## 职责与入口

- [DamageParticles](../../../src/main/java/org/unitego/lobecorp/particle/damage/DamageParticles.java)：服务端消费最终伤害并向附近玩家广播；`hurtAt` 为自定义命中提供明确坐标与近战语义。
- [DamageParticleHitContext](../../../src/main/java/org/unitego/lobecorp/particle/damage/DamageParticleHitContext.java)：单次同步命中调用的嵌套作用域，退出时恢复外层，不跨 tick 留存实体或位置。
- [DamageParticlePayload](../../../src/main/java/org/unitego/lobecorp/network/tc/damage/DamageParticlePayload.java)：一次伤害的维度、目标／攻击者 UUID、伤害类型、固定坐标、数值、目标最大生命值快照和近战标记；沿用 `IToClientPayload`。
- [ScreenParticles](../../../src/main/java/org/unitego/lobecorp/client/particle/screen/ScreenParticles.java)：客户端接收、合并、寿命、实例池及通用内容发射。
- [ScreenParticleRenderer](../../../src/main/java/org/unitego/lobecorp/client/particle/screen/ScreenParticleRenderer.java)：共享相机投影、首次中心反投影、屏幕范围剔除、比例大小与震动、缩放弹出、上浮与淡出。
- [ScreenParticleRegistration](../../../src/main/java/org/unitego/lobecorp/registry/client/particle/ScreenParticleRegistration.java)：GUI 图层与字体重载缓存失效登记；监听入口仍在既有 `events.client`。

系统不创建 Minecraft 实体或世界 `Particle`，不保存到世界存档，也不在客户端重新结算伤害。服务端不依赖客户端粒子类。

## 数值与接收范围

普通生命数字沿用 `LivingDamageEvent.Post` 结算值，包括实际消耗的吸收生命。含灵魂通道的命中由该次伤害上下文统一发送，在图腾或后续恢复介入前读取实际生命损失，吸收生命不计入该命中的真实扣血。

`PacketDistributor.sendToPlayersNear` 向固定发生位置周围 32 格的同维度玩家发送一次。攻击者 UUID 保留任意实体来源，避免多个生物攻击者被错误合并；无攻击实体的环境伤害使用空来源。S2C 通知保留本次结算的最大生命快照，在末尾追加服务端发生刻 `gameTick`。

## 位置与本地玩家规则

普通效果保存命中时的世界显示坐标，合并新命中时更新为最新命中位置，随后每帧按当前相机重新投影，不跟随受击实体移动。

仅当通知为近战，且攻击者 UUID 等于当前客户端玩家 UUID 时，效果首次从该玩家屏幕中心定位，随后固定世界显示锚点并随当前相机重新投影，不持续钉在屏幕中心。服务端实际命中位置另存用于距离合并，不能用居中后的显示锚点替代。其他玩家造成的近战和所有非近战伤害仍投影世界发生点；不能仅凭“来源是玩家”让所有客户端都居中。

首次有效 GUI 提取时，`ScreenParticleRenderer.centerAnchor(hitPosition)` 保留实际命中的齐次深度，将屏幕坐标置于中心，再通过相机 VP 逆矩阵反投影为世界显示锚点；该点只计算一次并由实例保存。命中在相机后方或深度无效时，按命中到相机的实际距离，在 `Camera.PROJECTION_Z_NEAR * 2` 至 16 格内取相机前方的回退深度。相机未准备好、矩阵退化或结果无效时当帧不绘制，后续提取继续尝试，不保存无效坐标。

2026-11-14：新产生的本人近战数字按该次命中位置独立完成首次中心反投影，已有数字保留各自的世界锚点；新命中不带动旧数字迁移，也不继承旧数字的锚点。横向槽位按服务端命中刻分组，之后随相机按各自世界锚点投影。

命中位置按实际取得的数据处理：

1. 自定义调用 `DamageParticles.hurtAt` 的明确位置优先，仅匹配同一目标和同一 `DamageSource` 实例。
2. 原版投射物 `hitTargetOrDeflectSelf` 的 `EntityHitResult` 保留碰撞几何点，仅用于同一直接投射物与命中目标。箭等沿该入口处理；绕过该入口的自定义投射物需要显式入口。
3. `MagicStarProjectile` 的移动轨迹直接命中使用实际 `EntityHitResult.getLocation()`；静止接触使用身体中心，不把 `new EntityHitResult(entity)` 的默认实体位置称为精确碰撞点。爆炸范围的其他目标没有独立碰撞点，仍走中心回退。
4. 普通玩家近战包只有目标 ID，没有客户端原始命中坐标。服务端以视线射线与目标 AABB 的交点估算；无交点使用身体中心。估算点不是模型表面或原始准星坐标。
5. 其余伤害使用受击时身体包围盒中心。命中框现有相交算法只返回布尔值，没有从 GJK 结果伪造接触点。

玩家普通攻击、横扫和刺击的实际伤害调用明确标记近战，自定义伤害类型也可覆盖；附魔后置额外伤害不因处于同一次攻击方法中就被泛化为近战。没有上下文时，只将直接来源与攻击者为同一服务端玩家的 `PLAYER_ATTACK`、`SPEAR`、`MACE_SMASH` 作为保守回退；排除荆棘、投射物和爆炸。自定义入口可显式传入近战标记。

所有作用域都在 `finally`／try-with-resources 中释放；取消、无敌、反弹、未扣血或异常路径都不等待 Post 来清理，因此不会污染下一次伤害。

## 2026-11-12：近战数字独立显示

客户端收到 melee=true 的通知时，每次创建独立数字，不查询或加入合并索引；适用于本人及其他攻击者，不以是否屏幕居中判断。近战通知不会清除已有非近战合并索引，后续非近战也不会并入近战数字。本人近战只在同一个服务端发生刻内并排，非近战保留合并开关、距离与分类规则；活跃上限和实例回收规则保持。未改网络格式或伤害结算。

## 合并与配置

[DamageParticleConfig](../../../src/main/java/org/unitego/lobecorp/config/client/DamageParticleConfig.java) 是共用 NeoForge CLIENT 配置中的伤害粒子分组，默认文件为 `config/lobecorp-client.toml`，字段位于 `[damageParticles]` 下的子分类。配置在各客户端生效，不联网。

| 字段               | 默认值      | 含义                                              |
|--------------------|-------------|---------------------------------------------------|
| `enabled`          | `true`      | 屏幕粒子开关                                      |
| `mergeEnabled`     | `true`      | 伤害合并开关                                      |
| `mergeRadius`      | `0.2`       | 距首次实际命中位置的最大距离，单位为格            |
| `lifetimeTicks`    | `30`        | 新建或每次合并后的剩余显示时间，单位为客户端 tick |
| `maxActive`        | `256`       | 活跃上限；超限回收最旧效果，使新命中可见          |
| `poolCapacity`     | `256`       | 空闲实例壳上限；零表示不保留，与活跃上限独立      |
| `outlineColor`     | `-16777216` | 有符号 ARGB 黑色；零关闭数字描边                  |
| `showTypeIcon`     | `true`      | 在数字左侧显示伤害类型图标                        |

上述选项共用 `ClientConfig`，通过模组列表中的 Lobecorp 配置按钮进入；显示、合并、容量和外观分别为子分类。图标开关位于外观分类，修改后已有数字在下一客户端 tick 更新。

2026-11-14：复用老项目 GoldenBoughsLib 的七张伤害图标原图。四色伤害按客户端同步的伤害类型标签选择，未分类的魔法伤害使用魔法图标，其余回退物理图标；理智增减分别使用对应图标，灵魂增减使用灵魂图标，生命恢复使用物理图标。图标与数字共用布局尺寸、缩放、震动及淡出，不新增网络字段。实现入口为 `ScreenDamageContent`。

合并键只包含同一攻击者、同一目标与同一伤害类型注册 ID，不包含中心／世界显示模式。显示寿命内，在同键且未到期的实例中选择首次实际命中位置距离新命中最近、且不超过 `mergeRadius` 的一簇；距离使用三维世界坐标，恰在半径边界也可合并，等距时保留既有顺序。每个键可同时持有多个空间簇，找不到符合距离的簇时新增实例。首次命中位置始终固定，不按最近一次命中接力扩展合并范围。

每次合并立即累计伤害，并将剩余寿命刷新为当前 `lifetimeTicks`；显示锚点更新为最新命中位置，保留首次弹出年龄，从上浮起点重新开始。用于合并半径判断的首次实际命中位置保持独立，不随显示锚点移动。旧的 `mergeWindowTicks` 已由距离配置 `mergeRadius` 替换，没有独立的命中间隔窗口；半径设为零时只合并相同实际命中点。到期、容量回收时仅移除当前实例所在簇，最后一簇移除后再删除该键，避免旧实例到期时误删同键其他簇。关闭合并会解除旧索引；重新开启不追溯合并已经独立显示的效果。

内部用 double 累加，仅格式化后的数字或描边变化时重新创建文本内容；数字最多两位小数，不每帧构建 Component 或解析文本。客户端暂停不推进时钟，F1 只隐藏绘制，正常游戏 tick 中寿命仍推进。

伤害比例为当前实例的累计合并伤害除以最近一次命中携带的目标最大生命值快照；每次合并重新计算，不累加各次比例，也不读取客户端当前实体生命。最大生命值无效、非有限数或不大于零时，伤害数字仍保留，比例回退为零。

数字的伤害基础大小倍率只保留 0% 对应 0.7 倍、100% 对应 2 倍两个端点，中间线性插值；达到或超过 100% 后基础倍率保持 2，不再设置 10% 或 50% 的独立节点。该基础倍率仍与原有弹出动画相乘，弹出峰值为基础倍率的 1.25 倍，因此最高基础倍率对应瞬时 2.5 倍，回落后为 2 倍；2 倍上限仅限制基础倍率。震动继续将伤害比例限制在 0 至 2。

震动只作用于数字自身的 GUI 平移与旋转，不移动相机。新建数字与每次合并都从最近命中时刻重新触发冲击，在 10 个客户端 tick 内线性衰减；强度按累计伤害比例计算，比例在 2 封顶，对应每轴最多 4 GUI 像素及最多 6 度旋转。三个通道采用不同正弦频率，规则值集中在渲染器常量中。最近一次命中同时重置震动和上浮进度，首次弹出仍按首次显示年龄推进。通用非伤害内容不使用比例大小或伤害震动，保留原有弹出表现。

## 内容包装与缓存

[IScreenParticleContent](../../../src/main/java/org/unitego/lobecorp/client/particle/screen/IScreenParticleContent.java) 提供 `width()`、`height()` 和 `extract(graphics, opacity)`。尺寸以 GUI 像素为单位，局部原点位于内容中心；世界锚点、二维动画和寿命归管理器。

- [ScreenTextContent](../../../src/main/java/org/unitego/lobecorp/client/particle/screen/ScreenTextContent.java) 接受 `Component`，自然支持 `MutableComponent`；构造时通过 Component CODEC 深复制完整文本与样式，外部后续修改不改变已发射内容。含注册表引用的复杂样式使用当前客户端世界的序列化上下文。
- [ScreenTextureContent](../../../src/main/java/org/unitego/lobecorp/client/particle/screen/ScreenTextureContent.java) 接受原生 `Identifier` 纹理、GUI 宽高和可选 ARGB tint，绘制完整 UV。其他内容可实现同一接口，不必伪装为文本。

文本按行准备一次，复用 `TextGlyphMesh.Capture` 捕获局部几何，正文和八方向一像素描边使用同一次字形选择。按 GUI pipeline 与纹理聚合；常见单材质数字把轮廓和正文合在同一个状态，先轮廓后正文；多材质依赖准确 bounds 和原生 GUI 层排序。不逐字提交 `TextSubmit`，不为每个数字强制 `nextStratum`。

字体／语言／Unicode／日文字形选项变化及 FONTS 重载后重建缓存；混淆、波浪与扫光按客户端世界 tick 刷新字形，不重新测宽换行。纹理视图或动态字体材质变化会重新分组。数字出生前五刻的提亮仅改变正文顶点色，不影响图标、边缘、运动或淡出。新描边由字体系统生成，粒子不再复制八份网格；详见[样式覆盖及验收](text-effects.md#世界字幕与伤害数字)。未进行性能实测。

提取时冻结二维矩阵、透明度、bounds、材质和稳定网格引用，延迟绘制不捕获可回收的池实例。自定义内容同样必须冻结提交状态，不能把随后会被修改或回收的数据直接交给渲染器。

## 对象池与生命周期

活跃队列和空闲 `ArrayDeque` 分开管理，只池化私有实例壳。到期、禁用、容量缩减时先从活跃与合并索引解除，再清空内容、实际命中位置、显示锚点、首次居中标记、键、累计值、伤害比例、格式化缓存、颜色和全部时间字段（含最近命中时刻）。非伤害内容的比例恢复为 `NaN` 标记，使用普通尺寸且不施加伤害震动。池容量为零时直接释放引用；不池化 Component、纹理或 GPU 对象，不关闭原版资源管理器拥有的资源。

登录、注销和客户端世界切换清空全部实例与池，不能跨世界合并。资源重载使文本布局失效，保留当前表现实例；配置文件有独立生命周期，不随会话清理删除。

## 调用示例

服务端自定义命中可以保留明确位置；自动 Post 监听负责发包，调用方不要再发送一次：

```java
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.unitego.lobecorp.particle.damage.DamageParticles;

public class DamageHitExample {
    public static boolean hit(ServerLevel level, Entity target, DamageSource source, float amount, Vec3 hitPosition) {
        return DamageParticles.hurtAt(level, target, source, amount, hitPosition, false);
    }
}
```

客户端可发射普通文本或非文本内容；此入口不自行广播，不参与伤害合并：

```java
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.unitego.lobecorp.client.particle.screen.ScreenParticles;
import org.unitego.lobecorp.client.particle.screen.ScreenTextContent;
import org.unitego.lobecorp.client.particle.screen.ScreenTextureContent;
import org.unitego.lobecorp.config.client.DamageParticleConfig;

public class ScreenParticleExample {
    public static void show(Component component, Identifier textureId, Vec3 position) {
        ScreenParticles.spawn(new ScreenTextContent(component, DamageParticleConfig.OUTLINE_COLOR.get()), position, false);
        ScreenParticles.spawn(new ScreenTextureContent(textureId, 16, 16), position, false);
    }
}
```

## 投影与已知限制

每个 GUI 帧只读取一次主相机 VP 矩阵和位置，先以 double 做相机相对减法，再转换 float；复用投影向量。需要初始化中心锚点时，同帧共享一次逆矩阵。拒绝相机后方、无效数值和设备深度范围外的锚点，再按比例大小、震动、弹出和漂移全部变换后的完整内容矩形剔除。GUI 宽高已含 GUI scale，不重复除以缩放。

使用原版主相机投影，支持当前相机 FOV 和第三人称视角；公开矩阵不包含世界绘制阶段额外的受伤晃动、视角摇晃和传送门／恶心变形，因此这些情况下不保证逐像素贴合世界画面。GUI 在世界之后绘制，不使用世界深度遮挡，未加入额外方块射线检测。

现有 Re-Retro Damage Indicators 依赖及 `damage_particles_enabled` 配置保持原样；其旧世界伤害数字可能与本系统同时显示。本次没有擅自关闭第三方功能或血条。

以下为 2026-10-13 协议 18、六 tick 合并窗口及持续屏幕居中实现的历史运行证据，不代表协议 19 的距离合并、固定世界显示锚点、比例大小和震动已通过验收。历史检查在隔离新世界通过 IDEA Debug 触发真实 `hurtServer` 与当前玩家 `attack`，并在服务端发包前检查：两次 generic 伤害分别为 2、1，发生位置为受击牛的身体中心；当前玩家的 player_attack 为 1，携带当前玩家 UUID 和 `melee=true`。目标生命由 1000 降至 996，未以模拟 Payload 代替真实伤害链路。

第二次 Debug 会话因 JVM native crash 结束，第三次沿原配置启动后补齐以下基础运行检查：

- 重做真实 generic 2 + 1 和玩家近战 1，客户端恰有两个实例，分别为 amount=3／centered=false 和 amount=1／centered=true；MCP 截图同时看到牛身体位置的 3 与屏幕中心上浮的 1。渲染断点确认 GUI 427×240 的中心为 (213.5,120)，上浮后 y=102。
- `hurtAt` 显式传入 (-8.0,57.25,-1.5) 并真实结算 2.5，客户端 Payload 和 Entry 保留完全相同坐标，melee=false；退出调用后命中上下文为 null，截图显示该位置的 2.5。原版箭、MagicStar 移动命中和近战 AABB 交点仍未逐项实测。
- 受控客户端通知中，其他攻击者 UUID + melee=true，以及当前玩家 UUID + melee=false，均得到 centered=false。关闭合并后，相同通知连续两次各新增一个 amount=5 实例。这些是客户端门控与配置检查，不是第二位玩家的联网验收。
- 两个真实伤害实例自然到期后进入池；首个对象的内容、位置、键、格式化值、颜色与时间字段均已清空。后续真实伤害复用首个池对象，前后 identityHashCode 均为 1507040262。
- 普通数字正文和轮廓的 batches.size() 为 1，轮廓与正文共用字形来源，轮廓顶点颜色数为正文的 8 倍。相同数字跨帧的 batches／pieces 标识保持 140043681／1234012283；这是缓存复用证据，没有测量 CPU、分配或 GPU 性能提升。
- 通过 ScreenTextureContent 发射原版 diamond 纹理，MCP 截图确认非文本内容可见。检查时临时延长寿命为 200／2000 tick，结束后恢复 lifetimeTicks=30、mergeEnabled=true，清空活跃队列与池并移除测试牛；磁盘配置保持默认值。

多客户端、专用服务器、当前距离与寿命合并边界、容量压力、分辨率／GUI scale 切换、资源重载及性能验收仍需分别记录实际结果；不能由上述历史单客户端结果宣称所有玩家画面完全一致。

## 2026-10-13 协议 19 运行检查

以下为基础字号简化为 0.7 至 2 倍之前的运行记录，旧分段字号的采样结果不代表当前曲线已经运行验证。本次数值规则调整仅做 IDEA 静态诊断，未重新编译、运行 Data 或进行游戏验证。

- IDEA 项目编译成功，Data 退出码 0；生成目录 25 份文件（含缓存）的路径集合和 SHA-256 与运行前一致。
- 服务端 `hurtAt` 真实结算玩家来源近战 100，测试牛最大生命 1000、生命 1000→900。客户端收到 amount=100、ratio=0.1，实际命中点为 (-8.5,56.7,-1.5)，首次居中后的固定显示点为 (-8.5,57.61999988555908,-1.5)。MCP 截图确认居中上浮；视角从 yaw=0 改为 20 后，数字随世界位置移到左侧，锚点没有重新居中。
- 客户端受控通知在距首次命中 1679 tick、但仍存活时，于恰好一格处追加 400，得到单实例 amount=500、ratio=0.5、剩余寿命 2000 tick，显示锚点不变。1.001 格处新建 amount=200；返回首次位置追加 50 后，两个簇分别为 550、200，旧簇索引没有被覆盖。
- 分别改变伤害类型、攻击者和目标后，原两个空间簇增长为五个实例、四个合并键。受控到期边界后再次命中创建新实例；回收得到一个池壳，显示锚点为空、比例恢复为 NaN。这些属于客户端边界检查，不等同于第二位真实玩家的联网验收。
- 基础字号函数在比例 0、0.05、0.1、0.3、0.5、0.75、1、2 时分别返回 0.5、0.75、1、1.5、2、2.5、3、3。渲染同一帧的 10%、50%、100%、200%、300% 样本，impactAge 均为约 2.70 tick，平移和旋转震动依次增强；200% 与 300% 均截为比例 2，得到完全相同的 scale、shakeX、shakeY 和 shakeAngle。该帧 200% 的位移约 (2.468,-2.609) GUI 像素、旋转约 -0.044 弧度。
- 检查时临时将寿命延长为 2000／200 tick，结束恢复 lifetimeTicks=30、mergeEnabled=true、mergeRadius=1；磁盘配置已核对。测试牛和伤害实例已移除，恢复玩家原位置与朝向，临时断点全部移除，原三个断点及启用状态恢复；客户端保留在标题界面，MCP 控制关闭。

本轮未执行多客户端、专用服务器、容量压力、全分辨率和性能基准；没有以调试断点和截图推断帧率提升。原版箭、MagicStar 精确命中仍沿用前述源码边界，未在本轮新增实测。

## 编译检查与维护

2026-10-13 协议 18 实现的历史编译记录：首轮编译及 Data 在 Java 编译阶段受阻，已确认原因是既有 `MagicStarProjectile.tick()` 中只有类型名的孤立 `Component` 行，并非伤害位置适配调用。用户授权后仅删除该行，通过 IDEA 项目编译及原 Data 配置（退出码 0）；生成目录 25 份文件（含缓存）集合与内容不变。当前协议 19 改动的编译及运行结果另按实际记录。

维护时先检查失败阶段和具体编译诊断，不能把未进入数据生成的运行视为生成成功，也不能据此手改生成资源。与当前功能无关的既有代码需确认修改范围后处理；本次仍保留原有导入及其他修改，不扩大清理。
