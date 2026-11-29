# LDLib2 原生功能与架构参考

- **依赖坐标**：`com.lowdragmc.ldlib2:ldlib2-neoforge-26.1:26.1.2.47`
- **适用环境**：Minecraft `26.1.2` / NeoForge `26.1.2.130`
- **整理日期**：`2026-11-29`
- **数据来源**：本地 Maven 依赖源码包（共 `1306` 个 Java 文件）
- **维护目的**：记录 LDLib2 26.1.2.47 的编辑器框架、ModularUI、注解配置器、节点图、数据同步与渲染基础设施，供 Lobecorp 继承原生界面、编写可视化工具与排查升级兼容时直接复用。

---

## 1. 包结构与规模总览

| 包路径 | 文件数 | 核心职责 |
|---|---:|---|
| `com.lowdragmc.lowdraglib2.editor` | 82 | 通用编辑器框架（`Editor`、`View`、`IProject`、`Resource`、`SceneEditor`、浮动窗口、快捷键） |
| `com.lowdragmc.lowdraglib2.gui.ui` | 202 | ModularUI 组件、样式引擎（类 CSS/Flexbox/Grid）、过渡动画、窗口与历史栈 |
| `com.lowdragmc.lowdraglib2.configurator` | 82 | `@Configurable` 反射驱动属性面板、37 种类型访问器与 27 种编辑控件 |
| `com.lowdragmc.lowdraglib2.nodegraphtookit` | 231 | 通用节点图 API、模型、编辑器视图与子图注册 |
| `com.lowdragmc.lowdraglib2.syncdata` | 71 | `@Persisted` / `@DescSynced` / `@RPCMethod` 字段管理、增量同步与序列化 |
| `com.lowdragmc.lowdraglib2.gui.texture` | 36 | GUI 纹理、精灵、动画纹理、色彩与边框纹理 |
| `com.lowdragmc.lowdraglib2.client.*` | 75 | `WorldSceneRenderer`、Shader/UBO/SSBO/HDRTarget、OS 多窗口、自定义字体 |
| `com.lowdragmc.lowdraglib2.utils.animation` | 7 | 通用关键帧插值动画引擎（`AnimationEngine`、`KeyFrameAnimation`） |
| `com.lowdragmc.lowdraglib2.math` | 19 | 曲线（`curve`）、插值（`interpolate`）、噪声（`noise`） |
| `com.lowdragmc.lowdraglib2.uitest` | 57 | 自动化 UI 测试、输入模拟、录屏与截图对比框架 |

---

## 2. 编辑器框架（`editor`）

- **主宿主与布局（`editor.ui`）**：
  - `Editor`、`EditorHost`、`EditorWindow`、`EditorOsWindow`（支持独立操作系统窗口）
  - `SplittableWindow`、`View`、`ViewContainer`、`EditorLayout`、`EditorLayoutStore`、`EditorProjectStore`
  - 浮动视图（`editor.ui.floating`）：`FloatingViewManager`、`FloatingViewWindow`、`FloatingViewRoot`、`FloatingLayout`
- **工程与菜单**：
  - `IProject`、`ProjectType`（工程生命周期与序列化契约）
  - `FileMenu`、`ViewMenu`、`MenuTab`
  - 内置标准视图（`editor.ui.view`）：`InspectorView`、`HistoryView`、`ResourceView`
- **资产与资源系统（`editor.resource` / `editor.ui.browser`）**：
  - `Resource`、`ResourceInstance`、`ResourceProvider`（`BuiltinResourceProvider`、`FileResourceProvider`、`DirectFileResourceProvider`、`PackFileResourceProvider`）
  - `AssetBrowser`、`AssetSearch`、`ResourceContainer`、`ResourceFileImport`
  - 内置资源类型：`ColorsResource`、`TexturesResource`、`UIResource`、`IRendererResource`
- **3D 场景编辑器（`editor.ui.sceneeditor`）**：
  - `SceneEditor`、`IScene`、`ISceneObject`、`ISceneInteractable`、`ISceneRendering`、`TransformRef`
  - 内置工具：`TransformGizmo`、`GizmoView`、`ScenePicking`、`BlockModelObject`
- **快捷键与设置（`editor.keymap` / `editor.settings`）**：
  - `Keymap`、`Keymaps`、`KeyChord`、`EditorAction`、`EditorKeymapDispatcher`
  - `EditorSettings`、`AppearanceSettings`、`BehaviorSettings`、`KeymapSettings`

