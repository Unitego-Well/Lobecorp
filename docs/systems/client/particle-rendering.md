# 粒子效果与渲染

> 2026-10-23：当前 Photon 模型输出、命名播放、子特效与女皇表现已接回，入口见 [当前能力与源码](../../records/photon/photon-workspace.md#当前能力与源码入口)。下文 2026-10-19 移除状态和更早 Geo／locator／渲染优化描述保留为历史；旧类或资源路径不存在时不推断已恢复等价能力。原版粒子、ParticleStorm 和实体基础说明继续保留，本轮没有运行或视觉验收。

> 2026-10-19 当前状态：自建 Photon 渲染、模型、Geo/女皇特效桥接已移除；原生 Photon、原版粒子、ParticleStorm 与实体动画保留。 实际检查与备份见[移除实施记录](../../records/photon/photon-removal-result.md)。下文涉及已移除实现的说明仅保留为历史参考。

核对日期：2026-10-13。版本依据[版本目录](../../../gradle/libs.versions.toml)：Minecraft 26.1.2、NeoForge 26.1.2.100、Photon
26.1.2.3、LDLib2 26.1.2.42、ParticleStorm 1.4.4、GeckoLib 5.5.2。依赖 API
的详细研究入口为[粒子接入研究](../../reference/project-snapshot/09-particle-effects-research.md)。

包迁移方案 1 已执行，Java 链接按当前源码核对。本文只记录源码确认的机制，不把静态检查等同于游戏视觉验收。

光影兼容方案的版本、现有 Photon Iris 路由与 EXIT 的复用边界，见 EXIT 光影兼容评估（历史路径：`shader-compatibility-exit.md`；当前 dev 未保留）。该文档为静态研究，尚未接入代码，也不替代光影运行验收。

## 三套粒子能力与职责

| 体系          | 当前职责和入口                                                                                      | 生命周期边界                                                                        |
|---------------|-----------------------------------------------------------------------------------------------------|-------------------------------------------------------------------------------------|
| 原版粒子      | Lobecorp 注册 ParticleType、客户端 Provider，使用 SingleQuadParticle/QuadParticleRenderState 等渲染 | 粒子引擎推进 tick，粒子自身寿命或绑定条件结束；不承担伤害                           |
| Photon        | 编辑 .fx 效果、对象层级、发射器、材质、时间轴；FXRuntime 为独立播放实例                             | emit 后由 Photon 引擎驱动；通过实例参数、停止/清理控制                              |
| ParticleStorm | 资源驱动的粒子和当前 GeckoLib 粒子关键帧处理                                                        | 本项目复用其关键帧入口、locator 及重载流程                                          |
| Lobecorp 表现 | [PhotonGeoEffect](../../../src/main/java/org/unitego/lobecorp/client/photon/runtime/PhotonGeoEffect.java) 管理原生 FX 运行实例，具体锚点由调用方更新 | 实例与所属世界、宿主代次及租约绑定，关闭时释放 |

服务端技能、实体状态和命中框决定伤害、施放及结束。客户端粒子只表现同步后的结果，不再遍历目标结算第二份伤害。编辑器扩展见[Photon 编辑器](../photon/photon-editor.md)
，不把编辑器临时预览状态当作多人游戏协议。

项目自建的模型特效发射器和模型动画扩展已移除，范围见[移除记录](../photon/photon-model-effects.md#2026-11-12自有模型扩展已移除)；原生 Photon 模型能力不属于此次移除对象。

## 实体前景粒子（2026-11-12）

`client.particle.EntityForegroundParticles` 为可复用的半透明四边形粒子渲染入口。粒子覆盖 `extract`，调用 `super.extract(EntityForegroundParticles.state(), camera, partialTick)`，并使用半透明 Layer；不向传入的原版状态重复提交。清道夫的三种命中刀光使用此入口。圣宣黑白两种射击蝴蝶使用原版世界粒子的 `OPAQUE` 层，按场景深度处理遮挡。

工具在 `AfterOpaqueBlocks` 保存地形深度，在 `AfterTranslucentFeatures` 使用该深度向主颜色目标绘制，刀光着色器额外采样正常场景深度：最前方可见表面距每个粒子中心不超过2格时忽略实体遮挡，超过2格时保留遮挡；不透明地形仍逐像素遮挡，半透明地形随后叠加。深度目标不替换主目标深度，也不移动粒子坐标。仅有前景粒子的帧复制深度；空闲帧与客户端世界卸载释放自有目标及顶点缓冲，窗口尺寸变化重建目标。

方块实体适配：在普通实体提交前，提前提交方块实体并将不透明特征绘制到独立遮挡目标，沿用实际模型、纹理裁切及深度写入；随后保留提交队列供正常颜色绘制，跳过原位置的重复提交。仅当前景粒子存在时增加一次预绘制，主颜色及主深度不被预绘制改写。目标方法 `LevelRenderer.lambda$addMainPass$0` 已核对锁定制品字节码。箱子、告示牌等不透明／裁切模型纳入遮挡；仅在半透明阶段绘制的表面、自行绕过 RenderType 输出目标的模组渲染不属于本次预绘制范围。其他粒子、后处理及模组自定义渲染遵循各自阶段，不能据此保证任意对象的排序。Iris 专用路由见下段。`compileJava` 和 IDEA 错误检查通过；未启动游戏，遮挡、半透明、画质模式及光影兼容尚未视觉验收。

范围与性能边界：采用可见表面距离而非实体原点距离，大型实体跨越球面时按像素局部处理。场景深度只保留最近表面，无法恢复被近实体完全挡住的后方远实体；严格按实体身份筛选和多层遮挡未实现。每个四边形上传中心及半径16字节，数据纹理按使用行上传并按容量复用；顶点使用环形缓冲并于帧末轮换。仍按材质分组绘制，没有逐粒子实体预绘制、独立深度目标或GPU回读。着色器保持地形深度只读，避免刀光之间相互写深度。未进行性能采集；Shader实际GPU编译与深度还原需游戏验收。

### Iris 光影路径（2026-11-12）

启用光影包时，`EntityForegroundParticles` 在 `AfterLevel`、Iris 最终合成之后绘制，使用事件提供的世界模型视图矩阵；未启用光影时仍在原 `AfterTranslucentFeatures` 阶段绘制。锁定 Iris `1.11.4+mc26.1.2` 的 `beginLevelRendering` 借用 Minecraft 主深度，`finalizeLevelRendering`／`FinalPassRenderer` 写主颜色且保留主深度，已核对实际依赖源码。两格范围仍采样主场景深度，方块与方块实体遮挡仍使用独立快照。

`client.render.IrisRenderBridge` 隔离可选依赖。原生离屏方块实体预绘制与刀光绘制期间临时开启 bypass、关闭扩展顶点布局及 `safeToMultiply`，避免被Iris换成光影管线或重定向到光影FBO；正常或异常结束均恢复原状态。阴影阶段不捕获、不绘制或消费刀光状态。没有新增逐粒子Pass、深度目标或GPU回读。

范围：此为最终颜色叠加兼容，不参与光影包Bloom、色调映射、景深及透明折射；透明材质的最终遮挡依赖其深度写入，不能保证与无光影的后续透明叠加外观一致。当前锁定Iris的反向深度API实现固定返回false，未宣称支持未来反向深度版本。仍受上述单层场景深度限制。Java编译与IDE错误检查通过；未启动游戏，尚未验证光影开关、切包、窗口缩放、实际GPU编译及具体光影包画面。

## 紫色旋涡序列粒子（2026-11-16）

`lobecorp:purple_vortex` 是一次性播放的原版精灵粒子，由 [VortexParticleTypes](../../../src/main/java/org/unitego/lobecorp/registry/particle/VortexParticleTypes.java) 和 [PurpleVortexParticle](../../../src/main/java/org/unitego/lobecorp/client/particle/PurpleVortexParticle.java) 接入现有类型注册、客户端 Provider 与 DataGen。调用示例：`/particle lobecorp:purple_vortex ~ ~1 ~ 0 0 0 0 1 force`。

源 GIF 保存于 [purple_vortex.gif](../../../tools/particle-sources/purple_vortex.gif)，包含 25 帧，每帧 100 毫秒。[提取脚本](../../../tools/extract_purple_vortex.ps1) 按原始帧序、透明度与 GIF 帧清理方式合成并导出 `frame_0.png` 至 `frame_24.png`。原画布为 554×512，为保持比例而在上下各补 21 像素透明边，输出为 554×554；原有实心黑色像素与紫色像素保留。

粒子每帧显示 2 tick，播放一轮共 50 tick；在游戏正常运行于 20 TPS 时对应原始 2.5 秒。画面使用相机朝向的半透明四边形、完整亮度与 2 格宽高；初始速度沿用粒子调用参数，不添加重力或碰撞。播放时间按游戏 tick 推进，低 TPS 时实际秒数会相应延长。其 SpriteSet 与数据生成均引用同一帧数声明；帧图不参与伤害或技能判定。

25 张 PNG 的颜色与透明度已逐帧对照独立 GIF 解码结果；该资源检查不等于游戏中的遮挡、光照或画面验收。

## 原版粒子注册、资源和同步

[注册类型](../../../src/main/java/org/unitego/lobecorp/registry/particle/LcParticleTypes.java)统一位于
registry；[客户端 Provider 注册](../../../src/main/java/org/unitego/lobecorp/registry/client/particle/RegisterParticleProviders.java)
复用 RegisterParticleProvidersEvent，由项目客户端注册入口调用，不另建重复监听。

简单粒子使用 SimpleParticleType；需要实体/技能实例、时间、半径等参数的粒子使用对应 ParticleOptions，提供 Codec 和
StreamCodec。原版 sendParticles 已发送粒子数据，不为同一效果再增加平行网络包。

资源分工：

- 原版粒子列表按 `assets/<namespace>/particles` 解析，纹理来自对应命名空间的 `textures`。该约定不保证当前包包含相应目录。
- Photon 的 `FXHelper.getFX(id)` 查找 `assets/<namespace>/fx/<path>.fx`，调用 ID 不含前缀和扩展名。当前[资源目录](../../../src/main/resources/assets/lobecorp/fx)包含原型，不能据此推断女皇技能的旧工程仍在加载。
- ParticleStorm 的 particle_definitions 与原版 particles 不互换；当前目录存在并不证明每个效果已经有 ParticleStorm 定义。
- GeckoLib 动画/模型资源位于 assets/lobecorp/geckolib，locator 必须在模型中真实定义。
- src/generated/resources 是 Data 输出，不能直接写生成 JSON 或语言文件。

有持续绑定需求时，[QueenChannelLaserParticleOptions](../../../../EGO-Abnormalities/src/main/java/org/unitego/abnormalities/QueenChannelLaserParticleOptions.java)
包含
entityId、runtimeId、startGameTime、durationTicks；[QueenConvergentParticleOptions](../../../../EGO-Abnormalities/src/main/java/org/unitego/abnormalities/QueenConvergentParticleOptions.java)
还包含 pulseTicks、star。接收端以 startGameTime 补偿已过去的游戏 tick，再检查当前运行实例，避免把旧消息绑定到新一次技能。

## 世界空间纯文本展示

[TextParticles](../../../src/main/java/org/unitego/lobecorp/particle/text/TextParticles.java) 管理服务端 Level 中可修改、非持久化的文本实例，接受 `Component` 和 `MutableComponent`，保存整体三轴旋转、单字字号、逐字顺序及单字旋转／缩放关键帧。创建和修改立即同步，每 20 tick 完整补发同 Level 全部实例；客户端本地推进逐字和动画，不创建单字实体，也不为字符添加位移动画。

一个实例对应一个客户端粒子；专用 `ParticleGroup` 使用完整文本包围范围剔除，覆盖排版位置、声明的绘制余量、最大缩放及三轴旋转。布局缓存字形与枢轴；客户端提取世界锚点和当前关键帧参数，显卡应用局部变换、淡入和轮廓。多图集、不同材质仍需分批；轮廓消耗片段采样，不再提交八份边缘网格，未进行帧率实测。字体或语言变化时重建布局；显卡材质变体随资源重载失效。

本功能不注册普通 `ParticleType` 或纹理列表，不经过 Photon 编辑器；公共快照、增量／全量协议、客户端清理和已知限制见[文本展示粒子](text-particles.md)。

## 屏幕伤害粒子

[DamageParticles](../../../src/main/java/org/unitego/lobecorp/particle/damage/DamageParticles.java) 在服务端伤害结算后广播一次通知；客户端以固定世界发生点逐帧投影到 GUI，只有当前客户端玩家自己的近战改用屏幕中心。文本和纹理由同一内容接口包装，寿命、同来源／同目标／同伤害类型的滑动窗口合并与对象池统一由 `ScreenParticles` 管理。

此系统提交 GUI 渲染状态，不创建世界 `Particle` 或展示实体。世界字幕与屏幕数字均捕获字体系统生成的正文与边缘，不再复制网格追加第二套轮廓。屏幕数字按 GUI 材质聚合，首次出现时只提亮正文。默认样式、覆盖规则和人工验收见[文字特效](text-effects.md#世界字幕与伤害数字)；配置、投影与遮挡限制见[屏幕伤害粒子](screen-damage-particles.md)。

## 女皇粒子系列

2026-10-18 起，激光与星束技能改用 Photon 的 laser_spell／star_beam_spell，复用已有技能生命周期同步，不再发送旧 QUEEN_CHANNEL_LASER／QUEEN_LASER 粒子。起点、阶段与参数说明见[女皇技能特效](../effects/queen-beam-skill-effects.md)。下表的旧类型、Provider 和资源保留，但不能据此推断这两个技能仍使用旧粒子。

这些是仍注册的客户端 Java 粒子实现，复用原版 Provider 和图集；服务端技能效果与客户端画面保持职责分离。

| 粒子                                                                                                                 | 画面行为                                                                 | 结束条件                                            |
|----------------------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------|-----------------------------------------------------|
| [QueenLaserParticle](../../../src/main/java/org/unitego/lobecorp/client/particle/QueenLaserParticle.java)               | 一次消息显示整条短暂星束，沿向量拼接朝相机纹理片；宽度来自 StarBeamSkill | 2 tick 闪光寿命，不追踪目标                         |
| [QueenChannelLaserParticle](../../../src/main/java/org/unitego/lobecorp/client/particle/QueenChannelLaserParticle.java) | 持续激光，读当前女皇起点、瞄准方向和方块截断终点；宽度来自 LaserSkill    | 时限、实体不存在/死亡，或对应 runtimeId 不再 ACTIVE |
| [QueenRepelWaveParticle](../../../src/main/java/org/unitego/lobecorp/client/particle/QueenRepelWaveParticle.java)       | 水平双面退散波，按技能半径扩张，达到最大半径后淡出，播放纵向纹理帧       | RepelWaveEffect 的持续时间                          |
| [QueenMagicCircleParticle](../../../src/main/java/org/unitego/lobecorp/client/particle/QueenMagicCircleParticle.java)   | 固定落点双面法阵；pillar 模式沿竖直方向拼接相机朝向纹理片；寿命内淡出    | Options 的持续时间                                  |
| [QueenConvergentParticle](../../../src/main/java/org/unitego/lobecorp/client/particle/QueenConvergentParticle.java)     | 按女皇插值位置显示成型/下降星星，或向内收拢的水平双面环                  | 持续/脉冲时限、所有者失效或技能实例进入恢复/结束    |

上述效果使用 TRANSLUCENT 层和 FULL_BRIGHT 光照值。FULL_BRIGHT 使纹理不受环境暗光影响，不等于向世界投射光源或自动产生
Bloom。普通纹理片的拼接量随长度和片距增加，不能仅按“一个粒子对象”估算渲染成本。

[StarBeamSkill](../../../src/main/java/org/unitego/lobecorp/world/entity/abnormalitie/the_queen_of_hatred/skill/StarBeamSkill.java)
服务端按方块截断后的向量创建瞬时命中框并发送 QUEEN_LASER。星束规则为射程 15 格、完整直径 0.5 格、穿透多个有效敌人、每目标一次；粒子本身不修改这些规则。

[LaserSkill](../../../src/main/java/org/unitego/lobecorp/world/entity/abnormalitie/the_queen_of_hatred/skill/LaserSkill.java)
发送持续激光 Options，客户端跟随技能实例；伤害仍由服务端 HitboxManager 结算。修改光束表现的宽度/长度时应明确是否只改画面，不能让客户端预览覆盖反向改变命中框权威值。

## Photon 播放与实例参数

PhotonGeoEffects（历史路径：`../../src/main/java/org/unitego/lobecorp/client/photon/runtime/PhotonGeoEffects.java`；当前 dev 未保留）负责查找资源、创建绑定和
locator 更新；[PhotonGeoEffect](../../../src/main/java/org/unitego/lobecorp/client/photon/runtime/PhotonGeoEffect.java)持有独立
FXRuntime、来源实体、时限和停止状态。

1. FXHelper.getFX 加载效果定义；FX.createRuntime 创建每次独立实例。
2. runtime.emit (executor) 把对象交给 Photon 引擎。executor 提供客户端世界，root 的位置、旋转和缩放负责锚点。
3. runtime.findObject/findObjects 和 emitter.runtime () 可定位实例 RuntimeValue；修改单次播放参数时覆盖实例，不写共享 FX
   配置。
4. 模拟倍率在 emit 后重新应用，因为 FXObject.emit/reset 会重置它。时间轴主时钟与模拟子步是两个机制。
5. destroy (false) 停止发射和时间轴，已有粒子/拖尾按原寿命自然结束；destroy (true) 立即清理。无限寿命残留不能假定一定自然结束。
6. 句柄是否结束结合 isFinished 和引擎 generation；isValid 在 destroy 后立即为 false，不能作为余粒子已消散的唯一证明。

setDurationTicks 使用从实际 emit 开始计的游戏 tick：0 不发射，-1
不设置外部截止，其他非负值到时柔和停止。外部时限不会延长一个已经自然结束的非循环资源；需要持续激光时应让资源本身具备循环发射能力。

setSimulationSpeed 调整对象模拟，0 冻结模拟但不自动暂停主时间轴；Photon 原每 tick 子步上限为
16，桥接不修改上限。对象层级倍率继承和时间轴播放变速不能混为一项。游戏代码入口返回 Optional<PhotonGeoEffect>
，调用方要处理资源缺失，而不是每帧重新尝试加载。

PhotonAnimationTarget（历史路径：`../../src/main/java/org/unitego/lobecorp/client/attachment/PhotonAnimationTarget.java`；当前 dev 未保留） 为既有 PhotonGeoEffect 提供显式外部锚点接收。`updateExternalAnchor` 更新同一个 FXRuntime 的根位置、旋转与缩放，并阻止旧实体位移和 GeckoLib locator 回写；不会重建粒子、重置播放或延长寿命，原来源失效、控制器切换和停止规则仍生效。解除空间绑定不会自动恢复旧跟随，需要显式调用 `useSourceAnchor()`。该适配器仅在客户端接收变换，不把客户端对象跨 Level 传入服务端绑定；完整接口见[服务端动画、根运动与空间附着](../animation/animation-runtime.md)。

## 命名动画控制

命名动画控制器 `lobecorp_animation_controller` 不生成粒子，在单个 FXRuntime 中管理并行动画、参数和触发。
出生属性只影响后续粒子，已有粒子的尺寸、颜色和自旋由原生生命周期模块的运行槽驱动；没有隐式延长粒子寿命。
客户端 API、合成规则、原生信号和清理边界见[命名动画专页](../photon/photon-named-animations.md)。

## 发射已有发射器与完整 FX

新增 Photon 原生对象类型 `lobecorp_emitter_spawner`：自身不发射 TileParticle，也不提交绘制作业；按周期/速率生成独立模板子树或完整
FX。
实例参数覆盖与源资源分离，已生成实例仍由 Photon 引擎更新/渲染。停止新增、柔和结束与强制清理分别处理。
形状、继承、播放倍率、数量/递归限制、原时间轴接入和客户端 API 见[发射器发射器](../photon/photon-emitter-spawner.md)。

## GeckoLib locator 桥接

ParticleStorm 1.4.4 已接入 GeckoLib
粒子关键帧。项目的GeckoLibHelperMixin（历史路径：`../../src/main/java/org/unitego/lobecorp/mixin/particlestorm/client/GeckoLibHelperMixin.java`；当前 dev 未保留）
包装 processParticleEffect，仅消费 photon: 前缀，其他标记调用原入口。例：关键帧 effect 为 photon:lobecorp:laser_charge 时，实际
Photon ID 为 lobecorp:laser_charge。没有第二套动画区间遍历器。

绑定使用实际 AnimatableManager 和 renderer instanceId；默认实体入口与 GeoEntityRenderer 一样使用 entity.getId，特殊
renderer 需显式传入一致的 instanceId。相同 controller、效果 ID、locator 的仍活动绑定复用；不同 controller
分开，循环动画不会无限累积同一活动效果。

[RenderPassInfoMixin](../../../src/main/java/org/unitego/lobecorp/mixin/geckolib/client/RenderPassInfoMixin.java)在
renderPosed
已应用动画和骨骼调整后建立监听；GeoLocatorMixin（历史路径：`../../src/main/java/org/unitego/lobecorp/mixin/geckolib/client/GeoLocatorMixin.java`；当前 dev 未保留）
在 locator 位移和旋转已经应用后捕获变换。RenderUtil.extractPoseFromRoot 剥离渲染根矩阵，DataTickets.POSITION 提供世界基准，再构造
PhotonAnchorTransform。

模型到方块坐标的比例和骨骼/locator Z/Y/X 变换由 GeckoLib 处理，桥接不另写除以 16 或“PoseStack 平移直接加相机”的通用算法。骨骼名不会自动回退成
locator。

- locator 为空时可按已有世界基准立即播放；有 locator 时等待首次有效渲染姿态。
- 未启用外部锚点时，暂时未渲染使用最后锚点和来源实体位移跟随，不能称为离屏仍精确采样骨骼。
- 第一次姿态尚未到来时等待；模型实际没有所需 locator 则记录警告并结束。
- 缺少 FX 资源返回空结果并记录警告，避免不断重试加载。

## 运行、同步与清理链

客户端关键帧桥接复用已经同步的实体动画，没有新增同一效果的独立每 tick 网络驱动。代码主动播放的实例不自动归某个动画控制器；调用方须保存句柄并明确技能/行为结束后的
stop 策略。

[AnimationControllerMixin](../../../src/main/java/org/unitego/lobecorp/mixin/geckolib/client/AnimationControllerMixin.java)
在动画切换或重启时柔和停止该控制器旧的关键帧效果。PhotonGeoEffects.tick 也检查控制器 STOP、完成或原动画更换；来源死亡、移除或世界变化强制结束。

[ClientRuntimeEvents](../../../src/main/java/org/unitego/lobecorp/events/client/ClientRuntimeEvents.java)在客户端 Post tick
更新桥接，在退出和客户端世界卸载时 clear。ParticleStorm afterReload 经客户端线程执行 clear，所有绑定强制清理；新状态不得继承旧世界、旧模型或旧
generation 的句柄。

当前 PhotonParticleRuntimeTrial（历史路径：`../../src/main/java/org/unitego/lobecorp/client/photon/runtime/PhotonParticleRuntimeTrial.java`；当前 dev 未保留）
由客户端 LoggingIn 入口调用，程序构建一个非循环球形发射器并在玩家方块位置启动。它是现有登录演示入口，不应写成技能系统或“已关闭”的试验；是否保留/增加开关需单独确认。

## 排序、深度与混合

Order/orderInLayer 是绘制顺序配置，不是世界空间距离。先后绘制和深度测试共同决定可见性；把 Order 调到最前不能保证一个半透明面与所有其他透明面正确交叉。

| 参数                  | 作用和取舍                                                 |
|-----------------------|------------------------------------------------------------|
| 深度测试              | 与深度缓冲比较，通常让前面的实体/方块遮挡粒子              |
| 深度写入 / depth mask | 把当前像素深度写入缓冲；透明纹理写入可能使后面的粒子被挡住 |
| 顶点/对象排序         | 半透明通常需要从远到近混合；按整体排序对相交面仍有局限     |
| Alpha                 | 覆盖/混合权重，与 RGB 和光照分开                           |
| Blend                 | RGB 与 Alpha 分别使用源/目标因子；两组因子作用不同         |

本项目的[PhotonViewDepthSortUtil](../../../src/main/java/org/unitego/lobecorp/client/photon/render/PhotonViewDepthSortUtil.java)
登记开启视深排序的发射器绘制作业，普通和实例化提交均接入。在同一 orderInLayer 的连续组内，标记槽位按视深从远到近重排；未标记槽位和不同
Order 分组保留。
发射器提交时计算深度，弱键映射避免跨帧强持有绘制作业及 GPU 资源；当前工具没有显式每帧清空方法，也没有按 TRANSLUCENT 层筛选登记。
[RendererSettingMixin](../../../src/main/java/org/unitego/lobecorp/mixin/photon/render/client/RendererSettingMixin.java)
原手动开关已在扩展编辑器合并为默认开启的修复渲染组，只保留层/Order/遮挡阈值可调；原生默认仍关闭。模型材质副本同步状态和阈值，现有 11 份工程、定义及 5 个依赖包已更新，见[动态视觉精细度](visual-quality.md#统一修复渲染)。

该处理是对象/绘制作业排序，不是逐像素无序透明（OIT），不保证 magic_circle
一类相交法阵在所有角度完全正确。深度写入、Order、透明排序和材质需要一起检查；纹理尺寸变更不能修复排序算法的固有限制。

混合计算可理解为 Cout = Cs × Fs + Cd × Fd；Alpha 使用独立的源/目标 Alpha 因子。同一枚举作为 RGB 因子或 Alpha 因子时必须按对应通道理解。

| 目标                    | 常见数学组合及限制                                                                               |
|-------------------------|--------------------------------------------------------------------------------------------------|
| 普通直通 Alpha 透明纹理 | RGB：SRC_ALPHA、ONE_MINUS_SRC_ALPHA；Alpha：ONE、ONE_MINUS_SRC_ALPHA                             |
| 已预乘 Alpha 的颜色     | RGB：ONE、ONE_MINUS_SRC_ALPHA；需确认纹理/着色器已经预乘，不能直接互换                           |
| 加法发光叠加            | RGB 使用加法权重使重叠处更亮；背景参与结果，不能保证半透明仍等于原颜色                           |
| 保留颜色/减少叠色       | 需要明确覆盖、裁剪阈值或透明策略；不存在既任意半透明透出背景又完全不受背景颜色影响的普通混合因子 |

Alpha 目标因子不会解决 RGB 的叠色或深度遮挡。关闭深度测试会使粒子穿过前方物体；开启透明深度写入会产生另一类遮挡。诊断 UI
能展示当前状态，但没有自动选择“一套适合全部特效”的参数。发光亮度、世界光源、Bloom 与混合是独立概念。

## Photon 不透明像素遮挡扩展

2026-10-07 用户确认方案 1：至少让不透明部分按几何遮挡关系处理，半透明继续采用 Photon。这是该日期的原设计记录，不替换原渲染器；2026-10-18 的扩展入口已改为统一默认开启，当前使用方式见[统一修复渲染](visual-quality.md#统一修复渲染)。

### 使用与配置

扩展入口的发射器“渲染器 → 修复渲染”默认启用排序与不透明像素遮挡，遮挡 Alpha 阈值默认 0.99、范围 0～1。阈值是纹理 Alpha × 顶点/粒子颜色 Alpha × ColorModulator Alpha 的最终覆盖判定；同时遵守原材质 DiscardThreshold，Alpha 为 0 的像素始终不写深度。降低粒子 Alpha 淡出时，像素低于阈值即退出遮挡。

相关发射器应使用相同 Photon 渲染层/目标，才能在同一 drain 中预写并合成；Order 不再决定本模式中不透明像素的前后关系。原材质的 RGB、HDR、Blend/混合方程及 Bloom/后处理继续使用原流程。新模式的颜色管线固定深度测试 LESS_EQUAL、不写深度；遮挡深度只由已裁剪的预写阶段提供，避免原材质 depthMask=true 将半透明边缘整片写入深度。

- [PhotonOcclusionConfig](../../../src/main/java/org/unitego/lobecorp/config/photon/PhotonOcclusionConfig.java)底层保留原 ToggleGroup 的兼容序列化；原生入口与缺少扩展数据的旧文件默认关闭，扩展入口及本轮已迁移资产统一启用。阈值读取及设置均限制有效有限值，NaN/Infinity 恢复 0.99，负零统一为 0。
- [PhotonOcclusionAccess](../../../src/main/java/org/unitego/lobecorp/client/photon/render/PhotonOcclusionAccess.java)提供开启态、阈值和配置访问；RendererSetting.Runtime 转发本实例配置。配置等价和 effectiveEquals/effectiveHashCode 区分开启态及有效阈值，双方关闭时保留原判定和哈希。
- 原额外功能可见性开关已移除，扩展入口直接显示合并后的修复渲染配置。项目、.fx、FXPack、模块复制继续携带底层配置数据。
- “工具 → 测试 → 不透明遮挡与原生管线”使用隔离配置/管线断言，不改当前实例；已纳入全部测试。本轮没有点击或执行这些断言。

### 已确认根因与实现

锁定 Photon 26.1.2.2 的作业在每个 stage 内先按 Order、再按发射器距离排序；不同材质/作业的整个纹理面排序不能正确表达相交几何的逐像素关系。MaterialSetting 默认 depthMask=false，Layer.Opaque 选择阶段也不自动替代材质深度设置。直接开启整张透明纹理的深度写入，会把未达到真正不透明的区域也写入缓冲，从而阻挡后方粒子。这些是源码确认的机制，不声称已定位用户每种特效文件的全部视觉问题。

[PhotonOcclusionUtil](../../../src/main/java/org/unitego/lobecorp/client/photon/render/PhotonOcclusionUtil.java)在发射器烘焙提交后按作业身份登记。CPU 作业使用单独 RenderType，实例化作业使用单独 Programs，防止原合批将开启/关闭配置混在一起；材质 Uniform 读取回到原 RenderType，原纹理、MaskWrite、实例位置偏移、布局和几何缓冲保留。

[PhotonWorldRenderStateMixin](../../../src/main/java/org/unitego/lobecorp/mixin/photon/render/client/PhotonWorldRenderStateMixin.java)在原上传和 scene capture 完成后、所有主颜色绘制前调用[PhotonOcclusionDrawUtil](../../../src/main/java/org/unitego/lobecorp/util/photon/render/PhotonOcclusionDrawUtil.java)。同一 drain 的全部标记作业先写深度，再由原顺序绘制颜色，不按 Order 分段预写；否则后绘制的前方加法颜色无法撤销已混入的后方颜色。CPU baseVertex 必须累计所有原 fast jobs，包括未标记项，才能与原 ring-buffer 上传顺序一致。

[PhotonOcclusionPipelineUtil](../../../src/main/java/org/unitego/lobecorp/util/photon/render/PhotonOcclusionPipelineUtil.java)从原 RenderPipeline.toBuilder 创建变体。预写保留顶点、格式、实例 define、采样器、UBO、Cull 与 Stencil，禁用 Blend 和所有颜色写入，只用 LESS_EQUAL 写深度。独立[片元 Shader](../../../src/main/resources/assets/lobecorp/shaders/core/photon_occlusion_depth.fsh)复现 HDR、PixelArt 和 Sprite 的 UV 及有效 Alpha；没有覆盖 Photon 资源或原颜色 Shader。颜色变体仅改变深度状态。

### 维护要点与未验收边界

- 本次审查发现并修正共享索引缓冲扩容风险：AutoStorageIndexBuffer 扩容会关闭旧缓冲并可能从 SHORT 改成 INT。必须在保存任一 PreparedDraw 引用之前按索引储存身份聚合最大数量并预留，之后再读取 buffer/type；不能把逐项 prepare 的旧引用带进同一个 GPU pass。
- 所有可能上传的纹理、动态变换、索引和 mask UBO 查找均在 RenderPass 打开前完成；默认 Uniform 在设置管线后绑定。实例化 begin 必须和 finally/end 配对。不得关闭借用的 mesh、顶点/点/实例缓冲或原 material UBO，原颜色/Mask/帧结束链继续拥有释放职责。
- drain 的 NEW ArrayList ordinal=1 已用字节码确认对应 runs 分配；cache、colorTexture、depthTexture 的 LocalVariableTable 生命周期涵盖该位点。原 drawRun 的材质查询实际位于 lambda$drawRun$0，而非外层方法；更新 Photon 时须重新核对字节码、局部名及注入目标，不能仅靠源码内的排版判断。
- 支持原生 core/particle 顶点和 hdr_particle、pixel_hdr_particle、sprite_hdr_particle 片元，包括普通/实例化几何。自定义 Shader、ShaderGraph、线框或未知顶点/片元组合保持原作业及管线，不猜测其 Alpha 语义。共面纹理仍可能按原绘制顺序或出现深度精度冲突。
- 预写范围是当前 stage/drain 的原 depth attachment。不同渲染层、INLINE/LATE/DEFERRED 或不同目标已经完成的颜色无法回撤；本次没有改动原阶段、Iris 路由、目标捕获或后处理顺序。半透明之间的正确排序/OIT 不在本功能范围。
- 帧末清除作业身份标记；资源重载注销包装 RenderType 并清理本扩展 Java 管线缓存。没有新增自有 GPU 缓冲。PhotonMaskUniforms 的共享 Values 缓冲缓存归 Photon 所有且没有公开清理接口，不可宣称本扩展释放了它；不同阈值组合可能沿原缓存规则增长。
- IDEA 格式化、诊断、编译和正常 Data 已完成；实际 Mixin 加载、GPU Shader 编译、交叉法阵遮挡、透明边缘/淡出、CPU 与实例化、多 Order、Bloom、世界/编辑器和 Iris 组合尚未运行游戏验收。开启后多一次几何预写，本轮没有测量帧率影响。

## Photon 光束预览的相机兼容修复

Photon 26.1.2.2 的 BeamParticle.getRealEnd 在方块与实体射线分支直接读取 camera.entity().level()；
LDLib2 26.1.2.39 的 SceneCamera 不关联实体，光束开启碰撞检测时可能在编辑器预览中崩溃。
异常日志指向原生第 170 行；源码和字节码确认同一风险也存在于第 182 行。
这是上游相机／射线检测的兼容缺口，原有光束长度覆盖只调整 getEnd 的返回向量，没有替换相机或世界。

[BeamParticleMixin](../../../src/main/java/org/unitego/lobecorp/mixin/photon/runtime/client/BeamParticleMixin.java)
保留普通相机的原 Entity.level 调用；无相机实体时改用 getEmitter().getLevel()，优先使用所属预览或运行世界。
相机实体与发射器世界同时为空时，在首次 getRaycast 前返回原生已计算的 end；
坐标变换、长度覆盖、方块／流体配置和实体检测顺序保持，不伪造相机实体或借用 Minecraft.level。

维护时重新核对首次 getRaycast 位点、end 局部变量及两处 Entity.level 调用；
世界未绑定时保留未截断光束，世界绑定后自然恢复原射线流程。
本次不修改 LDLib2 相机，也不改变原实体碰撞算法。补丁编号 PH-01、历史修复对照与实际检查结果见
[Photon／LDLib2 修复对照](../photon/photon-ldlib2-fixes.md)和[修改记录](../../records/changes.md)；游戏内方块、实体及流体碰撞仍需验收。

## 噪声预览与当前性能工作

[NoisePreviewMixin](../../../src/main/java/org/unitego/lobecorp/mixin/photon/render/client/NoisePreviewMixin.java)替换
NoiseSetting.NoisePreview.drawInternal，缓存噪声采样后的颜色数组。缓存条件包含预览宽/高、频率、quality 和 remap 内容；seed
属于预览实例。Noise1D 只采样一行并拉伸，2D/3D 按预览网格采样，沿用原重映射和灰度逻辑。

[PhotonNoisePreviewState](../../../src/main/java/org/unitego/lobecorp/client/photon/render/PhotonNoisePreviewState.java)
一次提交 GUI 状态，保留 pose、颜色 tint 和 scissor；在 buildVertices 中为每个网格单元生成顶点，避免逐像素单独提交 GUI
元素。编辑器控件登记优化见[编辑器页](../photon/photon-editor.md)。

仍存在的开销：

- 每次预览绘制仍通过 PersistedParser.serializeNBT (remap) 构造用于变更比较的 NBT，未改成无分配缓存键。
- 缓存命中仍生成网格顶点；高分辨率、多个同时显示的噪声预览会增加顶点工作。
- 修改尺寸/频率/quality/remap 仍按原分辨率重采样；未通过降频刷新或降采样改变画面。
- 游戏运行中的 NoiseSetting 粒子更新与编辑器 NoisePreview 是不同入口，本次优化不能称为“所有噪声运行时已经优化”。

未进行帧率、CPU 分配或 GPU 计时实测，也没有引入 OIT、额外缓存框架或新的性能依赖。

## 参考星星拖尾与变量激光

本轮参考资源与复现脚本见 [特效 MCP 的参考特效](../../tooling/photon/photon-effect-mcp.md#参考特效与批处理入口)。两套基础工程、定义和包位于 `run/client/ldlib2/assets/reference-effects/`，没有替换既有女皇战斗资源或伤害规则。星星拖尾使用一个 Trail 与三色世界空间粒子，移动运行时根节点形成轨迹；基础工程没有固定演示路径。激光命名动画 `laser` 的实例变量是 `length`、`width`、`intensity`、`enabled`，其中 width 表示主体完整直径，enabled 只隐藏表现、继续实例时钟。

运行检查已确认三层光束显示与四变量合成：主体长度 12→6 格、完整直径 0.8→0.4 格、Alpha 1→0.35→0→0.35，命名动画问题列表为空。没有据此宣称伤害结算、服务端同步、多客户端或性能验收。星轨演示通过运行时深拷贝添加四条弧线位置轨道，生产工程轨道数保持 0；演示轨道不写回基础文件。

## 修改前核对和维护

1. 区分原版 Options/网络粒子、Photon 资源、ParticleStorm 定义及 Gecko 关键帧；先复用各自入口，不增加第二套 tick 或网络播放机制。
2. 客户端粒子与服务端伤害、命中框、技能实例状态保持分离；检查时限、起始游戏时间、实体失效和旧 runtimeId。
3. 新 Photon 资源核对 namespace、fx 路径、locator 是否真实存在、renderer instanceId 和独立运行时覆盖。
4. 生命周期变化同时核对动画切换/重启、技能取消、离屏、实体死亡、世界卸载、退出、资源重载和柔和结束残留。
5. 排序变更核对 Order 分组、普通/实例化绘制入口、深度测试/写入、材质 Alpha 和相交透明面；不能只测试正面角度。
6. 性能变更列出缓存失效条件和对象拥有者，不降低交互刷新、不遗漏可变配置；保留待实测项。
7. 修改 Mixin 时核对锁定依赖方法和[Mixin 配置](../../../src/main/resources/META-INF/lobecorp.mixins.json)，只通过 IDEA
   更新资源排版。
8. 行为、资源、同步、参数、清理或路径改变后同步本文，在[变更记录](../../records/changes.md)写实际验证；静态/编译结果与视觉、多客户端、资源重载测试分别记录。

待运行核对：locator 的旋转/缩放与不同 renderer
上下文、遮挡/离屏再次可见、关键帧循环与动画切换、多人客户端状态、资源重载、半透明法阵不同观察角度、系统剪贴板交互以及噪声性能。本文没有将这些项目描述为已通过。
