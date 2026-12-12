# KilaGraph 原生功能与架构参考

- **依赖坐标**：`com.lowdragmc.kilagraph:kilagraph-neoforge-26.1:26.1.0.17`
- **适用环境**：Minecraft `26.1.2` / NeoForge `26.1.2.130`
- **整理日期**：`2026-11-29`
- **数据来源**：本地 Maven 依赖源码包（共 `681` 个 Java 文件）
- **维护目的**：记录 KilaGraph 26.1.0.17 的蓝图逻辑图（BlueprintGraph）与着色器渲染类型图（RenderTypeGraph / ShaderFunctionGraph）能力，供 Photon 着色器图、自定义材质管线与图求值回归验证参考。

---

## 1. 包结构与规模总览

| 包路径 | 文件数 | 核心职责 |
|---|---:|---|
| `com.lowdragmc.kilagraph.blueprint` | 217 | 通用蓝图逻辑图（控制流、数学、字符串/集合、Minecraft 世界/实体/方块/NBT/UI 节点） |
| `com.lowdragmc.kilagraph.rendertype` | 219 | 着色器/材质节点图（GLSL 编译、顶点/片元阶段、艺术调整、程序化噪声/形状、Iris 兼容、实时预览） |
| `com.lowdragmc.kilagraph.graph` | 52 | 图核心（`AnnotatedNode`、端口元数据、`GraphExecutor` 执行框架、类型句柄与 UI 工具） |
| `com.lowdragmc.kilagraph.editor` | 7 | `KilaGraphEditor`、蓝图/渲染类型/着色器函数资源容器与导出 |
| `com.lowdragmc.kilagraph.mixin` | 6 | `RenderTypeMixin`、`ShaderManagerMixin` 与 Iris 兼容 Mixin |
| `com.lowdragmc.kilagraph.test` | 89 | 蓝图执行与着色器编译的 GameTest 套件 |

---

## 2. 图执行引擎与蓝图系统（`graph` / `blueprint`）

- **执行器（`graph.exec`）**：`GraphExecutor`、`PreparedGraph`、`EvaluationEnvironment`、`EvalContext`、`ExecContext`、`ExecSession`、`VariableStore`、`LoopController`、`EvalTrace`（支持循环、子图、缓存、执行追踪与循环检测 `CycleException`）。
- **通用逻辑节点（`blueprint.nodes.*`）**：
  - 控制流：`BranchNode`、`SwitchNode`、`ForNode`、`ForEachNode`、`SequenceNode`、`GateNode`、`MultiGateNode`、`FlipFlopNode`、`DoOnceNode`、`DoNNode`、`CacheNode`
  - 运算与数据：数学（35 类）、位运算（7 类）、比较（7 类：`ComparedType`、`NotEqualsNode` 等）、类型转换（10 类）、字符串（18 类）、List（18 类）、Map（11 类）、向量/四元数
- **Minecraft 与 UI 节点（`blueprint.nodes.mc.*` / `blueprint.nodes.ui.*`）**：
  - 世界与实体：方块/实体/玩家信息与动作、NBT 读写（13 类）、射线检测（`RaycastEntityNode`）、命令执行、容器与流体、战利品与配方
  - ModularUI 联动：UI 元素查询、样式/动画节点、事件/拖拽节点、数据绑定与 RPC 节点

---

## 3. 着色器图与渲染管线（`rendertype`）

- **图模型与编译（`rendertype` / `rendertype.compiler`）**：
  - `RenderTypeGraph`、`ShaderFunctionGraph`、`CompiledShaderGraph`
  - 内置 GLSL 生成辅助：`CurveGlsl`、`GradientGlsl`、`FogGlsl`、`LightGlsl`、`SceneGlsl`、`MaterialUniformLayout`
  - 顶点格式（`rendertype.format`）：`KGVertexFormat`、`VertexFormatPresets`
- **内置着色器节点分类（`rendertype.nodes.*`）**：
  - 顶点/片元输出：`VertexPositionBlock`、`VaryingStageNode`、`FragmentBaseColorBlock`、`FragmentAlphaBlock`、`FragmentAlphaDiscardBlock`、`FragmentEmissionBlock`、`FragmentEmissivenessBlock`、`FragmentNormalBlock`、`FragmentMetallicBlock`、`FragmentSmoothnessBlock` 等
  - 场景与光照：`SceneColorNode`、`SceneDepthNode`、`ScreenPositionNode`、`CameraNode`、`LightUboNode`、`MixLightNode`、`ApplyFogNode`
  - 艺术与程序化：`BlendNode`、`HueNode`/`SaturationNode`/`ContrastNode`、`SampleCurveNode`、`SampleGradientNode`、`DitherNode`、`SimpleNoiseNode`/`GradientNoiseNode`/`VoronoiNode`、`EllipseNode`/`PolygonNode`/`RoundedRectangleNode`
  - UV 与视差：`FlipbookNode`、`PolarCoordinatesNode`、`RadialShearNode`、`TwirlNode`、`SpherizeNode`、`TilingAndOffsetNode`、`TriplanarNode`、`ParallaxOcclusionMappingNode`
- **运行时与 Iris 兼容（`rendertype.runtime` / `rendertype.iris`）**：
  - `RenderTypeFactory`、`RenderTypeGraphMaterial`、`DynamicShaderSourceRegistry`、`MaterialUniformBuffer`、`SceneCaptureManager`
  - `IrisCompat`、`IrisShaderInjector`、`IrisGlslValidator`、`IrisSurfaceRegistry`
- **编辑器与实时预览（`rendertype.gui` / `rendertype.preview`）**：
  - `RenderTypeGraphEditorView`、`ShaderPreviewTool`、`NodeShaderPreview`、`PreviewRenderer`

---

## 4. 对 Lobecorp 的复用与维护要点

| 场景 | KilaGraph 原生能力 | Lobecorp 推荐做法 |
|---|---|---|
| **特效着色器与函数复用** | `ShaderFunctionGraph`、程序化噪声/形状/UV 节点 | Photon 的 `ShaderGraph` 直接复用 KilaGraph 编译与节点生态；通用图形算法优先沉淀为 `ShaderFunctionGraph` 子图 |
| **版本升级关注点（`26.1.0.16.a → 17`）** | `EvaluationEnvironment`、`ComparedType`、`NotEqualsNode` 字节码有变更 | 升级后重点回归已有着色器图/蓝图资产的求值结果；项目现有 `RenderTypeFactoryMixin` 目标类字节码未变，暂保留并待实机验证 |