---

## 3. 注解配置器（`configurator`）

- **核心机制**：`IConfigurable`、`IToggleConfigurable`、`ConfiguratorParser`、`ConfiguratorAccessors`、`EditAction`、`IConfigurableHistory`。
- **常用注解（`configurator.annotation`）**：`@Configurable`、`@ConfigNumber`、`@ConfigColor`、`@ConfigHDR`、`@ConfigSelector`、`@ConfigList`、`@ConfigRL`、`@ConfigSearch`、`@ConfigSetter`、`@ConfigHeader`、`@DefaultValue`。
- **内置控件（`configurator.ui`）**：支持数字、布尔、字符串、多行文本、颜色、**HDR 颜色（`HDRColorConfigurator`）**、下拉选择、搜索框、数组/集合分组、贴图、渲染器、维度、注册表与 Tag 选择等 27 种控件，并自动接入撤销/重做历史。

---

## 4. ModularUI 与样式/动画引擎（`gui.ui`）

- **布局与样式（`gui.ui.style`）**：支持类 CSS 的 `Stylesheet`、`StyleEngine`、`StyleSelector`、`StyleRule`，涵盖 Flexbox / Grid 布局、尺寸、边距、2D 变换（`Transform2DProperty`）与工具提示。
- **样式过渡与动画（`gui.ui.style.animation` / `utils.animation`）**：
  - UI 过渡：`StyleAnimation`、`StyleTransition`、`TransitionAnimation`
  - 通用关键帧引擎：`AnimationEngine`、`AnimationRuntime`、`KeyFrameAnimation`、`KeyFrames`、`KFExecutor`
- **历史栈与窗口（`gui.ui.utils` / `gui.ui.window`）**：`HistoryStack`、`IHistoryStack`、`ModularUIWindow`、`CursorOverlay`。

---

## 5. 节点图工具箱（`nodegraphtookit`）

- **图与节点 API（`nodegraphtookit.api`）**：`Graph`、`IGraph`、`GraphNodeRegistry`、`Node`、`BlockNode`、`ContextNode`、`ISubgraphNode`、`IVariableNode`、`IPort`、`TypeHandle`。
- **编辑器集成（`nodegraphtookit.editor`）**：`GraphEditorView`、`GraphResource`、`SubgraphRegistry`、`IGraphReferenceResolver`（Photon 的 `ShaderGraph`、`RenderGraph`、`FullscreenShaderGraph` 均基于此构建）。

---

## 6. 数据同步、序列化与 3D 渲染（`syncdata` / `client`）

- **字段同步与持久化（`syncdata`）**：`@Persisted`、`@DescSynced`、`@ConditionalSynced`、`@RPCMethod`、`@UpdateListener`、`@RequireRerender`、`@ManagedCodec`、`FieldManagedStorage`、`SyncPacketBatch`。
- **3D 预览场景（`client.scene`）**：`WorldSceneRenderer`、`FBOWorldSceneRenderer`、`ImmediateWorldSceneRenderer`、`SceneCamera`、`ParticleManager`、`SceneRenderHook`。
- **着色器与 HDR（`client.shader`）**：`HDRTarget`、`LDShaderInstance`、`LDLibRenderPipelines`、`ShaderProgram`、`ShaderUBO`、`ShaderSSBO`。
- **独立多窗口（`client.window`）**：`OsWindow`、`OsWindowManager`、`OsWindowHost`、`GlContextScope`。

---

## 7. 对 Lobecorp 的复用与维护要点

| 场景 | LDLib2 原生能力 | Lobecorp 推荐做法 |
|---|---|---|
| **自定义编辑器窗口** | `Editor`、`EditorWindow`、`View`、`InspectorView` | 自定义特效编辑器继续继承 `FXEditor`（`Editor` 子类），通过注册 `View` 扩展功能，避免绕开原生布局与撤销栈 |
| **属性面板与 HDR 参数** | `@Configurable`、`@ConfigHDR`、`HDRColorConfigurator` | 新增泛光/阶段配置项优先用注解配置器自动生成面板并接入 `HistoryStack` |
| **版本升级关注点（`26.1.2.46 → 47`）** | `WorldSceneRenderer`、资源容器、编辑器宿主 | 升级后重点关注 `WorldSceneRenderer.projectionMatrix` 与浮动窗口保存归属相关补丁；通用缺陷（通知堆叠、独立窗口缩放等）整理后可向上游提 PR |
