# 项目内的落点与历史边界

[对照总表](README.md) · [技能入口](../../SKILL.md) · 本页 29 条

取样基线为开发分支 4efdabff。链接指向当前检出，文件变更后以实际内容为准。静态检查、早前记录和实机画面是不同证据。本轮没有启动游戏。

## L01

**拟态 · 挥击窗口与采样**  ·  武器 / 轨迹 / 骨骼

项目源码 · 推进与 append，约 311–410 行 · [MimicryWeaponTrail.java](../../../../../src/main/java/org/unitego/lobecorp/client/item/weapon/MimicryWeaponTrail.java)

- 采样时间限制在挥击窗，重新求姿态与基点、尖端，再插值入带，火花另算方向。
- **可借用**　区分骨架采样和画带细分。检查换段、突然位移和低帧率。
- **边界**　仓内尖端含特定直刃偏移，不能拿它证明战镰实际刃尖的位置。

## L02

**银色弧 · 几何和颜色分工**  ·  刀光 / 程序材质 / 遮罩

项目源码 · ribbon、wedge、main · [silver_arc.fsh](../../../../../src/main/resources/assets/lobecorp/shaders/core/silver_arc.fsh)

- ribbon 和 wedge 分管主体与缺口。按年龄控制前沿，另外定义细脊和尖端。
- **可借用**　先单看几何、宽度和断口，再接亮度。用连续结构避免撒满碎片。
- **边界**　这个效果的两个缺口与阈值只适用于原例。

## L03

**拟态 · 旧材质的得失**  ·  刀光 / 侵蚀 / 材质

项目源码 · main，约 18–44 行 · [mimicry_ribbon.fsh](../../../../../src/main/resources/assets/lobecorp/shaders/core/mimicry_ribbon.fsh)

- 旧实现有采图、坐标扭动和按刃龄侵蚀，临界带另加余晖。
- **可借用**　借侵蚀边缘分离。新下斩按需求采用程序形状，在裂缘本地伸缩。
- **边界**　旧版包含流向扭动，不能当成已满足“整片不滑动”的证据。

## L04

**时空裂缝 · 独立的孔、边和内景**  ·  裂缝 / 折射 / 空间

项目源码 · aperture、fracture、insideRift、displacedScene · [spacetime_rift.fsh](../../../../../src/main/resources/assets/lobecorp/shaders/core/spacetime_rift.fsh)

- 开口、支裂、内部视差、刻度和背景采样各有函数。合成区分场景与不透明孔腔。
- **可借用**　先核孔洞能否稳定读成空间，再加内景和贴缘扰动。
- **边界**　这是资源静查，未证明任意光影管线都能取到相同背景。

## L05

**演出字 · 笔画前沿**  ·  文字 / 演出 / 侵蚀

项目源码 · glyph、arrival、main · [cinematic_text.fsh](../../../../../src/main/resources/assets/lobecorp/shaders/core/cinematic_text.fsh)

- 按字形区域计算到达时点与邻域，局部黏尾依附于已显笔画。
- **可借用**　退墨沿笔画收，空白处不长出多余纹理。
- **边界**　文字仍须按目标字体与分辨率检查。

## L06

**浪潮 · 天空方向与来势**  ·  环境 / 天空 / 事件

项目源码 · waveContour、main · [horde_red_sky.fsh](../../../../../src/main/resources/assets/lobecorp/shaders/core/horde_red_sky.fsh)

- 云纹固定于世界方向，边界从低天空推进，暗酒红贴近地平线。
- **可借用**　让环境警报有来向，镜头转动时保持世界一致性。
- **边界**　场景来向和屏幕左右是两种坐标，不能把遮罩锁死在镜头上。

## L07

**视觉质量 · 区分模型与动画**  ·  性能 / 近远 / 骨骼

项目文档 · visual-quality.md · [visual-quality.md](../../../../../docs/systems/client/visual-quality.md)

- 现行说明移除了实体模型距离分档，保留动画降采样、豁免和恢复迟滞。
- **可借用**　检查低频姿态供给时拖尾是否断折。可以讨论效果自身分档。
- **边界**　不要按旧段落假设模型距离裁减仍然存在。

## L08

**界面字效 · 接入边界**  ·  文字 / 界面 / 交互

项目文档 · text-effects.md · [text-effects.md](../../../../../docs/systems/client/text-effects.md)

- 此处以光之种的 TextEffects 生产效果，绘制方保留常规文本与界面调用。
- **可借用**　界面文字先查已有样式和输入事件，再决定如何强调。
- **边界**　不把普通屏幕文字接到世界粒子生命周期上。

## L09

**世界文字 · 同步与回收**  ·  文字 / 世界 / 生命周期

项目文档 · text-particles.md · [text-particles.md](../../../../../docs/systems/client/text-particles.md)

- 服务端实例与客户端粒子分工，按标识维护并在移除或切换时清理，字体重载可能令布局失效。
- **可借用**　检验重载、入场过晚、同身份刷新、汉字与标点。
- **边界**　大量常驻文字需要调用方管理创建与移除。

