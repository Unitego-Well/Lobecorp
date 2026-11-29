# Photon 原生功能与架构参考

- **依赖坐标**：`com.lowdragmc.photon:photon-neoforge-26.1:26.1.2.11`
- **适用环境**：Minecraft `26.1.2` / NeoForge `26.1.2.130`
- **整理日期**：`2026-11-29`
- **数据来源**：本地 Maven 依赖源码包（共 `615` 个 Java 文件）
- **维护目的**：在设计 Lobecorp 特效系统、编辑器扩展与特效动画前，先核对 Photon 原生已具备的能力，避免重复造轮子，并明确适合二次封装的痛点边界。

---

## 1. 包结构与规模总览

| 包路径 | 文件数 | 核心职责 |
|---|---:|---|
| `com.lowdragmc.photon.client.fx` | 75 | FX 资产与运行时、时间轴、分段控制、FXPack、实例模板与兼容迁移 |
| `com.lowdragmc.photon.client.gameobject` | 226 | 发射器（Particle/Beam/Trail/AraTrail）、模块、材质（含 KilaMaterial）、模型、力场、光源、碰撞体 |
| `com.lowdragmc.photon.client.render` | 40 | 渲染管线、`PhotonBloom`、深度/遮罩目标、实例化渲染、自定义 Uniform |
| `com.lowdragmc.photon.client.postfx` | 37 | 后处理管线、`RenderGraph`、`PostEffectStack`、全屏着色器图 |
| `com.lowdragmc.photon.client.light` | 20 | 动态光源、光照簇、体积雾（`FogVolume`） |
| `com.lowdragmc.photon.client.collision` | 17 | 方块/实体碰撞查询、接触求解与调试可视化 |
| `com.lowdragmc.photon.client.shadergraph` | 13 | 粒子着色器图编译、节点与运行时 |
| `com.lowdragmc.photon.gui.editor` | 45 | `FXEditor`、层级/时间轴/场景视图、轨道编辑器、资产管理 |
| `com.lowdragmc.photon.command` | 7 | `/photon` 播放、移除与分段控制命令 |

---

## 2. 运行时与执行器（`client.fx`）

- **核心入口**：`FX`、`FXData`、`FXRuntime`、`FXHelper`、`FXInstances`、`FXPreloader`、`PreloadContext`。
- **执行器体系**：`IEffectExecutor`、`IFXEffectExecutor`、`FXEffectExecutor`、`EntityEffectExecutor`、`BlockEffectExecutor`、`FXProjectEffectExecutor`。
- **实例化与差异覆盖（`client.fx.instance`）**：`InstanceTemplate`、`InstanceTemplates`、`InstanceBaker`、`InstanceDiffRules`、`NbtPatch`，支持基于模板做轻量级实例覆盖。
- **资产打包（`client.fx.fxpack`）**：`FXPacks`、`FXPackExporter`。
- **命令行控制（`command`）**：`EffectCommand`、`EntityEffectCommand`、`BlockEffectCommand`、`RemoveEntityEffectCommand`、`RemoveBlockEffectCommand`、`EffectSectionCommand`（支持直接切换分段）。

---

## 3. 原生时间轴与分段系统（`client.fx.timeline`）

Photon 原生已内置完整的多轨时间轴与分段（Section）能力：

- **核心播放与分段**：
  - `Timeline`、`TimelinePlayer`、`TimelineState`、`NestedTimelinePlayer`
  - `TimelineSection`、`SectionClock`、`SectionControl`（原生支持分段播放、跳转与排队）
  - `Marker`、`Signal`、`PhotonSignals`
- **内置轨道类型**：
  - `ActivatorTrack`：按时间区间激活/关闭场景对象（发射器、光源等）
  - `AnimationTrack`：关键帧属性动画，配合 `CurveClip`、`GradientClip`、`ExprClip` 驱动位置/旋转/缩放/颜色/速度/配置项（`client.fx.timeline.property` 共 12 类）
  - `PostProcessTrack` + `PostProcessClip`：直接在时间轴上编排后处理权重与片段
  - `ControlTrack` + `SubClip`：嵌套控制子时间轴/子特效
  - `SpeedTrack`：动态调节时间轴播放速率
  - `SignalTrack`：在指定时间点触发信号事件
  - `AudioTrack` + `AudioClip`：时间轴同步音效
  - `TrackGroup`：轨道分组管理

---

## 4. 发射器、模块与材质体系（`client.gameobject`）

### 4.1 场景对象与发射器类型
- **基础对象**：`EmptyFXObject`、`FXInstanceObject`、`FXObject`、`RuntimeBinding`、`RuntimeValue`。
- **四类发射器**：
  - `ParticleEmitter`（`ParticleConfig` / `ParticleRuntime`）：通用粒子，支持多种朝向模式（`FacingMode`）、GPU 附加数据与实例化渲染。
  - `BeamEmitter`（`BeamConfig` / `BeamRuntime`）：光束/射线发射器。
  - `TrailEmitter`（`TrailConfig` / `TrailRuntime`）：基础拖尾发射器。
  - `AraTrailEmitter`（`AraTrailConfig` / `AraTrailRuntime` / `AraPhysicsSetting`）：带物理与碰撞的高级丝带拖尾。
- **非粒子场景对象**：
  - `LightObject` / `FogVolumeObject`（动态点光与体积雾）
  - `ForceFieldObject`（外力场）
  - `ColliderObject`（碰撞体）

