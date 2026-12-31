# 工具、渲染、舒适性与音画

[对照总表](README.md) · [技能入口](../../SKILL.md) · 本页 27 条

按版本核对功能是否真的存在。跨引擎内容供比较，各自的节点名、预算和资源约定不通用。

## T01

**Photon 2 · 历史带与连线**  ·  光束 / 轨迹 / 锚点

上游文档 · trail-beam-and-aratrail.md L11-L39 · [出处](https://github.com/Low-Drag-MC/LowDragMC-Doc/blob/b9f8de7621cf14cfad8e8ca5600c82fdd4c93e0b/docs/en/photon2/particle-system/trail-beam-and-aratrail.md#L11-L39)

- 文档比较拖尾、双端束与会弯曲的轨迹。
- **可借用**　先问形状由运动历史、两端位置还是软摆动决定，再选载体。
- **边界**　上游名词仅供定位，版本与运行时扩展需在项目核实。

## T02

**Photon 2 · 子发射器**  ·  粒子 / 命中 / 消散

上游文档 · trails-and-sub-emitters.md L26-L67 · [出处](https://github.com/Low-Drag-MC/LowDragMC-Doc/blob/b9f8de7621cf14cfad8e8ca5600c82fdd4c93e0b/docs/en/photon2/particle-system/trails-and-sub-emitters.md#L26-L67)

- 区分出生、碰撞、死亡与定时事件，说明接触筛选和递归增长。
- **可借用**　先列允许触发的边，碰撞继发死亡只发一次主反馈。
- **边界**　检查间隔和继承范围，别让子层无限生下一层。

## T03

**Photon 2 · 三段生命周期**  ·  持续 / 取消 / 法阵

上游文档 · fxruntime-lifecycle.md L19-L81 · [出处](https://github.com/Low-Drag-MC/LowDragMC-Doc/blob/b9f8de7621cf14cfad8e8ca5600c82fdd4c93e0b/docs/en/photon2/java-api/fxruntime-lifecycle.md#L19-L81)

- 运行时区分发射、销毁与完成，循环段需要退出信号。
- **可借用**　短按、长按、打断、切场各走一遍，检查每个持续层能收尾。
- **边界**　上游 API 和项目扩展可能有差别，先看本地契约。

## T04

**Photon 2 · 合成与遮罩**  ·  屏幕 / 选中 / 镜头

上游文档 · built-in-effects-blending-and-masks.md L27-L50 · [出处](https://github.com/Low-Drag-MC/LowDragMC-Doc/blob/b9f8de7621cf14cfad8e8ca5600c82fdd4c93e0b/docs/en/photon2/post-processing/built-in-effects-blending-and-masks.md#L27-L50)

- 文档讨论请求合并、组遮罩、深度调试和复杂后期的成本。
- **可借用**　先看遮罩只覆盖谁，再加轮廓或畸变。多请求并发要能恢复原画。
- **边界**　工具可见不代表项目着色器包会正确写入该通道。

## T05

**Photon 2 · 灯与雾**  ·  照明 / 环境 / 天气

上游文档 · lights-and-fog.md L87-L101 · [出处](https://github.com/Low-Drag-MC/LowDragMC-Doc/blob/b9f8de7621cf14cfad8e8ca5600c82fdd4c93e0b/docs/en/photon2/dynamic-lights/lights-and-fog.md#L87-L101)

- 光源和雾体有不同职责，并受体积选项和绘制先后影响。
- **可借用**　关掉体积效果再验指示线。受光与自发光要有各自的退出曲线。
- **边界**　只作设计参照，不能据最新上游断言本地支持。

## T06

**Photon 2 · 层级变换**  ·  锚点 / 位移 / 召唤

上游文档 · hierarchy-and-transforms.md L9-L27 · [出处](https://github.com/Low-Drag-MC/LowDragMC-Doc/blob/b9f8de7621cf14cfad8e8ca5600c82fdd4c93e0b/docs/en/photon2/particle-system/hierarchy-and-transforms.md#L9-L27)

- 文档说明局部变换与父级继承关系。
- **可借用**　将持有物、随身特效和已经脱离的碎片分成不同跟随关系。
- **边界**　不要让落地印记继续吃到角色缩放和旋转。

## T07

**GPU Gems · 低分辨率粒子**  ·  性能 / 环境 / 粒子

技术专章 · 第三卷第 23 章 · [出处](https://developer.nvidia.com/gpugems/gpugems3/part-iv-image-effects/chapter-23-high-speed-screen-particles)

- 烟、尘和雾常占很大透明面积。章节将低频粒子放到较低分辨率的目标再合成。
- **可借用**　只在测得覆盖开销后考虑降采样，保护地界、亮锋与轮廓。
- **边界**　还需核对深度边缘与合成伪影。早期图形案例不能证明当前设备性能。

## T08

**GPU Gems · 选择性辉光**  ·  材质 / 照明 / 屏幕

技术专章 · 第一卷第 21 章 · [出处](https://developer.nvidia.com/gpugems/gpugems/part-iv-image-processing/chapter-21-real-time-glow)

- 先隔离需要发光的部分，处理发光贡献，再合回原画面。
- **可借用**　亮缝决定发光源，暗面不随整体曝光一起抬高。
- **边界**　先核无辉光的主体，不假设项目有同样的后处理管线。

## T09

**微软游戏无障碍 · 冗余线索**  ·  可访问性 / 音效 / 预警

官方指南 · XAG 103 · [出处](https://learn.microsoft.com/en-us/gaming/accessibility/xbox-accessibility-guidelines/103)

- 关键信息应能通过补充通道传达。
- **可借用**　预警用形状和方向，再加可选声音。静音、单色复验。
- **边界**　可读性检查不替代完整的无障碍测试。

## T10

**微软游戏无障碍 · 镜头运动**  ·  镜头 / 屏幕 / 可访问性

官方指南 · XAG 117 · [出处](https://learn.microsoft.com/en-us/gaming/accessibility/xbox-accessibility-guidelines/117)

- 指南涵盖视觉干扰和运动设置。
- **可借用**　关晃动与模糊后仍有接触、受力和恢复线索。
- **边界**　只提供评审方向，并未为游戏新增设置。

## T11

**微软游戏无障碍 · 闪烁风险**  ·  可访问性 / 屏幕 / 多目标

官方指南 · XAG 118 · [出处](https://learn.microsoft.com/en-us/gaming/accessibility/xbox-accessibility-guidelines/118)

- 指出应评估包括无意闪光在内的最终呈现。
- **可借用**　避开大面积反复明暗翻转，叠加连击后再测。以暗收和局部强调兜底。
- **边界**　主观观看和抽帧不能声称安全或合规。

## T12

**游戏无障碍指南 · 颜色之外**  ·  状态 / 界面 / 可访问性

设计指南 · 色彩辨识条目 · [出处](https://gameaccessibilityguidelines.com/ensure-no-essential-information-is-conveyed-by-a-fixed-colour-alone/)

- 关键含义不宜只有固定颜色一种编码。
- **可借用**　用缺口、方向、外形、图案或文字分清敌我、正负和可用性。
- **边界**　去色只是辅助测试，不能代替色觉差异测试。

## T13

**GLSL · 屏幕导数**  ·  材质 / 近远 / 抗锯齿

函数手册摘录 · fwidth · [出处](https://docs.gl/sl4/fwidth)

- 片元阶段的 fwidth 结合相邻像素在两个方向上的局部差分。
- **可借用**　用同一距离函数的屏幕变化量给锐线留窄过渡。用最小正数兜住退化区域。
- **边界**　离屏渲染分辨率改变时要重看实际线宽。它不能修复轨迹折线。

## T14

**GLSL · 平滑阈值**  ·  材质 / 遮罩 / 消解

函数手册摘录 · smoothstep · [出处](https://docs.gl/sl4/smoothstep)

- smoothstep 需要低阈值小于高阈值。相等或反向时结果未定义。
- **可借用**　反向遮罩显式用一减去正向遮罩。收至零宽前单独关闭。
- **边界**　某台设备上反向边沿看着对，也不能当作可移植行为。

## T15

**Effekseer · 有朝向的带与面向镜头的带**  ·  轨迹 / 束线 / 空间

官方教程 · 第 10 课 · [出处](https://effekseer.github.io/Help_Tool/en/ToolTutorial/10.html)

- 教程在同一任务下区分两种带，前者受粒子角度影响，后者朝向相机。
- **可借用**　武器扫面先服从刃面，细牵线按侧视可读性选择朝向。
- **边界**　只迁移决策方法，不给项目增加运行库。

## T16

**Effekseer · 深度偏移**  ·  遮挡 / 空间 / 命中

官方手册 · [出处](https://effekseer.github.io/Help_Tool/zh_CN/ToolReference/depth.html)

- 渲染用的深度偏移与粒子实际位置分离，并有保持大小的选项。
- **可借用**　先核碰撞点再调极小绘制偏移，同时看斜角与近景。
- **边界**　大偏移会让特效穿到遮挡前。不能反向改判定。

## T17

**Effekseer · 继承与移除**  ·  生命周期 / 附着 / 召唤

官方手册 · [出处](https://effekseer.github.io/Help_Tool/zh_CN/ToolReference/common.html)

- 继承可连续、只在生成时、或不继承。父消失、寿命到期和子结束是不同条件。
- **可借用**　同一技能中的挂身蓄力、飞离尖片和滞留地印各选一种空间关系。
- **边界**　无限生成需要明确的停止路径。目标消失也要能终止。

## T18

**Effekseer · 深度、混合与扭曲**  ·  合成 / 折射 / 遮挡

官方手册 · [出处](https://effekseer.github.io/Help_Tool/zh_CN/ToolReference/rendererCommon.html)

- 手册分开定义深度测试和写入，还说明哪些先绘制的层会进入扭曲输入。
- **可借用**　记录背景采样发生在什么时刻，检查屏幕字与角色轮廓是否被一起扭走。
- **边界**　不同渲染器的队列和开关名不通用。

## T19

**Blender · 材质读几何属性**  ·  离线预览 / 材质 / 遮罩

官方手册摘录 · [出处](https://docs.blender.org/manual/en/latest/render/shader_nodes/input/attribute.html)

- 几何属性按名称传值。找不到合适属性时输出可能全部为零。
- **可借用**　把长度、横向、年龄分别接到灰阶输出，静态确认后再开颜色。
- **边界**　实际节点名、插值和实例属性域依本机版本核对。

## T20

**Blender · 辉光与亮区**  ·  合成 / 照明 / 离线预览

官方手册摘录 · 4.5 LTS · [出处](https://docs.blender.org/manual/en/4.5/compositing/types/filter/glare.html)

- 合成器的辉光节点可以针对亮区生成晕光等镜头响应。
- **可借用**　单看发光源、叠晕和关闭晕光三种画面。大面积红面不应全进高亮。
- **边界**　离线晕光不等价于客户端混合。

## T21

**Blender · 逐帧状态与缓存**  ·  粒子 / 离线预览 / 复现

官方手册摘录 · [出处](https://docs.blender.org/manual/en/latest/physics/simulation_nodes.html)

- 模拟区可保留状态，缓存和烘焙使逐帧结果可复查。
- **可借用**　弹道优先由出生时间直接求值，必须依赖上帧的牵拉或沉降才用状态模拟。
- **边界**　更改种子或时间驱动后需核实缓存有效性。

## T22

**Niagara · 实例和裁减成本**  ·  性能 / 多目标 / 粒子

官方技术文档 · [出处](https://dev.epicgames.com/documentation/unreal-engine/scalability-and-best-practices-for-niagara?lang=en-US)

- 相同粒子量拆到更多系统实例会有额外工作。裁减和实例数之间有权衡。
- **可借用**　把实例数、屏幕覆盖、拖尾顶点分开观察，先测最坏叠放再删可选装饰。
- **边界**　只借测量思路。其他引擎的预算不写成项目数值。

## T23

**Wwise · 脚步与表面**  ·  音画 / 地形 / 材质

官方教材摘录 · 第 72 页附近 · [出处](https://www.audiokinetic.com/download/documents/WwiseProjectAdventure_en.pdf#page=72)

- 脚步事件可由角色、脚步类型和表面信息共同选择播放对象。
- **可借用**　脚落地时，扬尘、溅水和声音共享那次接触，再按表面分支。
- **边界**　未接入声音中间件，未以该教材推断任何预告片音效。

## T24

**OpenGL · 透明混合演示**  ·  遮挡 / 透明 / 合成

技术教程摘录 · [出处](https://learnopengl.com/Advanced-OpenGL/Blending)

- 章节展示透明窗前层错误挡掉后层的现象。
- **可借用**　用两张互相穿过的半透面，绕镜检查消失和错层。
- **边界**　中心距离排序解决不了所有穿插，必要时分开几何。

## T25

**Godot · 屏幕取样范围**  ·  屏幕 / 折射 / 扭曲

官方手册摘录 · [出处](https://docs.godotengine.org/en/stable/tutorials/shaders/screen-reading_shaders.html)

- 重叠的读屏对象可能读取同一份背景，超出已复制区域的采样没有可靠结果。
- **可借用**　把背景输入、扭曲对象、前景文字分开列。给取样范围留位移余量。
- **边界**　核对目标管线是否有背景副本，缺少时只留边缘折光。

## T26

**Blender · 颜色管理**  ·  色彩 / 合成 / 离线预览

官方手册摘录 · 4.5 LTS · [出处](https://docs.blender.org/manual/en/4.5/render/color_management.html)

- AgX 对高曝光颜色进行去饱和处理。
- **可借用**　红面发粉时，先固定曝光与视图变换，再看原始色和合成输出。
- **边界**　不能用预览截图反推项目材质原色。

## T27

**微软游戏无障碍 · 字幕与背景**  ·  界面 / 对白 / 可读性

官方文档摘录 · [出处](https://learn.microsoft.com/gaming/accessibility/accessibility-feature-tags)

- 页面区分对白字幕与环境声提示，列出背景、不透明度及标明说话者等可读性因素。
- **可借用**　最亮技能覆盖对白时仍要看见字形、说话者与下一步操作。
- **边界**　借测试场景，不据此宣称无障碍认证。