## L10

**玩家面板 · 资源与护盾**  ·  护盾 / 界面 / 闪光

项目文档 · player-hud-shields.md · [player-hud-shields.md](../../../../../docs/systems/client/player-hud-shields.md)

- 光之种维护面板与受击滤镜，主仓按可见高度避让，隐去时不占位。
- **可借用**　护盾吸收时把反馈留给盾层，面板切换检查数字是否被盖住。
- **边界**　下方有历史设计，先确认当前模块归属与开关。

## L11

**飘字 · 伤害和实际变化**  ·  飘字 / 受击 / 回复

项目文档 · screen-damage-particles.md · [screen-damage-particles.md](../../../../../docs/systems/client/screen-damage-particles.md)

- 灵魂损失与生命损失分开表达，世界伤害的合并和显示锚点也分开处理。
- **可借用**　区分结算坐标和视觉偏移。同刻多目标检查数字槽和绘制顺序。
- **边界**　不同通道对请求量和实际量的约定不同，须对照 [L12](project.md#l12)。

## L12

**四色伤害 · 显示语义**  ·  受击 / 状态 / 护盾

项目文档 · four-color-damage.md · [four-color-damage.md](../../../../../docs/systems/entities/four-color-damage.md)

- 取消或预估不发受击提示。精神正伤害的显示口径与实际恢复不同，低理智与受击遮罩可分别关闭。
- **可借用**　先确认是预告、吸收、扣除还是恢复，再做画面。
- **边界**　不能仅按颜色或生命条是否下降推断命中。

## L13

**周期伤害 · 刷新与到期**  ·  持续 / 状态 / 生命周期

项目文档 · continuous-damage.md · [continuous-damage.md](../../../../../docs/systems/entities/continuous-damage.md)

- 文档说明目标和装备键、同键刷新、离线暂停与死亡清理。
- **可借用**　分开初次附着、刷新、周期触发、解除，刷新不连续重播开场。
- **边界**　不同物品与来源的键按实际契约确认。

## L14

**切割体 · 事件快照**  ·  空间 / 切割 / 范围

项目文档 · sdf-volumes.md · [sdf-volumes.md](../../../../../docs/systems/client/sdf-volumes.md)

- 说明独立装备发送空间快照、构造局部形状与显示事件，负距离表示切除区。
- **可借用**　将实际作用范围和装饰锋面分开画。检查空长胶囊与极薄形状。
- **边界**　宿主与独立模块有不同职责，显示采样不新增玩法判定。

## L15

**午夜 · 局部事件与整屏**  ·  环境 / 屏幕 / 设施

项目文档 · midnight-atmosphere.md · [midnight-atmosphere.md](../../../../../docs/systems/encounters/midnight-atmosphere.md)

- 显像管干扰由资源图描述，事件范围、进出、时间、提交与图缓存由客户端控制。
- **可借用**　先写清事件何时影响观察者，再设计干扰层。换世界或重载检查缓存。
- **边界**　文档标明迁移后的光影和性能未验收。旧实现仅追溯。

## L16

**浪潮 · 避让和合流**  ·  群体 / 环境 / 范围

项目文档 · horde-visual-transition.md · [horde-visual-transition.md](../../../../../docs/systems/encounters/horde-visual-transition.md)

- 圆形禁入核心和沿潮方向的绕行分工。高度保持实际体积。
- **可借用**　来向一侧提前分流，离去一侧逐步接回。做楼上楼下的反例。
- **边界**　设计记录不等同于当前分支游戏画面。

## L17

**群体 · 共享与单体差异**  ·  群体 / 性能 / 地形

项目文档 · horde-rendering-implementation.md · [horde-rendering-implementation.md](../../../../../docs/systems/encounters/horde-rendering-implementation.md)

- 文档介绍实例编号、共享动画纹理、分批提交和沿路径取光。
- **可借用**　分清可共享的形态与必须独立的相位、受光及退场状态。
- **边界**　批次数或上传成功不证明视觉合格或达到帧率。

## L18

**清道夫 · 动作与环境响声**  ·  音画 / 群体 / 环境

项目文档 · sweeper-sounds.md · [sweeper-sounds.md](../../../../../docs/systems/encounters/sweeper-sounds.md)

- 动作控制器上的声音关键帧与环境中的位置声音有不同入口和调度。
- **可借用**　展演时分别核动作音和环境音，避免同一瞬间重复触发。
- **边界**　旧音量、频率和并发数字不能套给新怪物。

## L19

**附件 · 手背交接和释放**  ·  挂点 / 变形 / 骨骼

项目文档 · attachments.md · [attachments.md](../../../../../docs/systems/animation/attachments.md)

- 公共骨架持有挂点。附件演示按会话获得背部和手部位置。无效来源会释放绑定。
- **可借用**　背到手切换只保留一个可见物，检查交接前后运动连续以及旧绑定清理。
- **边界**　解除绑定本身不会销毁目标。

## L20

**演出 · 镜头和输入归还**  ·  镜头 / 演出 / 跳过

项目文档 · presentation-controls.md · [presentation-controls.md](../../../../../docs/systems/animation/presentation-controls.md)

- 机位按来源和优先级选取，时间线区分正常结束和取消。清道夫跳过后持续环境仍可保留。
- **可借用**　跳过只还本次机位、输入和临时层，常驻事件由其自身生命周期结束。
- **边界**　不可因单个演出退出而清空其他来源的状态。

## L21

**Photon · 命名动画**  ·  命名动画 / 生命周期 / 排错

项目文档 · photon-named-animations.md · [photon-named-animations.md](../../../../../docs/systems/photon/photon-named-animations.md)

- 显式启用路径与对象身份相关，部分采样异常终止对应运行时，清理各子窗口和轨道。
- **可借用**　同名并播、显式关闭和失效绑定各做一次验证。
- **边界**　下方旧模型轨道不能一概当成现状。

## L22

**Photon · 子发射与结束**  ·  粒子 / 生命周期 / 排错

项目文档 · photon-emitter-spawner.md · [photon-emitter-spawner.md](../../../../../docs/systems/photon/photon-emitter-spawner.md)

- 自然结束要允许尾迹排空，强停时受管子实例与独占实例有不同释放方式。
- **可借用**　持续喷射分出停发、排空、立即切断三个动作。
- **边界**　按实例所有权处理，不能把已失效的子项重新启动。

## L23

**Photon · 版本差与待重制清单**  ·  资源 / 生命周期 / 排错

项目文档 · photon-ldlib2-fixes.md · [photon-ldlib2-fixes.md](../../../../../docs/systems/photon/photon-ldlib2-fixes.md)

- 全局粒子循环与多个属性周期可分开。文档列有待重制子效果与聚合包，旧资源已不在原路径。
- **可借用**　先查目标分支是否有工程、运行定义和被调用的键。周期变化与真实寿命分开测。
- **边界**　不能用历史教程证明现在有同名可运行资源。

## L24

**旧激光 · 蓄力、释放和光球**  ·  光束 / 蓄力 / 爆发

历史文档 · 旧激光法术记录 · [laser-spell.md](../../../../../docs/systems/effects/laser-spell.md)

- 旧记录将蓄力、放束、光球以及独立爆发划开。
- **可借用**　拆出能取消的蓄力和可单独触发的终结，照顾蓄力中断。
- **边界**　仅为历史分段思路。联动 [L23](project.md#l23) 看现状。

## L25

**女皇 · 姿态与同步时钟**  ·  光束 / 挂点 / 同步

项目文档 · queen-beam-skill-effects.md · [queen-beam-skill-effects.md](../../../../../docs/systems/effects/queen-beam-skill-effects.md)

- 文档记录了阶段时钟缺值导致淡入和淡出权重异常，以及上身瞄准重复叠加的问题。
- **可借用**　对比阶段起始、采样时间和实际挂点。先排除姿态重复应用，再调光束。
- **边界**　时间纠正不等于旧光束定义已经归位。

## L26

**动画 · 逻辑结束与视觉尾声**  ·  生命周期 / 轨迹 / 触发

项目文档 · animation-runtime.md · [animation-runtime.md](../../../../../docs/systems/animation/animation-runtime.md)

- 已有保留视觉推进、停止玩法回调和根运动的退场语义。
- **可借用**　余光可以延续，命中、位移和一次性播放要在逻辑结束后停止。
- **边界**　调用者要核对实际播放实例和动画归属。

## L27

**开发分支 · 版本入口**  ·  资源 / 版本 / 实现

项目源码 · 版本声明 · [libs.versions.toml](../../../../../gradle/libs.versions.toml)

- 取样时版本目录为 MC 26.1.2、NeoForge 26.1.2.130、Photon 26.1.2.12、LDLib2 26.1.2.49。
- **可借用**　开始制作时重新读当前分支依赖和入口。
- **边界**　这里是目录声明，未加载客户端，不能证明运行时组合。

## L28

**法阵 · 多轮与主动释放的旧证据**  ·  法阵 / 循环 / 验证

历史文档 · 阶段 B · [vfx-standards-and-queen-log.md](../../../../../docs/records/vfx-standards-and-queen-log.md)

- 记录了进场、连续多轮保持再释放的历史验证，也明确写明接缝与末帧残留并未逐帧核验。
- **可借用**　循环至少跨越首次衔接，再在不同相位释放，并查强制取消。
- **边界**　曾在旧现场可见，不代表当前资源齐备或可复现。

## L29

**制作案例 · 现象追到具体层**  ·  排错 / 刀光 / 激光

历史文档 · 制作问题与武器反馈 · [effect-authoring-lessons.md](../../../../../docs/reference/effects/effect-authoring-lessons.md)

- 既有记录区分核对视频、固定冲击波根端、球壳接缝和武器反馈。
- **可借用**　复盘先定错误层及可复查例子，保留原制作流程的约束。
- **边界**　历史经验与用户当前意图不同的地方，以当次任务和实时核查为准。