### 4.2 常用粒子模块（`emitter.data`）
- 发射与形状：`EmissionSetting`、`ShapeSetting`（`Box`/`Circle`/`Cone`/`Cylinder`/`Dot`/`Sphere`/`Mesh`/`Function` + `ShapeArcSetting`）
- 生命周期曲线：`SizeOverLifetimeSetting`、`SizeBySpeedSetting`、`ColorOverLifetimeSetting`、`ColorBySpeedSetting`、`RotationOverLifetimeSetting`、`RotationBySpeedSetting`、`ForceOverLifetimeSetting`、`LightOverLifetimeSetting`、`LifetimeByEmitterSpeedSetting`
- 运动与交互：`PhysicsSetting`、`NoiseSetting`、`InheritVelocitySetting`、`ExternalForcesSetting`、`CollisionSetting`、`GroundSnapSetting`、`SubEmittersSetting`
- 自定义数据与数值函数：`CustomData` / `CustomDataBindings`、`NumberFunction` / `NumberFunction3`、`Curve` / `RandomCurve`、`Color` / `Gradient` / **`HDRConstantColor` / `HDRGradient` / `HDRRandomColor` / `HDRRandomGradient`**

### 4.3 材质与模型体系
- **材质类型（`emitter.data.material`）**：`TextureMaterial`、`SpriteMaterial`、`BlockTextureSheetMaterial`、`UIResourceMaterial`、`ShaderGraphMaterial`、`CustomShaderMaterial`、`ShaderInstanceMaterial`、`KilaMaterial`；支持 `BlendMode`、`SoftParticles`、`LitParticles`。
- **KilaMaterial 模块化材质（`material.kila`，34 类）**：内置主贴图（`KilaMainTexture`）、遮罩（`KilaMask`）、溶解（`KilaDissolve`）、UV 扰动（`KilaDistortion`）、屏幕扭曲（`KilaScreenDistortion`）、菲涅尔（`KilaFresnel`）、色阶映射（`KilaRamp`）、Matcap（`KilaMatcap`）、深度淡出（`KilaDepth`）及一键导出到 KilaGraph（`KilaGraphExport`）。
- **模型与骨骼动画（`emitter.data.model`）**：支持 `ObjModelSource`、`JsonModelSource`、`GltfModelSource`、`AnimatedGltfModelSource`、`VertexAnimation`、`Skeleton`、`SkinDeformer`。

---

## 5. 泛光、后处理与着色器图（`client.render` / `client.postfx` / `client.shadergraph`）

- **原生泛光与渲染管线**：`PhotonBloom`、`PhotonFramePasses`、`PhotonFXLayer`、`PhotonDeferredLayer`、`PhotonMaskTarget`、`OpaqueDepthCapture`、`FXCompositeMode`。
- **后处理渲染图（`client.postfx`）**：
  - `RenderGraph` / `RenderGraphCompiler` / `RenderGraphExecutor` / `PostEffectStack`
  - 输入输出节点：`SceneColorInputNode`、`SceneDepthInputNode`、`CustomDepthInputNode`、`CustomMaskInputNode`、`TextureInputNode`、`EffectWeightNode`、`PassNode`、`OutputNode`
  - 全屏着色器图：`FullscreenShaderGraph`、`FullscreenOutputBlock`、`TexelSizeNode`
- **粒子着色器图（`client.shadergraph`）**：`ShaderGraph`、`PhotonShaderFunctionGraph`，内置 `ParticleDataNode`、`CustomDataNode`、`AdditionalDataNode`、`DepthFadeNode`、`DynamicLightNode`、`ViewportNode`、`WorldToScreenUVNode`、`ScreenToWorldNode`。

---

## 6. 编辑器体系（`gui.editor`）

- **主编辑器**：`FXEditor`（继承自 LDLib2 `Editor`）、`FXProject`、`FXFileType`、`FXFileActions`、`PhotonEditorActions`。
- **核心视图**：`FXHierarchyView`、`FXTimelineView`、`SceneView`、`FXObjectInfoView`、`FXObjectAnimationView`、`FloatView`。
- **时间轴轨道编辑器（`gui.editor.view.timeline`）**：`TrackEditor`、`ClipTrackEditor`、`ActivatorTrackEditor`、`AnimationTrackEditor`、`AudioTrackEditor`、`ControlTrackEditor`、`PostProcessTrackEditor`、`SignalTrackEditor`、`SpeedTrackEditor`、`SectionStrip`、`PhotonTrackTypes`。
- **资源库（`gui.editor.resource`）**：`MaterialResource`、`ShaderGraphResource`、`FullscreenShaderGraphResource`、`RenderGraphResource`、`MeshResource`、`CurveResource`、`GradientResource`。

---

## 7. 对 Lobecorp 的复用与封装建议

| 场景 | Photon 原生已有能力 | 业务痛点 | Lobecorp 推荐做法 |
|---|---|---|---|
| **入场/持续/退场** | `TimelineSection`、`SectionControl`、`SectionStrip` | 业务代码直接操作分段难处理中途打断、跨段余量与宿主销毁清理 | 优先复用原生 `TimelineSection` 或命名片段，在外层包一层稳定句柄统一收口 |
| **泛光与后处理** | `PhotonBloom`、`HDRColor`、`PostProcessTrack`、`PostEffectStack` | 多特效同时修改全局后处理或需要按所有者撤销时易互相覆盖 | 局部自发光优先用 `HDRColor` + `PhotonBloom`；全局/目标级泛光强度由外层按所有者叠加与撤销 |
| **溶解/扰动/菲涅尔** | `KilaMaterial` 内置模块、`ShaderGraph` | 手写 GLSL 迭代慢 | 常规特效优先用 `KilaMaterial` 预设或 `ShaderGraph` |
| **自定义编辑器** | `FXEditor`、`PhotonTrackTypes` | 直接另起炉灶会丢失原生快捷键、撤销与预览 | 继续继承 `FXEditor`，仅按需注册扩展视图与轨道 |
